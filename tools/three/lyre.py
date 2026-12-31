# The lyre (kinnor) that David played, 1 Samuel 16:23; Psalm 137:2. Its shape follows lyres on an ivory from Megiddo and on Jewish coins.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); D=.062; put(step=0,mat='cedar'); z0=.012
def outline(k=0):       # the sound box: straight above, round below
    P=[(-.165,.235),(-.176,.165),(-.158,.082),(-.105,.022),(0,.002),(.105,.022),(.158,.082),(.176,.165),(.165,.235)]; c=catmull([(x,z,0) for x,z in P],12); return [(p.x*(1-k),(p.y-.13)*(1-k)+.13) for p in c]
O=outline(); n=len(O)
def plate(y,k,mat,th,rise=0):
    bm=bmesh.new(); Q=outline(k); G=bm.verts.layers.float_vector.new('grain'); rows=[]
    for lay in(0,1):
        yy=y+th*lay; rows.append([[bm.verts.new((x*u,yy-(rise*(1-u*u) if lay==0 else 0),z0+z)) for u in[i/14 for i in range(-14,15)]] for x,z in[(q[0],q[1]) for q in Q[:n//2+1]]])
        for r in rows[-1]:
            for v in r: v[G]=(v.co.x+.4,v.co.z,yy)
    for lay in(0,1):
        for a,b in zip(rows[lay],rows[lay][1:]):
            for j in range(28): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
    for a,b in zip(rows[0],rows[1]):
        for j in(0,28): pass
    A,B=rows
    for i in range(len(A)-1):
        for j in(0,28): bm.faces.new((A[i][j],A[i+1][j],B[i+1][j],B[i][j]))
    for j in range(28): bm.faces.new((A[0][j],A[0][j+1],B[0][j+1],B[0][j])); 
    bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=1e-5); return mesh('plate',bm,mat,sharp=40)
plate(-D/2-.004,0,'wood',.004,.004); plate(D/2,0,'cedar',.004)
bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); C=O+[(O[0][0]*(1-2*i/20),O[0][1]) for i in range(1,20)]; m=len(C); R=[]
for y in(-D/2-.0005,D/2+.0005):
    for k,(x,z) in enumerate(C): v=bm.verts.new((x,y,z0+z)); v[G]=(y+.1,k*.012,.2); R.append(v)
for i in range(m): bm.faces.new((R[i],R[(i+1)%m],R[m+(i+1)%m],R[m+i]))
mesh('side',bm,'cedar',sharp=40)
for y in(-D/2-.004,D/2+.004): tube([(x,y,z0+z) for x,z in C],.0034,8,'cedar',closed=True,up=(0,1,0))
for i in range(12):                                              # a rosette of small holes, and inlay
    a=2*pi*i/12; o=lathe([(0,0),(.0042,0),(.0042,.0004),(0,.0004)],16,mat='cutink',n=0); o.data.transform(Matrix.Translation((.030*cos(a),-D/2-.0072,z0+.165+.030*sin(a)))@Matrix.Rotation(pi/2,4,'X'))
o=lathe([(0,0),(.013,0),(.013,.0004),(0,.0004)],32,mat='cutink',n=0); o.data.transform(Matrix.Translation((0,-D/2-.0078,z0+.165))@Matrix.Rotation(pi/2,4,'X'))
for r in(.018,.041): tube([(r*cos(2*pi*i/64),-D/2-.0075,z0+.165+r*sin(2*pi*i/64)) for i in range(64)],.0011,6,'chalk',closed=True,up=(0,1,0))
put(step=1)                                                     # the two arms, curved like horns
for s in(1,-1):
    P=catmull([(s*.148,0,z0+.215),(s*.156,0,z0+.27),(s*.186,0,z0+.36),(s*.204,0,z0+.45),(s*.190,0,z0+.54),(s*.176,0,z0+.605),(s*.190,0,z0+.655),(s*.214,0,z0+.672)],14); tube(P,lambda t:.0185-.0065*t+.0025*math.exp(-((t-.02)/.05)**2),26,'cedar',flat=.8,grainy=True,up=(0,1,0)); e=P[-1]; o=lathe([(0,-.011),(.0085,-.008),(.0125,0),(.0085,.008),(0,.011)],24,e,'chalk',n=4)
    for t in(.06,.10): 
        i=int(t*len(P)); p,d=P[i],(P[i+1]-P[i-1]).normalized(); tubeR=.0195; o=lathe([(tubeR-.001,-.002),(tubeR+.0016,-.0014),(tubeR+.0016,.0014),(tubeR-.001,.002)],36,mat='chalk',n=0,size=(1,.82,1)); o.data.transform(stand(p,d))
put(step=2)                                                     # the crossbar with ten pegs of rolled hide
Y=z0+.592; tube([(-.232+.464*i/20,-.004,Y+.004*sin(pi*i/20)) for i in range(21)],lambda t:.0135-.0025*abs(2*t-1)**3,24,'cedar',grainy=True)
for s in(1,-1): o=lathe([(0,0),(.0145,0),(.016,.004),(.012,.010),(.006,.016),(0,.018)],24,mat='chalk',n=3); o.data.transform(Matrix.Translation((s*.230,-.004,Y))@Matrix.Rotation(s*pi/2,4,'Y'))
X=[(i-4.5)*.0262 for i in range(10)]; B=[(i-4.5)*.0142 for i in range(10)]
for x in X: rope([Vector((x+(k-30)*.00022,-.004+.0165*cos(k*.63),Y+.004+.0165*sin(k*.63))) for k in range(61)],.0030,14,'leather',seg=6)
put(step=3)                                                     # the tailpiece, the bridge and ten strings of gut
box(.165,.010,.016,(0,-D/2-.011,z0+.044),.003,3,'cedar'); o=box(.176,.012,.009,(0,-D/2-.0125,z0+.098),.002,3,'chalk')
for x,b in zip(X,B): tube([(b,-D/2-.017,z0+.052),(b,-D/2-.0205,z0+.1035),(b+(x-b)*.02,-D/2-.0205,z0+.1100),(x,-.0195,Y-.004),(x,-.0215,Y+.006)],.00085,6,'gut'); o=lathe([(0,-.003),(.0025,-.002),(.003,0),(.0025,.002),(0,.003)],10,(b,-D/2-.017,z0+.051),'gut',n=0)
o=lathe([(0,0),(.05,0),(.05,.012),(0,.012)],8,mat='cedar',n=0) if False else None
save('lyre')
