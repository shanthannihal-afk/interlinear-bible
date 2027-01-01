"""The two trumpets of hammered silver, Numbers 10:1-10. Their form follows the trumpets on the Arch of Titus (Rome, about AD 81) and on
coins of the second Jewish revolt: a straight narrow tube with a mouthpiece that opens into a bell. Josephus (Antiquities 3.291) calls
them a little less than a cubit long."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(10); L=.44
def trumpet(step):
    put(step=step,mat='silver',rise=False); t=.0011
    out=[(.0120,0),(.0128,.0012),(.0124,.0030),(.0098,.0085),(.0072,.0160),(.0064,.0240),(.0066,.0600),(.0072,.1500),(.0084,.2500),(.0108,.3200),(.0158,.3700),(.0245,.4050),(.0350,.4260),(.0430,L-.0045),(.0442,L-.0018),(.0436,L)]
    inn=[(r-t,z) for r,z in reversed(out[3:-1])]; cup=[(.0060,.0160),(.0092,.0060),(.0108,.0012),(.0120,0)]
    o=lathe([(r,z) for r,z in out]+[(.0420,L-.0006)]+inn+cup[1:],64,mat='silver',n=3,sharp=60); N=[]
    for v in o.data.vertices: a=math.atan2(v.co.y,v.co.x); k=.00022*sin(a*9+v.co.z*210)*sin(v.co.z*330+a*2); v.co.x+=cos(a)*k; v.co.y+=sin(a)*k          # the marks of the hammer
    P=[o]
    for z,r,w in((.030,.0068,.0016),(.0365,.0068,.0011),(.235,.0083,.0018),(.2425,.0084,.0011),(.2275,.0082,.0011),(.345,.0131,.0015)): P.append(tube([(r*cos(a),r*sin(a),z) for a in[2*pi*i/48 for i in range(48)]],w,8,'silver',closed=True))
    P.append(tube([(.0440*cos(a),.0440*sin(a),L-.0012) for a in[2*pi*i/72 for i in range(72)]],.0017,8,'silver',closed=True))
    for i in range(24): a=2*pi*i/24; q=lathe([(0,0),(.0016,0),(.0012,.0008),(0,.0011)],8,mat='silver',n=2); q.data.transform(stand((.0285*cos(a),.0285*sin(a),.4125),(cos(a),sin(a),-.9))); P.append(q)
    return join(P)
# a folded cloth of linen, for them to lie on
def sheet(u,v):
    x,y=(u-.5)*.66,(v-.5)*.42; e=min(u,1-u,v,1-v); return Vector((x+.006*sin(y*31+1),y+.005*sin(x*27),.0045+.0022*sin(x*23+y*9)+.0016*sin(y*37-x*13)+.010*max(0,1-e*30)**2*(.5+.5*sin(x*40+y*50))))
put(step=0,mat='linen',rise=True); cloth(sheet,70,46,.0028,'linen')
# one lies, the other leans across it
a=trumpet(0); M=Matrix.Translation((-.215,-.085,.052))@Matrix.Rotation(radians(90),4,'Y')@Matrix.Rotation(radians(0),4,'Z'); tilt=Matrix.Translation((-.215,-.085,.0185))@Matrix.Rotation(radians(5),4,'Z')@Matrix.Rotation(radians(90-4.0),4,'Y'); a.data.transform(tilt)
b=trumpet(1); b.data.transform(Matrix.Translation((.125,-.010,.0185))@Matrix.Rotation(radians(180-24),4,'Z')@Matrix.Rotation(radians(90-4.0),4,'Y'))
lo=min(v.co.z for v in a.data.vertices); print('LOW',lo,min(v.co.z for v in b.data.vertices))
save('trumpets')
