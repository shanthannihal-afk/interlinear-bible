# Coins of the Gospels, much larger than life in the viewer: denarius of Tiberius (Mark 12:13-17), shekels of Tyre (Matthew 17:27; 26:15), two lepta (Mark 12:41-44).
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
from mathutils.bvhtree import BVHTree
new(); R=random.Random(3)
def blank(r,t,seed,mat,beads=0,dish=.12):
    """A struck blank lying flat, its face at height 0, its edge uneven."""
    pr=[(0,-t)]+[(r*k/8,-t) for k in range(1,8)]+[(r*.965,-t+.01*r),(r,-t+.05*r),(r*1.004,-t/2),(r,-.05*r),(r*.965,-.004*r)]+[(r*k/14,-.018*r*(1-k/14)*0-.012*r) for k in range(13,0,-1)]+[(0,-.012*r)]
    o=lathe(pr,120,n=0,mat=mat,sharp=40)
    for v in o.data.vertices:
        a=math.atan2(v.co.y,v.co.x); q=1+.018*NZ.noise((cos(a)*1.6,sin(a)*1.6,seed))+.007*NZ.noise((cos(a)*7,sin(a)*7,seed)); v.co.x*=q; v.co.y*=q; v.co.z+=.010*r*NZ.noise((v.co.x/r*1.7,v.co.y/r*1.7,seed+4))+.0028*r*NZ.noise((v.co.x/r*11,v.co.y/r*11,seed))
    if beads: b=lathe([(0,.020*r),(.012*r,.014*r),(.017*r,0)],8,mat=mat,n=0,sharp=0); copies(b,[Matrix.Translation((.915*r*cos(a)*(1+.01*sin(3*a)),.915*r*sin(a),-.012*r)) for a in[2*pi*i/beads for i in range(beads)]])
def legend(text,r,size,a0,a1,mat,high=.02,inward=False):
    n=len(text); 
    for i,ch in enumerate(text):
        if ch==' ': continue
        a=a0+(a1-a0)*i/max(1,n-1); M=Matrix.Translation((r*cos(a),r*sin(a),-.012*R0))@Matrix.Rotation(a+(pi/2 if inward else -pi/2),4,'Z')@Matrix.Translation((0,-size*.36,high*R0/2)); print_(ch,size,M,mat,thick=high*R0/2,res=2)
def flat(o,M,high):
    """Presses o into a relief: the plane of M's x and y, and only a little of its height."""
    o.data.transform(M); 
    if M.determinant()<0: o.data.flip_normals()
    for v in o.data.vertices: v.co.z=-.013*R0+max(-.02*R0,v.co.z*high)
    return o
def head(scale,at,mat,high=.30,beard=False,lion=False):
    """A head in profile, looking right, with short hair and a wreath of laurel."""
    F_=load(('body','eyes'),'figure-person.blend'); b=join(sorted(F_,key=lambda o:o.name)); b['mat']=mat; bm=bmesh.new(); bm.from_mesh(b.data); bm.transform(b.matrix_world); b.matrix_world=Matrix(); zt=max(v.co.z for v in bm.verts); bmesh.ops.delete(bm,geom=[v for v in bm.verts if v.co.z<zt-.315 or v.co.x<-.004 or abs(v.co.x)>.105],context='VERTS'); bmesh.ops.subdivide_edges(bm,edges=[e for e in bm.edges if e.calc_length()>.006],cuts=1,use_grid_fill=True); bmesh.ops.triangulate(bm,faces=bm.faces); bm.to_mesh(b.data); tree=BVHTree.FromBMesh(bm); bm.free()
    zc=zt-.135; ym=-.02; M=Matrix.Translation(at)@Matrix.Scale(scale/.13,4)@Matrix(((0,-1,0,ym),(0,0,1,-zc),(1,0,0,0),(0,0,0,1)))
    def on(y,z): h=tree.ray_cast(Vector((.4,y,z)),Vector((-1,0,0))); return (h[0],h[1]) if h[0] else (None,None)
    L=[]; lock=loft([[(x*w,y_,.0035*h*(1-x*x)) for x in(-1,-.5,0,.5,1)] for y_,w,h in((-.013,.0005,.1),(-.008,.0042,.8),(0,.0060,1.25),(.008,.0046,1),(.014,.0008,.1))],mat,closed=False,sharp=0); PL=[]
    ear=(.012,zt-.125)
    for i in range(16):
        for j in range(17):
            y=-.105+.0135*j+.006*(i%2); z=zt-.004-.0125*i; p,n=on(y,z)
            if not p or p.x<.006: continue
            hair=(z>zt-.055 and y>-.088+.45*(zt-.055-z)) or (y>.004+.12*max(0,zt-.12-z) and z>zt-.215) or (z>zt-.082 and y>-.075)
            face_beard=beard and z<zt-.150 and y<.012 and z>zt-.262 and not(zt-.190<z<zt-.168 and y<-.082)
            if (hair or face_beard) and not(abs(y-ear[0])<.018 and abs(z-ear[1])<.030):
                a=math.atan2(z-(zt-.085),y-.01)+pi/2*(1 if hair else .4)+R.uniform(-.45,.45); d=Vector((0,cos(a),sin(a))); d=(d-n*d.dot(n)).normalized(); s=d.cross(n); q=Matrix((( *(s),0),(*(d),0),(*(n),0),(0,0,0,1))).transposed(); PL.append(Matrix.Translation(p+n*.0015)@q@Matrix.Scale(R.uniform(.85,1.2),4))
    L.append(copies(lock,PL)); lf=loft([[(x*w,y_,.0030*(1-abs(x))+.0012) for x in(-1,-.4,0,.4,1)] for y_,w in((0,.0010),(.008,.0068),(.018,.0085),(.028,.0055),(.036,.0004))],mat,closed=False,sharp=0); PL=[]
    for i in range(11):                                            # the wreath
        t=i/10; y=.088-.165*t; z=zt-.098+.075*sin(pi*(.12+.62*t)); p,n=on(y,z)
        if not p: continue
        for sg in(-1,1): a=math.atan2(.075*pi*.62*cos(pi*(.12+.62*t)),-.165)+sg*.42; d=Vector((0,cos(a),sin(a))); n2=Vector((1,0,0)); s=d.cross(n2); q=Matrix(((*s,0),(*d,0),(*n2,0),(0,0,0,1))).transposed(); PL.append(Matrix.Translation(p+Vector((.006,0,0)))@q)
    L.append(copies(lf,PL))
    for sg in(): L.append(tube([Vector((.030,.076+.030*t,zt-.112-.075*t+sg*.006*sin(t*5)-.010*sg*t)) for t in[i/12 for i in range(13)]],.0035,6,mat))   # its ribbons
    0 and L.append(tube([Vector((.030-.012*abs(t),(.075 if t>0 else -.0)+.0-.050*0+(.060*t if t>0 else .055*t)*0-.035+.075*0+.055*t,zt-.292+.020*t*t)) for t in[-1+i/8 for i in range(17)]],.006,8,mat)) if not lion else None
    for o in L+[b]: flat(o,M,high)
    if lion:                                                       # the lion's skin of Melqart, knotted at the neck
        for k in range(3): flat(tube([Vector((.02,-.045+.030*k+.05*t,zt-.262-.050*t+.010*sin(t*6+k))) for t in[i/12 for i in range(13)]],lambda t:.010*(1-.6*t),8,mat),M,high)
def seated(M,mat):
    """The seated woman with sceptre and branch on the back of the denarius."""
    q=lambda P,r,n=8:flat(tube(catmull(P,6),r,n,mat),M,.55)
    q([(.02,.34,0),(.04,.18,0),(.02,-.02,0)],lambda t:.085+.03*t); q([(.04,-.05,0),(-.16,-.08,0),(-.30,-.12,0)],lambda t:.085-.02*t); q([(-.29,-.12,0),(-.31,-.34,0),(-.33,-.60,0)],lambda t:.068+.018*t); q([(-.18,-.12,0),(-.20,-.36,0),(-.17,-.60,0)],lambda t:.05+.03*t); q([(-.32,-.63,0),(-.42,-.65,0)],.026)
    for k in range(4): q([(-.27+.055*k,-.16,.05),(-.29+.06*k,-.38,.08),(-.32+.075*k,-.60,.06)],.012,6)
    for k in range(3): q([(-.02+.04*k,.28,.06),(.00+.04*k,.12,.09),(-.02+.05*k,-.03,.08)],.010,6)
    flat(lathe([(0,-.075),(.05,-.055),(.066,0),(.05,.055),(0,.075)],24,(0,0,0),mat),M@Matrix.Translation((.0,.47,0)),.55); q([(.045,.46,.03),(.075,.52,.03),(.03,.555,.03)],.018)
    q([(-.03,.30,.03),(-.17,.17,.04),(-.33,.24,.03)],lambda t:.034-.012*t); q([(.08,.30,0),(.23,.20,0),(.27,.36,0)],lambda t:.034-.012*t); q([(.29,.70,0),(.27,.36,0),(.22,-.62,0)],.014); q([(-.34,.22,0),(-.36,.38,0),(-.40,.52,0)],.010)
    for k in range(5): q([(-.355-.008*k,.30+.045*k,0),(-.41-.008*k+.09*(k%2),.36+.045*k,0)],lambda t:.016*(1-.7*t))
    for x in(.13,-.06): q([(x,-.16,-.02),(x+.01,-.62,-.02)],.020)
    q([(-.10,-.15,0),(.20,-.15,0)],.024); q([(.17,-.14,0),(.19,.10,0)],.018); q([(-.48,-.675,0),(.36,-.675,0)],.010)
def eagle(M,mat):
    f=lambda P,w,side=(1,0,0):flat(feather([Vector(p) for p in catmull(P,5)],w,side,mat=mat,camber=.25,thick=.12),M,.6); q=lambda P,r,n=8:flat(tube(catmull(P,6),r,n,mat),M,.6)
    q([(-.10,.36,0),(.0,.12,0),(.10,-.16,0),(.16,-.30,0)],lambda t:.035+.145*sin(pi*min(1,.18+t*.82))**.9,18); q([(-.02,.26,.02),(-.11,.42,.03),(-.15,.50,.03),(-.22,.51,.03)],lambda t:.088-.022*t,14); q([(-.24,.515,.05),(-.31,.50,.05),(-.335,.44,.05)],lambda t:.030*(1-.85*t)); flat(lathe([(0,.02),(.014,.01),(.016,0)],10,(0,0,0),mat),M@Matrix.Translation((-.19,.525,.10)),.6)
    for k in range(8): f([(.02+.018*k,.24-.02*k,.12),(.13+.022*k,.02-.03*k,.15),(.20+.030*k,-.24-.036*k+.02*(k%2),.08)],.034)
    for k in range(6): f([(-.05+.035*k,.26-.01*k,.16),(.0+.04*k,.14-.03*k,.18),(.03+.045*k,.02-.04*k,.16)],.030)
    for k in range(5): f([(.13+.02*k,-.26,.02),(.20+.045*k,-.42,.03),(.24+.07*k,-.60+.035*k,.02)],.036)
    for k in range(9): f([(-.10+.03*(k%3),.22-.09*(k//3),.12),(-.11+.03*(k%3)+.02*(k//3),.14-.09*(k//3),.15),(-.10+.035*(k%3)+.03*(k//3),.07-.09*(k//3),.13)],.022)
    for x in(-.05,.09): q([(x+.05,-.24,.03),(x,-.36,.03),(x-.02,-.52,.03)],lambda t:.060*(1-.62*t)); [q([(x-.02,-.52,.03),(x-.02+dx,-.565,.03)],lambda t:.018*(1-.6*t)) for dx in(-.09,-.04,.05)]
    q([(-.42,-.575,0),(.0,-.60,0),(.42,-.575,0)],.024); q([(-.52,-.30,0),(-.40,-.02,0),(-.30,.22,0)],lambda t:.020*(1-.4*t))         # it stands on a prow, a palm branch behind
    for k in range(7): q([(-.50+.028*k,-.26+.068*k,0),(-.56+.030*k,-.14+.072*k,0)],lambda t:.013*(1-.7*t))
def coin(at,turn,tilt,make):
    a=set(bpy.data.objects); make(); L=[o for o in bpy.data.objects if o not in a and o.type=='MESH']; o=join(L); o.matrix_world=Matrix.Translation(at)@tilt@Matrix.Rotation(turn,4,'Z'); bpy.context.view_layer.update(); M=o.matrix_world.copy(); o.data.transform(M); o.matrix_world=Matrix(); low=min(v.co.z for v in o.data.vertices); o.data.transform(Matrix.Translation((0,0,at[2]-low if tilt!=Matrix.Identity(4) or True else 0))); creases(o,45)
I4=Matrix.Identity(4); lean=lambda a,b:Matrix.Rotation(b,4,'Z')@Matrix.Rotation(a,4,'X')
def den(back):
    global R0; R0=.0094; put(mat='coin'); blank(R0,.0021,1+back,'coin',64)
    if not back: head(.0056,(.0003,-.0002,0),'coin'); legend('TI CAESAR DIVI',.0076,.00175,-2.30,-4.35,'coin'); legend('AVG F AVGVSTVS',.0076,.00175,.98,-.95,'coin')
    else: seated(Matrix.Translation((0,.0002,0))@Matrix.Scale(.0095,4),'coin'); legend('PONTIF',.0076,.00185,-2.55,-3.75,'coin'); legend('MAXIM',.0076,.00185,.62,-.62,'coin')
def shek(back):
    global R0; R0=.0136; put(mat='coin'); blank(R0,.0030,5+back,'coin',84)
    if not back: head(.0088,(.0004,.0004,0),'coin',.32)
    else: eagle(Matrix.Translation((.0002,.0002,0))@Matrix.Scale(.0152,4),'coin'); legend('ΤΥΡΟΥ ΙΕΡΑΣ',.0110,.0021,-2.42,-4.50,'coin'); legend('ΚΑΙ ΑΣΥΛΟΥ',.0110,.0021,1.36,-.62,'coin')
def lep(back):
    global R0; R0=.0070; put(mat='copper'); blank(R0,.0016,9+back,'copper'); q=lambda P,r:flat(tube(catmull(P,8),r,8,'copper'),Matrix.Scale(R0,4),.7)
    if not back: q([(0,.52,0),(0,.0,0),(0,-.50,0)],.050); q([(-.26,.34,0),(0,.36,0),(.26,.34,0)],.045); q([(-.42,-.12,0),(-.30,-.42,0),(0,-.54,0),(.30,-.42,0),(.42,-.12,0)],lambda t:.055); q([(.10*cos(a),.62+.10*sin(a),0) for a in[i*pi/6 for i in range(13)]],.03); q([(.78*cos(a),.78*sin(a),0) for a in[i*pi/12 for i in range(25)]],.030)
    else:
        for k in range(8): a=k*pi/4+.1; q([(.10*cos(a),.10*sin(a),0),(.42*cos(a),.42*sin(a),0),(.62*cos(a),.62*sin(a),0)],lambda t:.075*(1-.55*t))
        q([(.76*cos(a)*(1+.02*sin(5*a)),.76*sin(a),0) for a in[i*pi/12 for i in range(25)]],.026); flat(lathe([(0,.12),(.08,.10),(.12,0)],20,(0,0,0),'copper'),Matrix.Scale(R0,4),.7)
Z=0
coin((-.0205,.0060,Z),.05,I4,lambda:den(0)); coin((.0010,.0085,Z),-.08,I4,lambda:den(1))
coin((-.0150,-.0200,Z),.10,I4,lambda:shek(0)); coin((.0165,-.0170,Z),-.06,I4,lambda:shek(1))
coin((.0205,.0070,Z),.2,I4,lambda:lep(0)); coin((.0355,.0010,Z),.1,I4,lambda:lep(1))
save('coins')
