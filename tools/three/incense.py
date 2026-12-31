# The altar of incense, Exodus 30:1-10: 1 x 1 x 2 cubits, acacia wood overlaid with pure gold.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); W=CUBIT; H=2*CUBIT; HN=.075; HW=.060; Z=H-HN; F=.050; random.seed(5)
def altar(g):
    box(W+2*g,W+2*g,.030+g,(0,0,Z-.030),.002) if g else [box(W/4-.001,W,.030,((i-1.5)*W/4,0,Z-.030),.0015) for i in range(4)]
    for s in(-1,1):
        n=5
        for i in range(n):
            if g: break
            h=(Z-.030-F)/n; box(W-.002,.026,h-.001,(0,s*(W/2-.013),F+i*h),.0015); box(.026,W-.054,h-.001,(s*(W/2-.013),0,F+i*h),.0015)
    if g: tray(W+2*g,W+2*g,F,Z-.030)
    for x in(-1,1):
        for y in(-1,1): horn((x*(W/2-HW/2),y*(W/2-HW/2),Z-.001),x,y,HW+2*g if g else HW-.008,HN+g if g else HN-.010,.18)
put(step=0,mat='wood',alone=True); altar(0)
put(step=1,mat='gold',alone=False); altar(.0022)
m=[(0,.0),(.020,0),(.024,.003),(.024,.012),(.020,.016),(.016,.017),(.0145,.021),(.011,.027),(.005,.031),(.002,.034),(0,.036)]; moulding(F,m,W+.004,W+.004)
for x in(-1,1):
    for y in(-1,1): lathe([(0,0),(.022,.001),(.031,.010),(.033,.021),(.027,.034),(.021,.040),(.024,.046),(.027,.051),(0,.051)],40,(x*(W/2-.024),y*(W/2-.024),0))
hp=Z-.030-.045-F-.040; zc=F+.040+hp/2
for i in range(4): panel(W-.010,hp,Matrix.Rotation(i*pi/2,4,'Z')@Matrix.Translation((0,-W/2-.0022,zc))@Matrix.Rotation(pi/2,4,'X'),.030,.009,.0085)
put(step=2); zer(W+.004,W+.004,Z+.002,.80); 
for off in(.010,): tube(path_round(W-.150,W-.150,Z+.0006,.004,120),.0022,6,closed=True)
put(step=3)                 # two rings below the moulding on opposite sides, and the poles
for y in(-1,1):
    for x in(-1,1): c=ring((x*(W/2-.050),y*(W/2+.0022),Z-.088),(0,y,0),.026,.006)
    pole((0,c.y,c.z),1.30,k=.88)
put(step=4)                 # coals and incense
lathe([(0,0),(.052,0),(.054,.004),(.062,.010),(.090,.024),(.108,.034),(.110,.037),(.106,.038),(.086,.027),(.060,.016),(0,.013)],72,(0,0,Z),n=3)
for i in range(70):
    a,r=random.uniform(0,2*pi),.084*random.random()**.5; bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=1,radius=1); hot=random.random()<.30; q=mesh('coal',bm,'ember' if hot else 'charcoal',smooth=False); q.data.transform(Matrix.Translation((r*cos(a),r*sin(a),Z+.021+.022*(1-(r/.09)**2)+random.uniform(-.004,.006)))@Matrix.Rotation(random.uniform(0,6),4,(random.random(),random.random(),1))@Matrix.Diagonal((random.uniform(.007,.013),random.uniform(.006,.010),random.uniform(.005,.009),1)))
L=[]
for i in range(46):
    a,r=random.uniform(0,2*pi),.040*random.random()**.5; bm=bmesh.new(); bmesh.ops.create_icosphere(bm,subdivisions=1,radius=random.uniform(.003,.0052)); q=mesh('g',bm,'incense',sharp=0); q.data.transform(Matrix.Translation((r*cos(a),r*sin(a),Z+.052+.010*(1-(r/.04)**2)))); L.append(q)
join(L); save('incense')
