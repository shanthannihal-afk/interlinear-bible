"""The ship of Acts 27: a grain ship of Alexandria with 276 people on board: great sail and foresail, two steering oars tied with ropes, the skiff taken on deck, ropes
passed under the hull, and four anchors dropped from the stern. Its form follows Roman merchant ships; Lucian describes one of them, the Isis, as 120 cubits long."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(27); R_=random.Random(27); L=38.; BEAM=5.1
def hb(s): return BEAM*max(0,1-abs(s)**(2.5 if s>0 else 2.9))**.66
def sheer(s): return 6.3+1.3*max(0,s)**2.4+2.3*max(0,-s)**2.6
def keel(s): return .35+4.4*max(0,abs(s)-.52)**1.9*(1.25 if s>0 else 1)
def P(s,u,side=1,off=0):
    """A point of the hull: s from stern (-1) to bow (1), u from the keel to the rail."""
    a=u*pi/2; e=abs(s); w=hb(s)+off; y=w*sin(a)**(.62+.9*e**2.5); z=keel(s)+(sheer(s)-keel(s))*(1-cos(a))**(.80+.16*e); x=s*L/2*(.80+.20*u**.8)+(1.1*u**2 if s<0 else 0)*-max(0,-s)**6; return Vector((x,side*y,z-off*(1-u)))
# ---- 0: the hull
put(step=0,mat='timber',rise=True); N=96; ST=17
def hullside(side,u0,u1,mat):
    k0,k1=int(round(u0*ST)),int(round(u1*ST)); rows=[]
    for k in range(k0,k1):
        rows+= [(k/ST+.0012,-.030),(k/ST+.008,0),((k+1)/ST-.008,0),((k+1)/ST-.0012,-.030)]
    bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); V=[]
    for u,o in rows:
        r=[]
        for i in range(N+1):
            s=-1+2*i/N; p=P(s,max(.001,min(1,u)),side,o); v=bm.verts.new(p); v[G]=(p.z*.9+p.y*.7+int(u*ST)*.37,p.x+int(u*ST)*1.7,0); r.append(v)
        V.append(r)
    for a,b in zip(V,V[1:]):
        for i in range(N): bm.faces.new((a[i],a[i+1],b[i+1],b[i]))
    return mesh('hull',bm,mat,sharp=40)
for side in(1,-1): hullside(side,0,10/17,'pitched'); hullside(side,10/17,1,'oldwood')
K_=[P(-1+2*i/60,0) for i in range(61)]; bar([p-Vector((0,0,.10)) for p in K_],.34,.50,'pitched')
stem=[P(1,u) for u in[i/16 for i in range(17)]]; bar(stem+[stem[-1]+Vector((.35,0,.9)),stem[-1]+Vector((.35,0,1.5))],.34,.46,'timber',up=(1,0,0))
ster=[P(-1,u) for u in[i/16 for i in range(17)]]; bar(ster+catmull([ster[-1],ster[-1]+Vector((-.85,0,1.0)),ster[-1]+Vector((-.75,0,2.1)),ster[-1]+Vector((.05,0,2.7)),ster[-1]+Vector((.75,0,2.35))],6)[1:],.32,.44,'timber',up=(1,0,0),taper=lambda t:1 if t<.7 else 1-.6*(t-.7)/.3)
for side in(1,-1):
    for u,r in((.655,.13),(.765,.15),(.885,.13)): tube([P(-.985+1.97*i/80,u,side,.05) for i in range(81)],r,8,'timber',flat=.75)
    tube([P(-.995+1.99*i/90,1,side,.02)+Vector((0,0,.04)) for i in range(91)],.14,8,'timber',flat=.7)
    hullin=cloth(lambda u,v:P(-.975+1.95*u,.84+.155*v,side,-.16),80,3,0,'oldwood')
# ---- 1: the deck, the hatch with the grain, and the cabin
put(step=1,mat='oldwood',rise=True); dz=lambda s:sheer(s)-1.25+(.0 if s>-.62 else .55*min(1,(-.62-s)/.08))
def dy(s):                                                                           # half the width of the deck
    u=.5
    for _ in range(18): u+=(dz(s)-P(s,u).z)*.06; u=max(.05,min(.999,u))
    return P(s,u).y-.16,P(s,u).x
m=100; WD=[(lambda q:(q[1],max(.05,q[0]),dz(-.965+1.93*i/m)))(dy(-.965+1.93*i/m)) for i in range(m+1)]; npl=30; bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain')
for k in range(npl):
    for a,b in zip(WD,WD[1:]):
        y0,y1=-BEAM+2*BEAM*k/npl+.012,-BEAM+2*BEAM*(k+1)/npl-.012; c=lambda w,y:max(-w,min(w,y)); q=[(a[0],c(a[1],y0),a[2]),(b[0],c(b[1],y0),b[2]),(b[0],c(b[1],y1),b[2]),(a[0],c(a[1],y1),a[2])]
        if abs(q[0][1]-q[3][1])<1e-4 and abs(q[1][1]-q[2][1])<1e-4: continue
        if abs((q[0][1]+q[3][1])/2)<1.55 and 1.2<(a[0]+b[0])/2<6.2: continue                         # the hatch
        V=[bm.verts.new(p) for p in q]
        for v in V: v[G]=(v.co.y+k*.37,v.co.x+k*1.3,0)
        bm.faces.new(V)
bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=.0005); mesh('deck',bm,'oldwood',smooth=False)
cloth(lambda u,v:(lambda i:Vector((WD[i][0],(2*v-1)*WD[i][1],WD[i][2]-.05)))(int(u*m+.5)),m,2,0,'pitched') if 0 else None
HZ=dz(.2)
for x0,x1,y0,y1 in((1.1,6.3,-1.72,-1.52),(1.1,6.3,1.52,1.72),(1.1,1.3,-1.6,1.6),(6.1,6.3,-1.6,1.6)): box(x1-x0,y1-y0,.60,((x0+x1)/2,(y0+y1)/2,HZ-.15),.03,2,'timber')
def hp(u,v): x,y=1.2+5.0*u,-1.6+3.2*v; return Vector((x,y,HZ+.02+.24*sin(pi*u)*sin(pi*v)+.02*NZ.noise((x*3,y*3,1))))
cloth(hp,40,26,0,'grain',5); sk=rock((0,0,.20),.9,3,'sand',.10,.62,3); again(sk,[Matrix.Translation((x,y,HZ))@Matrix.Rotation(a,4,'Z') for x,y,a in((7.0,-1.0,.3),(7.0,-.1,1.2),(7.1,.9,2.1),(7.9,-.6,.8),(7.8,.4,2.9),(.3,-1.1,1.0),(.35,.2,.2))]+[Matrix.Translation((7.35,x,HZ+.46))@Matrix.Rotation(x,4,'Z') for x in(-.5,.4)])
CX0,CX1=-13.6,-8.4; CZ=dz(-.58); CW=2.5; CH=2.5
for x0,x1,y0,y1 in((CX0,CX1,-CW,-CW+.14),(CX0,CX1,CW-.14,CW),(CX0,CX0+.14,-CW,CW),(CX1-.14,CX1,-CW,CW)): o=box(x1-x0,y1-y0,CH+.6,((x0+x1)/2,(y0+y1)/2,CZ-.6),.02,1,'oldwood')
for side in(1,-1):
    for x in(-12.4,-11.0,-9.6): box(.62,.05,.55,(x,side*(CW+.005),CZ+1.25),0,1,'darkskin'); [box(.74,.08,.07,(x,side*(CW+.02),CZ+z),.01,1,'timber') for z in(1.20,1.80)]; [box(.07,.08,.62,(x+d,side*(CW+.02),CZ+1.22),.01,1,'timber') for d in(-.34,.34)]
    for x in(CX0,-11.7,-10.3,CX1): box(.16,.16,CH,(x,side*CW,CZ),.02,1,'timber')
box(.05,.95,1.85,(CX1+.005,0,CZ),0,1,'darkskin')
n=17; [box((CX1-CX0+.7)/1,.31,.07,((CX0+CX1)/2,-CW-.25+(i+.5)*(2*CW+.5)/n,CZ+CH+.16*(1-abs(2*(i+.5)/n-1))),.01,1,'oldwood') for i in range(n)]
# ---- 2: the mast and the great sail
MX=-1.2; put(step=2,mat='timber',rise=True); HM=26.; tube([(MX,0,1.0),(MX,0,9),(MX,0,18),(MX,0,HM)],lambda t:.36-.17*t,16,'timber',grainy=True)
for z in(8.2,10.5,13,15.5,18): rope([(MX+.37*cos(t),.37*sin(t),z+.05*t/(2*pi)) for t in[2*pi*i/12 for i in range(12*4+1)]],.045,16,'rope',seg=4)
TA=radians(24); YZ=23.2; AX_=Vector((-sin(TA),cos(TA),0)); FW=Vector((cos(TA),sin(TA),0)); YL=12.2; C0=Vector((MX,0,0))+FW*.55
yard=[C0+AX_*(YL*t)+Vector((0,0,YZ+.55*abs(t)**2)) for t in[i/10-1 for i in range(21)]]; tube(yard,lambda t:.10+.17*sin(pi*t)**.6,12,'timber',grainy=True)
def sail(u,v,w=11.2,zt=YZ-.30,h=12.6,belly=3.6,c=None,a=AX_,f=FW,more=0):
    t=2*u-1; ww=w*(1-.04*v); z=zt+.52*t*t*(1-v)-h*v+.9*(1-t*t)*v**3; b=belly*(1-t*t)**.75*sin(pi*(.10+.82*v))**1.0+.10*sin(v*26)*(1-t*t)*.35; return (C0 if c is None else c)+a*(ww*t)+f*(b+more)+Vector((0,0,z))
sl=cloth(lambda u,v:sail(u,v),56,40,.03,'sail',6)
for i in range(13): u=(i+.5)/13; tube([sail(u,j/20,more=.05) for j in range(21)],.030,4,'rope')
for j in range(1,10): tube([sail(i/28,j/10,more=.045) for i in range(29)],.028,4,'sail')
E=[sail(0,j/20) for j in range(20)]+[sail(i/28,1) for i in range(28)]+[sail(1,1-j/20) for j in range(20)]+[sail(1-i/28,0) for i in range(28)]; tube(E,.065,6,'rope',closed=True)
for i in range(27): u=(i+.5)/27; a=sail(u,0); t=2*u-1; c=C0+AX_*(YL*t*.92)+Vector((0,0,YZ+.5*t*t)); tube([a,a+Vector((0,0,.15))+FW*.2,c+Vector((0,0,.24)),c-FW*.24,a-FW*.1],.022,4,'rope')
top=Vector((MX,0,HM-.8)); rr=lambda a,b,r=.040,sag=0: tube([a.lerp(b,i/8)-Vector((0,0,sag*sin(pi*i/8))) for i in range(9)],r,5,'rope')
rr(top,P(1,1)+Vector((.3,0,1.2)),.060); [rr(top,P(-.78,1,s)) for s in(1,-1)]
for side in(1,-1):
    for s in(-.24,-.18,-.12,-.06,.0): q=P(s,1,side); rr(top-Vector((0,0,.6)),q+(top-q).normalized()*.9,.036); [lathe([(0,-.05),(.14,-.05),(.16,0),(.14,.05),(0,.05)],10,mat='timber',n=0).data.transform(stand(q+(top-q).normalized()*d,(0,side,0),0)) for d in(.9,.25)]; tube([q+(top-q).normalized()*.25,q+(top-q).normalized()*.9],.05,4,'rope')
    e=yard[0 if side<0 else -1]; rr(top+Vector((0,0,.3)),e,.032); rr(e,P(-.62,1,side),.030,.8); rr(sail(0 if side<0 else 1,1),P(-.42,1,side),.036,.3)
# ---- 3: the foresail, which they hoisted to the wind (verse 40)
put(step=3,mat='timber',rise=True); B0=P(.80,.97); B0.y=0; B1=B0+Vector((5.0,0,7.2)); tube([B0-Vector((1.0,0,1.5)),B0,B0.lerp(B1,.5),B1],lambda t:.22-.10*t,12,'timber',grainy=True); YC=B0.lerp(B1,.90)+FW*.25; yd=[YC+AX_*(4.6*t)+Vector((0,0,.22*t*t)) for t in[i/8-1 for i in range(17)]]; tube(yd,lambda t:.05+.09*sin(pi*t)**.6,8,'timber',grainy=True)
fs=lambda u,v,more=0:sail(u,v,4.2,YC.z-.16,5.2,1.5,Vector((YC.x,YC.y,0)),AX_,FW,more); cloth(lambda u,v:fs(u,v),26,18,.025,'sail',2.4); [tube([fs((i+.5)/6,j/12,.04) for j in range(13)],.022,4,'rope') for i in range(6)]; tube([fs(0,j/12) for j in range(12)]+[fs(i/16,1) for i in range(16)]+[fs(1,1-j/12) for j in range(12)]+[fs(1-i/16,0) for i in range(16)],.045,5,'rope',closed=True)
rr(B1,P(.62,1,1),.03); rr(B1,P(.62,1,-1),.03); rr(B1,Vector((MX,0,14.0)),.035,.4); rr(fs(0,1),P(.55,1,-1),.026); rr(fs(1,1),P(.55,1,1),.026)
# ---- 4: two steering oars, the skiff on deck, and ropes under the hull
put(step=4,mat='timber',rise=True)
for side in(1,-1):
    q=P(-.80,.93,side,.45); a=q+Vector((1.5,side*-.25,2.0)); b=q+Vector((-4.1,side*.55,-6.0)); d=(b-a).normalized(); tube([a,a.lerp(b,.5),b],.17,12,'timber',grainy=True); u=d.cross(Vector((0,side,0))).normalized(); c=a.lerp(b,.62); M_=[]
    for t,w in((0,.18),(.10,.62),(.35,.80),(.85,.86),(1.0,.70)): p=c+d*(3.9*t); M_.append([p+u*w+Vector((0,.07,0)),p-u*w+Vector((0,.07,0)),p-u*w-Vector((0,.07,0)),p+u*w-Vector((0,.07,0))])
    loft(M_,'timber',smooth=False); tube([a+d*.5,a+d*.5+Vector((.35,-side*1.5,.15))],.06,8,'timber')
    for s in(-.84,-.76): bar([P(s,.90,side,-.1),P(s,.90,side,.95)],.22,.26,'timber')
    for k in(.27,.34,.41): p=a.lerp(b,k); rope([p+(u*cos(t)+Vector((0,1,0)).cross(d).cross(d)*0+d.cross(u)*sin(t))*.23+d*.045*t/(2*pi) for t in[2*pi*i/12 for i in range(12*4+1)]],.045,16,'rope',seg=4)
    rr(a.lerp(b,.36),P(-.70,1,side),.04,.2)
bring('boat',Matrix.Translation((11.0,0,dz(.55)+.02))@Matrix.Rotation(.10,4,'Z')@Matrix.Scale(.60,4),9000,(0,))
for s in(-.42,-.20,.10,.36):                                                          # the ropes under the hull (verse 17)
    for d in(-.008,.008): tube([P(s+d,1-i/20,1,.085) for i in range(21)]+[P(s+d,i/20,-1,.085) for i in range(1,21)],.075,6,'rope')
# ---- 5: four anchors from the stern
put(step=5,mat='timber',rise=False)
def anchor():
    A=[bar([(0,0,0),(0,0,1.5),(0,0,3.0)],.20,.24,'timber')]
    for s in(1,-1): A.append(bar(catmull([(0,0,.10),(s*.45,0,.18),(s*.90,0,.62),(s*1.08,0,1.02)],5),.17,.24,'timber',up=(0,1,0),taper=lambda t:1-.35*t)); A.append(loft([[(s*(.98+.02*k)+x*(1-k*.8),y*(1-k*.8),.85+.42*k) for x,y in((-.10,-.10),(.10,-.10),(.10,.10),(-.10,.10))] for k in(0,1)],'iron',smooth=False))
    A.append(box(.30,2.2,.26,(0,0,2.55),.05,2,'darkstone')); A.append(tube([(.17*cos(t),0,3.05+.17*sin(t)) for t in[2*pi*i/16 for i in range(16)]],.035,6,'iron',closed=True)); g={}
    for o in A: g.setdefault(o['mat'],[]).append(o)
    return [join(x) for x in g.values()]
AN=anchor(); AP=[]
for k in range(4):
    y=(k-1.5)*3.4; x=-25.0-1.1*(k%2); M_=Matrix.Translation((x,y,.40))@Matrix.Rotation(radians(90)*0+(.25*(k-1.5)),4,'Z')@Matrix.Rotation(radians(66),4,'Y')@Matrix.Rotation(radians(90),4,'Z'); AP.append(M_); h=M_@Vector((0,0,3.2)); q=P(-.93+.03*abs(k-1.5),1,1 if y>0 else -1); q.y*=min(1,abs(y)/3.4*.9) if abs(y)<3 else 1; tube([h.lerp(q,i/14)-Vector((.9*sin(pi*i/14),0,1.1*sin(pi*i/14))) for i in range(15)]+[q+Vector((1.2,0,-.5))],.075,6,'rope')
for o in AN: again(o,AP)
# ---- 6: some of the 276 people on board
put(step=6,mat='wool',rise=False); K=[folk(a,b,800,h,man=m_) for a,b,h,m_ in(('wool','bluewool','whitelinen',True),('sand','redwool',None,True),('redwool','wool','wool',True),('bluewool','sand',None,True),('tentbrown','redwool','sand',True))]; PL=[]; SEEN=[]
while len(PL)<62:
    s=R_.uniform(-.62,.86); w,x=dy(s); y=R_.uniform(-w+.35,w-.35)
    if (.6<x<8.5 and abs(y)<2.2) or abs(x-MX)<1 and abs(y)<1 or (CX0-.5<x<CX1+.5 and abs(y)<CW+.4) or (8.0<x<14 and abs(y)<1.3) or any((x-a)**2+(y-b)**2<.55 for a,b in SEEN): continue
    SEEN.append((x,y)); PL.append((turned(x,y,R_.uniform(0,6.28),dz(s)),R_.randrange(5)))
crowd(K,PL); centre(); save('ship')
