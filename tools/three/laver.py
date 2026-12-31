# The bronze basin for washing, Exodus 30:17-21 and 38:8: made from mirrors. The Bible does not give its size; 1.1 m high here.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); put(step=0,mat='bronze')
def mirror(at,a,k=1):                   # hand mirrors of polished bronze, as found in Egypt
    d=lathe([(0,-.0035),(.066,-.0035),(.0685,-.002),(.0685,.002),(.066,.0035),(.062,.0030),(0,.0030)],80,mat='mirror',n=0,size=(1.0,.90,1)); d.data.transform(Matrix.Translation((0,.085,0))); L=[d]
    P=[(0,-.115,0),(0,-.06,0),(0,.0,0),(0,.026,0)]; L.append(tube(P,lambda t:.0085+.0035*sin(pi*t*1.0)*(1 if t<.8 else .5),16)); L.append(lathe([(0,-.012),(.011,-.009),(.014,0),(.011,.009),(0,.012)],20,(0,-.120,0),n=3))
    for s in(1,-1): L.append(tube(catmull([(0,.014,0),(s*.018,.012,0),(s*.034,.022,0),(s*.036,.036,0),(s*.026,.036,0)],6),lambda t:.0065-.0035*t,10,flat=.7))
    for o in L: o.data.transform(Matrix.Translation(at)@Matrix.Rotation(a,4,'Z')@Matrix.Scale(k,4))
    return L
mirror((.60,-.34,.005),.5,1.25); mirror((.79,-.10,.005),-.25,1.12); mirror((.52,-.58,.0055),1.35,1.0)
put(step=1,rise=True)                   # the stand
lathe([(0,0),(.330,0),(.338,.006),(.338,.026),(.330,.034),(.316,.038),(.306,.050),(.290,.075),(.270,.086),(.262,.090),(.258,.100),(.225,.135),(.170,.175),(.120,.220),(.092,.270),(.080,.330),(.078,.380),(.084,.400),(.098,.412),(.104,.424),(.098,.436),(.086,.446),(.080,.460),(.080,.500),(.090,.560),(.112,.610),(.150,.650),(.165,.662),(0,.662)],128,n=3)
tube([(.312*cos(2*pi*i/220),.312*sin(2*pi*i/220),.0415) for i in range(220)],.0045,8,closed=True)
rope([Vector((.106*cos(2*pi*i/120),.106*sin(2*pi*i/120),.424)) for i in range(120)],.009,20,closed=True,seg=7)
def leaf(w,rows,mid=.004):
    bm=bmesh.new(); G=[]; n=len(rows)-1; F=frames([Vector((0,-r,z)) for r,z in rows],up=(0,-1,.3))
    for i,(r,z) in enumerate(rows):
        t=i/n; q=w*(sin(pi*min(.985,.10+t*.89))**.62)
        for_=[(u,q*u) for u in(-1,-.7,-.35,-.06,0,.06,.35,.7,1)]; s,up=F[i]; G.append([bm.verts.new((x,-(r+.0)+up.y*(mid*(1-u*u)+(.0022 if u==0 else 0)),z+up.z*(mid*(1-u*u)+(.0022 if u==0 else 0)))) for u,x in for_])
    for a,b in zip(G,G[1:]):
        for j in range(8): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
    return mesh('leaf',bm,sharp=0)
def ring_of(o,n,off=0): return again(o,[Matrix.Rotation(2*pi*(i+off)/n,4,'Z') for i in range(n)])
ring_of(leaf(.040,[(.262-.0+.002,.094),(.236,.130),(.204,.156),(.168,.181),(.136,.210),(.114,.243),(.100,.280)]),18)
ring_of(leaf(.026,[(.081,.462),(.083,.505),(.093,.560),(.116,.612),(.146,.643),(.172,.660),(.190,.664)]),12); ring_of(leaf(.020,[(.082,.470),(.0835,.52),(.095,.572),(.118,.617),(.140,.640)]),12,.5)
put(step=2)                             # the basin
B=.655; R=.52
prof=[(0,B),(.10,B),(.17,B+.008),(.30,B+.050),(.40,B+.115),(.465,B+.195),(.490,B+.270),(.486,B+.330),(.478,B+.360),(.480,B+.375),(.505,B+.392),(.530,B+.402),(.535,B+.412),(.528,B+.420),(.505,B+.414),(.470,B+.398),(.462,B+.372),(.468,B+.330),(.472,B+.270),(.446,B+.200),(.385,B+.125),(.29,B+.066),(.16,B+.024),(0,B+.018)]
lathe(prof,160,n=4); ring_of(leaf(.052,[(.115,B+.001),(.18,B+.008),(.255,B+.030),(.320,B+.060),(.372,B+.095),(.410,B+.132),(.436,B+.168)]),24); ring_of(leaf(.044,[(.30,B+.050),(.355,B+.083),(.400,B+.120),(.434,B+.158),(.458,B+.198),(.472,B+.232)],.003),24,.5)
rope([Vector((.4945*cos(2*pi*i/480),.4945*sin(2*pi*i/480),B+.292)) for i in range(480)],.0075,90,closed=True,seg=6)
tube([(.4925*cos(2*pi*i/240),.4925*sin(2*pi*i/240),B+.318) for i in range(240)],.0036,6,closed=True)
for i in range(4):                      # four handles
    a=pi/4+i*pi/2; M=Matrix.Rotation(a,4,'Z'); P=[(.482,-.075,B+.268),(.525,-.070,B+.262),(.552,-.040,B+.258),(.560,0,B+.257),(.552,.040,B+.258),(.525,.070,B+.262),(.482,.075,B+.268)]; o=tube(catmull(P,7),lambda t:.0125+.004*sin(pi*t),16); o.data.transform(M)
    for y in(-.075,.075): o=lathe([(0,0),(.028,0),(.029,.004),(.022,.009),(.014,.012),(0,.013)],28,n=3); o.data.transform(M@Matrix.Translation((.484,y,B+.268))@Matrix.Rotation(pi/2,4,'Y'))
put(step=3); w=lathe([(0,B+.345),(.30,B+.345),(.4665,B+.345)],96,mat='water',n=0,sharp=0); w['bake']='open'
save('laver')
