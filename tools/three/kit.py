"""Tools for modelling the objects of the Bible in Blender. Metres; x to the right, y away from the viewer, z up.

Every mesh object of a finished model carries: mat (a name in MATS), step (when it is built), part
(what it moves with when the reader looks inside), rise (it grows upwards instead of coming down),
and alone (its shading is baked without what is built around it later)."""
import bpy,bmesh,math,os,random
from mathutils import Vector,Matrix
from math import sin,cos,pi,radians,sqrt
BUILD=os.environ.get('THREE_BUILD','build'); CUBIT=.45; HAND=.075; SPAN=.225
# name: colour (sRGB), metal, roughness, pattern of scene.frag, scale
MATS=dict(gold=('e6b04a',1,.24,9,1),goldfeather=('e6b04a',1,.27,13,1),goldcloth=('e2aa45',1,.32,0,1),goldskin=('e9b550',1,.2,0,1),bronze=('b0763c',1,.32,9,1),silver=('d3d2ce',1,.26,9,1),iron=('6d6a66',1,.5,9,1),
  wood=('a5713c',0,.5,1,1),cedar=('8f5230',0,.5,1,1),stone=('98876a',0,.85,5,1),linen=('dcd2be',0,.9,6,1),clay=('b57a4c',0,.75,12,.3),
  ashlar=('c6b48e',0,.85,3,.56),limestone=('bdab88',0,.8,5,1),brick=('c08a58',0,.9,4,.34),mud=('b99868',0,1,4,.34),glazed=('2b4f8f',0,.35,4,.1),darkstone=('6d6358',0,.9,5,1),plaster=('d3c3a2',0,.9,0,1),marble=('e9e3d8',0,.35,0,1),
  wool=('d9c7a3',0,.95,6,1.6),redwool=('7a2a20',0,.95,6,1.6),bluewool=('2c4577',0,.95,6,1.6),purple=('5b2350',0,.9,6,1),goathair=('4b3c30',0,1,7,1),yarn=('f1e9d8',0,.9,8,.5),fineyarn=('f1e9d8',0,.85,8,.024),horn=('8d6c47',0,.3,16,1),paleleather=('b98d5c',0,.75,12,.5),gut=('e6d6b0',0,.4,0,1),pebble=('a39a8c',0,.45,5,1),alabaster=('dcc7a0',.25,.18,21,.7),linentext=('3a2c1e',0,.9,0,1),parchment=('d9bd8b',0,.8,12,.8),leather=('7a4a2a',0,.7,12,.4),redskin=('9c3a25',0,.75,12,.6),darkskin=('50423a',0,.8,12,.6),
  skin=('b07c5a',0,.55,0,1),hair=('2e2119',0,.5,0,1),eye=('cfc6ba',0,.3,0,1),iris=('4a2f1c',0,.2,0,1),pottery=('c0744a',0,.8,12,.35),flour=('d6a660',0,.85,12,.5),rope=('b59a6a',0,.95,6,1),straw=('d3b264',0,.8,0,1),fire=('ff9a3c',0,.6,10,1),water=('5a6a62',0,.05,11,1),incense=('e9d9a8',0,.5,0,1),charcoal=('2a2624',0,.95,0,1),ember=('ff5a1e',0,.8,10,1),smoke=('cfcac2',0,1,0,1),oil=('9a7a26',0,.06,11,1),earth=('a98a5e',0,1,12,2),grass=('7c8a4a',0,1,12,2),
  thornwood=('6b5138',0,.7,1,1),reed=('c2a96b',0,.6,1,1),wine=('2e0710',0,.06,11,1),wax=('c9a45c',0,.45,0,1),timber=('8a6a4c',0,.7,1,1),oldwood=('a08563',0,.75,1,1),sail=('d3c6a8',0,.95,6,2),net=('9c8558',0,.95,0,1),waterstone=('c2b290',0,.75,5,1),lampclay=('c98d62',0,.75,12,.3),
  fish=('9aa5a6',.45,.32,0,1),cork=('a77b4f',0,.9,12,.5),bitumen=('1d1916',0,.5,12,1),pitched=('3a2a1d',0,.5,1,1),coin=('8e8980',1,.38,0,1),copper=('8a5a34',1,.45,0,1),tombrock=('b7a27a',0,.85,5,1),
  bark=('5b4632',0,.95,1,1),fire2=('ffc45a',0,.6,10,1),cutink=('2c2218',0,.8,0,1),onyxdark=('1c1614',.1,.1,0,1),mirror=('d09a5c',1,.07,0,1),chalk=('efe6d2',0,.7,0,1),
  carnelian=('b5371a',.55,.12,20,1),peridot=('8fae2e',.85,.06,20,1),emerald=('0f7a4a',.7,.08,20,1),turquoise=('photo',0,.25,23,1),lapis=('photo',0,.2,22,1),crystal=('eef4f6',.97,.03,20,1),
  amber=('e08a1e',.85,.06,20,1),agate=('photo',.25,.12,21,1),amethyst=('7a3fa8',.8,.06,20,1),beryl=('8fd0d8',.85,.05,20,1),onyx=('photo',0,.1,21,1),jasper=('photo',0,.2,24,1),
  chalcedony=('a9bccb',.5,.15,20,1),sardonyx=('photo',.1,.12,21,1),chrysolite=('c9b83a',.85,.06,20,1),chrysoprase=('6fbf73',.45,.12,20,1),pearl=('bfb2a1',0,.15,25,1),coral=('d4553c',0,.3,0,1),
  cloud=('ffffff',.80,1,17,24),lowcloud=('ffffff',.80,1,17,7),pillarfire=('ffb04a',1,1,18,15),lowfire=('ffb04a',1,1,18,5),
  ink=('4a3f30',0,.9,0,1),petal=('f3dfe2',0,.7,0,1),leaf=('7f9a55',0,.7,0,1))
# What each material wears: a photo tile (tiles.py), the metres it covers, and how strong its colour, its relief and its gloss are.
WEAR=dict(gold=('gold',.45,.30,.5,.9),goldfeather=('gold',.3,.25,.3,.8),goldcloth=('linen',.12,.7,1,.6),goldskin=('gold',.4,.3,.4,.8),bronze=('bronze',.7,.85,.6,1),mirror=('bronze',.3,.35,.1,.4),silver=('gold',.4,.35,.4,.9),iron=('iron',.6,.7,.8,1),
  wood=('wood',.42,.95,.8,1),cedar=('cedar',.45,.95,.8,1),bark=('bark',.35,1,1.6,1),stone=('stone',.7,1,1.2,1),limestone=('limestone',.55,1,.8,1),ashlar=('stone',1.3,.9,1,1),darkstone=('darkstone',.8,1,1.1,1),marble=('marble',.8,.9,.4,1),alabaster=('alabaster',.22,.9,.2,1),pebble=('darkstone',.16,.7,.5,1),
  linen=('linen',.16,.8,1.3,.6),wool=('wool',.16,1,1.6,.6),redwool=('wool',.16,1,1.6,.6),bluewool=('wool',.16,1,1.6,.6),purple=('wool',.14,1,1.4,.6),goathair=('goathair',.22,1,1.6,.6),yarn=('linen',.16,.8,1.3,.6),fineyarn=('wool',.05,1.2,2.2,.6),
  leather=('leather',.35,1.3,1.4,1),paleleather=('leather',.30,1.3,1.4,1),redskin=('leather',.8,1.5,1.5,1),darkskin=('leather',.9,1.5,1.5,1),parchment=('leather',.5,.6,.5,1),clay=('clay',.4,1.2,1,1),pottery=('clay',.35,1.3,1,1),brick=('plaster',2.6,1.2,1.2,1),mud=('plaster',2.2,1.2,1.2,1),plaster=('plaster',.9,1,1,1),
  flour=('bread',.22,1.2,1.5,1),earth=('earth',.9,1,1.5,1),straw=('straw',.6,1.2,1.5,1),rope=('straw',.05,.7,1,1),
  emerald=('emerald',.05,1,0,0),peridot=('peridot',.06,1,0,0),beryl=('flaws',.06,.7,0,0),amethyst=('amethyst',.05,1,0,0),crystal=('shards',.06,.7,0,0),carnelian=('carnelian',.05,1,0,0),amber=('amber',.06,1,0,0),chalcedony=('chalcedony',.06,1,0,0),chrysoprase=('chrysoprase',.06,1,0,0),chrysolite=('flaws',.06,.5,0,0),
  lapis=('lapis',.05,1,0,0),turquoise=('turquoise',.05,1,0,0),jasper=('jasper',.06,1,0,0),
  onyx=('onyx',.05,1,0,0),agate=('agate',.05,1,0,0),sardonyx=('sardonyx',.05,1,0,0))
WEAR.update(cork=('bark',.12,.6,.6,1),coin=('gold',.06,.5,.35,1),copper=('bronze',.08,1,.6,1),tombrock=('stone',1.1,.75,1.3,1))
WEAR.update(thornwood=('bark',.09,.7,.6,1),reed=('straw',.25,.8,.7,1),timber=('timber',.6,.8,1,1),oldwood=('timber',.7,.75,1.2,1),pitched=('timber',.8,.7,1.4,1.2),sail=('linen',.5,.8,1.6,.6),waterstone=('limestone',.45,.8,.6,1),lampclay=('clay',.12,1.2,.9,1))
MATS.update(whitestone=('e6dcc6',0,.7,3,.95),pavement=('d3c5a8',0,.7,3,.75),whitewash=('efe8d8',0,.85,0,1),redpaint=('8e2f22',0,.8,0,1),whitemarble=('e9e3d8',0,.35,0,1),whitelinen=('eee7d8',0,.9,6,1.6))
WEAR.update(whitestone=('limestone',2.4,.55,.7,1),pavement=('stone',1.6,.7,.8,1),whitewash=('plaster',1.8,.5,.7,1),whitemarble=('marble',1.7,.8,.3,1),whitelinen=('linen',.3,.6,1,.6))
MATS.update(meat=('6e2f26',0,.5,0,1),blood=('5e0f0c',0,.42,0,1),herb=('5f7a3a',0,.8,0,1),gills=('5c5a52',0,.5,0,1),oliveleaf=('7f8d68',0,.55,0,1),myrtle=('47652f',0,.45,0,1),palmleaf=('6f8a45',0,.55,0,1),berry=('6e2f26',0,.4,0,1),olivefruit=('3d3a22',0,.30,0,1),pulp=('5a4630',0,.55,0,1),oakleaf=('4f6332',0,.55,0,1),roast=('7a4526',0,.5,0,1),ivory=('eadcbc',0,.34,0,1),horsehide=('6a4127',0,.42,0,1),horsehair=('1e1714',0,.5,0,1),oxhide=('8b5a35',0,.55,0,1),grain=('c99a4a',0,.6,0,1),chaff=('dcc488',0,.9,0,1),grape=('43203f',0,.34,0,1),vineleaf=('5f7d33',0,.6,0,1),vineleaf2=('7d9a45',0,.6,0,1),vineleaf3=('47652a',0,.6,0,1),vinestalk=('7d8a45',0,.6,0,1),grapelight=('5f3054',0,.34,0,1),figleaf=('5c7a3a',0,.68,0,1),figleaf2=('6f8f48',0,.68,0,1),figyoung=('93b35a',0,.62,0,1),figyoung2=('a6c06a',0,.62,0,1),figgreen=('8fae4e',0,.5,0,1),figripe=('4a2a3d',0,.44,0,1),figfirst=('7a4a4c',0,.46,0,1),deadleaf=('8a6a42',0,.85,0,1),deadleaf2=('6f5234',0,.85,0,1),figbark=('a79d8c',0,.85,0,1),deadbark=('6d6257',0,.95,0,1))
MATS.update(sponge=('b08a50',0,.95,0,1),myrrh=('8a4a20',0,.38,0,1),resin=('ecd9a0',0,.42,0,1),wetclay=('96694a',0,.34,12,.3),roofclay=('b99a70',0,.97,12,1))
WEAR.update(wetclay=('clay',.4,1,.7,1),roofclay=('earth',1.1,.8,1,1))
MATS.update(tentbrown=('6b4f3a',0,1,7,1),tentdark=('2f2620',0,1,7,1))
WEAR.update(tentbrown=('goathair',.22,.8,1.6,.6),tentdark=('goathair',.22,.8,1.6,.6))
# the banners of the tribes: colours dull as dyed wool, b_NAME
MATS.update({'b_'+k:(c,0,.95,6,1.6) for k,c in dict(reuben='a5281f',simeon='3e7a3b',judah='6aa9d8',issachar='26242c',zebulun='e6e0d0',dan='25459a',gad='73706c',naphtali='cb8a8c',asher='74bfae',joseph='17130f',white='e6e0d0',black='17130f').items()})
MATS.update(b_gold=('e2aa3c',.35,.5,0,1),b_ink=('2a2019',0,.9,0,1),b_navy=('1f2f5c',0,.9,0,1))
MATS.update(sand=('b9a07a',0,.95,6,1.6),hide=('8a6242',0,.75,12,.6))
WEAR.update(sand=('wool',.16,1,1.6,.6),hide=('leather',.5,.5,.5,1))
STATE=dict(step=0,part='',rise=False,alone=False,mat='gold')
def new():
    bpy.ops.wm.read_factory_settings(use_empty=True)
def put(**k): STATE.update(k)
def link(o,mat=None):
    if o.name not in bpy.context.scene.collection.objects: bpy.context.scene.collection.objects.link(o)
    o['mat']=mat or STATE['mat']
    for k in('step','part','rise','alone'): o[k]=STATE[k]
    return o
def mesh(name,bm,mat=None,smooth=True,sharp=35):
    bmesh.ops.recalc_face_normals(bm,faces=bm.faces); me=bpy.data.meshes.new(name); bm.to_mesh(me); bm.free()
    for p in me.polygons: p.use_smooth=smooth
    o=link(bpy.data.objects.new(name,me),mat)
    if smooth and sharp: creases(o,sharp)
    return o
def creases(o,angle):
    active(o); bpy.ops.object.shade_smooth_by_angle(angle=radians(angle)); o.select_set(False)
def active(o):
    for x in bpy.context.selected_objects: x.select_set(False)
    bpy.context.view_layer.objects.active=o; o.select_set(True)
def apply(o,kind,**kw):
    active(o); q=o.modifiers.new('q',kind)
    for a,b in kw.items(): setattr(q,a,b)
    bpy.ops.object.modifier_apply(modifier='q'); o.select_set(False); return o
def grain(o,f):
    """Gives every point its place in the material: f(co) -> three numbers in metres."""
    a=o.data.attributes.get('grain') or o.data.attributes.new('grain','FLOAT_VECTOR','POINT')
    for i,v in enumerate(o.data.vertices): a.data[i].vector=f(v.co)
    return o
_n=[0]
def box(w,d,h,at=(0,0,0),bevel=.003,seg=3,mat=None,turn=None):
    """A box with rounded edges standing on at. Its grain runs along its longest side."""
    bm=bmesh.new(); bmesh.ops.create_cube(bm,size=1); bmesh.ops.scale(bm,vec=(w,d,h),verts=bm.verts); o=mesh('box',bm,mat,sharp=0)
    if bevel: apply(o,'BEVEL',width=min(bevel,.45*min(w,d,h)),segments=seg,harden_normals=True,limit_method='ANGLE')
    else: creases(o,30)                                                             # without round edges its sides are flat
    k=max(range(3),key=lambda i:(w,d,h)[i]); _n[0]+=1; s=_n[0]*.37%1
    grain(o,lambda c:(c[(k+1)%3]+s,c[k]+s*2.3,c[(k+2)%3]+s*.7))
    M=Matrix.Translation(Vector(at)+Vector((0,0,h/2)))
    if turn: M=M@turn
    o.data.transform(M); return o
def catmull(P,n=8):
    P=[Vector(p) for p in P]; out=[]
    for i in range(len(P)-1):
        a,b,c,d=(P[max(0,min(len(P)-1,i+k))] for k in(-1,0,1,2))
        for j in range(n):
            t=j/n; out.append(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return out+[P[-1]]
def lathe(prof,seg=48,at=(0,0,0),mat=None,n=6,turn=None,sharp=35,size=(1,1,1)):
    """Turns a profile of (radius, height) points round the upright axis; n=0 keeps its corners."""
    P=[Vector((max(0,p.x),0,p.y)) for p in catmull([(r,h,0) for r,h in prof],n)] if n else [Vector((r,0,h)) for r,h in prof]
    bm=bmesh.new(); vs=[bm.verts.new(p) for p in P]; es=[bm.edges.new(vs[i:i+2]) for i in range(len(vs)-1)]
    bmesh.ops.spin(bm,geom=vs+es,cent=(0,0,0),axis=(0,0,1),angle=2*pi,steps=seg,use_merge=True); bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=1e-5); bmesh.ops.scale(bm,vec=size,verts=bm.verts)
    if turn: bmesh.ops.transform(bm,matrix=turn.to_4x4(),verts=bm.verts)
    bmesh.ops.translate(bm,vec=at,verts=bm.verts); return mesh('lathe',bm,mat,sharp=sharp)
def frames(P,closed=False,up=(0,0,1)):
    """Directions across a path: for each point its sideways and its upright vector."""
    n=len(P); out=[]; u=None
    for i in range(n):
        a=P[(i-1)%n] if closed or i else P[i]; b=P[(i+1)%n] if closed or i<n-1 else P[i]; d=(b-a).normalized()
        if u is None: u=(Vector(up)-d*d.dot(Vector(up))); u=u.normalized() if u.length>1e-4 else d.orthogonal().normalized()
        else: u=(u-d*d.dot(u)).normalized()
        out.append((d.cross(u).normalized(),u))
    return out
def tube(P,r,seg=12,mat=None,closed=False,caps=True,up=(0,0,1),flat=1,grainy=False):
    """A round rod along a path; r is one radius or a function of 0..1."""
    P=[Vector(p) for p in P]; F=frames(P,closed,up); n=len(P); bm=bmesh.new(); rows=[]; L=0; at=[]
    for i,(p,(s,u)) in enumerate(zip(P,F)):
        q=r(i/(n-1)) if callable(r) else r; rows.append([bm.verts.new(p+s*(q*cos(2*pi*k/seg))+u*(q*flat*sin(2*pi*k/seg))) for k in range(seg)])
    for i in range(n if closed else n-1):
        a,b=rows[i],rows[(i+1)%n]
        for k in range(seg): bm.faces.new((a[k],a[(k+1)%seg],b[(k+1)%seg],b[k]))
    if caps and not closed: bm.faces.new(rows[0]); bm.faces.new(rows[-1])
    o=mesh('tube',bm,mat,sharp=50 if caps else 0)
    if grainy:
        d=(P[-1]-P[0]).normalized(); s,u=F[0]; _n[0]+=1; z=_n[0]*.41%1; grain(o,lambda c:((c-P[0]).dot(s)+z,(c-P[0]).dot(d)+z,(c-P[0]).dot(u)))
    return o
def rope(P,r,turns,mat=None,closed=False,strands=2,seg=8):
    """Twisted strands along a path."""
    P=[Vector(p) for p in P]; F=frames(P,closed); n=len(P); out=[]
    for k in range(strands):
        Q=[p+(s*cos(a)+u*sin(a))*r*.55 for i,(p,(s,u)) in enumerate(zip(P,F)) for a in[2*pi*(turns*i/(n if closed else n-1)+k/strands)]]; out.append(tube(Q,r*.55,seg,mat,closed))
    return join(out)
def path_round(w,d,z,r=.0,n=60,seg=5):
    """A rectangle w by d at height z with rounded corners, as evenly spaced points."""
    c=[(w/2-r,-d/2+r,-pi/2),(w/2-r,d/2-r,0),(-w/2+r,d/2-r,pi/2),(-w/2+r,-d/2+r,pi)]; K=[]
    for x,y,a in c: K+=[Vector((x+r*cos(a+pi/2*i/seg),y+r*sin(a+pi/2*i/seg),z)) for i in range(seg+1)] if r else [Vector((x,y,z))]
    K.append(K[0]); L=[0]
    for a,b in zip(K,K[1:]): L.append(L[-1]+(b-a).length)
    out=[]; j=0
    for i in range(n):
        t=L[-1]*i/n
        while L[j+1]<t: j+=1
        out.append(K[j].lerp(K[j+1],(t-L[j])/max(1e-9,L[j+1]-L[j])))
    return out
def moulding(z,prof,w,d,mat=None,sharp=40):
    """A profile of (out, up) points carried round a w by d rectangle, with mitred corners."""
    bm=bmesh.new(); rows=[[bm.verts.new((sx*(w/2+o),sy*(d/2+o),z+u)) for o,u in prof] for sx,sy in((1,1),(-1,1),(-1,-1),(1,-1))]
    for i in range(4):
        for a,b,c,e in zip(rows[i],rows[(i+1)%4],rows[(i+1)%4][1:],rows[i][1:]): bm.faces.new((a,b,c,e))
    return mesh('moulding',bm,mat,sharp=sharp)
def copies(o,places):
    """The mesh of o at each of the places (matrices), as one object."""
    bm=bmesh.new(); src=o.data
    for M in places:
        n=len(bm.verts); bm.from_mesh(src); bm.verts.ensure_lookup_table(); bmesh.ops.transform(bm,matrix=M,verts=bm.verts[n:])
    keep={k:o[k] for k in o.keys()}; me=bpy.data.meshes.new(o.name); bm.to_mesh(me); bm.free(); bpy.data.objects.remove(o); q=bpy.data.objects.new('copies',me); bpy.context.scene.collection.objects.link(q)
    for k,v in keep.items(): q[k]=v
    return q
def join(L):
    active(L[0])
    for o in L: o.select_set(True)
    bpy.ops.object.join(); o=bpy.context.object; o.select_set(False); return o
def lit(o,k=.75):
    """Small things that lie in heaps (grains, stalks): turns their light towards the sky, so that they do not show as black specks from afar."""
    me=o.data; up=Vector((0,0,1)); me.normals_split_custom_set([(Vector(n.vector)*(1-k)+up*k).normalized()[:] for n in me.corner_normals]); return o
def along(P,closed=True,turn=0):
    """Matrices that stand something on each point of a level path, facing outwards."""
    n=len(P); out=[]
    for i,p in enumerate(P):
        d=(P[(i+1)%n]-P[(i-1)%n]); out.append(Matrix.Translation(p)@Matrix.Rotation(math.atan2(d.y,d.x)+turn,4,'Z'))
    return out
def feather(P,width,side,n=16,mat='goldfeather',camber=.18,thick=.05):
    """One feather along the path P (evenly spaced points), its vane spread along side, with a raised shaft."""
    k=len(P)-1; bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); rows=[]; L=sum((b-a).length for a,b in zip(P,P[1:])); X=(-1,-.72,-.36,-.09,0,.09,.36,.72,1)
    for i,p in enumerate(P):
        t=i/k; d=(P[min(k,i+1)]-P[max(0,i-1)]).normalized(); s=(Vector(side)-d*d.dot(Vector(side))).normalized(); u=s.cross(d)
        w=width*(.35+.65*min(1,t/.22)**.7)*(1 if t<.72 else math.sqrt(max(.0006,1-((t-.72)/.28)**2.2))); row=[]
        for x in X:
            lift=-camber*x*x*w+(.10*width*(1-t*.7) if x==0 else .02*width if abs(x)==.09 else 0); v=bm.verts.new(p+s*(x*w*(1 if x<0 else .86))+u*lift); v[G]=(x*w,t*L,0); row.append(v)
        for x in(.7,-.7): v=bm.verts.new(p+s*(x*w)+u*(-camber*x*x*w-thick*width)); v[G]=(x*w,t*L,0); row.append(v)
        rows.append(row)
    m=len(rows[0])
    for a,b in zip(rows,rows[1:]):
        for j in range(m): bm.faces.new((a[j],a[(j+1)%m],b[(j+1)%m],b[j]))
    bm.faces.new(rows[0]); bm.faces.new(rows[-1]); return mesh('feather',bm,mat,sharp=0)
def panel(w,h,M,wd=.042,high=.011,beads=.0092,mat=None):
    """A raised frame round a w by h panel, edged with fine beads; M stands it on its side."""
    L=[]
    def strip(p,q,wd):   # an ogee bar from p to q on the plane
        p,q=Vector(p),Vector(q); d=(q-p).normalized(); n_=Vector((-d.y,d.x,0)); prof=[(-.5,0),(-.5,.5),(-.42,.72),(-.3,.8),(-.18,.72),(-.12,.6),(.12,.6),(.18,.72),(.3,.8),(.42,.72),(.5,.5),(.5,0)]
        bm=bmesh.new(); A=[]
        for e,sg in((p,1),(q,-1)): A.append([bm.verts.new(e+n_*(u*wd)+d*(sg*0)+Vector((0,0,v*high))+d*(sg*(u*wd))) for u,v in prof])
        for i in range(len(prof)-1): bm.faces.new((A[0][i],A[0][i+1],A[1][i+1],A[1][i]))
        L.append(mesh('bar',bm,mat,sharp=30))
    x,y=w/2-wd/2,h/2-wd/2; C=[(-x,-y,0),(x,-y,0),(x,y,0),(-x,y,0)]
    for a,b in zip(C,C[1:]+C[:1]): strip(a,b,wd)
    bead=lathe([(.0036,-.0005),(.0034,.0018),(.0020,.0036),(0,.0041)],8,mat=mat,n=0,sharp=0); q=beads/.0092; bead.data.transform(Matrix.Scale(q,4)); xi,yi=w/2-wd-.005,h/2-wd-.005; nx,ny=max(1,round(2*xi/beads)),max(1,round(2*yi/beads))
    P=[(-xi+2*xi*i/nx,s*yi) for i in range(nx+1) for s in(-1,1)]+[(s*xi,-yi+2*yi*i/ny) for i in range(1,ny) for s in(-1,1)]
    L.append(copies(bead,[Matrix.Translation((px,py,0)) for px,py in P])); o=join(L); o.data.transform(M); return o
def zer(w,d,z,k=1,mat=None):
    """A moulding round the top of a w by d box at height z: a hollow filled with leaves under a twisted cord."""
    cav=[(.0,-.052),(.006,-.052),(.008,-.049),(.006,-.046),(.004,-.045)]+[(.004+.022*(1-cos(a*pi/16)),-.045+.026*sin(a*pi/16)) for a in range(9)]+[(.030,-.019),(.030,-.004),(.026,.0)]
    out=[moulding(z,[(a*k,b*k) for a,b in cav],w,d,mat)]; n=max(120,round(240*(w+d)/1.8/k/2)*2); out.append(rope(path_round(w+.060*k,d+.060*k,z-.0115*k,.004*k,n),.0062*k,round(53*(w+d)/1.8/k),mat,closed=True,seg=5))
    bm=bmesh.new(); G=[]
    for i in range(7):
        t=i/6; q=.0098*(sin(pi*min(1,t*1.02))**.55 if t<1 else 0)*(1-.25*t); ang=t*pi/2; o=.004+.0225*(1-cos(ang)); up=-.0445+.0255*sin(ang); G.append([bm.verts.new((u*q*k,-(o+.0026*(1-u*u)+(.0016 if u==0 else 0))*k,up*k)) for u in(-1,-.5,0,.5,1)])
    for a,b in zip(G,G[1:]):
        for j in range(4): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
    lf=mesh('leaf',bm,mat,sharp=0); nx,ny=round(w/.0208/k),round(d/.0208/k); PL=[]
    for s in(-1,1): PL+=[Matrix.Translation((-w/2+w*(i+.5)/nx,s*d/2,z))@Matrix.Rotation(0 if s<0 else pi,4,'Z') for i in range(nx)]+[Matrix.Translation((s*w/2,-d/2+d*(i+.5)/ny,z))@Matrix.Rotation(s*pi/2,4,'Z') for i in range(ny)]
    out.append(copies(lf,PL)); return out
def ring(at,out,r=.031,thick=.0068,mat=None):
    """A ring that hangs out from a wall at a point of it; out is the direction away from the wall. A pole goes through it along the wall."""
    p=Vector(at); o=Vector(out); c=p+o*(r+.021); a=Vector((0,0,1)); M=Matrix.Translation(p)@Vector((0,0,1)).rotation_difference(o).to_matrix().to_4x4(); k=r/.031
    tube([c+o*(r*cos(2*pi*i/40))+a*(r*sin(2*pi*i/40)) for i in range(40)],thick,14,mat,closed=True,up=o.cross(a))
    lathe([(x*k,y*k) for x,y in[(0,0),(.021,0),(.022,.003),(.019,.007),(.011,.009),(.0095,.014),(.0115,.018),(0,.0205)]],28,mat=mat,n=3).data.transform(M)
    for i in range(8): lathe([(0,.0),(.003*k,.0005),(.0028*k,.002),(0,.0032*k)],8,mat=mat,n=2).data.transform(M@Matrix.Translation((.0165*k*cos(i*pi/4),.0165*k*sin(i*pi/4),.0055*k)))
    return c
POLE_END=[(0,0),(.008,.0018),(.0155,.0075),(.0205,.0155),(.0222,.024),(.0190,.0325),(.0135,.038),(.0135,.041),(.021,.045),(.023,.050),(.021,.055),(.0135,.059),(.0135,.062),(.0185,.066),(.0195,.071)]
def pole(mid,length,axis='X',k=1,mat=None):
    """A carrying pole with turned ends."""
    e=[(max(0,p.x)*k,p.y*k) for p in catmull([(r,h,0) for r,h in POLE_END],5)]; o=lathe(e+[(r,length-h) for r,h in reversed(e)],36,mat=mat,n=0,sharp=50)
    o.data.transform(Matrix.Translation(mid)@(Matrix.Rotation(pi/2,4,'Y') if axis=='X' else Matrix.Rotation(-pi/2,4,'X'))@Matrix.Translation((0,0,-length/2))); return o
def again(o,places):
    """The same mesh at each of the places; it is stored once in the packed model."""
    out=[]
    for i,M in enumerate(places):
        q=o if i==0 else o.copy()
        if i: bpy.context.scene.collection.objects.link(q)
        q.matrix_world=M; out.append(q)
    return out
def stand(p,d,turn=0,k=1):
    """A matrix that puts something on the point p with its upright along d."""
    return Matrix.Translation(Vector(p))@Vector((0,0,1)).rotation_difference(Vector(d).normalized()).to_matrix().to_4x4()@Matrix.Rotation(turn,4,'Z')@Matrix.Scale(k,4)
def cup(petals=5,r0=.0085,r1=.026,h=.036,notch=.30,curl=.35,seg=60,rows=10,thick=.0011,mat=None):
    """An open blossom: petals that grow out of a stem of radius r0 and curl at the rim."""
    bm=bmesh.new(); V=[]
    def at(t,a,inside):
        lobe=abs(cos(petals*a/2))**.55; H=h*(1-notch*(1-lobe)*t); r=r0+(r1-r0)*(t**.62)*(1+.10*lobe*t)+curl*(r1-r0)*max(0,t-.72)**2*4*lobe; rib=.0007*cos(petals*a)*sin(pi*t); return((r+rib-(thick if inside else 0))*cos(a),(r+rib-(thick if inside else 0))*sin(a),H*t+(thick*.4 if inside else 0))
    for t in[i/rows for i in range(rows+1)]: V.append([bm.verts.new(at(t,2*pi*j/seg,False)) for j in range(seg)])
    for t in[1-i/rows for i in range(rows+1)]: V.append([bm.verts.new(at(t,2*pi*j/seg,True)) for j in range(seg)])
    for a,b in zip(V,V[1:]):
        for j in range(seg): bm.faces.new((a[j],a[(j+1)%seg],b[(j+1)%seg],b[j]))
    return mesh('cup',bm,mat,sharp=0)
def knob(r=.02,h=.03,ribs=10,seg=60,rows=14,mat=None):
    """A ribbed bud, standing on its lower end."""
    bm=bmesh.new(); V=[]
    for i in range(rows+1):
        t=i/rows; q=r*(sin(pi*min(1,max(0,.06+.88*t)))**.75); V.append([bm.verts.new((q*(1+.07*abs(cos(ribs*a/2))*sin(pi*t))*cos(a),q*(1+.07*abs(cos(ribs*a/2))*sin(pi*t))*sin(a),h*t)) for a in[2*pi*j/seg for j in range(seg)]])
    for a,b in zip(V,V[1:]):
        for j in range(seg): bm.faces.new((a[j],a[(j+1)%seg],b[(j+1)%seg],b[j]))
    bm.faces.new(V[0]); bm.faces.new(V[-1]); return mesh('knob',bm,mat,sharp=50)
def saucer(r=.045,h=.020,spout=.55,width=.34,thick=.0022,seg=72,mat=None,pinch=.004):
    """An open lamp: a small bowl whose rim is drawn out into a spout towards -y."""
    prof=[(0,0),(.35,.0),(.55,.05),(.78,.28),(.93,.65),(1,1)]; P=[(p.x,p.y) for p in catmull([(a,b,0) for a,b in prof],3)]; bm=bmesh.new(); V=[]
    def at(a,b,ang,inn):
        d=(ang+pi/2+pi)%(2*pi)-pi; g=math.exp(-(d/width)**2); q=r*a*(1+spout*g*a*a)-(thick if inn else 0); x,y=q*cos(ang),q*sin(ang); x*=1-.30*g*a; return(x,y,h*b+pinch*g*a*a+(thick if inn and b<.5 else 0))
    for a,b in P[1:]: V.append([bm.verts.new(at(a,b,2*pi*j/seg,False)) for j in range(seg)])
    for a,b in reversed(P[1:]): V.append([bm.verts.new(at(a,b,2*pi*j/seg,True)) for j in range(seg)])
    for a,b in zip(V,V[1:]):
        for j in range(seg): bm.faces.new((a[j],a[(j+1)%seg],b[(j+1)%seg],b[j]))
    bm.faces.new(V[0]); bm.faces.new(V[-1]); return mesh('saucer',bm,mat,sharp=40)
def flame(at,h=.03,r=.0055,lean=(0,0),mat='fire',wave=.05,turn=0.,flat_=.8):
    """A tongue of fire: full below, drawn out above, and never quite straight."""
    o=lathe([(0,0),(.50,.04),(.88,.13),(1,.24),(.88,.40),(.60,.58),(.34,.75),(.15,.89),(0,1)],18,mat=mat,n=3,sharp=0); o.data.transform(Matrix.Rotation(turn,4,'Z')@Matrix.Diagonal((r,r*flat_,h,1)))
    for v in o.data.vertices: t=v.co.z/h; w=wave*h*t; v.co.x+=lean[0]*t*t+w*sin(5.6*t+turn*3); v.co.y+=lean[1]*t*t+w*.7*cos(4.9*t+turn*5)
    o.data.transform(Matrix.Translation(at)); return o
def spread(s,h,mat,y=-.03,n=12):
    """A wing raised and spread to one side, for small figures h high seen from the front: the arm, two rows of short feathers along it, and long ones below them. s is the side."""
    B=[p*h for p in catmull([(.045,0,.600),(.095,0,.705),(.165,0,.800),(.245,0,.855),(.320,0,.850)],8)]; N=len(B)-1; bm=bmesh.new()
    for k,(cnt,part,w) in enumerate(((n,1,.030),(n-1,.52,.028),(n-2,.27,.026))):
        for i in range(cnt):
            t=.06+.94*i/(cnt-1); j=min(N-1e-6,t*N); p=B[int(j)].lerp(B[int(j)+1],j-int(j)); a=radians(-97+74*t**1.5); l=h*part*(.215+.075*sin(pi*min(1,t*1.05))-.035*t); V=[]
            for q,ww in((0,.55),(.22,.95),(.62,1),(.87,.72),(1,.10)):
                b=a-radians(9)*q; d=Vector((cos(b),0,sin(b))); e=Vector((-d.z,0,d.x)); c=p+d*(l*q); V.append([bm.verts.new((s*g.x,y*h-(.011*k+m)*h,g.z)) for u,m in((-1,.001),(0,.0085),(1,.004)) for g in[c+e*(u*w*ww*h)]])
            for r0,r1 in zip(V,V[1:]):
                for m in range(2): bm.faces.new((r0[m],r0[m+1],r1[m+1],r1[m]))
    me=bpy.data.meshes.new('spread'); bm.to_mesh(me); bm.free(); o=link(bpy.data.objects.new('spread',me),mat)
    if sum(p.normal.y*p.area for p in me.polygons)>0: me.flip_normals()
    creases(o,60); arm=tube([(s*p.x,(y-.036)*h,p.z) for p in B[::4]],lambda t:.017*h*(1-.5*t),6,mat); return join([arm,o])
def sash(mat,turn=pi,n=20):
    """A sash wound twice round the waist of a robed figure of life size; turn pi is only the front half."""
    bm=bmesh.new(); V=[[bm.verts.new((x*cos(-pi+turn*i/n),-.038+y*sin(-pi+turn*i/n),z)) for i in range(n+1)] for z,x,y in((.972,.158,.119),(.982,.169,.131),(1.035,.168,.131),(1.042,.163,.126),(1.049,.168,.131),(1.100,.173,.135),(1.112,.160,.121))]
    for a,b in zip(V,V[1:]):
        for i in range(n): bm.faces.new((a[i],a[i+1],b[i+1],b[i]))
    me=bpy.data.meshes.new('sash'); bm.to_mesh(me); bm.free(); o=link(bpy.data.objects.new('sash',me),mat)
    for p in me.polygons: p.use_smooth=True
    return o
def folk(coat='wool',belt='redwool',budget=1500,head=None,skin='skin',man=True):
    """A person of 1.7 m made light, to be placed many times: its parts, one for each material. head is the colour of the cloth on the head:
    a turban wound round it, or for a woman (man=False) a veil that falls on the shoulders. A man has short hair and a beard."""
    L=[]; share=dict(face=.30,limbs=.12,hair=.10,skirt=.24,tunic=.14,sleeve=.10); HY=-.040
    for o in load(('body','hair','skirt','tunic','sleeve.L','sleeve.R'),'figure-person.blend'):
        o.data=o.data.copy(); o.data.transform(o.matrix_world); o.matrix_world=Matrix(); n=o.name.split('.')[0]; two=[('face',o)]
        if n=='hair' and head and not man: bpy.data.objects.remove(o); continue
        if n=='body': t=o.copy(); t.data=o.data.copy(); link(t); two.append(('limbs',t))
        for k,q in(two if n=='body' else [(n,o)]):
            bm=bmesh.new(); bm.from_mesh(q.data)
            if k=='face': bmesh.ops.delete(bm,geom=[v for v in bm.verts if not(v.co.z>1.30 and abs(v.co.x)<.13)],context='VERTS')
            if k=='limbs': bmesh.ops.delete(bm,geom=[v for v in bm.verts if not(abs(v.co.x)>.235 and v.co.z<.95 or v.co.z<.12)],context='VERTS')
            if k=='hair' and man: bmesh.ops.delete(bm,geom=[v for v in bm.verts if v.co.z<1.415 or v.co.y<-.075 and v.co.z<1.52],context='VERTS')
            bm.to_mesh(q.data); bm.free(); T=sum(len(p.vertices)-2 for p in q.data.polygons); apply(q,'DECIMATE',ratio=min(1,budget*share[k]/max(1,T))); q['mat']=skin if n=='body' else 'hair' if n=='hair' else coat; L.append(q)
    L.append(sash(belt,2*pi,16))
    def round_(P,mat,seg=16,ky=1.18): o=lathe(P,seg,(0,HY,0),mat,n=2); o.data.transform(Matrix.Translation((0,HY,0))@Matrix.Diagonal((1,ky,1,1))@Matrix.Translation((0,-HY,0))); return o
    if head and man: L.append(round_([(.084,1.492),(.101,1.506),(.107,1.535),(.101,1.572),(.074,1.606),(0,1.622)],head,14))
    elif not head: L.append(round_([(.083,1.500),(.088,1.530),(.080,1.568),(.050,1.594),(0,1.604)],'hair',12)); L.append(round_([(.085,1.508),(.091,1.512),(.091,1.528),(.085,1.532)],belt,16)) if man else None
    if man:                                                                         # the beard, from ear to ear
        def f(u,v): a=radians(-80+160*u); k=abs(2*u-1); z=1.409+.066*k**2.2-v*(.072-.030*k**2); w=1-.42*v**2; return Vector((sin(a)*(.077*w),HY-cos(a)*(.106*w+.012*sin(pi*v)),z))
        L.append(cloth(f,12,4,.007,'hair')); L.append(tube([(.030*t,HY-.112+.012*t*t,1.434-.014*t*t) for t in(-1,-.5,0,.5,1)],lambda q:.0055*sin(pi*(.12+.76*q)),5,'hair'))
    if head and not man:                                                            # the veil leaves the face free
        def f(u,v):
            z=1.612-.30*v; t=min(1,v/.30); r=sin(t*pi/2)**.8; low=max(0,(v-.55)/.45); a=radians((8+46*min(1,v/.35)-14*low)+(360-2*(8+46*min(1,v/.35)-14*low))*u); fold=1+.035*low*sin(u*34)
            return Vector((sin(a)*(.098*r+.085*low**1.3)*fold,HY+.004-cos(a)*(.112*r+.050*low**1.3)*fold,z))
        L.append(cloth(f,22,8,.007,head))
    G={}
    for o in L: o.data.transform(Matrix.Scale(1.0625,4)); G.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G.values()]
def relief(h,depth,mat,budget=3600):
    """A cherub as carvers cut it out of a wall: a robed figure h high with face, hair, arms and folds, its wings raised to both sides. It looks to the front (-y); depth says how far it stands out."""
    L=[]; share=dict(face=.36,hand=.09,hair=.12,skirt=.20,tunic=.13)
    def lift(v):                                                                    # the head, bowed over the mercy seat, looks straight ahead on a wall
        t=max(0,min(1,(v.z-1.36)/.10)); a=-radians(22)*t*t*(3-2*t); y,z=v.y,v.z-1.42; v.y,v.z=y*cos(a)-z*sin(a),1.42+y*sin(a)+z*cos(a)
    for o in load(('body','hair','skirt','tunic','sleeve.L','sleeve.R'),'figure-cherub.blend'):
        o.data=o.data.copy(); o.data.transform(o.matrix_world); o.matrix_world=Matrix(); n=o.name.split('.')[0]
        for n in(('face','hand') if n=='body' else (n,)):
            q=o if n!='hand' else L[-1]['twin']; bm=bmesh.new(); bm.from_mesh(q.data)
            if n=='face':
                t=q.copy(); t.data=q.data.copy(); link(t); q['twin']=t
                bmesh.ops.delete(bm,geom=[v for v in bm.verts if not(v.co.z>1.27 and abs(v.co.x)<.13)],context='VERTS')
            if n=='hand': bmesh.ops.delete(bm,geom=[v for v in bm.verts if not(v.co.y<-.16 and .8<v.co.z<1.27)],context='VERTS')
            bmesh.ops.delete(bm,geom=[f for f in bm.faces if f.normal.y>.45 and (n in('face','hair','hand') or f.calc_center_median().y>-.02)],context='FACES')   # what looks at the wall is not needed
            if n in('face','hair'):
                for v in bm.verts: lift(v.co)
            bm.to_mesh(q.data); bm.free(); T=sum(len(p.vertices)-2 for p in q.data.polygons); apply(q,'DECIMATE',ratio=min(1,budget*share.get(n,.05)/max(1,T))); L.append(q)
    for o in L:
        if 'twin' in o: del o['twin']
    L.append(sash(mat))
    top=max(v.co.z for o in L for v in o.data.vertices); k=h*.86/top
    for o in L:
        o.data.transform(Matrix.Diagonal((k*1.08,k*depth,k,1)))
        for p in o.data.polygons: p.use_smooth=True
        o['mat']=mat
    front=min(v.co.y for o in L for v in o.data.vertices); back=.16*k*depth
    for o in L: o.data.transform(Matrix.Translation((0,-back,0)))
    return join(L+[spread(s,h,mat,-.012 if depth>.2 else -.004,14) for s in(1,-1)])
def datepalm(h,mat):
    """A date palm as carvers cut it: a trunk of scales, drooping fronds with their leaflets, and two bunches of dates."""
    P=[(0,0),(.085*h,0),(.078*h,.02*h)]
    for i in range(11): z=(.03+.052*i)*h; r=(.040-.0012*i)*h; P+=[(r*.80,z),(r*1.10,z+.040*h),(r*1.02,z+.050*h)]
    t=lathe(P+[(.030*h,.61*h),(.036*h,.65*h),(0,.68*h)],12,mat=mat,n=0,sharp=30); t.data.transform(Matrix.Diagonal((1,.55,1,1))); bm=bmesh.new()
    for i in range(9):                                                              # every frond: a rib with leaflets on both sides, folded like a roof, and none covering its neighbour
        a=radians(-14+i*26); l=h*(.37+.05*sin(a)); lay=(.012 if i%2 else 0)*h; N=12; Q=[]
        for j in range(N+1): q=j/N; Q.append(Vector((cos(a)*l*q,-(.034+.022*sin(pi*q))*h-lay,.655*h+sin(a)*l*q-(.30*abs(cos(a))+.04)*l*q*q)))
        for j in range(1,N+1):
            u,p=Q[j-1],Q[j]; d=(p-u).normalized(); n=Vector((-d.z,0,d.x)); g=j/N; w=.046*h*min(1,g*3.2)*(1.02-.72*max(0,g-.45)/.55)
            for s in(1,-1): tip=u.lerp(p,.35)+d*(w*.95)+n*(s*w)+Vector((0,.020*h,0)); b=[bm.verts.new(v) for v in(u,p,tip)]; bm.faces.new(b if s<0 else b[::-1])
    me=bpy.data.meshes.new('fronds'); bm.to_mesh(me); bm.free(); f=link(bpy.data.objects.new('fronds',me),mat)
    for p in me.polygons:
        if p.normal.y>0: p.flip()
    D=[]
    for s in(1,-1):
        for k in range(9): D.append(lathe([(0,-.013*h),(.010*h,0),(0,.013*h)],6,(s*(.075+.016*((k%3)-1))*h,-.045*h,(.545-.022*(k//3)-.006*(k%2))*h),mat,n=0,sharp=0))
    return join([t,f]+D)
def horn(at,sx,sy,w,h,out=.35,mat=None,n=10):
    """The horn on the corner of an altar: square below, bending outwards to a blunt tip."""
    bm=bmesh.new(); V=[]
    for i in range(n+1):
        t=i/n; q=w*(1-t)**.62*(.93)+w*.07; c=Vector(at)+Vector((sx*(w/2-q/2+out*w*t**2.2)*1.0,sy*(w/2-q/2+out*w*t**2.2),h*t)); e=q/2; m=min(e*.35,.006*w/.05); V.append([bm.verts.new(c+Vector(p)) for p in((e,e-m,0),(e-m,e,0),(-e+m,e,0),(-e,e-m,0),(-e,-e+m,0),(-e+m,-e,0),(e-m,-e,0),(e,-e+m,0))])
    for a,b in zip(V,V[1:]):
        for j in range(8): bm.faces.new((a[j],a[(j+1)%8],b[(j+1)%8],b[j]))
    bm.faces.new(V[0]); bm.faces.new(V[-1]); return mesh('horn',bm,mat,sharp=40)
def tray(w,d,z0,z1,mat=None,top=False,bottom=True):
    """The four walls of a box, with or without its ends."""
    bm=bmesh.new(); q=[(w/2,d/2),(-w/2,d/2),(-w/2,-d/2),(w/2,-d/2)]; a=[bm.verts.new((x,y,z0)) for x,y in q]; b=[bm.verts.new((x,y,z1)) for x,y in q]
    for i in range(4): bm.faces.new((a[i],a[(i+1)%4],b[(i+1)%4],b[i]))
    if bottom: bm.faces.new(a)
    if top: bm.faces.new(b)
    return mesh('walls',bm,mat,smooth=False)
# The letters of Old Hebrew, as written before the exile: strokes in a square, x to the right.
def _c(x,y,r): return ' '.join(f'{x+r*cos(k*pi/6):.3f},{y+r*sin(k*pi/6):.3f}' for k in range(13))
OLD=dict(zip('אבגדהוזחטיכלמנסעפצקרשת',['0,.8 .75,.5 0,.2;.5,1 .42,0','.15,.05 .5,.0 .62,.2 .6,.95 .3,1 .12,.78 .3,.58 .6,.6','.62,0 .55,1 .1,.55','.55,.0 .55,.95 .05,.45 .55,.4','.62,1 .55,0;0,.98 .62,.95;.02,.72 .6,.68;.05,.46 .58,.42','.5,0 .45,.55 .1,.75 .12,1;.45,.55 .75,.95','.1,.95 .7,.95;.1,.05 .7,.05;.45,.95 .35,.05','.1,1 .08,0;.65,1 .63,0;.1,.9 .65,.9;.1,.52 .65,.52;.1,.14 .65,.14',_c(.42,.5,.42)+';.12,.2 .72,.8;.12,.8 .72,.2','.7,.95 .15,1 .12,.05 .65,.0;.12,.55 .6,.55','.7,1 .55,.45 .35,0;.1,.95 .55,.45;.38,1 .55,.45','.5,1 .1,.2 .35,0 .65,.18','0,.7 .18,1 .3,.65 .45,1 .62,.62 .4,0','.08,.65 .3,1 .55,.62 .3,0','.4,1 .35,0;0,.96 .75,.96;0,.7 .75,.7;0,.44 .75,.44',_c(.4,.5,.36),'.15,.7 .3,1 .6,.9 .5,.3 .25,0','.1,1 .1,0;.1,.7 .4,1 .5,.6 .8,.9',_c(.4,.72,.27)+';.4,1 .36,0','.6,0 .6,1 .1,.72 .6,.5','0,1 .2,.45 .42,.95 .62,.45 .85,1','.05,.1 .7,.9;.05,.9 .7,.1']))
OLD.update({a:OLD[b] for a,b in zip('ךםןףץ','כמנפצ')})
def letters(text,h,width=None,thick=.12):
    """Strokes of a line of Old Hebrew, from right to left, in the plane: lists of points, centred. h is their height."""
    out=[]; x=0
    for ch in text:
        if ch==' ': x-=.45; continue
        if ch=='·': out.append([(x-.1,.45),(x-.1,.55)]); x-=.4; continue
        for st in OLD[ch].split(';'): out.append([(x-.8+float(a.split(',')[0]),float(a.split(',')[1])) for a in st.split()])
        x-=1.02
    k=h if not width else min(h,width/max(.1,-x)); return [[((a-x/2)*k,(b-.5)*k) for a,b in s] for s in out],k*thick
def ribbon(P,w,put,mat='ink'):
    """A flat stroke along the points P (in the plane), laid on a surface by put(x,y) -> point."""
    bm=bmesh.new(); n=len(P); R=[]
    for i in range(n):
        a=Vector(P[max(0,i-1)]).to_2d(); b=Vector(P[min(n-1,i+1)]).to_2d(); d=(b-a); d=d.normalized() if d.length else Vector((1,0)); s=Vector((-d.y,d.x))*w/2; p=Vector(P[i]).to_2d()+(-d*w*.3 if i==0 else d*w*.3 if i==n-1 else Vector((0,0))); R.append((bm.verts.new(put(*(p+s))),bm.verts.new(put(*(p-s)))))
    for a,b in zip(R,R[1:]): bm.faces.new((a[0],b[0],b[1],a[1]))
    return mesh('stroke',bm,mat,smooth=False)
def print_(text,size,M,mat='ink',font='Inter',flat=True,align='CENTER',spacing=1,thick=0,res=2):
    """A line set in one of Blender's own free fonts (SIL Open Font License), in the plane, moved by the matrix M."""
    path=os.path.join(bpy.utils.resource_path('LOCAL'),'datafiles','fonts',{'Inter':'Inter.woff2','Hebrew':'NotoSansHebrew-Regular.woff2'}[font]); c=bpy.data.curves.new('t','FONT'); c.font=bpy.data.fonts.load(path,check_existing=True); c.body=text[::-1] if font=='Hebrew' else text; c.size=size; c.align_x=align; c.resolution_u=res; c.space_character=spacing; c.extrude=thick
    o=bpy.data.objects.new('t',c); bpy.context.scene.collection.objects.link(o); bpy.context.view_layer.update(); me=bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get())); bpy.data.objects.remove(o); me.materials.clear(); me.transform(M)
    for a in [x.name for x in me.attributes if x.name not in('position','.edge_verts','.corner_vert','.corner_edge','sharp_face')]:
        try: me.attributes.remove(me.attributes[a])
        except Exception: pass
    return link(bpy.data.objects.new('t',me),mat)
def rough(o,amount,size,seed=0,flat=False):
    """Moves the points of o a little, as if hewn or worn."""
    from mathutils import noise as N
    for v in o.data.vertices: n=N.noise_vector(v.co/size+Vector((seed*7.3,seed*3.1,0)))+N.noise_vector(v.co/size*2.7+Vector((0,seed,5)))*.4; v.co+=v.normal*n.x*amount if not flat else n*amount
    return o
def fine(o,cuts=1,levels=0):
    if cuts: bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.subdivide_edges(bm,edges=bm.edges,cuts=cuts,use_grid_fill=True); bm.to_mesh(o.data); bm.free()
    if levels: apply(o,'SUBSURF',levels=levels)
    return o
def write(text,h,put,width=None,mat='ink',thick=.12):
    S,w=letters(text,h,width,thick); return join([ribbon(s,w,put,mat) for s in S])
def loft(rings,mat=None,ends=(True,True),smooth=True,sharp=35,closed=True):
    """A skin over rings of points, each with the same number of them; closed rings go round."""
    bm=bmesh.new(); V=[[bm.verts.new(p) for p in r] for r in rings]; n=len(V[0]); m=n if closed else n-1
    for a,b in zip(V,V[1:]):
        for j in range(m): bm.faces.new((a[j],a[(j+1)%n],b[(j+1)%n],b[j]))
    if closed and ends[0]: bm.faces.new(V[0])
    if closed and ends[1]: bm.faces.new(V[-1])
    return mesh('loft',bm,mat,smooth,sharp)
def rock(at,s,seed,mat='stone',rough_=.2,flat=.75,detail=4):
    """A stone about s across, with its middle at the point at."""
    bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=detail,radius=1); o=mesh('rock',bm,mat,sharp=0); rough(o,rough_,.9,seed); r=random.Random(seed); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(r.uniform(0,6),4,'Z')@Matrix.Diagonal((s/2,s/2*r.uniform(.7,1),s/2*flat,1))); return o
def lobed(outline,veins,seed,mat):
    """A leaf with lobes, lying in x,y with its tip at +y, 1 long; its stalk comes in at the origin. outline: (degrees from the tip, distance); veins: where the main veins run, lower than the blade."""
    r=random.Random(seed); bm=bmesh.new(); O=[(radians(a),q*(1+r.uniform(-.03,.03))) for a,q in outline]; O=O+[(-a,q*(1+r.uniform(-.03,.03))) for a,q in reversed(O[1:])]; n=len(O); V=[radians(s*v) for v in veins for s in(1,-1)]; d=r.uniform(.12,.24); tw=r.uniform(-.10,.10)
    def p(a,q): x,y=q*sin(a),q*cos(a); return Vector((x,y,-d*q*q*(.5+.5*cos(a))-.16*x*x+tw*x*y+.055*q*min(1,min(abs(a-v) for v in V)*3.2)+.018*sin(a*11+seed)*q*q))
    c=bm.verts.new((0,0,0)); R=[[bm.verts.new(p(a,q*f*(1 if f==1 else .96+.04*f))) for a,q in O] for f in(.34,.68,1)]
    for i in range(n): bm.faces.new((R[0][i],c,R[0][(i+1)%n]))
    for A,B in zip(R,R[1:]):
        for i in range(n): j=(i+1)%n; bm.faces.new((B[i],A[i],A[j],B[j]))
    return mesh('leaf',bm,mat,sharp=0)
def flatgrain(o,scale):
    """Lays the picture of a material from above, as on ground."""
    a=o.data.attributes['grain'] if 'grain' in o.data.attributes else o.data.attributes.new('grain','FLOAT_VECTOR','POINT')
    for v,g in zip(o.data.vertices,a.data): g.vector=(v.co.x*scale,v.co.y*scale,0)
    return o
def straws(n,place,length=(.08,.22),r=.0014,seed=1,mat='straw'):
    """Loose stalks: place(random) gives the middle and the direction of each."""
    R=random.Random(seed); bm=bmesh.new()
    for _ in range(n):
        c,d=place(R); d=Vector(d).normalized(); L0=R.uniform(*length); a=d.orthogonal().normalized(); b=d.cross(a); bend=(a*R.uniform(-1,1)+b*R.uniform(-1,1))*L0*.12; P=[Vector(c)-d*L0/2,Vector(c)+bend,Vector(c)+d*L0/2]; q=r*R.uniform(.7,1.3); V=[[bm.verts.new(p+a*q*cos(t)+b*q*sin(t)) for t in(0,2.09,4.19)] for p in P]
        for u,v in zip(V,V[1:]):
            for j in range(3): bm.faces.new((u[j],u[(j+1)%3],v[(j+1)%3],v[j]))
    return mesh('straws',bm,mat,sharp=0)
def bar(P,w,h,mat=None,up=(0,0,1),bevel=.12,taper=None):
    """A squared timber along a path, its grain along it; w across, h along up."""
    P=[Vector(p) for p in P]; F=frames(P,False,up); b=min(w,h)*bevel; bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); V=[]; L=0; _n[0]+=1; z=_n[0]*.43%1; q=[(1,-1,0,b),(1,1,0,-b),(1,1,-b,0),(-1,1,b,0),(-1,1,0,-b),(-1,-1,0,b),(-1,-1,b,0),(1,-1,-b,0)]
    for i,(p,(s,u)) in enumerate(zip(P,F)):
        L+=(p-P[i-1]).length if i else 0; k=taper(i/(len(P)-1)) if taper else 1; row=[]
        for sx,sy,dx,dy in q: x,y=(sx*w/2+dx)*k,(sy*h/2+dy)*k; v=bm.verts.new(p+s*x+u*y); v[G]=(x+z,L+z*3,y+z*.5); row.append(v)
        V.append(row)
    for a,b_ in zip(V,V[1:]):
        for j in range(8): bm.faces.new((a[j],a[(j+1)%8],b_[(j+1)%8],b_[j]))
    bm.faces.new(V[0]); bm.faces.new(V[-1]); return mesh('bar',bm,mat,sharp=40)
def cut(o,c,how='DIFFERENCE'):
    """Cuts the solid c out of o (or keeps only what they share)."""
    active(o); q=o.modifiers.new('b','BOOLEAN'); q.object=c; q.operation=how; q.solver='EXACT'; bpy.ops.object.modifier_apply(modifier='b'); o.select_set(False); bpy.data.objects.remove(c); return o
def bring(blend,M,most,steps=None,skip=(),**k):
    """A finished model as a part of a larger one: joined by material and made lighter; M places it."""
    with bpy.data.libraries.load(os.path.join(BUILD,blend+'.blend')) as (a,b): b.objects=a.objects
    G={}; new_=[o for o in b.objects if o is not None and o.type=='MESH' and len(o.data.polygons) and o['mat'] not in skip and (steps is None or o['step'] in steps)]
    for o in new_: bpy.context.scene.collection.objects.link(o)
    bpy.context.view_layer.update()                 # only now does Blender know where a loaded object stands
    at={o.name:o.matrix_world.copy() for o in new_}
    for o in new_: bpy.context.scene.collection.objects.unlink(o)
    for o in new_:
        m,W=o['mat'],at[o.name]; o.data=o.data.copy(); o.data.transform(W); o.matrix_world=Matrix()
        if W.determinant()<0: o.data.flip_normals()
        link(o,m); G.setdefault(m,[]).append(o)
    T=lambda o: sum(len(p.vertices)-2 for p in o.data.polygons); L=[join(g) for g in G.values()]; all_=sum(map(T,L))
    for o in L:
        if all_>most: apply(o,'DECIMATE',ratio=max(.02,most/all_))
        o.data.transform(M)
        for a,v in k.items(): o[a]=v
    return L
def even(o,n):
    """Cuts every edge longer than n, so that light can change along it."""
    bm=bmesh.new(); bm.from_mesh(o.data)
    for _ in range(7):
        bmesh.ops.triangulate(bm,faces=[f for f in bm.faces if len(f.verts)>3]); e=[e for e in bm.edges if e.calc_length()>n]
        if not e: break
        bmesh.ops.subdivide_edges(bm,edges=e,cuts=1)
    bmesh.ops.triangulate(bm,faces=[f for f in bm.faces if len(f.verts)>3]); bm.to_mesh(o.data); bm.free(); creases(o,30); return o      # new edges are smooth until told otherwise
def cloth(f,n,m,thick=.003,mat='linen',scale=1):
    """A sheet: f(u, v) -> point, u and v from 0 to 1."""
    bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); V=[]
    for i in range(n+1):
        r=[]
        for j in range(m+1): v=bm.verts.new(f(i/n,j/m)); v[G]=(i/n*scale,j/m*scale,0); r.append(v)
        V.append(r)
    for a,b in zip(V,V[1:]):
        for j in range(m): bm.faces.new((a[j],b[j],b[j+1],a[j+1]))
    o=mesh('cloth',bm,mat,sharp=0)
    if thick: apply(o,'SOLIDIFY',thickness=thick)
    return o
def load(name,blend,**k):
    """Objects of another .blend, as copies."""
    with bpy.data.libraries.load(os.path.join(BUILD,blend)) as (a,b): b.objects=[n for n in a.objects if n in name]
    for o in b.objects: link(o,**k)
    bpy.context.view_layer.update(); return b.objects
def heaven(k,oval,z,foot,r,cloudmat,firemat,seed=5):
    """The pillar of cloud that rises from foot (x, y, z) and spreads at the height z over all that lies in the oval (x, y, half its width,
    half its depth), and the pillar of fire that stands there by night. k is the size of the billows. The parts cloud, pillar and fire
    are seen through; the app shows the pillar by day and the fire by night."""
    from mathutils import noise as NZ
    R=random.Random(seed); cx,cy,rx,ry=oval; fx,fy,fz=foot
    def billows(B,part,voxel):
        put(step=0,mat=cloudmat,part=part,rise=True); L=[]
        for i,(x,y,h,q,flat) in enumerate(B):
            bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=3,radius=q,location=(0,0,0)); o=bpy.context.object; o.data.transform(Matrix.Diagonal((1,1,flat,1)))
            for v in o.data.vertices: v.co*=1+.20*NZ.noise(v.co/(k*.62)+Vector((i*3.1,0,0)))+.10*NZ.noise(v.co/(k*.25)+Vector((0,i*3.1,0)))
            o.data.transform(Matrix.Translation((x,y,h))); L.append(link(o,cloudmat))
        c=join(L); apply(c,'REMESH',mode='VOXEL',voxel_size=voxel,use_smooth_shade=True); apply(c,'SMOOTH',factor=.5,iterations=2)
        bm=bmesh.new(); bm.from_mesh(c.data); left=set(bm.verts); loose=[]      # drops that hang alone in the air go
        while left:
            f=[left.pop()]; isle=[]
            while f:
                v=f.pop(); isle.append(v)
                for e in v.link_edges:
                    w=e.other_vert(v)
                    if w in left: left.remove(w); f.append(w)
            loose.append(isle)
        most=max(map(len,loose)); bmesh.ops.delete(bm,geom=[v for L_ in loose if len(L_)<most*.05 for v in L_],context='VERTS'); bm.to_mesh(c.data); bm.free(); c['bake']='air'
        for p in c.data.polygons: p.use_smooth=True
        for a in ('mat','step','part','rise','alone'): c[a]=dict(mat=cloudmat,step=0,part=part,rise=True,alone=False)[a]
        return c
    # A broad, uneven layer with ragged edges, higher and lower like a sky full of cloud, and small shreds above and below it.
    wave=lambda x,y:NZ.noise((x/(k*4.2),y/(k*4.2),seed))*k*1.15; edge=lambda a:1.06+.30*NZ.noise((cos(a)*1.7,sin(a)*1.7,seed+3.3))
    n=int(rx*ry/(k*k)*2.4); B=[]
    for i in range(n):
        q=sqrt((i+.5)/n); a=i*2.39996+R.uniform(-.25,.25); e=edge(a); x,y=cx+rx*q*e*cos(a),cy+ry*q*e*sin(a); B.append((x,y,z+wave(x,y)+R.uniform(-.25,.25)*k,k*(1.0-.45*q**3)*R.uniform(.62,1.22),.56))
    for i in range(int(n*.8)):
        q=sqrt(R.random()); a=R.uniform(0,2*pi); e=edge(a)*1.10; x,y=cx+rx*q*e*cos(a),cy+ry*q*e*sin(a); up=R.random()<.55; B.append((x,y,z+wave(x,y)+k*(R.uniform(.45,.95) if up else -R.uniform(.20,.50)),k*R.uniform(.26,.52),.62))
    billows(B,'cloud',k*.17); B=[]; top=z+wave(fx,fy); m=int((top-fz)/(r*.55))
    for i in range(m+1):
        t=i/m; w=r*(1.04+.15*sin(t*13+1)-.10*t); B.append((fx+R.uniform(-.25,.25)*r,fy+R.uniform(-.25,.25)*r,fz+r*.7+(top-fz-r*.7)*t,w,.85))
    billows(B,'pillar',max(r*.16,k*.09))
    put(step=0,mat=firemat,part='fire',rise=True); h=z-fz-k*.1; N=lambda x,y,q:NZ.noise((x,y,q))
    def fire(u,v):
        a=2*pi*u; c,s=cos(a),sin(a); w=r*.92*(1-.22*v)*(1+.40*N(c*1.5,s*1.5,v*h/r*.42)+.26*N(c*3.4+5,s*3.4,v*h/r*.8))*min(1,.25+(1-v)*6)*min(1,.60+v*9)
        return Vector((fx+c*w+.30*r*N(v*h/r*.20,2,7),fy+s*w+.30*r*N(v*h/r*.20,9,1),fz+h*v))
    o=cloth(fire,60,int(h/r*11),0,firemat); o['bake']='air'; put(part='')
    return o
def centre():
    """Moves all so that its middle stands over the origin, where the app looks."""
    bpy.context.view_layer.update(); O=[o for o in bpy.context.scene.objects if o.type=='MESH']; P=[o.matrix_world@Vector(c) for o in O for c in o.bound_box]; d=Vector([-(min(p[k] for p in P)+max(p[k] for p in P))/2 for k in(0,1)]+[0])
    for o in O: o.matrix_world=Matrix.Translation(d)@o.matrix_world
def save(name):
    bpy.ops.wm.save_as_mainfile(filepath=os.path.join(BUILD,name+'.blend'))
    T=lambda o: sum(len(p.vertices)-2 for p in o.data.polygons); print('MOST',sorted(((T(o),o.name) for o in bpy.data.objects if o.type=='MESH'),reverse=True)[:14])
    print('SAVED',name,len(bpy.data.objects),'objects',sum(len(p.vertices)-2 for o in bpy.data.objects if o.type=='MESH' for p in o.data.polygons),'triangles')
