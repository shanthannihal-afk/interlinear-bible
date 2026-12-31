# A ram's horn, blown at Jericho (Joshua 6:4-5), at the new moon and on the first day of the seventh month (Leviticus 23:24; 25:9). About 45 cm along its curve.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); put(step=0,mat='horn'); random.seed(1); n=420; seg=84
C=[]; p=Vector((0,0,0)); 
for i in range(n):
    t=i/(n-1); k=t*t*(3-2*t); a=radians(-14+176*(1-(1-t)**1.75)); tilt=.30*sin(t*2.4)-.05; d=Vector((-cos(a),.34*sin(t*3.0)-.05,sin(a)*(1)+tilt*.3)).normalized(); C.append(p.copy()); p=p+d*(.50/n)
F=frames(C,up=(0,1,0)); bm=bmesh.new(); L=bm.verts.layers.float_vector.new('grain'); V=[]
def R(t): return .0375*(1-t)**1.12+.0066+.0016*max(0,(t-.93)/.07)**1.4
ph=[0]
for i in range(1,n): t=i/(n-1); ph.append(ph[-1]+ (1/(n))*(20+26*t))
def ridge(t,i):
    g=ph[i]%1; amp=.0026*max(0,1-t/.72)**.8*min(1,t/.05+.25); return amp*(1-(2*abs(g-.5))**1.5)-amp*.4+.0006*max(0,1-t/.72)*sin(ph[i]*14)
def ringat(i,r0,inn=False):
    t=i/(n-1); (s,u)=F[i]; out=[]; tw=1.15*t
    for j in range(seg):
        a=2*pi*j/seg; keel=1+.13*(1-t)*(abs(cos((a+tw)*1.5))**3)-.10*(1-t)*abs(sin(a+tw)); r=r0*keel; v=bm.verts.new(C[i]+s*(r*cos(a+tw)*1.06)+u*(r*sin(a+tw)*.86)); v[L]=(a*.03,t*.5,.1); out.append(v)
    return out
for i in range(n): t=i/(n-1); V.append(ringat(i,R(t)+ridge(t,i)))
inner=[ringat(i,max(.0034,R(i/(n-1))-.0030-.0032*(1-i/(n-1)))) for i in range(n-1,-1,-6)]+[ringat(0,R(0)-.0062)]
V=[inner[-1]]+V+inner[:-1]+[inner[-1]] if False else V+inner
for a,b in zip(V,V[1:]):
    for j in range(seg): bm.faces.new((a[j],a[(j+1)%seg],b[(j+1)%seg],b[j]))
for j in range(seg): bm.faces.new((V[-1][j],V[-1][(j+1)%seg],V[0][(j+1)%seg],V[0][j]))
o=mesh('horn',bm,sharp=0); lo=min(v.co.z for v in o.data.vertices); c=[(min(v.co[k] for v in o.data.vertices)+max(v.co[k] for v in o.data.vertices))/2 for k in(0,1)]; o.data.transform(Matrix.Translation((-c[0],-c[1],-lo)))
save('shofar')
