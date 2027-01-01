"""The potter at work on the stones, Jeremiah 18:1-6 and Romans 9:21. The Hebrew says: on the two stones, the lower one with a hollow and the upper one
with a point that turns in it, as pairs of basalt wheel stones found in the land; on the upper one lies a round board to work on."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(18); R=random.Random(18)
def hand(o,at,k=.0007):
    for v in o.data.vertices: p=v.co-Vector(at); a=math.atan2(p.y,p.x); q=k*sin(p.z*360)+k*1.3*NZ.noise(p/.05); v.co.x+=cos(a)*q; v.co.y+=sin(a)*q
    return o
def worn(o,a=.0025):
    for v in o.data.vertices: v.co+=v.normal*(a*NZ.noise(v.co/.05)+a*.6*NZ.noise(v.co/.018))
    return o
# ---- 0: the two stones and the board
put(step=0,mat='darkstone',rise=True)
worn(lathe([(0,0),(.190,0),(.205,.010),(.206,.060),(.190,.078),(.120,.084),(.050,.084),(.042,.070),(0,.058)],90,(0,0,0),'darkstone',n=4,sharp=50)); put(rise=False)
worn(lathe([(0,.060),(.036,.072),(.044,.088),(.130,.089),(.165,.096),(.172,.110),(.168,.142),(.150,.152),(0,.152)],90,(0,0,0),'darkstone',n=4,sharp=50)); WT=.184
PL=[]
for i in range(5):                                                                  # a round board made of planks on two battens
    o=box(.1036,.56,WT-.153,(-.208+.104*i,0,.153),.0025,2,'timber'); c=lathe([(0,.10),(.257,.10),(.257,.24),(0,.24)],120,mat='timber',n=0); cut(o,c,'INTERSECT')
    for q in o.data.polygons: q.use_smooth=False
for k in(-1,1): box(.38,.045,.016,(0,k*.13,.1375),.003,2,'timber')
# ---- 1: clay made ready, water, and the tools
put(step=1,mat='wetclay',rise=True); K=Vector((-.50,-.09,0))
box(.34,.25,.022,(K.x,K.y,0),.005,2,'timber')
for i,(x,y,r) in enumerate(((-.075,.030,.058),(.055,.045,.052),(.000,-.055,.050))): o=rock((K.x+x,K.y+y,.022+r*.62),r*1.75,i+4,'wetclay',.10,.82,4)
W=Vector((-.40,-.34,0)); hand(lathe([(0,0),(.045,0),(.049,.004),(.047,.010),(.078,.036),(.090,.062),(.096,.068),(.094,.073),(.085,.070),(.073,.040),(0,.018)],72,W,'pottery',n=5,sharp=60),W); lathe([(0,.052),(.060,.052),(.0775,.0522)],48,W,'water',n=0,sharp=0)
tube([(-.60,-.300,.006),(-.53,-.330,.007)],lambda k:.0048-.0015*k,8,'timber'); tube([(-.53,-.330,.007),(-.485,-.350,.006)],lambda k:.0016,6,'bronze'); o=cloth(lambda u,v:Vector((-.64+.085*u,-.235-.050*v*(1-.35*(2*u-1)**2),.0035+.002*sin(pi*v))),12,8,.004,'timber')
rope(catmull([(-.66,-.33,.003),(-.63,-.37,.003),(-.57,-.385,.003),(-.53,-.40,.003)],8),.0012,40,'rope',seg=5)
# ---- 2: the vessel on the wheel
put(step=2,mat='wetclay',rise=True)
v_=lathe([(0,WT),(.092,WT),(.096,WT+.006),(.078,WT+.018),(.088,WT+.050),(.112,WT+.100),(.121,WT+.148),(.112,WT+.190),(.086,WT+.222),(.070,WT+.240),(.068,WT+.256),(.078,WT+.272),(.090,WT+.282),(.093,WT+.286),(.089,WT+.289),(.074,WT+.278),(.061,WT+.256),(.063,WT+.240),(.078,WT+.220),(.103,WT+.190),(.112,WT+.148),(.100,WT+.096),(0,WT+.030)],120,(0,0,0),'wetclay',n=14,sharp=0)
for v in v_.data.vertices:                                                          # the line that the finger draws as the clay goes round
    p=v.co; a=math.atan2(p.y,p.x); z=p.z-WT; k=min(1,max(0,(z-.022)/.02))*min(1,max(0,(.236-z)/.02)); q=.0017*k*(abs(sin(pi*z/.0185+a/2))**.7-.5)+.0006*NZ.noise(p/.04); v.co.x+=cos(a)*q; v.co.y+=sin(a)*q
for i in range(9): a=R.uniform(0,6.3); r=R.uniform(.125,.22); rock((r*cos(a),r*sin(a),WT+.002),R.uniform(.005,.011),i,'wetclay',.2,.45,2)
# ---- 3: from the same clay one vessel for special occasions and one for common use
put(step=3,mat='pottery',rise=True); V=Vector((.47,.05,0))
hand(lathe([(0,0),(.044,0),(.048,.005),(.042,.014),(.050,.030),(.078,.072),(.092,.122),(.088,.168),(.064,.206),(.036,.230),(.027,.252),(.027,.285),(.034,.304),(.047,.314),(.049,.318),(.045,.321),(.031,.310),(.021,.286),(.021,.252),(.030,.230),(0,.220)],90,V,'redskin' if False else 'pottery',n=5,sharp=60),V,.0003)
def skin_(z):
    P=catmull([(.050,.030,0),(.078,.072,0),(.092,.122,0),(.088,.168,0),(.064,.206,0),(.036,.230,0),(.027,.252,0)],16); return min(P,key=lambda p:abs(p.y-z)).x
for z,w in((.106,.0016),(.112,.0028),(.119,.0016),(.168,.0016),(.174,.0028),(.181,.0016),(.236,.0014),(.300,.0016)):
    r=skin_(z) if z<.25 else .0325; tube([V+Vector(((r+.0002)*cos(t),(r+.0002)*sin(t),z)) for t in[2*pi*i/80 for i in range(80)]],w*.7,6,'redpaint',closed=True,flat=1.6)
ZG=[V+Vector(((skin_(z)+.0006)*cos(t),(skin_(z)+.0006)*sin(t),z)) for t,z in((2*pi*i/48,.1435+(.0155 if i%2 else -.0155)) for i in range(48))]; tube(ZG,.0015,5,'redpaint',closed=True)
h=catmull([V+Vector((.030,0,.290)),V+Vector((.060,0,.290)),V+Vector((.082,0,.258)),V+Vector((.084,0,.205)),V+Vector((.072,0,.188))],9); tube(h,.0062,10,'pottery',flat=.7)
U=Vector((.43,-.235,0)); hand(lathe([(0,.0),(.050,.004),(.090,.024),(.112,.060),(.112,.092),(.094,.120),(.080,.130),(.082,.142),(.090,.152),(.088,.157),(.078,.150),(.072,.130),(.086,.116),(.102,.092),(.102,.062),(0,.020)],80,U,'lampclay',n=5,sharp=60),U,.0011)
for s in(1,-1): tube(catmull([U+Vector((s*.084,0,.148)),U+Vector((s*.108,0,.146)),U+Vector((s*.120,0,.122)),U+Vector((s*.110,0,.098))],8),.0078,10,'lampclay',flat=.7)
save('potter')
