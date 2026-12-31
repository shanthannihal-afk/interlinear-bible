# Israel on the march, Numbers 10:11-36, 4:4-15 and 7:3-9: the Ark goes ahead; three tribes, the carts, three tribes, the holy things, three tribes, three tribes.
# Everything is at its true size; one man or woman stands for about 2,000 counted men.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from banners import *
from mathutils import noise as NZ
new(); R=random.Random(10); T_=lambda x,y,z=0,a=0,s=1: Matrix.Translation((x,y,z))@Matrix.Rotation(radians(a),4,'Z')@Matrix.Scale(s,4)
MARKS={}; EACH=2000; WIDE=5; STEP=1.75
# the way: it winds like an S towards the viewer; along(s) is the place s metres behind the Ark, and how far things there are turned
LANE,LONG=14.,34.; B=LANE/2; ARC=pi*B; LINES=5
def along(s,side=0.):
    leg=LONG+ARC; i=int(s//leg); t=s-i*leg; d=1 if i%2==0 else -1                  # d: the lane is walked towards +x (its head lies there) or back
    if t<=LONG: x=d*(LONG/2-t); y=i*LANE; h=(d,0.)
    else: a=(t-LONG)/B; x=d*(-LONG/2-B*sin(a)); y=i*LANE+B-B*cos(a); h=(d*cos(a),-sin(a))
    x+=-h[1]*side; y+=h[0]*side; return x,y,math.degrees(math.atan2(h[0],-h[1]))   # a figure faces -y; turned by this it looks along h
CY=(LINES-1)*LANE/2
def at(s,side=0.,z=.06,turn=0.,k=1.): x,y,a=along(s,side); return T_(x,y-CY,z,a+turn,k)
# 0 - the ground, the Ark with its bearers, the priests with the two silver trumpets, the cloud
put(step=0,mat='earth',rise=False)
def ground(u,v):
    x,y=(u-.5)*2,(v-.5)*2; r=max(abs(x),abs(y)); q=math.hypot(x,y) or 1; k=(r/q)*.35+.65+.05*NZ.noise((x*2.3,y*2.3,4)); return Vector((x*31*k*1.18,y*37*k*1.18,.02+max(0,NZ.noise((x*5,y*5,1))*.5+NZ.noise((x*15,y*15,2))*.3+.6)*max(0,min(1,(1-r)*7))*.05))
cloth(ground,56,56,0,'earth',62)
MANY=lambda n,s0,wide=WIDE,step=STEP: [(s0+(i//wide)*step+R.uniform(-.3,.3),((i%wide)-(wide-1)/2)*1.45+R.uniform(-.22,.22)) for i in range(n)]
WHO=dict(man1=('wool','redwool',None),man2=('goathair','wool',None),man3=('sand','goathair','wool'),woman1=('bluewool','wool','wool',False),woman2=('redwool','wool','linen',False),levite=('linen','linen','linen'),priest=('whitelinen','bluewool','whitelinen'))
CROWD={k:{} for k in WHO}
def one(who,step,M): CROWD[who].setdefault(step,[]).append(M)
def staff(M,step,h=1.75): STAFFS.setdefault(step,[]).append(M@T_(-.36,-.22))
STAFFS={}
def carried(s,L_,W_,H_,z,mat,step,top=None,men=4,extra=None):
    """Something holy under its cloths, on two poles on the shoulders of four men; z is where the poles are."""
    M=at(s); put(step=step,rise=False,mat=mat); P=1.05
    f=lambda u,v:0
    b=box(W_,L_,H_,(0,0,z-H_*.45),.05,3,mat); even(b,.16); rough(b,.018,.22,seed=int(s*7))
    n=28; hem=[]                                                                      # the cloth falls below the box in folds
    X=[(W_/2+.02)*c for c in (-1,1)]; ring=[]
    for i in range(n*4):
        a=i/(n*4)*4; k=int(a); t=a-k; x,y=[(-1+2*t,-1),(1,-1+2*t),(1-2*t,1),(-1,1-2*t)][k]; ring.append((x*W_/2,y*L_/2,i))
    m=len(ring); o=cloth(lambda u,v:Vector((ring[round(u*m)%m][0]*(1.03+.05*v+.05*v*sin(ring[round(u*m)%m][2]*1.1)),ring[round(u*m)%m][1]*(1.03+.04*v+.04*v*sin(ring[round(u*m)%m][2]*.9)),z+H_*.55-(H_+.16)*v)),m,4,.012,mat)
    L=[b,o]
    for sx in (1,-1): L.append(tube([(sx*(W_/2+.07),-L_/2-P,z),(sx*(W_/2+.07),L_/2+P,z)],.032,8,'wood'))
    if extra: L+=extra(z+H_*.55)
    for q in L: q.matrix_world=M@q.matrix_world
    for sx in (1,-1):
        for sy in (1,-1): one('levite',step,M@T_(sx*(W_/2+.07+.17),sy*(L_/2+.72)))
carried(2.6,1.125,.675,.675,1.42,'bluewool',0)
MARKS['ark']=at(2.6).to_translation()+Vector((0,-6.5,0)); LOOK=at(2.6).to_translation()+Vector((0,0,1.2))
for sx in (1,-1):
    M=at(-1.6,sx*1.15); one('priest',0,M); put(step=0,mat='silver',rise=False); t=tube([(0,-.13-.62*i/8,1.50+.20*i/8) for i in range(9)],lambda q:.009+.034*max(0,q-.72)**1.4*4.2,12,'silver'); t.matrix_world=M
one('man3',0,at(-.6,-3.2)); staff(at(-.6,-3.2),0)                                     # Moses
c0=at(-9.5).to_translation(); heaven(6.6,(1,0,45,51),49,(c0.x,c0.y,.3),3.1,'lowcloud','lowfire'); put(step=0,mat='earth',rise=False); MARKS['cloud']=Vector((1,0,56))
s=9.
def tribe(name,step,lead=False):
    """The banner in front, then the people of a tribe, as many as its number asks for."""
    global s
    men,cl,sg,mt=TRIBES[name]; n=round(men/EACH); k=1.25 if lead else 1.; put(step=step,rise=False); before=set(bpy.data.objects); banner(cl,sg,mt,1.9*k,2.3*k,4.5*k,.04*k,foot=1.0)
    M=at(s); x,y,_=along(s); flat=T_(x,y-CY,.06)                                        # the banners look to the viewer wherever the way turns
    for o in set(bpy.data.objects)-before: o.matrix_world=flat@o.matrix_world
    one('man1',step,M@T_(0,.25)); MARKS[name]=Vector((x,y-CY,5.2*k)); s+=2.0
    for a,b in MANY(n,s):
        w=R.choice(('man1','man1','man2','man2','man3','woman1','woman2')); Q=at(a,b,.06,R.uniform(-9,9),R.uniform(.93,1.04)); one(w,step,Q)
        if w.startswith('man') and R.random()<.4: staff(Q,step)
    s+=math.ceil(n/WIDE)*STEP+1.6
src=open(HERE+'/sea.py',encoding='utf-8').read(); exec(src[src.index('def ox():'):src.index('B=1.40;')]); put(step=2); OX=ox(); OX['mat']='hide'
def cart(M,step,load):
    """A covered ox-cart on two solid wheels, as on Egyptian reliefs of the peoples of the sea."""
    before=set(bpy.data.objects); put(step=step,rise=False,mat='timber')
    box(1.5,2.9,.09,(0,0,.86),.01,1,'timber')
    for sx in (1,-1):
        box(.07,2.9,.42,(sx*.72,0,.95),.01,1,'timber'); w=lathe([(0,-.05),(.60,-.05),(.62,0),(.60,.05),(0,.05)],28,mat='wood',n=0,sharp=40); w.data.transform(Matrix.Translation((sx*.98,.25,.62))@Matrix.Rotation(pi/2,4,'Y'))
        h=lathe([(0,-.13),(.11,-.13),(.11,.13),(0,.13)],14,mat='timber',n=0,sharp=40); h.data.transform(Matrix.Translation((sx*.98,.25,.62))@Matrix.Rotation(pi/2,4,'Y'))
    tube([(-1.0,.25,.62),(1.0,.25,.62)],.05,8,'timber'); tube([(0,-1.3,.86),(0,-4.2,1.18)],.055,8,'timber'); tube([(-.95,-3.55,1.42),(-.4,-3.55,1.36),(0,-3.55,1.40),(.4,-3.55,1.36),(.95,-3.55,1.42)],.05,8,'wood')
    cloth(lambda u,v:Vector((.80*cos(pi*u)*(1+.03*sin(v*14)),(v-.5)*3.0,1.32+(.92+.03*sin(v*21))*sin(pi*u)**.8)),14,12,.02,'redskin' if load=='g' else 'darkskin')
    if load=='m':
        for i in range(5): box(.09,3.6,.05,(-.45+i*.22,.2,1.42+.055*(i%3)),.004,1,'gold')
    else:
        for i in range(4): q=tube([(-.5+i*.33,-1.55,1.52+.1*(i%2)),(-.5+i*.33,1.55,1.52+.1*(i%2))],.14,10,('linen','purple','goathair','linen')[i])
    for o in set(bpy.data.objects)-before: o.matrix_world=M@o.matrix_world
    for sx in (1,-1): OXEN.append(M@T_(sx*.62,-3.0,0,0,.92))
OXEN=[]
for t in ('judah','issachar','zebulun'): tribe(t,1,t=='judah')
s+=3.4
for name,n,load in (('gershon',2,'g'),('merari',4,'m')):
    a=s
    for i in range(n): cart(at(s+1.6,0,.06),2,load); one('levite',2,at(s-2.2,1.75)); one('levite',2,at(s+1.4,-1.9)); one('levite',2,at(s+2.6,1.9)); s+=8.4
    MARKS[name]=at((a+s)/2-3).to_translation()+Vector((0,0,3.4))
s-=1.5
for t in ('reuben','simeon','gad'): tribe(t,3,t=='reuben')
s+=1.; a=s
carried(s+1.2,.9,.55,.8,1.30,'darkskin',4); carried(s+5.0,.55,.55,.95,1.34,'darkskin',4); carried(s+8.6,.5,.5,.85,1.30,'darkskin',4); carried(s+13.0,2.25,2.25,1.0,1.25,'darkskin',4); MARKS['kohath']=at(s+7).to_translation()+Vector((0,0,3.)); s+=17.5
for t in ('ephraim','manasseh','benjamin'): tribe(t,5,t=='ephraim')
for t in ('dan','asher','naphtali'): tribe(t,6,t=='dan')
print('LENGTH',s,'of',LINES*LONG+(LINES-1)*ARC)
q=OX; put(step=2); q['step']=2; again(q,OXEN)
for who,by in CROWD.items():
    coat,belt,head,*man=WHO[who]
    for o in folk(coat,belt,700,head,man=not man):
        for st,P in by.items(): c=o.copy(); bpy.context.scene.collection.objects.link(c); c['step']=st; again(c,P)
        bpy.data.objects.remove(o)
st_=tube([(0,0,0),(.01,.01,.9),(0,0,1.75)],.017,6,'wood')
for k,P in STAFFS.items(): c=st_.copy(); bpy.context.scene.collection.objects.link(c); c['step']=k; again(c,P)
bpy.data.objects.remove(st_)
json.dump({k:[round(c,2) for w in ([v,LOOK] if k=='ark' else [v]) for c in (w.x,w.z,-w.y)] for k,v in MARKS.items()},open(os.path.join(BUILD,'march.marks.json'),'w'))
save('march')
