"""Honest scales and weights, Leviticus 19:36, Deuteronomy 25:13-15, Proverbs 11:1 and 16:11: a balance with two pans of bronze, the stones of the bag,
and silver to be weighed. The domed stones with the sign of the shekel and the words pim and beqa follow weights found in Judah (8th-7th century BC)."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(25); R=random.Random(25); ZB=.400; HB=.215; RP=.072; ZP=.125
# ---- 0: the balance on its stand
put(step=0,mat='timber',rise=True)
o=box(.34,.15,.026,(0,.030,0),.007,3,'timber'); tube([(0,.055,.02),(0,.055,.20),(0,.055,.44)],lambda k:.0125-.002*k,16,'timber',grainy=True); bar([Vector((0,.066,.438)),Vector((0,-.012,.438))],.020,.018,'timber',up=(1,0,0)); lathe([(0,0),(.021,0),(.022,.010),(.016,.020)],20,(0,.055,.026),'timber',n=2)
put(mat='bronze'); tube([(0,-.004,.430),(.006,-.004,.424),(.006,-.004,.418),(0,-.004,.412),(-.006,-.004,.418),(-.006,-.004,.424)],.0016,6,'bronze',closed=True)
tube([(0,-.004,.414),(0,-.004,ZB+.004)],.0024,8,'bronze')
beam=[Vector((-HB+2*HB*i/24,-.004,ZB+.006*(1-(i/12-1)**2))) for i in range(25)]; tube(beam,lambda k:.0036+.0030*(1-abs(2*k-1)**1.2),12,'bronze'); lathe([(0,-.010),(.0095,-.006),(.0105,0),(.0095,.006),(0,.010)],20,(0,-.004,ZB+.006),'bronze',n=3)
bar([Vector((0,-.011,ZB+.010)),Vector((0,-.011,ZB+.040))],.0022,.0045,'bronze',up=(1,0,0))
for s in(1,-1):
    x=s*HB; tube([(x+.0055*cos(t),-.004,ZB-.004+.0055*sin(t)) for t in[2*pi*i/18 for i in range(18)]],.0015,6,'bronze',closed=True); c=Vector((x,-.004,ZB-.010))
    p=lathe([(0,0),(.030,.0012),(.055,.0070),(.068,.0165),(RP,.0235),(RP+.0014,.0250),(RP-.0004,.0258),(RP-.0026,.0240),(.0665,.0175),(.054,.0085),(.029,.0026),(0,.0014)],64,(x,-.004,ZP),'bronze',n=4,sharp=60)
    for k in range(3):
        a=2*pi*k/3+(.5 if s>0 else .5); e=Vector((x+(RP-.001)*cos(a),-.004+(RP-.001)*sin(a),ZP+.0235)); rope([c.lerp(e,i/10)+Vector((0,0,-.002*sin(pi*i/10))) for i in range(11)],.0013,24,'rope',strands=2,seg=5); tube([e+Vector((.0035*cos(t)*cos(a),.0035*cos(t)*sin(a),.0035*sin(t))) for t in[2*pi*i/10 for i in range(10)]],.0010,5,'bronze',closed=True)
    lathe([(0,-.004),(.0030,-.002),(.0032,.002),(0,.004)],10,c,'rope',n=2)
# ---- 1: the stones
put(step=1,mat='limestone',rise=True)
def dome(r,h,at,text=None,sign=True):
    """A stone with a flat foot and a domed top; the signs are cut into the dome."""
    o=lathe([(0,0),(r*.80,0),(r*.90,h*.05),(r,h*.34),(r*.97,h*.55),(r*.80,h*.80),(r*.45,h*.96),(0,h)],56,(0,0,0),'limestone',n=5,sharp=0); rough(o,.0006,.012,R.random()*9); L=[o]
    def up(x,y):
        q=min(.98,Vector((x,y)).length/r); Z=[(0,h),(.45,h*.96),(.80,h*.80),(.97,h*.55)]
        for (a,b),(c,d) in zip(Z,Z[1:]):
            if q<=c: t=(q-a)/(c-a); z=b+(d-b)*(t*t*(3-2*t)*.5+t*.5); break
        else: z=h*.55
        return Vector((x,y,z+.0007))
    if sign: L.append(ribbon([(r*(-.02+.20*cos(t)*(1 if t<4.4 else 1.15)),r*(.18+.22*sin(t))) for t in[-.75+i*.42 for i in range(13)]]+[(r*.26,-r*.20)],r*.060,up,'cutink')); L.append(ribbon([(-r*.20,r*.34),(-r*.02,r*.14),(r*.20,-r*.14)],r*.055,up,'cutink'))   # the sign of the shekel, a loop
    if text: L.append(write(text,r*.58,lambda x,y:up(x,y-(0 if not sign else r*.5)),r*1.15,'cutink',.15))
    for q in L: q.data.transform(Matrix.Translation(at)@Matrix.Rotation(R.uniform(-.25,.25),4,'Z'))
    return L
Zs=ZP+.0026; dome(.0235,.034,(-HB-.014,-.012,Zs)); dome(.0165,.025,(-HB+.031,.004,Zs+.0015))
for x,y,r,h,t,s in((-.100,-.120,.0300,.043,None,True),(-.035,-.132,.0235,.034,None,True),(.020,-.118,.0190,.028,'פים',False),(.066,-.134,.0160,.024,'בקע',False),(.103,-.122,.0125,.019,None,False)): dome(r,h,(x,y,0),t,s)
# the bag in which the stones were kept
def bag(at,k,mat):
    o=lathe([(0,0),(.050,.002),(.066,.018),(.068,.040),(.058,.064),(.036,.082),(.021,.090),(.020,.096),(.032,.110),(.042,.122),(.040,.1225),(.029,.111),(.012,.098),(0,.096)],60,mat=mat,n=5,sharp=0)
    for v in o.data.vertices: a=math.atan2(v.co.y,v.co.x); z=v.co.z/.122; f=(.10*max(0,z-.55)/.45+.02)*sin(a*9+2*sin(a*2)); b=.05*max(0,sin(a*4+z*5))*(1 if .05<z<.6 else 0); v.co.x*=1+f+b; v.co.y*=1+f+b
    L=[o,rope([(.0215*cos(t),.0215*sin(t),.0925+.0017*t/(2*pi)) for t in[2*pi*i/16 for i in range(49)]],.0021,14,'rope',seg=5),tube(catmull([(.021,0,.093),(.034,-.012,.084),(.050,-.026,.062),(.070,-.034,.034),(.084,-.046,.004)],6),.0018,6,'rope')]
    for q in L: q.data.transform(Matrix.Translation(at)@Matrix.Rotation(-.6,4,'Z')@Matrix.Scale(k,4))
bag((-.205,-.150,0),1.0,'leather')
# ---- 2: the silver in the other pan
put(step=2,mat='silver',rise=False); c=Vector((HB,-.004,ZP))
for i,(x,y,z,t) in enumerate(((-.020,-.012,.0035,.3),(.014,-.022,.0035,1.5),(.020,.012,.0040,2.4),(-.012,.022,.0038,.9),(.002,-.002,.0105,2.0))): o=box(.036,.011,.0065,(0,0,0),.002,2,'silver'); rough(o,.0008,.010,i); o.data.transform(Matrix.Translation(c+Vector((x,y,z)))@Matrix.Rotation(t,4,'Z')@Matrix.Rotation(.10,4,'X'))
for i in range(7): a=i*2.4; rock(c+Vector((.034*cos(a),.034*sin(a),.0075)),R.uniform(.007,.011),i+3,'silver',.2,.6,2)
for i,(x,y) in enumerate(((-.004,.006),(.026,-.006))): q=.0095; tube([c+Vector((x+q*cos(t),y+q*sin(t),.0150+.003*sin(t))) for t in[4.9*k/16 for k in range(17)]],.0019,7,'silver')
save('scales')
