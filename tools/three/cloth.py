# One piece of the robe falls over the posed figure: cloth.py -- skirt|tunic|sleeve.L|sleeve.R
import bpy,bmesh,sys,time,math,os,json,collections,functools
from mathutils import Vector,Matrix
print=functools.partial(print,flush=True); PIECE=sys.argv[sys.argv.index('--')+1]; FR=int(sys.argv[sys.argv.index('--')+2]) if len(sys.argv)>sys.argv.index('--')+2 else 50
OUT=os.environ['THREE_BUILD']; FIG=os.environ.get('FIGURE','cherub'); bpy.ops.wm.open_mainfile(filepath=OUT+f'/posed-{FIG}.blend'); sc=bpy.context.scene
J={k:Vector(v) for k,v in json.load(open(OUT+f'/joints-{FIG}.json')).items()}; body=bpy.data.objects['body']; tights=bpy.data.objects['tights']
bpy.context.view_layer.objects.active=body; body.select_set(True); q=body.modifiers.new('d','DECIMATE'); q.ratio=.2; bpy.ops.object.modifier_apply(modifier='d')
def solid(o,out=.012):
    o.modifiers.new('c','COLLISION'); o.collision.thickness_outer=out; o.collision.cloth_friction=8
solid(body)
def cloth(o,pin,frames,mass=.35,bend=.6,stiff=20,selfc=True,shrink=0):
    q=o.modifiers.new('cloth','CLOTH'); s=q.settings; s.quality=5; s.mass=mass; s.tension_stiffness=s.compression_stiffness=stiff; s.shear_stiffness=stiff*.4; s.bending_stiffness=bend; s.air_damping=1.5; s.vertex_group_mass=pin; s.shrink_min=shrink
    q.collision_settings.collision_quality=2; q.collision_settings.distance_min=.006; q.collision_settings.use_self_collision=selfc; q.collision_settings.self_distance_min=.005; q.point_cache.frame_end=FR; return q
def smooth(o):
    bpy.context.view_layer.objects.active=o; o.select_set(True); q=o.modifiers.new('s','SMOOTH'); q.factor=.5; q.iterations=2 if PIECE=='skirt' else 5; bpy.ops.object.modifier_apply(modifier='s'); q=o.modifiers.new('u','SUBSURF'); q.levels=1; bpy.ops.object.modifier_apply(modifier='u')
def group(o,name,f):
    g=o.vertex_groups.new(name=name)
    for v in o.data.vertices:
        w=f(v.co)
        if w>0: g.add([v.index],w,'REPLACE')
def rings(name,rows,cols,at):
    me=bpy.data.meshes.new(name); bm=bmesh.new(); V=[[bm.verts.new(at(r/(rows-1),2*math.pi*c/cols)) for c in range(cols)] for r in range(rows)]
    for a,b in zip(V,V[1:]):
        for c in range(cols): bm.faces.new((a[c],a[(c+1)%cols],b[(c+1)%cols],b[c]))
    bmesh.ops.recalc_face_normals(bm,faces=bm.faces); bm.to_mesh(me); bm.free()
    for p in me.polygons: p.use_smooth=True
    o=bpy.data.objects.new(name,me); sc.collection.objects.link(o); return o
def cut(o,z0,z1):          # the outline of the body between two heights: centre and half widths
    P=[v.co for v in tights.data.vertices if z0<v.co.z<z1 and abs(v.co.x)<(.17 if FIG=='person' else .22)]; xs=[p.x for p in P]; ys=[p.y for p in P]; return (min(ys)+max(ys))/2,(max(xs)-min(xs))/2,(max(ys)-min(ys))/2
belt=J['spine03'].z+.0; cy,rx,ry=cut(tights,belt-.02,belt+.02); print('BELT',belt,cy,rx,ry)
# the skirt of the robe: wide cloth gathered at the belt
def skirt(t,a):
    k=t**.8; w=1+.05*math.sin(a*22)*(1-t); R=(rx+.014)*w*(1-k)+(.40)*k; S=(ry+.014)*w*(1-k)+(.36)*k
    return (R*math.cos(a),cy*(1-k)+S*math.sin(a),belt+.012-(belt-.004)*t)
if PIECE=='skirt': sk=rings('skirt',62,168,skirt); group(sk,'pin',lambda c:1 if c.z>belt-.004 else 0); cloth(sk,'pin',70)
# the upper part, from the body's own helper cloth, a little wider than the body
if PIECE=='tunic':
    up=tights; up.name='tunic'; bm=bmesh.new(); bm.from_mesh(up.data)
    el={S:(J['upperarm01.'+S],J['lowerarm01.'+S]) for S in'LR'}
    def keep(c):
        if c.z<belt-.03: return False
        for S,(a,b) in el.items():
            d=b-a; t=(c-a).dot(d)/d.length_squared
            if t>.55 and abs(c.x)>.17: return False
        return c.z<J['neck01'].z+.035
    bmesh.ops.delete(bm,geom=[v for v in bm.verts if not keep(v.co)],context='VERTS'); bmesh.ops.subdivide_edges(bm,edges=bm.edges,cuts=2,use_grid_fill=True,smooth=.6); bm.normal_update()
    for v in bm.verts: v.co+=v.normal*.016
    bm.to_mesh(up.data); bm.free(); edge={i for e in up.data.edges for i in e.vertices if e.is_loose}
    cnt=collections.Counter(k for p in up.data.polygons for k in p.edge_keys); rim={i for k,n in cnt.items() if n==1 for i in k}; g=up.vertex_groups.new(name='pin'); g.add(list(rim),1,'REPLACE'); g.add([v.index for v in up.data.vertices if v.co.z<belt+.012],1,'REPLACE')
    cloth(up,'pin',70,bend=2.5,shrink=-.02)
# wide sleeves that hang from the forearms
for s,S in((1,'L'),(-1,'R')):
    if PIECE!='sleeve.'+S: continue
    a,b,c=J['upperarm01.'+S],J['lowerarm01.'+S],J['wrist.'+S]; pts=[a.lerp(b,.12),a.lerp(b,.5),b+Vector((s*.004,.012,-.006)),b.lerp(c,.45),b.lerp(c,.93)]; rad=[.066,.078,.092,.112,.135]
    def spine(t):
        k=t*(len(pts)-1); i=min(int(k),len(pts)-2); u=k-i; p=[pts[max(0,min(len(pts)-1,i+j))] for j in(-1,0,1,2)]
        q=.5*(2*p[1]+(p[2]-p[0])*u+(2*p[0]-5*p[1]+4*p[2]-p[3])*u*u+(3*p[1]-p[0]-3*p[2]+p[3])*u**3); r=rad[i]*(1-u)+rad[i+1]*u; return q,r
    def sl(t,an,s=s):
        q,r=spine(t); d=(spine(min(1,t+.02))[0]-spine(max(0,t-.02))[0]).normalized(); x=d.cross(Vector((0,0,1))).normalized(); z=x.cross(d); 
        return q+x*(r*.8*math.cos(an))+z*(r*(math.sin(an)-.25*t))
    o=rings('sleeve.'+S,48,72,sl); g=o.vertex_groups.new(name='pin'); g.add(list(range(72*2)),1,'REPLACE')
    if FIG=='person': g.add(list(range(72*46,72*48)),1,'REPLACE')      # a hanging sleeve would gather at the elbow
    cloth(o,'pin',70,bend=3.0)
sc.frame_start=1; sc.frame_end=FR; t=time.time()
for f in range(1,FR+1):
    sc.frame_set(f)
    if f%10==0: print(PIECE,f,round(time.time()-t,1),'s')
dg=bpy.context.evaluated_depsgraph_get(); o=bpy.data.objects[PIECE]; me=bpy.data.meshes.new_from_object(o.evaluated_get(dg)); o.modifiers.clear(); o.data=me; smooth(o); print(PIECE,len(me.polygons),[round(x,2) for x in o.dimensions])
for x in list(sc.objects):
    if x!=o: bpy.data.objects.remove(x)
bpy.ops.wm.save_as_mainfile(filepath=OUT+f'/cloth-{FIG}-{PIECE}.blend')
