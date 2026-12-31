"""Packs a finished model for the app: pack.py -- ark [ark2 ...]

BUILD/ark.blend becomes BUILD/ark.msh, to be compressed with Brotli. It is made of:
  'MSH2', the length of the JSON that follows (4 bytes), the JSON, and rows of numbers, each kind apart.
JSON: step (size of one step of the positions, metres), low and high corner, steps, lifts, materials, photos (what a material
  wears: tile, metres, strength of colour, relief and gloss, and the tile's mean colour in linear light), and chunks:
  points, triangles, mat, step (or each: one step per placement), part, rise, low (3), coord (whether it has places in the material),
  at (3 x 4 placements, 12 numbers each)
Rows, for all chunks one after another: x y z (16 bits, low bytes then high bytes, as differences), the
normal as two numbers on an unfolded octahedron (the same), places in the material (3 x the same, half
millimetres), the light that reaches each point (8 bits, for every placement), and the triangles.
"""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json,struct,time,functools
import numpy as np
print=functools.partial(print,flush=True)
PHOTOS=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'photos.json'),encoding='utf-8'))
def colour(k):
    """The material's numbers; its colour is that of its photo if it says so."""
    m=MATS[k]; return m if m[0]!='photo' else (''.join('%02x'%round(255*x**(1/2.2)) for x in PHOTOS[WEAR[k][0]]['mean']),*m[1:])
def cut_long(me,T):
    """Cuts long edges of big flat faces, so that the shade in a corner stays in the corner."""
    bm=bmesh.new(); bm.from_mesh(me)
    for _ in range(7):
        bmesh.ops.triangulate(bm,faces=bm.faces); e=[e for e in bm.edges if e.calc_length()>T and max((f.calc_area() for f in e.link_faces),default=0)>T*T/10]
        if not e: break
        bmesh.ops.subdivide_edges(bm,edges=e,cuts=1)
    bmesh.ops.triangulate(bm,faces=bm.faces); bm.to_mesh(me); bm.free()
def shade(objs,size):
    """Bakes how open to the sky every point is, as a list of numbers per object."""
    sc=bpy.context.scene; sc.render.engine='CYCLES'; p=bpy.context.preferences.addons['cycles'].preferences; p.compute_device_type='OPTIX'; p.get_devices()
    for d in p.devices: d.use=d.type!='CPU'
    sc.cycles.device='GPU'; sc.cycles.samples=48; w=bpy.data.worlds.new('w'); sc.world=w; w.light_settings.distance=size*.16; sc.render.bake.target='VERTEX_COLORS'; sc.render.bake.margin=0
    bpy.ops.mesh.primitive_plane_add(size=size*20); floor=bpy.context.object; lifts=json.loads(sc.get('lifts','{}')); kinds={}
    # Everything that is shaded in the same way is baked as one mesh, which is much faster than one by one.
    for o in objs: kinds.setdefault((('alone',o['step']) if o['alone'] else (o.get('bake','all'),0))+(o['part'] in lifts,),[]).append(o)
    big={}
    for k,L in kinds.items():
        V=[]; F=[]; n=0
        for o in L:
            me=o.data; c=np.zeros(len(me.vertices)*3,np.float32); me.vertices.foreach_get('co',c); M=np.array(o.matrix_world); V.append(c.reshape(-1,3)@M[:3,:3].T+M[:3,3]); f=np.zeros(len(me.loops),np.int32); me.loops.foreach_get('vertex_index',f); f=f.reshape(-1,3)
            F.append((f[:,::-1] if np.linalg.det(M[:3,:3])<0 else f)+n); n+=len(V[-1])
            o.hide_render=True
        me=bpy.data.meshes.new('big'); me.from_pydata(np.concatenate(V),[],np.concatenate(F)); me.polygons.foreach_set('use_smooth',np.ones(len(me.polygons),bool)); big[k]=x=bpy.data.objects.new('big',me); sc.collection.objects.link(x); me.color_attributes.active_color=me.color_attributes.new('ao','FLOAT_COLOR','POINT')
    got={}
    for (kind,step,lifted),x in big.items():
        for (k2,s2,l2),y in big.items(): y.hide_render=(k2=='alone') if kind!='alone' else not(k2=='alone' and s2<=step); y.hide_render=y is not x and (y.hide_render or k2=='air' or kind=='open' and l2 and not lifted)
        for y in bpy.context.selected_objects: y.select_set(False)
        x.select_set(True); bpy.context.view_layer.objects.active=x; bpy.ops.object.bake(type='AO'); a=np.zeros(len(x.data.vertices)*4,np.float32); x.data.color_attributes['ao'].data.foreach_get('color',a); at=0
        for o in kinds[(kind,step,lifted)]: n=len(o.data.vertices); got[o.name]=a[at*4:(at+n)*4:4]; at+=n
    for x in big.values(): bpy.data.objects.remove(x)
    out=[]
    for o in objs:
        me=o.data; n=len(me.vertices); a=np.clip(got[o.name],0,1).copy(); ed=np.zeros(len(me.edges)*2,np.int32); me.edges.foreach_get('vertices',ed); ed=ed.reshape(-1,2)
        bad=a<.04                      # inside something else: take the shade of the neighbours that can be seen
        for _ in range(12):
            if not bad.any() or bad.all(): break
            s=np.zeros(n); c=np.zeros(n)
            for i,j in((0,1),(1,0)): ok=~bad[ed[:,i]]; np.add.at(s,ed[ok,j],a[ed[ok,i]]); np.add.at(c,ed[ok,j],1)
            fix=bad&(c>0); a[fix]=s[fix]/c[fix]; bad=bad&~fix
        a=np.maximum(a,.18); out.append(.5+.5*a if o.get('bake')=='open' else a)      # nothing goes black, least of all what one opens to see
    bpy.data.objects.remove(floor); return out
def order(F):
    """Puts the triangles in an order in which neighbours follow each other."""
    E={}
    for t,(a,b,c) in enumerate(F):
        for e in((a,b),(b,c),(c,a)): E.setdefault((min(e),max(e)),[]).append(t)
    seen=bytearray(len(F)); out=[]
    from collections import deque
    for s in range(len(F)):
        if seen[s]: continue
        q=deque([s]); seen[s]=1
        while q:
            t=q.pop(); out.append(t); a,b,c=F[t]
            for e in((a,b),(b,c),(c,a)):
                for n in E[(min(e),max(e))]:
                    if not seen[n]: seen[n]=1; q.append(n)
    return out
def octa(n):
    n=n/np.maximum(1e-9,np.abs(n).sum(1,keepdims=True)); x,y,z=n.T; s=lambda v:np.where(v>=0,1,-1); return np.where(z<0,(1-np.abs(y))*s(x),x),np.where(z<0,(1-np.abs(x))*s(y),y)
def row(a,bits=16):
    full=(1<<bits)-1; d=np.diff(a.astype(np.int64),prepend=0)&full; d=((d<<1)^np.where(d>>(bits-1),full,0))&full; return (d&255).astype(np.uint8).tobytes()+((d>>8).astype(np.uint8).tobytes() if bits>8 else b'')
AX=np.array([[1,0,0],[0,0,1],[0,-1,0]],float)     # Blender's axes to the app's: y up, z towards the viewer
def pack(name):
    t0=time.time(); bpy.ops.wm.open_mainfile(filepath=os.path.join(BUILD,name+'.blend')); sc=bpy.context.scene; objs=[o for o in bpy.data.objects if o.type=='MESH' and len(o.data.polygons)]
    P=np.array([o.matrix_world@Vector(c) for o in objs for c in o.bound_box]); size=float((P.max(0)-P.min(0)).max()); base={}
    for o in objs: base.setdefault(o.data.name,[]).append(o)
    for L in base.values():
        cut_long(L[0].data,size/28)
        for o in L[1:]: o.data=L[0].data.copy()
    print(name,'shading',len(objs),'objects'); light=dict(zip([o.name for o in objs],shade(objs,size))); chunks=[]; X=[]; N=[]; G=[]; A=[]; I=[]; q=size/32768; mats={}; seen=set()
    low=np.array([1e9]*3); high=-low
    for L in base.values():
        o=L[0]; me=o.data; n=len(me.vertices); m=len(me.polygons); co=np.zeros(n*3,np.float32); me.vertices.foreach_get('co',co); co=co.reshape(-1,3); vi=np.zeros(m*3,np.int32); me.loops.foreach_get('vertex_index',vi); no=np.zeros(m*9,np.float32); me.corner_normals.foreach_get('vector',no); no=no.reshape(-1,3)@AX.T
        u,v=octa(no); u=np.round(u*1023).astype(np.int64)&0xffff; v=np.round(v*1023).astype(np.int64)&0xffff; g=None
        if 'grain' in me.attributes: g=np.zeros(n*3,np.float32); me.attributes['grain'].data.foreach_get('vector',g); g=np.round(g.reshape(-1,3)*2000).astype(np.int64); far=np.abs(g).max()
        if 'grain' in me.attributes and far>32767: print('WRAPS',name,o.name,o['mat'],'grain reaches',far/2000,'m')
        key=vi.astype(np.int64)<<32|u<<16|v; uniq,first,inv=np.unique(key,return_index=True,return_inverse=True); F=inv.reshape(-1,3); F=F[order(F.tolist())].reshape(-1)
        _,f2=np.unique(F,return_index=True); used=F[np.sort(f2)]; rank=np.zeros(len(uniq),np.int64); rank[used]=np.arange(len(used)); F=rank[F]; pick=first[used]; V=vi[pick]
        pos=co@AX.T; lo=pos.min(0); X.append(np.round((pos[V]-lo)/q).astype(np.int64)); N.append((u[pick],v[pick]))
        if g is not None: G.append(g[V])
        top=np.maximum.accumulate(np.concatenate([[-1],F[:-1]]))+1; I.append(top-F); at=[]
        for x in L:
            M=np.array(x.matrix_world); R=AX@M[:3,:3]@AX.T; T=AX@M[:3,3]; at.extend([round(float(z),6) for r in range(3) for z in(*R[r],T[r])]); w=pos@R.T+T; low=np.minimum(low,w.min(0)); high=np.maximum(high,w.max(0)); A.append(np.round(light[x.name][V]*255).astype(np.int64))
        mats[o['mat']]=colour(o['mat']); chunks.append(dict(points=len(V),triangles=len(F)//3,mat=o['mat'],step=o['step'],part=o['part'],rise=bool(o['rise']),low=[round(float(z),6) for z in lo],coord=g is not None,at=at))
        each=[x['step'] for x in L]
        if len(set(each))>1: chunks[-1]['each']=each      # copies that do not all come at the same time
    X=np.concatenate(X); data=b''.join(row(X[:,k]) for k in range(3))+b''.join(row(np.concatenate([n[k] for n in N])) for k in range(2))
    if G: G=np.concatenate(G); data+=b''.join(row(G[:,k]) for k in range(3))
    I=np.concatenate(I); data+=row(np.concatenate(A),8)+b''.join((I>>s&255).astype(np.uint8).tobytes() for s in(0,8,16))
    head=json.dumps(dict(step=q,low=[round(float(z),5) for z in low],high=[round(float(z),5) for z in high],steps=1+max(max(c.get('each',[c['step']])) for c in chunks),lifts={k:[float(z) for z in AX@np.array(v,float)] for k,v in json.loads(sc.get('lifts','{}')).items()},fades=json.loads(sc.get('fades','[]')),materials=mats,photos={k:list(WEAR[k])+PHOTOS[WEAR[k][0]]['mean'] for k in mats if k in WEAR and WEAR[k][0] in PHOTOS},chunks=chunks),separators=(',',':')).encode()
    open(os.path.join(BUILD,name+'.msh'),'wb').write(b'MSH2'+struct.pack('<I',len(head))+head+data)
    print('PACKED',name,'triangles stored',len(I)//3,'drawn',sum(c['triangles']*len(c["at"])//12 for c in chunks),'points drawn',sum(c['points']*len(c["at"])//12 for c in chunks),'size',[round(float(z),2) for z in high-low],round(time.time()-t0,1),'s')
for n in sys.argv[sys.argv.index('--')+1:]: pack(n)
