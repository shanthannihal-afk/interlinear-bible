"""How oil was pressed, Micah 6:15, Exodus 27:20, Joel 2:24: the olives are crushed in a round basin under a rolling stone, the pulp goes into baskets
of woven cord, and a beam weighted with stones presses them over the vat. Such presses were found at Capernaum, Maresha and Gethsemane (the name means oil press)."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(6); R=random.Random(6)
def worn(o,a=.004,s=.12):
    for v in o.data.vertices: v.co+=v.normal*(a*NZ.noise(v.co/s)+a*.6*NZ.noise(v.co/(s*.3)))
    return o
# ---- 0: the crushing basin and the stone that rolls in it
put(step=0,mat='darkstone',rise=True); A=Vector((-2.12,-.10,0)); ZB=.52
worn(lathe([(0,0),(.78,0),(.84,.03),(.86,.20),(.84,.46),(.86,.62),(.845,.70),(.79,.715),(.755,.69),(.735,.56),(.66,ZB),(.26,ZB),(.20,.57),(.185,.70),(.150,.735),(0,.735)],130,A,'darkstone',n=3,sharp=60),.006)
c=Vector((A.x,A.y,0)); ang=radians(-28); ax=Vector((cos(ang),sin(ang),0)); RR=.345; cz=ZB+RR+.018; M=Matrix.Translation(c+ax*.455+Vector((0,0,cz)))@Vector((0,0,1)).rotation_difference(ax).to_matrix().to_4x4()
w=worn(lathe([(.055,-.135),(.30,-.130),(.335,-.110),(.345,-.06),(.345,.06),(.335,.110),(.30,.130),(.055,.135),(.055,-.135)],96,(0,0,0),'darkstone',n=3,sharp=60),.005); w.data.transform(M)
put(mat='timber'); post=tube([c+Vector((0,0,.70)),c+Vector((0,.003,1.0)),c+Vector((0,0,1.36))],lambda k:.052-.006*k,14,'timber')
p0=c-ax*.16+Vector((0,0,cz)); p1=c+ax*1.75+Vector((0,0,cz+.04)); P=[p0.lerp(p1,i/16)+Vector((0,0,.010*NZ.noise((i*.4,1,1)))) for i in range(17)]; o=tube(P,lambda k:.042-.006*k,14,'timber',grainy=True); rough(o,.0025,.06,3)
for q in(.30,.615): pin=c+ax*q+Vector((0,0,cz)); tube([pin+Vector((0,0,-.075)),pin+Vector((0,0,.085))],.011,8,'timber')
put(mat='rope'); 
for k in range(6): h=c+Vector((0,0,cz+(k-2.5)*.016)); tube([h+Vector((.060*cos(a),.060*sin(a),.022*sin(a+ang))) for a in[2*pi*i/20 for i in range(20)]],.0078,6,'rope',closed=True)
put(mat='olivefruit'); ol=lathe([(0,-.0125),(.0060,-.0100),(.0090,-.0030),(.0088,.0045),(.0055,.0105),(0,.0125)],9,mat='olivefruit',n=2); M=[]
while len(M)<620:
    a=R.uniform(0,2*pi); q=R.uniform(.27,.70); d=(a-ang+pi)%(2*pi)-pi
    if abs(d)<.45 and q>.28: continue
    M.append(Matrix.Translation(c+Vector((q*cos(a),q*sin(a),ZB+.012+.030*R.random()**2+.055*max(0,(q-.62)/.1))))@Matrix.Rotation(R.uniform(0,6.3),4,'Z')@Matrix.Rotation(R.uniform(.9,2.2),4,'X')@Matrix.Scale(R.uniform(.85,1.2),4))
again(ol,M); put(mat='pulp')
def pulp(u,v): a=ang+.40+u*1.9; q=.275+.44*v; e=min(1,min(u,1-u)*5,min(v,1-v)*6); return c+Vector((q*cos(a),q*sin(a),ZB+.004+e*(.020+.012*NZ.noise((a*6,q*14,1))+.006*NZ.noise((a*20,q*40,1)))))
cloth(pulp,70,26,0,'pulp',2)
# ---- 1: the pulp in round flat baskets, one on another over the vat
B=Vector((.55,.06,0)); put(step=1,mat='limestone',rise=True); ZS=.34
worn(lathe([(0,0),(.47,0),(.50,.02),(.50,ZS-.03),(.48,ZS),(.43,ZS),(.415,ZS-.030),(.345,ZS-.032),(.33,ZS-.002),(0,ZS-.002)],120,B,'limestone',n=3,sharp=60),.005)
sp=B+Vector((-.05,-.49,0))                                                          # the spout, and the stone vat in front of it
worn(box(.16,.16,.085,(sp.x,sp.y-.02,ZS-.115),.02,3,'limestone'),.003); V_=Vector((sp.x,sp.y-.34,0)); worn(lathe([(0,0),(.20,0),(.225,.02),(.235,.15),(.225,.19),(.19,.195),(.175,.17),(.17,.05),(0,.04)],90,V_,'limestone',n=3,sharp=60),.004)
put(mat='oil'); tube(catmull([(sp.x,sp.y+.10,ZS-.026),(sp.x,sp.y-.08,ZS-.027),(sp.x,sp.y-.112,ZS-.050),(sp.x,sp.y-.120,ZS-.14),(sp.x,sp.y-.122,.125)],8),lambda k:.012-.006*min(1,k*1.6),9,'oil'); lathe([(0,.124),(.172,.124)],60,V_,'oil',n=0,sharp=0)
lathe([(.346,ZS-.018),(.414,ZS-.018)],90,B,'oil',n=0,sharp=0)
put(mat='straw',rise=True); BH=.088; RB=.285; NB=6
spiral=[]
for i in range(9*52+1): a=2*pi*i/52; q=RB*(.18+.82*i/(9*52)); spiral.append((q*cos(a),q*sin(a),.0))
def flat(z,up): return tube([(x,y,z+(.010*(1-(math.hypot(x,y)/RB)**2) if up else 0)) for x,y,_ in spiral],.0155,6,'straw',flat=.55)
bk=[flat(.012,False),flat(BH-.014,True)]+[tube([((RB+.006)*cos(a),(RB+.006)*sin(a),z) for a in[2*pi*i/60 for i in range(60)]],.0125,6,'straw',closed=True) for z in(.022,.040,.058)]
bk=join(bk); again(bk,[Matrix.Translation(B+Vector((.006*sin(i*2),.006*cos(i*3),ZS+i*BH)))@Matrix.Rotation(i*.7,4,'Z')@Matrix.Rotation(.012*sin(i*5),4,'X') for i in range(NB)])
put(mat='pulp'); again(tube([((RB+.004)*cos(a),(RB+.004)*sin(a),.071+.003*sin(a*7)) for a in[2*pi*i/70 for i in range(70)]],lambda k:.0085+.003*sin(k*40),6,'pulp',closed=True),[Matrix.Translation(B+Vector((0,0,ZS+i*BH)))@Matrix.Rotation(i*1.1,4,'Z') for i in range(NB)])
TOPZ=ZS+NB*BH; put(mat='timber')
for x in(-.15,0,.15): box(.14,.52 if x==0 else .43,.050,(B.x+x,B.y,TOPZ),.006,2,'timber')
box(.44,.13,.085,(B.x,B.y,TOPZ+.050),.008,2,'timber')
# ---- 2: the beam, held in the wall, with weights of stone
put(step=2,mat='limestone',rise=True); BZ=TOPZ+.135+.032; WX=2.02
for j in range(8):                                                                 # a piece of the wall with the niche for the beam
    z=j*.245
    for k in range(3):
        y=-.42+.42*k+(.10 if j%2 else -.05)
        if k==1 and abs(z+.12-BZ)<.16: continue
        o=box(.46+.03*NZ.noise((j,k,1)),.412,.240,(WX+.14+.02*NZ.noise((j,k,7)),B.y+y,z),.022,3,'limestone'); fine(o,1); worn(o,.010,.16)
put(mat='timber'); a=Vector((WX+.22,B.y,BZ-.02)); b=Vector((-.98,B.y,BZ+.13)); P=[a.lerp(b,i/26)+Vector((0,.012*NZ.noise((i*.25,1,1)),.020*NZ.noise((i*.25,5,1)))) for i in range(27)]; o=tube(P,lambda k:.098-.022*k,16,'timber',grainy=True); rough(o,.005,.10,8)
e=lathe([(0,.002),(.070,.001),(.074,-.006),(0,-.006)],20,mat='timber',n=0); e.data.transform(stand(P[-1],P[-1]-P[-2]))
WT=[]
for i,x in enumerate((-.22,-.52,-.82)):                                            # the weights: stones with a hole at the top for the rope
    t=(a.x-x)/(a.x-b.x); z=a.z+(b.z-a.z)*t; h=.36; W=Vector((x,B.y,.16+.02*i)); put(mat='limestone')
    st=lathe([(0,0),(.135,0),(.160,.02),(.165,.18),(.140,h-.05),(.095,h),(0,h)],60,(0,0,0),'limestone',n=3,sharp=60); hole=lathe([(0,-.3),(.036,-.3),(.036,.3),(0,.3)],20,mat='limestone',n=0); hole.data.transform(Matrix.Translation((0,0,h-.085))@Matrix.Rotation(pi/2,4,'X')); cut(st,hole); worn(st,.005,.09); st.data.transform(Matrix.Translation(W)@Matrix.Rotation(.3*i-.2,4,'Z'))
    put(mat='rope'); q=Matrix.Rotation(.3*i-.2,3,'Z')
    for s in(-.014,.014):
        C_=[W+q@Vector((s,0,h-.085))]; L=catmull([W+q@Vector((s,-.125,h-.075)),W+q@Vector((s,-.075,h+.035)),Vector((x+s,B.y-.050,(W.z+h+z)/2)),Vector((x+s,B.y-.098,z)),Vector((x+s,B.y,z+.100)),Vector((x+s,B.y+.098,z)),Vector((x+s,B.y+.050,(W.z+h+z)/2)),W+q@Vector((s,.075,h+.035)),W+q@Vector((s,.125,h-.075)),W+q@Vector((s,.03,h-.108)),W+q@Vector((s,-.03,h-.108))],7); rope(L+[L[0]],.0105,44,'rope',strands=3,seg=6)
# ---- 3: the oil in jars
put(step=3,mat='lampclay',rise=True)
def jar(at,k,turn):
    L=[lathe([(0,0),(.060,0),(.070,.012),(.112,.085),(.140,.190),(.134,.290),(.096,.360),(.060,.385),(.052,.410),(.060,.436),(.072,.446),(.070,.455),(.055,.448),(.044,.412),(.050,.380),(.084,.350),(.120,.290),(.126,.19),(0,.05)],72,mat='lampclay',n=4,sharp=60)]
    for s in(1,-1): L.append(tube(catmull([(s*.126,-.030,.300),(s*.160,-.026,.318),(s*.170,0,.322),(s*.160,.026,.318),(s*.126,.030,.300)],8),.0105,10,'lampclay',flat=.8))
    for o in L: o.data.transform(Matrix.Translation(at)@Matrix.Rotation(turn,4,'Z')@Matrix.Scale(k,4))
    put(mat='oil'); lathe([(0,.392),(.0505,.392)],30,(0,0,0),'oil',n=0,sharp=0).data.transform(Matrix.Translation(at)@Matrix.Scale(k,4)); put(mat='lampclay')
jar((-.15,-1.02,0),1.0,.3); jar((.20,-1.22,0),.82,1.0); jar((.98,-.92,0),1.08,-.4)
save('olivepress')
