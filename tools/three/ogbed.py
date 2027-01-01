"""The bed of King Og of Bashan, Deuteronomy 3:11: of iron, 9 cubits long and 4 wide. Its form is that of the beds of the time known from pictures
and clay models: a frame on four legs with a raised end, laced with cords."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(31); L,W=9*CUBIT,4*CUBIT; Z=.78; T=.11
put(step=0,mat='iron',rise=True)
def forged(o,a=.0022):                                                              # the marks of the hammer
    for v in o.data.vertices: v.co+=v.normal*(a*NZ.noise(v.co/.045)+a*.7*NZ.noise(v.co/.11+Vector((3,1,7))))
    return o
def beam(P,w,h):
    P=[Vector(p) for p in P]; Q=[]
    for a,b in zip(P,P[1:]): n=max(1,int((b-a).length/.05)); Q+=[a.lerp(b,i/n) for i in range(n)]
    return forged(bar(Q+[P[-1]],w,h,'iron',bevel=.18))
X,Y=L/2-T/2,W/2-T/2
for s in(1,-1):
    beam([(-L/2,s*Y,Z),(L/2,s*Y,Z)],T,T); beam([(s*X,-Y+T/2,Z),(s*X,Y-T/2,Z)],T*.9,T*.9)
def leg(x,y,top):                                                                   # square legs that grow thinner downward and stand on a plate
    P=[Vector((x,y,.03+(top-.03)*i/16)) for i in range(17)]; forged(bar(P,.135,.135,'iron',up=(1,0,0),bevel=.16,taper=lambda t:.72+.28*t**1.3),.0026); forged(box(.19,.19,.034,(x,y,0),.008,3,'iron'),.002)
def rivet(at,d,r=.016): o=lathe([(0,r*.75),(r*.55,r*.62),(r*.9,r*.25),(r,0),(0,0)],14,mat='iron',n=2); o.data.transform(stand(at,d))
for sx in(1,-1):
    for sy in(1,-1): leg(sx*X,sy*Y,Z+T/2+.02)
for s in(1,-1): beam([(-X,s*Y,.34),(X,s*Y,.34)],.050,.050); beam([(s*X,-Y,.34),(s*X,Y,.34)],.050,.050)
beam([(0,-Y,.34),(0,Y,.34)],.050,.050); beam([(0,-Y,Z),(0,Y,Z)],.075,.075)
for s in(1,-1): leg(0,s*Y,Z-T/2+.01)
H=.86; HX=-X                                                                        # the raised end for the head: flat posts that curl back at the top, and straps of iron riveted across one another
def post(s,t): return Vector((HX-.16*t**2,s*Y,Z+.04+H*t))
for s in(1,-1):
    P=[post(s,i/16) for i in range(17)]; e=P[-1]; P+=[e+Vector((-.075*(1-cos(a))-.03*sin(a),0,.075*sin(a))) for a in[radians(q) for q in range(20,260,20)]]
    forged(bar(P,.085,.042,'iron',up=(0,0,1) if 0 else (1,0,.1),bevel=.2),.0018)
def strap(A,B,w=.055,t=.016,n=40): forged(bar([Vector(A).lerp(Vector(B),i/n) for i in range(n+1)],w,t,'iron',up=(1,0,.15),bevel=.2),.0012)
for t,w in((.16,.06),(.60,.05),(.94,.075)): strap(post(-1,t)+Vector((.024,0,0)),post(1,t)+Vector((.024,0,0)),w); [rivet(post(s,t)+Vector((.033,0,0)),(1,0,.1)) for s in(1,-1)]
for i in range(8):
    f=-1+2*(i+.5)/8; g=f+2/8*(1 if i%2==0 else -1)*.98; A,B=post(f,.16)+Vector((.036,0,0)),post(g,.60)+Vector((.036,0,0)); strap(A,B,.036,.012,14); rivet(A+Vector((.006,0,0)),(1,0,.1),.012); rivet(B+Vector((.006,0,0)),(1,0,.1),.012)
strap((X,-Y,Z+.20),(X,Y,Z+.20),.06,.022)                                            # a low rail at the feet
for s in(1,-1): beam([(X,s*Y,Z+.04),(X,s*Y,Z+.26)],.085,.042)
# ---- 1: laced with cords, over and under
put(step=1,mat='rope',rise=True); NX=34; NY=15; r=.0115
def lace(a,b,n,ph,horizontal):
    P=[]
    for i in range(n*3+1): t=i/(n*3); q=a.lerp(b,t); q.z+=.011*cos(t*n*pi+ph*pi)-.020*sin(pi*t); P.append(q)
    return tube(P,r,7,'rope')
for i in range(NX): x=-X+T*.3+(2*X-T*.6)*(i+.5)/NX; lace(Vector((x,-Y,Z+.035)),Vector((x,Y,Z+.035)),NY,i%2,0)
for j in range(NY): y=-Y+T*.3+(2*Y-T*.6)*(j+.5)/NY; lace(Vector((-X,y,Z+.035)),Vector((X,y,Z+.035)),NX,(j+1)%2,1)
wrap=tube([(0,.071*cos(t),.071*sin(t)) for t in[2*pi*i/20 for i in range(20)]],r,7,'rope',closed=True)     # the turns round the frame
PL=[]
for i in range(NX): x=-X+T*.3+(2*X-T*.6)*(i+.5)/NX; PL+=[Matrix.Translation((x,s*Y,Z)) for s in(1,-1)]
for j in range(NY): y=-Y+T*.3+(2*Y-T*.6)*(j+.5)/NY; PL+=[Matrix.Translation((s*X,y,Z))@Matrix.Rotation(pi/2,4,'Z') for s in(1,-1)]
again(wrap,PL)
# ---- 2: bedding, so that one sees what it is
put(step=2,mat='linen',rise=True); ML,MW,MH=L-.34,W-.26,.20
def pad(u,v,top):
    x=(u-.5)*ML; y=(v-.5)*MW; ex=min(u,1-u)*ML; ey=min(v,1-v)*MW; e=min(ex,ey); f=min(1,e/.10); k=sqrt(max(0,1-(1-f)**2)); h=MH*.5*k
    q=.010*NZ.noise((x/.5,y/.4,1))+.006*NZ.noise((x/.16,y/.16,4)); d=.018*math.exp(-(((x/.42+.5)%1-.5)**2+((y/.42+.5)%1-.5)**2)/.010)*f
    return Vector((x+.02,y,Z+.045+MH*.5+(h+q*k-d if top else -h)))
join([cloth(lambda u,v:pad(u,v,True),150,70,0,'linen',3),cloth(lambda u,v:pad(1-u,v,False),60,30,0,'linen',3)])
put(mat='purple')                                                                   # a cover, folded back, that hangs over both long sides
def cover(u,v):
    x=-.55+u*(ML/2+.55-.04); s=(v-.5)*2; w=MW/2+.02; a=abs(s)*(w+.42); z0=Z+.045+MH+.030
    if a<w: y=a; z=z0-.055*max(0,(a-w+.10)/.10)**2
    else: y=w+.030+.018*sin(x*13+1.5*sin(x*3))*min(1,(a-w)/.2); z=z0-.055-(a-w)
    q=.008*NZ.noise((x/.3,s*3,2))+.006*sin(x*2.1+s*4)*.5; return Vector((x+.02,(1 if s>=0 else -1)*y,z+q))
cloth(cover,150,110,.008,'purple',4)
put(mat='wool')
for k,y in((0,-.42),(1,.42)):                                                       # two pillows
    def pil(u,v,t):
        a,b=2*u-1,2*v-1; e=max(0,1-a**4)*max(0,1-b**4); h=.115*e**.45; return Vector((a*.21*(1-.05*b*b)-L/2+.44,y+b*.36*(1-.06*a*a),Z+.045+MH+.075+(h if t else -h*.75)+.006*NZ.noise((a*2,b*2,k*5))))
    join([cloth(lambda u,v:pil(u,v,True),30,44,0,'wool',1),cloth(lambda u,v:pil(1-u,v,False),30,44,0,'wool',1)])
save('ogbed')
