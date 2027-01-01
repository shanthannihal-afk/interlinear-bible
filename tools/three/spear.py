"""What was lifted to Jesus and what pierced him on the cross, John 19:28-37: the jar of sour wine, the sponge on a stalk of hyssop (a reed in
Matthew 27:48 and Mark 15:36) and the spear of a soldier. The spear follows iron heads of Roman spears of the first century."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(19); R=random.Random(19)
# ---- 0: the jar full of sour wine
put(step=0,mat='pottery',rise=True); O=Vector((-.02,-.10,0))
j=lathe([(0,0),(.062,0),(.068,.005),(.065,.013),(.090,.045),(.122,.110),(.131,.165),(.122,.215),(.094,.252),(.072,.268),(.066,.284),(.070,.302),(.080,.312),(.082,.318),(.077,.321),(.068,.314),(.059,.298),(.058,.284),(.066,.262),(.088,.244),(.112,.214),(.060,.205),(0,.205)],96,O,'pottery',n=5,sharp=60)
for v in j.data.vertices: p=v.co-O; a=math.atan2(p.y,p.x); q=.0007*sin(p.z*330)+.0008*NZ.noise(p/.05); v.co.x+=cos(a)*q; v.co.y+=sin(a)*q
for s in(1,-1): tube(catmull([O+Vector((s*.070,0,.300)),O+Vector((s*.108,0,.306)),O+Vector((s*.140,0,.276)),O+Vector((s*.140,0,.232)),O+Vector((s*.120,0,.205))],9),lambda k:.0100-.0015*sin(pi*k),12,'pottery',flat=.65)
lathe([(0,.226),(.060,.226),(.110,.2262)],56,O,'wine',n=0,sharp=0)
# ---- 1: the sponge on a stalk of hyssop
put(step=1,rise=False); A=Vector((.335,-.155,.008)); B=Vector((.115,-.085,.845)); SP=catmull([A,A.lerp(B,.33)+Vector((.006,.008,0)),A.lerp(B,.68)+Vector((-.007,-.006,0)),B],14); tube(SP,lambda k:.0062-.0022*k+.0005*sin(k*60),8,'bark',grainy=True)
def at(k): x=k*(len(SP)-1); i=min(len(SP)-2,int(x)); return SP[i].lerp(SP[i+1],x-i)
def leaf(p,d,l):
    w=l*.27; o=cloth(lambda u,v:Vector(((v-.5)*2*w*sin(pi*(.06+.90*u))**.7,-.18*l*u*u+abs(v-.5)*.35*w,l*u)),6,2,0,'leaf'); o.data.transform(stand(p,d,R.uniform(0,6))); return o
def sprig(k,l,a):
    p=at(k); d=Vector((cos(a)*.75,sin(a)*.75,.75)).normalized(); P=[p+d*l*t+Vector((0,0,.25*l*t*t)) for t in[i/6 for i in range(7)]]; tube(P,lambda q:.0021*(1-.5*q),6,'bark'); L=[]
    for i in range(1,7):
        for s in(1,-1): n=d.cross(Vector((0,0,1))).normalized(); q=Matrix.Rotation(i*pi/2,3,d)@n; L.append(leaf(P[i],q*s+d*.55,R.uniform(.011,.017)))
    for i in range(5): e=P[-1]+d*.004*i; L.append(lathe([(0,0),(.0034,.002),(.0038,.006),(.0016,.010),(0,.0108)],8,mat='leaf',n=2,sharp=0)); L[-1].data.transform(stand(e,d+Vector((R.uniform(-.6,.6),R.uniform(-.6,.6),0))))
    for i in range(6): e=P[-1]+d*.0035*i; L.append(lathe([(0,0),(.0012,.002),(.0024,.0045),(0,.0042)],6,mat='petal',n=1,sharp=0)); L[-1].data.transform(stand(e,d*.5+Vector((R.uniform(-1,1),R.uniform(-1,1),R.uniform(-.2,.6)))))
for i,k in enumerate((.30,.37,.44,.50,.56,.62,.68,.74)): sprig(k,R.uniform(.045,.075),i*2.4)
S=B+Vector((-.002,.0,.030)); bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=6,radius=1); o=mesh('sponge',bm,'sponge',sharp=0)    # a sea sponge, full of holes
for v in o.data.vertices:
    d=v.co.normalized(); r=1+.16*NZ.noise(d*1.7+Vector((3,1,8)))+.07*NZ.noise(d*4.1); c=NZ.cell_vector(d*9)*0; h=0
    for f,w in((7.5,.16),(13,.10)):
        dist=NZ.voronoi(d*f)[0][0]; h+=w*max(0,1-dist/.42)**.7
    v.co=S+Vector((d.x*.052,d.y*.046,d.z*.040))*(r-h)
for v in o.data.vertices: 
    if v.co.z<S.z-.026: v.co.z=S.z-.026-(S.z-.026-v.co.z)*.5
# ---- 2: the spear of the soldier
put(step=2,mat='iron'); C=Vector((-.33,.10,0)); D=Vector((.150,0,1)).normalized(); LS=1.78
tube([C+D*(LS*i/4) for i in range(5)],.0125,18,'timber',grainy=True)
def head(at,d,side,L,w,t,sock,r,mid=.34,n=26):
    d=d.normalized(); side=(Vector(side)-d*d.dot(Vector(side))).normalized(); q=d.cross(side); RG=[]
    for i in range(n+1):
        k=i/n; W=w/2*((k/mid)**.75 if k<mid else max(0,1-((k-mid)/(1-mid))**1.7)**.9); W=max(W,.0007); H=t/2*(1-k**4)+.0005; c=at+d*(L*k); RG.append([c+side*W,c+side*W*.20+q*H*.55,c+q*H,c-side*W*.20+q*H*.55,c-side*W,c-side*W*.20-q*H*.55,c-q*H,c+side*W*.20-q*H*.55])
    loft(RG,'iron',sharp=22); tube([at+d*(-sock+(sock+L*.10)*i/10) for i in range(11)],lambda k:r*(1-.42*k**1.3),20,'iron')
T=C+D*LS; head(T+D*.055,D,(1,0,0),.255,.046,.011,.085,.0162)
for s in(1,-1): q=lathe([(0,0),(.0034,0),(.0026,.0018),(0,.0024)],10,mat='iron',n=2); q.data.transform(stand(T+D*-.012+Vector((0,s*.0148,0)),(0,s,0)))
tube([C+D*.005,C+D*.07,C+D*.10],lambda k:.0148,18,'iron'); lathe([(0,-.075),(.0045,-.045),(.0120,0),(.0146,.008)],18,mat='iron',n=2).data.transform(stand(C+D*.006,D))
zl=min(v.co.z for o in bpy.data.objects if o['step']==2 for v in o.data.vertices)
for o in bpy.data.objects:
    if o['step']==2: o.data.transform(Matrix.Translation((0,0,-zl)))
save('spear')
