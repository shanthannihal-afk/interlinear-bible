"""An Egyptian chariot, Exodus 14:6-7: a light car of bent wood and leather on two wheels with six spokes, drawn by two horses. Its form follows the chariots from
the tomb of Tutankhamun (14th century BC) and pictures in Egyptian temples."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from beasts import *
new(); random.seed(14); R=.46; TX=.88; AY=.30; FZ=.60                                 # wheel, half the track, the axle and the floor
# ---- 0: two wheels with six spokes
put(step=0,mat='timber',rise=True)
def wheel():
    L=[tube([(0,(R-.030)*cos(a),(R-.030)*sin(a)) for a in[2*pi*i/72 for i in range(72)]],.021,10,'timber',closed=True,flat=1.15,up=(1,0,0)),tube([(0,(R-.006)*cos(a),(R-.006)*sin(a)) for a in[2*pi*i/72 for i in range(72)]],.013,8,'darkskin',closed=True,flat=1.9,up=(1,0,0))]
    h=lathe([(0,.16),(.030,.16),(.036,.145),(.036,.11),(.050,.045),(.056,.030),(.056,-.030),(.050,-.045),(.036,-.11),(.036,-.145),(.030,-.16),(0,-.16)],28,mat='timber',n=3); h.data.transform(Matrix.Rotation(pi/2,4,'Y')); L.append(h)
    for k in range(6):
        a=2*pi*(k+.5)/6; d=Vector((0,cos(a),sin(a))); L.append(tube([d*.048,d*.10,d*.24,d*(R-.045)],lambda t:.020-.006*sin(pi*min(1,t*1.1)),10,'timber',grainy=True)); L.append(rope([d*.095+Vector((.0205*cos(t),0,0))+Vector((0,-sin(a),cos(a)))*.0205*sin(t)+d*.0045*t/(2*pi) for t in[2*pi*i/12 for i in range(12*5+1)]],.0032,20,'leather',seg=5))
    for x in(.075,-.075): q=lathe([(.040,-.012),(.044,-.010),(.044,.010),(.040,.012)],24,mat='bronze',n=0); q.data.transform(Matrix.Translation((x,0,0))@Matrix.Rotation(pi/2,4,'Y')); L.append(q)
    return L
G={}
for o in wheel(): G.setdefault(o['mat'],[]).append(o)
for g in G.values(): again(join(g),[Matrix.Translation((s*TX,AY,R)) for s in(1,-1)])
tube([(-TX-.20,AY,R),(0,AY,R),(TX+.20,AY,R)],.027,14,'timber',grainy=True)
for s in(1,-1): tube([(s*(TX+.178),AY,R+.06),(s*(TX+.178),AY,R-.06)],.009,8,'bronze')
# ---- 1: the car, open behind, of bent wood with sides of leather
put(step=1,mat='timber',rise=True); WB,DB=.52,.56; FB=AY+.03                                   # half its width, its depth; its open back stands over the axle
def fl(t):                                                                           # the outline of the floor: a D, open behind, from the left hinder corner round the front
    a=pi*t; c=cos(a); return Vector((WB*(abs(c)**.72)*(1 if c>0 else -1),FB-DB*(sin(a)**.78),0))
N=48; E=[fl(i/N) for i in range(N+1)]
tube([p+Vector((0,0,FZ)) for p in E],.020,10,'timber',grainy=True); tube([(WB,FB,FZ),(0,FB,FZ),(-WB,FB,FZ)],.022,10,'timber')
for i in range(15): x=(i-7)*.070; yf=FB-DB*(max(0,1-(abs(x)/WB)**(1/.72*2)))**.39; tube([Vector((x,FB,FZ+.004)),Vector((x,(FB+yf)/2,FZ-.006)),Vector((x,yf,FZ+.004))],.0062,6,'leather',flat=.6)
for j in range(9):
    y=FB-DB*(j+.7)/9.6; s_=min(1,((FB-y)/DB)**(1/.78)); x=WB*(1-s_*s_)**.36; tube([Vector((-x,y,FZ-.003)),Vector((0,y,FZ-.014)),Vector((x,y,FZ-.003))],.0062,6,'leather',flat=.6)
for s in(1,-1): box(.055,.085,FZ-R-.005,(s*.36,AY,R+.012),.008,2,'timber')
TOP=lambda t:FZ+.74-.10*abs(2*t-1)**3                                                  # the rail
rail=[fl(t)*1.0+Vector((0,0,TOP(t))) for t in[i/N for i in range(N+1)]]; tube(rail,.017,10,'timber',grainy=True)
for s,t in((1,0),(-1,1)): tube(catmull([fl(t)+Vector((0,0,FZ)),fl(t)+Vector((s*.012,.03,FZ+.25)),fl(t)+Vector((0,.012,FZ+.50)),rail[0 if t==0 else -1]],8),.016,10,'timber')
for t in(.5,.30,.70): tube([fl(t)+Vector((0,0,FZ)),fl(t)*1.0+Vector((0,-.012,FZ+.37)),fl(t)+Vector((0,0,TOP(t)))],.012,8,'timber')
def side(u,v): t=.10+.80*u; lo=.03; hi=TOP(t)-FZ-.016-.22*max(0,abs(2*t-1)-.35)**1.2; p=fl(t); return p*.992+Vector((0,.004,FZ+lo+(hi-lo)*v))
cloth(side,70,16,.006,'redskin')
for v in(.03,.97): tube([side(i/70,v)+Vector(((side(i/70,v).x)*.012,-.006,0)) for i in range(71)],.006,6,'goldskin')
for i in range(9):                                                                   # discs of gold
    p=side((i+.5)/9,.55); o=lathe([(0,.008),(.020,.007),(.030,.003),(.034,0)],16,mat='gold',n=2,sharp=0); nrm=Vector((p.x/WB,(p.y-FB)/DB,0)); o.data.transform(stand(p+nrm.normalized()*.006,nrm))
q=Vector((WB*.99,AY-.20,FZ+.40))                                                     # a bow case and a quiver at its side
def case(at,tilt,l,w,mat):
    M_=Matrix.Translation(at)@Matrix.Rotation(tilt,4,'X'); loft([[M_@Vector((.032*k*cos(a)+.035,w*k*sin(a),z)) for a in[2*pi*i/20 for i in range(20)]] for z,k in((-l/2,.45),(-l/2+.03,.62),(-l*.1,.9),(l/2-.02,1.05),(l/2,1.0))],mat)
    for z in(-l*.30,l*.30): tube([M_@Vector((.036*cos(a)*.95+.035,w*.98*sin(a)*(.85 if z<0 else 1.03),z)) for a in[2*pi*i/24 for i in range(24)]],.005,6,'gold',closed=True)
    return M_
case(q,.55,.72,.085,'paleleather'); M_=case(q+Vector((.055,.10,.02)),-.35,.62,.045,'redskin')
for i in range(7): a=2*pi*i/7; b=M_@Vector((.035+.014*cos(a),.018*sin(a),.28)); e=M_@Vector((.035+.018*cos(a),.024*sin(a),.42)); tube([b,e],.0038,5,'reed'); [loft([[e+(M_.to_3x3()@Vector((c*.011*w,s_*.011*w,-.06+.07*t))) for w in(0,1)]+[e+(M_.to_3x3()@Vector((c*.011*w-s_*.0008,s_*.011*w+c*.0008,-.06+.07*t))) for w in(1,0)] for t in(0,.5,1)],'whitelinen',smooth=False) for c,s_ in((1,0),(-.5,.87),(-.5,-.87))]
# ---- 2: the pole and the yoke
put(step=2,mat='timber',rise=True); HX=.44; YY=-1.63; ZY=1.40                             # the horses' places and the yoke on their withers
PO=catmull([Vector((0,FB-.02,FZ-.035)),Vector((0,-.20,FZ-.035)),Vector((0,-.50,FZ+.06)),Vector((0,-.95,FZ+.42)),Vector((0,-1.35,ZY-.06)),Vector((0,YY-.16,ZY+.01))],9); tube(PO,lambda t:.031-.008*t,14,'timber',grainy=True)
Y_=catmull([Vector((-HX-.30,YY+.05,ZY+.10)),Vector((-HX-.17,YY,ZY+.02)),Vector((-HX,YY,ZY+.055)),Vector((-.20,YY,ZY+.005)),Vector((0,YY,ZY+.02)),Vector((.20,YY,ZY+.005)),Vector((HX,YY,ZY+.055)),Vector((HX+.17,YY,ZY+.02)),Vector((HX+.30,YY+.05,ZY+.10))],7); tube(Y_,lambda t:.022-.007*abs(2*t-1),12,'timber',grainy=True)
for s in(1,-1): o=lathe([(0,0),(.022,.004),(.026,.018),(.018,.032),(0,.036)],16,mat='gold',n=3); o.data.transform(stand(Y_[0 if s<0 else -1],(s*.9,.15,.45)))
rope([Vector((.034*cos(t),YY+.022*t/(2*pi)-.05,ZY+.012+.034*sin(t))) for t in[2*pi*i/16 for i in range(16*5+1)]],.006,30,'leather',seg=5)
for s in(1,-1): tube([PO[18]+Vector((0,0,.02)),fl(.5-.13*s)+Vector((0,-.01,TOP(.5)-.02))],.010,8,'leather')
# ---- 3: two horses in harness
put(step=3,mat='horsehide',rise=True); OY=YY+.35
for o in horse(stride=.8): again(o,[Matrix.Translation((HX,OY,0)),Matrix.Translation((-HX,OY,0))@Matrix.Diagonal((-1,1,1,1))])
for s in(1,-1):
    C_=Vector((s*HX,OY,0)); pad=cloth(lambda u,v:C_+Vector(((.262+.012*sin(pi*v))*sin((u-.5)*2.5)*.93,-.31+.16*(v-.5),1.055+.296*cos((u-.5)*2.5))),26,5,.014,'redwool')
    for t_ in(-1,1): tube([C_+Vector((.255*sin(a),-.31+t_*.075,1.03+.298*cos(a))) for a in[-2.0+4.0*i/24 for i in range(25)]],.005,6,'gold')
    tube([C_+Vector((.262*sin(a),-.31,1.005+.290*cos(a))) for a in[2*pi*i/40 for i in range(40)]],.011,8,'leather',closed=True,flat=.5)                                      # the girth
    tube([C_+Vector((.235*sin(a)*1.0,-.34-.36*max(0,cos(a*.5))**1.0*(1 if abs(a)<2.6 else 1),1.20-.0*cos(a)-.02*abs(a))) for a in[-2.2+4.4*i/30 for i in range(31)]],.015,8,'leather',flat=.5)                        # the breast band
    def hd(x,y,z): return C_+Vector((x,y,z))
    for P in([hd(.082*sin(a),-1.205+.030*cos(a),1.455+.062*cos(a)) for a in[2*pi*i/24 for i in range(24)]],[hd(.094*sin(a),-1.045-.055*cos(a),1.655+.086*cos(a)*.9) for a in[2*pi*i/24 for i in range(24)]]): tube(P,.0062,6,'leather',closed=True,flat=.6)
    for t_ in(-1,1): tube(catmull([hd(t_*.088,-1.03,1.60),hd(t_*.084,-1.11,1.52),hd(t_*.078,-1.19,1.43),hd(t_*.066,-1.265,1.315)],5),.0055,6,'leather',flat=.6); tube(catmull([hd(t_*.066,-1.265,1.315),hd(t_*.16,-1.02,1.32),hd(t_*.20,-.60,1.36),hd(t_*.12,-.32,1.44),Vector((s*.30+t_*.04,AY-.55,FZ+.86)),Vector((s*.10+t_*.02,AY-.28,FZ+.62))],8),.0045,6,'leather')
    o=lathe([(0,.012),(.014,.010),(.019,0),(.014,-.010),(0,-.012)],14,hd(.072,-1.265,1.315),'bronze',n=2); o=lathe([(0,.012),(.014,.010),(.019,0),(.014,-.010),(0,-.012)],14,hd(-.072,-1.265,1.315),'bronze',n=2)
    o=lathe([(0,0),(.020,0),(.022,.02),(.012,.035),(.014,.05),(0,.052)],16,hd(0,-.995,1.800),'gold',n=3)
    for k in range(9): a=2*pi*k/9; feather([hd(.010*cos(a),-.995+.010*sin(a),1.845),hd(.035*cos(a),-.985+.035*sin(a),1.96),hd(.085*cos(a),-.96+.085*sin(a),2.06),hd(.145*cos(a),-.93+.145*sin(a),2.08)],.040,(-sin(a),cos(a),0),7,'bluewool' if k%2 else 'redwool',.1,.1)
# ---- 4: the driver and a warrior
put(step=4,mat='whitelinen',rise=False)
for i,(x,y,t) in enumerate(((-.19,AY-.13,.10),(.21,AY-.02,-.12))):
    for o in folk('whitelinen',('bluewool','redwool')[i],6500,None,'skin',False): o.data.transform(Matrix.Translation((x,y,FZ+.015))@Matrix.Rotation(t,4,'Z')@Matrix.Diagonal((.82,.86,.97,1)))
centre(); save('chariot')
