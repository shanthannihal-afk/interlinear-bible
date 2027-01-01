"""The pool of Bethesda, John 5:1-15: a pool near the Sheep Gate with five covered colonnades. Two great basins were dug out beside the church of St Anne, the northern
about 40 by 50 m, with a dam about 6 m wide between them and about 13 m deep: four colonnades stood round them and the fifth on the dam."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(5); R_=random.Random(5); D=13.; G=14.2; XP=25.; DAM=3.2; NN,SS=40.,46.; Y0,Y1=-DAM-SS,DAM+NN; CW=6.2; OX,S0,S1=XP+CW,Y0-CW,Y1+CW       # half the width; the pools run from Y0 to -DAM and from DAM to Y1
MY=-(S0+S1)/2
def M4(*q): return Matrix.Translation((q[0],q[1]+MY,q[2]))
def plane(P,mat,cut_=4):
    bm=bmesh.new(); bm.faces.new([bm.verts.new((p[0],p[1]+MY,p[2])) for p in P]); return even(mesh('plane',bm,mat,smooth=False),cut_)
def B(x0,x1,y0,y1,z0,z1,mat,bev=0): o=box(x1-x0,y1-y0,z1-z0,((x0+x1)/2,(y0+y1)/2+MY,z0),bev,1,mat); return o
# ---- 0: two great basins, cut in the rock and walled, with a dam between them
put(step=0,mat='stone',rise=True)
for a,b in((Y0,-DAM),(DAM,Y1)):
    plane([(-XP,a,G-D),(XP,a,G-D),(XP,b,G-D),(-XP,b,G-D)],'plaster'); plane([(-XP,b,G-D),(XP,b,G-D),(XP,b,G),(-XP,b,G)],'limestone'); plane([(XP,a,G-D),(-XP,a,G-D),(-XP,a,G),(XP,a,G)],'limestone'); plane([(-XP,a,G-D),(-XP,b,G-D),(-XP,b,G),(-XP,a,G)],'limestone'); plane([(XP,b,G-D),(XP,a,G-D),(XP,a,G),(XP,b,G)],'limestone')
for P in([(-OX,S0,0),(OX,S0,0),(OX,S0,G),(-OX,S0,G)],[(OX,S0,0),(OX,S1,0),(OX,S1,G),(OX,S0,G)],[(OX,S1,0),(-OX,S1,0),(-OX,S1,G),(OX,S1,G)],[(-OX,S1,0),(-OX,S0,0),(-OX,S0,G),(-OX,S1,G)]): plane(P,'stone')
for x0,x1,y0,y1 in((-OX,OX,S0,Y0),(-OX,OX,Y1,S1),(-OX,-XP,Y0,Y1),(XP,OX,Y0,Y1),(-XP,XP,-DAM,DAM)): plane([(x0,y0,G),(x1,y0,G),(x1,y1,G),(x0,y1,G)],'pavement')
# ---- 1: broad steps down into the southern pool
put(step=1,mat='limestone',rise=True); RS,TR=.25,.46; d=0; z=0; k=0; XS=-XP
while z<D-.3 and k<46:
    w=TR if (k+1)%7 else 1.5; z+=RS; k+=1; B(XS+d,XS+d+w+.02,Y0+.05,-DAM-.05,G-D,G-z,'limestone'); d+=w
# ---- 2: the water
put(step=2,mat='water',rise=True); ZW=G-4.6
def sea(a,b,x0): return lambda u,v:Vector((x0+(XP-x0)*u,a+(b-a)*v+MY,ZW+.018*sin(u*41+v*17)+.018*sin(v*53-u*9)))
xs=XS; zz=0
for i in range(1,47):
    w=TR if i%7 else 1.5
    if zz+RS>4.6: break
    zz+=RS; xs+=w
cloth(sea(Y0+.02,-DAM-.02,xs-.02),60,60,0,'water',12); cloth(sea(DAM+.02,Y1-.02,-XP+.02),60,60,0,'water',12)
# ---- 3: four covered colonnades round the pools    4: the fifth on the dam between them
CH=6.1
def porch(at,turn,L,wall_=True,both=False,w=CW):
    """A covered colonnade L metres long: x along it, the open side at y = 0, the back at y = w."""
    T_=Matrix.Translation((0,MY,0))@turned(*at,turn,G); n=int(round(L/3.6)); xs=[.45+(L-.9)*i/n for i in range(n+1)]; P=[T_@Matrix.Translation((x,.55,0)) for x in xs]
    if both: P+=[T_@Matrix.Translation((x,w-.55,0)) for x in xs]
    def b(x0,x1,y0,y1,z0,z1,mat): o=box(x1-x0,y1-y0,z1-z0,((x0+x1)/2,(y0+y1)/2,z0),0,1,mat); o.data.transform(T_); return o
    for y in((.55,w-.55) if both else (.55,)): b(0,L,y-.42,y+.42,CH,CH+.75,'limestone'); b(0,L,y-.55,y+.55,CH+.75,CH+.98,'limestone')
    if wall_: even(b(0,L,w-.75,w,0,CH+.98,'limestone'),5)
    for i in range(int(L/2.4)): x=1.2+i*2.4; b(x-.13,x+.13,.5,w-.5,CH+.98,CH+1.26,'timber')
    r=1.35
    for s in(0,1):
        M=T_@Matrix.Translation((0 if s==0 else L,-.35 if s==0 else w+.35,CH+1.20))@Matrix.Rotation(s*pi,4,'Z'); tiles(M,L,w/2+.35,r,'pottery',.95,.12,.10,1)
    tube([T_@Vector((0,w/2,CH+1.27+r)),T_@Vector((L,w/2,CH+1.27+r))],.20,8,'pottery')
    for x in(.05,L-.05): bm=bmesh.new(); bm.faces.new([bm.verts.new(T_@Vector(p)) for p in((x,-.2,CH+1.1),(x,w+.2,CH+1.1),(x,w/2,CH+1.05+r))]); mesh('gable',bm,'limestone',smooth=False)
    return P
put(step=3,mat='limestone',rise=True); PC=[]
for s in(-1,1):                                                                      # the short ends of the two outer colonnades, and their doors
    for a,b in((S0,Y0),(Y1,S1)): x=s*(OX-.35); even(B(x-.35,x+.35,a,b,G,G+CH+.98,'limestone'),4)
for x in(-14,14):
    B(x-1.5,x+1.5,S0-.12,S0+.1,G,G+4.4,'whitestone',.04); B(x-1.1,x+1.1,S0-.16,S0+.1,G,G+3.9,'oldwood'); B(x-.03,x+.03,S0-.19,S0,G,G+3.9,'darkskin')
PC+=porch((-OX,Y1),0,2*OX)+porch((OX,Y0),pi,2*OX)+porch((-XP,Y0),pi/2,Y1-Y0)+porch((XP,Y1),-pi/2,Y1-Y0)
col=column(CH,.46,'whitestone',seg=12); again(col,PC)
put(step=4,mat='limestone',rise=True); P5=porch((-XP,-DAM+.1),0,2*XP,False,True,2*DAM-.2); again(column(CH,.46,'whitestone',seg=12),P5)
# ---- 5: the sick, the blind, the lame and the paralysed
put(step=5,mat='wool',rise=False); K=[folk(a,b,620,h,man=m) for a,b,h,m in(('wool','bluewool','whitelinen',True),('bluewool','sand','linen',False),('sand','redwool',None,True),('redwool','wool','wool',True))]; PL=[]; MA=[]
mt=box(.85,1.95,.05,(0,-.86,0),.015,1,'straw')
SEEN=[]
def place(x,y):
    if any((x-a)**2+(y-b)**2<5.5 for a,b in SEEN): return
    SEEN.append((x,y))
    a=R_.uniform(0,2*pi); T_=Matrix.Translation((0,MY,0))@turned(x,y,a,G+.02)
    if R_.random()<.62: MA.append(T_); PL.append((T_@Matrix.Translation((0,0,.17))@lying(0)@Matrix.Translation((0,0,0)),R_.randrange(4)))
    else: PL.append((T_,R_.randrange(4)))
for _ in range(34): place(R_.uniform(-XP+1,XP-1),R_.uniform(-DAM+1.0,DAM-1.0))
for s in(-1,1):
    for _ in range(26): place(s*(XP+R_.uniform(1.3,CW-1.5)),R_.uniform(Y0,Y1))
for _ in range(26): place(R_.uniform(-XP,XP),Y1+R_.uniform(1.3,CW-1.5))
for _ in range(20): place(R_.uniform(-XP,XP),Y0-R_.uniform(1.3,CW-1.5))
again(mt,MA); crowd(K,PL); save('bethesda')
