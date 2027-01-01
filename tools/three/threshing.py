"""A threshing floor: Ruth 3:2-7, Isaiah 41:15, Deuteronomy 25:4, Matthew 3:12. A round trodden floor with a rim of stones, sheaves, a sledge with teeth of stone drawn
by two oxen, the winnowing fork and shovel, the heap of grain and the chaff that the wind carries away. Sledges of this form were used in the land until modern times."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from beasts import *
from mathutils import noise as NZ,Euler
new(); random.seed(37); R_=random.Random(37); RF=4.6; GZ=.10
# ---- 0: the floor, trodden hard, with a rim of stones
put(step=0,mat='earth',rise=True)
def edge(a): return 1+.035*sin(3*a+1)+.025*sin(5*a)+.02*sin(9*a+2)
def ground(u,v):
    a=2*pi*u; r=(RF+1.05)*v*edge(a); f=max(0,min(1,(RF+1.05-r/edge(a))/.55)); f=f*f*(3-2*f); x,y=r*cos(a),r*sin(a); return Vector((x,y,(GZ+.035*NZ.noise((x*.7,y*.7,1))*(1 if r>RF else .25)+.006*NZ.noise((x*4,y*4,2)))*f))
cloth(ground,120,40,0,'earth',12)
put(mat='limestone')
for k in range(78):
    a=2*pi*k/78+R_.uniform(-.01,.01); r=RF*edge(a)*R_.uniform(.995,1.02); rock((r*cos(a),r*sin(a),GZ+.03),R_.uniform(.15,.24),k,'limestone',.22,.72,2)
# ---- 1: sheaves, and the ears spread over the floor
put(step=1,mat='straw',rise=True); ear=loft([[(w*.0105*cos(a),w*.008*sin(a)*1.0,z) for a in[2*pi*i/6 for i in range(6)]] for z,w in((0,.3),(.015,.9),(.05,1.0),(.075,.7),(.095,.1))],'grain',sharp=0)
def sheaf(seed):
    r=random.Random(seed); S=[]; E=[]
    for i in range(95):
        a=r.uniform(0,2*pi); q=sqrt(r.random()); p0=Vector((.17*q*cos(a),.17*q*sin(a),0)); p1=Vector((.088*q*cos(a),.088*q*sin(a),.44)); p2=Vector((.24*q*cos(a),.24*q*sin(a),r.uniform(.84,.98))); S.append(tube([p0,p1,p2],.0052,4,'straw',caps=False)); d=(p2-p1).normalized(); E.append(Matrix.Translation(p2)@d.to_track_quat('Z','Y').to_matrix().to_4x4()@Matrix.Scale(1.45,4))
    b=rope([(.098*cos(t),.098*sin(t),.44) for t in[2*pi*i/24 for i in range(24)]],.014,16,'rope',closed=True,seg=5); e=ear.copy(); e.data=ear.data.copy(); link(e,'grain'); return [join(S),copies(e,E),b]
SH=sheaf(1); PS=[]
for k in range(9): a=radians(128+R_.uniform(-3,3)+k*9.5); r=3.75+.30*(k%2); PS.append(Matrix.Translation((r*cos(a),r*sin(a),GZ))@Matrix.Rotation(k*1.3,4,'Z')@Matrix.Rotation(R_.uniform(-.08,.08),4,'X'))
for k in range(4): a=radians(140+k*17); PS.append(Matrix.Translation((3.15*cos(a),3.15*sin(a),GZ+.14))@Matrix.Rotation(a+1.3,4,'Z')@Matrix.Rotation(pi/2-.05,4,'X'))
for o in SH: again(o,PS)
def spread_(n,seed):
    r=random.Random(seed); S=[]
    for i in range(n):
        x,y=r.uniform(-.55,.55),r.uniform(-.55,.55)
        if x*x+y*y>.30: continue
        a=r.uniform(0,2*pi); l=r.uniform(.10,.30); z=r.uniform(.004,.030); d=Vector((cos(a),sin(a),r.uniform(-.06,.06)))*l/2; c=Vector((x,y,z)); S.append(tube([c-d,c+d],.0042,3,'straw',caps=False))
    return lit(join(S))
SP=spread_(300,5); PP=[]
for k in range(70):
    a=R_.uniform(0,2*pi); r=R_.uniform(.75,3.1); PP.append(Matrix.Translation((r*cos(a)+.1,r*sin(a)-.1,GZ+.004))@Matrix.Rotation(R_.uniform(0,6),4,'Z'))
again(SP,PP); EE=[]
for k in range(420): a=R_.uniform(0,2*pi); r=R_.uniform(.6,3.2); EE.append(Matrix.Translation((r*cos(a),r*sin(a),GZ+.03))@Matrix.Rotation(R_.uniform(0,6),4,'Z')@Matrix.Scale(1.45,4))
ear.data.transform(Matrix.Rotation(pi/2,4,'X')); lit(ear); again(ear,EE)
# ---- 2: the sledge with its teeth, drawn by two oxen
put(step=2,mat='oldwood',rise=True)
def sledge():
    """Two boards that curve up in front, with rows of sharp stones set into their underside; it moves towards -y."""
    L=[]; prof=[(.85,.045),(.45,.045),(0,.045),(-.45,.047),(-.68,.075),(-.86,.145),(-.97,.235)]
    for s in(1,-1): P=catmull([(s*.205,y,z) for y,z in prof],6); L.append(bar(P,.395,.045,'oldwood'))
    for y in(.55,.05,-.42): L.append(box(.84,.085,.045,(0,y,.066),.006,2,'timber'))
    L.append(tube([(-.42,-.93,.215),(0,-.93,.215),(.42,-.93,.215)],.026,10,'timber')); T=[]; r=random.Random(4)
    for j in range(17):
        for i in range(12):
            x=-.37+.74*(i+.5*(j%2)+.2)/12.0; y=.78-j*.082; o=Matrix.Translation((x+r.uniform(-.008,.008),y,.026))@Matrix.Rotation(r.uniform(-.3,.3),4,'Z')@Matrix.Scale(r.uniform(.85,1.2),4); T.append(o)
    t=loft([[(.010*w*cos(a),.020*w*sin(a),-z) for a in[2*pi*k/5 for k in range(5)]] for z,w in((-.006,1.0),(.008,.95),(.024,.12))],'darkstone',smooth=False); L.append(copies(t,T)); G={}
    for o in L: G.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G.values()]
SL=sledge(); a0=radians(-58); ctr=lambda a,r:Vector((r*cos(a),r*sin(a),GZ+.03)); HEAD=lambda a:Matrix.Rotation(a+pi,4,'Z')        # they go round against the clock
MS=Matrix.Translation(ctr(a0-.62,1.95)+Vector((0,0,.0)))@HEAD(a0-.62)
for o in SL: again(o,[MS,Matrix.Translation((3.55,1.55,GZ+.48))@Matrix.Rotation(radians(108),4,'Z')@Matrix.Rotation(radians(-62),4,'X')@Matrix.Translation((0,0,-.045))])
MO=Matrix.Translation(ctr(a0+.62,1.95))@HEAD(a0+.62)
for o in cattle('oxhide',.06): o.data.transform(Matrix.Scale(.84,4)); again(o,[MO@Matrix.Translation((s*.43,0,-.03)) for s in(1,-1)])
put(mat='timber'); tube([MO@Vector(p) for p in((-.80,-.60,1.20),(-.43,-.60,1.155),(0,-.60,1.185),(.43,-.60,1.155),(.80,-.60,1.20))],.032,12,'timber',grainy=True)
for s in(1,-1):
    for t in(1,-1): tube([MO@Vector((s*.43+t*.145,-.60,1.19)),MO@Vector((s*.43+t*.150,-.63,.90)),MO@Vector((s*.43+t*.085,-.64,.70))],.011,8,'timber')
    tube([MO@Vector((s*.43-.085,-.64,.70)),MO@Vector((s*.43,-.645,.665)),MO@Vector((s*.43+.085,-.64,.70))],.008,7,'rope')
A_,B_=MO@Vector((0,-.60,1.17)),MS@Vector((0,-.97,.235)); rope([A_.lerp(B_,i/24)-Vector((0,0,.10*sin(pi*i/24))) for i in range(25)],.016,70,'rope',strands=3,seg=5)
for i,o in enumerate(folk('wool','redwool',5200,'whitelinen')): o.data.transform(MS@Matrix.Translation((0,.12,.11))@Matrix.Rotation(.0,4,'Z')); 
gd=[MS@Vector(p) for p in((.30,-.12,.98),(.26,-.75,1.22),(.20,-1.55,1.50))]; tube(gd,.011,8,'timber',grainy=True)
# ---- 3: the winnowing fork and the shovel, the heap of grain, and the chaff
put(step=3,mat='grain',rise=True); HP=Vector((2.55,-2.05,GZ))
def heap(u,v): a=2*pi*u; r=.98*v*(1+.05*sin(3*a)+.03*sin(7*a)); return HP+Vector((r*cos(a),r*.92*sin(a),.47*(1-v**1.35)**1.0+.012*NZ.noise((r*cos(a)*9,r*sin(a)*9,4))-.002))
cloth(heap,64,26,0,'grain',1); g=lathe([(0,-.0075),(.0036,-.004),(.0042,0),(.0030,.005),(0,.0075)],5,mat='grain',n=0,sharp=0); GP=[]
for k in range(1500): u,v=R_.random(),sqrt(R_.random())*1.06; p=heap(u,min(v,1))+(Vector((cos(2*pi*u),sin(2*pi*u),0))*(v-1)*1.1 if v>1 else Vector()); GP.append(Matrix.Translation(p+Vector((0,0,.0035)))@Matrix.Rotation(R_.uniform(0,6),4,'Z')@Matrix.Rotation(R_.uniform(-.3,.3),4,'X')@Matrix.Scale(1.9,4))
g.data.transform(Matrix.Rotation(pi/2,4,'X')); lit(g,.85); again(g,GP)
CP=Vector((3.72,-.55,GZ-.01))
def chf(u,v): a=2*pi*u; r=v*(1+.10*sin(2*a+1)+.06*sin(5*a)); x,y=.95*r*cos(a),.80*r*sin(a); return CP+Vector((x,y,.25*(1-v**1.5)+.02*NZ.noise((x*6,y*6,8))))
cloth(chf,56,20,0,'chaff',1); straws(620,lambda k:CP+Vector((R_.gauss(0,.48),R_.gauss(0,.42),0))+Vector((0,0,.16)),(.03,.09),.0016,8,'chaff') if 0 else None
fl=loft([[(x,.0035*w,z) for x,w in((-.006,0),(0,1),(.006,0),(0,-1))] for z in(0,.05)],'chaff',smooth=False); FP=[]
for k in range(600): u,v=R_.random(),sqrt(R_.random())*1.12; p=chf(u,min(v,1))+(Vector((cos(2*pi*u),sin(2*pi*u),0))*(v-1)*1.3 if v>1 else Vector()); FP.append(Matrix.Translation(p+Vector((0,0,.008)))@Matrix.Rotation(R_.uniform(0,6),4,'Z')@Matrix.Rotation(R_.uniform(-.3,.3),4,'X'))
for k in range(150): q=R_.random(); FP.append(Matrix.Translation(HP.lerp(CP,.25+.75*q)+Vector((R_.gauss(0,.20),R_.gauss(0,.18),.75+.55*sin(pi*(.25+.6*q))-.55*q+R_.gauss(0,.10))))@Euler((R_.uniform(-.7,.7),R_.uniform(-.7,.7),R_.uniform(0,6))).to_matrix().to_4x4())   # the wind carries it
fl.data.transform(Matrix.Rotation(pi/2,4,'X')); lit(fl,.85); again(fl,FP)
def fork(M):
    L=[tube([M@Vector(p) for p in((0,0,0),(.006,0,.75),(0,0,1.42))],.015,10,'timber',grainy=True),bar([M@Vector((x,0,1.43)) for x in(-.15,0,.15)],.040,.030,'timber')]
    for i in range(5): x=(i-2)*.066; L.append(tube(catmull([M@Vector((x,0,1.42)),M@Vector((x*1.10,-.018,1.56)),M@Vector((x*1.16,-.065,1.74))],6),lambda t:.0095*(1-.62*t),8,'timber',grainy=True))
    rope([M@Vector((.019*cos(t),.019*sin(t),1.375+.008*t/(2*pi))) for t in[2*pi*i/12 for i in range(12*5+1)]],.0042,22,'leather',seg=5)
fork(Matrix.Translation(HP+Vector((-.50,-.30,.10)))@Matrix.Rotation(radians(18),4,'Y')@Matrix.Rotation(radians(-12),4,'X'))
M=Matrix.Translation((3.05,-3.05,GZ+.05))@Matrix.Rotation(radians(38),4,'Z')@Matrix.Rotation(radians(86),4,'X'); tube([M@Vector(p) for p in((0,0,.40),(0,.0,.95),(0,0,1.55))],.016,10,'timber',grainy=True); loft([[M@Vector((x*w,y+.03*(x*x)-.01,z)) for x,y in((-1,0),(-.5,0),(0,0),(.5,0),(1,0),(1,.014),(.5,.014),(0,.014),(-.5,.014),(-1,.014))] for z,w in((0,.125),(.04,.135),(.30,.125),(.40,.06),(.44,.022))],'timber',sharp=40)     # a shovel of wood
save('threshing')
