"""The clothes of the high priest, Exodus 28:4-43 and 39:1-31, put on in the order of Leviticus 8:7-9: the tunic and its sash,
the blue robe with pomegranates and gold bells, the ephod with its waistband, the two onyx stones, the breastpiece
(breastpiece.py, unchanged), the turban and the gold plate, on a man of 1.7 m."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
from mathutils.bvhtree import BVHTree
new(); random.seed(28); K=1.7/1.615; UP=Matrix.Scale(K,4)@Matrix.Translation((0,0,.018))
J={k:UP@Vector(v) for k,v in json.load(open(BUILD+'/joints-person.json')).items()}
put(step=0,mat='whitelinen'); F={o.name:o for o in load(('body','hair','skirt','tunic','sleeve.L','sleeve.R','eyes'),'figure-person.blend')}
for o in F.values(): o.data.transform(UP)
Z=J['spine03'].z
def bvh(L):
    V=[];P=[]
    for o in L: n=len(V); V+=[v.co.copy() for v in o.data.vertices]; P+=[[n+i for i in p.vertices] for p in o.data.polygons]
    return BVHTree.FromPolygons(V,P)
def twin(o,mat): q=o.copy(); q.data=o.data.copy(); return link(q,mat)
def trim(o,bad):
    bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.delete(bm,geom=[v for v in bm.verts if bad(v.co)],context='VERTS'); bm.to_mesh(o.data); bm.free(); return o
def slice_(o,co,no):
    """Keeps what lies behind the plane, with a clean edge."""
    bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.bisect_plane(bm,geom=bm.verts[:]+bm.edges[:]+bm.faces[:],plane_co=co,plane_no=no,clear_outer=True); bm.to_mesh(o.data); bm.free(); return o
def rim(o,near):
    """The edge points of o that near() accepts, in order."""
    bm=bmesh.new(); bm.from_mesh(o.data); E=[e for e in bm.edges if len(e.link_faces)==1 and near(e.verts[0].co) and near(e.verts[1].co)]; N={}
    for e in E:
        a,b=e.verts; N.setdefault(a,[]).append(b); N.setdefault(b,[]).append(a)
    best=[]; left=set(N)
    while left:
        a=left.pop(); P=[a]
        for _ in range(2):
            while True:
                n=[b for b in N[P[-1]] if b in left]
                if not n: break
                left.discard(n[0]); P.append(n[0])
            P.reverse()
        if len(P)>len(best): best=P
    out=[v.co.copy() for v in best]; bm.free(); return out
def spaced(P,n,closed=True):
    Q=P+[P[0]] if closed else P; L=[0]
    for a,b in zip(Q,Q[1:]): L.append(L[-1]+(b-a).length)
    out=[]; j=0
    for i in range(n):
        t=L[-1]*i/(n if closed else n-1)
        while j<len(Q)-2 and L[j+1]<t: j+=1
        out.append(Q[j].lerp(Q[j+1],(t-L[j])/max(1e-9,L[j+1]-L[j])))
    return out
def smooth(P,k=4):
    for _ in range(k): P=[(P[i-1]+P[i]*2+P[(i+1)%len(P)])/4 for i in range(len(P))]
    return P
# ---- 0: the man, the tunic of fine linen and the sash
b=F['body']; trim(b,lambda c:not(c.z>1.34 and abs(c.x)<.14 or abs(c.x)>.245 and c.z<1.03 or c.z<.14)); b['mat']='skin'
F['eyes']['mat']='eye'; bpy.data.objects.remove(F.pop('hair'))
for n in('skirt','tunic','sleeve.L','sleeve.R'): F[n]['mat']='whitelinen'
for n in('skirt','tunic'): F[n+'0']=twin(F[n],'whitelinen')
body=bvh([F['tunic'],F['skirt']]); CY=-.012*K
for s in(1,-1):
    E=[v.co for v in F['eyes'].data.vertices if v.co.x*s>0]; c=(Vector([min(p[k] for p in E) for k in range(3)])+Vector([max(p[k] for p in E) for k in range(3)]))/2; r=(max(p.x for p in E)-min(p.x for p in E))/2; c.y=min(p.y for p in E)+r; R=Matrix.Rotation(pi/2,3,'X')
    for a,k,m in((30,1.012,'iris'),(13,1.022,'hair')): lathe([(r*k*sin(radians(a*i/8)),r*k*cos(radians(a*i/8))) for i in range(9)],24,c,m,n=0,turn=R)
# how far the clothes reach from the upright axis, at each height and angle (angle 0 is the front)
NA,NZ=120,64; Z0,Z1=.30,1.36
def reach(z,a):
    d=Vector((sin(a),-cos(a),0)); H=Vector((0,CY,z)); hit=body.ray_cast(H+d*.6,-d,.6); return (hit[0]-H).length if hit[0] else None
T=[[reach(Z0+(Z1-Z0)*j/NZ,2*pi*i/NA) for i in range(NA)] for j in range(NZ+1)]
for j in range(NZ+1):
    for i in range(NA):
        if T[j][i] is None: T[j][i]=T[j-1][i]
        if j*(Z1-Z0)/NZ+Z0>1.0: T[j][i]=min(T[j][i],.20)
def soft(T,ka,kz):
    for _ in range(ka): T=[[(r[i-1]+2*r[i]+r[(i+1)%NA])/4 for i in range(NA)] for r in T]
    for _ in range(kz): T=[[(T[max(0,j-1)][i]+2*T[j][i]+T[min(NZ,j+1)][i])/4 for i in range(NA)] for j in range(NZ+1)]
    return T
TS=soft([[max(r[i-2],r[i-1],r[i],r[(i+1)%NA],r[(i+2)%NA]) for i in range(NA)] for r in T],10,6)
def R_(z,a):
    u=(a/(2*pi)%1)*NA; v=max(0,min(NZ-1e-6,(z-Z0)/(Z1-Z0)*NZ)); i,j=int(u)%NA,int(v); fu,fv=u-int(u),v-j; g=lambda q:TS[q][i]*(1-fu)+TS[q][(i+1)%NA]*fu; return g(j)*(1-fv)+g(j+1)*fv
def on(z,a,out=0): r=R_(z,a)+out; return Vector((r*sin(a),CY-r*cos(a),z))
def band(z0,z1,out,mat,a0=0,a1=2*pi,n=160,thick=.004,bulge=.002,rows=6,tilt=0):
    """A woven band round the body."""
    return cloth(lambda u,v:on(z0+(z1-z0)*v,a0+(a1-a0)*u,out+bulge*sin(pi*v)),n,rows,thick,mat,1)
def put_belt(z,h,out,cols,**k):
    """A band woven in stripes: cols are (share of the height, material)."""
    L=[]; y=z-h/2; tot=sum(c[0] for c in cols)
    for w,m in cols: L.append(band(y,y+h*w/tot,out,m,rows=2 if w<3 else 4,**k)); y+=h*w/tot
    return L
SASH=[(2,'purple'),(2,'bluewool'),(6,'whitelinen'),(2,'redwool'),(6,'whitelinen'),(2,'bluewool'),(2,'purple')]
put_belt(Z,.065,.002,SASH,thick=.003,n=100)
for s,a in((1,.10),(-1,-.06)):                                                      # its ends, between the tunic and the robe
    for q,(w,m) in enumerate([(1,'bluewool'),(3,'whitelinen'),(1,'redwool'),(3,'whitelinen'),(1,'purple')]):
        x0=[0,1,4,5,8][q]/9-.5; cloth(lambda u,v:on(Z-.02-.46*u,a+s*.03*u+(x0+w/9*v)*.20,.004+.003*(s>0)),40,2,.002,m)
# ---- 1: the robe, all of blue cloth, without sleeves, woven with a strong edge round its neck
put(step=1,mat='bluewool'); HEM=.40
def robe_(z,a,out=0):
    t=max(0,min(1,(Z-z)/(Z-HEM))); w=.011*t**.7*(sin(11*a+1.3*sin(2*a))+.55*sin(19*a+2+1.1*sin(3*a))); r=R_(z,a)+.013+.030*t+w+out; return Vector((r*sin(a),CY-r*cos(a),z))
sk=cloth(lambda u,v:robe_(Z+.012-(Z+.012-HEM)*v,2*pi*u),170,16,0,'bluewool',1); bpy.data.objects.remove(F.pop('skirt0'))
tu=F['tunic0']; tu['mat']='bluewool'; tu['step']=1
for s,S in((1,'L'),(-1,'R')):
    a,c=J['upperarm01.'+S],J['lowerarm01.'+S]; d=(c-a).normalized(); d=(d+Vector((s*.9,0,.25))).normalized(); slice_(tu,a+Vector((s*.030,0,-.012)),d)
slice_(tu,(0,0,J['neck01'].z+.006),(0,0,1))
me=tu.data
trim(F['tunic'],lambda c:c.z>J['neck01'].z+.012); apply(tu,'SMOOTH',factor=.5,iterations=14)
SEAM=bvh([tu]); WS=.045                                                             # the fold that the falling cloth left down the back
for v in tu.data.vertices:
    if abs(v.co.x)<WS and v.co.y>.01:
        y=[(SEAM.ray_cast(Vector((s*WS,.5,v.co.z)),Vector((0,-1,0)),.6)[0] or v.co).y for s in(-1,1)]; f=(v.co.x+WS)/(2*WS); v.co.y=y[0]*(1-f)+y[1]*f
apply(tu,'SMOOTH',factor=.5,iterations=4)
N=[v.normal.copy() for v in tu.data.vertices]
for v,n in zip(tu.data.vertices,N): v.co+=n*.011
NECK=rim(tu,lambda c:c.z>J['neck01'].z-.05); print('NECK',len(NECK)); apply(tu,'DECIMATE',ratio=.10); apply(tu,'SOLIDIFY',thickness=.003,offset=-1)
for n,r in(('skirt',.13),('tunic',.05),('sleeve.L',.24),('sleeve.R',.24),('body',.62)): apply(F[n],'DECIMATE',ratio=r)
neck=smooth(spaced(NECK,90),6); tube([p+Vector((0,0,.001)) for p in neck],.0070,10,'bluewool',closed=True,flat=1.3); rope([p*1.0+Vector((0,0,.0095)) for p in neck],.0022,46,'bluewool',closed=True,seg=5)
H=[robe_(HEM,2*pi*i/300) for i in range(300)]; tube(H[::2],.0042,8,'bluewool',closed=True)
POM=36; PL=along(spaced(H,POM*2)); cols=('bluewool','purple','redwool')
def pomegranate(mat):                                                              # a ball of yarn with the crown of the fruit
    o=lathe([(0,-.0300),(.0075,-.0290),(.0135,-.0215),(.0155,-.0140),(.0130,-.0055),(.0060,-.0008),(.0030,0)],14,mat=mat,n=2,sharp=0); L=[o]
    L.append(lathe([(.0030,-.0285),(.0042,-.0320),(.0062,-.0365),(.0050,-.0362),(.0030,-.0330),(0,-.0325)],14,mat=mat,n=2,sharp=0))
    for k in range(7): a=2*pi*k/7; L.append(tube([(.0157*sin(t)*cos(a+t*.35),.0157*sin(t)*sin(a+t*.35),-.0148-.0150*cos(t)) for t in[.25+2.6*i/8 for i in range(9)]],.0011,4,mat))
    L.append(tube([(0,0,-.002),(0,0,.006)],.0016,6,mat)); return join(L)
for k,m in enumerate(cols): again(pomegranate(m),[PL[i*2]@Matrix.Translation((0,0,-.004)) for i in range(k,POM,3)])
bell=join([lathe([(0,-.0045),(.0030,-.0050),(.0050,-.0085),(.0062,-.0160),(.0078,-.0235),(.0100,-.0275),(.0102,-.0290),(.0090,-.0285),(.0070,-.0235),(.0052,-.0160),(.0040,-.0095),(0,-.0070)],16,mat='gold',n=2,sharp=0),tube([(.0026*cos(t),0,-.0026+.0026*sin(t)) for t in[2*pi*i/16 for i in range(16)]],.0008,6,'gold',closed=True,up=(0,1,0)),tube([(0,0,-.008),(0,0,-.0285)],.0009,6,'gold'),lathe([(0,-.0335),(.0022,-.0325),(.0026,-.0300),(.0016,-.0280),(0,-.0275)],12,mat='gold',n=2,sharp=0)])
again(bell,[PL[i*2+1]@Matrix.Translation((0,0,-.003)) for i in range(POM)])
# ---- 2: the ephod of gold, blue, purple, scarlet and linen, its two shoulder pieces and its waistband
put(step=2,mat='fineyarn'); TOP,LOW=1.245,.745; OUT=.019; AF=radians(80); AB=radians(74)
robe=bvh([tu,sk])
def over(z,a,out):
    d=Vector((sin(a),-cos(a),0)); H0=Vector((0,CY,z)); q=robe.ray_cast(H0+d*.6,-d,.6)[0]; return min((q-H0).length,R_(z,a)+.026)+out if q else R_(z,a)+out+.02
def sheet(a0,a1,z0,z1,n=72,m=52,out=.005):
    G=[[over(z0+(z1-z0)*j/m,a0+(a1-a0)*i/n,out) if abs(sin(a0+(a1-a0)*i/n))<.93 or z0+(z1-z0)*j/m<1.15 else None for i in range(n+1)] for j in range(m+1)]
    for r in G:
        for i in range(n+1):
            if r[i] is None: r[i]=min([x for x in r if x],key=lambda x:abs(x-.17))
    G=[[max(G[jj][ii] for jj in range(max(0,j-1),min(m,j+1)+1) for ii in range(max(0,i-2),min(n,i+2)+1)) for i in range(n+1)] for j in range(m+1)]
    for _ in range(9): G=[[(G[max(0,j-1)][i]+G[min(m,j+1)][i]+G[j][max(0,i-1)]+G[j][min(n,i+1)]+2*G[j][i])/6 for i in range(n+1)] for j in range(m+1)]
    def f(u,v,more=0):
        x,y=u*n,v*m; i,j=min(n-1,int(x)),min(m-1,int(y)); p,q=x-i,y-j; r=(G[j][i]*(1-p)+G[j][i+1]*p)*(1-q)+(G[j+1][i]*(1-p)+G[j+1][i+1]*p)*q+more; a=a0+(a1-a0)*u; return Vector((r*sin(a),CY-r*cos(a),z0+(z1-z0)*v))
    return f
def whole(a0,a1,z0,z1,name):
    f=sheet(a0,a1,z0,z1); L=(z1-z0); W=abs(a1-a0)*.17; o=cloth(lambda u,v:f(u,v),44,32,.004,'fineyarn'); g=o.data.attributes['grain']
    for d in g.data: d.vector=(d.vector.x*W,d.vector.y*L,0)
    P=[(0,1-i/60) for i in range(60)]+[(i/60,0) for i in range(60)]+[(1,i/60) for i in range(61)]; rope([f(min(.997,max(.003,u)),max(.004,v),.003) for u,v in P],.0030,60,'gold',seg=5)
    return f
FR=whole(-AF,AF,LOW,TOP,'front'); BA=whole(pi-AB,pi+AB,LOW,TOP,'back')
def shoulder(s):                                                                    # the shoulder pieces, joined to front and back
    X=.118*s; W=.062; NS=48
    def prof(x,t):
        o=Vector((x,CY+.004,1.27)); d=Vector((0,-cos(t),sin(t))); q=robe.ray_cast(o+d*.5,-d,.5)[0]; return (q-o).length if q else None
    A0,A1=radians(-8),radians(188); G=[[prof(X+W*(i/6-.5),A0+(A1-A0)*j/NS) or .1 for i in range(7)] for j in range(NS+1)]
    for _ in range(8): G=[[(G[max(0,j-1)][i]+G[min(NS,j+1)][i]+G[j][max(0,i-1)]+G[j][min(6,i+1)]+2*G[j][i])/6 for i in range(7)] for j in range(NS+1)]
    def f(u,v,more=0):
        x,y=u*6,v*NS; i,j=min(5,int(x)),min(NS-1,int(y)); p,q=x-i,y-j; r=(G[j][i]*(1-p)+G[j][i+1]*p)*(1-q)+(G[j+1][i]*(1-p)+G[j+1][i+1]*p)*q+.0075+more; t=A0+(A1-A0)*v; return Vector((X+W*(u-.5),CY+.004-r*cos(t),1.27+r*sin(t)))
    o=cloth(lambda u,v:f(u,v),8,60,.004,'fineyarn')
    for d in o.data.attributes['grain'].data: d.vector=(d.vector.x*W,d.vector.y*.42,0)
    for e in(.03,.97): rope([f(e,v/64,.003) for v in range(65)],.0026,24,'gold',seg=5)
    return f
SL,SR=shoulder(1),shoulder(-1)
def weave(o,W,L):
    for d in o.data.attributes['grain'].data: d.vector=(d.vector.x*W,d.vector.y*L,0)
def belt(z,h,cols,out):
    G=[[max(over(z+dz,2*pi*i/180,0) for dz in(-h/2,0,h/2)) for i in range(180)]]
    g=G[0]; g=[max(g[i-2],g[i-1],g[i],g[(i+1)%180],g[(i+2)%180]) for i in range(180)]
    for _ in range(8): g=[(g[i-1]+2*g[i]+g[(i+1)%180])/4 for i in range(180)]
    def f(u,zz,more=0): x=u%1*180; i=int(x)%180; r=g[i]*(1-x+int(x))+g[(i+1)%180]*(x-int(x))+out+more; a=2*pi*u; return Vector((r*sin(a),CY-r*cos(a),zz))
    y=z-h/2; tot=sum(c[0] for c in cols)
    for w,m in cols: k=h*w/tot; weave(cloth(lambda u,v:f(u,y+k*v,.0015*sin(pi*v)),110,2,.004,m),1.1,k); y+=k
    for e in(-1,1): rope([f(i/240,z+e*h/2,.002) for i in range(240)],.0028,60,'gold',closed=True,seg=5)
    return f
WB=belt(Z,.070,[(2,'redwool'),(2,'purple'),(2,'bluewool'),(5,'fineyarn'),(2,'bluewool'),(2,'purple'),(2,'redwool')],.013)
for s in(1,-1):                                                                     # its ends, tied in front
    en=lambda u,v,m=0:FR(.5+(s*(.016+.035*u)+(v-.5)*.034)/(2*AF*.19),((Z-.02)-.24*u-LOW)/(TOP-LOW),.010+.004*(s>0)+.010*(1-u)+m)
    weave(cloth(lambda u,v:en(u,v),30,3,.0025,'fineyarn'),.24,.034); rope([en(u,v,.0015) for u,v in[(i/24,.04) for i in range(24)]+[(1,.04+.92*i/5) for i in range(5)]+[(1-i/24,.96) for i in range(25)]],.0016,26,'gold',seg=5)
kn=lambda u,v,m=0:WB((v-.5)*.036/(2*pi*.17),Z-.046+.092*u,.0055+.0085*sin(pi*u)**.5+m)
weave(cloth(lambda u,v:kn(u,v),16,3,.003,'fineyarn'),.10,.036)
for e in(.04,.96): rope([kn(i/16,e,.002) for i in range(17)],.0016,8,'gold',seg=5)
# ---- 3: the two onyx stones of the shoulder pieces, as on the page of the breastpiece
def part_of(steps,keep,M,k,most=10**9):
    """The pieces of the breastpiece that keep() accepts."""
    out=[]
    with bpy.data.libraries.load(os.path.join(BUILD,'breastpiece.blend')) as (a,c): c.objects=a.objects
    for o in c.objects:
        if o.type!='MESH' or o['step'] not in steps: continue
        m=sum((Vector(x) for x in o.bound_box),Vector())/8
        if not keep(m): continue
        o.data=o.data.copy(); mat=o['mat']; link(o,mat); o.data.transform(M); o.matrix_world=Matrix(); o['step']=k; out.append(o); m_=sum(len(p.vertices)-2 for p in o.data.polygons)
        if m_>600: apply(o,'DECIMATE',ratio=.38 if 'copies' not in o.name else .6)
    return out
STONE={}
for s,f in((1,SL),(-1,SR)):
    V_=.335; p=f(.5,V_,.003); up=(f(.5,V_+.04)-f(.5,V_-.04)).normalized(); side=Vector((1,0,0)); n=side.cross(up).normalized(); M=Matrix((side,up,n)).transposed().to_4x4(); M=Matrix.Translation(p)@M@Matrix.Translation((-s*.128,-.236,-.0012)); part_of((6,),lambda m:m.x*s>0,M,3); STONE[s]=M
# ---- 4: the breastpiece over the heart, its chains above and its blue cords below
CZ=1.195; p0=FR(.5,(CZ-LOW)/(TOP-LOW)) if CZ<TOP else on(CZ,0,.03); tilt=radians(7)
side=Vector((1,0,0)); up=Vector((0,sin(tilt),cos(tilt))); n=side.cross(up); M0=Matrix((side,up,n)).transposed().to_4x4()
near=max((FR(u/20,max(0,min(1,(CZ+dz-LOW)/(TOP-LOW)))).dot(n)) for u in range(7,14) for dz in(-.11,-.05,0,.04)); BP=Matrix.Translation(Vector((0,0,CZ))+n*(near+.0045-Vector((0,0,CZ)).dot(n)))@M0
for o in part_of(range(5),lambda m:True,BP,4): pass
for o in part_of((5,),lambda m:abs(m.y)>.09 and abs(m.x)<.1215 and not(abs(m.x)>.1165 and m.y>0),BP,4): pass
put(step=4); E=SPAN/2
def loop(at,r,t,ax,mat='gold'):
    n=Vector(ax).normalized(); u=n.orthogonal().normalized(); v=n.cross(u); return tube([Vector(at)+u*r*cos(2*pi*i/28)+v*r*sin(2*pi*i/28) for i in range(28)],t,8,mat,closed=True,up=n)
def clear(p,more):
    """Moves a point of a chain out of the cloth."""
    h=min((x for x in(robe.find_nearest(p),) if x[0]),key=lambda x:x[3]); return p
for s,f in((1,SL),(-1,SR)):
    a=BP@Vector((s*(E-.004),E+.010,.0050)); z=STONE[s]@Vector((s*.128,.236-.030,.0065)); m=a.lerp(z,.5); out=Vector((0,-1,.25)).normalized()
    P=catmull([a,a.lerp(z,.25)+out*.006+Vector((s*.006,0,0)),m+out*.009+Vector((-s*.004,0,0)),a.lerp(z,.75)+out*.007+Vector((s*.003,0,0)),z],22); rope(P,.0027,26,'gold',strands=3,seg=6)
    r0=FR(.5+s*.155/(2*AF*.19),(Z+.052-LOW)/(TOP-LOW),.006); loop(r0,.0062,.0011,(0,1,0)); c=BP@Vector((s*(E+.008),-E+.010,.0050)); P=catmull([c,c.lerp(r0,.4)+out*.005+Vector((0,0,-.006)),c.lerp(r0,.75)+out*.004,r0],18); rope(P,.0024,16,'bluewool',strands=2,seg=6); tube(catmull([r0,r0+Vector((s*.004,-.004,-.018)),r0+Vector((s*.002,-.005,-.040))],8),.0018,6,'bluewool')
# ---- 5: the turban of fine linen, and on a blue cord the plate of pure gold
put(step=5,mat='whitelinen'); HY=J['head'].y*.5-.006; CX=(0,-.030,0); HC=-.034
def turban(u,v):
    a=2*pi*u; t=v; q=(1-t)**.55 if t>.55 else 1; z=1.600+.138*sin(t*pi/2)**.9; prof=(.088+.046*sin(min(1,t/.80)*pi*.72)**.75 if t<.70 else .1195*sqrt(max(0,1-((t-.70)/.30)**2)))
    w=v*8.0+.55*sin(a+.5)+.25*sin(2*a+1.1); fold=abs(sin(pi*w))**.45; r=prof+.0060*fold*min(1,(1-v)*5); tip=.018*cos(a); return Vector((r*sin(a),HC-r*1.16*cos(a),z+tip*(1-.6*t)*.9))
cloth(turban,90,52,0,'whitelinen')
P=[turban(.56+.10*i/12,.18+.50*i/12)+Vector((0,.004,0)) for i in range(13)]
TB=BVHTree.FromPolygons(*(lambda V:([v for r in V for v in r],[[i*61+j,i*61+j+1,(i+1)*61+j+1,(i+1)*61+j] for i in range(120) for j in range(60)]))([[turban(i/120,j/60*.8) for j in range(61)] for i in range(121)]))
def fore(a,z,out):
    d=Vector((sin(a),-cos(a),0)); o=Vector((0,HC,z)); q=TB.ray_cast(o+d*.4,-d,.4)[0]; return (q-o).length if q else .12
ZP=1.640; HP=.040; AP=radians(40); g=[max(fore(-AP*1.05+2.1*AP*i/40,ZP+dz,0) for dz in(-.018,0,.018)) for i in range(41)]; 
for _ in range(12): g=[(g[max(0,i-1)]+2*g[i]+g[min(40,i+1)])/4 for i in range(41)]
def plate(u,v,more=0): x=(AP*u/(1.05*AP)*.5+.5)*40; i=min(39,int(x)); r=g[i]*(1-x+i)+g[i+1]*(x-i)+.0035+more; a=AP*u; return Vector((r*sin(a),HC-r*cos(a),ZP+HP/2*v))
cloth(lambda u,v:plate(2*u-1,2*v-1),60,8,.0016,'gold'); tube([plate(x,y,.0006) for x,y in[(-1+2*i/50,-1) for i in range(50)]+[(1,-1+2*i/10) for i in range(10)]+[(1-2*i/50,1) for i in range(50)]+[(-1,1-2*i/10) for i in range(10)]],.0012,6,'gold',closed=True)
W2=2*AP*.135; write('קדש ליהוה',.0200,lambda x,y:plate(x/(W2/2),y/(HP/2),.0006),W2*.84,'cutink',.15)
C=[plate(-1+2*i/30,.0,.0) for i in range(31)]
def cord(zf,zb,out): return [(lambda a:(lambda r:Vector((r*sin(a),HC-r*cos(a),zf+(zb-zf)*(1-cos(a))/2)))(fore(a,zf+(zb-zf)*(1-cos(a))/2,0)+out))(AP*.93+(2*pi-1.86*AP)*i/120) for i in range(121)]
Q=cord(ZP+.002,ZP+.022,.004); Q=[plate(.90,0,.002)]+smooth(Q,0)+[plate(-.90,0,.002)]; rope(Q,.0032,60,'bluewool',strands=2,seg=6)
for s in(1,-1): loop(plate(s*.93,0,.0016),.0030,.0009,(s*sin(AP),-cos(AP),0)); k=Q[61]; rope(catmull([k,k+Vector((s*.012,.012,-.020)),k+Vector((s*.018,.010,-.075)),k+Vector((s*.022,.014,-.130))],12),.0028,12,'bluewool',strands=2,seg=6)
# the beard of Aaron, Psalm 133:2: it ran down on the collar of his robes
put(step=0,mat='hair'); MO=J['head']
def beard(u,v):
    a=radians(-84+168*u); k=abs(2*u-1); z=1.495+.075*k**2.0-v*(.150-.085*k**1.6); w=1-.50*v**1.6; lock=.0022*sin(u*70+3*sin(v*5))*min(1,v*4); return Vector((sin(a)*(.079*w+lock),-.046-cos(a)*(.100*w+.024*sin(pi*min(1,v*1.05))*(1-k)+lock),z))
cloth(beard,72,16,.006,'hair')
for s in(1,-1):
    for k in range(5): tube([(s*(.003+(.036+.002*k)*t),-.046-.1020+.016*t*t-.0012*k,1.5185+.0035*(2-k)*(1-t)-.016*t*t) for t in[i/8 for i in range(9)]],lambda q:.0034*sin(pi*(.22+.70*q)),6,'hair')
def nape(u,v):
    a=radians(84+192*u); k=abs(2*u-1); z=1.640-(.170-.050*k**3)*v+.004*sin(u*60)*v; w=.088+.012*v-.022*max(0,v-.62)**1.3*(1-k); lock=.0030*abs(sin(u*33+.9*sin(v*4)))**.6+.0012*sin(u*130+5*v); return Vector((sin(a)*(w+lock),-.040-cos(a)*(w*1.12+lock),z))
cloth(nape,96,12,.008,'hair')
EY=sum((v.co for v in F['eyes'].data.vertices),Vector())/len(F['eyes'].data.vertices); FB=bvh([F['body']])
for s in(1,-1):
    for k in range(3):
        P=[]
        for i in range(9):
            q=i/8; x=s*(.012+.036*q); z=EY.z+.0195+.0055*sin(pi*min(1,q*1.15))-.0035*q+.0016*(k-1)*(1-q*.6); h_=FB.ray_cast(Vector((x,-.4,z)),Vector((0,1,0)),.5)[0]; P.append((h_ or Vector((x,-.13,z)))+Vector((0,-.0004,0)))
        tube(P,lambda q:.0021*sin(pi*(.20+.70*q)),5,'hair')
save('highpriest')
