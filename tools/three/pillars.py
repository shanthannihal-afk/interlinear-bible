"""The two pillars of bronze, Jachin and Boaz, 1 Kings 7:15-22, 7:41-42, 2 Chronicles 3:15-17 and Jeremiah 52:21-23: 18 cubits high, 12 cubits round,
hollow, the bronze four fingers thick; capitals of 5 cubits like bowls, with network, seven wreaths of chain, two rows of a hundred pomegranates, and lilies."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(7); C=CUBIT; r=12*C/(2*pi); H=18*C; K=5*C; X=2.35; FING=C/24*4*1.0                # X: half the distance between them
PX=[Matrix.Translation((s*X,0,0)) for s in(1,-1)]
def both(o): return again(o,PX)
# ---- 0: the pillars, hollow; bands where the casts meet
put(step=0,mat='bronze',rise=True)
P=[(0,0),(r*1.20,0),(r*1.24,.03),(r*1.24,.16),(r*1.19,.20),(r*1.13,.24),(r*1.10,.33),(r*1.04,.38),(r,.42)]+[(r*(1-.035*t),.42+(H-.62)*t) for t in[i/30 for i in range(1,31)]]+[(r*1.02,H-.19),(r*1.05,H-.15),(r*1.05,H-.05),(r*1.02,H),(r-FING,H),(r-FING,H-1.0)]
s_=lathe(P,120,mat='bronze',n=0,sharp=40)
for v in s_.data.vertices: v.co+=Vector((v.co.x,v.co.y,0)).normalized()*(.0035*NZ.noise(v.co/.35)+.0015*NZ.noise(v.co/.10)) if math.hypot(v.co.x,v.co.y)>.6 else Vector((0,0,0))
both(s_)
for z in(H*.34,H*.67): rr=r*(1-.035*(z-.42)/(H-.62)); both(lathe([(rr-.005,-.045),(rr+.018,-.040),(rr+.024,0),(rr+.018,.040),(rr-.005,.045)],120,(0,0,z),'bronze',n=3,sharp=60))
# ---- 1: the capitals, round like bowls
put(step=1); Z=H; Q=catmull([(r*.98,0,0),(r*1.10,.07,0),(r*1.24,.28,0),(r*1.32,.58,0),(r*1.27,.88,0),(r*1.12,1.08,0),(r*1.02,1.18,0)],10)
both(lathe([(r*.98,0)]+[(p.x,p.y) for p in Q]+[(r*.94,1.20),(r*.90,1.32),(0,1.32)],120,(0,0,Z),'bronze',n=0,sharp=50))
def bowl(t,out=0):
    """A point on the outline of the bowl at the part t of its height, out metres off it: (radius, height)."""
    q=t*(len(Q)-1); i=min(len(Q)-2,int(q)); a,b=Q[i],Q[i+1]; p=a.lerp(b,q-i); d=(b-a).normalized(); return p.x+d.y*out,p.y-d.x*out
def on(a,t,out=0): R_,z=bowl(t,out); return Vector((R_*cos(a),R_*sin(a),Z+z))
# ---- 2: network of lattice over them, and seven wreaths of chain on each
put(step=2); L=[]; n=36
for d in(1,-1):
    for k in range(n): L.append(tube([on(2*pi*k/n+d*t*1.25,t*.98+.01,.010+(.006 if d>0 else 0)) for t in[i/18 for i in range(19)]],.0115,6,'bronze',caps=False))
for t in(.02,.98): L.append(tube([on(2*pi*i/120,t,.014) for i in range(120)],.026,8,'bronze',closed=True))
both(join(L))
def link_():                                                                       # one link of chain, longer than wide
    return tube([(.030*cos(a)+(.014 if cos(a)>0 else -.014),.021*sin(a),0) for a in[2*pi*i/12 for i in range(12)]],.0078,4,'bronze',closed=True)
M=[]
for s in(1,-1):
    for w in range(7):                                                              # a wreath hangs from one point of the rim to the next
        path=[on(2*pi*(w+u)/7,.88-.50*(1-(2*u-1)**2)**.9,.040) for u in[i/60 for i in range(61)]]; l=0; S=[0]
        for a,b in zip(path,path[1:]): l+=(b-a).length; S.append(l)
        N=round(l/.062)
        for i in range(N):
            g=(i+.5)/N*l; j=max(0,min(59,next(q for q in range(61) if S[q]>=g)-1)); p=path[j].lerp(path[j+1],(g-S[j])/(S[j+1]-S[j])); d=(path[j+1]-path[j]).normalized(); o=Vector((p.x,p.y,0)).normalized(); e=o.cross(d).normalized(); o=d.cross(e)
            if i%2: e,o=o,-e
            m=Matrix((d,e,o)).transposed().to_4x4(); M.append(Matrix.Translation(Vector((s*X,0,0))+p)@m)
again(link_(),M)
M=[]; stud=lathe([(0,.05),(.030,.045),(.050,.022),(.056,0),(0,0)],24,mat='bronze',n=3)
for s in(1,-1):
    for w in range(7): p=on(2*pi*w/7,.88,.014); M.append(Matrix.Translation((s*X,0,0))@stand(p,(p.x,p.y,.25)))
again(stud,M)
# ---- 3: pomegranates, two rows of a hundred on each
put(step=3); pg=join([lathe([(0,-.088),(.018,-.084),(.036,-.064),(.042,-.040),(.036,-.014),(.018,.002),(.009,.008),(.009,.020),(0,.022)],9,mat='bronze',n=1),lathe([(.010,-.084),(.014,-.098),(.021,-.112),(.015,-.106),(.006,-.092)],6,mat='bronze',n=0)]); M=[]
for s in(1,-1):
    for t,h in((.24,0),(.985,.5)):
        for i in range(100): p=on(2*pi*(i+h)/100,t,.050 if t<.5 else .036); M.append(Matrix.Translation(Vector((s*X,0,0))+p)@Matrix.Rotation(2*pi*(i+h)/100,4,'Z'))
again(pg,M)
# ---- 4: lilies at the top
put(step=4); ZL=Z+1.26; HL=K-1.26; L=[]
for ring_n,(n,l,tilt,w,zz) in enumerate(((8,HL*1.06,.60,.60,-.02),(8,HL*1.06,.34,.56,0))):
    for i in range(n):
        a=2*pi*(i+.5*ring_n)/n; o=Vector((cos(a),sin(a),0)); N=16; PT=[]
        for j in range(N+1): t=j/N; PT.append(o*(r*.80+l*tilt*t**2.0)+Vector((0,0,ZL+zz+l*(t-.10*t**4))))
        f=feather(PT,.42*w/.56,(-sin(a),cos(a),0),N,'bronze',.50,.055); L.append(f)
        for q in(-.5,-.25,.25,.5):                                                  # the veins of the petal
            V=[]
            for j in range(2,N-1): t=j/N; d=(PT[j+1]-PT[j-1]).normalized(); sd=Vector((-sin(a),cos(a),0)); u=sd.cross(d); ww=.42*w/.56*(.35+.65*min(1,t/.22)**.7)*(1 if t<.72 else math.sqrt(max(.0006,1-((t-.72)/.28)**2.2))); V.append(PT[j]+sd*(q*ww)+u*(-.50*q*q*ww+.003))
            L.append(tube(V,.0062,5,'bronze',caps=True))
L.append(lathe([(r*.90,-.06),(r*.96,-.03),(r*.98,.02),(r*.93,.07),(r*.84,.10),(r*.70,.55),(r*.60,.62),(0,.62)],72,(0,0,ZL),'bronze',n=3,sharp=50))
both(join(L))
for o in bpy.data.objects: o.matrix_world=Matrix.Translation((0,0,.24))@o.matrix_world
# the floor of the porch under them
put(step=0,mat='ashlar',rise=False)
for i in range(4):
    for j in range(2): box(7.2/4-.008,1.45-.008,.24,(-3.6+.9+1.8*i,-.725+1.45*j,0),.014,2,'ashlar')
save('pillars')
