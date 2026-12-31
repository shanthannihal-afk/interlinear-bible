# A manger, Luke 2:7, 12, 16: a feeding trough cut from one block of limestone, as they have been found in the land.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); W,D,H=1.02,.56,.46; put(step=0,mat='limestone'); n=160
def ring(w,d,z,r=.05): return path_round(w,d,z,r,n)
rows=[ring(W-.03,D-.03,0),ring(W,D,.012)]+[ring(W-.0*i,D,.012+(H-.030)*i/12) for i in range(1,13)]+[ring(W-.012,D-.012,H-.006),ring(W-.035,D-.035,H),ring(W-.13,D-.13,H,.045),ring(W-.155,D-.155,H-.008,.045),ring(W-.168,D-.168,H-.03,.05)]+[ring(W-.17-.05*t,D-.17-.05*t,H-.03-.20*t,.06) for t in(.25,.5,.75,.9)]+[ring(W-.26,D-.26,H-.243,.05),ring(W-.40,D-.32,H-.25,.04)]
o=loft(rows,sharp=0); 
for v in o.data.vertices: p=v.co.copy(); k=NZ.noise_vector(p/.11)*.0060+NZ.noise_vector(p/.035)*.0032+NZ.noise_vector(p/.012)*.0010; v.co+=k*(1 if p.z>.004 else .3)
o['bake']='open'
put(step=1); zf=H-.25
def inside(R):
    x=R.uniform(-.38,.38); y=R.uniform(-.155,.155); h=.155*(1-(x/.42)**4)*(1-(y/.19)**4); return (x,y,zf+.012+h*R.random()**.45),(R.uniform(-1,1),R.uniform(-.8,.8),R.uniform(-.18,.25))
def over(R):
    s=R.choice((-1,1)); return (R.uniform(-.36,.36),s*R.uniform(.17,.24),H-.012+R.uniform(0,.03)),(R.uniform(-.6,.6),s,R.uniform(-.7,.1))
def ground(R):
    a=R.uniform(0,6.28); r=R.uniform(1.0,1.25); return (r*.60*cos(a),r*.40*sin(a),.004+R.uniform(0,.006)),(R.uniform(-1,1),R.uniform(-1,1),0)
bm=bmesh.new(); N=24; V=[[bm.verts.new((-.395+.79*i/N,-.165+.33*j/N,zf+.02+.105*(1-(2*i/N-1)**4)*(1-(2*j/N-1)**4)+.012*NZ.noise((i*.4,j*.4,3)))) for j in range(N+1)] for i in range(N+1)]
for a,b in zip(V,V[1:]):
    for j in range(N): bm.faces.new((a[j],b[j],b[j+1],a[j+1]))
o=mesh('bed',bm,'straw',sharp=0); o['bake']='open'
for f,k,s in((inside,1500,1),(over,120,2),(ground,150,3)): o=straws(k,f,(.09,.26),.0015,s); o['bake']='open'
put(step=2,mat='linen')                                          # bands of cloth, as a newborn child was wrapped in
def band(P,w,seed=0,mat='linen'):
    P=[Vector(p) for p in catmull(P,14)]; F=frames(P,up=(0,0,1)); bm=bmesh.new(); L=bm.verts.layers.float_vector.new('grain'); R=[]; run=0
    for i,(p,(s,u)) in enumerate(zip(P,F)):
        run+=(p-P[i-1]).length if i else 0; q=[]
        for j in range(9):
            a=-1+j/4; f=.0050*sin(run*48+a*2+seed)*abs(a)+.0085*NZ.noise((run*12,a*1.7,seed))+.0030*sin(a*5+seed+run*9); v=bm.verts.new(p+s*(a*w/2)+u*(f-.004*a*a)); v[L]=(a*w/2+.3,run,0); q.append(v)
        R.append(q)
    for a,b in zip(R,R[1:]):
        for j in range(8): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
    o=mesh('band',bm,mat,sharp=0); apply(o,'SOLIDIFY',thickness=.0024); o['bake']='open'; return o
z=zf+.165
for k in range(6):                                               # folded over and over
    a=(-1)**k; band([(-.150*a,-.05+.004*k,z+k*.0085),(-.05*a,-.05+.004*k,z+.004+k*.0085),(.08*a,-.045,z+.004+k*.0085),(.165*a,-.045,z+k*.0085+.002)],.125,k)
band([(.13,-.04,z+.052),(.20,-.05,z+.040),(.27,-.10,z+.01),(.315,-.150,z-.012),(.33,-.215,H+.014),(.335,-.262,H+.008),(.338,-.292,H-.045),(.326,-.300,H-.11),(.342,-.297,H-.165),(.330,-.304,H-.215),(.352,-.300,H-.262)],.072,9)
band([(-.12,-.03,z+.054),(-.19,.02,z+.042),(-.25,.05,z+.006),(-.31,.02,z-.004),(-.345,-.04,z-.012)],.085,11); save('manger')
