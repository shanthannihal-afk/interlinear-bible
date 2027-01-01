"""The temple that Ezekiel saw, Ezekiel 40-43; 46:21-24; 47:1-2, built up from his measurements in long cubits (a cubit and a handbreadth, here 0.52 m). East is in front.
Where no height is given it is chosen; the roofs are left out, so that one looks into the rooms as into a plan."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(40); R_=random.Random(40); U=CUBIT*7/6; Z1,Z2=3.5,7.5; Z3=Z2+6                       # the outer court seven steps up, the inner court eight more, the temple on a base of six cubits
def b(x0,x1,y0,y1,z0,z1,mat='limestone',fine_=26):
    x0,x1=sorted((x0,x1)); y0,y1=sorted((y0,y1)); o=box((x1-x0)*U,(y1-y0)*U,(z1-z0)*U,((x0+x1)/2*U,(y0+y1)/2*U,z0*U),0,1,mat)
    if max(x1-x0,y1-y0,z1-z0)>fine_: even(o,fine_*U)
    return o
def stairs(x0,x1,y,n,z0,z1,d=1.0,mat='whitestone',axis='y',sgn=-1):
    """n steps down from the edge y, going outwards (sgn)."""
    for i in range(n):
        a,c=y+sgn*d*(n-1-i),y+sgn*d*(n-i); z=z0+(z1-z0)*(i+1)/n
        if axis=='y': b(x0,x1,a,c,z0,z,mat)
        else: b(a,c,x0,x1,z0,z,mat)
def ringwall(x0,x1,y0,y1,t,z0,z1,mat='limestone',gaps={}):
    """Walls round a court; gaps: side -> (from, to) along it."""
    for side,(a,c) in dict(s=(x0,x1),n=(x0,x1),w=(y0+t,y1-t),e=(y0+t,y1-t)).items():
        q=[a]+[v for g in sorted(gaps.get(side,())) for v in g]+[c]
        for p0,p1 in zip(q[::2],q[1::2]):
            if side=='s': b(p0,p1,y0,y0+t,z0,z1,mat)
            elif side=='n': b(p0,p1,y1-t,y1,z0,z1,mat)
            elif side=='w': b(x0,x0+t,p0,p1,z0,z1,mat)
            else: b(x1-t,x1,p0,p1,z0,z1,mat)
# ---- 0: the wall, one rod thick and one rod high, and the outer court with its pavement and thirty chambers
put(step=0,mat='limestone',rise=True); b(-250,250,-250,250,0,Z1-.05,'limestone',60); b(-244,244,-244,244,Z1-.05,Z1,'whitestone',60)
ringwall(-250,250,-250,250,6,Z1-.06,Z1+6,'limestone',dict(s=[(-14.5,14.5)],e=[(-14.5,14.5)],w=[(-14.5,14.5)]))
for x0,x1,y0,y1 in((-244,244,-244,-200),(-244,-200,-200,244),(200,244,-200,244)): b(x0,x1,y0,y1,Z1,Z1+.12,'pavement',50)
def chamber(w,d,h,M):
    L=[]; t=1.2
    for x0,x1,y0,y1,z0,z1 in((-w/2,w/2,d-t,d,0,h),(-w/2,-w/2+t,0,d-t,0,h),(w/2-t,w/2,0,d-t,0,h),(-w/2+t,-2,0,t,0,h),(2,w/2-t,0,t,0,h),(-2,2,0,t,6,h)): L.append(box((x1-x0)*U,(y1-y0)*U,(z1-z0)*U,((x0+x1)/2*U,(y0+y1)/2*U,z0*U),0,1,'limestone'))
    return join(L)
CP=[]
for s in(-1,1):
    for k in range(5): p=s*(32+13+k*30); CP+=[Matrix.Translation((p*U,-226*U,Z1*U))@Matrix.Rotation(pi,4,'Z'),Matrix.Translation((-226*U,p*U,Z1*U))@Matrix.Rotation(pi/2,4,'Z'),Matrix.Translation((226*U,p*U,Z1*U))@Matrix.Rotation(-pi/2,4,'Z')]
again(chamber(26,16,8,None),CP); print('CHAMBERS',len(CP))
# ---- 1 and 2: the gates, each fifty cubits long and twenty-five wide, with three rooms on either side and posts of sixty cubits
palm=datepalm(6.2*U,'cedar'); T0=sum(len(p.vertices)-2 for p in palm.data.polygons); apply(palm,'DECIMATE',ratio=min(1,420/T0)); palm.data.transform(Matrix.Diagonal((1,.16,1,1))); PALMS={}
def gate(M,z,step,inner):
    """A gate: l runs through it from the outer end of its rooms to its portico."""
    H=12; L=[]
    def g(l0,l1,w0,w1,h0,h1,mat='ashlar'):
        for s in(-1,1):
            a,c=sorted((s*w0,s*w1)); o=box((c-a)*U,(l1-l0)*U,(h1-h0)*U,((a+c)/2*U,(l0+l1)/2*U,(z+h0)*U),0,1,mat); o.data.transform(M); L.append(o)
    g(0,6,5,14.5,0,H); g(34,40,5,14.5,0,H)
    for l0,l1 in((12,17),(23,28)): g(l0,l1,6.5,12.5,0,H)
    for l in(6,17,28): g(l,l+6,12.5,14.5,0,5); g(l,l+6,12.5,14.5,8,H); g(l,l+2.4,12.5,14.5,5,8); g(l+3.6,l+6,12.5,14.5,5,8); g(l,l+6,6.5,7.0,0,1)          # the rooms, with a window, and a low wall of one cubit before them
    for l0,l1 in((12,17),(23,28)): g(l0,l1,12.5,14.5,0,H)
    g(40,48,12.5,14.5,0,5); g(40,48,12.5,14.5,8,H); g(40,43.4,12.5,14.5,5,8); g(44.6,48,12.5,14.5,5,8); g(48,50,9,14.5,0,H); g(48,50,5,9,0,60,'whitestone')
    for s in(-1,1):
        for h in(1,8.5,16): PALMS.setdefault(step,[]).append(M@Matrix.Translation((s*7*U,50*U+.02,(z+h)*U))@Matrix.Rotation(pi,4,'Z'))
    for l in(12,23): 
        for s in(-1,1): PALMS.setdefault(step,[]).append(M@Matrix.Translation((s*6.45*U,(l+2.5)*U,(z+1)*U))@Matrix.Rotation(-s*pi/2,4,'Z'))
    join(L)
T_=lambda x,y,a:Matrix.Translation((x*U,y*U,0))@Matrix.Rotation(a,4,'Z')
put(step=1,mat='ashlar',rise=True); gate(T_(0,-250,0),Z1,1,False); gate(T_(-250,0,-pi/2),Z1,1,False); gate(T_(250,0,pi/2),Z1,1,False)
stairs(-8,8,-250,7,0,Z1,1.2); stairs(-8,8,-250,7,0,Z1,1.2,axis='x'); stairs(-8,8,250,7,0,Z1,1.2,axis='x',sgn=1)
put(step=2,mat='ashlar',rise=True); b(-100,100,-100,151,Z1-.02,Z2-.05,'limestone',60); b(-94,94,-94,151,Z2-.05,Z2,'whitestone',60)
gate(T_(0,-50,pi),Z2,2,True); gate(T_(-50,0,pi/2),Z2,2,True); gate(T_(50,0,-pi/2),Z2,2,True)
for s in(-1,1):
    b(s*14.5,s*100,-100,-94,Z2-.05,Z2+6,'limestone'); 
    for y0,y1 in((-94,-14.5),(14.5,50)): b(s*94,s*100,y0,y1,Z2-.05,Z2+6,'limestone')
    b(s*40,s*50,-36,-18,Z2,Z2+8,'limestone'); b(s*39.9,s*40.2,-29,-25,Z2,Z2+6,'cedar'); b(s*41,s*49,-35,-19,Z2+7.9,Z2+8.02,'roofclay')   # the rooms of the priests beside the north and the south gate
stairs(-8,8,-100,8,Z1,Z2,1.2); stairs(-8,8,-100,8,Z1,Z2,1.2,axis='x'); stairs(-8,8,100,8,Z1,Z2,1.2,axis='x',sgn=1)
# ---- 3: the altar in the middle of the inner court
put(step=3,mat='stone',rise=True)
for w,z0,z1 in((18,0,1),(16,1,3),(14,3,7),(12,7,11)): b(-w/2,w/2,-w/2,w/2,Z2+z0,Z2+z1,'stone')
for w,z in((18,1),(16,3),(14,7)):                                                       # the rims
    for s in(-1,1): b(s*(w/2-.25),s*w/2,-w/2,w/2,Z2+z,Z2+z+.5,'stone'); b(-w/2,w/2,s*(w/2-.25),s*w/2,Z2+z,Z2+z+.5,'stone')
for sx in(-1,1):
    for sy in(-1,1): loft([[((sx*(6-.6)+x*(1-.75*k))*U,(sy*(6-.6)+y*(1-.75*k))*U,(Z2+11+1.0*k)*U) for x,y in((-.6,-.6),(.6,-.6),(.6,.6),(-.6,.6))] for k in(0,1)],'stone',smooth=False)
n=18; [b(-2.5,2.5,-9-.62*(n-i),-9-.62*(n-1-i)+(9-6 if i>=99 else 0),Z2,Z2+11*(i+1)/n,'stone') for i in range(n)]; b(-2.5,2.5,-9,-6,Z2+10.9,Z2+11,'stone')
# ---- 4: the temple: portico, outer sanctuary and Most Holy Place, with thirty side rooms on each of three floors
put(step=4,mat='whitestone',rise=True); HT=30; b(-30,30,50,155,Z2-.02,Z3-.05,'whitestone'); b(-25,25,50.5,150,Z3-.05,Z3-.01,'whitestone'); b(-10.5,10.5,50.6,135.5,Z3-.04,Z3+.02,'cedar'); stairs(-9,9,50,10,Z2,Z3,1.0)
def w2(w0,w1,y0,y1,h0,h1,mat='whitestone'):
    for s in(-1,1): b(s*w0,s*w1,y0,y1,Z3+h0,Z3+h1,mat)
w2(7,16,50,55,0,HT); w2(10,16,55,67,0,HT); w2(5,16,67,73,0,HT); w2(3,10,113,115,0,HT); b(-5,5,67,73,Z3+14,Z3+HT,'whitestone'); b(-3,3,113,115,Z3+12,Z3+HT,'whitestone'); b(-16,16,135,141,Z3,Z3+HT,'whitestone')
ys=[73+40*(i+.5)/5 for i in range(5)]; w2(10,16,73,135,0,20); w2(10,16,73,135,23,HT); q=[73]+[v for y in ys for v in(y-.8,y+.8)]+[135]; [w2(10,16,a,c,20,23) for a,c in zip(q[::2],q[1::2])]
for f in range(3):                                                                    # the side rooms, each floor a little wider than the one below
    z=Z3+6.4*f; w2(16-.4*f,20,73,145,6.4*f-.02,6.4*f+.4,'cedar'); b(-20,20,141-.4*f,145,z-.02,z+.4,'cedar'); w2(20,25,73,150,6.4*f,6.4*(f+1)-(.0 if f<2 else 0),'limestone'); b(-20,20,145,150,z,z+6.4,'limestone')
    for i in range(13): y=73+68*i/12; w2(16-.4*f,20,y-.3,y+.3,6.4*f,6.4*(f+1),'limestone')
    for i in range(7): x=-16+32*i/6; b(x-.3,x+.3,141-.4*f,145,z,z+6.4,'limestone')
w2(16,25,72,73,0,19.2,'limestone')
ct=column(18*U,1.35*U,'whitestone',seg=20); again(ct,[Matrix.Translation((s*9.0*U,48.3*U,Z3*U)) for s in(-1,1)]) if 0 else again(ct,[Matrix.Translation((s*10.8*U,47.6*U,(Z2)*U))@Matrix.Diagonal((1,1,(18+6)/18,1)) for s in(-1,1)])
b(-1,1,106,108,Z3,Z3+3,'cedar')                                                          # the altar of wood before the Most Holy Place
ch=relief(6.2*U,.30,'cedar',520); lo=min(v.co.z for v in ch.data.vertices); ch.data.transform(Matrix.Translation((0,0,-lo))@Matrix.Identity(4)); kk=6.0*U/(max(v.co.z for v in ch.data.vertices)); ch.data.transform(Matrix.Scale(kk,4)); CHP=[]; PALMS[4]=[]
for lev in(1.5,9.5):
    for s in(-1,1):
        for i in range(12): y=75.5+37*i/11; (CHP if i%2 else PALMS[4]).append(T_(s*9.95,y,-s*pi/2)@Matrix.Translation((0,0,(Z3+lev)*U)))
        for i in range(6): y=117+16*i/5; (CHP if i%2 else PALMS[4]).append(T_(s*9.95,y,-s*pi/2)@Matrix.Translation((0,0,(Z3+lev)*U)))
    for i in range(5): x=-8+4*i; (CHP if i%2 else PALMS[4]).append(T_(x,134.95,0)@Matrix.Translation((0,0,(Z3+lev)*U)))
again(ch,CHP); src=palm
for st,P in PALMS.items(): o=src.copy(); o.data=src.data; bpy.context.scene.collection.objects.link(o); o['step']=st; o['rise']=False; again(o,P)
bpy.data.objects.remove(src)
# ---- 5: the chambers of the priests, the building in the west, and the kitchens in the corners
put(step=5,mat='limestone',rise=True); b(-50,50,151,170,Z1-.02,Z2-.05,'limestone'); b(-50,50,151,170,Z2-.05,Z2,'whitestone')
def house3(x0,x1,y0,y1,s,doors):
    for f in range(3):
        z0=Z2+7*f; i0=3.2*f; a,c=(x0+(i0 if s<0 else 0),x1-(i0 if s>0 else 0)); b(a,c,y0,y1,z0,z0+7,'limestone'); b(a+.5,c-.5,y0+.5,y1-.5,z0+6.9,z0+7.05,'roofclay')
        ed=c if s>0 else a; n=int((y1-y0)/10)
        for k in range(n): y=y0+(y1-y0)*(k+.5)/n; b(ed-.06*s,ed+.10*s,y-1.1,y+1.1,z0+.05,z0+4.6,'cedar')
for s in(-1,1):
    q=sorted((s*50,s*70)); house3(q[0],q[1],50,150,s,0); q=sorted((s*80,s*100)); house3(q[0],q[1],100,150,-s,0); b(s*98,s*100,50,100,Z2-.05,Z2+6,'limestone')
ringwall(-50,50,170,250,5,Z1,Z1+20,'limestone',dict(s=[(-3,3)])); b(-3,3,170,175,Z1+10,Z1+20,'limestone')
for sx in(-1,1):
    for y0,y1 in((-244,-204),(204,244)):
        x0,x1=sorted((sx*244,sx*214)); ringwall(x0,x1,y0,y1,1,Z1,Z1+5,'limestone',{('w' if sx>0 else 'e'):[((y0+y1)/2-2,(y0+y1)/2+2)]})
        for x in(x0+1,x1-3): [b(x,x+2,y0+1+i*3.9,y0+3.6+i*3.9,Z1,Z1+1.8,'brick') for i in range(10) if abs(y0+2.3+i*3.9-(y0+y1)/2)>3.5]
# ---- 6: the water that flows from under the threshold towards the east
put(step=6,mat='water',rise=False)
def stream(P,w):
    P=catmull([Vector(p)*U for p in P],6); F=frames(P); bm=bmesh.new(); V=[]
    for i,(p,(s,u)) in enumerate(zip(P,F)): ww=w*U*(1+.18*sin(i*.9)); V.append((bm.verts.new(p+s*ww/2),bm.verts.new(p-s*ww/2)))
    for a,c in zip(V,V[1:]): bm.faces.new((a[0],c[0],c[1],a[1]))
    return mesh('stream',bm,'water',sharp=0)
e=.10; stream([(-10.5,49.7,Z3-.6),(-10.8,49.3,Z2+3.0),(-11.0,48.8,Z2+.4),(-11.3,47.2,Z2+e)],1.4); stream([(-11.3,47.4,Z2+e),(-13,36,Z2+e),(-14.5,20,Z2+e),(-15,0,Z2+e),(-15.6,-22,Z2+e),(-17,-50,Z2+e),(-18,-80,Z2+e),(-18.5,-94.2,Z2+e)],1.6); stream([(-18.5,-99.8,Z2-.6),(-18.5,-100.3,Z1+2.4),(-18.5,-100.8,Z1+.4),(-18.6,-102.5,Z1+.24)],1.6)
stream([(-18.6,-102,Z1+.20),(-20,-125,Z1+.20),(-21,-150,Z1+.20),(-20,-180,Z1+.20),(-18.8,-201,Z1+.26),(-18,-225,Z1+.26),(-17.6,-244.2,Z1+.26)],1.9); stream([(-17.6,-249.8,Z1-.4),(-17.6,-250.35,Z1-1.6),(-17.6,-250.9,.5),(-17.6,-253,.12)],1.9); stream([(-17.6,-252.5,.10),(-18.5,-262,.10),(-16,-274,.10),(-18,-288,.10)],2.4)
save('ezekiel')
