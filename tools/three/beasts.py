"""A lion, a horse and an ox as statues or animals, for the larger objects; each looks towards -y and stands on z = 0."""
from kit import *
from mathutils.bvhtree import BVHTree
def form(balls,limbs,mat,keep,voxel=.016,grid=.045,soft=3,name='beast'):
    d=bpy.data.metaballs.new(name); d.resolution=grid; d.threshold=.35; O=bpy.data.objects.new(name,d); bpy.context.scene.collection.objects.link(O)
    def ball(x,y,z,r,sx=1,sy=1,sz=1): e=d.elements.new(); e.type='ELLIPSOID'; e.co=(x,y,z); e.radius=r*1.55; e.size_x,e.size_y,e.size_z=sx,sy,sz
    for b in balls: ball(*b)
    for P,n in limbs:
        for (a,ra),(b,rb) in zip(P,P[1:]):
            for i in range(n+1): p=Vector(a).lerp(Vector(b),i/n); ball(*p,ra+(rb-ra)*i/n)
    bpy.context.view_layer.update(); me=bpy.data.meshes.new_from_object(O.evaluated_get(bpy.context.evaluated_depsgraph_get())); bpy.data.objects.remove(O); o=link(bpy.data.objects.new('body',me),mat); apply(o,'REMESH',mode='VOXEL',voxel_size=voxel,use_smooth_shade=True); apply(o,'SMOOTH',factor=.5,iterations=soft)
    for v in o.data.vertices: v.co.z=max(v.co.z,0)
    fine_=BVHTree.FromObject(o,bpy.context.evaluated_depsgraph_get()); T=sum(len(p.vertices)-2 for p in o.data.polygons); apply(o,'DECIMATE',ratio=min(1,keep/T)); return o,fine_
def both(P): return [[((s*a[0],a[1],a[2]),r) for a,r in P] for s in(1,-1)]
def lock(mat,l=.19,w=.066,bend=.55,n=8,t=.024,sides=8):
    """A lock of a mane: its root at the origin, running along -z, its back towards -y."""
    R=[]
    for i in range(n+1):
        q=i/n; W=w/2*(sin(pi*min(1,.28+.72*q))**.8 if q<1 else .05)+.002; x=bend*l*.22*sin(q*4.4); y=-.35*t*sin(pi*q); R.append([(x+W*cos(a),y-max(0,sin(a))*t*(1-.5*q)+.004*min(0,sin(a)),-l*q) for a in[2*pi*k/sides for k in range(sides)]])
    return loft(R,mat,sharp=0)
def lay(src,tree,at,way,tilt=.12,k=1,lift=-.004):
    """Lays a lock on the surface nearest to a point, pointing along the way."""
    p,n,_,_=tree.find_nearest(Vector(at)); way=Vector(way); z=-(way-n*way.dot(n)).normalized(); x=(-n).cross(z); return Matrix.Translation(p+n*lift)@Matrix((x,-n,z)).transposed().to_4x4()@Matrix.Rotation(-tilt,4,'X')@Matrix.Scale(k,4)
def eye(at,out,r,mat,lid=True):
    L=[lathe([(0,r*.85),(r*.55,r*.66),(r*.95,0)],14,mat=mat,n=2,sharp=0)]; M=stand(at,out); L[0].data.transform(M)
    if lid: L.append(tube([M@Vector((r*1.25*cos(a),r*.85*sin(a),.1*r)) for a in[2*pi*i/16 for i in range(16)]],r*.24,5,mat,closed=True))
    return L
def lion(mat='gold',keep=6500,seed=3,locks=1,fine_=8):
    R=random.Random(seed)
    balls=[(0,.60,.800,.200,.86,1,1),(0,.36,.765,.188,.86,1,.98),(0,.10,.745,.210,.86,1,1),(0,-.16,.750,.245,.84,1,1.06),(0,-.38,.795,.245,.80,1,1.10),(0,-.54,.90,.19,.9,1,1.05),(0,-.64,1.00,.165,.95,1,1),
      (0,-.755,1.090,.128,1.0,1,.98),(0,-.79,1.140,.080,1.30,.9,.7),(0,-.900,1.050,.066,1.05,1.1,.95),(0,-.965,1.040,.050,1.15,.9,.95),(0,-.925,.972,.044,1.05,1.1,.75),
      *[(s*.060,-.845,1.150,.030) for s in(1,-1)],*[(s*.040,-.985,1.022,.036,1,1,1.05) for s in(1,-1)],*[(s*.080,-.80,1.050,.058) for s in(1,-1)]]
    limbs=[]
    limbs+=[(P,6) for P in both([((.135,-.40,.76),.150),((.155,-.35,.55),.088),((.150,-.375,.34),.054),((.150,-.385,.16),.044),((.150,-.42,.075),.050),((.150,-.47,.050),.044)])]
    limbs+=[(P,6) for P in both([((.120,.60,.79),.175),((.150,.47,.56),.112),((.150,.57,.40),.058),((.148,.675,.28),.040),((.148,.655,.14),.038),((.148,.60,.070),.046),((.148,.54,.046),.042)])]
    for s in(1,-1):
        for k in(-1.5,-.5,.5,1.5): balls+=[(s*.150+k*.031,-.530+.010*abs(k),.034,.0205,.85,1.3,1),(s*.148+k*.030,.480+.010*abs(k),.033,.0200,.85,1.3,1)]
    o,T=form(balls,limbs,mat,keep,.011,.032,2,'lion'); L=[o]; at=lambda x,z:T.ray_cast(Vector((x,-1.6,z)),Vector((0,1,0)),2)[0]
    for s in(1,-1):
        L+=eye(at(s*.060,1.113)+Vector((-s*.002,.004,0)),(s*.45,-1,.05),.0190,mat); L.append(tube([at(s*x,z)+Vector((0,-.001,0)) for x,z in((.022,1.118),(.040,1.140),(.066,1.146),(.090,1.132))],lambda t:.010*(1-.5*abs(2*t-1)),6,mat)); L.append(lathe([(0,0),(.008,.001),(.010,.003)],10,mat=mat,n=0)); L[-1].data.transform(stand(at(s*.014,1.052)+Vector((0,-.002,0)),(s*.5,-1,0)))
        EM=Matrix.Translation((s*.108,-.745,1.165))@Matrix.Rotation(s*.50,4,'Y')@Matrix.Rotation(-s*.25,4,'Z'); L.append(loft([[EM@Vector((.052*w*cos(a),-.010*(w>.3)*(1-q)*0+.016*w*sin(a)+(.016*w*(1-cos(a)**2) if sin(a)<0 else 0),.105*q)) for a in[2*pi*k/16 for k in range(16)]] for q,w in((0,.75),(.25,.98),(.5,1.02),(.72,.86),(.88,.58),(.97,.28),(1,.03))],mat,sharp=0))
        L.append(tube([at(s*x,z)+Vector((0,-.001,0)) for x,z in((.001,1.022),(.003,1.006),(.022,.990),(.044,.990),(.062,1.000))],.0034,5,mat))
    L.append(loft([[at(x*w,z)+Vector((0,-d,0)) for x in(-1,-.5,0,.5,1)]+[at(x*w,z)+Vector((0,.01,0)) for x in(1,0,-1)] for z,w,d in((1.026,.006,.004),(1.040,.018,.008),(1.056,.028,.010),(1.066,.026,.006))],mat,sharp=30))          # nose
    TP=catmull([(0,.790,.90),(0,.90,.86),(.02,.965,.68),(.04,.960,.46),(.05,.985,.30)],8); L.append(tube(TP,lambda t:.030-.014*t,9,mat)); L.append(lathe([(0,-.20),(.018,-.15),(.036,-.08),(.040,-.03),(.026,.03),(.014,.06)],14,(.055,1.0,.34),mat,sharp=0))
    if locks:                                                                        # the mane: locks in rows from the breast to the face
        M=[]; ax=[Vector((0,-.24,.80)),Vector((0,-.45,.90)),Vector((0,-.60,1.00)),Vector((0,-.745,1.07))]; rows=12
        for j in range(rows):
            q=j/(rows-1); c=catmull(ax,10); c=c[min(len(c)-1,int(q*(len(c)-1)))]; n=int((22-6*q)*locks)
            for i in range(n):
                a=2*pi*(i+.5*(j%2))/n+R.uniform(-.06,.06); d=Vector((sin(a),0,cos(a))); d=(d+Vector((0,-.25-.55*q,-.30*q if cos(a)>0 else 0))).normalized()
                if q>.93 and cos(a)<-.55: pass
                h,nn,_,_=T.ray_cast(c+d*.6,-d,.6)
                if h is None or (h.y<-.815 and h.z<1.19) or h.y<-.86 or h.z<.50 or h.y>-.02: continue
                M.append(lay(None,T,h,Vector((sin(a)*.55,1.0-.35*abs(sin(a)),-.55-.5*(cos(a)<0))),.22,R.uniform(.85,1.2)*(1.05-.35*q)))
        L.append(copies(lock(mat,n=fine_-(fine_<8),sides=fine_),M))
    return join(L)
def horse(mat='horsehide',hair='horsehair',keep=7000,seed=2,stride=0):
    """A light horse, 1.38 m at the withers; stride lifts one foreleg."""
    R=random.Random(seed)
    balls=[(0,.64,1.085,.215,.95,1,1.0),(0,.48,1.045,.230,.98,1,1),(0,.24,1.000,.240,1.0,1,1),(0,.0,.985,.250,.98,1,1.02),(0,-.25,1.005,.250,.92,1,1.04),(0,-.46,1.055,.220,.90,1,1.06),(0,-.34,1.255,.100,.55,1.5,1),(0,-.60,1.05,.130,1.05,1,1),
      (0,-1.000,1.705,.083,.95,1,1),(0,-1.065,1.640,.088,.92,1,1),(0,-1.140,1.545,.078,.88,1,1),(0,-1.215,1.440,.062,.86,1,1),(0,-1.275,1.355,.055,.92,1,1),(0,-1.305,1.305,.052,1.0,1,1),(0,-1.075,1.550,.066,.9,1,1)]+[(s*.030,-1.040,1.535,.055,.6,1.1,1.1) for s in(1,-1)]
    limbs=[([((0,-.52,1.14),.190),((0,-.68,1.32),.150),((0,-.83,1.50),.118),((0,-.94,1.64),.096)],8)]
    for s in(1,-1):
        l=stride if s>0 else 0
        limbs.append(([((s*.120,-.44,.92),.140),((s*.130,-.47-.05*l,.70),.082),((s*.125,-.475-.20*l,.50+.06*l),.052),((s*.125,-.475-.24*l,.455+.07*l),.046),((s*.125,-.470-.06*l,.20+.16*l),.032),((s*.125,-.475-.02*l,.145+.16*l),.036),((s*.125,-.515+.03*l,.085+.14*l),.032)],7))
        limbs.append(([((s*.120,.58,.98),.190),((s*.140,.49,.74),.115),((s*.138,.63,.535),.060),((s*.136,.675,.475),.050),((s*.134,.640,.21),.034),((s*.134,.630,.150),.037),((s*.134,.585,.085),.033)],7))
    o,T=form(balls,limbs,mat,keep,.012,.034,2,'horse'); L=[o]
    at=lambda p,d:T.ray_cast(Vector(p)-Vector(d).normalized()*.3,Vector(d).normalized(),.5)[0] or Vector(p)
    for s in(1,-1):
        L+=[q for q in eye(at((s*.060,-1.075,1.622),(-s,.45,0))+Vector((-s*.004,.001,0)),(s,-.45,.05),.0175,hair)]
        EM=Matrix.Translation((s*.052,-.975,1.765))@Matrix.Rotation(s*.20,4,'Y')@Matrix.Rotation(.15,4,'X')@Matrix.Rotation(s*.3,4,'Z'); L.append(loft([[EM@Vector((.030*w*cos(a),.012*w*sin(a)+(.014*w if sin(a)>0 else 0),.125*q)) for a in[2*pi*k/12 for k in range(12)]] for q,w in((0,.7),(.25,1.05),(.55,.95),(.8,.55),(1,.05))],mat,sharp=0))
        n=at((s*.030,-1.322,1.335),(-s*.5,1,0)); q=lathe([(0,.001),(.008,.002),(.012,.005)],10,mat=hair,n=0); q.data.transform(stand(n,(s*.55,-1,.1),0)@Matrix.Diagonal((.8,1.4,1,1))); L.append(q); L.append(tube([at((s*x,y,z),(-s*.4,1,.1)) for x,y,z in((.004,-1.34,1.283),(.025,-1.325,1.280),(.045,-1.295,1.290),(.052,-1.262,1.305))],.0028,5,hair))
        for x,y,z,a in((s*.125,-.520+(.03*stride if s>0 else 0),.14*stride if s>0 else 0,.35*stride if s>0 else 0),(s*.134,.580,0,0)): q=lathe([(0,0),(.054,0),(.056,.008),(.042,.082),(0,.086)],18,mat=hair,n=2); q.data.transform(Matrix.Translation((x,y,z))@Matrix.Rotation(a,4,'X')@Matrix.Diagonal((.92,1.12,1,1))); L.append(q)
    M=[]; crest=catmull([Vector((0,-.36,1.36)),Vector((0,-.56,1.45)),Vector((0,-.74,1.59)),Vector((0,-.88,1.735)),Vector((0,-.975,1.80))],8)
    lk=lock(hair,.27,.055,.35,6,.018,6)
    for i,c in enumerate(crest):
        for s in(1,-1): M.append(lay(None,T,c+Vector((s*.02,0,-.01)),Vector((s*.45,.10+R.uniform(-.1,.1),-1)),.10,R.uniform(.72,1.0)*(1-.25*(i/len(crest))),-.002))
    for k in range(5): M.append(Matrix.Translation((R.uniform(-.02,.02),-1.0-.012*k,1.775))@Matrix.Rotation(-.9+.06*k,4,'X')@Matrix.Rotation(R.uniform(-.3,.3),4,'Z')@Matrix.Scale(.62,4))
    L.append(copies(lk,M))
    for k in range(13):
        a=2*pi*k/13; r=.030; L.append(tube(catmull([(r*.4*cos(a),.83,1.20+r*.3*sin(a)),(r*.8*cos(a),.935,1.165+r*sin(a)),(r*1.6*cos(a),.985+r*sin(a),.98),(r*2.0*cos(a),.985+1.5*r*sin(a),.74),(r*1.0*cos(a+.3),.975+r*sin(a),.44+.05*R.random())],5),lambda t:.020*(1-.75*t*t)+.002,6,hair))
    G={}
    for o in L: G.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G.values()]
SEA=None
def cattle(body='oxhide',keep=.085):
    """The ox of the Sea of bronze as a living animal: its parts, one for each material."""
    src=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'sea.py'),encoding='utf-8').read(); src=src[src.index('def ox'):src.index('B=1.40')].replace("return join(L)","return L").replace("+.004,14,'bronze'))      # horns","+.004,14,'horn'))").replace("'bronze',size=(.62,1.35,1)","'horsehair',size=(.62,1.35,1)").replace("e=lathe([(0,.020),(.012,.016),(.021,0)],16,mat='bronze'","e=lathe([(0,.020),(.012,.016),(.021,0)],16,mat='horsehair'").replace("'bronze'","'%s'"%body); g=dict(globals()); exec(src,g); G={}
    for o in g['ox'](): G.setdefault(o['mat'],[]).append(o)
    return [join(x) for x in G.values()]
