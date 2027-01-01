"""Abraham's tent by the oaks of Mamre, Genesis 18:1-10: he sat at its entrance in the heat of the day; the meal under the tree: bread of fine flour,
curds and milk, and a calf. Its form is that of the black tents of goat hair that herdsmen of the land still use; goat hair for tents: Exodus 26:7, Song 1:5."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(18); R=random.Random(18); L,D=6.6,3.7; HM,HF,HB=2.20,1.72,1.42; YF,YM,YB=-1.75,0,1.75; XS=[-3.0,-1.0,1.0,3.0]
def stick(a,b,r,sd,mat='bark',n=12,bow=.025):
    a,b=Vector(a),Vector(b); P=[a.lerp(b,i/n)+Vector((bow*NZ.noise((i*.35,sd,1)),bow*NZ.noise((i*.35,sd,5)),0)) for i in range(n+1)]; o=tube(P,lambda t:r*(1-.14*t),9,mat,grainy=True); return o
def roofz(x,y):
    """The height of the cloth: high at the poles, hanging between them."""
    k=(y-YF)/(YM-YF) if y<YM else (YB-y)/(YB-YM); e=HF if y<YM else HB; z=e+(HM-e)*max(0,k)**.90
    if k<0: z=e+k*.55
    px=min(abs(x-p) for p in XS); sag=.5-.5*cos(pi*min(1,px/1.0)); py=min(1,min(abs(y-YF),abs(y-YM),abs(y-YB))/.85); return z-.115*sag-.10*py*(.6+.4*sag)+.10*math.exp(-(px/.16)**2-(min(abs(y-YF),abs(y-YM),abs(y-YB))/.16)**2)*.6
# ---- 0: the poles, the ropes and the pegs
put(step=0,mat='bark',rise=True)
for i,x in enumerate(XS):
    for j,y in enumerate((YF,YM,YB)): stick((x,y,0),(x+R.uniform(-.02,.02),y+R.uniform(-.02,.02),roofz(x,y)-.010),.034,i*3+j)
def guy(a,b,sd):
    a,b=Vector(a),Vector(b); m=a.lerp(b,.5)-Vector((0,0,.05)); rope(catmull([a,m,b],8),.0085,int((b-a).length*16),'rope',strands=3,seg=5); d=(a-b); d.z=0; d.normalize(); put(mat='timber')
    tube([b-d*.05+Vector((0,0,.15)),b+d*.02+Vector((0,0,-.02))],lambda k:.021-.010*k,8,'timber'); put(mat='rope'); q=b-d*.018+Vector((0,0,.055)); tube([q+Vector((.024*cos(t),.024*sin(t),.006*cos(t))) for t in[2*pi*i/14 for i in range(14)]],.0085,5,'rope',closed=True); put(mat='bark')
for x in XS: guy((x,YF-.24,roofz(x,YF-.24)),(x*1.06,YF-1.75,0),1); guy((x,YB+.16,roofz(x,YB+.16)),(x*1.06,YB+1.45,0),2)
for s in(1,-1):
    for y in(YF,YM,YB): guy((s*(L/2+.02),y,roofz(s*L/2,y)),(s*(L/2+1.5),y*1.08,0),3)
# ---- 1: the cloth of goat hair, in strips sewn together, and the walls
put(step=1,mat='goathair',rise=True); ST=6; w=(D+.42)/ST
for k in range(ST):
    y0=YF-.25+w*k; m=('goathair','tentdark','goathair','tentbrown','goathair','tentdark')[k]
    def f(u,v,y0=y0): x=(u-.5)*L; y=y0+(w+.03)*v; return Vector((x,y,roofz(x,y)+.014*NZ.noise((x*1.3,y*1.3,2))+(.006 if k%2 else 0)+.010*NZ.noise((x*6,y*6,2))))
    cloth(f,132,12,.011,m,6)
put(mat='wool'); 
for k in range(1,ST):                                                               # the seams
    y=YF-.25+w*k+.012; q=[Vector((x,y+.008*(1 if i%2 else -1),roofz(x,y)+.014*NZ.noise((x*1.3,y*1.3,2))+.020)) for i,x in enumerate([-L/2+.02+L*.994*i/260 for i in range(261)])]; tube(q,.0035,4,'wool')
def curtain(P,z1,z0,mat,sd,n=90,fold=.035,thick=.010):
    """A wall that hangs along the points P from the height z1(x, y)."""
    P=[Vector(p) for p in P]; ln=sum((b-a).length for a,b in zip(P,P[1:]))
    def f(u,v):
        t=u*(len(P)-1); i=min(len(P)-2,int(t)); p=P[i].lerp(P[i+1],t-i); d=(P[i+1]-P[i]).normalized(); nn=Vector((-d.y,d.x,0)); top=z1(p.x,p.y); z=top+(z0-top)*v; return Vector((p.x,p.y,z))+nn*(fold*(.35+.65*v)*(sin(u*ln*7+sd)+.4*sin(u*ln*15+2*sd))+.03*NZ.noise((u*3,v*2,sd)))
    return cloth(f,int(n),16,thick,mat,ln)
E=lambda x,y:roofz(x,y)-.004
curtain([(-L/2+.05,YB-.02,0),(L/2-.05,YB-.02,0)],E,.01,'goathair',1,150); curtain([(-L/2+.04,YB-.02,0),(-L/2+.04,YM,0),(-L/2+.04,YF+.02,0)],E,.01,'tentbrown',2,84); curtain([(L/2-.04,YF+.02,0),(L/2-.04,YM,0),(L/2-.04,YB-.02,0)],E,.01,'tentbrown',3,84)
curtain([(.98,YF+.25,0),(1.0,YM,0),(1.0,YB-.1,0)],E,.02,'redwool',5,84); curtain([(3.0,YF,0),(1.62,YF+.02,0)],E,.03,'goathair',6,60)      # the part of the tent for Sarah, behind a curtain, whose front can be closed
# ---- 2: what is in it
put(step=2,mat='reed',rise=True)
def mat_(cx,cy,w,d,turn,m,z=.0,t=.008): M=Matrix.Translation((cx,cy,z))@Matrix.Rotation(turn,4,'Z'); n=int(w/.03); cloth(lambda u,v:M@Vector(((u-.5)*w,(v-.5)*d,.014+.004*abs(sin(u*n*pi)))),n*2,int(d/.05),t,m,2)
mat_(-1.15,.15,3.6,2.5,0,'reed'); mat_(-1.9,.45,1.7,1.05,.05,'redwool',.014); mat_(-.1,.75,1.2,.9,-.1,'bluewool',.014)
def pil(at,a_,b_,h,mat,turn=0):
    put(mat=mat); M=Matrix.Translation(at)@Matrix.Rotation(turn,4,'Z')
    def f(u,v,t): a,b=2*u-1,2*v-1; e=max(0,1-a**4)*max(0,1-b**4); return M@Vector((a*a_,b*b_,h*.5+(h*.5 if t else -h*.5)*e**.45))
    join([cloth(lambda u,v:f(u,v,True),22,18,0,mat,1),cloth(lambda u,v:f(1-u,v,False),22,18,0,mat,1)])
pil((-2.45,.95,.035),.34,.20,.20,'wool',.1); pil((-1.65,1.02,.035),.34,.20,.19,'redwool',-.15); pil((-2.55,.05,.035),.20,.32,.18,'bluewool',.1)
put(mat='pottery')
def jar(at,k,mat='pottery'):
    for o in[lathe([(0,0),(.07,0),(.08,.012),(.14,.11),(.175,.25),(.165,.37),(.11,.46),(.072,.50),(.066,.53),(.078,.56),(.088,.575),(.085,.585),(.068,.575),(.056,.53),(.064,.49),(.10,.45),(.15,.36),(.16,.25),(0,.08)],48,mat=mat,n=3,sharp=60)]+[tube(catmull([(s*.062,0,.53),(s*.125,0,.535),(s*.160,0,.48),(s*.150,0,.40)],7),.013,8,mat,flat=.7) for s in(1,-1)]: o.data.transform(Matrix.Translation(at)@Matrix.Scale(k,4))
jar((1.55,1.15,0),1.0); jar((1.98,1.28,0),.82,'lampclay'); jar((2.35,1.05,0),.9)
put(mat='goathair'); 
for x,y,s in((2.75,.55,1.0),(2.65,-.05,.85)):                                         # sacks
    def f(u,v): a=2*pi*u; c_,s_=cos(a),sin(a); z=.62*s*v; r=s*(.20+.06*sin(pi*min(1,v*1.2+.1))-.16*max(0,v-.78)/.22)*(1+.05*sin(a*5+v*3)); b=1-.5*max(0,1-v/.1)**2; return Vector((x+c_*r*b,y+s_*r*b,z))
    cloth(f,40,22,.008,'goathair',3); rope([Vector((x+s*.118*cos(a),y+s*.118*sin(a),.545*s)) for a in[2*pi*i/20 for i in range(20)]],.008,18,'rope',closed=True,seg=5)
# ---- 3: the tree, and the meal beneath it
put(step=3,mat='bark',rise=True); T0=Vector((-4.1,-3.55,0)); Q=random.Random(4); BR=[]; TIPS=[]
def grow(p,d,l,r,k):
    P=[p]
    for i in range(4): d=(d+Vector((Q.uniform(-.24,.24),Q.uniform(-.24,.24),Q.uniform(-.03,.16)))).normalized(); P.append(P[-1]+d*l/4)
    C=catmull(P,4); BR.append(tube(C,lambda t,r=r:r*(1-.40*t),(14,11,8,6,4)[k],'bark',caps=False,grainy=True))
    if k>=3:
        for i in(8,12,16): TIPS.append((C[min(len(C)-1,i)],d))
    if k>=4: return
    for i in range(4 if k<2 else 3):
        a=2*pi*i/(4 if k<2 else 3)+Q.uniform(-.5,.5); s=Q.uniform(.65,1.05); e=(d*Q.uniform(.55,.8)+Vector((cos(a)*s,sin(a)*s,Q.uniform(-.02,.28)))).normalized(); grow(P[-1] if i else P[3],e,l*Q.uniform(.60,.76),r*.56,k+1)
grow(T0-Vector((0,0,.05)),Vector((.05,.03,1)),2.15,.25,0)
for i in range(7): a=2*pi*i/7+.2; BR.append(tube(catmull([T0+Vector((cos(a)*.62,sin(a)*.62,-.03)),T0+Vector((cos(a)*.34,sin(a)*.34,.07)),T0+Vector((cos(a)*.15,sin(a)*.15,.42))],5),lambda t:.085*(1.15-t*.6),7,'bark'))
tr=join(BR); rough(tr,.012,.12,2)
put(mat='oakleaf'); bm=bmesh.new()                                                   # a tuft of oak leaves, laid at every tip
for i in range(30):
    p=Vector((Q.gauss(0,.13),Q.gauss(0,.13),Q.gauss(.02,.10))); M=Matrix.Translation(p)@Matrix.Rotation(Q.uniform(0,6.3),4,'Z')@Matrix.Rotation(Q.uniform(-.9,.7),4,'X')@Matrix.Rotation(Q.uniform(-.7,.7),4,'Y'); l=Q.uniform(.085,.125); W_=l*.56
    V=[bm.verts.new(M@Vector(c)) for c in((0,0,0),(W_*.38,l*.28,.006),(W_*.5,l*.62,.004),(0,l,-.012),(-W_*.5,l*.62,.004),(-W_*.38,l*.28,.006))]; bm.faces.new(V)
tu=mesh('tuft',bm,'oakleaf',sharp=0); again(tu,[Matrix.Translation(p)@Matrix.Rotation(Q.uniform(0,6.3),4,'Z')@Matrix.Rotation(Q.uniform(-.5,.5),4,'X')@Matrix.Scale(Q.uniform(.85,1.35),4) for p,d in TIPS]); print('TIPS',len(TIPS))
C0=Vector((-2.35,-3.35,0)); mat_(C0.x,C0.y,2.0,1.35,.10,'goathair')
def dish(at,r,h,mat,fill=None):
    put(mat=mat); lathe([(0,0),(r*.5,0),(r*.56,.006),(r*.52,.014),(r*.86,h*.6),(r,h),(r*.985,h+.006),(r*.93,h+.002),(r*.80,h*.62),(r*.40,.024),(0,.020)],44,at,mat,n=3,sharp=60)
    if fill: put(mat=fill); lathe([(0,h*.86),(r*.5,h*.85),(r*.90,h*.80)],32,at,fill,n=0,sharp=0)
z=.022; dish(C0+Vector((-.25,.18,z)),.17,.085,'pottery','whitelinen'); dish(C0+Vector((.30,.26,z)),.15,.10,'lampclay','whitelinen'); dish(C0+Vector((.10,-.20,z)),.27,.060,'timber')
put(mat='roast')
for i in range(13): a=i*2.4; q=.17*sqrt(i/13); rock(C0+Vector((.10+q*cos(a),-.20+q*sin(a),z+.055+.03*(1-q/.17))),R.uniform(.075,.12),i+20,'roast',.28,.6,3)
put(mat='flour')
for i in range(9):
    o=lathe([(0,0),(.095,.001),(.122,.006),(.126,.012),(.116,.018),(.070,.021),(0,.022)],32,(0,0,0),'flour',n=2)
    for v in o.data.vertices: p=v.co; v.co+=Vector((.006*NZ.noise((p.x*22,p.y*22,i)),.006*NZ.noise((p.x*22,p.y*22,i+5)),.005*NZ.noise((p.x*38,p.y*38,i)) if p.z>.006 else 0))
    o.data.transform(Matrix.Translation(C0+Vector((-.58+(.03*sin(i*2) if i<6 else .14),-.22+(.03*cos(i*3) if i<6 else .24+.02*(i-6)),z+.004+.019*(i if i<6 else i-6))))@Matrix.Rotation(i*1.3,4,'Z')@Matrix.Rotation(.05*sin(i*2),4,'X'))
jar((C0.x+1.25,C0.y-.15,0),.78); dish(Vector((C0.x+1.28,C0.y+.38,0)),.24,.11,'pottery','water')
save('tent')
