"""The synagogue at Capernaum, Mark 1:21-28; Luke 7:5; John 6:59. Under the white synagogue that stands there today lie walls of black basalt of an earlier one, about
24 m long and on nearly the same plan (excavations of Corbo and Loffreda); its benches and columns follow the later building and other synagogues of the first century."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(21); R_=random.Random(21); X,Y=9.2,12.1; T=1.1; G=.45; H=5.4                        # half the outer size; the long side runs away from the viewer
# ---- 0: the floor and the walls of basalt
put(step=0,mat='earth',rise=True)
def gr(u,v):
    a=2*pi*u; n=7; c,s=cos(a),sin(a); rr=(abs(c)**n+abs(s)**n)**(-1/n)*(1+.02*sin(3*a+1)+.012*sin(7*a)); x,y=(X+3.0)*c*rr*v,(Y+3.4)*s*rr*v; return Vector((x,y,(G-.16+.03*NZ.noise((x*.6,y*.6,3)))*(1-max(0,(v-.92)/.08)**2)))
cloth(gr,96,36,0,'earth',16); box(2*X-.2,2*Y-.2,.30,(0,0,G-.32),0,1,'darkstone')
FL=Stones('darkstone',2,5,.020,(.92,.74,.07),.018)
for j in range(30):
    x=-X+T; y=-Y+T+.37+j*.746
    while x<X-T-.05:
        l=min(.92*R_.uniform(.7,1.25),X-T-x); 
        if X-T-x-l<.35: l=X-T-x
        FL.at(Matrix.Translation((x+l/2,y,G-.032+R_.uniform(-.008,.008)))@Matrix.Diagonal((l/.92*.985,1,1,1))); x+=l
FL.lay(); S=Stones('darkstone',5,6,.030,(.95,T,.45),.045)
DO=[(X-T*0-1.05,X+1.05,0,3.05),(3.0,4.3,0,2.45),(2*X-4.3,2*X-3.0,0,2.45)]                                 # three doors in front, towards Jerusalem in the south
WI=lambda L,n:[(L*(i+.5)/n-.45,L*(i+.5)/n+.45,3.6,4.5) for i in range(n)]
ashlar(S,turned(-X,-Y+T/2,0,G),2*X,H,DO+[(X-.6,X+.6,3.6,4.5)]); ashlar(S,turned(-X,Y-T/2,0,G),2*X,H,WI(2*X,3))
for s in(-1,1): ashlar(S,turned(s*(X-T/2),-Y+T,pi/2,G),2*Y-2*T,H,WI(2*Y-2*T,5))
S.lay()
for a,b,_,h in DO: box(b-a+.9,T+.10,.42,(-X+(a+b)/2,-Y+T/2,G+h),.04,2,'limestone'); [box(.24,T+.06,h,(-X+x,-Y+T/2,G),.03,2,'limestone') for x in(a+.02,b-.02)]
for i in range(3): box(2*X-1.0+.7*(2-i),.38*(3-i),.145,(0,-Y-.19*(3-i),.02+.145*i),.02,1,'darkstone')
# ---- 1: benches of stone along the walls
put(step=1,mat='limestone',rise=True); IX,IY=X-T,Y-T
for k,(w,h) in enumerate(((.95,.40),(.48,.80))):
    for s in(-1,1): n=12; [box(w,2*IY/n-.012,h,(s*(IX-w/2),-IY+2*IY*(i+.5)/n,G),.025,2,'limestone') for i in range(n)]
    n=8; L_=2*IX-2*w; [box(L_/n-.012,w,h,(-L_/2+L_*(i+.5)/n,IY-w/2,G),.025,2,'limestone') for i in range(n)]
# ---- 2: columns, which carry the roof
put(step=2,mat='limestone',rise=True); CX,CY_=3.75,7.4; PC=[(s*CX,-8.6+i*(CY_+8.6)/6) for s in(-1,1) for i in range(7)]+[(x,CY_) for x in(-1.25,1.25)]; CH=5.05
again(column(CH,.33,'limestone'),[Matrix.Translation((x,y,G)) for x,y in PC])
put(mat='timber')
for s in(-1,1): bar([(s*CX,-IY-.3,G+CH+.17),(s*CX,0,G+CH+.17),(s*CX,IY+.3,G+CH+.17)],.34,.34,'timber')
bar([(-CX,CY_,G+CH+.17),(CX,CY_,G+CH+.17)],.34,.34,'timber')
# ---- 3: the roof of timber and tiles, left open on one side to look in
put(step=3,mat='timber',rise=True); ZT=G+H; RI=2.5; zr=lambda x:ZT+RI*(1-abs(x)/X)
for i in range(13):
    y=-Y+.55+i*(2*Y-1.1)/12; full=i>=7
    bar([(-X+.25,y,ZT+.12),(0,y,ZT+.12),(X-.25,y,ZT+.12)],.20,.24,'timber')
    if full:
        for s in(-1,1): bar([(s*(X-.1),y,zr(X)+.18),(0,y,zr(0)+.16)],.16,.20,'timber')
        bar([(0,y,ZT+.2),(0,y,zr(0)+.1)],.18,.18,'timber',up=(0,1,0))
Y0=-Y+.55+6.6*(2*Y-1.1)/12
for s in(-1,1):
    for k in range(7): x=s*X*(k+.5)/7.2; bar([(x,Y0,zr(x)+.33),(x,Y+.25,zr(x)+.33)],.10,.10,'timber')
L_=Y+.35-Y0
for s in(1,-1): tiles(Matrix.Translation((s*(X+.45),Y0 if s>0 else Y+.35,zr(X)-.02+.34))@Matrix.Rotation(s*pi/2,4,'Z'),L_,X+.47,RI*1.05,'pottery',.42)
tube([(0,Y0,zr(0)+.55),(0,Y+.35,zr(0)+.55)],.17,10,'pottery')
# gable walls at both ends
for y,full in((-Y+T/2,0),(Y-T/2,1)):
    if full: o=loft([[(-X+.1,y+d,ZT),(X-.1,y+d,ZT),(0,y+d,ZT+RI-.05)] for d in(-T/2+.15,T/2-.05)],'darkstone',smooth=False)
# ---- 4: people on the Sabbath, and the scroll on its stand
put(step=4,mat='wool',rise=False); K=[sitting(a,b,1100,h) for a,b,h in(('wool','bluewool','whitelinen'),('whitelinen','redwool',None),('sand','purple','wool'),('bluewool','sand','whitelinen'),('tentbrown','redwool','sand'),('redwool','wool',None))]; PL=[]
def seats(M,L0,n):
    for i in range(n):
        if R_.random()<.16: continue
        q=R_.random()<.45; PL.append((M@Matrix.Translation((L0*(i+.5)/n+R_.uniform(-.1,.1),.17 if q else -.33,(.40 if q else 0)))@Matrix.Rotation(R_.uniform(-.15,.15),4,'Z'),R_.randrange(6)))
seats(Matrix.Translation((-IX+1.2,IY-.44,G-.0)),2*IX-2.4,15); seats(turned(-IX+.44,-IY+.9,pi/2,G),2*IY-2.2,20); seats(turned(IX-.44,IY-1.3,-pi/2,G),2*IY-2.2,20); crowd(K,PL)
TB=(0,3.2); box(1.15,.62,.07,(*TB,G+.88),.02,2,'timber'); [tube([(TB[0]+sx*.48,TB[1]+sy*.23,G),(TB[0]+sx*.44,TB[1]+sy*.20,G+.88)],.035,8,'timber') for sx in(-1,1) for sy in(-1,1)]
cloth(lambda u,v:Vector((TB[0]+(u-.5)*.78,TB[1]+(v-.5)*.34,G+.958+.030*(abs(2*u-1))**8)),30,6,.003,'parchment')
for s in(-1,1): tube([(TB[0]+s*.41,TB[1]-.20,G+.995),(TB[0]+s*.41,TB[1]+.20,G+.995)],.042,14,'parchment'); tube([(TB[0]+s*.41,TB[1]-.27,G+.995),(TB[0]+s*.41,TB[1]+.27,G+.995)],.014,8,'timber')
for o in folk('whitelinen','bluewool',2400,'wool'): o.data.transform(turned(0,3.95,0,G))
save('synagogue')
