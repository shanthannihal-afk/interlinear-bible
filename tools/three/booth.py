"""A booth of the feast, Leviticus 23:40-43 and Nehemiah 8:14-17: made of branches of olive, wild olive, myrtle, palm and other leafy trees."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(23); R=random.Random(23); W,D,H=2.7,2.2,2.05
# ---- 0: poles cut from trees, tied together
put(step=0,mat='bark',rise=True)
def pole_(a,b,r,sd,n=14,bow=.03):
    a,b=Vector(a),Vector(b); P=[a.lerp(b,i/n)+Vector((bow*NZ.noise((i*.35,sd,1)),bow*NZ.noise((i*.35,sd,5)),bow*.4*NZ.noise((i*.35,sd,9)))) for i in range(n+1)]; o=tube(P,lambda t:r*(1-.16*t),10,'bark',grainy=True); rough(o,.0025,.05,sd)
    for e,d in((P[0],P[0]-P[1]),(P[-1],P[-1]-P[-2])): q=r if e is P[0] else r*.84; c=lathe([(0,.0015),(q*.9,.001),(q*.95,-.004),(0,-.004)],12,mat='timber',n=0); c.data.transform(stand(e,d))
    return P
def tie(at,r=.046):
    for k in range(4): a0=.5 if k%2 else -.5; tube([Vector(at)+Vector((r*cos(a),r*.9*sin(a)*.8,(k-1.5)*.010+a0*r*.9*cos(a))) for a in[2*pi*i/16 for i in range(16)]],.0050,5,'rope',closed=True)
X,Y=W/2,D/2
for sx in(1,-1):
    for sy in(1,-1): pole_((sx*X,sy*Y,0),(sx*(X-.02),sy*(Y-.02),H+.10),.040,sx*3+sy+9)
pole_((0,Y,0),(0,Y-.01,H+.08),.036,21)
for sy in(1,-1): pole_((-X-.22,sy*Y-.05*sy,H),(X+.22,sy*Y-.05*sy,H+.01),.036,sy+30); 
for sx in(1,-1): pole_((sx*(X-.05),-Y-.22,H+.07),(sx*(X-.05),Y+.22,H+.06),.034,sx+40)
pole_((-X,Y-.04,1.0),(X,Y-.04,1.02),.026,51); [pole_((sx*(X-.03),-Y,1.0),(sx*(X-.03),Y,1.01),.026,52+sx) for sx in(1,-1)]
for sx in(1,-1):
    for sy in(1,-1): tie((sx*(X-.03),sy*(Y-.02),H+.02))
for i in range(8): x=-X-.02+(2*X+.04)*i/7; pole_((x,-Y-.30,H+.115),(x+R.uniform(-.04,.04),Y+.30,H+.11),R.uniform(.016,.022),60+i)
# the leafy branches: a few are made, and laid many times
def leafmesh(l,w,mat,fold=.25,n=2):
    bm=bmesh.new(); V=[]
    for i in range(n+1): t=i/n; q=w*sin(pi*min(.97,.06+.90*t))**.8; V.append([bm.verts.new((s*q/2,l*t,fold*abs(s)*q*.5-.10*l*t*t)) for s in(-1,0,1)])
    for a,b in zip(V,V[1:]):
        for j in(0,1): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
    me=bpy.data.meshes.new('leaf'); bm.to_mesh(me); bm.free(); return [v.co.copy() for v in me.vertices],[tuple(p.vertices) for p in me.polygons]
def bough(l,twigs,leaf,lw,mat,every,sd,pairs=True,spread=.55,fruit=None):
    """A branch along +x, l long, with twigs and leaves."""
    Q=random.Random(sd); V,F=leafmesh(leaf,lw,mat); bm=bmesh.new(); S=[]; B=[]
    def along(P,skip=.18):
        d0=0; n=int(sum((b-a).length for a,b in zip(P,P[1:]))/every); C=catmull(P,6); m=len(C)-1
        for i in range(int(n*skip),n+1):
            t=i/max(1,n); j=min(m-1,int(t*m)); p=C[j].lerp(C[j+1],t*m-j); d=(C[j+1]-C[j]).normalized(); o=d.orthogonal().normalized(); e=d.cross(o); ph=i*1.57+Q.uniform(-.3,.3)
            for s in((0,pi) if pairs else (0,)):
                a=ph+s; y=(d*.75+(o*cos(a)+e*sin(a))*.85).normalized(); x=y.cross(Vector((0,0,1))); x=x.normalized() if x.length>.01 else o; M=Matrix.Translation(p)@Matrix((x,y,x.cross(y))).transposed().to_4x4()@Matrix.Rotation(Q.uniform(-.5,.5),4,'Y')@Matrix.Scale(Q.uniform(.75,1.15),4); w=[bm.verts.new(M@v) for v in V]
                for f in F: bm.faces.new([w[k] for k in f])
            if fruit and Q.random()<.16: B.append(p+Vector((0,0,-.014)))
    P=[Vector((l*i/6,.05*l*NZ.noise((i*.6,sd,1)),.06*l*NZ.noise((i*.6,sd,4)))) for i in range(7)]; S.append(tube(catmull(P,3),lambda t:.0085*(1-.75*t)*l,5,'bark')); along(P,.35); C=catmull(P,6)
    for k in range(twigs):
        t=.16+.78*(k+.5)/twigs; p=C[int(t*(len(C)-1))]; s=1 if k%2 else -1; L0=l*spread*(1-.65*t)*Q.uniform(.8,1.2); d=Vector((.72,s*.68,Q.uniform(-.10,.30))).normalized(); T=[p,p+d*L0*.5+Vector((0,0,.02*L0)),p+d*L0+Vector((.10*L0,0,-.06*L0))]; S.append(tube(catmull(T,3),lambda q:.0040*(1-.7*q)*l,4,'bark')); along(T,.12)
    o=mesh('leaves',bm,mat,sharp=0); out=[join(S),o]
    if fruit: out.append(join([lathe([(0,-.010),(.0062,-.006),(.0078,0),(.0060,.007),(0,.010)],7,b,fruit,n=1) for b in B])) if B else None
    return [q for q in out if q]
def frond(l,mat,sd):
    """A branch of the date palm along +x: a long rib with narrow leaflets on both sides."""
    Q=random.Random(sd); P=[Vector((l*t,.03*l*sin(t*2+sd),.20*l*t-.36*l*t*t)) for t in[i/16 for i in range(17)]]; S=[tube(P,lambda t:.0120*(1-.85*t),5,mat)]; bm=bmesh.new(); n=46
    for i in range(n):
        t=.10+.89*i/n; j=min(15,int(t*16)); p=P[j].lerp(P[j+1],t*16-j); d=(P[j+1]-P[j]).normalized(); ll=l*.25*sin(pi*min(1,.18+.78*t))**.7
        for s in(1,-1):
            e=(d*.72+Vector((0,s*.70,.20-.12*t))).normalized(); n_=e.cross(Vector((0,0,1))).normalized(); q=ll*Q.uniform(.88,1.08); w=.0125; a=p+e*q*.5+Vector((0,0,-.02*q)); b=p+e*q+Vector((0,0,-.13*q)); V=[bm.verts.new(c) for c in(p,a+n_*w,b,a-n_*w)]; bm.faces.new(V)
    return [join(S),mesh('leaflets',bm,mat,sharp=0)]
def lay(parts,M):
    for o in parts: again(o,M)
def T_(x,y,z,yaw,pitch=0,roll=0,k=1): return Matrix.Translation((x,y,z))@Matrix.Rotation(radians(yaw),4,'Z')@Matrix.Rotation(radians(-pitch),4,'Y')@Matrix.Rotation(radians(roll),4,'X')@Matrix.Scale(k,4)
# ---- 1: the walls of olive, wild olive and myrtle
put(step=1,mat='oliveleaf',rise=True); OL=bough(1.15,9,.082,.021,'oliveleaf',.030,3,fruit='berry'); WO=bough(1.05,8,.066,.027,'leaf',.032,5); MY=bough(1.00,10,.046,.021,'myrtle',.021,8); A=[[],[],[]]
def wallbough(x,y,z,yaw,kind): A[kind].append(T_(x,y,z,yaw,R.uniform(68,104),R.uniform(0,360),R.uniform(.92,1.10)))
for z in(.02,.52,1.02):
    for i in range(9): wallbough(-X+.10+(2*X-.2)*i/8,Y-.02+R.uniform(-.03,.03),z+R.uniform(0,.10),0,(i+int(z*2))%3)
    for s in(1,-1):
        for i in range(7): wallbough(s*(X-.01)+R.uniform(-.03,.03),-Y+.10+(2*Y-.2)*i/6,z+R.uniform(0,.10),90,(i+int(z*2)+(s>0))%3)
for p,a in zip((OL,WO,MY),A): lay(p,a)
# ---- 2: the roof of palm branches and leafy boughs
put(step=2,mat='palmleaf'); FR=frond(2.15,'palmleaf',2); FD=frond(2.0,'palmleaf',6); P1=[]; P2=[]
for i in range(15):
    y=-Y-.18+(2*Y+.36)*i/14; (P1 if i%2 else P2).append(T_(-X-.38 if i%2 else X+.38,y,H+.150+.012*(i%3),(0 if i%2 else 180)+R.uniform(-7,7),4,R.uniform(-9,9)))
    (P2 if i%2 else P1).append(T_(X+.30 if i%2 else -X-.30,y+.07,H+.185+.012*(i%3),(180 if i%2 else 0)+R.uniform(-9,9),5,R.uniform(-9,9)))
lay(FR,P1); lay(FD,P2)
put(mat='oliveleaf'); M=[[],[],[]]                                                  # boughs that hang over the entrance
for i in range(9): M[i%3].append(T_(-X+.10+(2*X-.2)*i/8,-Y-.06,H+.13,-90+R.uniform(-22,22),R.uniform(-30,-8),R.uniform(0,90),.62))
for k,a in enumerate(M): 
    for o in((OL,WO,MY)[k]):
        for m in a: q=o.copy(); bpy.context.scene.collection.objects.link(q); q.matrix_world=m; q['step']=2
# ---- 3: mats to sit and sleep on, for seven days, and the fruit
put(step=3,mat='reed',rise=True)
def mat_(cx,cy,w,d,turn,m,z=.0):
    M=Matrix.Translation((cx,cy,z))@Matrix.Rotation(turn,4,'Z'); n=int(w/.022)
    o=cloth(lambda u,v:M@Vector(((u-.5)*w,(v-.5)*d,.010+.0035*abs(sin(u*n*pi/1))*(1)+.0016*sin(v*d/.06*pi+(int(u*n)%2)*pi))),n*3,int(d/.03),.0045,m,1)
mat_(-.45,.30,1.60,.95,.04,'reed'); put(mat='redwool'); cloth(lambda u,v:Vector((.72+(u-.5)*.72,.25+(v-.5)*1.45,.012+.010*NZ.noise((u*4,v*7,1))+.008*max(0,NZ.noise((u*9,v*5,3))))),40,70,.008,'redwool',2)
put(mat='wool'); 
def pil(u,v,t): a,b=2*u-1,2*v-1; e=max(0,1-a**4)*max(0,1-b**4); return Vector((.72+a*.26,.78+b*.17,.085+(.065 if t else -.050)*e**.45))
join([cloth(lambda u,v:pil(u,v,True),26,20,0,'wool',1),cloth(lambda u,v:pil(1-u,v,False),26,20,0,'wool',1)])
put(mat='straw'); BX,BY=-.55,.02; PB=[]
for i in range(9*40+1): a=2*pi*i/40; t=i/360; q=.19*(.66+.34*t**.7); PB.append((BX+q*cos(a),BY+q*sin(a),.026+.105*t))
tube(PB,.0075,6,'straw'); lathe([(0,.022),(.125,.022),(.170,.075),(0,.075)],30,(BX,BY,0),'straw',n=0)
put(mat='berry'); pm=join([lathe([(0,-.040),(.022,-.036),(.039,-.014),(.040,.008),(.028,.028),(.010,.036),(0,.037)],18,mat='berry',n=3),lathe([(.007,.034),(.008,.044),(.015,.056),(.010,.050),(.004,.040)],8,mat='berry',n=0)]); again(pm,[Matrix.Translation((BX+x,BY+y,.118+z))@Matrix.Rotation(r,4,'X')@Matrix.Rotation(r*1.7,4,'Y') for x,y,z,r in((-.07,.03,0,.4),(.03,.08,0,1.1),(.08,-.02,0,-.7),(.0,-.07,0,.2),(.005,.01,.045,.9),(-.08,-.055,0,-1.3))])
save('booth')
