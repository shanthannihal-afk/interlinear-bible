"""The upper room, Mark 14:12-26; Luke 22:7-20; John 13: a large room upstairs, furnished and ready. Low tables with cushions round them, because people reclined at a
feast (Luke 22:14; John 13:23-25); bread and the cup."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(27); R_=random.Random(27); X,Y=4.9,3.8; T=.46; H1=2.75; H2=3.05; G=.10; F=G+H1+.30; LOW=.66
# ---- 0: the house below, with stairs outside
put(step=0,mat='earth',rise=True)
def gr(u,v):
    a=2*pi*u; n=6; c,s=cos(a),sin(a); rr=(abs(c)**n+abs(s)**n)**(-1/n)*(1+.02*sin(3*a+1)+.015*sin(7*a)); x,y=(X+1.5)*c*rr*v,(Y+2.1)*s*rr*v-.5; return Vector((x,y,(G+.015*NZ.noise((x,y,3)))*(1-max(0,(v-.92)/.08)**2)))
cloth(gr,90,30,0,'earth',8); S=Stones('limestone',4,5,.022,(.62,T,.305),.028)
ashlar(S,turned(-X,-Y+T/2,0,G),2*X,H1+.30,[(5.9,6.95,0,2.13),(8.0,8.6,1.25,1.83)]); ashlar(S,turned(-X,Y-T/2,0,G),2*X,H1+.30)
for s in(-1,1): ashlar(S,turned(s*(X-T/2),-Y+T,pi/2,G),2*Y-2*T,H1+.30,[(3.0,3.6,1.25,1.83)] if s>0 else ())
S.lay(); box(1.35,T+.06,.24,(-X+6.42,-Y+T/2,G+2.13),.02,2,'limestone'); box(1.04,.07,2.13,(-X+6.42,-Y+T*.72,G),.01,1,'oldwood'); [box(.02,.02,2.05,(-X+6.0+i*.21,-Y+T*.72-.04,G+.03),.004,1,'darkskin') for i in range(1,5)]
for x in(-X+8.3,): box(.60,.05,.58,(x,-Y+T*.75,G+1.25),0,1,'darkskin')
box(.05,.62,.60,(X-T*.75,-Y+T+3.3,G+1.24),0,1,'darkskin')
n=15; W=1.05; DX=-X+.62                                                                  # the stairs, up along the front wall to the door at the left
for i in range(n): box(.36,W,(F-G)*(i+1)/n,(DX+.80+(n-1-i)*.30,-Y-W/2,G),.02,2,'limestone')
box(1.28,W,F-G,(DX+.02,-Y-W/2,G),.02,2,'limestone')
# ---- 1: the large room upstairs
put(step=1,mat='timber',rise=True)
for i in range(11): y=-Y+.5+i*(2*Y-1.0)/10; 
FL=Stones('whitestone',7,5,.010,(.72,.72,.07),.012)
m=12; w=(2*X-2*T)/m; r=9; h=(2*Y-2*T)/r
for i in range(m):
    for j in range(r): FL.at(Matrix.Translation((-X+T+w*(i+.5),-Y+T+h*(j+.5),F-.03))@Matrix.Diagonal((w/.72*.985,h/.72*.985,1,1)))
FL.lay(); box(2*X-2*T,2*Y-2*T,.20,(0,0,F-.26),0,1,'mud')
S=Stones('limestone',14,5,.022,(.62,T,.305),.028); put(mat='limestone')
ashlar(S,turned(-X,Y-T/2,0,F),2*X,H2,[(2.0,2.75,1.1,2.14),(7.05,7.8,1.1,2.14)]); ashlar(S,turned(-X+T/2,-Y+T,pi/2,F),2*Y-2*T,H2,[(2.95,3.7,1.1,2.14)])
ashlar(S,turned(X-T/2,-Y+T,pi/2,F),2*Y-2*T,LOW); ashlar(S,turned(-X,-Y+T/2,0,F),1.95,H2,[(.22,1.22,0,2.13)]); ashlar(S,turned(-X+1.95,-Y+T/2,0,F),2*X-1.95,LOW); S.lay()
box(1.35,T+.04,.24,(-X+.72,-Y+T/2,F+2.13),.02,2,'limestone')
for x in(-X+2.375,-X+7.425): box(1.05,T+.05,.20,(x,Y-T/2,F+2.14),.02,2,'limestone'); [box(.035,.035,1.04,(x-.30+.12*i,Y-T*.55,F+1.1),.004,1,'timber') for i in range(6)]; [box(.74,.03,.035,(x,Y-T*.55,F+1.1+.17*i),.004,1,'timber') for i in range(1,6)]
box(T+.05,1.05,.20,(-X+T/2,-Y+T+3.325,F+2.14),.02,2,'limestone'); [box(.035,.035,1.04,(-X+T*.55,-Y+T+3.025+.12*i,F+1.1),.004,1,'timber') for i in range(6)]
def plas(w,h,M,gaps=()):                                                               # white plaster on the walls inside
    xs=sorted({0,w}|{g[k] for g in gaps for k in(0,1)}); zs=sorted({0,h}|{g[k] for g in gaps for k in(2,3)})
    for a,b in zip(xs,xs[1:]):
        for c,d in zip(zs,zs[1:]):
            if any(g[0]<=a and b<=g[1] and g[2]<=c and d<=g[3] for g in gaps): continue
            o=box(b-a+.001,.03,d-c+.001,((a+b)/2,0,c),0,1,'whitewash'); even(o,1.2); o.data.transform(M)
plas(2*X-2*T,H2,turned(-X+T,Y-T-.01,0,F),[(2.0-T,2.75-T,1.1,2.14),(7.05-T,7.8-T,1.1,2.14)]); plas(2*Y-2*T,H2,turned(-X+T+.01,-Y+T,pi/2,F),[(2.95,3.7,1.1,2.14)])
plas(2*Y-2*T,LOW,turned(X-T-.01,-Y+T,pi/2,F)); plas(2*X-T-1.95,LOW,turned(-X+1.95,-Y+T+.01,0,F))
# ---- 2: furnished and ready: low tables, and cushions round them
put(step=2,mat='cedar',rise=True); TZ=.34; TW=.62; BX=1.95; YB=1.05; YF=-1.55
def table(x0,x1,y0,y1):
    nx=max(1,int(round((x1-x0)/.21))) if (x1-x0)<(y1-y0) else 1; ny=max(1,int(round((y1-y0)/.21))) if nx==1 else 1
    for i in range(nx):
        for j in range(ny): box((x1-x0)/nx-.004,(y1-y0)/ny-.004,.035,(x0+(x1-x0)*(i+.5)/nx,y0+(y1-y0)*(j+.5)/ny,F+TZ-.035),.006,2,'cedar')
    lx=[x0+.10,x1-.10]; ly=[y0+.10,y1-.10]; 
    if x1-x0>2: lx=[x0+.10,(x0+x1)/2,x1-.10]
    if y1-y0>2: ly=[y0+.10,(y0+y1)/2,y1-.10]
    for x in lx:
        for y in ly: lathe([(0,0),(.030,0),(.034,.02),(.022,.07),(.030,.15),(.022,.24),(.034,TZ-.04),(0,TZ-.04)],14,(x,y,F),'cedar',n=2)
    bar([(x0+.06,y0+.05,F+TZ-.065),(x1-.06,y0+.05,F+TZ-.065)],.03,.06,'cedar'); bar([(x0+.06,y1-.05,F+TZ-.065),(x1-.06,y1-.05,F+TZ-.065)],.03,.06,'cedar')
table(-BX-TW/2,BX+TW/2,YB-TW/2,YB+TW/2)
for s in(-1,1): table(s*BX-TW/2,s*BX+TW/2,YF,YB-TW/2-.02)
def cushion(l,w,h,mat,puff=.04):
    def f(u,v):
        a=2*pi*u; n=5; c,s=cos(a),sin(a); rr=(abs(c)**n+abs(s)**n)**(-1/n); t=v*pi; q=sin(t)**.5 if 0<t<pi else 0; return Vector((w/2*c*rr*q,l/2*s*rr*q,h/2-cos(t)*(h/2)+puff*.3*max(0,-cos(t))*(1-(abs(c*rr*q))**3)))
    o=cloth(f,36,10,0,mat,1); grain(o,lambda c:(c.x,c.y,c.z)); return o
def place(mats):
    """A mat to recline on, with a cushion for the arm at its head (towards -y)."""
    a=cushion(1.75,.66,.11,mats[0]); b=cushion(.30,.58,.17,mats[1]); b.data.transform(Matrix.Translation((0,-.70,.085))); L=[a,b]
    for y in(-.42,.55,.66): L.append(tube([(x*.335,y,.116+.010*(1-x*x)) for x in(-1,-.5,0,.5,1)],.008,5,mats[2]))
    G_={}
    for o in L: G_.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G_.values()]
K=[place(q) for q in(('redwool','linen','b_gold'),('bluewool','linen','wool'),('wool','redwool','bluewool'),('purple','linen','wool'))]; PL=[]
for i in range(5): PL.append((turned(-1.86+i*.93,YB+TW/2+.98,-.28,F+.005),i))
for s in(-1,1):
    for i in range(4): PL.append((turned(s*(BX+TW/2+.98),YF+.22+i*.70,(-pi/2 if s<0 else pi/2)*-1*-1 if 0 else (pi/2 if s<0 else -pi/2)+(-.20),F+.005),i+(2 if s<0 else 1)))
crowd(K,PL)
# ---- 3: lamps, water jars, and a basin with a towel
put(step=3,mat='bronze',rise=True)
def stand_(x,y,h=1.25):
    L=[tube([(0,0,.10),(0,0,h)],.013,10,'bronze'),lathe([(0,h-.02),(.03,h-.01),(.075,h+.012),(.085,h+.03),(.075,h+.028),(0,h+.015)],24,mat='bronze',n=2),lathe([(0,.10),(.02,.11),(.032,.14),(.02,.17),(0,.18)],16,mat='bronze',n=2)]
    for k in range(3): a=2*pi*k/3+.3; L.append(tube(catmull([(0,0,.14),(.09*cos(a),.09*sin(a),.13),(.17*cos(a),.17*sin(a),.03),(.21*cos(a),.21*sin(a),.01)],5),.010,8,'bronze'))
    o=join(L); o.data.transform(Matrix.Translation((x,y,F))); lp=saucer(.050,.024); lp['mat']='pottery'; lp.data.transform(Matrix.Translation((x,y,F+h+.016))); flame((x,y-.045,F+h+.036),.045,.008)
for x,y in((-2.55,2.95),(2.55,2.95),(0,-.35),(-3.95,-2.3)): stand_(x,y)
st=lathe([(0,0),(.15,0),(.16,.04),(.13,.07),(.24,.20),(.27,.42),(.26,.60),(.285,.62),(.285,.66),(.235,.66),(.225,.45),(.15,.16),(0,.14)],32,mat='whitestone',n=2,sharp=40); again(st,[Matrix.Translation((-X+T+.42+.66*i,Y-T-.40,F)) for i in range(2)]+[Matrix.Translation((X-T-.42-.66*i,Y-T-.40,F)) for i in range(2)])
bring('basin',Matrix.Translation((3.85,-2.35,F)),9000)
# ---- 4: the bread and the cup
put(step=4,mat='flour',rise=True); ZT=F+TZ; br=lathe([(0,.0),(.085,.002),(.108,.012),(.104,.024),(.075,.034),(0,.038)],28,mat='flour',n=3,sharp=0); rough(br,.006,.05,3); BP=[(0,YB-.02)]+[(-1.45,YB+.05),(1.35,YB-.06),(-BX+.04,.10),(BX-.03,-.05),(-BX-.02,-1.05),(BX+.03,-1.15)]
again(br,[Matrix.Translation((x,y,ZT))@Matrix.Rotation(i,4,'Z')@Matrix.Scale(1.15 if i==0 else 1,4) for i,(x,y) in enumerate(BP)]+[Matrix.Translation((x+.02,y+.01,ZT+.034))@Matrix.Rotation(i+2,4,'Z')@Matrix.Scale(.94,4) for i,(x,y) in enumerate(BP) if i])
cup_=lathe([(0,0),(.040,.0),(.042,.006),(.014,.018),(.011,.040),(.020,.052),(.046,.072),(.054,.105),(.052,.128),(.048,.128),(.046,.100),(.030,.072),(0,.066)],36,(.32,YB-.02,ZT),'silver',n=3); lathe([(0,.106),(.0475,.106)],30,(.32,YB-.02,ZT),'wine',n=0)
jg=lathe([(0,0),(.055,.0),(.060,.012),(.095,.08),(.090,.15),(.045,.205),(.036,.235),(.046,.262),(.040,.262),(.030,.235),(.03,.20)],28,mat='pottery',n=3); hd=tube(catmull([(.040,0,.235),(.095,0,.235),(.112,0,.18),(.088,0,.125)],6),.009,8,'pottery'); jg=join([jg,hd]); again(jg,[Matrix.Translation((x,y,ZT))@Matrix.Rotation(a,4,'Z') for x,y,a in((-.62,YB+.10,.4),(-BX+.08,-.55,2),(BX+.05,.40,1))])
bw=lathe([(0,.0),(.035,0),(.038,.008),(.080,.034),(.092,.050),(.088,.050),(.070,.032),(0,.014)],30,mat='pottery',n=3); oil=lathe([(0,.030),(.066,.030)],24,mat='oil',n=0); BW=[(-.98,YB-.05),(.85,YB+.06),(-BX-.02,-.28),(BX+.02,-.55),(-BX+.05,-1.32),(1.75,YB+.05)]
for o in(bw,oil): again(o,[Matrix.Translation((x,y,ZT)) for x,y in BW])
save('upperroom')
