"""Goliath of Gath, 1 Samuel 17:4-7, 45 and 51: six cubits and a span; helmet, coat of scales and greaves of bronze, a javelin of bronze
between his shoulders, a sword in its sheath, a spear with a point of iron, and the man who carried his body shield.
The point of 600 shekels (11.4 g each) weighs 6.8 kg, which is 870 cubic centimetres of iron; its size follows from that."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
from mathutils.bvhtree import BVHTree
new(); random.seed(17); HIGH=6*CUBIT+SPAN
put(step=0,mat='skin'); F={o.name:o for o in load(('body','eyes'),'posed-giant.blend')}; B=F['body']
lo,hi=min(v.co.z for v in B.data.vertices),max(v.co.z for v in B.data.vertices); K=(HIGH-.018)/(hi-lo); UP=Matrix.Translation((0,0,.018))@Matrix.Scale(K,4)@Matrix.Translation((0,0,-lo))
for o in F.values(): o.data.transform(UP)
J={k:UP@Vector(v) for k,v in json.load(open(BUILD+'/joints-giant.json')).items()}; GR={k:[UP@Vector(p) for p in v] for k,v in json.load(open(BUILD+'/grip-giant.json')).items()}
def bvh(L):
    V=[];P=[]
    for o in L: n=len(V); V+=[v.co.copy() for v in o.data.vertices]; P+=[[n+i for i in p.vertices] for p in o.data.polygons]
    return BVHTree.FromPolygons(V,P)
def twin(o,mat): q=o.copy(); q.data=o.data.copy(); return link(q,mat)
def trim(o,bad):
    bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.delete(bm,geom=[v for v in bm.verts if bad(v.co)],context='VERTS'); bm.to_mesh(o.data); bm.free(); return o
def weave(o,W,L):
    for d in o.data.attributes['grain'].data: d.vector=(d.vector.x*W,d.vector.y*L,0)
    return o
def along_arm(p,S): a,b=J['upperarm01.'+S],J['lowerarm01.'+S]; d=b-a; return (p-a).dot(d)/d.length_squared
def near(p,a,b): d=b-a; k=max(0,min(1,(p-a).dot(d)/d.length_squared)); return (p-a-d*k).length
def arm(p):                                                                          # what belongs to an arm, from a little below the shoulder
    for s,S in((1,'L'),(-1,'R')):
        q=[J[n+'.'+S] for n in('upperarm01','lowerarm01','wrist','finger3-1','finger3-3')]
        if p.x*s>.20 and along_arm(p,S)>.12 and min(near(p,a,b) for a,b in zip(q,q[1:]))<(.135 if (p-q[0]).length<.62 else .17) and not(p.z<WA_ and abs(p.x)<.36): return True
    return False
WA_=J['spine03'].z
ALL=bvh([B]); B0=twin(B,'leather'); bpy.context.scene.collection.objects.unlink(B0); T=twin(B,'leather'); trim(T,lambda c:arm(c) or c.z>J['neck01'].z+.05); TORSO=bvh([T]); bpy.data.objects.remove(T)
CY=J['spine03'].y-.03; WA=J['spine03'].z
def ring(z,out,n=144,soft=10,tree=TORSO,cap=.42):
    """How far the clothes stand from the upright axis at the height z, smooth all round."""
    g=[]
    for i in range(n):
        a=2*pi*i/n; d=Vector((sin(a),-cos(a),0)); o=Vector((0,CY,z)); q=tree.ray_cast(o+d*.8,-d,.8)[0]; g.append(min(cap,(q-o).length) if q else None)
    k=[x for x in g if x]; g=[x or sum(k)/len(k) for x in g]; g=[max(g[i-3],g[i-2],g[i-1],g[i],g[(i+1)%n],g[(i+2)%n],g[(i+3)%n]) for i in range(n)]
    for _ in range(soft): g=[(g[i-1]+2*g[i]+g[(i+1)%n])/4 for i in range(n)]
    return [x+out for x in g]
def shell(z0,z1,m,out,n=144):
    G=[ring(z0+(z1-z0)*j/m,0,n) for j in range(m+1)]
    for _ in range(4): G=[[(G[max(0,j-1)][i]+2*G[j][i]+G[min(m,j+1)][i])/4 for i in range(n)] for j in range(m+1)]
    def f(u,v,more=0):
        x,y=(u%1)*n,max(0,min(1,v))*m; i,j=int(x)%n,min(m-1,int(y)); p,q=x-int(x),y-j; r=(G[j][i]*(1-p)+G[j][(i+1)%n]*p)*(1-q)+(G[j+1][i]*(1-p)+G[j+1][(i+1)%n]*p)*q+(out(v) if callable(out) else out)+more; a=2*pi*u; return Vector((r*sin(a),CY-r*cos(a),z0+(z1-z0)*v))
    return f
# ---- 0: the man in a short tunic of wool, with sandals
KNEE=J['lowerleg01.L'].z; HEM=KNEE+.13
skirt=shell(HEM,WA+.05,16,lambda v:.022+.026*(1-v)); weave(cloth(lambda u,v:skirt(u,v,(1-v)**.7*.016*(sin(2*pi*u*13+2*sin(2*pi*u*2))+.5*sin(2*pi*u*23))),150,18,.006,'redwool'),2.0,.7)
NB_=bvh([B0]); NC=Vector((0,J['neck01'].y+.02,J['neck01'].z-.005))
def collar(u,v):
    a=2*pi*u; d=Vector((sin(a),-cos(a),0)); z=NC.z-.13*v-.055*max(0,cos(a))*(1-v*.3)+.01*max(0,-cos(a)); o=Vector((NC.x,NC.y,z)); q=NB_.ray_cast(o+d*.45,-d,.45)[0]; r=(q-o).length if q else .15; return o+d*(min(r,.27)+.010+.006*v)
cloth(collar,72,8,.006,'redwool'); tube([collar(i/72,0) for i in range(72)],.0065,8,'redwool',closed=True)
trim(B,lambda c:not arm(c) and HEM+.10<c.z<J['neck01'].z-.10 and abs(c.x)<.60 ); B['mat']='skin'
F['eyes']['mat']='eye'
for s in(1,-1):
    E=[v.co for v in F['eyes'].data.vertices if v.co.x*s>0]; c=(Vector([min(p[k] for p in E) for k in range(3)])+Vector([max(p[k] for p in E) for k in range(3)]))/2; r=(max(p.x for p in E)-min(p.x for p in E))/2; c.y=min(p.y for p in E)+r; R=Matrix.Rotation(pi/2,3,'X')
    for a,k,m in((30,1.012,'iris'),(13,1.022,'hair')): lathe([(r*k*sin(radians(a*i/8)),r*k*cos(radians(a*i/8))) for i in range(9)],24,c,m,n=0,turn=R)
    for k in range(3):                                                               # eyebrows
        P=[]
        for i in range(9): q=i/8; x=s*(.022+.060*q); z=c.z+.033+.008*sin(pi*min(1,q*1.15))-.006*q+.0028*(k-1)*(1-q*.6); P.append((ALL.ray_cast(Vector((x,-.8,z)),Vector((0,1,0)),1)[0] or Vector((x,-.2,z)))+Vector((0,-.0008,0)))
        tube(P,lambda q:.0038*sin(pi*(.20+.70*q)),5,'hair')
    FT=[v.co for v in B.data.vertices if v.co.z<.10 and v.co.x*s>0]; fx,fy=sum(p.x for p in FT)/len(FT),sum(p.y for p in FT)/len(FT)          # sandals, turned like the foot
    an=.5*math.atan2(2*sum((p.x-fx)*(p.y-fy) for p in FT),sum((p.x-fx)**2-(p.y-fy)**2 for p in FT)); ax=Vector((cos(an),sin(an),0)); ax=ax if ax.y<0 else -ax; sd=Vector((-ax.y,ax.x,0)); O=Vector((fx,fy,0)); L1=max((p-O).dot(ax) for p in FT)+.008; L0=min((p-O).dot(ax) for p in FT)-.008; W1=max(abs((p-O).dot(sd)) for p in FT)+.006
    out=lambda t,h:O+ax*((L0+L1)/2+(L1-L0)/2*cos(t))+sd*(W1*(.86+.14*cos(t))*sin(t))+Vector((0,0,h)); loft([[out(2*pi*i/44,h) for i in range(44)] for h in(0,.017)],'leather')
    for y,h in((.30,.085),(.62,.055)):
        P=[]
        for i in range(17): t=pi*i/16; p=O+ax*(L0+(L1-L0)*y)+sd*(W1*1.02*cos(t))+Vector((0,0,.01+.20*sin(t))); q=ALL.ray_cast(p,(O+ax*(L0+(L1-L0)*y)+Vector((0,0,.03))-p).normalized(),.4)[0]; P.append((q or p)+(p-(O+ax*(L0+(L1-L0)*y))).normalized()*.004)
        tube(P,.0085,8,'leather',flat=.45)
# ---- 1: the coat of scales, sewn on leather in rows that cover each other
put(step=1,mat='bronze'); SW,SH=.056,.078; DZ,DX=.050,.0505; LOW,ARMPIT=WA-.42,J['upperarm01.L'].z-.10
def scale():
    """One scale of bronze: straight above, round below, with a ridge down its middle; its upper edge at the origin, hanging down, outwards along -y."""
    bm=bmesh.new(); V=[]
    for i in range(6):
        t=i/5; w=SW/2*(1 if t<.55 else sqrt(max(.02,1-((t-.55)/.45)**2))); V.append([bm.verts.new((x*w,-(.0042*(1-abs(x)**1.4)+.0016)-.0035*t,-SH*t)) for x in(-1,-.55,0,.55,1)])
    for a,b in zip(V,V[1:]):
        for j in range(4): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
    o=mesh('scale',bm,'bronze',sharp=0); return o
PL=[]
def lay(p,n,down): n=n.normalized(); z=-(down-n*down.dot(n)).normalized(); x=(-n).cross(z); M=Matrix((x,-n,z)).transposed().to_4x4(); PL.append(Matrix.Translation(p)@M@Matrix.Rotation(-.05,4,'X'))
def solid(L,voxel,soft):
    """One closed skin round several pieces."""
    o=join(L); apply(o,'REMESH',mode='VOXEL',voxel_size=voxel,use_smooth_shade=True); apply(o,'SMOOTH',factor=.5,iterations=soft); return o
hull=shell(LOW-.02,WA+.16,16,lambda v:.006+.036*max(0,(.55-v)/.55)); N_=72
skirt_=loft([[hull(i/N_,j/12) for i in range(N_)] for j in range(13)],'leather')                       # round both thighs at once
up_=link(bpy.data.objects.new('up',bpy.data.meshes.new_from_object(B0)),'leather')
def outside(p):
    if p.z<WA-.02: return True
    if p.z>J['neck01'].z+.10 or (p.z>J['neck01'].z-.01 and abs(p.x)<.17 and p.y<J['neck01'].y+.03): return True
    return any(p.x*s>.20 and along_arm(p,S)>.70 and near(p,J['upperarm01.'+S],J['wrist.'+S])<.20 for s,S in((1,'L'),(-1,'R')))
trim(up_,outside); bm=bmesh.new(); bm.from_mesh(up_.data); bmesh.ops.holes_fill(bm,edges=bm.edges,sides=0); bm.to_mesh(up_.data); bm.free()
SK=solid([up_,skirt_],.020,8); TN=twin(SK,'redwool'); TN['step']=0
for v,n_ in [(v,v.normal.copy()) for v in TN.data.vertices]: v.co+=n_*.007
for v,n_ in [(v,v.normal.copy()) for v in SK.data.vertices]: v.co+=n_*.026
apply(SK,'SMOOTH',factor=.5,iterations=6)
NK=Vector((0,J['neck01'].y+.035,J['neck01'].z-.045)); NN=Vector((0,-.42,1)).normalized()                # the plane of the neck opening, lower in front
def slice_(o,co,no):
    bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.bisect_plane(bm,geom=bm.verts[:]+bm.edges[:]+bm.faces[:],plane_co=co,plane_no=no,clear_outer=True); bm.to_mesh(o.data); bm.free(); return o
for s,S in((1,'L'),(-1,'R')): a,b=J['upperarm01.'+S],J['lowerarm01.'+S]; d=(b-a).normalized(); bm=bmesh.new(); bm.from_mesh(SK.data); g=[x for x in bm.faces if x.calc_center_median().x*s>.30]; g+=list({e for f in g for e in f.edges})+list({v for f in g for v in f.verts}); bmesh.ops.bisect_plane(bm,geom=g,plane_co=a.lerp(b,.66),plane_no=d,clear_outer=True); bm.to_mesh(SK.data); bm.free()
slice_(SK,(0,0,LOW),(0,0,-1))
for s,S in((1,'L'),(-1,'R')): a,b=J['upperarm01.'+S],J['lowerarm01.'+S]; d=(b-a).normalized(); bm=bmesh.new(); bm.from_mesh(TN.data); g=[x for x in bm.faces if x.calc_center_median().x*s>.30]; g+=list({e for f in g for e in f.edges})+list({v for f in g for v in f.verts}); bmesh.ops.bisect_plane(bm,geom=g,plane_co=a.lerp(b,.58),plane_no=d,clear_outer=True); bm.to_mesh(TN.data); bm.free()
slice_(TN,(0,0,WA-.04),(0,0,-1))
bm=bmesh.new(); bm.from_mesh(TN.data); r=[v for v in bm.verts if (v.co-NK).dot(NN)>-.005 and Vector((v.co.x/.175,(v.co.y-NK.y)/.18)).length<1]; bmesh.ops.delete(bm,geom=r,context='VERTS'); bm.to_mesh(TN.data); bm.free(); apply(TN,'DECIMATE',ratio=.3)
bm=bmesh.new(); bm.from_mesh(SK.data); r=[v for v in bm.verts if (v.co-NK).dot(NN)>0 and Vector((v.co.x/.185,(v.co.y-NK.y)/.19)).length<1]; bmesh.ops.delete(bm,geom=r,context='VERTS'); bmesh.ops.triangulate(bm,faces=bm.faces); bm.to_mesh(SK.data); bm.free()
# how far each point of the coat is from the neck, along the coat
import heapq
M_=SK.data; VS=[v.co.copy() for v in M_.vertices]; NB=[[] for _ in VS]
for e in M_.edges: a,b=e.vertices; l=(VS[a]-VS[b]).length; NB[a].append((b,l)); NB[b].append((a,l))
cnt={}
for q in M_.polygons:
    for k in q.edge_keys: cnt[k]=cnt.get(k,0)+1
edge={i for k,n in cnt.items() if n==1 for i in k}; start=[i for i in edge if (VS[i]-NK).length<.30]; D=[9e9]*len(VS); H=[(0,i) for i in start]
for _,i in H: D[i]=0
heapq.heapify(H)
while H:
    d,i=heapq.heappop(H)
    if d>D[i]: continue
    for j,l in NB[i]:
        if d+l<D[j]: D[j]=d+l; heapq.heappush(H,(D[j],j))
for _ in range(24): D=[D[i] if i in edge and D[i]==0 else (D[i]+sum(D[j] for j,_l in NB[i])/max(1,len(NB[i])))/2 for i in range(len(D))]
print('COAT',len(VS),'start',len(start),'max',max(D))
def rowat(h):
    """The line on the coat at the distance h from its neck: pieces of points with the normal and the way down."""
    S_=[]
    for q in M_.polygons:
        i,j,k=q.vertices; P=[]
        for a,b in((i,j),(j,k),(k,i)):
            if (D[a]<h)!=(D[b]<h): P.append((tuple(sorted((a,b))),VS[a].lerp(VS[b],(h-D[a])/(D[b]-D[a]))))
        if len(P)==2:
            e1,e2=VS[j]-VS[i],VS[k]-VS[i]; n=q.normal; g=(n.cross(e2)*-(D[j]-D[i])+n.cross(e1)*(D[k]-D[i])); S_.append((P[0],P[1],n.copy(),g))
    N={}
    for s in S_:
        for p in s[:2]: N.setdefault(p[0],[]).append(s)
    left={id(s):s for s in S_}; out=[]
    while left:
        _,s=left.popitem(); L=[s[0],s[1]]; I=[s]
        for end in(0,1):
            while True:
                k=L[-1][0]; nx=[x for x in N[k] if id(x) in left]
                if not nx: break
                x=nx[0]; del left[id(x)]; I.append(x); L.append(x[1] if x[0][0]==k else x[0])
            L.reverse(); I.reverse()
        out.append(([p[1] for p in L],I))
    return out
ht=SH*.0+.004; r_=0
while ht<max(D)-SH*.55:
    for P,I in rowat(ht):
        Lg=[0]
        for a,b in zip(P,P[1:]): Lg.append(Lg[-1]+(b-a).length)
        n=int(round(Lg[-1]/DX))
        if n<3: continue
        j=0
        for i in range(n):
            x=Lg[-1]*((i+(.5 if r_%2 else .0)+.25)/n)%Lg[-1]; j=0
            while j<len(P)-2 and Lg[j+1]<x: j+=1
            w=I[max(0,j-3):j+4]; nn=sum((q[2] for q in w),Vector()); gg=sum((q[3].normalized() for q in w),Vector()); p=P[j].lerp(P[j+1],(x-Lg[j])/max(1e-9,Lg[j+1]-Lg[j])); lay(p+nn.normalized()*.002,nn,gg)
    ht+=DZ; r_+=1
again(scale(),PL); print('SCALES',len(PL))
COAT=bvh([SK])
def rims():
    E=[k for k,n in cnt.items() if n==1]; N={}
    for a,b in E: N.setdefault(a,[]).append(b); N.setdefault(b,[]).append(a)
    left=set(N); out=[]
    while left:
        a=left.pop(); P=[a]
        while True:
            n=[b for b in N[P[-1]] if b in left]
            if not n: break
            left.discard(n[0]); P.append(n[0])
        out.append([VS[i] for i in P])
    return out
for P in rims():
    if len(P)<12: continue
    for _ in range(4): P=[(P[i-1]+2*P[i]+P[(i+1)%len(P)])/4 for i in range(len(P))]
    k=max(1,len(P)//60); tube(P[::k],.0105 if (P[0]-NK).length<.34 else .007,8,'leather',closed=True)
apply(SK,'DECIMATE',ratio=.25); SK['mat']='leather'; SK['step']=1
def limb(a,b,tree,out,n=36,m=10,r0=.30,soft=5):
    """A sleeve over a limb from a to b: f(u round, v along)."""
    d=(b-a); Lg=d.length; d=d.normalized(); u0=(Vector((0,-1,0))-d*(-d.y)).normalized(); w0=d.cross(u0); G=[]
    for j in range(m+1):
        g=[]
        for i in range(n): t=2*pi*i/n; e=u0*cos(t)+w0*sin(t); c=a+d*(Lg*j/m); q=tree.ray_cast(c,e,r0)[0]; g.append((q-c).length if q else None)
        k=[x for x in g if x] or [.1]; g=[x or sum(k)/len(k) for x in g]
        for _ in range(soft): g=[(g[i-1]+2*g[i]+g[(i+1)%n])/4 for i in range(n)]
        G.append(g)
    for _ in range(3): G=[[(G[max(0,j-1)][i]+2*G[j][i]+G[min(m,j+1)][i])/4 for i in range(n)] for j in range(m+1)]
    def f(u,v,more=0):
        x,y=(u%1)*n,max(0,min(1,v))*m; i,j=int(x)%n,min(m-1,int(y)); p,q=x-int(x),y-j; r=(G[j][i]*(1-p)+G[j][(i+1)%n]*p)*(1-q)+(G[j+1][i]*(1-p)+G[j+1][(i+1)%n]*p)*q+(out(v) if callable(out) else out)+more; t=2*pi*u; return a+d*(Lg*v)+(u0*cos(t)+w0*sin(t))*r
    f.axis=d; return f
# a broad belt that takes the weight of the coat off the shoulders
BG=[max(x) for x in zip(*[ring(WA+h,0,110,0,COAT,.60) for h in(-.055,-.028,0,.028,.055)])]; BG=[max(BG[(i+j)%110] for j in(-2,-1,0,1,2)) for i in range(110)]
for _ in range(6): BG=[(BG[i-1]+2*BG[i]+BG[(i+1)%110])/4 for i in range(110)]
def BT(u,v,more=0): x=(u%1)*110; i=int(x)%110; r=BG[i]*(1-x+int(x))+BG[(i+1)%110]*(x-int(x))+.019+more; return Vector((r*sin(2*pi*u),CY-r*cos(2*pi*u),WA-.055+.11*v))
cloth(lambda u,v:BT(u,v,.003*sin(pi*v)),110,3,.007,'darkskin')
for e in(.10,.90): tube([BT(i/90,e,.007) for i in range(90)],.0035,6,'bronze',closed=True)
for i in range(30): lathe([(0,0),(.013,0),(.011,.005),(0,.0075)],12,mat='bronze',n=2).data.transform(stand(BT(i/30,.5,.0065),BT(i/30,.5,.1)-BT(i/30,.5),0,1))
# ---- 2: greaves of bronze on his shins
put(step=2,mat='bronze')
for s,S in((1,'L'),(-1,'R')):
    a,b=J['lowerleg01.'+S],J['foot.'+S]; f=limb(a+(a-b).normalized()*.035,b+(a-b).normalized()*.035,ALL,lambda v:.010+.004*v*v,48,16,.2,4); AN=.345   # how far round they reach, in turns, to each side
    top=lambda u:-.030*max(0,cos(2*pi*u))**2
    o=cloth(lambda u,v:f(-AN+2*AN*u,v+top(-AN+2*AN*u)*(1-v),.006*math.exp(-((u-.5)/.05)**2)*(1-.5*v)),48,26,.0035,'bronze')
    E=[(0,i/24) for i in range(24)]+[(i/24,1) for i in range(24)]+[(1,1-i/24) for i in range(24)]+[(1-i/24,0) for i in range(24)]; tube([f(-AN+2*AN*u,v+top(-AN+2*AN*u)*(1-v),.002+.006*math.exp(-((u-.5)/.05)**2)*(1-.5*v)) for u,v in E],.0052,8,'bronze',closed=True)
    for v in(.16,.50,.84):                                                           # laces behind
        for k in(-1,1): tube([f(.5+(x*(1-2*AN)/2*1.05),v+k*x*.030,.006) for x in[-1+2*i/12 for i in range(13)]],.0035,6,'leather')
    for w in(.12,.20): tube([f(-AN*.86+2*AN*.86*i/40,w+top(-AN*.86+2*AN*.86*i/40)*(1-w),.0045+.006*math.exp(-((i/40*.86+.07-.5)/.05)**2)) for i in range(41)],.0024,6,'bronze')
# ---- 3: a helmet of bronze
put(step=3,mat='bronze'); HD=bvh([B]); HC=Vector((0,J['head'].y+.012,HIGH-.130)); crown=HIGH
def skull(a,z):
    d=Vector((sin(a),-cos(a),0)); o=Vector((HC.x,HC.y,z)); q=HD.ray_cast(o+d*.5,-d,.5)[0]; return (q-o).length if q else None
ZB=HC.z+.030; rg=[skull(2*pi*i/72,ZB) or .13 for i in range(72)]; rg=[max(rg[i-1],rg[i],rg[(i+1)%72]) for i in range(72)]
for _ in range(8): rg=[(rg[i-1]+2*rg[i]+rg[(i+1)%72])/4 for i in range(72)]
HH=.245
def helm(u,v,more=0):
    """v from the rim to the top: a tall round cap that runs up to a point."""
    x=(u%1)*72; i=int(x)%72; r=(rg[i]*(1-x+int(x))+rg[(i+1)%72]*(x-int(x))+.016); a=2*pi*u; z=ZB-.018*cos(a)*0+HH*v; q=(1-v**2.0)**.62*(1-.10*v)+.0*v; r=r*max(.0,q)+more*(1 if v<.97 else 0); return Vector((HC.x+r*sin(a),HC.y-r*cos(a),z))
cloth(lambda u,v:helm(u,v*.995),72,26,0,'bronze')
hr=twin(B,'hair'); trim(hr,lambda c:c.z<J['head'].z+.020 or (c.z<ZB+.005 and c.y<HC.y+.055) or (c.z<ZB+.050 and c.y<HC.y+.055-3.6*(c.z-ZB-.005))); hr['step']=0
for v,n_ in [(v,v.normal.copy()) for v in hr.data.vertices]: v.co+=n_*.0045
def guard(u,v): a=.24+.52*u; p=helm(a,0,.002); k=sin(pi*u)**.5; return p+Vector((0,.028*v*k,-.105*v*k))+Vector((.006*v*sin(2*pi*a),0,0))         # it covers the nape
cloth(guard,40,8,.0035,'bronze'); tube([guard(i/40,1) for i in range(41)],.0045,8,'bronze')
for v,r in((.0,.0075),(.13,.0042)): tube([helm(i/72,v,.003) for i in range(72)],r,8,'bronze',closed=True)
for i in range(28): lathe([(0,0),(.0075,0),(.0062,.0035),(0,.005)],10,mat='bronze',n=2).data.transform(stand(helm(i/28,.065,.001),helm(i/28,.065,.05)-helm(i/28,.065),0,1))
for k in range(4): tube([helm(k/4+.0,.13+.85*i/24,.002) for i in range(25)],lambda q:.0055*(1-.5*q),8,'bronze')
lathe([(0,-.012),(.016,-.010),(.015,.0),(.008,.008),(.011,.018),(.012,.026),(.006,.038),(0,.046)],20,helm(0,.99)*1.0+Vector((-helm(0,.99).x+HC.x,HC.y-helm(0,.99).y,.0)),'bronze',n=3)
for s in(1,-1):                                                                      # cheek pieces and the strap under the chin
    def cheek(u,v): a=s*(.158+.085*u-.018*v); z=ZB-.150*v*(1-.35*abs(u-.5)**2*4*.6); r=skull(2*pi*a,max(z,HC.z-.16)); r=min(r or .11,.15); return Vector((HC.x+(r+.014)*sin(2*pi*a),HC.y-(r+.014)*cos(2*pi*a),z))
    G2=[[cheek(i/10,j/12) for j in range(13)] for i in range(11)]
    for _ in range(4): G2=[[(G2[max(0,i-1)][j]+G2[min(10,i+1)][j]+G2[i][max(0,j-1)]+G2[i][min(12,j+1)]+2*G2[i][j])/6 for j in range(13)] for i in range(11)]
    ck=lambda u,v:(lambda a,b:G2[min(10,int(a))][min(12,int(b))])(u*10+.5,v*12+.5); cloth(ck,10,12,.003,'bronze'); tube([ck(0,j/12) for j in range(13)]+[ck(i/10,1) for i in range(1,11)]+[ck(1,1-j/12) for j in range(1,13)],.0036,6,'bronze')
cs=[ck(.5,.97)*1,None]; z0=ck(.5,.97); P=[]
for i in range(21):
    t=pi*i/20; x=abs(z0.x)*cos(t); p=Vector((x,z0.y-.050*sin(t),z0.z-.085*sin(t))); P.append(p)
tube(P,.006,8,'leather',flat=.5)
# ---- 4: the javelin of bronze slung between his shoulders, and the sword in its sheath
put(step=4,mat='bronze')
def back(x,z,out=.055):
    q=TORSO.ray_cast(Vector((x,2,z)),Vector((0,-1,0)),3)[0]; return Vector((x,(q.y if q else CY+.2)+out,z))
m=back(0,J['upperarm01.L'].z-.16,.085); dj=Vector((.50,.06,1)).normalized(); JL=1.42; a=m-dj*JL*.52; b=m+dj*JL*.48
tube([a,a.lerp(b,.5),b],.0135,14,'timber',grainy=True)
def blade(at,d,side,L,w,t,sock,r,mat,mid=.30,n=14):
    """A point for a spear: a blade with a midrib, and a socket for the shaft."""
    d=d.normalized(); side=(Vector(side)-d*d.dot(Vector(side))).normalized(); q=d.cross(side); R=[]
    for i in range(n+1):
        k=i/n; W=w/2*((k/mid)**.6 if k<mid else (1-((k-mid)/(1-mid))**1.5)); W=max(W,.0008); H=t/2*(1-k**3)+.0006; c=at+d*(L*k); R.append([c+side*W,c+side*W*.30+q*H*.62,c+q*H,c-side*W*.30+q*H*.62,c-side*W,c-side*W*.30-q*H*.62,c-q*H,c+side*W*.30-q*H*.62])
    loft(R,mat,sharp=25); tube([at-d*sock,at-d*sock*.5,at,at+d*L*.16,at+d*L*.30],lambda k:r*(1.16-.16*min(1,k*2)) if k<.5 else r*(1-.75*(k-.5)*2),16,mat)
blade(b,dj,(1,0,0),.34,.070,.016,.12,.0165,'bronze'); blade(a,-dj,(1,0,0),.07,.022,.018,.05,.0150,'bronze',.1)
for k in(.30,.62): c=a.lerp(b,k); tube([c+x*.020*cos(t)+y*.020*sin(t) for x,y in[(dj.cross(Vector((0,1,0))).normalized(),dj.cross(dj.cross(Vector((0,1,0)))).normalized())] for t in[2*pi*i/20 for i in range(20)]],.006,8,'leather',closed=True)
c0,c1=a.lerp(b,.66),a.lerp(b,.30)                                                   # its strap, over the left shoulder and across the breast
def onto(p,out=.014):
    q,n,_,_=COAT.find_nearest(p); return q+n*out
P=[onto(p) for p in catmull([Vector((.10,CY+.30,WA+.60)),Vector((.19,CY+.18,2.52)),Vector((.20,CY+.02,2.56)),Vector((.15,CY-.16,2.44)),Vector((.03,CY-.30,2.22)),Vector((-.14,CY-.30,2.04)),Vector((-.30,CY-.16,1.93)),Vector((-.34,CY+.04,1.90)),Vector((-.24,CY+.24,1.95))],6)]; P=[c0]+P+[c1]
for _ in range(3): P=[P[0]]+[(P[i-1]+2*P[i]+P[i+1])/4 for i in range(1,len(P)-1)]+[P[-1]]
bm=bmesh.new()
def strap(P,w,mat,thick=.004):
    R=[]; 
    for i,p in enumerate(P):
        d=(P[min(len(P)-1,i+1)]-P[max(0,i-1)]).normalized(); o=Vector((p.x,p.y-CY,(p.z-WA-.25)*.35)).normalized(); s_=d.cross(o).normalized(); o=s_.cross(d); R.append([p+s_*w/2,p+s_*w/2+o*thick,p-s_*w/2+o*thick,p-s_*w/2])
    return loft(R,mat,sharp=40)
strap(P,.040,'leather')
# the sword at his left side, drawn by the right hand
hp=BT(.245,.5,.050); ds=Vector((.10,.34,-1)).normalized(); sh=Vector((0,1,0)); sh=(sh-ds*ds.dot(sh)).normalized(); tk=ds.cross(sh); SL_=.98
def flat_(at,d,L,w,t,mat,tip=.16,n=12,k0=1.0):
    R=[]
    for i in range(n+1):
        k=i/n; q=(k0+(1-k0)*k) if k<1-tip else sqrt(max(.001,1-((k-1+tip)/tip)**2)); c=at+d*(L*k); R.append([c+sh*(w/2*q*cos(e))+tk*(t/2*q**.5*sin(e)) for e in[2*pi*j/16 for j in range(16)]])
    return loft(R,mat,sharp=50)
flat_(hp,ds,SL_,.090,.032,'leather'); flat_(hp-ds*.006,ds,.075,.100,.042,'bronze',.01); flat_(hp+ds*(SL_-.14),ds,.155,.086,.038,'bronze',.55); [tube([hp+ds*x+sh*(.050*cos(e))+tk*(.021*sin(e)) for e in[2*pi*j/24 for j in range(24)]],.004,6,'bronze',closed=True) for x in(.30,.34)]
g=hp-ds*.008; loft([[g-ds*h+sh*(w*cos(e))+tk*(.017*sin(e)) for e in[2*pi*j/20 for j in range(20)]] for h,w in((0,.060),(.012,.078),(.024,.076),(.034,.030))],'bronze'); R=[(.030,.0185),(.060,.0200),(.100,.0178),(.140,.0195),(.170,.0180)]; loft([[g-ds*h+sh*(w*1.25*cos(e))+tk*(w*sin(e)) for e in[2*pi*j/18 for j in range(18)]] for h,w in R],'leather')
loft([[g-ds*h+sh*(w*1.25*cos(e))+tk*(w*sin(e)) for e in[2*pi*j/20 for j in range(20)]] for h,w in((.166,.016),(.172,.028),(.186,.035),(.202,.032),(.213,.018),(.215,.004))],'bronze')
for x in(.02,.12): q=hp+ds*x; strap(catmull([q+tk*.0-Vector((.02,0,0)),q+Vector((-.01,-.06,.05+x*.5)),BT(.19,.5,.020)],8),.022,'leather',.003)
# ---- 5: the spear: a shaft like a weaver's beam, and a point of iron of 600 shekels
put(step=5,mat='timber'); G0=[p for p in GR['R']]; c=Vector((sum(p.x for p in G0)/len(G0),sum(p.y for p in G0)/len(G0),0)); SR=.0335; ST=3.05
tube([c,c+Vector((0,0,1)),c+Vector((0,0,2)),c+Vector((0,0,ST))],SR,24,'timber',grainy=True); blade(c+Vector((0,0,ST)),Vector((0,0,1)),(1,0,0),.46,.128,.036,.20,.0385,'iron',.28,20)
lathe([(SR+.001,-.0),(SR+.006,.002),(SR+.006,.10),(SR+.001,.102)],24,(c.x,c.y,.0),'iron',n=0); lathe([(0,0),(SR+.006,0)],24,(c.x,c.y,.001),'iron',n=0)
for h in(1.18,2.62): rope([c+Vector(((SR+.003)*cos(t),(SR+.003)*sin(t),h+.0085*t/(2*pi))) for t in[2*pi*i/16 for i in range(16*6+1)]],.0044,40,'rope',seg=5)
P=[c+Vector(((SR+.004)*cos(1.2),-(SR+.004)*sin(1.2),h)) for h in(1.21,1.18)]; 
# ---- 6: before him goes the man who carries the body shield
put(step=6); BX,BY=1.20,-.95; M=Matrix.Translation((BX,BY,0))@Matrix.Rotation(radians(10),4,'Z')
FK=folk('sand','bluewool',9000,'linen')
for o in FK: o.data.transform(M)
HN=M@Vector((.325,-.105,.865))          # his left hand
TH_=1.46; WD=.74; CV=.16                                                             # a shield of hide on wood, curved, edged with bronze
def sh_(u,v,more=0): x=(u-.5)*WD; r=.24; e=max(0,abs(x)-(WD/2-r)); hgt=TH_-(r-sqrt(max(0,r*r-e*e))) if e>0 else TH_; y=-CV*(1-(2*x/WD)**2)-more; return Vector((x,y,.03+(hgt-.03)*v))
MS=Matrix.Translation((HN.x+.02,HN.y-.055,0))@Matrix.Rotation(radians(10),4,'Z')
L=[weave(cloth(lambda u,v:sh_(u,v),28,30,.018,'hide'),.74,1.46)]
E=[(0,i/30) for i in range(30)]+[(i/40,1) for i in range(40)]+[(1,1-i/30) for i in range(30)]+[(1-i/40,0) for i in range(40)]; L.append(tube([sh_(u,v,-.008) for u,v in E],.0135,8,'bronze',closed=True))
L.append(lathe([(0,.075),(.030,.068),(.070,.048),(.100,.020),(.118,.006),(.140,.0),(.140,-.004),(0,-.004)],36,mat='bronze',n=3)); L[-1].data.transform(Matrix.Translation(sh_(.5,.54,.002))@Matrix.Rotation(pi/2,4,'X'))
for z in(.24,.84):
    L.append(cloth(lambda u,v:sh_(u,z-.02+.04*v,.0035),28,2,.003,'bronze'))
for i in range(12):
    for z in(.24,.84): q=lathe([(0,0),(.011,0),(.009,.005),(0,.007)],10,mat='bronze',n=2); q.data.transform(Matrix.Translation(sh_((i+.5)/12,z,.006))@Matrix.Rotation(pi/2,4,'X')); L.append(q)
for v in(.18,.55,.88): L.append(bar([sh_(.06+.88*i/10,v,-.030) for i in range(11)],.045,.024,'timber'))
for x in(-.055,.055): L.append(tube(catmull([sh_(.5+x*.6/WD,.60,-.02),sh_(.5+x*.6/WD,.60,-.02)+Vector((0,.05,0)),sh_(.5+x*.6/WD,.545,-.02)+Vector((0,.05,0)),sh_(.5+x*.6/WD,.545,-.02)],4),.006,8,'leather'))
for o in L: o.data.transform(MS)
print('HIGH',round(max(v.co.z for v in B.data.vertices),3),'POINT cm3',round(.5*.128*.036*.46*.66*1e6))
centre(); save('goliath')
