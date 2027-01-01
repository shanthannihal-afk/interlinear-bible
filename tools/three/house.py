"""A house with its roof, Mark 2:1-12; Luke 5:17-26; Deuteronomy 22:8: walls of dark field stone as in Capernaum, a roof of beams, branches, reeds and clay, a parapet,
stairs outside, and the man who is let down on his mat through the opening in the roof."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(20); R_=random.Random(20); X,Y=4.5,4.0; H=2.55; T=.48; G=.08                    # half the size outside; the height of the walls
HX0,HX1,HY0,HY1=.55,1.75,.95,3.05                                                       # the opening in the roof
# ---- 0: walls of field stone, round a courtyard
put(step=0,mat='earth',rise=True)
def gr(u,v):
    a=2*pi*u; n=6; c,s=cos(a),sin(a); rr=(abs(c)**n+abs(s)**n)**(-1/n)*(1+.025*sin(3*a+1)+.02*sin(7*a)); q=v; x,y=(X+1.5)*c*rr*q,(Y+2.0)*s*rr*q-.5; return Vector((x,y,(G+.018*NZ.noise((x*1.2,y*1.2,3)))*(1-max(0,(v-.93)/.07)**2)))
cloth(gr,96,40,0,'earth',8)
S=Stones('darkstone',3,5,.050,(.44,T,.245),.045); up=lambda x,y:G-.02
def W(a,b,h,gaps=(),top=0): drywall(S,[a,b],up,h+(.20 if h==H else 0),.0,gaps,top)
t=T/2; W((-X,Y-t),(X,Y-t),H); W((-X+t,-Y+T),(-X+t,Y-T),H); W((X-t,0),(X-t,Y-T),H)
W((-1.7,t),(X-T,t),H,((1.05,2.05),)); W((-X+T,t),(-1.7,t),H,((.75,1.60),))                   # the front of the great room, with the door to the courtyard and the one to the side room
W((-X,-Y+t),(-1.7,-Y+t),H); W((-1.7+t,-Y+T),(-1.7+t,0),H,((1.5,2.4),))                         # the side room
W((-1.7+T,-Y+t),(X,-Y+t),1.9,((2.6,3.9),),.12); W((X-t,-Y+T),(X-t,0),1.9,(),.12); S.lay()           # the wall of the courtyard
L_=Stones('darkstone',8,2,.030,(1.45,T+.02,.22),.04)
for x,y,a,k in((-1.7+1.55,t,0,1),(-X+T+1.17,t,0,.95),(-1.7+t,-Y+T+1.95,pi/2,.98)): L_.at(turned(x,y,a,G+H-.50)@Matrix.Diagonal((k,1.02,1,1)))      # lintels
L_.lay()
S2=Stones('darkstone',18,4,.050,(.44,T-.02,.20),.045)
for x0,x1,y,a in((-1.7+1.0,-1.7+2.1,t,0),(-X+T+.7,-X+T+1.65,t,0)):
    for i in range(3): S2.at(Matrix.Translation((x0+(i+.5)*(x1-x0)/3,y,G+H-.17)))
for i in range(3): S2.at(turned(-1.7+t,-Y+T+1.5+.3*i+.1,pi/2,G+H-.17))
S2.lay()
n=12; put(mat='darkstone')
for i in range(n): box(.34,.92,(H+.26)*(i+1)/n,(.95+i*.285,-.46,G),.03,2,'darkstone')             # stairs in the courtyard, up to the roof
box(.95,.92,H+.26,(.95+n*.285+.28,-.46,G),.03,2,'darkstone') if 0 else None
put(mat='pottery')
def jar(x,y,k,z=G): lathe([(0,0),(.07,.005),(.15,.10),(.20,.25),(.18,.40),(.10,.50),(.075,.54),(.085,.60),(.095,.615),(.075,.61),(.060,.54),(.05,.50)],28,(0,0,0),'pottery',n=3).data.transform(Matrix.Translation((x,y,z))@Matrix.Scale(k,4))
for x,y,k in((X-.85,3.1,1.0),(X-.90,2.65,.85),(X-1.25,3.2,.7),(-X+.9,-3.1,1.0),(-X+.95,-2.6,.8),(3.5,-3.1,.9)): jar(x,y,k)
# ---- 1: beams from wall to wall
put(step=1,mat='timber',rise=True); ZB=G+H; BX=[-4.1,-3.55,-3.0,-2.45,-1.9,-1.35,-.80,-.25,HX0-.12,HX1+.12,2.45,3.0,3.55,4.1]
for x in BX: q=R_.uniform(-.03,.03); tube(catmull([(x+q,.12,ZB+.05),(x-q,1.4,ZB+.055),(x+q,2.7,ZB+.05),(x-q,Y-.10,ZB+.055)],4),lambda t:.075+.006*sin(t*9+x),12,'timber',grainy=True)
for y in(-3.6,-3.05,-2.5,-1.95,-1.4,-.85,-.3): q=R_.uniform(-.03,.03); tube(catmull([(-X+.10,y+q,ZB+.05),(-3.1,y-q,ZB+.055),(-1.34,y+q,ZB+.05)],4),lambda t:.070+.006*sin(t*9+y),12,'timber',grainy=True)
# ---- 2: branches and reeds across them
put(step=2,mat='bark',rise=True); BS=[]
for i in range(44):
    y=.16+i*(Y-.28)/43; r=R_.uniform(.016,.024); sp=[(-X+.12,X-.12)]
    if HY0<y<HY1: sp=[(-X+.12,HX0+R_.uniform(-.16,.02)),(HX1+R_.uniform(-.02,.16),X-.12)]
    for a,b in sp: m=max(2,int((b-a)/1.1)); tube([(a+(b-a)*k/m,y+R_.uniform(-.014,.014),ZB+.145+R_.uniform(-.006,.006)) for k in range(m+1)],lambda t,r=r:r*(1-.25*t),6,'bark')
for i in range(30): x=-X+.14+i*(X-1.36)/29*1.0; tube([(x,-Y+.12+(Y-.05)*k/3,ZB+.14+R_.uniform(-.006,.006)) for k in range(4)],.019,6,'bark')
def reeds(x0,x1,y0,y1,n,hole=False):
    def pl(R):
        while True:
            x,y=R.uniform(x0,x1),R.uniform(y0,y1)
            if not hole or not(HX0-.16<x<HX1+.16 and HY0-.16<y<HY1+.16): return (x,y,ZB+.175+R.uniform(0,.018)),(R.uniform(-.2,.2),1,0)
    straws(n,pl,(.35,.75),.0055,int(x0*10)+77,'reed')
reeds(-X+.2,X-.2,.45,Y-.45,900,True); reeds(-X+.3,-1.45,-Y+.4,-.3,300)
# ---- 3: clay on top, rolled flat, and a parapet
put(step=3,mat='roofclay',rise=True)
def slab(x0,x1,y0,y1,hole=None):
    st=.085; nx,ny=int((x1-x0)/st),int((y1-y0)/st); bm=bmesh.new(); V={}
    def q(i,j,z):
        k=(i,j,z)
        if k not in V: x,y=x0+(x1-x0)*i/nx,y0+(y1-y0)*j/ny; jx=.030*NZ.noise((x*5,y*5,1)) if 0<i<nx else 0; jy=.030*NZ.noise((x*5,y*5,8)) if 0<j<ny else 0; V[k]=bm.verts.new((x+jx,y+jy,ZB+(.33+.014*NZ.noise((x*1.3,y*1.3,5))+.006*NZ.noise((x*6,y*6,5)) if z else .185)))
        return V[k]
    solid=lambda i,j:0<=i<nx and 0<=j<ny and not(hole and ((x0+(x1-x0)*(i+.5)/nx-(HX0+HX1)/2)/((HX1-HX0)/2+.05+.06*NZ.noise((i*.3,j*.3,2))))**6+((y0+(y1-y0)*(j+.5)/ny-(HY0+HY1)/2)/((HY1-HY0)/2+.05+.06*NZ.noise((i*.3,j*.3,9))))**6<1)
    for i in range(nx):
        for j in range(ny):
            if not solid(i,j): continue
            bm.faces.new((q(i,j,1),q(i+1,j,1),q(i+1,j+1,1),q(i,j+1,1)))
            for a,b,e in(((i,j),(i+1,j),(0,-1)),((i+1,j),(i+1,j+1),(1,0)),((i+1,j+1),(i,j+1),(0,1)),((i,j+1),(i,j),(-1,0))):
                if not solid(i+e[0],j+e[1]): bm.faces.new((q(*a,0),q(*b,0),q(*b,1),q(*a,1)))
    o=mesh('slab',bm,'roofclay',sharp=45); grain(o,lambda c:(c.x,c.y,c.z)); return o
slab(-X+.02,X-.02,.02,Y-.02,True); slab(-X+.02,-1.7+T-.02,-Y+.02,.02)
for k in range(46):                                                                  # what they broke out lies beside the opening
    a=R_.uniform(0,2*pi); s=R_.choice((-1,1)); x=(HX0+HX1)/2+s*((HX1-HX0)/2+R_.uniform(.16,.50)); y=R_.uniform(HY0-.1,HY1+.1); rock((x,y,ZB+.35),R_.uniform(.06,.20),k,'roofclay',.35,.55,2)
def para(P,h=.62,w=.26):
    P=[Vector((*p,0)) for p in P]; out=[]
    for a,b in zip(P,P[1:]): m=max(2,int((b-a).length/.25)); out+=[a.lerp(b,i/m) for i in range(m)]
    out.append(P[-1]); Fm=frames(out); rings=[]
    for p,(s,u) in zip(out,Fm): hh=h+.018*NZ.noise((p.x*1.5,p.y*1.5,4)); rings.append([p+s*(w/2*x)+Vector((0,0,ZB+.30+hh*z)) for x,z in((-1,0),(-.98,.55),(-.88,.94),(-.55,1),(.55,1),(.88,.94),(.98,.55),(1,0))])
    o=loft(rings,'roofclay',sharp=50); grain(o,lambda c:(c.x+c.y,c.z,c.x-c.y)); return o
e=.15; para([(3.05,e),(-1.7+T-e,e),(-1.7+T-e,-Y+e),(-X+e,-Y+e),(-X+e,Y-e),(X-e,Y-e),(X-e,.95)])
# ---- 4: so many people that there is no more room, not even outside the door
put(step=4,mat='wool',rise=True); KN=[folk(a,b,1900,h,man=m) for a,b,h,m in(('wool','redwool','whitelinen',True),('sand','bluewool',None,True),('bluewool','wool','linen',False),('redwool','sand','wool',True),('whitelinen','purple',None,True),('tentbrown','redwool','sand',False))]; PK=[[] for _ in KN]; DR=(-1.7+1.55,-.05)
spot=[(-.15,-.55),(-.75,-.75),(.35,-1.35),(-.35,-1.45),(-.95,-1.55),(.05,-2.15),(.85,-2.05),(-.70,-2.35),(1.55,-1.75),(.40,-2.95),(-.35,-3.05),(2.05,-2.45),(-3.6,2.9),(-3.0,3.2),(-2.4,2.8),(-3.3,2.1),(-2.6,2.0),(-1.9,3.1),(-1.7,2.3),(-1.2,1.5),(-.9,2.7),(-2.0,1.3),(-.35,3.2),(-.4,2.0),(-.15,1.05),(2.9,2.0),(3.1,1.2),(2.5,1.3)]
for i,(x,y) in enumerate(spot):
    tx,ty=(-.6,2.2) if y<0 else (1.15,2.0); a=math.atan2(tx-x,-(ty-y)); PK[(i*5+i//6)%len(KN)].append(turned(x+R_.uniform(-.06,.06),y+R_.uniform(-.06,.06),a+R_.uniform(-.25,.25),G+.01)@Matrix.Scale(R_.uniform(.93,1.02),4))
for K,P in zip(KN,PK):
    for o in K: again(o,P)
# ---- 5: four men let the man down on his mat
put(step=5,mat='straw',rise=False); CX,CY_=(HX0+HX1)/2,(HY0+HY1)/2; ZM=G+H+.03
def mat(u,v): x,y=(u-.5)*.80,(v-.5)*1.86; return Vector((CX+x,CY_+y,ZM-.085*(1-(2*u-1)**2)*(1-.5*(2*v-1)**2)+.010*abs(2*v-1)))
m=cloth(mat,16,36,.014,'straw',1)
for s in(0,1): tube([mat(s,i/24)+Vector((0,0,.006)) for i in range(25)],.020,8,'timber')
for o in folk('wool','sand',5200,None): o.data.transform(Matrix.Translation((CX,CY_+.86,ZM+.045))@Matrix.Rotation(pi/2,4,'X')@Matrix.Diagonal((.88,1,1,1))@Matrix.Translation((0,0,0)))
ZR=ZB+.33; MEN=[(HX0-.52,HY0+.25,-1),(HX0-.52,HY1-.25,-1),(HX1+.52,HY0+.25,1),(HX1+.52,HY1-.25,1)]; CL=(('redwool','wool','whitelinen'),('sand','redwool',None),('whitelinen','bluewool','wool'),('bluewool','sand',None))
for (x,y,s),(a,b,h) in zip(MEN,CL):
    an=pi/2 if s<0 else -pi/2; M_=turned(x,y,an,ZR)
    for o in folk(a,b,3600,h): o.data.transform(M_)
    hands=[M_@Vector((k*.325,-.135,.845)) for k in(1,-1)]; c=mat(0 if s<0 else 1,.04 if y<CY_ else .96)+Vector((0,0,.02)); ed=Vector((HX0-.02 if s<0 else HX1+.02,c.y*.6+y*.4,ZR+.05)); nr=min(hands,key=lambda p:abs(p.y-c.y))
    P=catmull([nr+Vector((0,0,.05)),nr,nr.lerp(ed,.55)+Vector((0,0,.05)),ed+Vector((0,0,.03)),c.lerp(ed,.4),c],6); rope(P,.013,46,'rope',strands=2,seg=5)
centre(); save('house')
