# Precious stones of the Bible, one model each: gems.py -- gem-emerald ... A rough piece as it is found, a polished stone, and one set in a gold ring, which also shows how large they are.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
name=sys.argv[sys.argv.index('--')+1]; g=name[4:]; new(); R=random.Random(sum(map(ord,g))); put(step=0,mat=g)
def crystal(at,d,r,l,mat=None,sides=6,tip=.8,wide=1,flat=False,turn=None,taper=.0):
    """A prism that ends in a pyramid of uneven faces, or bluntly."""
    bm=bmesh.new(); a0=R.uniform(0,1) if turn is None else turn; q=[Vector((cos(a0+2*pi*k/sides)*r*R.uniform(.86,1.1),sin(a0+2*pi*k/sides)*r*wide*R.uniform(.86,1.1),0)) for k in range(sides)]; V=[[bm.verts.new(p+Vector((0,0,-r*.6))) for p in q]]
    if flat: V+=[[bm.verts.new(p*(1-taper)+Vector((0,0,l+p.x*.10))) for p in q],[bm.verts.new(p*(1-taper)*.90+Vector((0,0,l+r*.09+p.x*.10))) for p in q]]
    else: tipx=Vector((R.uniform(-.22,.22)*r,R.uniform(-.22,.22)*r*wide,0)); V+=[[bm.verts.new(p*(1-taper)+Vector((0,0,l-r*tip*R.uniform(.72,1.15)))) for p in q],[bm.verts.new(p*.10+tipx+Vector((0,0,l))) for p in q]]
    for a,b in zip(V,V[1:]):
        for k in range(sides): bm.faces.new((a[k],a[(k+1)%sides],b[(k+1)%sides],b[k]))
    bm.faces.new(V[0]); bm.faces.new(V[-1]); o=mesh('crystal',bm,mat,smooth=False); apply(o,'BEVEL',width=r*.035,segments=2,harden_normals=True,limit_method='ANGLE',angle_limit=radians(18)); o.data.transform(stand(at,d)); return o
def chunk(at,s,seed,mat=None,faces=14,flat=.75,round_=.03,bumps=.02,detail=5):
    """A broken piece: a ball cut by planes."""
    r=random.Random(seed); bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=detail,radius=1)
    for k in range(faces):
        z=1-2*(k+.5)/faces; a=k*2.39996+r.uniform(-.4,.4); n=Vector((cos(a)*(1-z*z)**.5,sin(a)*(1-z*z)**.5,z)); h=r.uniform(.62,.84)
        for v in bm.verts:
            e=v.co.dot(n)-h
            if e>0: v.co-=n*(e*(1-round_))
    for v in bm.verts: v.co+=NZ.noise_vector(v.co*2.2+Vector((seed,0,0)))*bumps+NZ.noise_vector(v.co*9+Vector((0,seed,0)))*bumps*.35
    o=mesh('chunk',bm,mat,sharp=24); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(r.uniform(0,6),4,'Z')@Matrix.Diagonal((s/2,s/2*.82,s/2*flat,1))); low=min(v.co.z for v in o.data.vertices); o.data.transform(Matrix.Translation((0,0,-low))) if at[2]<=0 else None; return o
def slab(at,s,seed,mat=None,tilt=.72):
    """A nodule cut in half, its cut face polished."""
    bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=5,radius=1)
    for v in bm.verts: v.co+=NZ.noise_vector(v.co*1.5+Vector((seed,0,0)))*.16+NZ.noise_vector(v.co*5+Vector((0,seed,0)))*.05; v.co.y=min(v.co.y,0) if False else v.co.y
    bmesh.ops.bisect_plane(bm,geom=bm.verts[:]+bm.edges[:]+bm.faces[:],plane_co=(0,-.12,0),plane_no=(0,-1,0),clear_outer=True); e=[e for e in bm.edges if e.is_boundary]; f=bmesh.ops.triangle_fill(bm,edges=e,use_beauty=True); o=mesh('slab',bm,mat,sharp=30); even(o,.12); creases(o,30); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(-.35,4,'Z')@Matrix.Rotation(-(pi/2-tilt),4,'X')@Matrix.Diagonal((s/2,s/2*.8,s/2*.82,1))); low=min(v.co.z for v in o.data.vertices); o.data.transform(Matrix.Translation((0,0,-low))); return o
def cab(M,a,b,h,mat=None):
    """A polished stone with a domed top, a by b."""
    o=lathe([(0,0),(.90,0),(1,.10),(.985,.22),(.90,.46),(.72,.72),(.42,.93),(0,1)],72,mat=mat,n=5,sharp=50); o.data.transform(M@Matrix.Diagonal((a,b,h,1))); return o
def ring_(at,a,b,h,lean=.95,turn=-.35):
    """A finger ring of gold; its stone stands in a collar edged with grains."""
    L=[]; r=.0092; T=[Vector((r*sin(t),0,-r*cos(t))) for t in[2*pi*i/80 for i in range(80)]]; bm=bmesh.new(); V=[]
    for i,p in enumerate(T):
        up=(1-cos(2*pi*i/80))/2; w=.0011+.0021*up**3; th=.00075+.0005*up**2; o=p.normalized(); V.append([bm.verts.new(p+o*(th*sin(q))+Vector((0,w*cos(q),0))) for q in[2*pi*k/16 for k in range(16)]])
    for i in range(80):
        for k in range(16): bm.faces.new((V[i][k],V[i][(k+1)%16],V[(i+1)%80][(k+1)%16],V[(i+1)%80][k]))
    L.append(mesh('band',bm,'gold',sharp=0)); z=r+.0004
    c=lathe([(0,0),(.94,0),(1.03,.0004),(1.08,.0010),(1.06,.0024),(1.045,h*.38),(1.00,h*.42),(.985,h*.36),(.97,.0012),(0,.0010)],72,mat='gold',n=0,sharp=40); c.data.transform(Matrix.Translation((0,0,z))@Matrix.Diagonal((a,b,1,1))); L.append(c)
    n=round(2*pi*(a+b)/2/.00062); s=lathe([(0,.00034),(.00024,.00024),(.00034,0),(.00024,-.00024)],8,mat='gold',n=0,sharp=0); L.append(copies(s,[Matrix.Translation((a*1.085*cos(t),b*1.085*sin(t),z+.0008)) for t in[2*pi*i/n for i in range(n)]])); W=[Vector((a*1.075*cos(t),b*1.075*sin(t),z+.0021)) for t in[2*pi*i/200 for i in range(200)]]; L.append(rope(W,.00030,round(n*.7),'gold',closed=True,seg=5)); st=cab(Matrix.Translation((0,0,z+.0011)),a*.99,b*.99,h,g)
    M=Matrix.Rotation(turn,4,'Z')@Matrix.Rotation(lean,4,'X'); o=join(L)
    for q in(o,st): q.data.transform(M)
    low=min(v.co.z for v in o.data.vertices)
    for q in(o,st): q.data.transform(Matrix.Translation(Vector(at)+Vector((0,0,-low))))
def cluster(n,r,l,spread,mat=None,base=None,**k):
    """Crystals that grow out of one spot."""
    for i in range(n): t=i/max(1,n-1); a=i*2.39996; q=spread*t**.6; d=Vector((cos(a)*q*1.1,sin(a)*q*1.1,1)); crystal((C.x+cos(a)*q*r*3.2,C.y+sin(a)*q*r*2.8,C.z),d,r*(1-.55*t)*R.uniform(.8,1.1),l*(1-.55*t)*R.uniform(.8,1.1),mat,**k)
C=Vector((-.018,.012,.0))
if g in('emerald','beryl'):
    chunk((C.x,C.y,0),.046,4,'stone',16,.42); C.z=.012
    if g=='emerald': cluster(7,.0056,.024,.85,flat=True); [crystal((C.x+x,C.y+y,.010),(x*40,y*40,.9),.0028,.012,flat=True) for x,y in((.016,-.006),(-.015,-.008),(.004,-.014),(-.012,.010))]
    else: cluster(6,.0040,.040,.60,flat=True,taper=.03)
elif g=='peridot':
    chunk((C.x,C.y,0),.040,7,'darkstone',15,.62,bumps=.05); r=random.Random(2)
    for i in range(46): a=r.uniform(0,6.28); b=r.uniform(.05,1.25); n=Vector((cos(a)*sin(b),sin(a)*sin(b),cos(b))); p=Vector((C.x+n.x*.0150,C.y+n.y*.0125,.0135+n.z*.0105)); o=chunk((p.x,p.y,p.z),r.uniform(.0045,.0085),i,'peridot',10,.9,.02,.01,3)
elif g=='crystal': chunk((C.x,C.y,0),.036,3,'stone',14,.36); C.z=.007; cluster(9,.0052,.040,.75)
elif g=='amethyst':
    chunk((C.x,C.y,0),.050,5,'darkstone',16,.40); r=random.Random(8)
    for i in range(70): a=i*2.39996; q=(i/70)**.5; x,y=cos(a)*q*.0200,sin(a)*q*.0165; crystal((C.x+x,C.y+y,.0128-.0062*q*q),(x*22+r.uniform(-.2,.2),y*22+r.uniform(-.2,.2),1),r.uniform(.0024,.0044),r.uniform(.006,.013)*(1.25-.6*q))
elif g=='chrysolite': chunk((C.x,C.y,0),.040,9,'stone',14,.38); C.z=.008; cluster(5,.0062,.028,.70,sides=8,wide=.72,tip=.9)
elif g=='amber':
    for i,(x,y,s) in enumerate(((0,0,.034),(.022,-.013,.017),(-.022,-.010,.013))): o=chunk((C.x+x,C.y+y,0),s,i+3,'amber',9,.72,.55,.07)
elif g=='chalcedony':
    r=random.Random(5); bm=bmesh.new()
    for i in range(60): a=i*2.39996; q=(i/60)**.5; s=r.uniform(.0030,.0068)*(1.15-.4*q); bmesh.ops.create_icosphere(bm,subdivisions=3,radius=s,matrix=Matrix.Translation((C.x+cos(a)*q*.0185,C.y+sin(a)*q*.0150,.0085*(1.2-q*q)+.002)))
    o=mesh('grapes',bm,sharp=0); apply(o,'REMESH',mode='VOXEL',voxel_size=.0008,use_smooth_shade=True); apply(o,'SMOOTH',factor=.5,iterations=3); low=min(v.co.z for v in o.data.vertices); o.data.transform(Matrix.Translation((0,0,-low)))
elif g in('agate','onyx','sardonyx'): slab((C.x,C.y,0),.044,{'agate':2,'onyx':6,'sardonyx':11}[g]); chunk((C.x+.024,C.y-.016,0),.014,5)
elif g=='pearl':
    def valve(u,v,top):                                           # the open shell
        a=pi*u; q=v**.8; w=1+.10*sin(a*3+1)+.05*sin(a*7); x=.031*cos(a)*q*w; y=.036*sin(a)*q*w; z=-.0115*sin(pi*v**.8)**.8*sin(a)**.6; return Vector((x,y,z))
    bm=bmesh.new()
    def shell(M,inner):
        o=cloth(lambda u,v:valve(u,max(.001,v),False),70,34,0,'pearl' if inner else 'pebble',.1)
        if not inner:
            for vv in o.data.vertices: k=vv.co.copy(); r_=(k.x**2+k.y**2)**.5; vv.co.z-=.0011+.0007*abs(sin(r_*620+3*NZ.noise(k*90)))+.0007*NZ.noise(k*300)
        o.data.transform(M); return o
    M0=Matrix.Translation((C.x,C.y+.014,.0135))@Matrix.Diagonal((1,-1,1,1)); M1=Matrix.Translation((C.x,C.y+.0138,.0134))@Matrix.Rotation(1.90,4,'X')
    for M in(M0,M1): shell(M,True); shell(M,False)
    ball=lambda p,r: lathe([(r*sin(pi*i/24)*1,r-r*cos(pi*i/24)) for i in range(25)],40,p,'pearl',n=0,sharp=0)
    ball((C.x+.003,C.y+.002,.0040),.0044); [ball((x,y,0),r) for x,y,r in((-.002,-.022,.0036),(.0065,-.0235,.0031),(-.012,-.0245,.0033),(.0035,-.0305,.0027))]
elif g=='coral':
    r=random.Random(31); L=[]; rock((C.x,C.y,.002),.020,4,'pebble',.2,.6,4)
    def grow(p,d,w,l,n):
        P=[p]; q=d.copy()
        for i in range(7): q=(q+Vector((r.uniform(-.28,.28),r.uniform(-.14,.14),r.uniform(-.05,.22)))).normalized(); P.append(P[-1]+q*l/7)
        end=w*(.62 if n else .5); P2=catmull(P,3); tube(P2,lambda t:w+(end-w)*t+w*.10*sin(t*17+l*900) if t<.97 or n else end*.7,12,'coral')
        if n:
            for k in range(2 if r.random()<.75 else 3): a=(-1)**k*r.uniform(.45,.95); d2=Vector((q.x*cos(a)+q.z*sin(a),q.y+r.uniform(-.25,.25),q.z*cos(a)-q.x*sin(a))).normalized(); d2.z=max(d2.z,.05); grow(P[-1],d2.normalized(),end*1.02,l*r.uniform(.62,.85),n-1)
            if r.random()<.8: k=r.randint(3,5); s=r.choice((-1,1)); grow(P[k],Vector((s*.8,r.uniform(-.3,.3),.6)).normalized(),w*.55,l*.5,max(0,n-2))
    for a in(-.55,.05,.60): grow(Vector((C.x+a*.006,C.y,.004)),Vector((a,0,1)).normalized(),.0022,.0135,3)
elif g=='lapis' or g=='turquoise' or g=='jasper' or g=='chrysoprase' or g=='carnelian':
    k=dict(lapis=(13,.72,.02,.02),turquoise=(24,.70,.35,.07),jasper=(17,.70,.10,.03),chrysoprase=(18,.62,.06,.03),carnelian=(26,.66,.40,.05))[g]; chunk((C.x,C.y,0),.042,len(g),g,k[0],k[1],k[2],k[3]); chunk((C.x+.025,C.y-.012,0),.015,len(g)+5,g,k[0],.7,k[2],k[3])
if g=='pearl':                                                    # a string of pearls instead of a ring
    P=[Vector((.024+.0155*cos(a)*(1+.10*sin(2*a)),-.002+.0135*sin(a),0)) for a in[2*pi*i/360 for i in range(360)]]; L=[0]
    for a,b in zip(P,P[1:]): L.append(L[-1]+(b-a).length)
    n=22; o=lathe([(.0021*sin(pi*i/18),.0021-.0021*cos(pi*i/18)) for i in range(19)],28,(0,0,0),'pearl',n=0,sharp=0); M=[]
    for k in range(n): i=next(i for i,l in enumerate(L) if l>=L[-1]*(k+.5)/n); M.append(Matrix.Translation(P[i])@Matrix.Scale(1+.06*sin(k*2.1),4))
    again(o,M); tube([p+Vector((0,0,.0021)) for p in P[::4]],.00032,5,'rope',closed=True)
else: ring_((.034 if g=='turquoise' else .022,.004,0),.0068,.0054,.0046); cab(Matrix.Translation((.006,-.020,0))@Matrix.Rotation(.4,4,'Z'),.0088,.0066,.0056)
save(name)
