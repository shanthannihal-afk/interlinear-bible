"""The altar of bronze that Solomon made, 2 Chronicles 4:1: 20 x 20 x 10 cubits. Its horns are as on the altar of the Tabernacle (Exodus 27:2; 1 Kings 1:50);
a ramp leads up to it, as the Law forbids steps (Exodus 20:26). On it lies the wood for the fire that must not go out (Leviticus 6:12-13)."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(20); R=random.Random(20); C=CUBIT; W=20*C; H=10*C; RIM=2*C; PIT=.75; RW=4.0; RL=13.0
# ---- 0: the altar: sheets of bronze in frames, riveted
put(step=0,mat='bronze',rise=True); N,ROWS=8,4; PL=[]; w=W/N; h=(H-.55-.40)/ROWS
def side(i,x,z,out=0): return Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((x,-W/2-out,z))
sh=[]
for v in range(3):                                                                 # three sheets, each dented a little in its own way
    o=cloth(lambda a,b:Vector(((a-.5)*(w-.10),-.006*NZ.noise((a*2.2+v*9,b*2.2,1))-.004*NZ.noise((a*5+v*9,b*5,1))*min(1,min(a,1-a,b,1-b)*12),(b-.5)*(h-.10))),12,9,0,'bronze',1); sh.append((o,[]))
for i in range(4):
    for a in range(N):
        for b in range(ROWS): sh[(a*5+b*3+i)%3][1].append(side(i,-W/2+w*(a+.5),.40+h*(b+.5),-.02))
for o,m in sh:
    for p in o.data.polygons:
        if p.normal.y>0: p.flip()
    again(o,m)
up=box(.125,.06,H-.95+.02,(0,0,0),.012,2,'bronze'); again(up,[side(i,-W/2+w*a+(.055 if a==0 else -.055 if a==N else 0),.39,.02) for i in range(4) for a in range(N+1)])
ac=box(W+.06,.055,.11,(0,0,0),.012,2,'bronze'); again(ac,[side(i,0,.40+h*b-.055,.018) for i in range(4) for b in range(1,ROWS)])
rv=lathe([(0,.020),(.013,.018),(.022,.011),(.026,0),(0,0)],12,mat='bronze',n=2); again(rv,[side(i,-W/2+w*a+(.055 if a==0 else -.055 if a==N else 0),.40+h*(b+k/4),.05)@Matrix.Rotation(pi/2,4,'X') for i in range(4) for a in range(N+1) for b in range(ROWS) for k in(.6,1.4,2.3,3.1)])
def band(z0,prof):                                                                 # mouldings at the foot and the top
    return moulding(z0,prof,W,W)
band(0,[(0,0),(.22,0),(.24,.02),(.24,.20),(.20,.25),(.14,.28),(.12,.36),(.08,.40),(0,.41)]); band(H-.56,[(0,0),(.07,.01),(.09,.06),(.07,.11),(.07,.16),(.15,.26),(.19,.33),(.20,.37),(.20,.53),(.18,.56),(0,.56)])
# the top: a rim to walk on, and the hearth let into it, with a grating
a=W/2; b=a-RIM
for i in range(4):
    for k in range(5):
        L0=(2*a-RIM)/5; box(L0-.01,RIM-.01,.05,(0,0,0),.006,2,'bronze').data.transform(Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((-a+L0*(k+.5),-a+RIM/2,H-.045)))
q=tray(2*b,2*b,H-PIT,H,bottom=False); q['bake']='open'
g=tube([(-b,0,0),(0,0,0),(b,0,0)],.035,8,'bronze'); again(g,[Matrix.Translation((0,-b+2*b*(i+.5)/22,H-.42)) for i in range(22)]+[Matrix.Translation((-b+2*b*(i+.5)/22,0,H-.45))@Matrix.Rotation(pi/2,4,'Z') for i in range(22)])
put(mat='charcoal'); cloth(lambda u,v:Vector(((u-.5)*2*b,(v-.5)*2*b,H-PIT+.02+.05*NZ.noise((u*9,v*9,1)))),40,40,0,'charcoal',4)
put(mat='bronze')
for x in(-1,1):
    for y in(-1,1): horn((x*(W/2-.45),y*(W/2-.45),H-.01),x,y,.90,1.15,.22)
# ---- 1: the ramp
put(step=1,mat='ashlar',rise=True); y0=-W/2-.245; rows=10; bh=(H-.02)/rows
for j in range(rows):                                                               # its sides of hewn stone, one course on another, cut along the slope
    z=j*bh; far=y0-RL*(1-(z)/H); n=max(1,round((y0-far)/.95)); off=.45 if j%2 else 0; y=y0
    while y>far+.02:
        l=.95 if y!=y0 or not off else off; y1=max(far,y-l)
        for s in(1,-1):
            top0=min(bh,(1-(y0-y)/RL)*H-z); top1=min(bh,(1-(y0-y1)/RL)*H-z)
            if top0>.03:
                bm=bmesh.new(); x0,x1=s*(RW/2-.32),s*RW/2; V=[bm.verts.new(p) for p in((x0,y-.004,z),(x1,y-.004,z),(x1,y1+.004,z),(x0,y1+.004,z),(x0,y-.004,z+top0-.006),(x1,y-.004,z+top0-.006),(x1,y1+.004,z+max(.004,top1-.006)),(x0,y1+.004,z+max(.004,top1-.006)))]
                for f in((0,1,2,3),(4,5,6,7),(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7)): bm.faces.new([V[k] for k in f])
                bmesh.ops.recalc_face_normals(bm,faces=bm.faces); o=mesh('ramp',bm,'ashlar',smooth=False); apply(o,'BEVEL',width=.014,segments=1,limit_method='ANGLE')
        y=y1
put(mat='pavement'); m=14                                                           # the way up, paved
sl=math.atan2(H,RL); LN=math.hypot(H,RL)
for i in range(m):
    for k in range(4):
        d=(i+.5)/m*LN; o=box(RW/4-.014,LN/m-.014,.10,(0,0,0),.012,2,'pavement'); rough(o,.004,.4,i*4+k); o.data.transform(Matrix.Translation((-RW/2+RW/4*(k+.5),y0-RL+d*cos(sl),d*sin(sl)))@Matrix.Rotation(sl,4,'X')@Matrix.Translation((0,0,-.085)))
# ---- 2: the wood and the fire
put(step=2,mat='bark',rise=True); Z0=H-.38
def log(l,r,seed): P=[Vector((-l/2+l*i/10,.03*NZ.noise((i*.5,seed,1)),.03*NZ.noise((i*.5,seed,7)))) for i in range(11)]; o=tube(P,lambda k:r*(1-.15*k),10,'bark'); rough(o,.008,.12,seed); return o
LG=[(log(2.2+.3*i,.085+.012*i,i),[]) for i in range(4)]
for hx,hy in((-1.55,-.9),(1.55,-.9),(0,1.45)):
    for j in range(6):
        for i in range(6): LG[(i+j)%4][1].append(Matrix.Translation((hx+(0 if j%2==0 else -.90+.36*i),hy+(-.90+.36*i if j%2==0 else 0),Z0+.09+.17*j))@Matrix.Rotation((0 if j%2==0 else pi/2)+R.uniform(-.08,.08),4,'Z'))
for o,m in LG: again(o,m)
# ---- 3: the fire
put(step=3,mat='fire',rise=False)
for hx,hy in((-1.55,-.9),(1.55,-.9),(0,1.45)):
    for i in range(26): a=i*2.39996; q=.95*sqrt(i/26); x,y=q*cos(a),q*sin(a); flame((hx+x,hy+y,Z0+.45),(2.2-1.5*(q/.95)**1.2)*R.uniform(.75,1.15),.15+.09*(1-q/.95),(R.uniform(-.12,.12)-x*.25,R.uniform(-.12,.12)-y*.25),'fire',.05,a,.8)
save('bronzealtar')
