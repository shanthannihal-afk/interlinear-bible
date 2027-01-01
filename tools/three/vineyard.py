"""The vineyard of Isaiah 5:1-7 and Matthew 21:33: a hill dug and cleared of stones, vines, a wall with a hedge, a watchtower in the middle and a winepress hewn in the rock."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
MATS.update() ; new(); random.seed(34); R_=random.Random(34); XW,YW=10.5,8.4                                 # half the size inside the wall
TY=[-3.9,.35,4.5]; RISE=.62
def edge(k,x): return TY[k]+.35*sin(x*.28+k*1.7)
def ground(x,y):
    z=.42+.055*(y+YW)+.05*NZ.noise((x*.25,y*.25,2))
    for k in range(3): t=max(0,min(1,(y-edge(k,x)+.18)/.36)); z+=RISE*t*t*(3-2*t)
    return z
# ---- 0: the hill, dug up and cleared of stones; terraces held by walls of the stones
put(step=0,mat='earth',rise=True); EX,EY=XW+2.6,YW+2.4
def hill(u,v):
    a=2*pi*u; n=5; c,s=cos(a),sin(a); rr=(abs(c)**n+abs(s)**n)**(-1/n)*(1+.03*sin(3*a+1)+.02*sin(7*a)); q=min(1,v/.90); x,y=EX*c*rr*q*(1+.05*max(0,v-.9)*10),EY*s*rr*q*(1+.05*max(0,v-.9)*10); z=ground(x,y)+.03*NZ.noise((x*1.5,y*1.5,7)); f=max(0,(v-.90)/.10); return Vector((x,y,z*(1-f)**1.4))
cloth(hill,110,76,0,'earth',14)
ST=Stones('limestone',5,5,.045,(.46,.42,.24),.04)
for k in range(3): drywall(ST,[(x*.5,edge(k,x*.5)-.06) for x in range(int(-2*XW),int(2*XW)+1)],lambda x,y:ground(x,y-.35)-.06,RISE+.16)
rubble(ST,(-XW-1.35,-YW+2.2,ground(-XW-1.3,-YW+2.2)),1.0,.55,60); rubble(ST,(XW+1.25,2.3,ground(XW+1.25,2.3)),.95,.5,50); ST.lay()
# ---- 1: the finest vines
put(step=1,mat='bark',rise=True)
LEAF=[(0,1.0),(15,.85),(28,.68),(43,.86),(57,.92),(82,.62),(104,.74),(128,.66),(153,.50),(172,.20)]                      # a vine leaf: five broad lobes, heart-shaped where the stalk comes in
def leaves(P,seed,mat):
    """Leaves at the points P, each (place, outwards, size): their tips hang down and outwards, the blade folded along its middle vein."""
    r=random.Random(seed); bm=bmesh.new(); O=[(sin(radians(a))*q,cos(radians(a))*q) for a,q in LEAF]; O=O+[(-x,y) for x,y in reversed(O[1:])]
    for p,out,k in P:
        out=Vector(out); out.z=0; out=out.normalized() if out.length>.01 else Vector((cos(seed),sin(seed),0)); tip=(out*r.uniform(.45,1.0)+Vector((r.uniform(-.5,.5),r.uniform(-.5,.5),r.uniform(-1.0,-.15)))).normalized(); n=(Vector((0,0,1))*r.uniform(.5,1)+out*r.uniform(.3,1.1)+Vector((r.uniform(-.35,.35),r.uniform(-.35,.35),0))); n=(n-tip*n.dot(tip)).normalized(); s=tip.cross(n); f=r.uniform(.10,.30); dr=r.uniform(.05,.22)
        q=lambda x,y:p+(s*x+tip*y+n*(-f*abs(x)-dr*max(0,y)**2+(.05 if x==0 else 0)))*k
        c=bm.verts.new(q(0,.30)); V=[bm.verts.new(q(x,y)) for x,y in O]
        for i in range(len(V)): bm.faces.new((c,V[i],V[(i+1)%len(V)]))
    return mesh('leaves',bm,mat,sharp=0)
def vine(seed):
    """A vine trained along its row (x): a gnarled stock, two arms on forked props, shoots that fall over on both sides, leaves and places for bunches."""
    r=random.Random(seed); W=[]; PL=[]; GR=[]; z0=.72; tr=catmull([(0,0,-.06),(.06*r.uniform(-1,1),.05*r.uniform(-1,1),.20),(.10*r.uniform(-1,1),.05*r.uniform(-1,1),.45),(.02,0,z0)],4); W.append(tube(tr,lambda t:.062*(1-.30*t)+.010*sin(t*17+seed),7,'bark')); pr=[]
    for s in(1,-1):
        A=catmull([tr[-1]-Vector((0,0,.05)),Vector((s*.28,.03*r.uniform(-1,1),z0+.10)),Vector((s*.65,.04*r.uniform(-1,1),z0+.14+r.uniform(-.03,.03))),Vector((s*1.02,.05*r.uniform(-1,1),z0+.10))],4); W.append(tube(A,lambda t:.034*(1-.55*t)+.004*sin(t*19),5,'bark'))
        x=s*.74; pr.append(tube([(x+.05,.02,-.05),(x,.0,z0+.04)],.019,6,'timber')); pr+= [tube([(x,0,z0+.03),(x,d*.07,z0+.17)],.013,5,'timber') for d in(1,-1)]
        for i in range(2,len(A)):                                                         # the shoots
            a=A[i]; d=1 if (i+(s>0))%2 else -1; l=r.uniform(.34,.52); C=catmull([a,a+Vector((s*.05,d*.10,.24+r.uniform(-.05,.08))),a+Vector((s*.10+r.uniform(-.1,.1),d*.62*l,.26+r.uniform(-.06,.06))),a+Vector((s*.14+r.uniform(-.12,.12),d*1.02*l,-.12+r.uniform(-.10,.10)))],2); W.append(tube(C,lambda t:.009*(1-.7*t)+.001,3,'bark'))
            for j,c in enumerate(C[1:],1):
                for _ in range(1): PL.append((c+Vector((r.uniform(-.11,.11),r.uniform(-.06,.06),r.uniform(-.05,.06))),(r.uniform(-.5,.5),d,0),r.uniform(.155,.205)*(1-.25*(j/len(C))**3)))
            if i%3==0 and r.random()<.62: GR.append(a+Vector((r.uniform(-.05,.05),d*r.uniform(.05,.13),-.035)))
        for i in range(6): x=s*(.06+.18*i); PL.append((Vector((x+r.uniform(-.06,.06),r.uniform(-.14,.14),z0+.30+r.uniform(-.03,.08))),(r.uniform(-1,1),r.uniform(-1,1),0),r.uniform(.16,.20)))
    r.shuffle(PL); a,b=int(len(PL)*.55),int(len(PL)*.80); return [join(W),join(pr),leaves(PL[:a],seed,'vineleaf'),leaves(PL[a:b],seed+50,'vineleaf2'),leaves(PL[b:],seed+90,'vineleaf3')],GR
V_=[vine(s) for s in(1,2,3)]; PV=[[] for _ in V_]; TX,TR=0.,2.0; WP=(4.9,-6.25)
def free(x,y): return (x-TX)**2+(y-1.9)**2>(TR+1.15)**2 and not(x>WP[0]-3.0 and y<WP[1]+1.95) and not(abs(x+6.2)<1.15 and y<-6.4)
for y0 in(-7.0,-5.1,-2.6,-.85,1.65,3.35,5.75,7.35):
    for i in range(9):
        x=-8.9+i*2.22+R_.uniform(-.06,.06); y=y0+R_.uniform(-.06,.06)
        if abs(x)>XW-.9 or not free(x,y): continue
        PV[R_.randrange(3)].append(Matrix.Translation((x,y,ground(x,y)))@Matrix.Rotation(R_.choice((0,pi))+R_.uniform(-.05,.05),4,'Z')@Matrix.Scale(R_.uniform(.96,1.08),4))
for (L,_),P in zip(V_,PV):
    for o in L: again(o,P)
# ---- 2: a wall round it, and a hedge of thorns
put(step=2,mat='limestone',rise=True); SW=Stones('limestone',9,5,.045,(.56,.50,.28),.045); rc=1.2; WL=path_round(2*XW,2*YW,0,rc,120); WL=WL+[WL[0]]
i0=min(range(len(WL)),key=lambda i:(WL[i].x+6.2)**2+(WL[i].y+YW)**2); WL=WL[i0:-1]+WL[:i0+1]                    # the gate at the beginning
drywall(SW,WL,lambda x,y:ground(x,y)-.05,1.25,.07,gaps=((0,.62),(2*(2*XW+2*YW)-2*rc*(4-pi)-.62,999)),top=.35)
for s in(-1,1): SW.at(Matrix.Translation((-6.2+s*.85,-YW,ground(-6.2,-YW)+.72))@Matrix.Rotation(pi/2,4,'Y')@Matrix.Diagonal((3.2,1.05,1.3,1)))
SW.lay(); put(mat='thornwood')
def thorn(seed):
    r=random.Random(seed); L=[]; P=[]
    for k in range(8):
        a=r.uniform(0,2*pi); l=r.uniform(.45,.80); C=catmull([(0,0,0),(.25*l*cos(a),.25*l*sin(a),.45*l),(.60*l*cos(a+.3),.60*l*sin(a+.3),.85*l),(.95*l*cos(a+.5),.95*l*sin(a+.5),.90*l)],2); L.append(tube(C,lambda t:.012*(1-.7*t),3,'thornwood'))
        for i in range(2,len(C)):
            for _ in range(5): P.append(C[i]+Vector((r.uniform(-.09,.09),r.uniform(-.09,.09),r.uniform(-.06,.08))))
    bm=bmesh.new()
    for p in P: d=Vector((r.uniform(-1,1),r.uniform(-1,1),r.uniform(-.2,1))).normalized(); s=d.orthogonal().normalized(); k=.066; V=[bm.verts.new(q) for q in(p,p+d*k*.5+s*k*.32,p+d*k,p+d*k*.5-s*k*.32)]; bm.faces.new(V)
    return [join(L),mesh('l',bm,'oliveleaf',sharp=0)]
T_=[thorn(s) for s in(1,2)]; PT=[[],[]]; OU=path_round(2*XW+1.25,2*YW+1.25,0,rc+.5,84)
for i,p in enumerate(OU):
    if abs(p.x+6.2)<1.5 and p.y<0: continue
    PT[i%2].append(Matrix.Translation((p.x+R_.uniform(-.1,.1),p.y+R_.uniform(-.1,.1),ground(p.x,p.y)-.03))@Matrix.Rotation(R_.uniform(0,6),4,'Z')@Matrix.Scale(R_.uniform(1.0,1.35),4))
for L,P in zip(T_,PT):
    for o in L: again(o,P)
# ---- 3: the watchtower in the middle
put(step=3,mat='limestone',rise=True); CX,CY_=TX,1.9; G0=ground(CX,CY_)-.25; HT=5.0; CH=.27; SB=Stones('limestone',12,5,.030,(.50,.46,CH),.035); rad=lambda z:TR-.085*z
def door(a,z): d=(a+pi/2+pi)%(2*pi)-pi; return abs(d)<.27 and z<2.05
for j in range(int(HT/CH)+4):
    z=CH*(j+.5); r=rad(z); n=int(round(2*pi*r/.50)); par=z>HT
    for i in range(n):
        a=2*pi*(i+.5*(j%2))/n+R_.uniform(-.01,.01); dw=(a+pi/2+pi)%(2*pi)-pi
        if door(a,z) or (abs((a+pi/2+pi)%(2*pi)-pi)<.10 and 3.1<z<3.75): continue
        k=1.0
        SB.at(Matrix.Translation((CX+(r-.23)*cos(a),CY_+(r-.23)*sin(a),G0+z))@Matrix.Rotation(a+pi/2,4,'Z')@Matrix.Diagonal((2*pi*r/n/.50*1.01,1,1,1)))
SB.lay(); zc=lambda z:G0+z
box(1.35,.52,.26,(CX,CY_-rad(2.1)+.20,zc(2.02)),.03,2,'limestone'); lathe([(0,0),(rad(HT)-.30,0),(rad(HT)-.30,.16),(0,.16)],40,(CX,CY_,zc(HT-.16)),'mud',n=0); [box(.205,.05,1.96,(CX+(i-1.5)*.21,CY_-rad(1)+.40,zc(.22)),.008,1,'oldwood') for i in range(4)]; [box(.84,.03,.10,(CX,CY_-rad(1)+.36,zc(h)),.006,1,'timber') for h in(.55,1.65)]
for s in(1,-1): bar([(CX+s*.42,CY_-rad(1)+.34,zc(.25)),(CX+s*.42,CY_-rad(1)+.34,zc(2.02))],.07,.07,'timber',up=(0,1,0))
bar([(CX-.48,CY_-rad(1)+.34,zc(1.98)),(CX+.48,CY_-rad(1)+.34,zc(1.98))],.07,.07,'timber')
la=radians(-28); A_=Vector((CX+(rad(0)+1.15)*cos(la),CY_+(rad(0)+1.15)*sin(la),0)); A_.z=ground(A_.x,A_.y); B_=Vector((CX+(rad(HT)+.06)*cos(la),CY_+(rad(HT)+.06)*sin(la),zc(HT+1.5))); sd=Vector((-sin(la),cos(la),0))*.25          # a ladder to its roof
for s in(1,-1): tube([A_+sd*s,A_.lerp(B_,.5)+sd*s,B_+sd*s],.034,8,'timber',grainy=True)
for i in range(17): p=A_.lerp(B_,(i+.8)/17.5); tube([p-sd*1.15,p+sd*1.15],.020,6,'timber')
for o in folk('wool','bluewool',4200,'whitelinen'): o.data.transform(Matrix.Translation((CX-.35,CY_-.75,zc(HT)))@Matrix.Rotation(-.25,4,'Z'))
# ---- 4: the winepress, dug out of the rock
put(step=4,mat='stone',rise=True); wx,wy=WP; gz=ground(wx,wy); rk=box(4.9,3.0,1.25,(wx,wy,gz-.52),.12,3,'stone'); fine(rk,3); rough(rk,.10,1.1,3); rough(rk,.03,.3,4); TOP=gz+.66
for c in(box(2.05,2.0,1,(wx-1.0,wy,TOP-.36),.10,3),box(.95,1.35,1,(wx+1.55,wy,TOP-.80),.12,3)): cut(rk,c)
c=box(.9,.15,.4,(wx+.55,wy,TOP-.40),.03,2); cut(rk,c); even(rk,1.0); rk['mat']='stone'
loft([[(wx+1.55+x*.47,wy+y*.67,TOP-.52) for x,y in((-1,-1),(1,-1),(1,1),(-1,1))],[(wx+1.55+x*.47,wy+y*.67,TOP-.50) for x,y in((-1,-1),(1,-1),(1,1),(-1,1))]],'wine')
# ---- 5: grapes
put(step=5,mat='grape' if 'grape' in MATS else 'berry',rise=False); be=lathe([(0,-.5),(.43,-.24),(.43,.24),(0,.5)],4,mat='grape',n=0,sharp=0)
def bunch(seed):
    """A full bunch: broad above, with a shoulder, running to a point."""
    r=random.Random(seed); B=[]
    for j,(k,q) in enumerate(((6,.038),(7,.047),(6,.040),(4,.028),(3,.016),(1,0))):
        for i in range(k): a=2*pi*(i+.5*(j%2))/k+r.uniform(-.15,.15); B.append(Matrix.Translation((q*cos(a)+(.014 if j<2 else 0),q*sin(a),-.030-.0285*j+r.uniform(-.005,.005)))@Matrix.Rotation(r.uniform(0,6),4,'Z')@Matrix.Scale(r.uniform(.037,.043),4))
    return B
bu=copies(be,[Matrix.Scale(1.15,4)@m for m in bunch(1)]); PB=[]
for (L,G),P in zip(V_,PV):
    for M in P:
        for g in G: PB.append(M@Matrix.Translation(g)@Matrix.Rotation(R_.uniform(0,6),4,'Z')@Matrix.Scale(R_.uniform(.9,1.1),4))
again(bu,PB); print('VINES',sum(map(len,PV)),'bunches',len(PB)); centre(); save('vineyard')
