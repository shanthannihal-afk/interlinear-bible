# The tabernacle and its court, Exodus 26-27, 36-40: a tent of 30 x 10 x 10 cubits in a court of 100 x 50. The entrance (east) is towards the viewer.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
import json
new(); random.seed(5); C=CUBIT; W,L,H=10*C,30*C,10*C; TH=.11; b=1.5*C
# 0 - boards of acacia covered with gold, each on two sockets of silver, held by bars
put(step=0,mat='gold',rise=True)
bd=box(b-.012,TH,H-.10,(0,0,.10),.012,2,'gold'); P=[Matrix.Translation((s*(W/2+TH/2),b*(i+.5),0))@Matrix.Rotation(pi/2,4,'Z') for s in(1,-1) for i in range(20)]+[Matrix.Translation(((i-3.5)*b*(W+2*TH)/(8*b),L+TH/2,0))@Matrix.Diagonal(((W+2*TH)/(8*b),1,1,1)) for i in range(8)]; again(bd,P)
so=box(b/2-.02,.24,.13,(0,0,0),.018,2,'silver'); again(so,[M@Matrix.Translation((x*b/4,0,0)) for M in P for x in(1,-1)])
rg=tube([(.046*cos(a),0,.046*sin(a)) for a in[2*pi*i/18 for i in range(18)]],.011,6,'gold',closed=True,up=(0,1,0)); Z=(.62,1.42,2.25,3.10,3.92); Q=[]
for s in(1,-1):
    X=s*(W/2+TH+.045)
    for k,z in enumerate(Z):
        if k==2: continue
        tube([(X,.10+(L-.20)*i/2,z) for i in range(3)],.034,12,'gold'); Q+=[Matrix.Translation((X,b*(i+.5),z)) for i in range(20)]
for k,z in enumerate(Z): tube([(-W/2-.05+(W+.10)*i/2,L+TH+.045,z) for i in range(3)],.034,12,'gold'); Q+=[Matrix.Translation(((i-3.5)*(W+2*TH)/8,L+TH+.045,z))@Matrix.Rotation(pi/2,4,'Z') for i in range(8)]
again(rg,Q)
# 1 - the veil on four pillars, the screen on five
def pillar(h,mat,cap,foot,r=.085): return [lathe([(0,.10),(r*1.1,.10),(r,.16),(r*.94,h-.16),(r,h-.12)],24,mat=mat,n=0,sharp=50),lathe([(0,h-.13),(r*1.15,h-.13),(r*1.2,h-.10),(r*1.02,h-.08),(r*1.5,h-.01),(r*1.55,h),(0,h)],24,mat=cap,n=0,sharp=40),box(.30,.30,.12,(0,0,0),.02,2,foot)]
put(step=1,mat='yarn',rise=False); VY=20*C
for y,n,ft in((VY,4,'silver'),(.10,5,'bronze')):
    X=[(-.5+(i+.5)/n)*(W-.2) for i in range(n)]
    for o in pillar(H-.12,'gold','gold',ft): again(o,[Matrix.Translation((x,y+.14,0)) for x in X])
    tube([(-W/2+.02,y+.03,H-.16),(W/2-.02,y+.03,H-.16)],.018,8,'gold')
    cloth(lambda u,v,y=y:Vector(((u-.5)*(W-.03),y+.018*sin(u*W*11+.6*sin(v*3))*(.35+.65*v)-.05,H-.17-v*(H-.21))),150,30,.008,'yarn')['part']='cover' if y<1 else ''
for o in bpy.data.objects:
    if o['mat']=='yarn': grain(o,lambda c:(c.x,c.z,c.y*.2))
cherub=lambda k: relief(k,.22,'goldcloth')                                 # worked in gold thread, a little raised
ch=cherub(1.55); PL=[Matrix.Translation(((i-1)*1.42,VY-.085,.55+1.95*j)) for i in range(3) for j in range(2)]; put(step=1); 
# 2..4 - the coverings: linen with cherubim, goats' hair, rams' skins dyed red, and hides
def cover(off,low,y0,y1,mat,fold,step,seed,back,n=120):
    put(step=step,mat=mat,part='cover'); w=W/2+TH+.09+off; h=H+.03+off; r=.07+off
    S=[(-w,low)]+[(-w,low+(h-r-low)*i/9) for i in range(1,10)]+[(-w+r-r*cos(a),h-r+r*sin(a)) for a in(.4,.8,1.2,pi/2)]+[(-w+r+(2*w-2*r)*i/14,h) for i in range(1,15)]+[(w-r+r*sin(a),h-r+r*cos(a)) for a in(.4,.8,1.2,pi/2)]+[(w,h-r-(h-r-low)*i/9) for i in range(1,10)]; m=len(S)-1; D=[0]
    for a,b_ in zip(S,S[1:]): D.append(D[-1]+math.dist(a,b_))
    def f(u,v):
        j=round(v*m); x,z=S[j]; y=y0+(y1-y0)*u; k=max(0,(h-z)/h); e=fold*k*sin(y*7.5+seed+1.2*sin(y*1.7))+.03*k*NZ.noise((y*.8,z*.8,seed+(x>0)*5)); sag=-.045*max(0,1-(x/w)**2)*(1-off)*(1+.6*sin(y*2*pi/1.35)); jag=.05*NZ.noise((y*1.7,seed,2.0+(x>0))) if j in(0,m) else 0; return Vector((x+(e if x>0 else -e)*(abs(x)>w-.02),y+(.03*NZ.noise((x,z,seed)) if u in(0,1) else 0),z+(sag if z>h-.01 else 0)+jag))
    bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); V=[]
    for i in range(n+1):
        row=[]
        for j in range(m+1): v=bm.verts.new(f(i/n,j/m)); v[G]=(D[j],y0+(y1-y0)*i/n,0); row.append(v)
        V.append(row)
    for a,b_ in zip(V,V[1:]):
        for j in range(m): bm.faces.new((a[j],b_[j],b_[j+1],a[j+1]))
    o=mesh('cover',bm,mat,sharp=0); apply(o,'SOLIDIFY',thickness=.012,offset=0); Yb=y1
    if back: o=cloth(lambda u,v:Vector(((u-.5)*(2*w+.02),Yb+.02*(1-abs(2*u-1))+fold*1.1*v*sin(u*2*w*7+seed)+.02*v,h-.004-(h-back)*v)),110,16,.012,mat,2*w)
    for v in(): pass
    for i in range(1,round((y1-y0)/(4*C))):                       # the seams, every four cubits
        y=y0+(y1-y0)*i/round((y1-y0)/(4*C)); tube([f((y-y0)/(y1-y0),j/m)+(Vector((0,0,.010)) if 9<j<m-9 else Vector((.010*(1 if j>m/2 else -1),0,.004))) for j in range(m+1)],.007,5,mat,caps=False)
cover(0,1.0*C,-.30,L+TH+.10,'linen',.030,2,1,2.6); put(step=2,part='cover'); again(ch,PL)
for q in(1,): pass
for i in range(7): pass
cover(.035,.05,-.24,L+TH+.14,'goathair',.035,3,2,.05)
cover(.075,.85,-.15,L+TH+.18,'redskin',.022,4,3,1.0); cover(.115,1.15,-.05,L+TH+.22,'darkskin',.020,4,4,1.35)
w=W/2+TH+.09+.115
peg=lathe([(0,-.05),(.012,-.02),(.017,.20),(.026,.205),(.026,.235),(0,.24)],10,mat='bronze',n=0); E=[]
for s in(1,-1):
    for i in range(9): y=.35+i*(L-.5)/8; a=Vector((s*(w+.02),y,1.75)); e=Vector((s*(w+2.05),y+.05*sin(i*3),.12)); tube([a.lerp(e,t/8)-Vector((0,0,.10*4*(t/8)*(1-t/8))) for t in range(9)],.011,5,'rope'); E.append(stand(e-Vector((0,0,.12)),(s*.35,0,1)))
again(peg,E)
# 5 - inside: the ark behind the veil; the table, the lampstand and the altar of incense before it
put(step=5,part=''); 
for nm,x,y,t,most in(('ark',0,25.5*C,0,26000),('table',W/2-.62,14.5*C,pi/2,13000),('lampstand',-W/2+.60,14.5*C,pi/2,13000),('incense',0,18*C,0,10000)):
    for o in bring(nm,Matrix.Translation((x,y,0))@Matrix.Rotation(t,4,'Z'),most,skip=('smoke','ink','petal','leaf')): o['bake']='open'
# 6 - the court of linen hangings on sixty pillars, its gate, the altar and the laver
put(step=6,rise=False); XW,Y0,Y1=25*C,-50*C,50*C; hp=5*C; per=[]
for i in range(60):
    d=(i+.0)*5
    if d<50: q=(-25+d,-50,0)
    elif d<150: q=(25,-50+(d-50),pi/2)
    elif d<200: q=(25-(d-150),50,pi)
    else: q=(-25,50-(d-200),-pi/2)
    per.append((q[0]*C,q[1]*C,q[2]))
for o in pillar(hp+.06,'wood','silver','bronze',.055): again(o,[Matrix.Translation((x,y,0)) for x,y,a in per])
tubeP=tube([(0,0,0),(5*C/2,0,0),(5*C,0,0)],.016,8,'silver'); again(tubeP,[Matrix.Translation((x,y,hp-.03))@Matrix.Rotation(a,4,'Z') for x,y,a in per])
def hang(seed,mat): o=cloth(lambda u,v:Vector((u*5*C,-.075+.026*sin(u*24+seed+sin(v*2))*(.3+.7*v),hp-.05-.035*sin(pi*u)*(1-v)-v*(hp-.12))),46,10,0,mat,1); grain(o,lambda c:(c.x+seed,c.z,0)); return o
side=[(x,y,a) for i,(x,y,a) in enumerate(per) if not(3<=i<7)]
for k in range(3): again(hang(k*2.1,'linen'),[Matrix.Translation((x,y,0))@Matrix.Rotation(a,4,'Z') for x,y,a in side[k::3]])
again(hang(1.3,'yarn'),[Matrix.Translation((x,y-.02,0))@Matrix.Rotation(a,4,'Z') for x,y,a in per[3:7]])
line=tube([(0,-.05,hp-.02),(0,-.75,hp*.5-.05),(0,-1.45,.10)],.008,4,'rope'); again(line,[Matrix.Translation((x,y,0))@Matrix.Rotation(a,4,'Z') for x,y,a in per]); p2=peg.copy(); p2.data=peg.data.copy(); bpy.context.scene.collection.objects.link(p2); p2['step']=6; p2['part']=''; again(p2,[Matrix.Translation((x,y,0))@Matrix.Rotation(a,4,'Z')@Matrix.Translation((0,-1.45,0)) for x,y,a in per])
bring('altar',Matrix.Translation((0,-11.5,0)),20000); bring('laver',Matrix.Translation((0,-5.0,0)),9000,steps=(1,2,3))
sc=bpy.context.scene; sc['lifts']=json.dumps(dict(cover=[0,0,0])); sc['fades']=json.dumps(['cover'])
for o in bpy.data.objects:                                     # the boards are only seen when the coverings are off
    if o.type=='MESH' and o.get('part','')!='cover': o['bake']='open'
save('tabernacle')
