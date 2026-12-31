# The camp of Israel round the tabernacle, Numbers 1:52-3:39. The entrance and Judah, in the east, are towards the viewer; north is to the right.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from banners import *
from mathutils import noise as NZ
new(); R=random.Random(12); T_=lambda x,y,z=0,a=0,s=1: Matrix.Translation((x,y,z))@Matrix.Rotation(radians(a),4,'Z')@Matrix.Scale(s,4)
MARKS={}; IN=74; EACH=1000
def tent(w,d,mat,h=2.4,eave=1.25):
    """A low tent of goats' hair on poles, open to the front."""
    f=lambda u,v:Vector(((u-.5)*w*(1+.06*sin(v*pi)),(v-.5)*d,eave+(h-eave)*(1-abs(2*v-1)**1.25)-.16*sin(u*pi*2)**2*(1-abs(2*v-1))-.10*(1-abs(2*u-1)**.5)*0))
    L=[cloth(f,4,6,.05,mat)]
    L.append(cloth(lambda u,v:Vector(((u-.5)*w,d/2+.10*v,eave*(1-v))),3,1,.04,mat))
    for s in (1,-1): L.append(cloth(lambda u,v:Vector((s*w/2,(u-.5)*d,(eave+(h-eave)*(1-abs(2*u-1)**1.25))*(1-v))),4,1,.04,mat))
    return join(L)
# 0 - the ground, the tabernacle and the cloud over it
put(step=0,mat='earth',rise=False)
SZ=140
def ground(u,v):
    x,y=(u-.5)*2,(v-.5)*2; r=max(abs(x),abs(y)); q=math.hypot(x,y) or 1; k=(r/q)*.35+.65+.05*NZ.noise((x*2.3,y*2.3,4)); p=NZ.noise((x*6,y*6,1))*.6+NZ.noise((x*17,y*17,2))*.3+.7
    return Vector((x*SZ*k*1.18,y*SZ*k*1.18,.04+max(0,p)*min(1,max(0,(r-.32)*7))*max(0,min(1,(1-r)*9))*.45))
o=cloth(ground,64,64,0,'earth',SZ*2)
Tb=bring('tabernacle',Matrix(),52000,step=0,part='',rise=False,alone=False); y0=min(v.co.y for o in Tb for v in o.data.vertices); y1=max(v.co.y for o in Tb for v in o.data.vertices); cy=(y0+y1)/2; print('TABERNACLE',y0,y1,min(v.co.x for o in Tb for v in o.data.vertices))
for o in Tb: o.data.transform(Matrix.Translation((0,-cy,.12)))
TY=6.75-cy                                                                          # the middle of the tent itself
heaven(20,(0,0,150,150),154,(0,TY,5.2),10,'cloud','pillarfire'); put(step=0,mat='earth',rise=False); MARKS['cloud']=(0,0,176)
MARKS['tabernacle']=(0,TY-2,9)
KIND=[tent(5.2,3.9,'goathair'),tent(4.6,3.6,'tentbrown',2.3),tent(5.6,4.1,'tentdark',2.55)]
for k in KIND: k['step']=-1
def field(n,step,at):
    """n tents at the places that at(i) gives, of the three kinds mixed."""
    G={0:[],1:[],2:[]}
    for i in range(n): x,y,a=at(i); G[R.choice((0,0,1,1,2))].append(T_(x+R.uniform(-.5,.5),y+R.uniform(-.45,.45),0,a+R.uniform(-9,9),R.uniform(.92,1.06)))
    for k,P in G.items():
        if P:
            q=KIND[k].copy(); bpy.context.scene.collection.objects.link(q); q['step']=step; q['rise']=True; again(q,P)
# 1 - the priests before the entrance, the clans of Levi on the three other sides
put(step=1,rise=True)
big=tent(7.6,5.4,'whitelinen',3.1,1.7); again(big,[T_(x,-46-abs(x)*.12,0,180+a) for x,a in ((-13,-8),(0,0),(13,8))]); MARKS['priests']=(0,-46,5)
for name,n,side in (('kohath',9,'s'),('gershon',8,'w'),('merari',6,'n')):
    rows=2; per=math.ceil(n/rows)
    def at(i):
        a=(i%per-(per-1)/2)*7.4; b=(i//per)*7.5
        return dict(s=(-36-b,a,-90),n=(36+b,a,90),w=(a,44+b,0))[side]
    field(n,1,at); MARKS[name]=dict(s=(-40,0,4),n=(40,0,4),w=(0,48,4))[side]
def stand(name,cl,sg,mt,x,y,k,step):
    put(step=step,rise=False); before=set(bpy.data.objects); banner(cl,sg,mt,10.*k,12.2*k,21*k,.2*k)
    for o in set(bpy.data.objects)-before: o.matrix_world=T_(x,y)@o.matrix_world
    MARKS[name]=(x,y,23.6*k)
stand('levi','levi','breast','b_gold',-19,-34,.62,1)
# 2 to 5 - three tribes on every side; the one that leads stands in the middle
SIDES=dict(e=(2,('issachar','judah','zebulun')),s=(3,('gad','reuben','simeon')),w=(4,('benjamin','ephraim','manasseh')),n=(5,('naphtali','dan','asher')))
for side,(step,three) in SIDES.items():
    for j,name in enumerate(three):
        men,cl,sg,mt=TRIBES[name]; n=round(men/EACH); per=8; mid=(j-1)*53
        def at(i):
            a=mid+((i%per)-(per-1)/2)*5.95; b=IN+4+(i//per)*6.1
            return dict(e=(a,-b,180),w=(a,b,0),s=(-b,a,90+180),n=(b,a,90))[side]
        put(step=step,rise=True); field(n,step,at); k=1.28 if j==1 else 1.; b=IN-7
        x,y=dict(e=(mid,-b),w=(mid,b),s=(-b,mid),n=(b,mid))[side]; stand(name,cl,sg,mt,x,y,k,step)
        # its name is written over its tents, one looks at its banner
        out=(IN+4+(math.ceil(n/per)-1)*3.05)/b; X,Y=dict(e=(x,y*out),w=(x,y*out),s=(x*out,y),n=(x*out,y))[side]; MARKS[name]=(X,Y,2,x,y,17*k)
for k in KIND: bpy.data.objects.remove(k)
# a few people, for the size
for who,(coat,belt,head,n) in dict(man=('wool','redwool',None,26),woman=('bluewool','wool','wool',22),priest=('whitelinen','bluewool','whitelinen',5)).items():
    put(step=1 if who=='priest' else 2,rise=False); P=[]
    for i in range(n):
        a=R.uniform(0,2*pi); r=R.uniform(58,65); x,y=(r*cos(a),r*sin(a)) if who!='priest' else (R.uniform(-9,9),R.uniform(-40,-30)); P.append(T_(x,y,.1,R.uniform(0,360)))
    for o in folk(coat,belt,700,head,man=who!='woman'): again(o,P)
json.dump({k:[round(c,2) for i in range(0,len(p),3) for c in (p[i],p[i+2],-p[i+1])] for k,p in MARKS.items()},open(os.path.join(BUILD,'camp.marks.json'),'w'))
save('camp')
