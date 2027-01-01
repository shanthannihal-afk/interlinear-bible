"""The New Jerusalem, Revelation 21:9-22:5. The model is made 100,000 times smaller than the measure of the text (12,000 stadia, about 2,200 km); wall, gates and trees are
drawn much larger than that, or they could not be seen. A frame of golden rods shows its measure: as high as it is long and wide."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(21); R_=random.Random(21); S=22.2; W=S/2; FH=.34; NF=12; Z0=NF*FH; WT=.85; WH=3.0
# ---- 0: twelve foundations, each of its own stone
STONES=('jasper','lapis','chalcedony','emerald','sardonyx','carnelian','chrysolite','beryl','peridot','chrysoprase','amber','amethyst')
put(step=0,rise=True)
for i,m in enumerate(STONES):
    out=.16*(NF-1-i); o=box(S+2*WT+2*out,S+2*WT+2*out,FH-.02,(0,0,i*FH),.045,2,m); even(o,2.2); k=.016; grain(o,lambda c,i=i:(c.x*k+i*.3,c.y*k+c.z*k*1.0,c.z*k*1.2+i*.17))
# ---- 1: the wall of jasper with its twelve gates of pearl, three on each side
put(step=1,mat='jasper',rise=True); GX=(-W*.58,0,W*.58); GW=.84; GH=1.98
for q in range(4):
    M=Matrix.Rotation(q*pi/2,4,'Z')@Matrix.Translation((0,-(W+WT/2),Z0)); xs=[-(W+WT)]+[v for g in GX for v in(g-GW,g+GW)]+[W]
    for a,b_ in zip(xs[::2],xs[1::2]): o=box(b_-a,WT,WH,((a+b_)/2,0,0),.05,2,'jasper'); even(o,1.6); grain(o,lambda c,q=q:(c.x*.02+q*.21,c.z*.02,c.y*.02)); o.data.transform(M)
    for g in GX: o=box(2*GW,WT,WH-GH-.10,(g,0,GH+.10),.05,2,'jasper'); even(o,1.6); grain(o,lambda c:(c.x*.02,c.z*.02,c.y*.02)); o.data.transform(M)
pr=lathe([(0,-1.0),(.42,-.91),(.76,-.65),(.96,-.28),(1,0),(.96,.28),(.76,.65),(.42,.91),(0,1.0)],64,mat='pearl',n=4,sharp=0); pr.data.transform(Matrix.Translation((0,0,1.0))@Matrix.Diagonal((1.30,.72,1.36,1)))
ar=join([box(1.16,3,1.28,(0,0,-.3),0,1,'pearl')]); cut(pr,ar); cy=lathe([(0,-1.5),(.58,-1.5),(.58,1.5),(0,1.5)],48,mat='pearl',n=0); cy.data.transform(Matrix.Translation((0,0,.98))@Matrix.Rotation(pi/2,4,'X')); cut(pr,cy)
bm=bmesh.new(); bm.from_mesh(pr.data); bmesh.ops.bisect_plane(bm,geom=bm.verts[:]+bm.edges[:]+bm.faces[:],plane_co=(0,0,.002),plane_no=(0,0,-1),clear_outer=True); bmesh.ops.triangulate(bm,faces=bm.faces); bm.to_mesh(pr.data); bm.free(); creases(pr,40); pr['mat']='pearl'
GM=[Matrix.Rotation(q*pi/2,4,'Z')@Matrix.Translation((g,-(W+WT/2),Z0)) for q in range(4) for g in GX]; again(pr,GM)
# ---- 2: twelve angels at the gates
put(step=2,mat='whitelinen',rise=False)
for o in folk('whitelinen','b_gold',6000,None): o.data.transform(Matrix.Scale(.74,4)); again(o,[M@Matrix.Translation((1.62,-.62,0)) for M in GM])
# ---- 3: the street of pure gold
put(step=3,mat='goldskin',rise=True); o=box(S-.02,S-.02,.06,(0,0,Z0-.04),0,1,'goldcloth'); even(o,2.5)
SW=1.9
def street(x0,x1,y0,y1): o=box(x1-x0,y1-y0,.07,((x0+x1)/2,(y0+y1)/2,Z0),.02,1,'mirror'); even(o,2)
RX=.62
for s in(-1,1): street(*sorted((s*RX,s*(RX+SW))),-W,W*.62)
for g in(GX[0],GX[2]): street(g-.75,g+.75,-W,W)
for y in(GX[0],0,GX[2]):
    for s in(-1,1): street(*sorted((s*(RX+SW+.01),s*W)),y-.75,y+.75)
street(-W,W,W*.62+.01,W*.62+1.9) if 0 else None
for s in(-1,1): bar([(s*(RX+.04),-W,Z0+.10),(s*(RX+.04),0,Z0+.10),(s*(RX+.04),W*.62,Z0+.10)],.10,.14,'gold')
# ---- 4: the river of the water of life, and the tree of life on both sides of it
put(step=4,mat='water',rise=True); YS=W*.62
def riv(u,v): x=(u-.5)*2*RX; y=YS-(YS+W)*v; return Vector((x,y,Z0+.085+.010*sin(y*5+x*3)+.008*sin(y*11-x*5)))
cloth(riv,10,140,0,'water',1); loft([[(x*RX,-W-.0+.0,Z0+z) for x in(-1,1)] for z in(.085,-.0)],'water',closed=False)
FR=('coral','amber','grape','carnelian','peridot','olivefruit','berry','chrysolite','amethyst','grain','emerald','pearl')
def tree(seed):
    r=random.Random(seed); L=[]; P=[]; H=1.55; L.append(tube(catmull([(0,0,-.05),(.04,0,.5),(-.03,.02,1.0),(0,0,H)],5),lambda t:.115*(1-.45*t),9,'bark'))
    for k in range(15):
        a=k*2.4; z=.85+.62*(k/15); l=r.uniform(.62,.95)*(1-.3*(k/15)); C=catmull([(0,0,z),(.45*l*cos(a),.45*l*sin(a),z+.28),(l*cos(a+.2),l*sin(a+.2),z+.42+.25*(k/15))],4); L.append(tube(C,lambda t:.034*(1-.75*t)+.003,5,'bark'))
        for c in C[2:]: P+=[c+Vector((r.gauss(0,.13),r.gauss(0,.13),r.gauss(0,.10))) for _ in range(7)]
    bm=bmesh.new()
    for p in P:
        d=Vector((r.uniform(-1,1),r.uniform(-1,1),r.uniform(-.5,.9))).normalized(); s=d.orthogonal().normalized(); s=(s*cos(k:=r.uniform(0,6))+d.cross(s)*sin(k)); l=r.uniform(.13,.19); n=d.cross(s); V=[bm.verts.new(q) for q in(p,p+d*l*.45+s*l*.27+n*.012,p+d*l,p+d*l*.45-s*l*.27+n*.012)]; bm.faces.new((V[0],V[1],V[2])); bm.faces.new((V[0],V[2],V[3]))
    L.append(mesh('leaves',bm,'vineleaf',sharp=0)); fb=[p for p in P]; r.shuffle(fb); G={}
    for o in L: G.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G.values()],fb[:48]
TR,FP=tree(4); TP=[Matrix.Translation((s*(RX+SW+.75),y,Z0+.02))@Matrix.Rotation(i*1.1+s,4,'Z') for s in(-1,1) for i,y in enumerate((-9.4,-5.1,-3.2,1.75,3.6,YS+.2))]
for o in TR: again(o,TP)
fr=lathe([(0,-.5),(.36,-.36),(.5,0),(.36,.36),(0,.5)],7,mat='coral',n=0,sharp=0)
for k,m in enumerate(FR):                                                              # twelve kinds of fruit
    o=fr.copy(); o.data=fr.data.copy(); link(o,m); again(copies(o,[Matrix.Translation(p-Vector((0,0,.05)))@Matrix.Scale(.085,4) for p in FP[k*4:k*4+4]]),TP)
bpy.data.objects.remove(fr)
# ---- 5: its measure: as high as it is long and wide
put(step=5,mat='gold',rise=True); q=W-.06
for a in(-q,q):
    for c in(-q,q):
        tube([(a,c,Z0),(a,c,Z0+S/2),(a,c,Z0+S)],.095,12,'gold'); tube([(a,-q,Z0+S),(a,0,Z0+S),(a,q,Z0+S)],.095,12,'gold') if c>0 else tube([(-q,a,Z0+S),(0,a,Z0+S),(q,a,Z0+S)],.095,12,'gold')
ks=lathe([(0,-.20),(.14,-.14),(.20,0),(.14,.14),(0,.20)],20,mat='gold',n=3,sharp=0); again(ks,[Matrix.Translation((a,c,Z0+S)) for a in(-q,q) for c in(-q,q)])
rg=lathe([(.097,-.03),(.15,-.03),(.15,.03),(.097,.03)],16,mat='gold',n=0); RP=[]
for i in range(1,12):
    t=-q+2*q*i/12
    for a in(-q,q):
        for c in(-q,q): RP.append(Matrix.Translation((a,c,Z0+S*i/12)))
        RP+=[Matrix.Translation((a,t,Z0+S))@Matrix.Rotation(pi/2,4,'X'),Matrix.Translation((t,a,Z0+S))@Matrix.Rotation(pi/2,4,'Y')]
again(rg,RP); save('newjerusalem')
