# The bronze serpent on a pole, Numbers 21:8-9. Its size is not given; a pole of 2.8 m here.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
random.seed(4); new(); H=2.8
put(step=0,mat='timber'); P=[Vector((.010*sin(i*.35),.008*sin(i*.23+1),H*i/70)) for i in range(71)]
tube(P,lambda t:.040-.010*t+.0012*sin(t*41)+.0008*sin(t*97),28,'timber',grainy=True); b=tube([Vector((-.36+.72*i/24,-.030,2.47+.006*sin(i*.6))) for i in range(25)],lambda t:.023-.004*abs(t-.5)*2+.0008*sin(t*40),22,'timber',grainy=True)
for k in range(9):       # lashed with cord
    a=radians(45 if k%2 else -45); u=(k//2-2)*.0062; R=.045; Q=[]
    for i in range(33):
        t=2*pi*i/32; d=Vector((cos(a),0,sin(a))); e=Vector((-sin(a),0,cos(a))); Q.append(Vector((0,-.014,2.47))+d*(.047*cos(t))+Vector((0,.043*sin(t),0))+e*u)
    tube(Q[:-1],.0036,7,'rope',closed=True)
put(step=0,mat='pebble')
for i in range(26):      # stones wedged round its foot
    a=2*pi*i/13+random.uniform(-.15,.15); r=(.115 if i<13 else .20)+random.uniform(-.015,.02); s=random.uniform(.045,.075); bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=4,radius=1); o=mesh('rock',bm,'stone',sharp=0); rough(o,.20,.9,i); o.data.transform(Matrix.Translation((r*cos(a),r*sin(a),s*.42 if i>=13 else s*.62))@Matrix.Rotation(random.uniform(0,6),4,'Z')@Matrix.Diagonal((s,s*random.uniform(.7,1),s*.72,1)))
# 1 - the serpent: scales in rows, a pale belly of broad plates, coiled round the pole and over the crossbar
put(step=1,mat='bronze'); C=[]
for i in range(150):
    t=i/149; a=2*pi*(3.35*t)+.6; r=.070+.010*sin(t*9)-.012*(1-t)**3; z=1.02+1.28*t; C.append(Vector((r*cos(a),r*sin(a)-.002,z)))
last=C[-1]; C=[Vector((.052,.018,.985-.0)) if False else c for c in C]+catmull([last,(-.02,-.085,2.40),(-.13,-.085,2.50),(-.20,-.03,2.535),(-.17,.055,2.530),(-.04,.080,2.545),(.09,.060,2.585),(.150,-.02,2.640),(.110,-.110,2.700),(.030,-.170,2.735),(-.01,-.235,2.735)],14)[1:]
L=[0]
for a,b in zip(C,C[1:]): L.append(L[-1]+(b-a).length)
def at(s):
    import bisect
    s=max(0,min(L[-1]-1e-6,s)); i=min(len(L)-2,max(0,bisect.bisect_right(L,s)-1)); return C[i].lerp(C[i+1],(s-L[i])/(L[i+1]-L[i]))
n=1100; S=[at(L[-1]*i/(n-1)) for i in range(n)]
for _ in range(6): S=[S[0]]+[(S[i-1]+S[i]*2+S[i+1])/4 for i in range(1,n-1)]+[S[-1]]
F=frames(S,up=(0,0,1)); seg=54; bm=bmesh.new(); V=[]
axis=lambda p:Vector((0,0,0)) if p.z<2.33 else Vector((0,0,-1))
for i,(p,(s,u)) in enumerate(zip(S,F)):
    t=i/(n-1); r=.041*(min(1,(t/.42))**.75*.86+.14)*(1-.42*max(0,(t-.90)/.10)**1.3); r=max(.0035,r)
    out=(p-Vector((0,0,p.z))) if p.z<2.34 else Vector((0,0,1)); d=(S[min(n-1,i+1)]-S[max(0,i-1)]).normalized(); out=(out-d*d.dot(out)); out=out.normalized() if out.length>1e-5 else u; w=min(1,max(0,(p.z-2.28)/.12)); side=d.cross(out); ring_=[]
    for k in range(seg):
        a=2*pi*k/seg; belly=abs(((a+pi)%(2*pi))-pi)>2.25; row_=i/5.0; q=(k/seg*18+.5*(int(row_)%2))%1; v=row_%1
        bump=0 if belly else .00125*(1-(2*abs(q-.5))**2.2)*(1-(v)**2)*(r/.031); plate=.0011*(1-((i/9)%1)**2)*(r/.031) if belly else 0
        ring_.append(bm.verts.new(p+(out*cos(a)*.94+side*sin(a))*(r+bump+plate)))
    V.append(ring_)
for a,b in zip(V,V[1:]):
    for k in range(seg): bm.faces.new((a[k],a[(k+1)%seg],b[(k+1)%seg],b[k]))
bm.faces.new(V[0]); mesh('snake',bm,sharp=0)
tip=S[-1]; d=(S[-1]-S[-12]).normalized(); d=(d+Vector((0,0,-.10))).normalized(); up=(Vector((0,0,1))-d*d.z).normalized(); sd=d.cross(up); bm=bmesh.new(); V=[]; put(mat='gold')
prof=[(-.030,.018,.017,0),(-.012,.0225,.0185,.0),(.010,.030,.0205,.001),(.034,.0335,.0205,.001),(.058,.0295,.0175,-.001),(.080,.0225,.0135,-.0035),(.098,.0155,.0100,-.006),(.108,.0085,.0060,-.0075),(.111,.001,.001,-.008)]
Q=catmull([(a,b,c) for a,b,c,_ in prof],5); Z=catmull([(e,0,0) for *_,e in prof],5)
for q,z in zip(Q,Z):
    V.append([bm.verts.new(tip+d*q.x+sd*(q.y*cos(a)*(1-.10*max(0,sin(a))))+up*(max(q.z,.0005)*(sin(a) if sin(a)>0 else .80*sin(a))+z.x+(.0035*math.exp(-((q.x-.045)/.018)**2)*math.exp(-((abs(cos(a))-.72)/.22)**2) if sin(a)>0 else 0))) for a in[2*pi*k/48 for k in range(48)]])
for a,b in zip(V,V[1:]):
    for k in range(48): bm.faces.new((a[k],a[(k+1)%48],b[(k+1)%48],b[k]))
bm.faces.new(V[-1]); mesh('head',bm,sharp=0)
for s in(1,-1):
    e=tip+d*.050+sd*s*.0245+up*.0100; q=lathe([(0,.0056),(.0035,.0045),(.0055,.001),(.0056,-.002)],20,mat='onyxdark',n=2); q.data.transform(stand(e,(sd*s*.75+up*.62+d*.2))); q=lathe([(.0056,0),(.0075,.0012),(.0082,-.0008)],24,mat='gold',n=2); q.data.transform(stand(e,(sd*s*.75+up*.62+d*.2)))
    q=lathe([(0,.0006),(.0012,.0003),(.0014,0)],10,mat='onyxdark',n=0); q.data.transform(stand(tip+d*.1035+sd*s*.0052+up*-.0030,(sd*s*.6+up*.6+d*.5)))
    tube([tip+d*x+sd*s*y+up*z for x,y,z in[(.020,.0325,-.0050),(.045,.0330,-.0060),(.070,.0262,-.0070),(.092,.0180,-.0082),(.106,.0085,-.0092)]],.0009,6,'onyxdark')
T=[tip+d*.108+up*-.0088,tip+d*.135+up*-.0095,tip+d*.150+up*-.012]; tube(T,.0014,8,'bronze')
for s in(1,-1): tube([T[-1],T[-1]+d*.012+sd*s*.005+up*-.001,T[-1]+d*.022+sd*s*.012+up*.001],lambda t:.0011-.0007*t,6,'bronze')
save('serpent')
