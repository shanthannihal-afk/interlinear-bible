# A fishing boat of the first century, after the one found in the mud of the Sea of Galilee in 1986: 8.2 x 2.3 x 1.25 m. Mark 1:19; 4:35-41; Luke 5:1-7; John 21.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(21); L=8.2; R=random.Random(4)
hb=lambda s:1.13*max(0,1-abs(s)**(2.3 if s>0 else 3.0))**.72
sheer=lambda s:1.24+.42*abs(s)**3
z0=lambda s:.34+2.0*max(0,abs(s)-.55)**2
def hull(s,u,off=0,side=1):
    def q(u): a=u*pi/2; return Vector((0,hb(s)*sin(a)**.80 if a>0 else 0,z0(s)+(sheer(s)-z0(s))*(1-cos(a))**.92))
    p=q(u); t=(q(min(1,u+.02))-q(max(.001,u-.02))); t=t.normalized() if t.length>1e-6 else Vector((0,1,0)); p=p+Vector((0,-t.z,t.y))*off; return Vector((s*L/2,side*max(0,p.y),p.z))
def at_height(s,z):
    a,b=0,1
    for _ in range(24):
        m=(a+b)/2
        if hull(s,m).z<z: a=m
        else: b=m
    return hull(s,a).y
# 0 - the keel and its posts, on round logs on the beach
put(step=0,mat='timber')
P=[Vector((s*L/2,0,z0(s)-.065)) for s in[-.90+1.80*i/50 for i in range(51)]]; bow=catmull([P[-1],(3.92,0,.85),(4.16,0,1.30),(4.26,0,1.78),(4.24,0,2.02)],8); stern=catmull([(-4.10,0,2.18),(-4.22,0,1.90),(-4.12,0,1.32),(-3.92,0,.86),P[0]],8)
bar(stern[:-1]+P+bow[1:],.115,.155,'timber',bevel=.16)
for x in(-2.6,-.9,.9,2.6): tube([(x+.05*sin(x),-1.25+2.5*i/12,.098) for i in range(13)],lambda t:.098+.006*sin(t*9+x),18,'bark',grainy=True)
# 1 - the planks, joined edge to edge with tenons and pegs before there was a frame
put(step=1,mat='cedar'); N=9; g=.0045
for side in(1,-1):
    for i in range(N):
        u0,u1=.035+.965*i/N,.035+.965*(i+1)/N; cuts=sorted([-.985,.985]+[R.uniform(-.6,-.15),R.uniform(.1,.6)][:1+(i%2)])
        for a,b in zip(cuts,cuts[1:]):
            n=max(10,round((b-a)*30)); rings=[]; w=.0035*R.uniform(-1,1)
            for k in range(n+1):
                s=a+(b-a)*k/n+(.0008 if k==0 and a>-.98 else -.0008 if k==n and b<.98 else 0); e=(u1-u0); rings.append([hull(s,u0+g,w,side),hull(s,u0+e*.33,w-.0015,side),hull(s,u0+e*.67,w-.0015,side),hull(s,u1-g,w,side),hull(s,min(1,u1+.002),w+.030,side),hull(s,u0-.002,w+.030,side)])
            o=loft(rings,'cedar',sharp=30); z=R.random(); grain(o,lambda c:(c.y+z,c.x+z*3,c.z+z))
peg=lathe([(0,.0022),(.0062,.0018),(.0072,0)],8,mat='oldwood',n=0); M=[]
for side in(1,-1):
    for i in range(1,N):
        for k in range(44):
            s=-.9+1.8*(k+R.random()*.4)/44; u=.035+.965*i/N+(.02 if k%2 else -.02); p=hull(s,u,-.0005,side); q=hull(s,u+.01,0,side)-hull(s,u-.01,0,side); M.append(stand(p,Vector((0,q.z*side,-q.y*side))))
copies(peg,M)
for x,s in((-2.2,1),(-2.2,-1),(1.9,1),(1.9,-1)): p=hull(x/(L/2),.62,-.02,s); tube([Vector((x+.05,s*1.62,0)),p],.036,12,'bark',grainy=True)
# 2 - the frames of oak, bent wood as it grew, nailed to the planks; and the rail
put(step=2,mat='timber')
for k in range(21):
    s=-.88+1.76*k/20; w=R.uniform(.055,.075)
    if k%2==0: bar([hull(s,abs(u),.030+w/2,1 if u>=0 else -1)+Vector((.012*sin(u*7+k),0,0)) for u in[-.96+1.92*i/40 for i in range(41)]],w,w,'timber',up=(1,0,0))
    else:
        for side in(1,-1): bar([hull(s,u,.030+w/2,side)+Vector((.012*sin(u*9+k),0,0)) for u in[.10+.86*i/20 for i in range(21)]],w,w,'timber',up=(1,0,0))
for side in(1,-1): bar([hull(s,1,.012,side)+Vector((0,0,.012)) for s in[-.985+1.97*i/60 for i in range(61)]],.085,.045,'timber'); bar([hull(s,.86,-.018,side) for s in[-.97+1.94*i/60 for i in range(61)]],.050,.036,'timber')
# 3 - decks fore and aft, and the benches
put(step=3,mat='cedar')
def deck(x0,x1,z):
    n=round((x1-x0)/.165)
    for i in range(n): x=x0+(x1-x0)*(i+.5)/n; w=2*min(at_height((x+d)*2/L,z) for d in(-.08,.08))-.085; box((x1-x0)/n-.006,w,.028,(x,0,z+.004*R.uniform(-1,1)),.004,2,'cedar')
    for y in(-.38,.38): box(x1-x0-.05,.06,.06,((x0+x1)/2,y,z-.062),.006,2,'timber')
DZ=.93; deck(-3.72,-1.95,DZ); deck(2.35,3.62,DZ+.06)
for x in(-1.05,.33,1.42): w=2*at_height(x*2/L,.92)-.075; box(.25,w,.040,(x,0,.92),.006,2,'timber'); [box(.05,.05,.92-z0(x*2/L)-.09,(x,y,z0(x*2/L)+.09),.005,2,'timber') for y in(-.02,)]
# 4 - mast, yard, sail and ropes
put(step=4,mat='timber'); X=.33; T=5.35
tube([(X,0,z0(0)+.03+(T-z0(0)-.03)*i/20) for i in range(21)],lambda t:.070*(1-.38*t),20,'timber',grainy=True); box(.34,.24,.13,(X,0,z0(0)+.02),.012,3,'timber')
lathe([(0,0),(.05,0),(.058,.02),(.05,.05),(0,.07)],20,(X,0,T-.01),'timber'); YZ=4.86; XY=X+.115
tube([(XY,-2.15+4.3*i/30,YZ-.05*((i-15)/15)**2) for i in range(31)],lambda t:.046*(1-.55*abs(2*t-1)**1.5),16,'timber',grainy=True,up=(1,0,0))
W=3.9; Hs=3.15
def sail(u,v): y=(u-.5)*W*(1-.05*v); d=sin(pi*(.08+.84*v))**.8*(1-(2*u-1)**4*.75); return Vector((XY+.045+.62*d+.10*v+.012*sin(u*46)*v*(1-v),y,YZ-.075-.05*(2*u-1)**2-Hs*v+.10*sin(pi*u)*v*v))
o=cloth(sail,72,44,.007,'sail',1); grain(o,lambda c:(c.y,c.z,0)); 
for k in range(1,6): tube([sail(k/6,v/40)+Vector((.007,0,0)) for v in range(41)],.0055,5,'rope')       # the brails, with which it is furled
E=[sail(0,v/30) for v in range(31)]+[sail(u/40,1) for u in range(1,41)]+[sail(1,1-v/30) for v in range(1,31)]; tube(E,.013,7,'rope')
lash=tube([(.058*cos(2*pi*i/20),0,.058*sin(2*pi*i/20)) for i in range(20)],.0075,6,'rope',closed=True,up=(0,1,0)); copies(lash,[Matrix.Translation((XY+.002,-1.9+3.8*i/18,YZ-.05*((-1.9+3.8*i/18)/2.15)**2-.012)) for i in range(19)])
def line(a,b,sag=.06,r=.0105): a,b=Vector(a),Vector(b); tube([a.lerp(b,i/16)-Vector((0,0,sag*4*(i/16)*(1-i/16))) for i in range(17)],r,6,'rope')
line((X,0,T-.12),(4.10,0,1.72),.05)
for s in(1,-1): line((X,s*.03,T-.16),hull(-.42,1,0,s),.06); line(sail(.5+.5*s,1),hull(-.72,1,.01,s),.14); line((XY,s*2.05,YZ-.05),hull(-.80,1,.01,s),.22,.008)
tube([Vector((X,0,YZ-.01))+Vector((.10*cos(a)+.05,.085*sin(a),.02*sin(3*a))) for a in[2*pi*i/30 for i in range(30)]],.016,7,'rope',closed=True)
# 5 - oars, a net, baskets with fish, and the cushion in the stern
put(step=5,mat='oldwood')
def oar(a,b,k=1,turn=(0,0,1)):
    a,b=Vector(a),Vector(b); d=(b-a).normalized(); l=(b-a).length; tube([a,a+d*l*.5,b-d*.45*k],.021*k,12,'oldwood',grainy=True); s=d.cross(Vector(turn)).normalized(); n=s.cross(d); rings=[]
    for i in range(15): t=i/14; w=.022+(.075*k)*sin(pi/2*min(1,t*1.8))*(1-.18*t); h=.020*(1-.72*min(1,t*1.6)); c=b-d*.50*k+d*.62*k*t; rings.append([c+s*(w*cos(q))+n*(h*sin(q)) for q in[2*pi*j/14 for j in range(14)]])
    o=loft(rings,'oldwood',sharp=0); grain(o,lambda c:(c.dot(s),c.dot(d),c.dot(n)))
for s in(1,-1): oar((-2.75,s*.62,2.18),(-3.72,s*1.22,.30),1.25,(0,1,0)); tube([Vector((-3.20,s*.905,1.45))+Vector((.055*cos(a),.055*sin(a),.03*sin(a))) for a in[2*pi*i/20 for i in range(20)]],.011,6,'rope',closed=True)
for i,(y,z) in enumerate(((-.50,.985),(-.43,1.025),(.50,.985),(.44,1.03))): oar((-1.35+.05*i,y,z),(1.95+.04*i,y*(.88),z+.012*(i%2)),.95)
cx,cy=-2.55,-.10
def heap(x,y): r=(((x-cx)/.62)**2+((y-cy)/.52)**2)**.5; return DZ+.036+max(0,1-r**2)**.6*(.23+.13*NZ.noise((x*4,y*4,1))+.05*NZ.noise((x*13,y*13,5)))+.008*NZ.noise((x*40,y*40,2))
for d in(1,-1):
    for k in range(-26,27):
        Q=[]
        for i in range(-40,41):
            x=cx+i*.017+k*.017; y=cy+d*(i*.017-k*.017); r=(((x-cx)/.66)**2+((y-cy)/.56)**2)**.5
            if r<1+.06*sin(k*2.1): Q.append(Vector((x+.012*sin(y*31+k),y+.012*sin(x*37+k),heap(x,y)+.003*(k%3))))
        if len(Q)>4: tube(Q,.0024,3,'net',caps=False)
Q=[]; 
for i in range(70): a=2*pi*i/44+.3; r=.62-.10*(i/70); x,y=cx+r*cos(a)*1.02,cy+r*sin(a)*.86; Q.append(Vector((x,y,heap(x,y)+.012)))
tube(Q,.0075,6,'rope'); c=lathe([(.012,0),(.036,.004),(.042,.018),(.036,.032),(.012,.036)],16,(0,0,-.018),'cork'); copies(c,[stand(Q[i],Q[min(69,i+1)]-Q[i-1]) for i in range(2,69,5)])
def basket(x,y,z,r,h):
    n=11; P=[]
    for i in range(n*44+1): a=2*pi*i/44; t=i/(n*44); q=r*(.74+.26*t**.7); P.append((x+q*cos(a),y+q*sin(a),z+.012+h*t))
    tube(P,h/n*.60,6,'straw'); lathe([(0,0),(r*.74,0),(r*.80,.01),(r*.95,h*.85)],32,(x,y,z+.004),'straw',n=0); P=P[-44:]; tube(P,.016,8,'straw',closed=True)
def fish():
    r=[]
    for i in range(19):
        t=i/18; h=.040*sin(pi*min(1,.05+t*1.02))**.75*(1-.45*t)+.0015; w=h*.45; x=-.12+.22*t; r.append([(x,w*cos(a),h*sin(a)) for a in[2*pi*j/14 for j in range(14)]])
    a=loft(r,'fish',sharp=0); L_=[a]
    for z in(1,-1): L_.append(loft([[(.085,.002,0),(.085,-.002,0),(.088,0,z*.006)],[(.13,.001,z*.022),(.13,-.001,z*.022),(.118,0,z*.034)],[(.150,.0005,z*.034),(.150,-.0005,z*.034),(.140,0,z*.046)]],'fish',sharp=0))
    L_.append(loft([[(-.035,.002,.030),(-.035,-.002,.030),(-.025,0,.036)],[(.01,.001,.030),(.01,-.001,.030),(.0,0,.052)],[(.06,.0005,.016),(.06,-.0005,.016),(.058,0,.026)]],'fish',sharp=0)); return join(L_)
basket(2.75,-.22,DZ+.09,.24,.24); basket(2.90,.36,DZ+.09,.19,.20); F=[]
for (x,y,r),n in(((2.75,-.22,.19),17),((2.90,.36,.14),9)):
    for i in range(n): a=R.uniform(0,6.28); q=r*R.random()**.5*.72; F.append(Matrix.Translation((x+q*cos(a),y+q*sin(a),DZ+.09+.19+.10*R.random()*(1-q/r)))@Matrix.Rotation(R.uniform(0,6.28),4,'Z')@Matrix.Rotation(R.uniform(-.4,.4),4,'Y')@Matrix.Rotation(R.choice((-1,1))*R.uniform(1.1,1.6),4,'X'))
again(fish(),F)
def cushion(u,v): a=2*pi*u; b=pi*(v-.5); e=lambda t,k:abs(t)**k*(1 if t>=0 else -1); return Vector((-3.32+.17*e(cos(a),.5)*e(cos(b),.6),.0+.27*e(sin(a),.5)*e(cos(b),.6),DZ+.095+.065*e(sin(b),.8)))
cloth(cushion,48,20,0,'redwool',.8); save('boat')
