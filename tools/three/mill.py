"""Three mills of basalt: the saddle mill of the Old Testament with its rider, the upper stone (Deuteronomy 24:6, Judges 9:53); the hand mill of two
round stones that two women turned (Matthew 24:41); and the large mill turned by a donkey (mylos onikos, Matthew 18:6), as they stood at Capernaum."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(24); R=random.Random(24)
def worn(o,a=.0035,s=.06,c=Vector((0,0,0))):
    for v in o.data.vertices: p=v.co+c; v.co+=v.normal*(a*NZ.noise(p/s)+a*.6*NZ.noise(p/(s*.35))-a*.8*max(0,NZ.noise(p/(s*.22))-.35)*2)
    return o
def grains(n,f,mat='flour'): g=lathe([(0,-.0032),(.0013,-.0018),(.0017,0),(.0012,.0020),(0,.0032)],7,mat=mat,n=1,sharp=0); g.data.transform(Matrix.Rotation(pi/2,4,'X')); lit(g,.85); return again(g,[Matrix.Translation(f())@Matrix.Rotation(R.uniform(0,6.3),4,'Z')@Matrix.Rotation(R.uniform(-.3,.3),4,'X') for _ in range(n)])
# ---- 0: the saddle mill: one kneels behind it and pushes the rider to and fro
put(step=0,mat='darkstone',rise=True); X0=Vector((-.62,-.18,0)); M=Matrix.Translation(X0)@Matrix.Rotation(radians(12),4,'Z')
def quern(u,v):
    a=2*pi*u; return a
rows=[]
def oval(l,w,z,n=72,k=2.6,sag=0): return [Vector((abs(cos(a))**(2/k)*(1 if cos(a)>=0 else -1)*w,abs(sin(a))**(2/k)*(1 if sin(a)>=0 else -1)*l,z(abs(sin(a))**(2/k)*(1 if sin(a)>=0 else -1)) if callable(z) else z)) for a in[2*pi*i/n for i in range(n)]]
L_,W_=.245,.130; top=lambda y:.060+.045*(y*1.0+.15)**2+.030*y                          # hollowed by long use, higher at the far end
rows=[oval(L_*.80,W_*.78,0),oval(L_*.95,W_*.94,.018)]+[oval(L_,W_,lambda y,k=k:.018+(top(y)-.020-.018)*k) for k in(.35,.7,1)]+[oval(L_*.985,W_*.97,lambda y:top(y)-.006)]+[oval(L_*q,W_*q,lambda y,q=q:top(y*q)-.004*(1-q)) for q in(.95,.80,.6,.4,.2,.04)]
o=worn(loft(rows,'darkstone',sharp=0)); o.data.transform(M)
RY=-.02; rd=[]                                                                       # the rider, held at both ends
for i in range(25):
    k=-1+2*i/24; r=sqrt(max(.0,1-abs(k)**5)); rd.append([Vector((k*.185,RY+.046*r*cos(a)+.0001,top(RY/L_)+.034+.034*r*max(-.92,sin(a))*(1-.12*abs(k)))) for a in[2*pi*j/28 for j in range(28)]])
o=worn(loft(rd,'darkstone',sharp=0),.0025,.05,Vector((5,0,0))); o.data.transform(M)
def on0():
    y=R.choice((R.uniform(.05,.20),R.uniform(-.21,-.085))); x=R.gauss(0,.045); return M@Vector((max(-.11,min(.11,x)),y,top(y/L_)+.0012))
grains(150,on0)
def heap0(u,v):
    a=2*pi*u; r=v*(1+.14*sin(a*3+1)+.08*sin(a*7)); x,y=.085*r*cos(a),-.155+.045*r*sin(a); return M@Vector((x,y,top(y/L_)-.0012+.011*(1-v*v)+.0008*NZ.noise((x*90,y*90,0))))
cloth(heap0,64,12,0,'chalk')
# ---- 1: the hand mill of two round stones
put(step=1,mat='darkstone'); H=Vector((-.03,-.22,0)); r1=.185
worn(lathe([(0,0),(r1*.92,0),(r1+.004,.012),(r1+.006,.045),(r1-.004,.058),(r1*.5,.074),(.018,.084),(0,.084)],90,H,'darkstone',n=5,sharp=50),.003,.05)
up=worn(lathe([(.034,.088),(r1*.5,.079),(r1-.008,.063),(r1,.068),(r1+.001,.100),(r1-.014,.114),(r1*.62,.117),(.088,.121),(.070,.116),(.046,.100),(.034,.094),(.034,.088)],90,H,'darkstone',n=5,sharp=50),.003,.05,Vector((9,0,0)))
tube([H+Vector((0,0,.07)),H+Vector((0,0,.118))],.011,12,'timber',grainy=True); box(.066,.018,.010,H+Vector((0,0,.098)),.003,2,'timber')
hx=H+Vector((r1-.036,-.030,0)); tube([hx+Vector((0,0,.095)),hx+Vector((0,0,.16)),hx+Vector((.002,0,.235))],lambda k:.0125+.0020*sin(pi*k)**2,16,'timber',grainy=True); lathe([(0,0),(.017,0),(.018,.004),(.012,.008),(0,.009)],18,hx+Vector((0,0,.113)),'bitumen',n=2)
def hop(): a=R.uniform(0,6.3); r=.064*sqrt(R.random()); return H+Vector((r*cos(a),r*sin(a),.118-.010*(1-r/.064)+R.uniform(0,.003)))
grains(150,hop); cloth(lambda u,v:H+Vector(((r1+.008+.060*v*(1+.30*sin(u*40)))*cos(2*pi*u),(r1+.008+.060*v*(1+.30*sin(u*40)))*sin(2*pi*u),.0015+.020*(1-v)**1.6*(1+.25*sin(u*57)))),170,8,0,'chalk')
cloth(lambda u,v:H+Vector(((u-.5)*.66+.008*sin(v*20),(v-.5)*.62+.008*sin(u*23),.0006+.0006*sin(u*31+v*17))),40,40,.0012,'linen')
# ---- 2: the large mill, turned by a donkey
put(step=2,mat='darkstone',rise=True); G=Vector((.72,.32,0)); lathe([(0,0),(.47,0),(.49,.02),(.49,.15),(.475,.17),(.405,.172),(.395,.150),(.30,.146),(0,.146)],96,G,'limestone',n=3,sharp=50)
worn(lathe([(0,.14),(.285,.14),(.288,.24),(.270,.30),(.200,.47),(.120,.66),(.070,.77),(0,.80)],96,G,'darkstone',n=4,sharp=50),.0028,.07)
Zw=.52+.06                                                                          # the upper stone: two hollow cones, waist to waist
prof=[(.318,.265),(.345,.262),(.356,.285),(.345,.360),(.262,Zw-.06),(.235,Zw),(.262,Zw+.06),(.345,.800),(.356,.875),(.345,.898),(.315,.895),(.205,Zw+.07),(.150,Zw+.01),(.180,Zw-.05),(.300,.300),(.318,.265)]
worn(lathe(prof,96,G,'darkstone',n=5,sharp=55),.0028,.07,Vector((4,4,0)))
for a in(radians(20),radians(200)):                                                 # square lugs at the waist for the beam
    d=Vector((cos(a),sin(a),0)); o=box(.14,.135,.15,(0,0,0),.012,3,'darkstone'); o.data.transform(Matrix.Translation(G+d*.285+Vector((0,0,Zw-.075)))@Matrix.Rotation(a,4,'Z')); worn(o,.004,.06)
d=Vector((cos(radians(20)),sin(radians(20)),0)); nrm=Vector((-d.y,d.x,0))
for s in(1,-1): bar([G+d*(s*.34)+Vector((0,0,Zw-.10)),G+d*(s*.34)+Vector((0,0,1.06))],.060,.050,'timber',up=nrm)
bar([G-d*.42+Vector((0,0,1.06)),G+d*.42+Vector((0,0,1.06))],.066,.066,'timber'); bar([G+d*.30+Vector((0,0,Zw)),G+d*1.02+Vector((0,0,Zw+.05))],.062,.062,'timber')
for s in(1,-1):
    for z in(Zw-.03,Zw+.04): P=[G+d*(s*.34)+d*.042*cos(t)+nrm*.046*sin(t)+Vector((0,0,z+.004*sin(t))) for t in[2*pi*i/20 for i in range(21)]]; rope(P,.0075,9,'rope',seg=5)
def hopper(): a=R.uniform(0,6.3); r=.245*sqrt(R.random()); return G+Vector((r*cos(a),r*sin(a),.800+.035*(1-r/.25)+R.uniform(0,.004)))
grains(520,hopper); lathe([(0,.834),(.12,.820),(.262,.800)],60,G,'flour',n=3,sharp=0); cloth(lambda u,v:G+Vector(((.300+.090*v)*cos(2*pi*u),(.300+.090*v)*sin(2*pi*u),.150+.055*(1-v)**1.4*(1+.2*sin(u*50)))),120,8,0,'chalk')
save('mill')
