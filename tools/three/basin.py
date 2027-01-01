"""The basin and the towel, John 13:1-17: a wide bowl and a jug of clay, as potters made them in the land in the first century, water, and a linen towel."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(13)
put(step=0,mat='pottery',rise=True)
def turned(o,k=.0006):                                                              # the marks of the potter's fingers
    for v in o.data.vertices: a=math.atan2(v.co.y,v.co.x); q=k*sin(v.co.z*420)+k*1.2*NZ.noise(v.co/.05); v.co.x+=cos(a)*q; v.co.y+=sin(a)*q
    return o
turned(lathe([(0,0),(.090,0),(.097,.004),(.100,.012),(.096,.016),(.130,.032),(.172,.066),(.196,.106),(.203,.128),(.214,.134),(.222,.141),(.221,.149),(.211,.152),(.199,.148),(.190,.130),(.182,.106),(.160,.070),(.122,.040),(.080,.025),(0,.022)],96,mat='pottery',n=5,sharp=60))
for s in(1,-1):                                                                     # a handle on each side
    P=catmull([(s*.200,-.055,.128),(s*.232,-.046,.139),(s*.250,0,.143),(s*.232,.046,.139),(s*.200,.055,.128)],10); tube(P,lambda k:.0110-.0020*sin(pi*k),12,'pottery',flat=.8)
J=Vector((.395,.115,0))                                                             # the jug
j=turned(lathe([(0,0),(.052,0),(.056,.004),(.052,.010),(.072,.030),(.094,.070),(.100,.110),(.090,.152),(.062,.186),(.040,.206),(.034,.226),(.035,.250),(.043,.266),(.047,.272),(.044,.276),(.038,.268),(.029,.250),(.028,.226),(.033,.208),(.052,.190),(.062,.170),(0,.165)],80,mat='pottery',n=5,sharp=60),.0005)
for v in j.data.vertices:                                                           # its lip, pinched to pour
    if v.co.z>.235: t=(v.co.z-.235)/.04; a=math.atan2(v.co.y,v.co.x); g=math.exp(-((abs(a)-pi)/.5)**2); v.co.x-=.018*g*t; v.co.y*=1-.35*g*t; v.co.z+=.006*g*t
h=tube(catmull([(.036,0,.256),(.066,0,.262),(.098,0,.236),(.108,0,.190),(.092,0,.146)],10),lambda k:.0095+.0015*abs(k-.5),12,'pottery',flat=.62)
for o in(j,h): o.data.transform(Matrix.Translation(J)@Matrix.Rotation(radians(24),4,'Z'))
put(step=1,mat='water'); lathe([(0,.096),(.120,.096),(.1755,.0962)],64,mat='water',n=0,sharp=0)
# ---- 2: the towel of linen, over the edge of a low stool
put(step=2,mat='timber',rise=True); X,Y=-.42,.15; M=Matrix.Translation((X,Y,0))@Matrix.Rotation(radians(-16),4,'Z'); L=[]
L.append(box(.40,.27,.030,(0,0,.245),.006,3,'timber'))
for sx in(1,-1):
    for sy in(1,-1): L.append(bar([Vector((sx*.165,sy*.100,.247)),Vector((sx*.182,sy*.116,.0))],.034,.034,'timber',up=(0,1,0)))
    L.append(bar([Vector((sx*.176,-.108,.085)),Vector((sx*.176,.108,.085))],.022,.022,'timber'))
L.append(bar([Vector((-.176,0,.085)),Vector((.176,0,.085))],.022,.022,'timber'))
put(rise=False)
def towel(u,v):
    """u along the towel, over the seat and down in front; v across it."""
    l=1.02*u; top=.2755+.0060; w=(v-.5)*.255; f=.0048*sin(v*19+u*3)+.0030*sin(v*41+1)
    a=.16; b=a+.285; r=.014
    if l<a: y=.149+r*.6+f*.9; z=top-.012-(a-l); k=(a-l)/a
    elif l<b: y=.149-(l-a)/(b-a)*.298; z=top+.0015*sin(v*19+u*9)+.0012*sin(u*50); k=0; e=min(l-a,b-l); z-=.012*max(0,1-e/.02)**2
    else: y=-.149-r*.6-f*(1+1.3*min(1,(l-b)/.3))-.018*min(1,(l-b)/.25); z=top-.012-(l-b); k=(l-b)/(1.02-b)
    if z<.006: y-=(.006-z)*.95; z=.006+.004*abs(sin(v*23+u*40))
    return Vector((.02+w*(1-.07*sin(pi*min(1,k))),y,z))
t=cloth(towel,120,40,.0026,'linen',1); L.append(t)
for e,s in((0,1),(1,-1)):                                                           # a fringe at both ends
    for i in range(34): p=towel(e,(i+.5)/34); q=towel(e+(.02 if e==0 else -.02),(i+.5)/34); d=(p-q).normalized(); L.append(tube([p,p+d*.010+Vector((0,-.001,0)),p+d*.022+Vector((.002*sin(i*2.1),-.002,0))] if p.z>.03 else [p,p+Vector((.001,-.011,-.001)),p+Vector((.002*sin(i*2.1),-.023,-.003))],.0012,5,'linen'))
for o in L: o.data.transform(M)
save('basin')
