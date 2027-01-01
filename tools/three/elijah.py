"""Elijah's altar on Mount Carmel, 1 Kings 18:30-38: twelve stones, a trench around it, the wood, the bull in pieces, twelve jars of water, and the fire.
The stones are as they lie in the field; the Law forbids cut ones (Exodus 20:25)."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(18); R=random.Random(18); G=.30                                   # the ground lies G above the floor of the app, so that the trench can go down into it
def q_(a): return ((abs(cos(a)))**4+(abs(sin(a))*1.08)**4)**.25                      # the line round the altar, a square with round corners
def ground(inner):
    """The ground inside the trench, or that outside it."""
    def f(u,v):
        a=2*pi*u; Q=1.36*v if inner else 1.36+(v**1.1)*1.30*(1+.10*NZ.noise((cos(a)*1.6,sin(a)*1.6,3))); k=Q/q_(a)*(1 if Q<1.5 else 1-.07*min(1,(Q-1.5)/1.1)); x,y=k*cos(a),k*sin(a); n=.018*NZ.noise((x*2.2,y*2.2,1))+.008*NZ.noise((x*7,y*7,5)); z=G+n
        d=abs(Q-1.36); w=.24+.03*NZ.noise((x*2.7,y*2.7,9)); z-=.25*(1-min(1,max(0,(d-.11)/(w-.11))))**.8 if d<w else 0
        z+=.07*math.exp(-((Q-1.78)/.13)**2)*(1+.6*NZ.noise((x*5,y*5,2))); e=max(0,(v-.88)/.12) if not inner else 0; return Vector((x,y,z*(1-e**2)-.02*e))
    return cloth(f,170,46 if inner else 60,0,'earth',5)
put(step=0,mat='earth',rise=False,alone=False); ground(True)
put(step=0,mat='stone',rise=True)
# twelve stones in three layers of five, four and three
S=[((-.55,-.34),.62),((.02,-.42),.60),((.56,-.30),.60),((-.33,.34),.70),((.36,.34),.68)]; T_=[((-.40,-.24),.62),((.28,-.28),.66),((-.22,.26),.64),((.42,.24),.56)]; U=[((-.30,-.10),.66),((.30,-.14),.62),((.04,.28),.60)]
seed=3; TOP=0
for lay,(Q,z,h) in enumerate(((S,.0,.36),(T_,.315,.32),(U,.60,.27))):
    for (x,y),s in Q:
        seed+=1; o=rock((0,0,0),s,seed,'stone',.22,.62,5)
        for v in o.data.vertices:                                                   # flat enough above and below to lie on one another
            lim=h*.5; v.co.z=max(-lim,min(lim,v.co.z*1.25)); v.co+=v.normal*(.010*NZ.noise(v.co/.07+Vector((seed,0,0)))+.004*NZ.noise(v.co/.022))
        o.data.transform(Matrix.Translation((x,y,G+z+h/2-.01))); TOP=max(TOP,G+z+h-.01)
put(step=1,mat='earth',rise=False); ground(False)
for i in range(60): a=R.uniform(0,6.3); r=R.uniform(1.66,1.95); rock((r*cos(a),r*sin(a)*.9,G+.06),R.uniform(.03,.09),i+40,'earth',.25,.7,2)
# ---- 2: wood, and the bull cut in pieces
put(step=2,mat='bark',rise=True)
for j in range(3):
    for i in range(6):
        t=-.40+.16*i+R.uniform(-.02,.02); l=.56+R.uniform(-.06,.06); z=TOP+.045+j*.085; r=R.uniform(.030,.042); d=R.uniform(-.05,.05)
        A,B=(Vector((-l,t*.9,z)),Vector((l,t*.9+d,z+.01))) if j%2==0 else (Vector((t,-l*.9,z)),Vector((t+d,l*.9,z+.01))); P=[A.lerp(B,k/8)+Vector((.012*NZ.noise((k*.7,i,j)),.012*NZ.noise((k*.7,i,j+9)),.008*NZ.noise((k,i*2,j)))) for k in range(9)]
        o=tube(P,lambda k:r*(1-.18*k),10,'bark'); rough(o,.004,.05,i+j*7)
        for e,n in((P[0],P[0]-P[1]),(P[-1],P[-1]-P[-2])): c=lathe([(0,.001),(r*.86,.0005),(r*.9,-.004),(0,-.004)],12,mat='timber',n=0); c.data.transform(stand(e,n))
put(mat='meat'); ZM=TOP+.045+3*.085
for i,(x,y,s,fl) in enumerate(((-.30,-.14,.34,.55),(.05,-.20,.30,.6),(.33,-.05,.33,.55),(-.12,.17,.36,.5),(.22,.22,.30,.6),(-.36,.20,.24,.6),(.0,.02,.34,.6))): rock((x,y,ZM+s*fl*.18+(.07 if i==6 else 0)),s,i+70,'meat',.34,fl*.62,4)
# ---- 3: four jars, three times; the water runs down and fills the trench
put(step=3,mat='water',rise=False)
def water(u,v): a=2*pi*u; r=1.13+.46*v; k=r/q_(a); return Vector((k*cos(a),k*sin(a),G-.060+.0015*NZ.noise((a*6,v*3,1))))
cloth(water,130,8,0,'water',2)
put(mat='pottery',rise=True)
def jar(at,turn,lying=False):
    L=[lathe([(0,0),(.060,0),(.066,.006),(.072,.020),(.120,.110),(.150,.220),(.146,.320),(.105,.400),(.062,.440),(.054,.470),(.062,.500),(.072,.512),(.070,.522),(.056,.515),(.046,.470),(.054,.436),(.095,.395),(.134,.320),(0,.10)],56,mat='pottery',n=4,sharp=60)]
    for s in(1,-1): L.append(tube(catmull([(s*.050,0,.480),(s*.110,0,.480),(s*.140,0,.430),(s*.128,0,.365)],8),.0125,10,'pottery',flat=.7))
    for z,r in((.235,.1515),(.335,.1435)): L.append(tube([(r*cos(t),r*sin(t),z) for t in[2*pi*i/56 for i in range(56)]],.0022,5,'redpaint',closed=True,flat=1.6))
    M=Matrix.Translation(at)@Matrix.Rotation(turn,4,'Z')
    if lying: M=M@Matrix.Translation((0,0,.145))@Matrix.Rotation(radians(97),4,'Y')@Matrix.Translation((0,0,-.25))
    for o in L: o.data.transform(M)
jar((-1.95,-.95,G-.01),.3); jar((-1.55,-1.33,G-.02),1.2); jar((1.62,-1.28,G-.01),.8); jar((2.00,-.72,G-.02),-.5,True)
# ---- 4: the fire of the LORD
put(step=4,mat='fire',rise=False); Zf=TOP+.05
for i in range(34):
    a=i*2.39996; r=.50*sqrt(i/34); x,y=r*cos(a),r*sin(a)*.9; h=(1.55-1.15*(r/.5)**1.3)*R.uniform(.75,1.15); flame((x,y,Zf),h,.085+.05*(1-r/.5),(R.uniform(-.06,.06)-x*.25,R.uniform(-.06,.06)-y*.25),'fire',.05,a,.8)
put(mat='ember')
for i in range(22): a=R.uniform(0,6.3); r=.45*sqrt(R.random()); rock((r*cos(a),r*sin(a),TOP+.30+R.uniform(0,.04)),R.uniform(.04,.08),i+300,'ember',.25,.7,2)
save('elijah')
