# David's sling, the five smooth stones and the shepherd's bag, 1 Samuel 17:40, 49-50. Sling stones found at Lachish are about 6 cm.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(9)
put(step=0)                                                     # five smooth stones from the brook
for i,(x,y,s) in enumerate(((.02,-.155,.031),(.100,-.170,.028),(.172,-.140,.030),(.070,-.095,.0265),(.142,-.082,.029))):
    bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=5,radius=1); o=mesh('stone',bm,('pebble','limestone','stone','darkstone','pebble')[i],sharp=0); rough(o,.07,1.3,i+2); o.data.transform(Matrix.Diagonal((s*1.08,s*.96,s*.86,1))); o.data.transform(Matrix.Rotation(random.uniform(0,6),4,'Z')); lo=min(v.co.z for v in o.data.vertices); o.data.transform(Matrix.Translation((x,y,-lo)))
put(step=1)                                                     # the sling: a pocket woven of wool and two cords, one with a loop for the finger
bm=bmesh.new(); n,m=64,22; Lx=.075; V=[]; G=bm.verts.layers.float_vector.new('grain')
def pocket(u,v,off=0):
    w=.030*(1-abs(u)**2.4)**.6+.0035; x=u*Lx; y=v*w; z=.0045+.016*(abs(v)**2)*(1-u*u)**.5+.010*abs(u)**3*0+off; return Vector((x,y,z))
for off in(0,.0026):
    V.append([[bm.verts.new(pocket(-1+2*i/n,-1+2*j/m,off)) for j in range(m+1)] for i in range(n+1)])
for k,A in enumerate(V):
    for i in range(n+1):
        for j in range(m+1): A[i][j][G]=((-1+2*j/m)*.03+.2,i/n*.15,0)
    for i in range(n):
        for j in range(m): bm.faces.new((A[i][j],A[i+1][j],A[i+1][j+1],A[i][j+1]))
for i in range(n):
    for j in(0,m): bm.faces.new((V[0][i][j],V[0][i+1][j],V[1][i+1][j],V[1][i][j]))
R=Matrix.Translation((-.10,.02,0))@Matrix.Rotation(.35,4,'Z'); o=mesh('pocket',bm,'goathair',sharp=40); o.data.transform(R)
for v in(-1,1): q=rope([R@(pocket(-1+2*i/200,v)+Vector((0,0,.0013))) for i in range(201)],.0019,60,'rope',seg=6)
for i in range(-6,7):                                            # ribs of the weave
    u=i/7; tube([R@(pocket(u,v/8,.0028)) for v in range(-8,9)],.0011,6,'rope')
def cord(P,turns): return rope(catmull(P,26),.0026,turns,'rope',strands=3,seg=7)
E=[R@Vector((s*Lx,0,.0055)) for s in(-1,1)]
cord([E[0],E[0]+Vector((-.05,-.02,-.002)),(-.255,-.05,.003),(-.300,.03,.003),(-.255,.115,.003),(-.165,.135,.003),(-.110,.185,.003),(-.170,.235,.003),(-.255,.225,.003),(-.290,.180,.003)],120)
c=Vector((-.300,.166,.003)); rope([c+Vector((.017*cos(2*pi*i/90),.017*sin(2*pi*i/90),.0005)) for i in range(90)],.0025,9,'rope',closed=True,strands=3,seg=7)
cord([E[1],E[1]+Vector((.04,.02,-.002)),(.055,.110,.003),(.115,.085,.003),(.180,.115,.003),(.160,.185,.003),(.075,.200,.003),(.000,.180,.003),(-.040,.225,.003),(.020,.268,.003),(.110,.262,.003)],116); kn=Vector((.114,.262,.0045))
for a in range(3): rope([kn+Matrix.Rotation(a*1.05,3,'Z')@Matrix.Rotation(1.0,3,'X')@Vector((.0048*cos(2*pi*i/40),.0048*sin(2*pi*i/40),0)) for i in range(40)],.0022,5,'rope',closed=True,strands=3,seg=6)
for i in range(16): a=random.uniform(-.7,.7); tube([kn+Vector((.004,0,0)),kn+Vector((.018*cos(a),.018*sin(a),-.001)),kn+Vector((random.uniform(.028,.036)*cos(a*1.2),.034*sin(a*1.2),-.0035))],.0007,5,'rope')
put(step=2)                                                     # the shepherd's bag
bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); bmesh.ops.create_grid(bm,x_segments=60,y_segments=60,size=1); bmesh.ops.delete(bm,geom=bm.verts[:],context='VERTS'); V=[]
from mathutils import noise as NZ
for k in range(53):
    t=k/52; row_=[]
    for j in range(96):
        a=2*pi*j/96; w=.092*(sin(pi*min(1,.10+t*.62))**.55)*(1-.16*t); dp=.044*(sin(pi*min(1,.08+t*.80))**.6)*(1-.35*t)+.004; f=.006*t*sin(a*9+2)+.004*t*sin(a*17); z=.004+.165*t; p=Vector((w*(abs(cos(a))**.8)*(1 if cos(a)>0 else -1),(dp+f)*sin(a),z)); p+=NZ.noise_vector(p/.05)*.0045; row_.append(bm.verts.new(p)); row_[-1][G]=(a*.07+.3,t*.17,0)
    V.append(row_)
for a,b in zip(V,V[1:]):
    for j in range(96): bm.faces.new((a[j],a[(j+1)%96],b[(j+1)%96],b[j]))
bm.faces.new(V[0]); o=mesh('bag',bm,'paleleather',sharp=0); bm=bmesh.new(); bm.from_mesh(o.data); bm.verts.ensure_lookup_table(); 
M=Matrix.Translation((.265,.075,0))@Matrix.Rotation(-.35,4,'Z')@Matrix.Rotation(-.16,4,'X'); bm.free(); o.data.transform(M)
bm=bmesh.new(); F_=[]                                            # its flap
for k in range(25):
    t=k/24; F_.append([bm.verts.new(Vector((u*.084*(1-.38*t**2.4),(-.030*sin(min(1,t*2.2)*pi/2)-.012*t+.022*(1-min(1,t*2.2)))+.004*sin(u*7+t*4)*t-.010*(1-u*u),.171+.012*sin(min(1,t*2.4)*pi)*(1-.3*abs(u))-.098*max(0,t-.18)/.82))) for u in[-1+2*j/40 for j in range(41)]])
for a,b in zip(F_,F_[1:]):
    for j in range(40): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
q=mesh('flap',bm,'leather',sharp=0); apply(q,'SOLIDIFY',thickness=.0026); q.data.transform(M)
for k in range(2):                                               # stitches and strap
    e=F_ and None
tube([M@Vector((.0,-.0545,.082)),M@Vector((0,-.060,.080)),M@Vector((0,-.0545,.078))],.004,10,'horn')
strap=catmull([M@Vector((-.082,0,.150)),M@Vector((-.105,.01,.185)),M@Vector((-.09,.05,.13)),M@Vector((-.02,.085,.03)),(.255,.190,.004),(.350,.185,.004),(.405,.110,.004),(.375,.05,.03),M@Vector((.098,.0,.12)),M@Vector((.082,0,.152))],16); bm=bmesh.new(); Fm=frames([Vector(p) for p in strap]); R_=[[bm.verts.new(Vector(p)+s*(x*.0085)+u*(y*.0013)) for x,y in((-1,1),(1,1),(1,-1),(-1,-1))] for p,(s,u) in zip(strap,Fm)]
for a,b in zip(R_,R_[1:]):
    for j in range(4): bm.faces.new((a[j],a[(j+1)%4],b[(j+1)%4],b[j]))
mesh('strap',bm,'leather',sharp=40); save('sling')
