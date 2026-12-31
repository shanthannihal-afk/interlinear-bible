# A clay oil lamp of the first century, wheel-made with a splayed spout, and a flask of oil: Matthew 5:15; 25:1-13; Luke 15:8.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); put(step=0,mat='lampclay')
lathe([(0,.0006),(.021,0),(.026,.0006),(.0365,.0055),(.0415,.0125),(.0400,.0195),(.0310,.0255),(.0205,.0278),(.0195,.0292),(.0172,.0296),(.0160,.0284),(.0128,.0272),(.0115,.0276),(.0104,.0272),(.0100,.0255),(.0106,.0235),(.0150,.0225),(.0360,.0170),(.0370,.0125),(.0330,.0065),(.02,.0035),(0,.0033)],96,n=4)
R=[]                                                             # the spout, pared with a knife
for i in range(25):
    t=i/24; y=-.030-.0385*t; w=.0150-.0035*sin(pi*min(1,t*1.1))**1.2+.0035*max(0,t-.5)*2; top=.0225-.0035*t-.0010*sin(pi*t); lo=.0035+.0045*t; q=[]
    for j in range(40):
        a=2*pi*j/40; c,s=cos(a),sin(a); q.append((w*abs(c)**.55*(1 if c>0 else -1),y+(.0030*(1-abs(c)**2)*-t),(top+lo)/2+(top-lo)/2*abs(s)**.62*(1 if s>0 else -1)))
    R.append(q)
c=Vector((0,-.0665,.0135)); R=R[:-1]+[[c.lerp(Vector(p),k)+Vector((0,y_,0)) for p in R[-1]] for k,y_ in((1,0),(.97,-.0012),(.88,-.0024),(.70,-.0031),(.4,-.0034))]; loft(R,sharp=60); o=lathe([(0,0),(.0052,0),(.0056,.0004)],28,mat='cutink',n=0,size=(1,1,1)); o.data.transform(Matrix.Translation((0,-.0600,.0193))@Matrix.Rotation(-.085,4,'X')); o=lathe([(.0052,-.0004),(.0062,.0006),(.0072,.0002),(.0074,-.0008)],32,n=2); o.data.transform(Matrix.Translation((0,-.0600,.0195))@Matrix.Rotation(-.085,4,'X'))
put(step=1)                                                      # oil in a flask
J=[lathe([(0,.0006),(.017,0),(.020,.0010),(.030,.012),(.0355,.030),(.0330,.048),(.0215,.062),(.0110,.070),(.0092,.078),(.0095,.086),(.0140,.0935),(.0150,.0955),(.0138,.0962),(.0102,.0930),(.0070,.086),(.0066,.074),(0,.070)],72,n=4),tube(catmull([(.0098,0,.0885),(.0205,0,.0910),(.0290,0,.0800),(.0285,0,.0660),(.0245,0,.0560)],8),.0036,14,flat=.62,up=(0,1,0))]; o=join(J); o.data.transform(Matrix.Translation((.092,.030,0))@Matrix.Rotation(-.5,4,'Z'))
for z,r in((.028,.0356),(.0315,.0357)): tube([(.092+r*cos(2*pi*i/90),.030+r*sin(2*pi*i/90),z) for i in range(90)],.0005,5,closed=True)
o=lathe([(0,0),(.0100,0),(.0103,.0003)],32,(0,0,.0236),'oil',n=0); o['bake']='open'
put(step=2); tube(catmull([(0,-.040,.0170),(0,-.055,.0185),(0,-.0600,.0215),(0,-.0625,.0262)],6),.0021,8,'linen'); flame((0,-.0628,.0262),.026,.0048,(0,-.003)); save('oillamp')
