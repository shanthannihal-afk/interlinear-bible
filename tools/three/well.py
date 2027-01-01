"""Jacob's well, John 4:5-14: the well is deep, and one needs something to draw with. The well that is shown at Sychar has a mouth just wide enough for
a person, a short neck, and below it a round shaft about 2.3 m wide cut down through the rock. The ground is cut open here to show it; only its top is made."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(4); R=random.Random(4); HG=3.30; RM,RS,NECK=.27,1.15,1.20; BW,BD=3.5,1.95       # the ground stands HG above the floor of the app; the cut runs through y=0
def prof(z):                                                                        # the radius of the shaft at the height z
    d=HG-z
    if d<NECK: return RM+.015*sin(d*9)
    t=min(1,(d-NECK)/.55); return RM+(RS-RM)*sin(t*pi/2)**.75
# ---- 0: the ground and the shaft, cut open
put(step=0,mat='limestone',rise=False); N=72; M=70
def wall(u,v): z=HG*(1-v); a=pi*u; r=prof(z)*(1+.020*NZ.noise((cos(a)*3,sin(a)*3,z*2)))+.018*NZ.noise((a*4,z*5,3)); return Vector((r*cos(a),r*sin(a),z))
w_=cloth(wall,N,110,0,'limestone',4); w_['bake']='open'
for p in w_.data.polygons: p.flip()
def outline(x,z): return .030*NZ.noise((x*1.7,z*1.7,2))+.012*NZ.noise((x*6,z*6,8))
def face(u,v,s):                                                                    # the cut face on either side of the shaft
    z=HG*(1-v); r=abs(wall(0 if s>0 else 1,v).x); x=r+(BW/2+.05*NZ.noise((z*2,s,1))-r)*u; return Vector((s*x,-.0-outline(x*s,z)*min(1,u*8),z))
for s in(1,-1):
    o=cloth(lambda u,v:face(u,v,s),44,110,0,'limestone',3)
    for p in o.data.polygons:
        if p.normal.y>0: p.flip()
def back(u,v):                                                                      # the outside of the block, rough
    a=pi*u; z=HG*(1-v); c,s=cos(a),sin(a); k=((abs(c)/(BW/2))**5+(abs(s)/BD)**5)**-.2; k*=1+.02*NZ.noise((c*3,s*3,z*1.5)); x=face(1,v,1 if c>0 else -1) if s<1e-6 else None; return x if x else Vector((k*c,k*s,z))
o=cloth(back,90,60,0,'limestone',3)
put(mat='earth')                                                                    # the soil on top
def top(u,v):
    a=pi*u; c,s=cos(a),sin(a); k=((abs(c)/(BW/2))**5+(abs(s)/BD)**5)**-.2*(1+.02*NZ.noise((c*3,s*3,HG*1.5))); r0=.52; r=r0+(k-r0)*v; x,y=r*c,r*s; return Vector((x,y,HG+.045+.020*NZ.noise((x*2,y*2,3))+.006*NZ.noise((x*9,y*9,1))-.045*max(0,(v-.94)/.06)**2))
cloth(top,90,40,0,'earth',4)
for s in(1,-1):
    o=cloth(lambda u,v:Vector((s*(.52+(BW/2-.52)*u),-.004-outline(s*(.52+(BW/2-.52)*u),HG)*min(1,u*8)-.004*NZ.noise((u*20,v*3,s)),HG+.045*(1-v)+(.020*NZ.noise((s*(.52+(BW/2-.52)*u)*2,0,3)))*(1-v)-(.05+.03*NZ.noise((u*9,s,1)))*v)),50,8,0,'earth',4)
    for p in o.data.polygons:
        if p.normal.y>0: p.flip()
# the stone round the mouth, worn by ropes, halved by the cut like the ground
put(mat='waterstone')
st=lathe([(RM-.010,-.16),(RM-.014,.12),(RM-.002,.215),(RM+.030,.235),(.505,.230),(.530,.205),(.540,.0),(.535,-.16),(RM-.010,-.16)],120,(0,0,HG),'waterstone',n=4,sharp=50)
for v in st.data.vertices:
    p=v.co; a=math.atan2(p.y,p.x); z=p.z-HG; r=math.hypot(p.x,p.y)
    if z>.06 and r<RM+.06:
        for g in(.5,1.15,1.9,2.55): d=abs(a-g); v.co.x+=cos(a)*.022*math.exp(-(d/.055)**2); v.co.y+=sin(a)*.022*math.exp(-(d/.055)**2)
    v.co+=v.normal*(.006*NZ.noise(p/.12)+.002*NZ.noise(p/.03))
c=box(3,2,2,(0,-1.0,HG-1),0,1,'waterstone'); cut(st,c)
for q in st.data.polygons: q.use_smooth=abs(q.normal.y)<.98 or abs(q.center.y)>.002
bm=bmesh.new()                                                                      # the two cut ends of the stone
put(mat='limestone')
for i in range(9): x=R.choice((-1,1))*R.uniform(.75,1.6); rock((x,R.uniform(.25,1.5),HG+.05),R.uniform(.08,.26),i+4,'limestone',.25,.6,3)
straws(150,lambda q:((q.choice((-1,1))*q.uniform(.62,1.65),q.uniform(.1,1.7),HG+.10),(q.uniform(-.4,.4),q.uniform(-.4,.4),1)),(.09,.20),.0022,5,'grass')
# ---- 1: a bucket of skin on a rope, which the travellers did not have
put(step=1,mat='paleleather',rise=True); K=Vector((.02,.26,1.02))
def skin_(u,v):
    a=2*pi*u; z=.30*v; r=.030+.118*sin(min(1,v*1.25)*pi/2)**.7; r*=1+.045*NZ.noise((cos(a)*1.5,sin(a)*1.5,z*9))+.03*v*cos(3*a); return K+Vector((r*cos(a),r*sin(a),z+.012*v*cos(3*a)))
cloth(skin_,54,24,.006,'paleleather',1)
put(mat='timber'); 
for t in(0,pi/2): d=Vector((cos(t),sin(t),0)); tube([K+Vector((0,0,.272+.014*(t>0)))-d*.155,K+Vector((0,0,.272+.014*(t>0)))+d*.155],.0085,8,'timber')
put(mat='rope'); J=K+Vector((0,0,.50))
for t in range(4): d=Vector((cos(t*pi/2),sin(t*pi/2),0)); rope([K+Vector((0,0,.279))+d*.145,K+Vector((0,0,.38))+d*.085,J],.0050,8,'rope',seg=5)
GV=Vector(((RM-.005)*cos(1.15),(RM-.005)*sin(1.15),HG+.245)); rope(catmull([J,J+Vector((0,0,.5)),Vector((GV.x*.92,GV.y*.92,HG-.6)),Vector((GV.x*.97,GV.y*.97,HG+.05)),GV+Vector((.02,.04,.008)),Vector((.25,.47,HG+.245)),Vector((.30,.62,HG+.10)),Vector((.42,.80,HG+.065))],14),.0078,150,'rope',strands=3,seg=6)
CP=[]
for i in range(150): a=i/150*5.2*2*pi; r=.20-.012*(i/150)*5+.008*NZ.noise((i*.2,1,1)); CP.append(Vector((.58+r*cos(a),.95+r*sin(a),HG+.062+.0135*(i/150)*5.2)))
rope(CP,.0078,240,'rope',strands=3,seg=6)
# ---- 2: the jar of the woman
put(step=2,mat='pottery',rise=True); W=Vector((-.98,.52,HG+.045))
L=[lathe([(0,0),(.062,0),(.070,.006),(.074,.018),(.118,.090),(.158,.190),(.165,.270),(.140,.345),(.088,.392),(.056,.420),(.050,.448),(.056,.478),(.068,.492),(.067,.503),(.054,.496),(.044,.450),(.048,.418),(.080,.388),(.128,.340),(.150,.270),(0,.06)],80,mat='pottery',n=4,sharp=60)]
for s in(1,-1): L.append(tube(catmull([(s*.046,0,.462),(s*.098,0,.466),(s*.140,0,.420),(s*.137,0,.350)],9),.0120,10,'pottery',flat=.66))
for z,r in((.205,.1625),(.214,.1640),(.330,.1480)): L.append(tube([(r*cos(t),r*sin(t),z) for t in[2*pi*i/64 for i in range(64)]],.0020,5,'redpaint',closed=True,flat=1.6))
for o in L: o.data.transform(Matrix.Translation(W)@Matrix.Rotation(.5,4,'Z'))
save('well')
