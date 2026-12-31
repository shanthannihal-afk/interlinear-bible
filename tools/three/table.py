# The table for the bread of the Presence, Exodus 25:23-30: 2 x 1 x 1.5 cubits; the bread, Leviticus 24:5-9.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); W,D,H=2*CUBIT,CUBIT,1.5*CUBIT; LX,LY=W/2-.040,D/2-.040; B=HAND; ZT=H-.026
LEG=[(.021,0),(.021,.030),(.0145,.036),(.0145,.044),(.019,.052),(.0215,.075),(.0195,.105),(.0150,.150),(.0135,.20),(.0140,.28),(.0165,.36),(.0195,.40),(.0215,.415),(.0215,.424),(.0165,.430),(.0165,.436),(.022,.442),(.022,.448)]
def table(g):          # the wood, and the gold a little larger round it
    top=box(W+2*g,D+2*g,.026+2*g,(0,0,ZT-g),.0015+g)
    for x in(-1,1):
        for y in(-1,1):
            lathe([(0,0)]+[(r+g,h) for r,h in LEG]+[(0,.448)],36,(x*LX,y*LY,0),n=0); box(.046+2*g,.046+2*g,ZT-.448,(x*LX,y*LY,.448),.0015+g)
    for y in(-1,1): box(2*LX-.046,.018+2*g,B+2*g,(0,y*(LY+.006),ZT-B-.002-g),.0012)
    for x in(-1,1): box(.018+2*g,2*LY-.046,B+2*g,(x*(LX+.006),0,ZT-B-.002-g),.0012)
put(step=0,mat='wood',alone=True); table(0)
put(step=1,mat='gold',alone=False); table(.0022)
put(step=2)            # the moulding round the top, and the border a hand wide with its own moulding
zer(W+.004,D+.004,H+.003,.62)
for off in(.012,.030): tube(path_round(W-2*off,D-2*off,H+.0026,.003,120),.0017,6,closed=True)
for y in(-1,1): panel(2*LX-.050,B-.004,Matrix.Translation((0,y*(LY+.0175),ZT-B/2-.002))@Matrix.Rotation(0 if y<0 else pi,4,'Z')@Matrix.Rotation(pi/2,4,'X'),.012,.0045,.006)
for x in(-1,1): panel(2*LY-.050,B-.004,Matrix.Translation((x*(LX+.0175),0,ZT-B/2-.002))@Matrix.Rotation(x*pi/2,4,'Z')@Matrix.Rotation(pi/2,4,'X'),.012,.0045,.006)
def rosette():
    L=[lathe([(0,.0046),(.0036,.0040),(.0050,.0015),(.0052,0)],16,n=2)]
    for i in range(8):
        bm=bmesh.new(); bmesh.ops.create_uvsphere(bm,u_segments=10,v_segments=6,radius=1); q=mesh('p',bm,sharp=0); q.data.transform(Matrix.Rotation(i*pi/4,4,'Z')@Matrix.Translation((.0112,0,.0006))@Matrix.Diagonal((.0066,.0036,.0030,1))); L.append(q)
    return join(L)
S=[Matrix.Translation((x,s*(LY+.0172),ZT-B/2-.002))@Matrix.Rotation(-s*pi/2,4,'X') for s in(-1,1) for x in[-.30+.60*i/8 for i in range(9)]]+[Matrix.Translation((s*(LX+.0172),y,ZT-B/2-.002))@Matrix.Rotation(s*pi/2,4,'Y') for s in(-1,1) for y in(-.075,0,.075)]
again(rosette(),S)
for x in(-1,1):        # a rail between the feet
    for y in(-1,1): lathe([(0,-.004),(.026,-.004),(.026,.004),(0,.004)],30,(x*LX,y*LY,.0),n=0)
put(step=3)
for y in(-1,1):
    for x in(-1,1): c=ring((x*LX,y*(LY+.0252),ZT-B-.030),(0,y,0),.024,.0055)
    pole((0,c.y,c.z),1.72,k=.80)
put(step=4)            # plates, dishes for the incense, flagons and bowls
def flagon(at,k=1):
    o=lathe([(0,0),(.022,0),(.023,.003),(.013,.008),(.011,.013),(.026,.030),(.034,.055),(.030,.082),(.017,.104),(.0105,.118),(.0095,.140),(.014,.150),(.0165,.153),(.013,.154),(.008,.148),(.0,.140)],40); q=tube(catmull([(.012,0,.140),(.034,0,.142),(.045,0,.112),(.036,0,.072)],8),.0030,8); s=tube(catmull([(-.029,0,.075),(-.044,0,.098),(-.050,0,.130),(-.060,0,.142)],8),lambda t:.0060-.0030*t,10); o=join([o,q,s]); o.data.transform(Matrix.Translation(at)@Matrix.Scale(k,4)); return o
flagon((-.365,.135,H+.0022),1.15); flagon((.365,.140,H+.0022),1.0).data.transform(Matrix.Identity(4))
bowl=lambda at,r,h:lathe([(0,.0),(r*.42,.0),(r*.44,.003),(r*.62,h*.22),(r*.88,h*.62),(r,h),(r*.985,h+.0012),(r*.94,h*.96),(r*.80,h*.60),(r*.55,h*.26),(r*.3,h*.16),(0,h*.14)],56,at,n=3)
bowl((-.375,-.02,H+.0022),.044,.030); bowl((.375,.005,H+.0022),.044,.030); bowl((-.372,-.135,H+.0022),.034,.022); bowl((.372,-.130,H+.0022),.034,.022)
for x in(-.155,.155): lathe([(0,0),(.128,0),(.136,.003),(.146,.010),(.149,.0125),(.147,.0135),(.136,.008),(.126,.005),(0,.0045)],80,(x,-.01,H+.0022),n=3)
put(step=5)            # twelve loaves in two rows of six, with frankincense
random.seed(3)
def loaf(at,k,turn):
    bm=bmesh.new(); bmesh.ops.create_uvsphere(bm,u_segments=56,v_segments=22,radius=1); o=mesh('loaf',bm,'flour',sharp=0)
    for v in o.data.vertices:
        a=math.atan2(v.co.y,v.co.x); z=v.co.z; e=1-abs(z)**2.6 if abs(z)<1 else 0; r=(v.co.x**2+v.co.y**2)**.5; q=r**.62 if r else 0; f=.118*(1+.012*sin(3*a+turn)+.010*sin(7*a+2*turn)); v.co=Vector((q*f*cos(a),q*f*sin(a),.0185*z*(1-.10*q**4)+(.0016*sin(9*q*3+a) if z>0 else 0)))
        if z>0:
            for i in range(6):
                d=Vector((cos(i*pi/3+turn),sin(i*pi/3+turn))); m=min((v.co.xy-d*.055).length,(v.co.xy-d*.092).length); v.co.z-=.004*math.exp(-(m/.007)**2)
    o.data.transform(Matrix.Translation(at)@Matrix.Rotation(turn,4,'Z')@Matrix.Scale(k,4)); return o
for x in(-.155,.155):
    for i in range(6): loaf((x+random.uniform(-.004,.004),-.01+random.uniform(-.004,.004),H+.0022+.0045+.0175+i*.0338),random.uniform(.97,1.02),random.uniform(0,6))
    z=H+.0067+6*.0338+.0008; bowl((x,-.01,z),.036,.024); grains=[]
    for i in range(60):
        a,r=random.uniform(0,2*pi),.029*random.random()**.5; bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=1,radius=random.uniform(.0028,.0046)); q=mesh('g',bm,'linen',sharp=0); q.data.transform(Matrix.Translation((x+r*cos(a),-.01+r*sin(a),z+.019+.007*(1-(r/.029)**2)+random.uniform(0,.002)))); grains.append(q)
    join(grains)['mat']='incense'
save('table')
