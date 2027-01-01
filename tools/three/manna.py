"""What was kept before the LORD: the gold jar with an omer of manna (Exodus 16:31-34, Hebrews 9:4), Aaron's staff with buds, blossoms and
almonds (Numbers 17:1-10), and the tablets (tablets.py, unchanged). An omer is a tenth of an ephah (Exodus 16:36), about 2.2 litres."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(16); R=random.Random(16)
# ---- 0: the jar of gold
put(step=0,mat='gold',rise=False); t=.0016
OUT=[(0,0),(.036,0),(.040,.003),(.037,.010),(.034,.014),(.046,.028),(.066,.055),(.079,.090),(.083,.122),(.077,.156),(.060,.182),(.043,.196),(.037,.208),(.036,.222),(.041,.236),(.046,.240),(.0455,.243)]
INN=[(.042,.2405),(.0345,.222),(.0355,.208),(.0415,.1945),(.0585,.1805),(.0752,.1555),(.0812,.122),(.0772,.090),(.0642,.056),(.044,.030),(0,.022)]
jar=lathe(OUT,96,mat='gold',n=5,sharp=50); lathe([INN[0]]+INN,72,mat='gold',n=4,sharp=50)
def body(a,z,out=0):
    P=catmull([(r,h,0) for r,h in OUT],8); j=min(range(len(P)-1),key=lambda i:abs(P[i].y-z) if P[i].x>.03 else 9); return Vector(((P[j].x+out)*cos(a),(P[j].x+out)*sin(a),z))
for z,w in((.1935,.0018),(.160,.0014),(.1665,.0009),(.086,.0014),(.0795,.0009)): tube([body(2*pi*i/96,z,.0004) for i in range(96)],w,7,'gold',closed=True)
n=16                                                                                # a row of almond buds worked into the gold
for i in range(n):
    a=2*pi*i/n; c=body(a,.123,0); q=lathe([(0,-.021),(.0075,-.011),(.0105,-.001),(.0085,.009),(.0035,.018),(0,.023)],14,mat='gold',n=3,sharp=0); q.data.transform(Matrix.Translation(c)@Matrix.Rotation(a+pi/2,4,'Z')@Matrix.Diagonal((1,.34,1,1)))
    for s in(1,-1): tube([body(a+s*x*.155,.123+y,.0008) for x,y in((0,-.026),(.5,-.020),(.92,-.002),(.9,.012),(.55,.022))],lambda k:.0011*(1-.5*k),6,'gold')
for s in(1,-1):                                                                     # two handles, like stems
    P=catmull([(s*.041,0,.218),(s*.062,0,.224),(s*.082,0,.208),(s*.088,0,.184),(s*.078,0,.164)],9); tube(P,lambda k:.0042-.0012*sin(pi*k),12,'gold'); q=lathe([(0,0),(.009,0),(.008,.002),(0,.0035)],20,mat='gold',n=2); q.data.transform(stand(P[-1]-Vector((s*.0045,0,0)),(s,0,.25)))
put(step=1)                                                                         # the manna, white like coriander seed
V=[]; zt=.2145
for k in range(430):
    r=.0335*sqrt(R.random()); a=R.uniform(0,2*pi); V.append(Matrix.Translation((r*cos(a),r*sin(a),zt+.010*(1-(r/.034)**2)+R.uniform(-.0022,.0012)))@Matrix.Rotation(R.uniform(0,6),4,(R.random(),R.random(),R.random()+.1))@Matrix.Scale(R.uniform(.85,1.15),4))
seed=lathe([(0,-.0021),(.0013,-.0017),(.0021,0),(.0013,.0017),(0,.0021)],10,mat='chalk',n=2,sharp=0)
def spill(x,y,z): return Matrix.Translation((x,y,z))@Matrix.Rotation(R.uniform(0,6),4,'Z')
again(seed,V+[spill(.105+.028*R.gauss(0,1)*.6,-.085+.022*R.gauss(0,1)*.6,.0021) for _ in range(46)]); lathe([(0,zt+.0075),(.018,zt+.0055),(.0335,zt-.002)],36,mat='chalk',n=3,sharp=0)
put(step=1,mat='gold'); LID=(.155,.030,0)                                           # its lid lies beside it
lathe([(0,.0185),(.012,.0180),(.030,.0140),(.044,.0065),(.0475,.002),(.0475,0),(.0440,.0005),(.030,.010),(0,.0145)],72,LID,'gold',n=3,sharp=50); lathe([(0,.0175),(.006,.0180),(.0045,.0225),(.0085,.0290),(.0088,.0335),(.0050,.0405),(0,.0430)],32,LID,'gold',n=3)
# ---- 2: the staff of Aaron: an almond branch, dry below, in leaf, flower and fruit above
put(step=2,mat='bark',rise=False); A=Vector((-.62,-.145,.0165)); B=Vector((.60,-.225,.0165)); SP=[A.lerp(B,i/40)+Vector((0,.010*sin(i*.33)+.004*sin(i*.9),.0035*(1+sin(i*.5)))) for i in range(41)]
tube(SP,lambda k:.0150-.0035*k+.0011*sin(k*37)+.0009*sin(k*83),14,'bark',grainy=True)
def at(k): x=k*40; i=min(39,int(x)); return SP[i].lerp(SP[i+1],x-i)
for k,a in((.16,.4),(.29,2.4),(.41,1.1),(.52,2.9)):                                  # knots where twigs were cut off
    p=at(k); q=lathe([(0,0),(.0085,0),(.0075,.005),(.0050,.007),(0,.006)],14,mat='bark',n=2); d=Vector((.25,cos(a),sin(a))); q.data.transform(stand(p+d.normalized()*.0095,d))
def leaf(p,d,l,turn):
    w=l*.20; o=cloth(lambda u,v:Vector(((v-.5)*2*w*sin(pi*min(1,u*.94+.06))**.8,(-.10*l*sin(pi*u)+abs(v-.5)*.30*w*2),l*u)),9,4,.0005,'leaf'); o.data.transform(stand(p,d,turn)); return o
def blossom(p,d,k=1):
    L=[]
    for j in range(5):
        def pet(u,v,a=2*pi*j/5): w=.0068*sin(pi*(.10+.84*u))**.7*(1-.18*max(0,u-.8)/.2*(1-abs(2*v-1))); r=.0020+.0150*u; return Vector((cos(a)*r-sin(a)*(v-.5)*2*w,sin(a)*r+cos(a)*(v-.5)*2*w,.0030+.0050*u**1.6+.0012*abs(2*v-1)))
        L.append(cloth(pet,7,4,.0003,'petal'))
    for j in range(11): a=2*pi*j/11; L.append(tube([(0,0,.002),(.0030*cos(a),.0030*sin(a),.0085),(.0048*cos(a),.0048*sin(a),.0118)],.00022,4,'petal')); L.append(lathe([(0,-.0005),(.0006,0),(0,.0006)],6,(.0048*cos(a),.0048*sin(a),.0120),'ember' if False else 'wax',n=0))
    L.append(lathe([(0,-.004),(.0026,-.003),(.0032,0),(.0022,.0032),(0,.0034)],12,mat='redskin',n=2))
    for o in L: o.data.transform(stand(p,d,R.uniform(0,6),k))
    return L
def bud(p,d,k=1): a=lathe([(0,0),(.0032,.002),(.0046,.0065),(.0040,.0110),(.0014,.0150),(0,.0158)],14,mat='petal',n=3,sharp=0); b=lathe([(0,-.001),(.0030,.0005),(.0045,.0040),(.0047,.0062),(.0038,.0066)],12,mat='redskin',n=2); [o.data.transform(stand(p,d,0,k)) for o in(a,b)]
def almond(p,d,k=1):                                                                # in its green, downy husk, split on one side to show the shell
    o=lathe([(0,0),(.0070,.0035),(.0118,.0120),(.0125,.0200),(.0092,.0300),(.0035,.0370),(0,.0385)],24,mat='leaf',n=4,sharp=0); o.data.transform(Matrix.Diagonal((1,.72,1,1))); q=lathe([(0,.006),(.0055,.010),(.0082,.018),(.0064,.027),(0,.0345)],18,mat='wood',n=3,sharp=0); q.data.transform(Matrix.Translation((0,-.0032,0))@Matrix.Diagonal((.62,.78,1,1)))
    r=tube([(.0009*sin(i),-.0094*sin(pi*(.10+.78*i/10))**.8,.003+.031*i/10) for i in range(11)],.0007,5,'bark')
    for x in(o,q,r): x.data.transform(stand(p,d,R.uniform(-.6,.6),k))
def twig(k,d,l,kind):
    p=at(k); d=Vector(d).normalized(); P=[p+d*l*t+Vector((0,0,.18*l*t*t)) for t in[i/8 for i in range(9)]]; tube(P,lambda q:.0032*(1-.55*q),8,'bark'); e=P[-1]; dd=(P[-1]-P[-2]).normalized()
    for i in range(2,8): s=Vector((R.uniform(-1,1),R.uniform(-1,1),R.uniform(.1,1))).normalized(); (leaf(P[i],dd*.45+s,R.uniform(.030,.052),R.uniform(0,6)) if kind!='flower' and R.random()<.85 else blossom(P[i]+s*.004,dd*.3+s,R.uniform(.9,1.15)) if kind=='flower' and i%2 else bud(P[i]+s*.003,dd*.5+s,R.uniform(.8,1.1)))
    if kind=='fruit': almond(e,dd+Vector((0,0,-.2)),1.1); almond(P[5],Vector((d.x*.3,-.9*d.y if d.y else .6,.45)),1.0)
    elif kind=='flower': blossom(e,dd,1.2)
    else: bud(e,dd,1.1); leaf(e,dd+Vector((.3,0,.2)),.04,1)
for k,d,l,kind in((.60,(.55,-.75,.35),.075,'leaf'),(.66,(.45,.70,.55),.085,'flower'),(.72,(.60,-.60,.62),.090,'flower'),(.77,(.50,.55,.75),.080,'fruit'),(.83,(.65,-.72,.40),.085,'fruit'),(.88,(.55,.72,.50),.080,'flower'),(.93,(.75,-.45,.55),.070,'leaf'),(.97,(.80,.40,.60),.075,'flower'),(.995,(1,-.05,.35),.060,'fruit')): twig(k,d,l,kind)
# ---- 3: the tablets of the covenant, as on their own page
put(step=3); M=Matrix.Translation((0,.235,0))
for o in bring('tablets',M,10**7,step=3,part='',rise=False,alone=False): pass
save('manna')
