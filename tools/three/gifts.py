"""The gifts of the Magi, Matthew 2:11: they opened their treasures and presented gold, frankincense and myrrh. The word for treasures, thesauros, is a
box or store for what is precious. Frankincense and myrrh are resins: drops that harden on the bark of trees in Arabia and the Horn of Africa."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(2); R=random.Random(211)
# ---- 0: gold, in a box of cedar with bands of bronze
put(step=0,mat='cedar',rise=True); W,D,H,T=.26,.17,.105,.012; C=Vector((-.255,.02,0)); L=[]
L.append(box(W,D,T,(0,0,.012),.002,2,'cedar'))
for s in(1,-1):
    L.append(box(W,T,H,(0,s*(D/2-T/2),.012),.0025,2,'cedar')); q=box(D-2*T,T,H,(0,0,0),.0025,2,'cedar'); q.data.transform(Matrix.Translation((s*(W/2-T/2),0,.012))@Matrix.Rotation(pi/2,4,'Z')); L.append(q)
for sx in(1,-1):
    for sy in(1,-1): L.append(lathe([(0,0),(.011,0),(.014,.006),(.012,.013)],16,(sx*(W/2-.016),sy*(D/2-.016),0),'bronze',n=2))
    x=sx*.078; P=[(x,-D/2-.001,.012),(x,-D/2-.001,.012+H)]; L.append(bar([Vector((x,-D/2-.0012,.014)),Vector((x,-D/2-.0012,.012+H))],.020,.0030,'bronze',up=(0,1,0))); L.append(bar([Vector((x,D/2+.0012,.014)),Vector((x,D/2+.0012,.012+H))],.020,.0030,'bronze',up=(0,1,0)))
    for z in(.030,.064,.098): q=lathe([(0,0),(.0042,0),(.0034,.0020),(0,.0028)],12,mat='bronze',n=2); q.data.transform(stand((x,-D/2-.0026,z),(0,-1,0))); L.append(q)
def lidp(u,v):                                                                      # the lid, rounded, thrown open on its hinges
    a=-pi/2+pi*v; return Vector(((u-.5)*(W+.006),(D/2+.002)*sin(a),.030*cos(a)))
LM=Matrix.Translation((0,D/2+.002,.012+H+.003))@Matrix.Rotation(radians(-108),4,'X')@Matrix.Translation((0,-D/2-.002,0)); q=cloth(lidp,24,24,.009,'cedar'); creases(q,30); q.data.attributes.remove(q.data.attributes['grain']); L2=[q]
for s in(1,-1):
    P=[Vector((s*(W/2-.004),(D/2-.004)*sin(-pi/2+pi*i/20),.026*cos(-pi/2+pi*i/20))) for i in range(21)]; bm=bmesh.new(); vs=[bm.verts.new(p) for p in P]; bm.faces.new(vs); o=mesh('side',bm,'cedar',smooth=False); apply(o,'SOLIDIFY',thickness=.009); L2.append(o)
    x=s*.078; L2.append(bar([lidp(.5+x/(W+.006),i/16)*1.0+Vector((0,0,.0055)) for i in range(17)],.020,.0026,'bronze',up=(0,0,1)))
for o in L2: o.data.transform(LM)
for o in L+L2: o.data.transform(Matrix.Translation(C)@Matrix.Rotation(radians(14),4,'Z'))
put(mat='gold'); ROT=Matrix.Translation(C)@Matrix.Rotation(radians(14),4,'Z')       # gold as it was traded: small bars, rings, grains, and coins
def ht(x,y): return .012+.062+.032*(1-(x/.14)**2)*(1-(y/.09)**2)
cloth(lambda u,v:ROT@Vector(((u-.5)*(W-2*T),(v-.5)*(D-2*T),ht((u-.5)*.23,(v-.5)*.14)-.004)),24,16,0,'gold')
def inb(k=.006): x,y=R.uniform(-.105,.105),R.uniform(-.062,.062); return ROT@Matrix.Translation((x,y,ht(x,y)+R.uniform(0,k)))@Matrix.Rotation(R.uniform(0,6.3),4,'Z')@Matrix.Rotation(R.uniform(-.55,.55),4,'X')@Matrix.Rotation(R.uniform(-.4,.4),4,'Y')
coin=lathe([(0,.0004),(.0068,.0004),(.0075,.0009),(.0080,.0002),(.0082,-.0006),(.0080,-.0012),(0,-.0012)],26,mat='gold',n=0,sharp=50); again(coin,[inb() for _ in range(90)])
b_=box(.030,.010,.006,(0,0,0),.0018,2,'gold'); again(b_,[inb() for _ in range(26)])
r_=tube([(.0095*cos(t),.0095*sin(t),0) for t in[2*pi*i/22 for i in range(22)]],.0018,7,'gold',closed=True); again(r_,[inb(.010) for _ in range(22)])
g_=rock((0,0,0),.007,5,'gold',.2,.8,2); again(g_,[inb() for _ in range(40)])
# ---- 1: frankincense, in a jar of alabaster
put(step=1,mat='alabaster',rise=True); A=Vector((.035,-.055,0))
lathe([(0,0),(.052,0),(.056,.004),(.052,.012),(.064,.026),(.079,.052),(.082,.080),(.074,.104),(.066,.114),(.070,.122),(.074,.127),(.070,.130),(.062,.126),(.060,.114),(.067,.102),(.074,.080),(.070,.054),(0,.040)],80,A,'alabaster',n=5,sharp=60)
lathe([(0,0),(.073,0),(.075,.004),(.066,.011),(.030,.017),(.012,.019),(.010,.025),(.015,.031),(.013,.038),(0,.041)],64,mat='alabaster',n=4,sharp=60).data.transform(Matrix.Translation((-.045,-.205,.0))@Matrix.Rotation(radians(0),4,'X'))
def drops(mat,at,r,z,h,n,s,seed,spill=None):
    """Tears of resin: lumps of many sizes, heaped in the mouth of a jar."""
    L=[rock((0,0,0),s,seed+i,mat,.28,.82,2) for i in range(6)]; P=[[] for _ in L]
    for i in range(n): a=R.uniform(0,6.3); q=r*sqrt(R.random()); P[i%6].append(Matrix.Translation(Vector(at)+Vector((q*cos(a),q*sin(a),z+h*(1-(q/r)**2)+R.uniform(-.002,.003))))@Matrix.Rotation(R.uniform(0,6.3),4,(R.random(),R.random(),R.random()+.1))@Matrix.Diagonal((R.uniform(.6,1.2),R.uniform(.6,1.1),R.uniform(.7,1.5),1)))
    if spill:
        for i in range(spill[3]): a=R.uniform(0,6.3); q=spill[2]*sqrt(R.random()); k=s*R.uniform(.6,1.1); P[i%6].append(Matrix.Translation((spill[0]+q*cos(a),spill[1]+q*.7*sin(a),k*.72))@Matrix.Rotation(R.uniform(0,6.3),4,'Z')@Matrix.Scale(k/s,4))
    for o,p in zip(L,P): again(o,p)
    lathe([(0,z+h-.004),(r*.6,z+h*.64-.004),(r,z-.006)],32,at,mat,n=2,sharp=0)
drops('resin',A,.060,.116,.022,210,.0062,1,(.125,-.170,.045,26))
# ---- 2: myrrh, in a jar of clay with a linen cloth
put(step=2,mat='lampclay',rise=True); B=Vector((.265,.035,0))
o=lathe([(0,0),(.046,0),(.050,.004),(.047,.010),(.066,.032),(.083,.066),(.085,.096),(.072,.122),(.058,.134),(.056,.144),(.064,.154),(.067,.158),(.063,.161),(.054,.156),(.049,.144),(.051,.134),(.062,.121),(.074,.096),(0,.060)],80,B,'lampclay',n=5,sharp=60)
for s in(1,-1): tube(catmull([B+Vector((s*.060,0,.150)),B+Vector((s*.086,0,.152)),B+Vector((s*.100,0,.132)),B+Vector((s*.083,0,.108))],8),lambda k:.0064,10,'lampclay',flat=.7)
for z in(.082,.088): tube([B+Vector((.0852*cos(t),.0852*sin(t),z)) for t in[2*pi*i/72 for i in range(72)]],.0011,6,'bitumen',closed=True)
drops('myrrh',B,.050,.142,.020,170,.0066,21,(.235,-.125,.045,24))
save('gifts')
