# The crown of thorns and the reed, Matthew 27:29; John 19:2, 5.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); R=random.Random(12); put(step=0,mat='thornwood'); T=[]; paths=[]
for k in range(7):
    ph=R.uniform(0,6.28); w=R.choice((2,3,4)); r0=.096+R.uniform(-.004,.006); n=150; P=[]
    for i in range(n):
        a=2*pi*i/n; P.append(Vector(((r0+.0105*sin(w*a+ph)+.0022*sin(11*a+k))*cos(a+k),(r0+.0105*sin(w*a+ph)+.0022*sin(11*a+k))*1.10*sin(a+k),.026+.0135*cos(w*a+ph+k*.9)+.0025*sin(7*a+2*k))))
    q=R.uniform(.0024,.0040); tube(P,lambda t,q=q:q*(1+.12*sin(t*140)),9,closed=True); paths.append((P,q))
def thorn(l,r): return lathe([(r*1.9,-.0006),(r*1.35,.0016),(r,.004),(r*.66,l*.4),(r*.32,l*.75),(.00012,l)],8,n=2,sharp=0)
A=[thorn(.030,.0016),thorn(.021,.0014),thorn(.038,.0018)]; M=[[],[],[]]
for P,q in paths:
    n=len(P)
    for i in range(0,n,R.choice((4,5))):
        i=(i+R.choice((0,1,2)))%n; d=(P[(i+1)%n]-P[i-1]).normalized(); out=Vector((P[i].x,P[i].y,0)).normalized(); a=R.gauss(.4,1.25); s=(out*cos(a)+Vector((0,0,1))*sin(a)); s=(s-d*s.dot(d)).normalized(); s=(s+d*R.uniform(-.45,.45)).normalized(); M[R.choice((0,0,1,1,2))].append(stand(P[i]+s*q*.7,s))
for o,m in zip(A,M): again(o,m) if m else None
P=[Vector((-.24+.62*i/60,-.165+.02*sin(i*.05)-.045*i/60,.0085+.0010*sin(i*.4))) for i in range(61)]; tube(P,lambda t:.0072-.0022*t+(.0016 if abs((t*6.5)%1-.5)>.475 else 0),18,'reed',grainy=True)
for i in range(3): # dry leaves at the end of the reed
    Q=catmull([P[52-9*i],P[52-9*i]+Vector((.03,.012*(-1)**i,.006)),P[52-9*i]+Vector((.085,.040*(-1)**i,.004)),P[52-9*i]+Vector((.13,.062*(-1)**i,-.0045))],8); feather(Q,.0055,(0,0,1),14,'reed',.10,.10)
save('thorns')
