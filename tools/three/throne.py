"""The throne of Solomon, 1 Kings 10:18-20; 2 Chronicles 9:17-19: ivory overlaid with pure gold, six steps, a back with a round top, armrests on
both sides with a lion beside each, twelve lions on the steps, one at either end of each, and a footstool of gold fastened to it."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from beasts import *
new(); random.seed(6); RI,TR,WS=.21,.74,3.9; Z0=6*RI; YP=5*TR; W,SD,SH_,BH,TH=1.02,.72,.58,1.92,.075; YF=YP+1.55; YB=YF+SD; BACK=YB+.85
# ---- 0: six steps
put(step=0,mat='whitestone',rise=True)
for i in range(6):
    y0=i*TR; n=5; w=WS/n
    for k in range(n): box(w-.006,BACK-y0-(0 if i==5 else 0),RI-.004,(-WS/2+w*(k+.5),(y0+BACK)/2,i*RI),.008,2)
    moulding_=[(x,y0-.012,i*RI+RI-.045) for x in(-WS/2-.012,WS/2+.012)]; bar([Vector(moulding_[0]),Vector(moulding_[1])],.030,.040,'whitestone')
T=lambda x,y,z:Vector((x,y,Z0+z))
# ---- 1: the throne of ivory
put(step=1,mat='ivory',rise=True)
def arch(w,top,z0,n=36): r=w/2; return [(r,z0)]+[(r*cos(pi*i/n),top-r+r*sin(pi*i/n)) for i in range(n+1)]+[(-r,z0)]
def slab(P,y0,y1,mat='ivory',turn=None): return loft([[T(x,y,z) for x,z in P] for y in(y0,y1)],mat,smooth=False,sharp=20)
slab(arch(W,BH,.0),YB-TH,YB); box(W,SD,.085,T(0,YF+SD/2,SH_-.085),.012,3)
for s in(1,-1):
    box(.085,.085,SH_+.30,T(s*(W/2-.0425),YF+.0425,0),.010,3); box(.055,SD-.10,SH_-.10,T(s*(W/2-.0425),YF+SD/2,.05),.008,2); box(.045,SD-.10,.27,T(s*(W/2-.0425),YF+SD/2,SH_),.008,2)
    bar(catmull([T(s*(W/2-.0425),YB-.02,SH_+.36),T(s*(W/2-.0425),YF+SD*.5,SH_+.325),T(s*(W/2-.0425),YF+.06,SH_+.315),T(s*(W/2-.0425),YF-.05,SH_+.325)],8),.105,.050,'ivory')
box(W-.17,.05,SH_-.14,T(0,YF+.045,.03),.008,2)
# ---- 2: overlaid with pure gold, with a footstool of gold
put(step=2,mat='gold',rise=True); q=.006
def edge(P,y,r=.019): return tube([T(x,y,z) for x,z in P],r,10,'gold',flat=.8)
edge(arch(W-.02,BH-.01,.02),YB-TH-.004); edge(arch(W-.02,BH-.01,.02),YB+.004); edge(arch(W-.20,BH-.10,SH_+.05),YB-TH-.003,.010); edge(arch(W-.27,BH-.135,SH_+.05),YB-TH-.003,.006)
B=arch(W-.11,BH-.055,SH_+.06,60); ln=[0]
for a,b in zip(B,B[1:]): ln.append(ln[-1]+math.hypot(b[0]-a[0],b[1]-a[1]))
def onb(t):
    t*=ln[-1]; i=max(0,min(len(B)-2,next((k for k in range(len(ln)) if ln[k]>=t),len(ln)-1)-1)); u=(t-ln[i])/max(1e-9,ln[i+1]-ln[i]); return B[i][0]+(B[i+1][0]-B[i][0])*u,B[i][1]+(B[i+1][1]-B[i][1])*u
ds=lathe([(0,.011),(.012,.009),(.020,.003),(.024,0)],16,mat='gold',n=3,sharp=0); M=[]
for k in range(58): x,z=onb((k+.5)/58); M.append(stand(T(x,YB-TH-.001,z),(0,-1,0)))
copies(ds,M)
for y0,s in((YB-TH-.004,1),): loft([[T(x*.985,y0+.0035*k,z) for x,z in arch(W-.29,BH-.145,SH_+.055)] for k in(0,1)],'gold',smooth=False)                             # a sheet of gold on the back
for y in(YB+.002,): loft([[T(x,y+.003*k,z) for x,z in arch(W-.10,BH-.05,.06)] for k in(0,1)],'gold',smooth=False)
def flower(at,out,r,mat='ivory'):
    """An open flower."""
    L=[lathe([(0,.010),(.3*r,.008),(.34*r,0)],16,mat='gold',n=2,sharp=0)]
    for k in range(8):
        a=2*pi*k/8; d=Vector((cos(a),sin(a),0)); s_=Vector((-sin(a),cos(a),0)); L.append(loft([[d*(r*(.28+.72*t))+s_*(r*.30*w*cos(b))+Vector((0,0,.004+.010*sin(pi*t)*max(0,sin(b))+.002)) for b in[2*pi*j/10 for j in range(10)]] for t,w in((0,.35),(.35,.95),(.7,1.0),(.92,.55),(1,.06))],mat,sharp=0))
    for o in L: o.data.transform(stand(at,out))
flower(T(0,YB-TH-.005,BH-.42),(0,-1,0),.16)
for o in [datepalm(.62,'ivory')] if True else []:
    o=o if not isinstance(o,(list,tuple)) else join(list(o)); me=o.data; lo=min(v.co.z for v in me.vertices); hi=max(v.co.z for v in me.vertices); k=.50/(hi-lo); ys=[v.co.y for v in me.vertices]
    for v in me.vertices: v.co=Vector((v.co.x*k,(v.co.y-max(ys))*k*.6,(v.co.z-lo)*k))
    me.transform(Matrix.Translation(T(0,YB-TH-.003,SH_+.10)))
for s in(1,-1):
    x0=s*(W/2-.0425)
    for z,h in((.0,.07),(SH_-.11,.05),(SH_+.235,.05)): box(.097,.097,h,T(x0,YF+.0425,z),.006,2)
    o=lathe([(0,.060),(.030,.052),(.045,.030),(.040,.010),(.030,0),(0,0)],24,mat='gold',n=4); o.data.transform(Matrix.Translation(T(x0,YF-.05,SH_+.325))@Matrix.Rotation(pi/2,4,'X'))
    bar(catmull([T(x0,YB-.03,SH_+.388),T(x0,YF+SD*.5,SH_+.353),T(x0,YF+.06,SH_+.343),T(x0,YF-.045,SH_+.353)],8),.112,.009,'gold')
    for xo in(x0+s*.031,):
        for z0,z1 in((.09,SH_-.13),):
            P=[(YF+.11,z0),(YB-.11,z0),(YB-.11,z1),(YF+.11,z1)]; tube([T(xo,a,b) for a,b in P],.008,6,'gold',closed=True)
            for j in range(3): flower(T(xo,YF+.11+(SD-.22)*(j+.5)/3,(z0+z1)/2),(s,0,0),.072,'gold')
    for j in range(4): flower(T(x0+s*.0245,YF+.12+(SD-.20)*(j+.5)/4,SH_+.135),(s,0,0),.062,'gold')
for z in(.035,SH_-.15): bar([T(-W/2+.09,YF+.018,z+.01),T(W/2-.09,YF+.018,z+.01)],.012,.030,'gold')
for j in range(5): flower(T((j-2)*.16,YF+.019,.235),(0,-1,0),.062,'gold')
o=box(W-.10,SD-.12,.010,T(0,YF+SD/2-.02,SH_),.004,2); tube([T(x,y,SH_+.004) for x,y in((-W/2+.03,YF-.002),(W/2-.03,YF-.002))],.022,10,'gold')
box(.66,.34,.05,T(0,YF-.32,.135),.012,3); box(.60,.28,.09,T(0,YF-.32,.045),.006,2)                         # the footstool, fastened to the throne
for x in(-.28,.28):
    for y in(-.44,-.20): o=lathe([(0,0),(.030,0),(.036,.012),(.028,.030),(.022,.050),(0,.050)],16,T(x,YF+y,0),'gold',n=3)
    bar([T(x,YF-.16,.10),T(x,YF+.03,.10)],.035,.030,'gold')
for i in range(7): flower(T((i-3)*.082,YF-.460,.088),(0,-1,0),.030,'gold')
# ---- 3: a lion beside each armrest
put(step=3,mat='gold',rise=True); big=lion('gold',6000,3,.95,6)
again(big,[Matrix.Translation(T(s*(W/2+.38),YF+.32,0))@Matrix.Scale(.78,4) for s in(1,-1)])
# ---- 4: twelve lions on the six steps
put(step=4,mat='gold',rise=True); small=lion('gold',4200,5,.72,5)
again(small,[Matrix.Translation((s*(WS/2-.20),i*TR+.375,(i+1)*RI))@Matrix.Scale(.345,4) for i in range(6) for s in(1,-1)])
save('throne')
