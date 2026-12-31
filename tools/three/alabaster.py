# A jar of alabaster with ointment of nard, Mark 14:3-9. Such sealed flasks were found in many tombs.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); put(step=0,mat='alabaster')
def flask(k,M,seal=True):
    L=[lathe([(0,.0005),(.020,0),(.024,.0015),(.034,.014),(.0405,.036),(.0395,.062),(.0320,.092),(.0215,.118),(.0140,.134),(.0125,.146),(.0130,.154),(.0205,.1590),(.0245,.1615),(.0245,.1650),(.0205,.1665),(.0105,.1655),(.0085,.150)],96,n=4)]
    for s in(1,-1): L.append(lathe([(0,.0052),(.003,.0048),(.0058,.003),(.0068,0)],20,n=3)); L[-1].data.transform(Matrix.Translation((s*.0330,0,.0885))@Matrix.Rotation(s*(pi/2-.25),4,'Y')@Matrix.Diagonal((1.25,.8,1,1)))
    L=[join(L)]
    if seal: L+=[lathe([(0,.0125),(.006,.0118),(.0105,.008),(.0112,.003),(.0100,0)],40,(0,0,.1650),'wax'),tube([(.0138*cos(a),.0138*sin(a),.1420+.0010*sin(a*3)) for a in[2*pi*i/60 for i in range(60)]],.0011,6,'rope',closed=True),tube([(.0136*cos(a),.0136*sin(a),.1446+.0008*sin(a*2)) for a in[2*pi*i/60 for i in range(60)]],.0011,6,'rope',closed=True),tube(catmull([(.0135,-.002,.143),(.019,-.006,.137),(.0235,-.010,.121),(.0290,-.013,.104)],8),.0010,6,'rope')]
    for o in L: o.data.transform(M@Matrix.Scale(k,4))
flask(1,Matrix.Translation((0,0,0)))
o=lathe([(0,.0006),(.022,0),(.024,.0012),(.0255,.006),(.036,.012),(.0440,.0175),(.0455,.0195),(.0440,.0200),(.034,.0145),(.020,.0105),(0,.0098)],96,(.105,-.035,0),n=4); q=lathe([(0,0),(.0345,0)],60,(.105,-.035,.0152),'oil',n=0,sharp=0); q['bake']='open'
flask(.62,Matrix.Translation((-.085,-.055,.0245))@Matrix.Rotation(.5,4,'Z')@Matrix.Rotation(pi/2-.09,4,'Y')@Matrix.Translation((0,0,-.03)),False); save('alabaster')
