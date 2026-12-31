# The lampstand, Exodus 25:31-40 and 37:17-24: beaten out of one talent of pure gold. The Bible does not give its height; 1.35 m here.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); TOP=1.21; ARMS=(.165,.335,.505); R=.0135
put(step=0,mat='gold',rise=True)
lathe([(0,.0),(.196,.0),(.200,.004),(.200,.012),(.194,.018),(.186,.020),(.180,.026),(.172,.040),(.160,.047),(.150,.049),(.147,.056),(.130,.078),(.098,.098),(.068,.112),(.046,.132),(.033,.158),(.027,.185),(.030,.194),(.033,.200),(.030,.206),(.020,.212),(.0165,.225)],96,(0,0,.030),n=4)
for i in range(3):
    a=pi/2+2*pi*i/3; d=Vector((cos(a),sin(a),0)); P=catmull([d*.17+Vector((0,0,.040)),d*.196+Vector((0,0,.030)),d*.214+Vector((0,0,.012)),d*.236+Vector((0,0,.010)),d*.236+Vector((0,0,.028)),d*.222+Vector((0,0,.028))],6); tube(P,lambda t:.016-.007*t,16); lathe([(0,0),(.015,.0),(.019,.004),(.015,.009),(0,.011)],24,d*.218,n=3)
tube([(.153*cos(2*pi*i/160),.153*sin(2*pi*i/160),.082) for i in range(160)],.0026,6,closed=True)
bm=bmesh.new(); G=[]                                       # long leaves beaten round the foot
for i in range(9):
    t=i/8; w=.0205*(sin(pi*min(.985,.04+t*.95))**.7)*(1-.45*t); r=.150-.112*t**.8; z=.084+.100*t**1.35; G.append([bm.verts.new((u*w,-(r+.0052*(1-u*u)+(.0016 if u==0 else 0)),z+.004*(1-u*u))) for u in(-1,-.6,-.2,0,.2,.6,1)])
for a,b in zip(G,G[1:]):
    for j in range(6): bm.faces.new((a[j],a[j+1],b[j+1],b[j]))
lf=mesh('leaf',bm,sharp=0); copies(lf,[Matrix.Rotation(2*pi*i/18,4,'Z') for i in range(18)])
tube([(0,0,.22),(0,0,.5),(0,0,.8),(0,0,TOP+.01)],lambda t:R*1.18-.0014*t,28)
# 1 - six branches, three from each side
put(step=1)
def arc(r,s): return [Vector((s*r*sin(pi/2*i/36),0,TOP-r*cos(pi/2*i/36))) for i in range(37)]
def along_arm(r,s,t): a=pi/2*t; return Vector((s*r*sin(a),0,TOP-r*cos(a))),Vector((s*cos(a),0,sin(a)))
for r in ARMS:
    for s in(1,-1): tube(arc(r,s)+[Vector((s*r,0,TOP+.012))],R*.86,20)
# 2 - cups like almond blossoms, buds and flowers: three on each branch, four on the stem
put(step=2)
def bloom():
    a=knob(.0205,.026,10); b=cup(5,.0095,.0245,.034,.34,.45); b.data.transform(Matrix.Translation((0,0,.0235))); c=cup(5,.008,.0165,.026,.42,.8,40,8); c.data.transform(Matrix.Translation((0,0,.0245))@Matrix.Rotation(pi/5,4,'Z')); d=lathe([(R,-.006),(.0175,-.0045),(.0185,-.002),(.0165,.0005),(R,.001)],36,n=2); return join([a,b,c,d])
B=bloom(); M=[]
for r in ARMS:
    for s in(1,-1):
        L=pi/2*r; ts=(.30,.56,.82) if r>.2 else (.16,.46,.76)
        for t in ts: p,d=along_arm(r,s,t); M.append(stand(p,d,k=.92 if r>.2 else .80))
Z=[.262]+[TOP-r-.030 for r in reversed(ARMS)]              # a bud under each pair of branches, and one below them
M+=[Matrix.Translation((0,0,Z[0]))@Matrix.Scale(1.25,4)]+[Matrix.Translation((0,0,z+.052))@Matrix.Scale(1.05,4) for z in Z[1:]]
again(B,M)
K=knob(.0265,.036,12); again(K,[Matrix.Translation((0,0,z-.014)) for z in Z[1:]]+[Matrix.Translation((0,0,.405)),Matrix.Translation((0,0,.545))])
# 3 - the seven lamps, their snuffers and trays
put(step=3,rise=False)
hold=join([lathe([(R*.86,-.030),(.0165,-.024),(.019,-.016),(.013,-.010),(.0165,-.002),(.028,.006),(.0355,.012),(.0365,.0155),(.034,.017),(0,.0165)],48,n=4)]); X=[0]+[s*r for r in ARMS for s in(1,-1)]
again(hold,[Matrix.Translation((x,0,TOP+.012)) for x in X])
again(saucer(.043,.021),[Matrix.Translation((x,0,TOP+.0275)) for x in X])
def tongs(at,a):
    L=[]
    for s in(1,-1): P=catmull([(0,.075,.004),(s*.011,.05,.004),(s*.013,.0,.004),(s*.004,-.05,.004),(s*.010,-.075,.004),(s*.0025,-.092,.004)],8); L.append(tube(P,.0024,8,flat=.7))
    L.append(tube(catmull([(-.0,.075,.004),(-.012,.088,.004),(0,.099,.004),(.012,.088,.004),(0,.075,.004)],6),.0028,8)); o=join(L); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(a,4,'Z')@Matrix.Scale(1.35,4)); return o
lathe([(0,.0),(.070,.0),(.078,.004),(.090,.014),(.094,.0165),(.093,.018),(.088,.017),(.076,.008),(.068,.004),(0,.0035)],72,(.34,-.14,0),n=3); tongs((.34,-.14,.004),.7); tongs((.20,-.24,0),-.9)
# 4 - oil and light
put(step=4)
again(lathe([(.0,.0),(.034,.0),(.0355,.0006)],40,mat='oil',n=0),[Matrix.Translation((x,0,TOP+.0275+.0135)) for x in X])
wick=tube(catmull([(0,-.022,.012),(0,-.045,.0165),(0,-.0635,.0245)],5),.0021,8,'linen'); again(wick,[Matrix.Translation((x,0,TOP+.0275)) for x in X])
again(flame((0,-.0645,.0255),.034,.0058,(.0,-.002)),[Matrix.Translation((x,0,TOP+.0275)) for x in X])
save('lampstand')
