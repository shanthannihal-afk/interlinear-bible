"""Joseph's things: the robe of many colours, Genesis 37:3; Pharaoh's signet ring and the gold chain, 41:42; the silver cup in the sack of grain, 44:2.
The bands of the robe follow the coloured clothes of the people from Canaan in the painting of Beni Hasan in Egypt, about 1890 BC."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(37); R=random.Random(37)
# ---- 0: the robe, on a stand
put(step=0,mat='timber',rise=True); TOP=1.52
for a,b,w in(((-.30,0,.03),(.30,0,.03),.06),((0,-.24,.03),(0,.24,.03),.06)): bar([a,b],w,.055,'timber')
tube([(0,0,.03),(0,.003,.8),(0,0,TOP+.085)],lambda k:.020-.004*k,14,'timber'); tube([(-.60,0,TOP-.012),(0,.004,TOP+.010),(.60,0,TOP-.012)],lambda k:.0155-.004*abs(2*k-1),12,'timber'); lathe([(0,0),(.022,.004),(.027,.020),(.018,.036),(0,.042)],20,(0,0,TOP+.08),'timber',n=3)
put(rise=False)
BANDS=[(5,'redwool'),(2,'wool'),(6,'bluewool','zig','wool'),(2,'wool'),(5,'goldcloth_'),(2,'redwool'),(6,'wool','zig','redwool'),(2,'redwool'),(5,'purple'),(2,'wool'),(6,'bluewool','dot','goldcloth_'),(2,'wool'),(5,'redwool'),(2,'goldcloth_'),(6,'purple','zig','goldcloth_'),(2,'goldcloth_'),(5,'bluewool'),(2,'wool'),(6,'redwool','dot','wool'),(2,'wool')]
MATS.update(goldcloth_=('c8963a',0,.8,6,1.2)); BANDS=[tuple({'goldcloth_':'straw'}.get(x,x) for x in b) for b in BANDS]; ROWS=[]
while len(ROWS)<400:
    for b in BANDS:
        for r in range(b[0]): ROWS.append((b,r))
def colour(i,j,low):
    """The colour of one half of the square in the column i and the row j: the bands carry zigzags and rows of lozenges."""
    b,r=ROWS[j]
    if len(b)<3: return b[1]
    k=i%(2*b[0]) if b[2]=='zig' else i%8
    if b[2]=='zig': c=k if k<b[0] else 2*b[0]-1-k; d=r-c; return b[3] if d in(0,1) or (d==-1 and not low) or (d==2 and low) else b[1]
    c=abs(k-3.5); d=abs(r-(b[0]-1)/2); return b[3] if c+d<2.6 else b[1]
def woven(f,n,m,row0=0,mat=None,thick=.0035,round_=False):
    """A sheet whose small squares have the colours of the bands; f(u,v), with v down the cloth."""
    G={}; V={}
    def vert(mt,i,j):
        bm=G[mt]; key=(mt,i%n if round_ else i,j)
        if key not in V: V[key]=bm.verts.new(f(i/n,j/m))
        return V[key]
    for i in range(n):
        for j in range(m):
            c=i%12<6
            for low in(True,False):
                mt=colour(i,j+row0,low); G.setdefault(mt,bmesh.new())
                q=((i,j),(i+1,j),(i+1,j+1)) if (low and c) else ((i,j),(i+1,j+1),(i,j+1)) if c else ((i,j),(i+1,j),(i,j+1)) if low else ((i+1,j),(i+1,j+1),(i,j+1)); G[mt].faces.new([vert(mt,a,b) for a,b in q])
    out=[]
    for mt,bm in G.items():
        o=mesh('woven',bm,mt,sharp=0); out.append(o)
    full=cloth(lambda u,v:f(u,v),n,m,0,'wool'); K={tuple(round(c,5) for c in v.co):v.normal.copy() for v in full.data.vertices}; bpy.data.objects.remove(full)
    for o in out:                                                                   # smooth across the borders of the colours, and a back to the cloth
        for v in o.data.vertices: nrm=K.get(tuple(round(c,5) for c in v.co)); v.co-=Vector((0,0,0)); v.normal  # (the packer works out the light from the faces)
    return out
L_=1.24
def body(u,v):
    """Round the body: u from the middle of the back, v from the shoulders down."""
    a=2*pi*u; s,c=sin(a),-cos(a); z=TOP-.004-L_*v-max(0,1-v*9)*(.075 if c>0 else .022)*max(0,1-(abs(s)/.48)**2); w=.285+.050*v; d=.030+.125*min(1,v*2.6)**.8+.040*v
    fold=(.006+.030*v**1.2)*(sin(a*9+1.5*NZ.noise((v*2,a,3)))+.5*sin(a*17+2)); x=w*math.copysign(abs(s)**.75,s); y=d*math.copysign(abs(c)**.9,c)
    q=Vector((x,y)); q*=1+fold/max(.12,q.length); return Vector((q.x,-q.y,z+.008*NZ.noise((x*7,y*7,2))*v))
woven(body,240,168,0,round_=False)
for s in(1,-1):                                                                    # the sleeves, along the bar
    def sleeve(u,v):
        a=2*pi*u; x=.235+.345*v; r=.070-.006*v; sag=.060*sin(pi*min(1,v*.9+.1)); return Vector((s*x,sin(a)*(.034+.010*v)*(1+.25*sin(a*3+v*9)),TOP-.012-.010*v-.072+cos(a)*(r+.010)-(.020+sag*.5)*(1-cos(a))*.9+.004*sin(v*26+a)))
    woven(sleeve,84,54,30)
put(mat='redwool')                                                                  # a border at the neck, the hem and the sleeves
P=[body(i/120,1.0) for i in range(120)]; tube(P,.0060,6,'redwool',closed=True)
put(mat='wool')
for i in range(150): p=body(i/150,1.0); tube([p,p+Vector((.001*sin(i*3),0,-.016)),p+Vector((.003*sin(i*3),.002*cos(i*2),-.036))],lambda k:.0021,4,'wool')
# ---- 1: the signet ring and the chain of gold, on a low table with fine linen
T=Vector((.86,-.18,0)); TZ=.36; put(step=1,mat='cedar',rise=True); box(.50,.34,.026,(T.x,T.y,TZ-.026),.004,2,'cedar')
for sx in(1,-1):
    for sy in(1,-1): bar([(T.x+sx*.215,T.y+sy*.135,0),(T.x+sx*.215,T.y+sy*.135,TZ-.026)],.030,.030,'cedar',up=(0,1,0))
for s in(1,-1): bar([(T.x-.215,T.y+s*.135,TZ-.055),(T.x+.215,T.y+s*.135,TZ-.055)],.040,.018,'cedar'); bar([(T.x+s*.215,T.y-.135,TZ-.055),(T.x+s*.215,T.y+.135,TZ-.055)],.040,.018,'cedar')
put(mat='whitelinen',rise=False)
def lin(u,v): x,y=(u-.5)*.36,(v-.5)*.47; e=.0015*NZ.noise((x*22,y*22,1))+.0012*sin(x*60+y*9); y0=abs(y)-.172; return Vector((T.x-.02+x,T.y+math.copysign(min(abs(y),.172+.006*min(1,max(0,y0)/.01)),y),TZ+.003+e-(max(0,y0)) ))
cloth(lin,70,90,.0018,'linen',1)
put(mat='gold',rise=True)
ring_=[]; RC=Vector((T.x+.150,T.y-.085,TZ+.0065))                                    # the ring stands on its hoop, leaning on the cloth; a flat oval plate carries the sign
hoop=tube([(.0102*cos(a),0,.0102*sin(a)) for a in[2*pi*i/48 for i in range(48)]],lambda k:.0016+.0012*max(0,sin(2*pi*k)),10,'gold',closed=True); pl=lathe([(0,0),(.0066,0),(.0074,.0006),(.0074,.0019),(.0066,.0025),(0,.0025)],48,mat='gold',n=2); pl.data.transform(Matrix.Translation((0,0,.0108))@Matrix.Diagonal((1.35,.82,1,1)))
fr=tube([(.0083*cos(a),.0048*sin(a),.0134) for a in[2*pi*i/48 for i in range(48)]],.00032,5,'gold',closed=True); rg=join([hoop,pl,fr]); put(mat='bronze'); cut_=[]
for P in(((-.0052,-.0022),(-.0052,.0022)),((-.0052,.0022),(-.0040,.0012),(-.0052,.0004)),((-.0016,-.0024),(-.0016,.0008)),((-.0028,.0000),(-.0004,.0000)),((.0018,-.0020),(.0034,.0022),(.0050,-.0020),(.0018,-.0020))): cut_.append(ribbon([Vector((x,y)) for x,y in P],.00055,lambda x,y:Vector((x,y,.01338)),'bronze'))
cut_.append(tube([(-.0016+.0011*cos(a),.0017+.0008*sin(a),.01342) for a in[2*pi*i/16 for i in range(16)]],.00026,4,'bronze',closed=True))
MR=Matrix.Translation(RC+Vector((0,0,.004)))@Matrix.Rotation(.5,4,'Z')@Matrix.Rotation(radians(52),4,'X')
for o in[rg]+cut_: o.data.transform(MR)
put(mat='gold'); lk=tube([(.0052*cos(a)+(.0030 if cos(a)>0 else -.0030),.0040*sin(a),0) for a in[2*pi*i/16 for i in range(16)]],.00135,6,'gold',closed=True); CP=catmull([Vector((T.x-.02+x,T.y+y,TZ+.0085)) for x,y in((-.13,.02),(-.10,.095),(-.01,.125),(.07,.095),(.085,.02),(.035,-.045),(-.03,-.085),(-.085,-.065),(-.135,-.03))]+[Vector((T.x-.15,T.y+.02,TZ+.0085))],14)
S=[0]
for a,b in zip(CP,CP[1:]): S.append(S[-1]+(b-a).length)
M=[]; n=int(S[-1]/.0108)
for i in range(n):
    g=(i+.5)/n*S[-1]; j=next(q for q in range(len(S)) if S[q]>=g)-1; p=CP[j].lerp(CP[j+1],(g-S[j])/(S[j+1]-S[j])); d=(CP[j+1]-CP[j]).normalized(); u=Vector((0,0,1)); e=u.cross(d); q=radians(40 if i%2 else -40); e2=e*cos(q)+u*sin(q); M.append(Matrix.Translation(p)@Matrix((d,e2,d.cross(e2))).transposed().to_4x4())
again(lk,M)
# ---- 2: the silver cup in the mouth of the sack of grain
put(step=2,mat='goathair',rise=True); K=Vector((-.86,-.16,0)); SH=.50
def sack(u,v):
    a=2*pi*u; c,s=cos(a),sin(a); z=SH*v; r=.150+.055*sin(pi*min(1,v*1.25+.08))-.030*max(0,v-.72)/.28; r*=1+.030*sin(a*5+v*3)+.05*NZ.noise((c*1.6,s*1.6,v*3))*1.5; b=1-.55*max(0,1-v/.10)**2; return K+Vector((c*r*b*1.06,s*r*b*.92,z+.010*sin(a*3)*v))
cloth(sack,84,46,.005,'goathair',4)
def lip(u,v):                                                                       # its mouth, rolled outward
    a=2*pi*u; t=pi*1.15*v; p=sack(u,1.0); o=Vector((cos(a),sin(a),0)); q=.022+.004*sin(a*4); return p+o*(q*(1-cos(t)))+Vector((0,0,q*sin(t)))
cloth(lip,84,10,.005,'goathair',4)
put(mat='straw'); GZ=SH-.035
cloth(lambda u,v:K+Vector((cos(2*pi*u)*.136*v*1.05,sin(2*pi*u)*.136*v*.93,GZ+.030*(1-v*v)+.004*NZ.noise((cos(2*pi*u)*v*9,sin(2*pi*u)*v*9,1)))),48,16,0,'straw',2)
gr=lathe([(0,-.0036),(.0013,-.0024),(.0018,0),(.0013,.0024),(0,.0036)],7,mat='straw',n=1); M=[]
for i in range(900): a=R.uniform(0,6.3); q=sqrt(R.random())*.98; M.append(Matrix.Translation(K+Vector((cos(a)*.132*q*1.05,sin(a)*.132*q*.93,GZ+.030*(1-q*q)+.0035)))@Matrix.Rotation(R.uniform(0,6.3),4,'Z')@Matrix.Rotation(R.uniform(1.0,1.57),4,'X'))
again(gr,M)
put(mat='silver'); CM=Matrix.Translation(K+Vector((.018,-.030,GZ+.010)))@Matrix.Rotation(radians(20),4,'X')@Matrix.Rotation(radians(14),4,'Y')      # a cup like a lotus flower, as silver and gold cups of Egypt are
pr=[(0,.0),(.030,0),(.032,.004),(.020,.012),(.0095,.026),(.0085,.045),(.014,.058),(.032,.072),(.046,.098),(.051,.130),(.052,.158),(.0535,.162),(.050,.162),(.0485,.130),(.043,.100),(.030,.077),(0,.068)]; o=lathe(pr,72,mat='silver',n=4,sharp=60)
for v in o.data.vertices:
    p=v.co
    if .060<p.z<.150 and math.hypot(p.x,p.y)>.012: a=math.atan2(p.y,p.x); k=.0011*max(0,1-abs((p.z-.100)/.055)**2)*abs(cos(a*8))**.6; d=Vector((p.x,p.y,0)).normalized(); v.co+=d*k
o.data.transform(CM)
for z,r in((.151,.0523),(.046,.0092)): q=tube([(r*cos(a),r*sin(a),z) for a in[2*pi*i/48 for i in range(48)]],.0011,6,'silver',closed=True); q.data.transform(CM)
put(mat='silver')                                                                   # and the silver that he had paid for the grain
for i in range(7): a=R.uniform(0,6.3); q=R.uniform(.06,.11); rock(K+Vector((cos(a)*q,sin(a)*q*.9+.02,GZ+.030)),R.uniform(.012,.020),i+5,'silver',.25,.5,2)
save('joseph')
