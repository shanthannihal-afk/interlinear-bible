"""One of the ten bronze stands with its basin, 1 Kings 7:27-39: a stand of four by four by three cubits on four wheels of a cubit and a half, its panels
worked with lions, oxen and cherubim, a round band half a cubit high above, and on it a basin of four cubits that held forty baths."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from beasts import *
src=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'sea.py'),encoding='utf-8').read(); exec(src[src.index('def ox'):src.index('B=1.40')])
new(); random.seed(7); C=CUBIT; W=4*C; H=3*C; R=.75*C; ZF=R+.035
# ---- 0: four wheels with their axles
put(step=0,mat='bronze',rise=True); XW=W/2-.16
def wheel():
    L=[tube([(0,(R-.030)*cos(a),(R-.030)*sin(a)) for a in[2*pi*i/72 for i in range(72)]],.030,10,'bronze',closed=True,flat=.8,up=(1,0,0)),tube([(0,(R-.085)*cos(a),(R-.085)*sin(a)) for a in[2*pi*i/60 for i in range(60)]],.010,6,'bronze',closed=True)]
    h=lathe([(0,.10),(.045,.098),(.052,.085),(.052,.060),(.070,.050),(.078,.030),(.078,-.030),(.070,-.050),(.052,-.060),(.052,-.085),(0,-.088)],28,mat='bronze',n=3); h.data.transform(Matrix.Rotation(pi/2,4,'Y')); L.append(h)
    for k in range(8):
        a=2*pi*k/8; d=Vector((0,cos(a),sin(a))); L.append(tube([d*.070,d*.13,d*.20,d*(R-.045)],lambda t:.022-.010*sin(pi*min(1,t*1.1)),9,'bronze'))
        q=lathe([(0,.0),(.016,.004),(.020,.012),(.016,.020),(0,.024)],12,mat='bronze',n=2); q.data.transform(stand(d*(R-.110),d)); L.append(q)
    return join(L)
again(wheel(),[Matrix.Translation((s*XW,y,R)) for s in(1,-1) for y in(W/2-R-.05,-W/2+R+.05)])
for y in(W/2-R-.05,-W/2+R+.05):
    tube([(-XW-.11,y,R),(XW+.11,y,R)],.026,14)
    for s in(1,-1): o=lathe([(0,.03),(.030,.025),(.038,.010),(.038,0),(0,0)],16,mat='bronze',n=2); o.data.transform(stand((s*(XW+.10),y,R),(s,0,0))); box(.075,.085,ZF-R+.10,(s*(XW-.16),y,R-.045),.008,2)
# ---- 1: the stand: uprights and panels with lions, oxen and cherubim, and wreaths
put(step=1,mat='bronze',rise=True); TZ=H-.05; U=.095
for s in(1,-1):
    for t in(1,-1): box(U,U,H-ZF+.06,(s*(W/2-U/2),t*(W/2-U/2),ZF-.06),.008,2)
for z,h in((ZF,.07),(TZ,.05)):
    for s in(1,-1): box(W-U,U*.7,h,(0,s*(W/2-U/2),z),.006,2); box(U*.7,W-U,h,(s*(W/2-U/2),0,z),.006,2)
def flat(o,h,depth,side,keep):
    """A beast as a relief on a wall that looks to -y: turned to the side, its body pressed flat."""
    o.data.transform(Matrix.Rotation(side*pi/2,4,'Z')); V=[v.co for v in o.data.vertices]; lo=[min(v[i] for v in V) for i in range(3)]; hi=[max(v[i] for v in V) for i in range(3)]; k=h/(hi[2]-lo[2]); cx=(lo[0]+hi[0])/2; cy=(lo[1]+hi[1])/2
    for v in o.data.vertices: v.co=Vector(((v.co.x-cx)*k,(v.co.y-cy)*k*depth,(v.co.z-lo[2])*k))
    bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.delete(bm,geom=[v for v in bm.verts if v.co.y>.006],context='VERTS'); bm.to_mesh(o.data); bm.free(); T_=sum(len(p.vertices)-2 for p in o.data.polygons); apply(o,'DECIMATE',ratio=min(1,keep/T_)); return o
PW=(W-2*U-2*.06)/3; PZ,PH=ZF+.07,TZ-ZF-.07; Y=-W/2+.040; parts=[]
parts.append(box(W-2*U+.02,.030,PH+.01,(0,Y+.015,PZ-.005),.002,1))
for i in range(3):
    x=(i-1)*(PW+.06); P=[(x-PW/2+.02,PZ+.02),(x+PW/2-.02,PZ+.02),(x+PW/2-.02,PZ+PH-.02),(x-PW/2+.02,PZ+PH-.02)]; parts.append(tube([(a,Y-.004,b) for a,b in P],.010,6,closed=True)); parts.append(tube([(x+(a-x)*.90,Y-.002,PZ+PH/2+(b-PZ-PH/2)*.93) for a,b in P],.005,5,closed=True))
    if i<2: parts.append(box(.052,.050,PH,(x+(PW+.06)/2,Y-.002,PZ),.006,2))
a=flat(lion('bronze',5000,3,.8,5),.275,.46,1,7000); a.data.transform(Matrix.Translation((-(PW+.06),Y,PZ+.26))); parts.append(a)
a=flat(ox(),.325,.42,-1,6000); a.data.transform(Matrix.Translation((PW+.06,Y,PZ+.26))); parts.append(a)
a=relief(PH*.90,.34,'bronze',4200); lo=min(v.co.z for v in a.data.vertices); wd=max(abs(v.co.x) for v in a.data.vertices); k=min(1,(PW/2-.03)/wd); a.data.transform(Matrix.Translation((0,Y,PZ+.03))@Matrix.Diagonal((k,1,1,1))@Matrix.Translation((0,0,-lo))); parts.append(a)
leaf=feather([Vector((0,0,0)),Vector((.018,0,-.022)),Vector((.022,0,-.050)),Vector((.014,0,-.072))],.026,(0,1,0),6,'bronze',.2,.25)                # hanging wreaths below the lion and the ox
M=[]
for x in(-(PW+.06),PW+.06):
    for t in(-1,1):
        for i in range(7): q=i/7; p=Vector((x+t*(PW*.38)*(1-q),Y-.010,PZ+.215-.115*sin(q*pi/2))); M.append(Matrix.Translation(p)@Matrix.Rotation(t*(.9-.7*q),4,'Y')@Matrix.Rotation(.3*(-1)**i,4,'X')@Matrix.Scale(1.15,4))
    parts.append(tube(catmull([(x-PW*.38,Y-.008,PZ+.215),(x-PW*.22,Y-.012,PZ+.145),(x,Y-.014,PZ+.100),(x+PW*.22,Y-.012,PZ+.145),(x+PW*.38,Y-.008,PZ+.215)],6),.008,6))
parts.append(copies(leaf,M)); again(join(parts),[Matrix.Rotation(q*pi/2,4,'Z') for q in range(4)])
# ---- 2: the top: a round band half a cubit high, an opening of a cubit and a half, a support and a handle at each corner
put(step=2,mat='bronze',rise=True); RO=.75*C; 
def plate(z,t,r,n=32):
    bm=bmesh.new(); O=[];I=[]
    for i in range(4*n): a=2*pi*i/(4*n)+pi/4*0; m=max(abs(cos(a)),abs(sin(a))); O.append((W/2*cos(a)/m,W/2*sin(a)/m)); I.append((r*cos(a),r*sin(a)))
    V=[[bm.verts.new((x,y,zz)) for x,y in L] for L,zz in((O,z),(O,z+t),(I,z+t),(I,z))]
    for a,b in zip(V,V[1:]+V[:1]):
        for i in range(4*n): bm.faces.new((a[i],a[(i+1)%(4*n)],b[(i+1)%(4*n)],b[i]))
    bmesh.ops.recalc_face_normals(bm,faces=bm.faces); return mesh('plate',bm,'bronze',sharp=30)
plate(H-.02,.035,RO); BZ=H+.015
lathe([(RO+.02,BZ),(RO+.055,BZ),(RO+.060,BZ+.02),(RO+.035,BZ+.045),(RO+.030,BZ+.5*C-.055),(RO+.052,BZ+.5*C-.030),(RO+.055,BZ+.5*C),(RO-.005,BZ+.5*C),(RO-.005,BZ),(RO+.02,BZ)],72,n=3)
ros=lathe([(0,.012),(.010,.010),(.020,.003),(.024,0)],14,mat='bronze',n=2,sharp=0); M=[]
for i in range(28): a=2*pi*i/28; d=Vector((cos(a),sin(a),0)); M.append(stand(d*(RO+.030)+Vector((0,0,BZ+.5*C*.5)),d))
copies(ros,M)
RB=2*C; HB=.68; ZB=BZ+.5*C-.055; prof=lambda r:ZB+HB*(r/RB)**2.1
for k in range(4):
    a=pi/4+k*pi/2; d=Vector((cos(a),sin(a),0)); c=d*(W/2*sqrt(2)-.10); up=Vector((0,0,1))
    bar(catmull([c+up*(H-.01),c+up*(H+.10)-d*.02,d*.92+up*(H+.20),d*.80+up*(prof(.80)-.028)],8),.11,.040,'bronze'); bar(catmull([d*.80+up*(prof(.80)-.024),d*.87+up*(prof(.87)-.018),d*.895+up*(prof(.895)+.01)],5),.13,.022,'bronze')
    box(.15,.15,.03,tuple(c+up*(H+.012)),.008,2,turn=None)
    L_=c+up*(H-.16)+d*.04; tube(catmull([L_+up*.05,L_+d*.085+up*.055,L_+d*.125+up*.0,L_+d*.085-up*.055,L_-up*.05],7),.016,10)                  # the handles
# ---- 3: the basin, four cubits across, with water
put(step=3,mat='bronze',rise=True); th=.018; rs=[RB*i/22 for i in range(23)]; P=[(r,prof(r)) for r in rs]+[(RB+.012,prof(RB)+.016),(RB+.008,prof(RB)+.034),(RB-.012,prof(RB)+.036)]+[(max(0,r-.010),prof(r)+th) for r in rs[::-1]]
o=lathe(P,112,n=0,sharp=40); o['bake']='open'; tube([((RB-.004)*cos(a),(RB-.004)*sin(a),prof(RB)-.085) for a in[2*pi*i/112 for i in range(112)]],.008,6,closed=True)
put(step=3,mat='water'); rw=RB*.94; lathe([(0,prof(rw)+th-.002),(rw*.5,prof(rw)+th-.002),(rw,prof(rw)+th-.002)],80,n=0,sharp=0)['bake']='open'
print('BATHS',round(sum(pi*((a+b)/2)**2*(prof(b)-prof(a)) for a,b in zip([RB*i/400 for i in range(400)],[RB*(i+1)/400 for i in range(400)]))*1000/22,1)); save('stands')
