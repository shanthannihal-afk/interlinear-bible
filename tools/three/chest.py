"""The chest of Jehoiada for the repair of the Temple, 2 Kings 12:9-12 and 2 Chronicles 24:8-14: a hole is bored in its lid, the silver is
dropped through it, then counted and tied up in bags. There were no coins yet in the days of King Joash: silver was cut and weighed."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
new(); random.seed(12); R=random.Random(12); W,D,H,T=.92,.54,.56,.026
put(step=0,mat='wood',rise=True)
def board(w,d,h,at,mat='wood',b=.0035): o=box(w,d,h,at,b,2,mat); return o
Z0=.060; n=3; bh=(H-Z0)/n
for j in range(n):                                                                  # three boards to a side, held by pegs at the corners
    z=Z0+j*bh
    for s in(1,-1):
        board(W,T,bh-.0016,(0,s*(D/2-T/2),z)); board(D-2*T,T,bh-.0016,(0,0,0)).data.transform(Matrix.Translation((s*(W/2-T/2),0,z))@Matrix.Rotation(pi/2,4,'Z'))
board(W-2*T,D-2*T,T,(0,0,Z0+.004))
for sx in(1,-1):
    for sy in(1,-1):
        board(.058,.058,H-.006,(sx*(W/2-.024),sy*(D/2-.024),0),'cedar',.005)
        for j in range(n):
            for k in(.28,.72):
                z=Z0+(j+k)*bh; q=lathe([(0,0),(.0085,0),(.0078,.0030),(0,.0042)],12,mat='timber',n=2); q.data.transform(stand((sx*(W/2-.022),sy*(D/2+.0045),z),(0,sy,0))); q=lathe([(0,0),(.0085,0),(.0078,.0030),(0,.0042)],12,mat='timber',n=2); q.data.transform(stand((sx*(W/2+.0045),sy*(D/2-.022),z),(sx,0,0)))
for s in(1,-1):                                                                     # two rails underneath, and rope to carry it by
    P=catmull([(s*(W/2+.004),-.12,Z0+bh*2.2),(s*(W/2+.030),-.10,Z0+bh*2.0),(s*(W/2+.040),0,Z0+bh*1.72),(s*(W/2+.030),.10,Z0+bh*2.0),(s*(W/2+.004),.12,Z0+bh*2.2)],12); rope(P,.0095,11,'rope',strands=3,seg=7)
    for y in(-.12,.12): q=lathe([(0,0),(.018,0),(.016,.004),(0,.006)],18,mat='rope',n=2); q.data.transform(stand((s*(W/2),y,Z0+bh*2.2),(s,0,0)))
put(step=1,part='lid',rise=False); HX,HY=0,-.06; LZ=H; LW,LD=W+.05,D+.05              # the lid: three boards on two battens; the hole goes through the middle one
for j in range(3):
    d=LD/3; y=-LD/2+d*(j+.5); o=board(LW,d-.0016,T,(0,y,LZ))
    if j==1:
        HX,HY=0,y; c=lathe([(0,-.05),(.024,-.05),(.024,.08),(0,.08)],40,(0,y,LZ),'wood',n=0); cut(o,c)
        for q in o.data.polygons: q.use_smooth=False
        if o.data.has_custom_normals: active(o); bpy.ops.mesh.customdata_custom_splitnormals_clear(); o.select_set(False)
ho=lathe([(.0240,T+.0004),(.0262,T+.0006),(.0268,T-.0016),(.0236,T-.0030),(.0236,.0)],40,(HX,HY,LZ),'timber',n=0)
for s in(1,-1):
    board(.055,LD-.06,.020,(s*.30,0,LZ+T)); [lathe([(0,0),(.0065,0),(.0058,.0030),(0,.0040)],10,(s*.30,y,LZ+T+.020),'timber',n=2) for y in(-.20,-.10,0,.10,.20)]
put(step=2,part='',mat='silver')                                                    # the silver: cut bars, bits of rings and wire, lumps
def piece(k):
    if k==0: o=box(.030*R.uniform(.7,1.5),.012*R.uniform(.8,1.2),.007,(0,0,0),.0022,2,'silver'); rough(o,.0010,.012,R.random()*9)
    elif k==1: a=R.uniform(1.2,4.6); q=R.uniform(.010,.016); o=tube([(q*cos(t),q*sin(t),.0035+.002*sin(t*2)) for t in[a*i/12 for i in range(13)]],R.uniform(.0018,.0030),7,'silver')
    elif k==2: o=rock((0,0,.004),R.uniform(.012,.021),R.random()*99,'silver',.22,.55,2)
    else: P=[Vector((.012*sin(i*.9),.0048*i-.014,.003+.002*cos(i*1.7))) for i in range(7)]; o=tube(catmull(P,3),.0016,6,'silver')
    return o
def heap(kinds,place): 
    for k,n_ in kinds:
        o=piece(k); again(o,[place() for _ in range(n_)])
def top(x,y): return Z0+.215+.085*(1-(x/.44)**2)*(1-(y/.25)**2)+.007*sin(x*23+1)*sin(y*29)+.010*sin(x*9+y*12)
def inside():
    x,y=R.uniform(-.38,.38),R.uniform(-.19,.19); return Matrix.Translation((x,y,top(x,y)+R.uniform(-.006,.008)))@Matrix.Rotation(R.uniform(0,6.3),4,'Z')@Matrix.Rotation(R.uniform(-.7,.7),4,'X')@Matrix.Rotation(R.uniform(-.5,.5),4,'Y')
bed=cloth(lambda u,v:Vector(((u-.5)*(W-2*T),(v-.5)*(D-2*T),top((u-.5)*(W-2*T),(v-.5)*(D-2*T))-.006)),60,36,0,'silver'); rough(bed,.006,.03,4)
for _ in range(5): heap([(0,40),(1,44),(2,60),(3,26)],inside)
put(step=3,part='',rise=False)                                                      # counted and tied up in bags
def bag(x,y,k,mat,tilt=0,full=True):
    prof=[(0,0),(.055,.002),(.078,.020),(.084,.050),(.074,.085),(.045,.112),(.020,.126),(.018,.133),(.034,.150),(.046,.166),(.044,.1665),(.031,.151),(.012,.138),(0,.136)]; o=lathe(prof,60,mat=mat,n=5,sharp=0)
    for v in o.data.vertices:
        a=math.atan2(v.co.y,v.co.x); z=v.co.z/.166; f=(.10*max(0,z-.55)/.45+.02)*sin(a*9+2*sin(a*2+x*40)); v.co.x*=1+f; v.co.y*=1+f; v.co.z-=.006*max(0,sin(a*3+y*30))*(z>.9)
    L=[o]; r=.0195; L.append(rope([(r*cos(t),r*sin(t),.129+.0016*t/(2*pi)) for t in[2*pi*i/16 for i in range(49)]],.0026,14,'rope',seg=5)); L.append(tube(catmull([(r,0,.130),(r+.012,-.012,.118),(r+.020,-.030,.095),(r+.034,-.040,.070)],6),.0022,6,'rope'))
    for q in L: q.data.transform(Matrix.Translation((x,y,0))@Matrix.Rotation(R.uniform(0,6),4,'Z')@Matrix.Rotation(tilt,4,'X')@Matrix.Scale(k,4))
bag(-.30,-.43,1.15,'linen'); bag(-.11,-.46,1.0,'linen',.05); bag(-.215,-.60,.95,'linen',-.04)
S=(.20,-.50)                                                                        # a few pieces still to be counted
def out(): a=R.uniform(0,6.28); r=.085*sqrt(R.random()); return Matrix.Translation((S[0]+r*1.3*cos(a),S[1]+r*sin(a),.0005+.010*max(0,1-r/.05)))@Matrix.Rotation(R.uniform(0,6.3),4,'Z')
put(mat='silver'); heap([(0,10),(1,9),(2,11),(3,6)],out)
bpy.context.scene['lifts']=json.dumps({'lid':[0,.10,.34]})
save('chest')
