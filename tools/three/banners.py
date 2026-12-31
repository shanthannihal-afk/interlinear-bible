"""The twelve tribes and Levi: their numbers in Numbers 2, their place, and the banners that Numbers Rabbah 2:7 gives them."""
from kit import *
import json
HERE=os.path.dirname(os.path.abspath(__file__)); SIGNS=json.load(open(HERE+'/../../android-app/app/src/main/assets/three/signs.json',encoding='utf-8'))
# tribe: men counted, cloth, sign, colour of the sign
TRIBES=dict(judah=(74600,'judah','lion','b_gold'),issachar=(54400,'issachar','sky','b_gold'),zebulun=(57400,'zebulun','ship','b_navy'),
  reuben=(46500,'reuben','mandrake','b_gold'),simeon=(59300,'simeon','city','b_gold'),gad=(45650,'gad','tents','b_gold'),
  ephraim=(40500,'joseph','ox','b_gold'),manasseh=(32200,'joseph','wild','b_gold'),benjamin=(35400,'benjamin','wolf','b_ink'),
  dan=(62700,'dan','snake','b_gold'),asher=(41500,'asher','olive','b_ink'),naphtali=(53400,'naphtali','hind','b_ink'))
assert sum(v[0] for v in TRIBES.values())==603550
MIXED=['reuben','simeon','white','judah','issachar','zebulun','dan','gad','naphtali','asher','joseph','reuben']
def sign(name,size,M,mat):
    """A sign as flat shapes, size high, in the plane x, z looking to the front."""
    out=[]
    for shape in SIGNS[name]:
        c=bpy.data.curves.new('sign','CURVE'); c.dimensions='2D'; c.fill_mode='BOTH'
        for r in shape:
            s=c.splines.new('POLY'); n=len(r)//2; s.points.add(n-1); s.use_cyclic_u=True
            for i in range(n): s.points[i].co=((r[2*i]/1000-.5)*size,(.5-r[2*i+1]/1000)*size,0,1)
        o=bpy.data.objects.new('sign',c); bpy.context.scene.collection.objects.link(o); bpy.context.view_layer.update(); me=bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get())); bpy.data.objects.remove(o); me.materials.clear()
        for a in [x.name for x in me.attributes if x.name not in ('position','.edge_verts','.corner_vert','.corner_edge','sharp_face')]:
            try: me.attributes.remove(me.attributes[a])
            except Exception: pass
        q=link(bpy.data.objects.new('sign',me),mat); q.data.transform(M@Matrix.Rotation(pi/2,4,'X')); out.append(q)
    return join(out)
def banner(cloth_,name,mat,w,h,top,r,back=True,foot=0.):
    """A pole with a cross-bar and a cloth that hangs from it with a sign on both sides. top is where the bar is."""
    wave=lambda x,z:.045*w*sin(x/w*5.2+.8)*(1-(z-(top-h))/h)*.9+.012*w*sin(x/w*13+z/h*4); L=[]
    tube([(0,.03*w,foot),(0,.03*w,top+.10*h)],r,8,'wood'); tube([(-w*.55,.0,top),(w*.55,.0,top)],r*.7,8,'wood')
    lathe([(0,0),(r*2.2,r),(r*1.4,r*3),(r*1.8,r*4),(0,r*9)],10,(0,.03*w,top+.10*h),'b_gold',n=0)
    def strip(x0,x1,z0,z1,m,n=10,k=8): return cloth(lambda u,v:Vector((x0+(x1-x0)*u,wave(x0+(x1-x0)*u,z1+(z0-z1)*v)-.01*w,z1+(z0-z1)*v)),n,k,.02*w,m)
    if cloth_=='benjamin':
        for i,c in enumerate(MIXED): strip(-w/2+w*i/12,-w/2+w*(i+1)/12,top-h,top,'b_'+c,2)
    elif cloth_=='levi':
        for i,c in enumerate(('white','black','reuben')): strip(-w/2+w*i/3,-w/2+w*(i+1)/3,top-h,top,'b_'+c,4)
    elif cloth_=='gad':
        for i in range(16): strip(-w/2+w*i/16,-w/2+w*(i+1)/16,top-h,top,'b_'+('gad' if i%2 else 'black'),2)
    else: strip(-w/2,w/2,top-h,top,'b_'+cloth_)
    n=9; cloth(lambda u,v:Vector(((u-.5)*w,wave((u-.5)*w,top-h)-.01*w,top-h-v*.055*h)),24,1,.02*w,'b_gold')
    for turn in (0,1):
        o=sign(name,min(w*.86,h*.80),Matrix.Translation((0,0,top-h*.52)),mat); even(o,w/9)
        for v in o.data.vertices: v.co.y=wave(v.co.x,v.co.z)-.01*w+(.022*w if turn else -.022*w)
        if turn: o.data.flip_normals()
