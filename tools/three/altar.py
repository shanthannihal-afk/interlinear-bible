# The bronze altar for burnt offerings, Exodus 27:1-8 and 38:1-7: 5 x 5 x 3 cubits, hollow, of boards.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); W=5*CUBIT; H=3*CUBIT; T=.07; HW=.20; HN=.26; random.seed(11); MID=.66
put(step=0,mat='wood',alone=True)       # the boards, hollow within
n=6
for i in range(n):
    h=H/n
    for s in(-1,1): box(W-.006,T,h-.003,(0,s*(W/2-T/2-.003),i*h),.004); box(T,W-2*T-.010,h-.003,(s*(W/2-T/2-.003),0,i*h),.004)
for x in(-1,1):
    for y in(-1,1):
        box(.10,.10,H-.01,(x*(W/2-T-.052),y*(W/2-T-.052),0),.005); horn((x*(W/2-HW/2-.004),y*(W/2-HW/2-.004),H-.002),x,y,HW-.012,HN-.012,.20)
put(step=1,mat='bronze',alone=False)    # overlaid with bronze, the horns of one piece with it
tray(W,W,0,H,bottom=False); q=tray(W-2*T-.012,W-2*T-.012,.02,H,bottom=False); q['bake']='open'
bm=bmesh.new(); a=W/2; b=W/2-T-.006; A=[bm.verts.new((x*a,y*a,H)) for x,y in((1,1),(-1,1),(-1,-1),(1,-1))]; B=[bm.verts.new((x*b,y*b,H)) for x,y in((1,1),(-1,1),(-1,-1),(1,-1))]
for i in range(4): bm.faces.new((A[i],A[(i+1)%4],B[(i+1)%4],B[i]))
mesh('rim',bm,smooth=False)
for x in(-1,1):
    for y in(-1,1): horn((x*(W/2-HW/2),y*(W/2-HW/2),H-.001),x,y,HW+.004,HN,.20)
rivet=lathe([(0,.010),(.006,.0092),(.0105,.006),(.0125,.0008),(.013,0)],16,n=2)
def on(i,x,z,out=0): return Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((x,-W/2-out,z))@Matrix.Rotation(pi/2,4,'X')
for i in range(4):                      # sheets of bronze nailed edge over edge
    for k in range(5): box(.052,.006,H-MID-.075,(0,0,0),.002).data.transform(Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation(((k-2)*(W-.06)/4,-W/2-.003,MID+.066)))
    box(W+.012,.007,.055,(0,0,0),.002).data.transform(Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((0,-W/2-.0035,H-.055)))
again(rivet,[on(i,(k-2)*(W-.06)/4,MID+.10+j*.092,.006) for i in range(4) for k in range(5) for j in range(6)]+[on(i,-W/2+.05+j*(W-.1)/22,H-.028,.007) for i in range(4) for j in range(23)])
put(step=2)                             # the ledge half way up, and the grating of network under it
moulding(MID,[(0,-.012),(.110,-.012),(.122,-.008),(.126,0),(.126,.018),(.120,.026),(.110,.030),(.070,.034),(.030,.050),(.016,.062),(.004,.066),(0,.066)],W,W)
OUT=.085; Q=W/2+OUT; bars=round(2*Q/.088); zs=[.045+i*.0825 for i in range(8)]
v=tube([(0,0,.02),(0,.004,.2),(0,0,.35),(0,.004,.5),(0,0,MID-.012)],.0078,10); again(v,[Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((-Q+2*Q*k/bars,-Q,0)) for i in range(4) for k in range(bars)])
h=tube([(-Q,0,0),(0,0,0),(Q,0,0)],.0078,10); again(h,[Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((0,-Q-.008*(1 if j%2 else -1),z)) for i in range(4) for j,z in enumerate(zs)])
kn=lathe([(0,.0125),(.007,.0105),(.011,.005),(.0118,0),(.011,-.005),(.007,-.0105),(0,-.0125)],12,n=2); again(kn,[Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((-Q+2*Q*k/bars,-Q-.004,z)) for i in range(4) for k in range(bars) for z in zs])
for i in range(4): box(2*Q+.03,.03,.022,(0,0,0),.004).data.transform(Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((0,-Q,.002)))
put(step=3)                             # four rings at its corners, and poles of acacia overlaid with bronze
for y in(-1,1):
    for x in(-1,1): c=ring((x*(Q-.12),y*(Q+.012),.47),(0,y,0),.062,.0135)
    pole((0,c.y,c.z),3.9,k=2.0)
put(step=4)                             # pots for the ashes, shovels, basins, forks and firepans
def pot(at,k=1):
    o=lathe([(0,0),(.09,0),(.12,.012),(.165,.075),(.178,.14),(.165,.20),(.150,.225),(.152,.238),(.168,.248),(.166,.253),(.146,.246),(.140,.225),(.155,.195),(.168,.14),(.150,.07),(.10,.018),(0,.012)],64,n=3); L=[o]
    for s in(1,-1): L.append(tube(catmull([(s*.160,-.035,.205),(s*.200,-.03,.222),(s*.213,0,.226),(s*.200,.03,.222),(s*.160,.035,.205)],6),.0072,10))
    o=join(L); o.data.transform(Matrix.Translation(at)@Matrix.Scale(k,4)); return o
def handle(L0,r=.011): return tube([(0,0,0),(0,L0*.5,.006),(0,L0,0)],lambda t:r*(1-.15*sin(pi*t)),12)
def shovel(at,a):
    b=tray(.20,.24,0,.035,bottom=True); b.data.transform(Matrix.Translation((0,-.12,0))); apply(b,'SOLIDIFY',thickness=.004); h=handle(.80); h.data.transform(Matrix.Translation((0,0,.022))); e=lathe([(0,0),(.016,.004),(.019,.014),(.012,.026),(0,.03)],20,n=3); e.data.transform(Matrix.Translation((0,.80,.022))@Matrix.Rotation(-pi/2,4,'X')); o=join([b,h,e]); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(a,4,'Z')); return o
def fork(at,a):
    L=[handle(.95,.010)]
    for x in(-.045,0,.045): L.append(tube(catmull([(0,.0,0),(x*.8,-.045,0),(x,-.10,.0),(x,-.20,.010),(x,-.25,.0)],6),lambda t:.0075*(1-.75*max(0,t-.6)/.4),10))
    L.append(lathe([(0,-.02),(.014,-.016),(.016,0),(.014,.016),(0,.02)],20,n=3)); L[-1].data.transform(Matrix.Translation((0,.95,0))); o=join(L); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(a,4,'Z')); return o
X0=W/2+.75
pot((X0-.05,-.55,0)); pot((X0+.38,-.32,0),.8)
bowl=lathe([(0,0),(.05,0),(.055,.004),(.10,.03),(.135,.075),(.140,.095),(.136,.096),(.128,.074),(.095,.034),(.05,.012),(0,.010)],64,n=3); again(bowl,[Matrix.Translation((X0-.05,.10,0)),Matrix.Translation((X0+.28,.12,0)),Matrix.Translation((X0+.12,.40,0))])
shovel((X0+.05,-1.35,.004),.25); fork((X0+.42,-1.32,.012),.12)
pan=lathe([(0,0),(.10,0),(.115,.006),(.135,.03),(.138,.045),(.134,.046),(.120,.022),(.10,.010),(0,.008)],64,n=3); h=handle(.42,.009); h.data.transform(Matrix.Translation((0,.12,.030))); pan=join([pan,h]); pan.data.transform(Matrix.Translation((X0+.02,.78,0))@Matrix.Rotation(-.5,4,'Z'))
put(step=5,rise=True)                   # filled with earth (Exodus 20:24), and the fire on it
bm=bmesh.new(); N=26; w=W/2-T-.008; V=[[bm.verts.new((-w+2*w*i/N,-w+2*w*j/N,H-.26+.05*cos(pi*(i/N-.5))*cos(pi*(j/N-.5))+random.uniform(-.008,.008))) for i in range(N+1)] for j in range(N+1)]
for a,b in zip(V,V[1:]):
    for i in range(N): bm.faces.new((a[i],a[i+1],b[i+1],b[i]))
o=mesh('earth',bm,'earth',sharp=0); o['bake']='open'; put(rise=False)
def log(a,b,r,mat='bark'):
    a,b=Vector(a),Vector(b); P=[a.lerp(b,i/16)+Vector((0,0,.006*sin(i*1.1+r*900))) for i in range(17)]; o=tube(P,lambda t:r*(1+.05*sin(t*23+r*500)),14,mat,grainy=True); o['bake']='open'; return o
z=H-.20
for lay in range(4):
    for i in range(6):
        u=-.55+i*.22+random.uniform(-.03,.03); L0=.72+random.uniform(-.05,.08); r=random.uniform(.042,.060); a,b=((-L0,u,z),(L0,u,z)) if lay%2 else((u,-L0,z),(u,L0,z)); log(a,b,r)
    z+=.098
for i in range(90):
    a,r=random.uniform(0,2*pi),.62*random.random()**.5; bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=1,radius=1); q=mesh('coal',bm,'ember' if random.random()<.6 else 'charcoal',smooth=False); q['bake']='open'; q.data.transform(Matrix.Translation((r*cos(a),r*sin(a),H-.20+random.uniform(0,.05)))@Matrix.Rotation(random.uniform(0,6),4,(random.random(),1,1))@Matrix.Diagonal((.045,.035,.03,1)))
for i in range(46):
    a,r=random.uniform(0,2*pi),.60*random.random()**.6; hh=random.uniform(.26,.74)*(1.18-r); f=flame((r*cos(a),r*sin(a),z-.24+random.uniform(-.05,.06)),hh,hh*random.uniform(.13,.19),(-.25*r*cos(a)+random.uniform(-.05,.05),-.25*r*sin(a)+random.uniform(-.05,.05)),'fire' if i%3 else 'fire2',.085,random.uniform(0,6.28),.6); f['bake']='open'
save('altar')
