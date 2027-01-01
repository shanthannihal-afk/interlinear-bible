"""The net drawn ashore, John 21:6-13 and Matthew 13:47-48: full of large fish, 153 of them, and not torn; the fire of coals with fish on it, and bread.
The net is of knotted linen cord, with floats of wood along one rope and stones along the other, as they are found round the Sea of Galilee."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(153); R=random.Random(153); G=.10
# ---- 0: the shore, and the net spread on it
put(step=0,mat='sand',rise=False)
def land(x,y): return G+.030*NZ.noise((x*.9,y*.9,1))+.008*NZ.noise((x*3.1,y*3.1,4))-.045*max(0,-y-1.35)
def shore(u,v): a=2*pi*u; r=v**.8; k=1+.06*NZ.noise((cos(a)*1.8,sin(a)*1.8,3)); x,y=r*cos(a)*2.55*k,r*sin(a)*2.0*k-.05; e=max(0,(v-.92)/.08); return Vector((x,y,land(x,y)*(1-e**2)-.02*e))
cloth(shore,130,46,0,'sand',4)
NX,NY=-.35,.20; RX,RY=1.22,.88
def heap(x,y):                                                                      # the net lies like a shallow bag: flat at the edge, raised round the fish
    q=math.hypot((x-NX)/RX,(y-NY)/RY); b=.24*math.exp(-((q-.72)/.13)**2); return land(x,y)+.008+b+.030*NZ.noise((x*4,y*4,2))*min(1,max(0,(1.25-q)*3))*(1 if q>.6 else .2)
put(mat='net',rise=True); D=.052; lines=int(3.4/D)
for d in(1,-1):
    for k in range(-lines,lines+1):
        Q=[]; S=[]
        for i in range(-62,63):
            x=NX+(i+k)*D/2; y=NY+d*(i-k)*D/2*.92; q=math.hypot((x-NX)/RX,(y-NY)/RY); lim=1.13+.08*NZ.noise((math.atan2(y-NY,x-NX)*1.6,2,2))
            if .50<q<lim: Q.append(Vector((x+.010*sin(y*23+k),y+.010*sin(x*27+k),heap(x,y)+.002*(k%2))))
            else:
                if len(Q)>2: S.append(Q)
                Q=[]
        if len(Q)>2: S.append(Q)
        for Q in S: tube(Q,.0021,3,'net',caps=False)
def rim(a,o=0): q=1.13+.08*NZ.noise((((a+pi)%(2*pi)-pi)*1.6,2,2))+o; x,y=NX+RX*q*cos(a),NY+RY*q*sin(a); return Vector((x,y,heap(x,y)+.006))
EDGE=[rim(2*pi*i/220) for i in range(220)]; EDGE[0]=EDGE[0].lerp(EDGE[-1],.5); rope(EDGE,.0070,260,'rope',closed=True,strands=2,seg=5)
fl=lathe([(.011,-.030),(.030,-.027),(.040,-.012),(.041,.010),(.032,.026),(.011,.030)],18,mat='cork',n=3); M=[]
for i in range(0,110,5): p=EDGE[i]; d=EDGE[i+1]-EDGE[i-1]; M.append(Matrix.Translation(p+Vector((0,0,.018)))@stand((0,0,0),d))
again(fl,M); put(mat='stone'); st=rock((0,0,0),.066,5,'stone',.22,.55,3); M=[]
for i in range(114,220,6): p=EDGE[i]; M.append(Matrix.Translation(p+Vector((0,0,.008)))@Matrix.Rotation(i*1.3,4,'Z'))
again(st,M); put(mat='rope')
for i in range(114,220,6): p=EDGE[i]; tube([p+Vector((.0,.030*cos(a),.008+.021*sin(a))) for a in[2*pi*j/14 for j in range(14)]],.0026,4,'rope',closed=True)
rope(catmull([rim(3.5),Vector((-1.75,-.45,land(-1.75,-.45)+.012)),Vector((-1.95,-.85,land(-1.95,-.85)+.012)),Vector((-1.55,-1.10,land(-1.55,-1.10)+.012)),Vector((-1.20,-.95,land(-1.2,-.95)+.012)),Vector((-1.45,-.75,land(-1.45,-.75)+.016)),Vector((-1.80,-1.02,land(-1.80,-1.02)+.030))],14),.0095,130,'rope',strands=3,seg=6)
# ---- 1: 153 large fish
put(step=1,mat='fish')
def fish(l,h,w,dark):
    """A fish l long: a deep, flat body like the musht of the lake, or a long one like the barbel."""
    r=[]; N=20
    for i in range(N+1):
        t=i/N; y=sin(pi*min(1,.04+t*.98))**.72*(1-.52*t**1.5)+.02; x=-.5+.86*t; r.append([(x*l,w*l*y*cos(a)*(1 if abs(cos(a))>.1 else 1),h*l*y*sin(a)*(1.08 if sin(a)>0 else .95)) for a in[2*pi*j/14 for j in range(14)]])
    L=[loft(r,'fish',sharp=0)]; f=lambda P,Q_: loft([[(a*l,.002*(1-j/(len(P)-1)),b*l) for s in(0,)]+[(a*l,-.002*(1-j/(len(P)-1)),b*l)]+[(c*l,0,e*l)] for j,((a,b),(c,e)) in enumerate(zip(P,Q_))],'fish',sharp=0)
    for z in(1,-1): L.append(f([(.335,0),(.42,z*.060),(.495,z*.115)],[(.35,z*.012),(.43,z*.015),(.47,z*.045)]))          # the tail
    L.append(f([(-.22,h*.86),(.02,h*1.02),(.24,h*.60)],[(-.14,h*1.30),(.06,h*1.55),(.29,h*.95)])); L.append(f([(.05,-h*.86),(.14,-h*.72),(.25,-h*.48)],[(.10,-h*1.28),(.20,-h*1.05),(.29,-h*.72)]))
    for s in(1,-1): a=loft([[(-.20*l,s*w*l*.93,-.02*l),(-.20*l,s*w*l*.93,.02*l),(-.19*l,s*w*l*.99,0)],[(-.08*l,s*w*l*1.12,-.05*l),(-.08*l,s*w*l*1.12,-.01*l),(-.08*l,s*w*l*1.18,-.03*l)]],'fish',sharp=0); L.append(a)
    b=join(L); put(mat='eye'); E=[]
    for s in(1,-1): e=lathe([(0,.0045),(.0070,.0030),(.0092,0),(0,0)],12,mat='eye',n=2); e.data.transform(stand((-.395*l,s*w*l*.50,h*l*.16),(-.25,s,.1))); p=lathe([(0,.0052),(.0042,.0044),(.0050,.0026),(0,.0020)],10,mat='onyxdark',n=1); p.data.transform(stand((-.395*l,s*w*l*.50,h*l*.16),(-.25,s,.1))); E+=[e,p]
    for s in(1,-1):                                                                 # the edge of the gill
        P=[Vector((-.265*l+.030*l*(1-q*q),s*w*l*(.90-.30*q*q),h*l*.62*q)) for q in[-1+2*j/10 for j in range(11)]]; E.append(tube(P,.0016,4,'gills'))
    put(mat='fish'); G_={k:[e for e in E if e['mat']==k] for k in('eye','onyxdark','gills')}; return [b]+[join(g) for g in G_.values()]
K=[fish(.38,.215,.085,0),fish(.44,.120,.075,0)]; PL=[[],[]]; n=0; LAY=[(58,.0,.66),(45,.055,.55),(30,.110,.42),(20,.160,.27)]; total=sum(a for a,_,_ in LAY); assert total==153
for cnt,z,rad in LAY:
    for i in range(cnt):
        q=rad*sqrt((i+.5)/cnt); a=i*2.39996+z*30; x,y=NX+RX*q*cos(a)*.98,NY+RY*q*sin(a)*.98; k=0 if R.random()<.66 else 1; s=R.uniform(.86,1.10)
        side=Matrix.Rotation(pi/2*R.choice((1,-1))+R.uniform(-.28,.28),4,'X'); PL[k].append(Matrix.Translation((x,y,land(x,y)+.045+z+R.uniform(-.008,.012)))@Matrix.Rotation(R.uniform(0,2*pi),4,'Z')@Matrix.Rotation(R.uniform(-.16,.16),4,'Y')@side@Matrix.Scale(s,4)); n+=1
print('FISH',n,len(PL[0]),len(PL[1]))
for parts,pl in zip(K,PL):
    for o in parts: again(o,pl)
# ---- 2: the fire of coals, with fish and bread
put(step=2,mat='stone',rise=True); F=Vector((1.45,-.72,0)); F.z=land(F.x,F.y)
for i in range(11): a=2*pi*i/11; rock(F+Vector((.25*cos(a),.25*sin(a),.035)),R.uniform(.10,.14),i+30,'stone',.25,.7,3)
put(mat='charcoal')
for i in range(60): a=R.uniform(0,6.3); q=.19*sqrt(R.random()); rock(F+Vector((q*cos(a),q*sin(a),.020+.018*R.random())),R.uniform(.025,.05),i+60,'charcoal',.3,.8,1)
put(mat='ember')
for i in range(34): a=R.uniform(0,6.3); q=.16*sqrt(R.random()); rock(F+Vector((q*cos(a),q*sin(a),.045)),R.uniform(.018,.035),i+160,'ember',.3,.7,1)
put(mat='bark')
for i in range(5): y=-.10+.05*i; tube([F+Vector((-.27,y,.098)),F+Vector((0,y+.004,.096)),F+Vector((.27,y-.003,.098))],.0062,7,'bark')
for x,y,a in((-.06,-.045,.25),(.05,.055,-.15)):
    for p in fish(.30,.20,.085,1): p.data.transform(Matrix.Translation(F+Vector((x,y,.120)))@Matrix.Rotation(a,4,'Z')@Matrix.Rotation(pi/2-.1,4,'X'))
put(mat='flour'); B=Vector((1.02,-1.12,0)); B.z=land(B.x,B.y)
for i in range(4):
    o=lathe([(0,0),(.060,.001),(.082,.007),(.086,.014),(.078,.021),(.050,.025),(0,.026)],40,(0,0,0),'flour',n=3)
    for v in o.data.vertices: p=v.co; v.co+=Vector((.004*NZ.noise((p.x*30,p.y*30,i)),.004*NZ.noise((p.x*30,p.y*30,i+5)),(.0035*NZ.noise((p.x*55,p.y*55,i)) if p.z>.008 else 0)))
    o.data.transform(Matrix.Translation(B+Vector(((-.085,.0),(.095,-.02),(.0,.115),(.01,.035))[i]).to_3d()+Vector((0,0,.012 if i<3 else .036)))@Matrix.Rotation(.09 if i==3 else 0,4,'X'))
put(mat='linen'); cloth(lambda u,v:Vector((B.x+(u-.5)*.46,B.y+.03+(v-.5)*.38,land(B.x+(u-.5)*.46,B.y+.03+(v-.5)*.38)+.006+.003*NZ.noise((u*6,v*6,1)))),40,34,.0022,'linen',1)
save('net')
