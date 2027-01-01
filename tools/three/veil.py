"""The veil of the Tabernacle, Exodus 26:31-33 and 36:35-36: blue, purple and scarlet yarn and fine linen, with cherubim worked into it, hung with gold hooks
on four posts of acacia wood overlaid with gold, on four silver bases; ten cubits wide and ten high, as the Tabernacle was."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(26); C=CUBIT; W=H=10*C; ZT=H-.17
# ---- 0: four posts overlaid with gold, on four bases of silver
put(step=0,mat='gold',rise=True); X=[(-.5+(i+.5)/4)*(W-.2) for i in range(4)]; r=.085
P=[lathe([(0,.12),(r*1.20,.12),(r*1.22,.15),(r*1.05,.18),(r*1.02,.22),(r*.95,H*.5),(r*.92,H-.34),(r*1.06,H-.33),(r*1.06,H-.30),(r*.92,H-.29)],40,mat='gold',n=3,sharp=40),lathe([(0,H-.29),(r*.92,H-.29),(r*1.0,H-.25),(r*1.30,H-.20),(r*1.52,H-.16),(r*1.52,H-.135),(r*1.1,H-.12),(0,H-.115)],40,mat='gold',n=4,sharp=40)]
for o in P: again(o,[Matrix.Translation((x,.14,0)) for x in X])
again(join([box(.34,.34,.07,(0,0,0),.012,3,'silver'),box(.28,.28,.055,(0,0,.07),.014,3,'silver')]),[Matrix.Translation((x,.14,0)) for x in X])
# ---- 1: the veil, hung on gold hooks
put(step=1,mat='gold',rise=False)
hk=tube(catmull([(0,.075,-.012),(0,.045,.004),(0,.012,.006),(0,-.018,-.004),(0,-.030,-.030),(0,-.016,-.052),(0,.004,-.046)],7),.0075,10,'gold'); again(hk,[Matrix.Translation((x,.03,ZT+.055)) for x in X]); again(lathe([(0,.020),(.018,.018),(.026,.006),(.026,0)],20,mat='gold',n=3),[Matrix.Translation((x,.065,ZT+.045))@Matrix.Rotation(pi/2,4,'X') for x in X])
def sagx(x): d=min(abs(x-a) for a in X); return .075*min(1,(d/.56))**1.6
def F(u,v,more=0):
    x=(u-.5)*(W-.02); top=ZT-sagx(x)*(1 if abs(x)<abs(X[0]) else .6); z=top-(top-.03)*v; w=.35+.65*v**.7; f=.045*sin(u*W*6.3+.5*sin(v*2.2))+.018*sin(u*W*13+1.3+.8*v)+.012*NZ.noise((x*2,z*.9,3)); return Vector((x,-.02+f*w-more,z))
cl=cloth(lambda u,v:F(u,v),260,90,.007,'yarn'); grain(cl,lambda c:(c.x,c.z,c.y*.2))
for a,b,m in((0,.022,'bluewool'),(.022,.040,'purple'),(.040,.056,'redwool'),(.950,.966,'redwool'),(.966,.982,'purple'),(.982,1.0,'bluewool')): cloth(lambda u,v,a=a,b=b:F(u,a+(b-a)*v,.0055),260,2,.004,m,W)          # its borders
for s in(0,1):
    for k,m in enumerate(('bluewool','purple','redwool')): cloth(lambda u,v,k=k:F((k*.016+.016*u) if s==0 else 1-(k*.016+.016*u),.056+.894*v,.0055),3,80,.004,m,.3)
for x in X: rope([F(x/(W-.02)+.5+t*.006,0,-.012)+Vector((0,-.018*0,.022*(1-t*t))) for t in(-1,-.6,0,.6,1)],.007,6,'bluewool',seg=6)
# ---- 2: cherubim, skilfully worked into it
put(step=2,mat='goldcloth',rise=False); ch=relief(1.62,.20,'goldcloth',9000); lo=min(v.co.z for v in ch.data.vertices); hi=max(v.co.z for v in ch.data.vertices); wd=max(abs(v.co.x) for v in ch.data.vertices); k=min(1,.66/wd)
def worked(cx,cz):
    o=ch.copy(); o.data=ch.data.copy(); link(o,'goldcloth')
    for v in o.data.vertices:
        x=cx+v.co.x*k; z=cz+(v.co.z-lo)*k; top=ZT-sagx(x); q=F(x/(W-.02)+.5,max(0,min(1,(top-z)/(top-.03)))); v.co=Vector((x,q.y-.006+v.co.y*1.25*k,z))
    return o
for j in(0,1):
    for i in range(3): worked((i-1)*1.38,.36+1.98*j)
bpy.data.objects.remove(ch); save('veil')
