"""The fig tree through its year, and the one of Mark 11:12-25: six small trees with leaves and figs of their real size. In winter bare; at Passover small green figs
with the first leaves; in June the first ripe figs; in August and September the main crop; then the tree that had leaves and nothing else, and the same tree the next morning.
The year of the tree: E. W. G. Masterman, physician in Jerusalem, "Fig, Fig-Tree", International Standard Bible Encyclopaedia, 1915. figtree.marks.json holds the places of the names, over each tree, and of the trees."""
import sys,os,json; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); R_=random.Random(11); KEYS=('figwinter','figpassover','figjune','figsummer','figleaves','figwithered'); AT=[(-.50,1.72),(.50,1.72),(-.50,0),(.50,0),(-.50,-1.72),(.50,-1.72)]
# the wood, the same for all six: a short trunk that forks low, and boughs that bend up at their ends
B_=[]; TW=[]
def bough(P,r0,r1,seg,sd):
    C=catmull(P,8); o=tube(C,lambda t:(r0+(r1-r0)*t)*(1+.07*NZ.noise((t*6,sd,2))+.05*max(0,sin(t*26+sd))**6),seg,'figbark',grainy=True); B_.append(o); return C
T=bough([(0,0,-.06),(.012,.0,.05),(-.014,.008,.15),(.006,.0,.25)],.036,.027,18,1)
for k in range(5):
    a=2*pi*k/5+R_.uniform(-.2,.2); l=R_.uniform(.15,.21); z=.17+.022*k; d=Vector((cos(a),sin(a),0)); p=Vector((.0,.0,z))
    C=bough([p,p+d*l*.45+Vector((0,0,.05)),p+d*l*.95+Vector((0,0,.16)),p+d*l*1.18+Vector((0,0,.31+.03*(k%3)))],.0185,.0095,12,k+3); TW.append(C)
    for j,(f,s) in enumerate(((.42,1),(.62,-1))):
        q=C[int(f*(len(C)-1))]; e=(d+Vector((-d.y,d.x,0))*s*1.0).normalized(); m=R_.uniform(.10,.15); TW.append(bough([q,q+e*m*.55+Vector((0,0,.045)),q+e*m*.95+Vector((0,0,.15)),q+e*m*1.05+Vector((0,0,.26+.02*j))],.0105,.0070,10,k*7+j))
TW.append(bough([T[-1]-Vector((0,0,.02)),(.02,.01,.36),(.0,-.01,.50),(.01,.0,.66)],.020,.0090,12,40)); WOOD=join(B_)
BUDS=[]                                                                                               # a pointed bud at the end of each twig
for C in TW: t=(C[-1]-C[-2]).normalized(); BUDS.append(Matrix.Translation(C[-1]-t*.002)@t.to_track_quat('Z','Y').to_matrix().to_4x4())
NODES=[]                                                                                              # where a leaf, and a fig beside it, can grow: round and round the young wood
for n,C in enumerate(TW):
    D=[0]                                                                                             # how far each point of the twig is from its tip
    for a,b in zip(C[::-1],C[-2::-1]): D.append(D[-1]+(a-b).length)
    for j in range(9):
        d=.004+.008*j+.0026*j*j
        if d>D[-1]*.86: break
        i=next(i for i,x in enumerate(D) if x>=d); w=(d-D[i-1])/(D[i]-D[i-1]) if i else 0; P=C[::-1]; q=P[max(0,i-1)].lerp(P[i],w); t=(P[max(0,i-1)]-P[max(1,i)]).normalized(); a=j*2.4+n*1.3; o=t.orthogonal().normalized(); o.rotate(Matrix.Rotation(a,3,t)); NODES.append((n,j,q,t,o))
LEAF=[(0,1.0),(8,.98),(15,.90),(21,.77),(27,.62),(32,.54),(38,.63),(45,.80),(52,.87),(59,.83),(66,.72),(74,.57),(81,.51),(89,.56),(98,.63),(107,.64),(117,.58),(129,.49),(143,.42),(157,.33),(170,.18)]
def leaves(k,size,mats,share=1.,droop=0.,seed=1,every=lambda n,j:True):
    """Leaves of tree k: each on its stalk, its blade turned to the light and its tip hanging a little."""
    r=random.Random(seed); S=[]; P={}
    for n,j,p,t,o in NODES:
        if not every(n,j) or r.random()>share: continue
        s=size*(1-.10*(j<2)*(2-j))*r.uniform(.85,1.1); l=s*r.uniform(.42,.60)*(1 if not droop else .8); up=Vector((0,0,1)); q=p+o*.006; e=q+(o*(1-.3*droop)+up*(.55-.10*j-1.35*droop)+t*.15).normalized()*l; out=(o+up*(-.25-.10*j-1.9*droop)+Vector((r.uniform(-.3,.3),r.uniform(-.3,.3),0))).normalized(); f=(up*(1-.5*droop)+o*(.25+.9*droop)+Vector((r.uniform(-.3,.3),r.uniform(-.3,.3)-.25,0))).normalized(); f=(f-out*f.dot(out)).normalized(); x=out.cross(f)
        P.setdefault((r.randrange(len(mats)),r.randrange(2)),[]).append(MT[k]@Matrix.Translation(e)@Matrix((x,out,f)).transposed().to_4x4()@Matrix.Scale(s,4)); S.append(tube(catmull([q,q.lerp(e,.5)+up*.006*(1-2*droop),e+f*.001],3),.0015+.004*s,5,mats[0]))
    for (m,v),L in sorted(P.items()):
        key=(mats[m],v,bool(droop))
        if key not in KEEP:
            KEEP[key]=lobed(LEAF,(0,52,106),m*2+v,mats[m])
            if droop:                                                                                 # a dead leaf rolls up along its middle
                for w in KEEP[key].data.vertices: a=w.co.x*2.6; w.co=Vector((sin(a)/2.6*.8,w.co.y*(1-.10*abs(w.co.x)),w.co.z+(1-cos(a))/2.6+.05*sin(w.co.y*9+v)))
        o=KEEP[key]; L2=again(o if o.users_scene and not o.get('used') else copy_(o),L); o['used']=1
        for q in L2: q['step']=k; q['rise']=False
    s=join(S); s.matrix_world=MT[k]; s['step']=k; s['rise']=False
def copy_(o): q=o.copy(); bpy.context.scene.collection.objects.link(q); return q
KEEP={}; MT=[Matrix.Translation((x,y,0)) for x,y in AT]
# ---- the ground and the wood of each tree
for k in range(6):
    put(step=k,rise=True); MTk=MT[k]
    def soil(u,v): a=2*pi*u; rr=.40*(1+.05*sin(3*a+k)+.04*sin(5*a+2*k)); x,y=rr*v*cos(a),rr*v*sin(a); return Vector((x,y,.045*(1-v*v)**1.2+(.008*NZ.noise((x*9,y*9,k))+.003*NZ.noise((x*30,y*30,k)))*min(1,(1-v)*6)))
    flatgrain(cloth(soil,60,20,0,'earth',6),5).matrix_world=MTk
    for i in range(9): a=R_.uniform(0,2*pi); q=R_.uniform(.35,.92); rock((AT[k][0]+.38*q*cos(a),AT[k][1]+.38*q*sin(a),.045*(1-q*q)**1.2),R_.uniform(.008,.020),i+k*9,'limestone',detail=1)
W5=again(WOOD,MT[:5])
for k,o in enumerate(W5): o['step']=k; o['rise']=True
put(step=5,rise=True); D=WOOD.copy(); D.data=WOOD.data.copy(); bpy.context.scene.collection.objects.link(D); D.matrix_world=MT[5]; D['step']=5; D['mat']='deadbark'
bud=lathe([(0,0),(.0062,.001),(.0066,.006),(.0040,.016),(.0008,.026),(0,.0265)],10,mat='figbark',n=3)
for q,(k,M) in zip(again(bud,[MT[k]@M for k in(0,1,4) for M in BUDS]),[(k,M) for k in(0,1,4) for M in BUDS]): q['step']=k; q['rise']=True
# ---- figs: pear-shaped, with a neck at the stalk and an eye at the other end
def fig(l,mat,ribs=0.):
    w=l*.40; o=lathe([(0,0),(l*.045,.000),(l*.050,l*.10),(l*.075,l*.20),(w*.60,l*.42),(w*.94,l*.62),(w,l*.76),(w*.84,l*.91),(w*.45,l*.985),(w*.16,l*1.0),(w*.10,l*.985),(0,l*.975)],26,mat=mat,n=3,sharp=0)
    for v in o.data.vertices: a=math.atan2(v.co.y,v.co.x); f=sin(pi*min(1,max(0,v.co.z/l))); v.co.x*=1+ribs*f*sin(a*9); v.co.y*=1+ribs*f*sin(a*9)
    return o
def figs(k,l,mat,every,hang,seed,ribs=0.):
    r=random.Random(seed); L=[]
    for n,j,p,t,o in NODES:
        if not every(n,j): continue
        away=Vector((p.x,p.y,0)); away=(away.normalized() if away.length>.03 else o); side=(o*.75+away*.8); side=(side-t*side.dot(t)).normalized(); d=(side*1.0+t*(.55-hang)+Vector((0,0,-1.5*hang))).normalized(); L.append(MT[k]@Matrix.Translation(p+side*.004)@d.to_track_quat('Z','Y').to_matrix().to_4x4()@Matrix.Rotation(r.uniform(0,6),4,'Z')@Matrix.Scale(r.uniform(.85,1.1),4))
    for q in again(fig(l,mat,ribs),L): q['step']=k; q['rise']=False
    print(KEYS[k],len(L),'figs')
OLD=lambda n,j:4<=j<9                                                                                 # the first figs grow on the wood of last year, below the new leaves
put(step=1); leaves(1,.090,['figyoung','figyoung2'],1,seed=2,every=lambda n,j:j<4); figs(1,.031,'figgreen',lambda n,j:OLD(n,j) and (n+j)%5!=0,0.,3)
put(step=2); leaves(2,.118,['figleaf','figleaf2'],1,seed=4,every=lambda n,j:j<5); figs(2,.056,'figfirst',lambda n,j:j in(6,7) and (n+j)%3==0,.7,5,.012); figs(2,.020,'figgreen',lambda n,j:j in(2,4) and (n+j)%3!=0,0.,6)
put(step=3); leaves(3,.122,['figleaf','figleaf2'],.80,seed=7,every=lambda n,j:j<6); figs(3,.054,'figripe',lambda n,j:2<=j<9 and (n*2+j)%3!=0,.55,8,.014)
put(step=4); leaves(4,.090,['figyoung','figyoung2'],1,seed=2,every=lambda n,j:j<4)                     # like the tree at Passover, without a fig
put(step=5); leaves(5,.092,['deadleaf','deadleaf2'],.72,1.,seed=10,every=lambda n,j:j<4)
FL=[]; r=random.Random(3)
for i in range(16): a=r.uniform(0,2*pi); q=r.uniform(.10,.36); z=.045*(1-(q/.4)**2)**1.2+.010; FL.append(MT[5]@Matrix.Translation((q*cos(a),q*sin(a),z))@Matrix.Rotation(r.uniform(0,6),4,'Z')@Matrix.Rotation(r.uniform(-.25,.25),4,'X')@Matrix.Scale(r.uniform(.07,.10),4))
for m in(0,1):
    o=copy_(KEEP[(('deadleaf','deadleaf2')[m],0,True)])
    for q in again(o,FL[m::2]): q['step']=5; q['rise']=False
bpy.context.view_layer.update(); O=[o for o in bpy.context.scene.objects if o.type=='MESH']; C=[o.matrix_world@Vector(c) for o in O for c in o.bound_box]; d=Vector([-(min(p[k] for p in C)+max(p[k] for p in C))/2 for k in(0,1)]+[0]); centre()
json.dump({k:[round(c,3) for c in (x+d.x,.745,-(y+d.y),x+d.x,.40,-(y+d.y))] for k,(x,y) in zip(KEYS,AT)},open(os.path.join(BUILD,'figtree.marks.json'),'w')); save('figtree')
