"""The plough, 1 Samuel 13:20-21, 1 Kings 19:19-21, Luke 9:62: a light plough of wood with one handle and a share of iron that opens the soil, the yoke for
a pair of oxen, and the goad. Ploughshares of iron and bronze of this form were found in the land; ploughs like this were used there until modern times."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(9); R=random.Random(9)
def natural(P,r0,r1,mat='timber',n=14,k=.10): return tube(catmull(P,9),lambda q:(r0+(r1-r0)*q)*(1+k*.5*sin(q*19+r0*300)*.5),n,mat,grainy=True)
def lash(p,d,r,turns=6,w=.0055):
    d=Vector(d).normalized(); x=d.orthogonal().normalized(); y=d.cross(x); rope([Vector(p)+d*(w*2.0*(t/(2*pi)-turns/2))+(x*cos(t)+y*sin(t))*(r+w*.7) for t in[2*pi*i/18 for i in range(18*turns+1)]],w,turns*5,'rope',seg=5)
# ---- 0: the plough of wood
put(step=0,mat='timber',rise=True)
SOLE=[Vector((-.34,0,.085)),Vector((-.10,0,.050)),Vector((.14,0,.018)),Vector((.34,0,-.030))]; bar(catmull(SOLE,8),.085,.070,'timber',bevel=.25)
natural([(-.27,0,.07),(-.42,0,.36),(-.53,0,.66),(-.64,0,.93)],.027,.021); tube([(-.640,-.105,.935),(-.645,0,.945),(-.640,.105,.935)],lambda k:.0165+.003*sin(pi*k),12,'timber',grainy=True); lash((-.635,0,.915),(-.36,0,1),.021,4)
BEAM=[(-.06,0,.045),(.06,0,.26),(.28,0,.46),(.62,0,.50),(1.05,0,.44)]; natural(BEAM,.034,.029); natural([(.72,0,.545),(1.3,.0,.425),(2.0,.0,.205),(2.74,.0,-.020)],.027,.021)
lash((.80,0,.513),(1,0,-.10),.053,5); lash((.99,0,.480),(1,0,-.15),.053,5)
bar([Vector((.17,0,.01)),Vector((.205,0,.24)),Vector((.222,0,.455))],.030,.022,'timber',up=(0,1,0)); box(.060,.030,.020,(.222,0,.452),.004,2,'timber')
for p in((-.255,0,.10),(-.05,0,.07)): tube([Vector(p)+Vector((0,-.058,0)),Vector(p)+Vector((0,.058,0))],.0085,10,'timber')
# ---- 1: the share of iron, in the soil it opens
put(step=1,mat='iron',rise=False); d=(SOLE[3]-SOLE[2]).normalized(); q=Vector((-d.z,0,d.x)); RG=[]
for i in range(19):
    k=i/18; c=Vector((.20,0,.006))+d*(.30*k); w=.056*(1-max(0,k-.30)/.70*.93); u=.046*(1-max(0,k-.25)/.75*.86); RG.append([c+Vector((0,w*cos(t),0))+q*(u*sin(t)*(1 if sin(t)>0 else .62)) for t in[2*pi*j/20 for j in range(20)]])
loft(RG,'iron',sharp=40)
UPZ=.100                                                                              # the ground is raised, so that the furrow has its depth
def soil(x,y):
    s=.5+.5*math.tanh((.24-x)/.07); n=NZ.noise((x*5,y*5,0))*.012+NZ.noise((x*17,y*17,3))*.008; a=abs(y+.012*sin(x*6)); return -.004+n-.085*s*math.exp(-(a/.060)**2)+.048*s*math.exp(-((a-.145)/.055)**2)*(1+.5*NZ.noise((x*11,y*9,7)))
def ground(u,v): a=2*pi*u; k=1+.05*sin(a*3)+.03*sin(a*8+1); x,y=.10+1.15*v*k*cos(a),.50*v*k*sin(a); f=max(0,min(1,(1-v)/.22)); f=f*f*(3-2*f); return Vector((x,y,(soil(x,y)+UPZ)*f-UPZ-.002*(1-f)))
cloth(ground,150,74,0,'earth')
L=[rock((0,0,0),.02,i+2,'earth',.25,.75,2) for i in range(5)]; P=[[] for _ in L]
for i in range(150):
    x=R.uniform(-.74,.24); y=R.choice((1,-1))*abs(R.gauss(.145,.045)); k=R.uniform(.007,.026)*(1-.5*R.random()); P[i%5].append(Matrix.Translation((x,y,soil(x,y)+k*.35))@Matrix.Rotation(R.uniform(0,6.3),4,'Z')@Matrix.Scale(k/.02,4))
for o,p in zip(L,P): again(o,p)
for o in bpy.data.objects:
    if o.type=='MESH': o.matrix_world=Matrix.Translation((0,0,UPZ))@o.matrix_world
# ---- 2: the yoke for two oxen
put(step=2,mat='timber',rise=False); YX,YZ=2.56,.170
Y=[Vector((YX,-.72+1.44*i/40,YZ+.030*(cos(2*pi*(-.72+1.44*i/40)/.72)*-1)*.55)) for i in range(41)]; tube(Y,lambda k:.040+.010*math.exp(-((k-.5)/.06)**2)-.012*(abs(2*k-1)**8),18,'timber',grainy=True)
for s in(1,-1):
    for y in(.23,.49):                                                              # two pegs on each side of a neck, tied below
        tube([(YX,s*y,YZ+.062),(YX+.004,s*(y+(.012 if y>.3 else -.012)),YZ-.02),(YX+.010,s*(y+(.020 if y>.3 else -.020)),YZ-.155)],lambda k:.0135-.003*k,12,'timber',grainy=True)
    rope(catmull([(YX+.010,s*.212,YZ-.130),(YX+.030,s*.27,YZ-.158),(YX+.036,s*.36,YZ-.163),(YX+.030,s*.45,YZ-.158),(YX+.010,s*.508,YZ-.130)],8),.0065,12,'rope',seg=6)
for a in(1,-1): P=[Vector((YX+.062*cos(t),a*.030*sin(t),YZ-.030+.064*sin(t))) for t in[2*pi*i/24 for i in range(25)]]; rope(P,.0075,12,'rope',seg=6)
lash((YX-.005,.02,YZ),(0,1,0),.049,4,.0065)
# ---- 3: the goad: a point for the oxen, and a blade to clean the share
put(step=3,mat='timber',rise=True); A,B=Vector((-.30,-.60,.016)),Vector((2.02,-.66,.014)); tube([A.lerp(B,i/10)+Vector((0,.010*sin(i*.8),.0)) for i in range(11)],lambda k:.0155-.0045*k,12,'timber',grainy=True); e=(B-A).normalized()
lathe([(0,0),(.0118,0),(.0118,.030),(.0060,.040),(.0030,.060),(0,.082)],14,mat='iron',n=0,sharp=40).data.transform(stand(B-e*.012,e)); s_=Vector((-e.y,e.x,0)); loft([[A-e*x+s_*(w*a_)+Vector((0,0,t*b_)) for a_,b_ in((1,1),(-1,1),(-1,-1),(1,-1))] for x,w,t in((-.03,.0165,.0165),(.02,.017,.012),(.05,.030,.004),(.095,.040,.0012))],'iron',sharp=30)
save('plough')
