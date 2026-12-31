# The high priest's breastpiece, Exodus 28:15-30 and 39:8-21: a span square, folded double, with twelve stones; the onyx stones of the shoulders, 28:9-14.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); S=SPAN; TH=.010; random.seed(2)
STONES=[('carnelian','ראובן'),('peridot','שמעון'),('emerald','לוי'),('turquoise','יהודה'),('lapis','דן'),('crystal','נפתלי'),('amber','גד'),('agate','אשר'),('amethyst','יששכר'),('beryl','זבולן'),('onyxdark','יוסף'),('jasper','בנימן')]
def dome(a,b,h,p=2.6): return lambda x,y:h*max(0,1-min(1,(abs(x/a)**2.2+abs(y/b)**2.2))**(p/2))**(1/p)
def stone(a,b,h,mat,at,name=None,size=.0085,light=False):
    f=dome(a,b,h); bm=bmesh.new(); n,m=64,16; V=[]
    for i in range(1,m+1):
        t=(i/m)**.6; V.append([bm.verts.new((*(p:=(a*t*abs(cos(q))**(2/2.2)*(1 if cos(q)>=0 else -1),b*t*abs(sin(q))**(2/2.2)*(1 if sin(q)>=0 else -1))),f(*p))) for q in[2*pi*(j+.5)/n for j in range(n)]])
    c=bm.verts.new((0,0,h))
    for j in range(n): bm.faces.new((c,V[0][j],V[0][(j+1)%n]))
    for r,s in zip(V,V[1:]):
        for j in range(n): bm.faces.new((r[j],s[j],s[(j+1)%n],r[(j+1)%n]))
    lo=[bm.verts.new((v.co.x,v.co.y,-.002)) for v in V[-1]]
    for j in range(n): bm.faces.new((V[-1][j],lo[j],lo[(j+1)%n],V[-1][(j+1)%n]))
    L=[mesh('stone',bm,mat,sharp=50)]
    if name: L.append(write(name,size,lambda x,y:Vector((x,y,f(x,y)+.00022)),a*1.55,'chalk' if light else 'cutink',.13))
    for o in L: o.data.transform(Matrix.Translation(at))
    return L
def setting(a,b,at):
    """Gold filigree round a stone."""
    oval=lambda k,z,n=72:[Vector((at[0]+(a+k)*abs(cos(q))**(2/2.2)*(1 if cos(q)>=0 else -1),at[1]+(b+k)*abs(sin(q))**(2/2.2)*(1 if sin(q)>=0 else -1),at[2]+z)) for q in[2*pi*(j+.5)/n for j in range(n)]]
    bm=bmesh.new(); R=[[bm.verts.new(p) for p in oval(k,z)] for k,z in((.0022,-.0015),(.0022,.0018),(.0012,.0026),(.0003,.0026),(.0002,.0))]
    for r,s in zip(R,R[1:]):
        for j in range(72): bm.faces.new((r[j],r[(j+1)%72],s[(j+1)%72],s[j]))
    mesh('bezel',bm,'gold',sharp=40); rope(oval(.0036,-.0002,180),.0015,34,'gold',closed=True,seg=6)
    for sx in(1,-1):                    # a curl of wire and a grain in each corner
        for sy in(1,-1):
            c=Vector((at[0]+sx*(a+.0004),at[1]+sy*(b+.0002),at[2]-.0004)); P=[c+Vector((sx*cos(t)*r,sy*sin(t)*r,0)) for t,r in[(-2.2+i*.42,.0042*(1-i/22)) for i in range(17)]]; tube(P,.00055,6,'gold'); o=lathe([(0,.0011),(.0008,.0008),(.0011,0),(.0008,-.0008),(0,-.0011)],10,P[-1],'gold',n=0)
put(step=0,mat='fineyarn',rise=False)       # the cloth: gold, blue, purple and scarlet yarn and fine linen, folded double
o=box(S,S,TH*.46,(0,0,0),.0016,3,'fineyarn'); grain(o,lambda c:(c.x,c.y+S,c.z)); o=box(S,S,TH*.46,(0,0,TH*.5),.0016,3,'fineyarn'); grain(o,lambda c:(c.x,c.y+S,c.z))
P=path_round(S-.004,S-.004,TH*.98,.004,420); rope(P,.0021,110,'gold',closed=True,seg=6); tube(path_round(S-.013,S-.013,TH*.985,.003,200),.0007,6,'gold',closed=True)
A,B_=.0215,.0172; X=[(1-i)*.0665 for i in range(3)]; Y=[.0735-j*.049 for j in range(4)]
for j in range(4):
    put(step=1+j)
    for i in range(3):
        m,nm=STONES[j*3+i]; at=(X[i],Y[j],TH+.0022); stone(A,B_,.0088,m,at,nm,.0088,m in('onyxdark','amethyst','carnelian','emerald')); setting(A,B_,at)
put(step=5)                             # four rings; two braided chains above, two blue cords below
def loop(at,r=.0062,t=.0011,ax=(0,0,1),mat='gold'):
    n=Vector(ax).normalized(); u=n.orthogonal().normalized(); v=n.cross(u); return tube([Vector(at)+u*r*cos(2*pi*i/28)+v*r*sin(2*pi*i/28) for i in range(28)],t,8,mat,closed=True,up=n)
E=S/2
for s in(1,-1): loop((s*(E-.004),E+.004,TH*.6),ax=(0,.35,1)); loop((s*(E+.004),-E+.010,TH*.6),ax=(.35,0,1)); lathe([(0,0),(.0036,0),(.0030,.0018),(0,.0024)],14,(s*(E-.004),E-.002,TH),'gold',n=2); lathe([(0,0),(.0036,0),(.0030,.0018),(0,.0024)],14,(s*(E-.002),-E+.010,TH),'gold',n=2)
ON=(.128,.236)
for s in(1,-1):
    P=catmull([(s*(E-.004),E+.009,.0045),(s*(E-.002),E+.030,.0035),(s*(E+.016),E+.052,.0035),(s*(E+.004),E+.076,.0035),(s*(ON[0]-.006),ON[1]-.038,.0040),(s*ON[0],ON[1]-.0275,.0055)],22); rope(P,.0026,30,'gold',strands=3,seg=6)
    P=catmull([(s*(E+.009),-E+.010,.0040),(s*(E+.030),-E+.004,.0028),(s*(E+.046),-E+.026,.0028),(s*(E+.044),-E+.060,.0028),(s*(E+.058),-E+.090,.0028)],18); rope(P,.0022,26,'bluewool',strands=2,seg=6)
put(step=6)                             # the two onyx stones of the shoulders, six names on each
for s,names in((1,('ראובן','שמעון','לוי','יהודה','דן','נפתלי')),(-1,('גד','אשר','יששכר','זבולן','יוסף','בנימן'))):
    a,b,h=.030,.0225,.0105; at=(s*ON[0],ON[1],.0042); stone(a,b,h,'onyxdark',at); f=dome(a,b,h)
    for i,nm in enumerate(names):
        cx=.0105 if i<3 else -.0105; cy=.0105-(i%3)*.0105; o=write(nm,.0058,lambda x,y:Vector((x+cx,y+cy,f(x+cx,y+cy)+.00022)),.0175,'chalk',.13); o.data.transform(Matrix.Translation(at))
    setting(a,b,at); lathe([(0,0),(a+.004,0),(a+.005,.0008),(a+.004,.0016),(0,.0016)],72,(at[0],at[1],.0012),'gold',n=0,size=(1,(b+.004)/(a+.004),1)); loop((s*ON[0],ON[1]-.0275,.0055),.0045,.0011,(1,0,.3))
save('breastpiece')
