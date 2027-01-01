"""The fruit of the Spirit of Galatians 5:22-23, on the vine of John 15:1-8: a vine and its branches with nine bunches, one for each word, in the order of Paul.
fruit.marks.json holds the place of each word, under its bunch, and that of the bunch."""
import sys,os,json; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); R_=random.Random(5); TIER=[1.50,1.06,.62]; X=(-.44,0,.44); W=.70
WORDS=('love','joy','peace','patience','kindness','goodness','faithfulness','gentleness','selfcontrol')
# ---- 0: the vine, its branches and leaves, on a support of poles
put(step=0,mat='earth',rise=True)
def soil(u,v): a=2*pi*u; x,y=.80*v*cos(a),.42*v*sin(a); return Vector((x,y,.075*(1-v*v)**1.2+(.010*NZ.noise((x*9,y*9,3))+.004*NZ.noise((x*30,y*30,1)))*min(1,(1-v)*6)))
flatgrain(cloth(soil,96,30,0,'earth',6),5)
for i in range(26): a=R_.uniform(0,2*pi); q=R_.uniform(.25,.95); p=(.50*1.5*q*cos(a),.50*.78*q*sin(a)); rock((p[0],p[1],.075*(1-q*q)**1.2),R_.uniform(.012,.034),i,'limestone',detail=2)
def pole_(a,b,r,sd):
    a,b=Vector(a),Vector(b); n=10; o=tube([a.lerp(b,i/n)+Vector((.006*NZ.noise((i*.5,sd,1)),.006*NZ.noise((i*.5,sd,5)),.006*NZ.noise((i*.5,sd,9)))) for i in range(n+1)],lambda t:r*(1+.06*sin(t*23+sd)),12,'timber',grainy=True); return o
for s in(-1,1): pole_((s*W,.05,-.02),(s*(W-.02),.05,TIER[0]+.16),.021,s+3)
for k,z in enumerate(TIER):
    pole_((-W-.09,.022,z+.012),(W+.09,.022,z-.006),.014,k+9)
    for s in(-1,1): rope([Vector((s*W*.99+.026*cos(t*pi/4),.036+.040*sin(t*pi/4),z+.012*sin(t*pi/4+k))) for t in range(9)],.0042,2,'straw',closed=False)
def gnarled(P,r0,r1,seg=16,sd=0):
    """Old vine wood: it swells at the knots, and its bark hangs in strips."""
    C=catmull(P,10); o=tube(C,lambda t:(r0+(r1-r0)*t)*(1+.13*NZ.noise((t*7,sd,2))+.10*max(0,sin(t*19+sd))**4),seg,'bark',grainy=True)
    for v in o.data.vertices: v.co+=v.normal*(.10*r0*NZ.noise((v.co.x*60,v.co.y*60,v.co.z*9+sd))+.05*r0*NZ.noise((v.co.x*160,v.co.y*160,v.co.z*20)))
    return o
STOCK=[(.03,.0,-.03),(-.035,-.01,.16),(.025,.0,.36),(-.02,-.006,.58),(.022,.0,.82),(-.016,.0,1.04),(.012,.0,1.28),(0,.0,1.47)]; gnarled(STOCK,.038,.019,20)
for k,z in enumerate(TIER):
    for s in(-1,1):
        y0=-.018; P=[(0,0,z-.13),(s*.07,y0,z-.055),(s*.20,y0-.004,z+.008+.012*sin(k+s)),(s*.42,y0+.002,z+.020),(s*.60,y0,z+.012+.02*cos(k*2+s)),(s*(.74+.03*sin(k*3+s)),y0-.03,z+.055+.03*sin(k+2*s))]; gnarled(P,.0155,.0052,12,k*2+s)
LEAF=[(0,1.0),(7,.90),(13,.91),(18,.78),(25,.70),(30,.64),(36,.74),(42,.76),(49,.90),(55,.88),(60,.95),(67,.80),(74,.76),(82,.62),(90,.60),(97,.70),(104,.72),(112,.78),(120,.70),(130,.64),(141,.60),(153,.52),(164,.42),(172,.22)]   # five broad lobes with teeth, heart-shaped where the stalk comes in
leafobj=lambda seed,mat:lobed(LEAF,(0,56,112),seed,mat)
LM=['vineleaf','vineleaf2','vineleaf3']; PL=[[],[],[]]; ST=[]
def leafat(stem,at,out,size,i):
    """A leaf at `at`, on a stalk from `stem`; out is where its tip points, and its face looks to the front and up."""
    t=Vector(out).normalized(); f=Vector((R_.uniform(-.35,.35),-1,R_.uniform(.35,.9))); f=(f-t*f.dot(t)).normalized(); s=t.cross(f); M=Matrix((s,t,f)).transposed().to_4x4(); PL[i%3].append(Matrix.Translation(at)@M@Matrix.Scale(size,4))
    a,b=Vector(stem),Vector(at); ST.append(tube(catmull([a,a.lerp(b,.5)+Vector((0,-.006,.012)),b+f*.001],3),.0016,5,'vinestalk'))
i=0
for k,z in enumerate(TIER):
    for x in [-.68,-.60,-.54,-.30,-.25,-.19,-.13,.13,.19,.25,.31,.54,.60,.67]:
        x+=R_.uniform(-.02,.02); s=1 if x>0 else -1; y=R_.uniform(-.075,-.035); up=R_.uniform(.035,.085); leafat((x-s*.02,-.02,z+.02),(x,y,z+up),(R_.uniform(-.7,.7),R_.uniform(-.55,-.2),R_.uniform(-1,-.1)),R_.uniform(.085,.115),i); i+=1
    for x in X:                                                                                       # a roof of leaves over each bunch, and some behind it
        for dx,u,d,l in((-.055,.085,(-.9,-.35,-.25),.105),(.055,.080,(.9,-.35,-.3),.105),(R_.uniform(-.03,.03),.10,(R_.uniform(-.9,.9),-.5,R_.uniform(-.5,.5)),.095)): leafat((x+dx*.3,-.02,z+.02),(x+dx,-.055,z+u),Vector(d)+Vector((R_.uniform(-.2,.2),0,R_.uniform(-.2,.2))),l*R_.uniform(.92,1.08),i); i+=1
        for s in(-1,1): leafat((x+s*.07,.0,z+.01),(x+s*.085,.035,z-.01),(s*.45+R_.uniform(-.2,.2),.15,-1),R_.uniform(.095,.12),i); i+=1
for a,P in enumerate(PL):
    for b in(0,1):
        if P[b::2]: again(leafobj(a*2+b,LM[a]),P[b::2])
def tendril(p,s,n=3.2,l=.10):
    p=Vector(p); ST.append(tube([p+Vector((s*(l*t+.013*(1-.5*t)*sin(t*n*2*pi)*min(1,t*3)),-.02-.02*t+.013*(1-.5*t)*cos(t*n*2*pi)*min(1,t*3),.03*t-.05*t*t)) for t in [j/40 for j in range(41)]],lambda t:.0015*(1-.55*t),5,'vinestalk'))
for k,z in enumerate(TIER): tendril((.70,-.03,z+.05),1,3+.3*k); tendril((-.70,-.03,z+.03),-1,2.6+.3*k,.085)
join(ST)
# ---- 1 to 9: the nine bunches
def bunch(seed):
    """Two meshes, darker and lighter grapes: a shoulder above, running to a point, the grapes touching each other, and the stalk they hang on."""
    r=random.Random(seed); D=.0252; G=[]; prof=[.022,.041,.052,.055,.053,.047,.040,.032,.023,.012,0]
    for j,q in enumerate(prof):
        n=max(1,int(round(2*pi*q/(D*.98)))); t0=r.uniform(0,6)
        for i in range(n): a=t0+2*pi*i/n+r.uniform(-.07,.07); e=q*r.uniform(.93,1.05)*(1.14 if j in(1,2) and cos(a)>.4 else 1); G.append((Vector((e*cos(a),e*sin(a)*.92,-.040-.0205*j+r.uniform(-.004,.004))),r.uniform(.93,1.06)))
    for j in range(3,8): G+=[(Vector((prof[j]*.45*cos(a),prof[j]*.45*sin(a),-.040-.0205*j)),1.1) for a in(j,j+2.1,j+4.2)]                 # the inner ones, seen through the gaps
    out=[]
    for c,mat in((0,'grape'),(1,'grapelight')):
        bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=3,radius=D/2); o=mesh('grape',bm,mat,sharp=0); L=[g for i,g in enumerate(G) if (r.random()<.30)==bool(c)]; out.append(copies(o,[Matrix.Translation(p)@Matrix.Rotation(r.uniform(0,6),4,'Z')@Matrix.Rotation(r.uniform(-.5,.5),4,'X')@Matrix.Diagonal((s,s,s*1.10,1)) for p,s in L]))
    out.append(tube(catmull([(0,.030,.018),(0,.020,-.006),(0,0,-.030),(0,0,-.16)],6),lambda t:.0030*(1-.5*t),7,'vinestalk')); return out
B=[bunch(s) for s in(3,8)]; MARKS={}; PB=[[],[]]
for n in range(9):
    z=TIER[n//3]; x=X[n%3]+(.02 if n%3==1 else 0); at=Vector((x,-.062,z-.008)); PB[n%2].append((n+1,Matrix.Translation(at)@Matrix.Rotation((.0,.35,-.3)[n//3]+(pi if n%4==2 else 0)*0,4,'Z')@Matrix.Scale((1.10,1.06,1.12)[(n*2+n//3)%3],4))); MARKS[WORDS[n]]=at+Vector((0,-.03,-.405))
for L,P in zip(B,PB):
    for o in L:
        for q,(st,_) in zip(again(o,[M for _,M in P]),P): q['step']=st; q['rise']=False
bpy.context.view_layer.update(); O=[o for o in bpy.context.scene.objects if o.type=='MESH']; C=[o.matrix_world@Vector(c) for o in O for c in o.bound_box]; d=Vector([-(min(p[k] for p in C)+max(p[k] for p in C))/2 for k in(0,1)]+[0]); centre()
json.dump({k:[round(c,3) for w in(v+d,v+d+Vector((0,.03,.27))) for c in(w.x,w.z,-w.y)] for k,v in MARKS.items()},open(os.path.join(BUILD,'fruit.marks.json'),'w')); save('fruit')
