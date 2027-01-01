"""The Pool of Siloam, John 9:1-11; Nehemiah 3:15. The side dug out in 2004 by Ronny Reich and Eli Shukron is 69 m long: three flights of five steps with broad landings
between them; its corners are wider than a right angle. How far the pool reached on the other side is not yet known: the model is cut off there."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(9); R_=random.Random(9); W=69.; RISE,TREAD,LAND=.24,.42,1.9; DEP=34.; FAN=radians(5)   # the far side; how deep the model goes; how far its corners open
prof=[(0,0)]                                                                            # (inwards, down) of the steps
for f in range(3):
    for k in range(5): a,z=prof[-1]; prof+=[(a,z-RISE),(a+(TREAD if k<4 else (LAND if f<2 else 0)),z-RISE)]
DEEP=-prof[-1][1]; G=DEEP+.9; INN=prof[-1][0]
def corner(d,s): return Vector((s*(W/2-d*(1-math.sin(FAN))/cos(FAN)),DEP/2-d,0))                              # the corner of the line d metres inside the edge
def front(d,s): c=corner(d,s); t=c.y+DEP/2; return Vector((c.x+s*t*math.tan(FAN),-DEP/2,0))
# ---- 0: the steps down into the pool
put(step=0,mat='limestone',rise=True)
def sheet_(prof_,mat):
    bm=bmesh.new(); rows=[]
    for d,z in prof_:
        P=[front(d,-1),corner(d,-1),corner(d,1),front(d,1)]; Q=[]
        for a,b in zip(P,P[1:]): m=max(2,int((b-a).length/3.2)); Q+=[a.lerp(b,i/m) for i in range(m)] if 0 else [a.lerp(b,i/12) for i in range(12)]
        Q.append(P[-1]); rows.append([bm.verts.new(q+Vector((0,0,G+z))) for q in Q])
    for a,b in zip(rows,rows[1:]):
        for i in range(len(a)-1): bm.faces.new((a[i],a[i+1],b[i+1],b[i]))
    return mesh('steps',bm,mat,smooth=False)
o=sheet_(prof,'limestone'); even(o,3.2)
fl=[front(INN,-1),corner(INN,-1),corner(INN,1),front(INN,1)]; bm=bmesh.new(); bm.faces.new([bm.verts.new(p+Vector((0,0,G-DEEP))) for p in fl]); even(mesh('floor',bm,'plaster',smooth=False),4)
for d in[a for i,(a,z) in enumerate(prof) if i%2==0 and i>0]: pass
JT=[]                                                                                    # the joints of the facing stones
for i in range(1,len(prof)-1,2):
    z=prof[i][1]; d0,d1=prof[i][0],prof[i+1][0]; a,b=corner(d0,-1),corner(d0,1); x=a.x+R_.uniform(.6,1.4)
    while x<b.x-.4 and d1>d0: box(.035,d1-d0,.012,(x,DEP/2-(d0+d1)/2,G+z-.004),0,1,'darkstone'); box(.035,.012,RISE,(x,DEP/2-d0-.002,G+z),0,1,'darkstone'); x+=R_.uniform(1.1,2.2)
    for s in(-1,1):
        a,b=corner(d0,s),front(d0,s); L=(b-a).length; t=R_.uniform(.6,1.4); dr=(b-a)/L; an=math.atan2(dr.y,dr.x)
        while t<L-.3 and d1>d0: q=a+dr*t; nx=Vector((-s*cos(FAN),-s*0,0)); bx=box(.035,d1-d0,.012,(0,0,0),0,1,'darkstone'); bx.data.transform(Matrix.Translation(q+nx*((d1-d0)/2)+Vector((0,0,G+z-.004)))@Matrix.Rotation(an,4,'Z')); t+=R_.uniform(1.1,2.2)
# ---- the paving round the pool, and the ground that is cut off in front
PW=7.0
def rim(d,s): return Vector((s*(W/2+d*(1+math.sin(FAN))/cos(FAN)),DEP/2+d,0))
def rimf(d,s): c=rim(d,s); return Vector((c.x+s*(c.y+DEP/2)*math.tan(FAN),-DEP/2,0))
loft_=[[front(0,-1),corner(0,-1),corner(0,1),front(0,1)],[rimf(PW,-1),rim(PW,-1),rim(PW,1),rimf(PW,1)]]; bm=bmesh.new(); V=[[bm.verts.new(p+Vector((0,0,G))) for p in r] for r in loft_]
for i in range(3): bm.faces.new((V[0][i],V[0][i+1],V[1][i+1],V[1][i]))
even(mesh('pave',bm,'pavement',smooth=False),4)
PV=Stones('pavement',6,5,.012,(1.5,1.1,.10),.02)
for j in range(6):
    d=.62+j*1.13; x=-W/2-PW+1
    while x<W/2+PW-1:
        l=1.5*R_.uniform(.75,1.25); 
        if abs(x+l/2)<W/2+d: PV.at(Matrix.Translation((x+l/2,DEP/2+d,G+.01))@Matrix.Diagonal((l/1.5*.985,1,1,1)))
        x+=l
    for s in(-1,1):
        a,b=rim(d,s),rimf(d,s); L=(b-a).length; dr=(b-a)/L; t=.2
        while t<L-1.0: l=1.5*R_.uniform(.75,1.25); l=min(l,L-t); PV.at(Matrix.Translation(a+dr*(t+l/2)+Vector((0,0,G+.01)))@Matrix.Rotation(math.atan2(dr.y,dr.x),4,'Z')@Matrix.Diagonal((l/1.5*.985,1,1,1))); t+=l
PV.lay()
cutf=[rimf(PW,-1)]+[front(0,-1)]; sec=[]                                                     # the cut face: the rock under paving and steps
def face_(s):
    top=[(rimf(PW,s),G)]+[(front(d,s),G+z) for d,z in prof]; bm=bmesh.new(); A=[bm.verts.new((p.x,p.y,z)) for p,z in top]; B_=[bm.verts.new((p.x,p.y,0)) for p,z in top]
    for i in range(len(top)-1):
        if (top[i][0]-top[i+1][0]).length>1e-6: bm.faces.new((A[i],A[i+1],B_[i+1],B_[i]))
    return mesh('cut',bm,'stone',smooth=False)
for s in(-1,1): even(face_(s),2)
a,b=front(INN,-1),front(INN,1); bm=bmesh.new(); bm.faces.new([bm.verts.new(p) for p in((a.x,a.y,0),(b.x,b.y,0),(b.x,b.y,G-DEEP),(a.x,a.y,G-DEEP))]); even(mesh('cut',bm,'stone',smooth=False),2)
for P in((rimf(PW,-1),rim(PW,-1)),(rim(PW,-1),rim(PW,1)),(rim(PW,1),rimf(PW,1))): a,b=P; bm=bmesh.new(); bm.faces.new([bm.verts.new(p) for p in((a.x,a.y,0),(b.x,b.y,0),(b.x,b.y,G),(a.x,a.y,G))]); even(mesh('cut',bm,'stone',smooth=False),3)
# ---- 1: the channel that brings the water of the Gihon spring
put(step=1,mat='limestone',rise=True); CX=-W/2+9
for s in(-1,1): box(.45,PW+1.2,.75,(CX+s*.72,DEP/2+PW/2+.4,G),.04,2)
box(2.9,.55,.45,(CX,DEP/2+PW+.6,G+.75),.05,2); box(.98,PW+1.0,.05,(CX,DEP/2+PW/2+.45,G+.02),0,1,'darkstone')
# ---- 2: the water
put(step=2,mat='water',rise=True); ZW=G-RISE*9.45; dw=next(d for d,z in prof if -z>=RISE*9.4)
def sea(u,v): a=front(dw-.02,-1).lerp(front(dw-.02,1),u); b=corner(dw-.02,-1).lerp(corner(dw-.02,1),u); p=a.lerp(b,v); return Vector((p.x,p.y,ZW+.012*sin(p.x*1.1+p.y*.6)+.012*sin(p.y*1.3-p.x*.3)))
cloth(sea,110,40,0,'water',20); a,b=front(dw,-1),front(dw,1); m=60; loft([[sea(i/m,0) for i in range(m+1)],[Vector((a.x+(b.x-a.x)*i/m,-DEP/2,ZW-.4)) for i in range(m+1)]],'water',closed=False); 
lo=[(front(d,s),z) for s in(-1,1) for d,z in prof if G+z<=ZW]; L0=[(p.x,z) for p,z in lo if p.x<0]; L1=[(p.x,z) for p,z in lo if p.x>0]; bm=bmesh.new(); top=ZW-.0
P=[(front(dw,-1).x,top)]+[(x,G+z) for x,z in L0]+[(x,G+z) for x,z in reversed(L1)]+[(front(dw,1).x,top)]; bm.faces.new([bm.verts.new((x,-DEP/2-.01,z)) for x,z in P]); even(mesh('cutwater',bm,'water',smooth=False),2)
cloth(lambda u,v:Vector((CX+(u-.5)*.95,DEP/2+PW+.4-(PW+.4)*min(1,v/.55),G+.16)) if v<=.55 else Vector((CX+(u-.5)*.95*(1+.3*(v-.55)),DEP/2-(prof[-1][0]*.62)*((v-.55)/.45),G+.16-(RISE*9.3+.16)*((v-.55)/.45)**1.0)),4,40,0,'water',3)
# ---- 3: people who come to draw water and to wash
put(step=3,mat='wool',rise=False); K=[folk(a,b,1300,h,man=m) for a,b,h,m in(('wool','bluewool','whitelinen',True),('bluewool','sand','linen',False),('sand','redwool',None,True),('redwool','wool','wool',False),('whitelinen','purple','wool',True))]; PL=[]
def stair(d): return next((prof[i][1] for i in range(1,len(prof)-1,2) if prof[i][0]<=d<=prof[i+1][0]),0)
for k in range(46):
    q=R_.random(); x=R_.uniform(-W/2+6,W/2-6); i=R_.choice(range(1,19,2)) if q<.62 else 0
    if i: d=(prof[i][0]+prof[i+1][0])/2; y=DEP/2-d; z=G+prof[i][1]
    else: y=DEP/2+R_.uniform(.6,PW-.8); z=G+.06
    if abs(x-CX)<2: continue
    PL.append((turned(x,y,R_.uniform(-.7,.7)+(pi if R_.random()<.35 else 0),z),R_.randrange(5)))
i=17; d=(prof[i][0]+prof[i+1][0])/2; PL.append((turned(3.0,DEP/2-d-.05,.15,G+prof[i][1]),2)); crowd(K,PL)
ja=lathe([(0,0),(.07,.005),(.15,.10),(.20,.25),(.18,.40),(.10,.50),(.075,.54),(.095,.61),(.060,.60),(.05,.50)],14,mat='pottery',n=2); again(ja,[Matrix.Translation((R_.uniform(-20,24),DEP/2+R_.uniform(.4,1.2),G+.06))@Matrix.Scale(R_.uniform(.8,1.1),4) for _ in range(14)])
save('siloam')
