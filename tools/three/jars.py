# The six stone water jars at Cana, John 2:1-11: each held two or three measures, 80 to 120 litres. Turned from limestone, as found in Jerusalem.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(6); put(step=0,mat='waterstone')
prof=[(0,0),(.150,0),(.158,.006),(.158,.030),(.150,.040),(.112,.052),(.098,.075),(.104,.098),(.150,.120),(.205,.150),(.240,.200),(.254,.270),(.258,.400),(.258,.560),(.262,.600),(.276,.612),(.284,.622),(.284,.668),(.278,.680),(.262,.684),(.244,.682),(.232,.672),(.228,.640),(.226,.400),(.218,.260),(.190,.200),(.13,.165),(0,.155)]
j=lathe(prof,120,n=3); L=[j]
for z in(.300,.318,.500,.518): L.append(tube([(.2585*cos(2*pi*i/120),.2585*sin(2*pi*i/120),z) for i in range(120)],.0034,6,closed=True))
j=join(L); PL=[(-.66,.34),(.02,.42),(.70,.32),(-.70,-.32),(-.02,-.24),(.64,-.36)]
again(j,[Matrix.Translation((x,y,0))@Matrix.Rotation(random.uniform(0,6),4,'Z')@Matrix.Diagonal((k,k,k*h,1)) for (x,y),k,h in zip(PL,(1,.96,1.02,.98,1.0,.95),(1,1.05,.98,1.02,.97,1.04))])
put(step=1,mat='water'); w=lathe([(0,0),(.15,0),(.2290,0)],64,(0,0,.652),n=0,sharp=0); w['bake']='open'; again(w,[Matrix.Translation((x,y,0))@Matrix.Diagonal((k,k,k*h,1)) for (x,y),k,h in zip(PL,(1,.96,1.02,.98,1.0,.95),(1,1.05,.98,1.02,.97,1.04))])
put(step=2,mat='pottery'); x0,y0=-.34,-.92                       # a jug and cups for the master of the feast
o=join([lathe([(0,0),(.050,0),(.055,.004),(.085,.050),(.092,.100),(.076,.150),(.045,.185),(.036,.205),(.040,.225),(.054,.240),(.056,.246),(.050,.246),(.034,.226),(.029,.205),(.036,.186),(.068,.148),(.080,.100),(.07,.05),(0,.012)],72,n=3),tube(catmull([(.040,0,.228),(.075,0,.232),(.112,0,.190),(.108,0,.130),(.084,0,.098)],8),.0095,14,flat=.6,up=(0,1,0))]); o.data.transform(Matrix.Translation((x0,y0,0)))
for i,(x,y) in enumerate(((.02,.02),(.17,-.07),(.13,.12))):
    c=lathe([(0,0),(.026,0),(.028,.003),(.044,.022),(.052,.048),(.0535,.054),(.0515,.0545),(.047,.044),(.036,.018),(0,.010)],56,(x0+.12+x,y0+y,0),n=3); w=lathe([(0,0),(.0475,0)],40,(x0+.12+x,y0+y,.0440),'wine',n=0,sharp=0); w['bake']='open'
save('jars')
