# The cross with its title in three languages, John 19:17-22. Its height is not given; 2.7 m here.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(8); H=2.75
def beam(L0,w,d,M,seed,step):
    o=box(w,d,L0,(0,0,0),.010,2,'timber'); bm=bmesh.new(); bm.from_mesh(o.data); 
    for _ in range(6):
        e=[e for e in bm.edges if e.calc_length()>.07]
        if not e: break
        bmesh.ops.subdivide_edges(bm,edges=e,cuts=1,use_grid_fill=True); bmesh.ops.triangulate(bm,faces=[f for f in bm.faces if len(f.verts)>4])
    bm.to_mesh(o.data); bm.free()
    for p in o.data.polygons: p.use_smooth=True
    for v in o.data.vertices: c=v.co.copy(); k=NZ.noise((c.x*9,c.y*9,c.z*2.2+seed)); v.co.x+=.006*k+.010*NZ.noise((seed,3,c.z*.9)); v.co.y+=.006*NZ.noise((c.x*9+4,c.y*9,c.z*2.2+seed))+.008*NZ.noise((seed,7,c.z*.8))
    creases(o,40); o.data.transform(M); return o
put(step=0); beam(H,.150,.125,Matrix.Translation((0,0,0)),1,0)
for i in range(30):
    a=2*pi*i/15+random.uniform(-.1,.1); r=(.155 if i<15 else .27)+random.uniform(-.02,.03); s=random.uniform(.10,.17); rock((r*cos(a),r*sin(a),s*.22 if i>=15 else s*.45),s,i+3,random.choice(('stone','limestone','stone')))
put(step=1); Z=2.02; beam(1.86,.135,.105,Matrix.Translation((-.93,-.108,Z))@Matrix.Rotation(pi/2,4,'Y'),5,1)
for s in(1,-1):                                                   # lashed crosswise with rope
    for k in range(6):
        u=(k-2.5)*.0125; e=Vector((s*.707,0,-.707)); d=Vector((.707,0,s*.707)); Q=[]
        for i in range(56):
            t=2*pi*i/56; c,q=cos(t),sin(t); y=-.058+.128*abs(q)**.45*(1 if q>0 else -1)*(1.0+.03*(s>0)); Q.append(Vector((0,y,Z))+d*(.118*abs(c)**.55*(1 if c>0 else -1))+e*u)
        rope(Q,.0062,40,'rope',closed=True,strands=3,seg=6)
put(step=2)                                                       # the title over his head
def board():
    o=box(.60,.022,.270,(0,-.076,2.395),.004,2,'oldwood'); return o
board(); lines=[('Hebrew','ישוע הנצרי מלך היהודים',.050),('Inter','IESVS NAZARENVS REX IVDAEORVM',.0335),('Inter','ΙΗΣΟΥΣ Ο ΝΑΖΩΡΑΙΟΣ Ο ΒΑΣΙΛΕΥΣ ΤΩΝ ΙΟΥΔΑΙΩΝ',.0245)]
for (f,t,s),z in zip(lines,(2.597,2.523,2.448)): print_(t,s,Matrix.Translation((0,-.0878,z))@Matrix.Rotation(pi/2,4,'X'),'cutink',f)
def nail(at,d,l=.02):
    o=lathe([(0,.006),(.006,.0052),(.0098,.002),(.0095,-.0005),(.0042,-.001),(.0038,-l),(0,-l*1.3)],10,mat='iron',n=0,sharp=30); o.data.transform(stand(at,d))
for x in(-.045,.045): nail((x,-.089,2.655),(0,-1,.12)); nail((x,-.089,2.405),(0,-1,.05))
save('cross')
