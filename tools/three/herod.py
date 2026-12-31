# The Temple as Herod rebuilt it, with its two courts. Measures in cubits from Mishnah Middot 2-5 and Yoma 5; the lower sides, the gold front, the steps outside, the
# gates and the colonnades from Josephus, War 5.190-227 and Antiquities 15.391-420. The entrance (east) is towards the viewer; south is on the left.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
new(); random.seed(70); C=CUBIT; S='whitestone'
def B(x0,x1,y0,y1,z0,z1,mat=S,bevel=0,open_=False):
    """A block given in cubits. Stone takes its courses from its place, so that they run through."""
    o=box(abs(x1-x0)*C,abs(y1-y0)*C,(z1-z0)*C,((x0+x1)/2*C,(y0+y1)/2*C,z0*C),bevel*C,1,mat)
    if mat in(S,'pavement','whitewash') and 'grain' in o.data.attributes: o.data.attributes.remove(o.data.attributes['grain'])
    if open_: o['bake']='open'
    return o
T_=lambda x,y,z,a=0,k=1: Matrix.Translation((x*C,y*C,z*C))@Matrix.Rotation(radians(a),4,'Z')@Matrix.Scale(k,4)
def plain(o):
    if 'grain' in o.data.attributes: o.data.attributes.remove(o.data.attributes['grain'])
    return o
HEL,LOW,IS,PR,FL=6,6,13.5,16,22                              # the levels: terrace, women's court, court of Israel, court of the priests, floor of the house
# ---------------------------------------------------------------- 0 - the ground, the fence with its warning, the steps and the terrace
put(step=0,mat=S,rise=True)
B(-97,97,-249,143,-.9,0,'pavement',.08)
for i in range(12): e=6-.5*i; B(-82.5-e,82.5+e,-231-e,126+e,i*.5,(i+1)*.5,S if i<11 else 'pavement')
XS,Y0S,Y1S=91.5,-240.5,135.5; pn=[]                          # the soreg: a lattice of stone three cubits high (Josephus), open in front of the gates
bar_=lambda a,b,w=.11: tube([Vector(a)*C,Vector(b)*C],w*C,4,S)
pn+=[plain(box(6*C,.42*C,.36*C,(0,0,0),0,1,S)),plain(box(6*C,.42*C,.30*C,(0,0,2.55*C),0,1,S))]
for k in range(6): pn+=[bar_((-3+k,0,.3),(-3+k+1,0,2.6)),bar_((-3+k+1,0,.3),(-3+k,0,2.6))]
pn=plain(join(pn)); po=plain(join([box(.8*C,.8*C,3.0*C,(0,0,0),0,1,S),box(1.0*C,1.0*C,.22*C,(0,0,3.0*C),0,1,S)])); PN=[];PO=[]
def run(a,b,gaps,at):
    n=round((b-a)/6); d=(b-a)/n
    for i in range(n+1): PO.append(at(a+i*d))
    for i in range(n):
        m=a+(i+.5)*d
        if not any(abs(m-g)<6.5 for g in gaps): PN.append(at(m)@Matrix.Scale(d/6,4,(1,0,0)))
SG,WG=(-148,-40,14,60),(-148,-40,14,60)                      # the gates of the two long sides, as places along y
run(-XS,XS,(0,),lambda t:T_(t,Y0S,0)); run(-XS,XS,(),lambda t:T_(t,Y1S,0)); run(Y0S,Y1S,SG,lambda t:T_(-XS,t,0,90)); run(Y0S,Y1S,WG,lambda t:T_(XS,t,0,90)); again(pn,PN); again(po,PO)
sl=plain(join([box(2.1*C,.30*C,1.5*C,(0,0,1.25*C),.02,1,S)])); tx=[]      # slabs with the warning in Greek letters, as the one that was found
TEXT=('ΜΗΘΕΝΑΑΛΛΟΓΕΝΗΕΙΣΠΟ','ΡΕΥΕΣΘΑΙΕΝΤΟΣΤΟΥΠΕ','ΡΙΤΟΙΕΡΟΝΤΡΥΦΑΚΤΟΥΚΑΙ','ΠΕΡΙΒΟΛΟΥΟΣΔΑΝΛΗ','ΦΘΗΕΑΥΤΩΙΑΙΤΙΟΣΕΣ','ΤΑΙΔΙΑΤΟΕΞΑΚΟΛΟΥ','ΘΕΙΝΘΑΝΑΤΟΝ')
for i,l in enumerate(TEXT): tx.append(print_(l,.075,Matrix.Translation((0,-.16*C,(2.55-.185*i)*C))@Matrix.Rotation(pi/2,4,'X'),'redpaint',res=0))
tx=join(tx); SL=[T_(s*9.5,Y0S-.40,0) for s in(1,-1)]+[T_(-XS-.40,g+s*9.5,0,-90) for g in SG for s in(1,-1)]+[T_(XS+.40,g+s*9.5,0,90) for g in WG for s in(1,-1)]; again(sl,SL); again(tx,SL)
# ---------------------------------------------------------------- 1 - the house: white stones on new foundations
def niche(o,at,w,h,d,axis,side):
    """A window: narrow outside, with a stepped frame."""
    x,y,z=at
    for k,(e,q) in enumerate(((0,d),(.35,.45),(.7,.22))):
        if axis=='x': c=b3(x-q,x+q,y-w/2-e,y+w/2+e,z-e*.6,z+h+e)
        else: c=b3(x-w/2-e,x+w/2+e,y-q,y+q,z-e*.6,z+h+e)
        cut(o,c)
def b3(x0,x1,y0,y1,z0,z1): return box((x1-x0)*C,(y1-y0)*C,(z1-z0)*C,((x0+x1)/2*C,(y0+y1)/2*C,z0*C),0,1,S)
put(step=1); G=100; TOP=112; WING=76
B(-50,50,0,16,PR-2.5,FL,open_=True); B(-35,35,16,100,PR-2.5,FL,open_=True)
z=PR; y=-21                                                 # twelve steps, half a cubit each, with landings (Middot 3:6)
for i,t in enumerate((1,1,3,1,1,3,1,1,3,1,1,4)): B(-22,22,y,.2,z,z+.5,'whitemarble',.04); z+=.5; y+=t
for s in(1,-1): B(s*22,s*23.6,-21.8,0,PR,PR+1.6,S,.08); B(s*22,s*23.6,-14,0,PR+1.6,PR+3.6,S,.08); B(s*22,s*23.6,-7,0,PR+3.6,PR+6.4,S,.08)
o=B(-50,50,0,5,FL,TOP,open_=True); cut(o,b3(-10,10,-1,6,FL-1,FL+40)); plain(o)            # the front, 100 cubits wide and high; its gate 20 x 40, without doors
for s in(1,-1):
    o=B(s*45,s*50,5,16,FL,TOP); B(s*25,s*28,5,16,FL,TOP-2)
o=B(-50,50,16,22,FL,TOP,open_=True); cut(o,b3(-5,5,15,23,FL-1,FL+20)); cut(o,b3(-9.99,9.99,20.9,23,FL-1,FL+40)); plain(o)   # the wall of the hall, its gate 10 x 20
B(-50,50,5,16,TOP-2,TOP)
o=B(-35,-10,22,83,FL,WING,open_=True)
for f in range(3):
    for i in range(8): niche(o,(-35,27+i*7.6,FL+7+f*17),1.3,4.6,1.4,'x',-1)
plain(o)
o=B(-35,35,83,100,FL,WING,open_=True)
for f in range(3):
    for i in range(7): niche(o,((i-3)*8.6,100,FL+7+f*17),1.3,4.6,1.4,'y',1)
plain(o)
put(part='near'); o=B(10,35,22,83,FL,WING)
for f in range(3):
    for i in range(8): niche(o,(35,27+i*7.6,FL+7+f*17),1.3,4.6,1.4,'x',1)
plain(o); put(part='')
for y0,y1 in((22,24.5),(34,37),(46.5,49.5),(59,62),(71.5,74.5),(80.5,83)): B(16,22,y0,y1,FL,FL+5,open_=True)      # what stays of the small rooms when the house is opened: five beside one another (Middot 4:3)
B(10,16,22,83,FL,FL+5,open_=True); B(22,27,22,83,FL,FL+5,open_=True); B(30,35,22,83,FL,FL+5,open_=True)
# ---------------------------------------------------------------- 2 - the upper room and the roof with its spikes
put(step=2,part='near'); o=B(-16,16,22,95,FL+40.6,TOP)
for s in(1,-1):
    for i in range(8): niche(o,(s*16,29+i*8.4,FL+68),1.5,6,1.4,'x',s)
for i in range(3): niche(o,((i-1)*8,95,FL+68),1.5,6,1.4,'y',1)
plain(o); B(-10,10,22,83,FL+40,FL+40.6,'cedar')
put(part='')
def merlon(k=1):
    L=[box(w*C*k,.9*C*k,h*C*k,(0,0,z0*C*k),0,1,S) for w,h,z0 in((2.2,.95,0),(1.45,.85,.95),(.72,.8,1.8))]; return plain(join(L))
me=merlon(); ME={'':[], 'near':[]}
def crown(x0,x1,y0,y1,z,part='',sides='nsew',step=2.9):
    for sd in sides:
        a,b=(x0,x1) if sd in'ew' else(y0,y1); n=max(1,round((b-a)/step)); 
        for i in range(n+1):
            t=a+.75+(b-a-1.5)*i/n
            ME[part].append(T_(t,y0+.45,z) if sd=='e' else T_(t,y1-.45,z) if sd=='w' else T_(x1-.45,t,z,90) if sd=='n' else T_(x0+.45,t,z,90))
crown(-50,50,0,22,TOP); crown(-35,-16,22,100,WING,sides='sw'); crown(-16,35,22,100,WING,sides='w'); crown(-16,16,22,95,TOP,'near','nsw'); crown(-35,35,22,100,WING,'near','n')
again(me,ME['']); mn=twin_=me.copy(); mn.data=me.data.copy(); bpy.context.scene.collection.objects.link(mn); mn['part']='near'; again(mn,ME['near'])
def ledge(x0,x1,y0,y1,z,out=.7,h=1.0,mat=S,sides='nsew'):
    for sd in sides:
        if sd=='e': B(x0-out,x1+out,y0-out,y0+.1,z,z+h,mat,.12)
        if sd=='w': B(x0-out,x1+out,y1-.1,y1+out,z,z+h,mat,.12)
        if sd=='s': B(x0-out,x0+.1,y0-out,y1+out,z,z+h,mat,.12)
        if sd=='n': B(x1-.1,x1+out,y0-out,y1+out,z,z+h,mat,.12)
ledge(-50,50,0,22,TOP-2,1.0,1.5,'gold'); ledge(-35,35,22,100,WING-1.8,.7,1.2,sides='sw'); put(part='near'); ledge(-16,16,22,95,TOP-2,.8,1.4,'gold','nsw'); ledge(-35,35,22,100,WING-1.8,.7,1.2,sides='n')
sp=lathe([(0,1.0*C),(.05*C,.35*C),(.10*C,0)],8,mat='gold',n=0,sharp=0); again(sp,[T_(x,y,TOP+(2.6 if abs(x)>14 else 0)) for y in[24+i*3 for i in range(24)] for x in(-15.5,-9,-3,3,9,15.5)]); put(part='')                   # spikes of gold against the birds (War 5.224)
s2=lathe([(0,1.6*C),(.07*C,.5*C),(.13*C,0)],8,mat='gold',n=0,sharp=0); again(s2,[T_(-48.6+i*2.95*33/33,.5,TOP+2.6) for i in range(34)])
# ---------------------------------------------------------------- 3 - the front: pillars, plates of gold, beams of oak, the doors, the vine of gold and the curtain
put(step=3,mat='whitemarble')
def pillar(h,r,mat='whitemarble',cap='whitemarble',seg=28,leaves=8):
    """A pillar with a capital of two rows of leaves; h and r in metres. Returns shaft and capital."""
    H=2.3*r; sh=join([box(2.7*r,2.7*r,.35*r,(0,0,0),0,1,mat),lathe([(1.32*r,.35*r),(1.36*r,.50*r),(1.28*r,.64*r),(1.10*r,.70*r),(1.16*r,.84*r),(1.04*r,.95*r),(r,1.1*r),(.985*r,h*.45),(.86*r,h-H-.12*r),(.93*r,h-H-.06*r),(.86*r,h-H)],seg,mat=mat,n=0,sharp=50)])
    L=[lathe([(.86*r,h-H),(.88*r,h-.9*r),(1.12*r,h-.35*r),(1.2*r,h-.30*r),(0,h-.30*r)],seg,mat=cap,n=0,sharp=40),box(2.55*r,2.55*r,.30*r,(0,0,h-.30*r),0,1,cap)]
    for row_,(z0,l,o_) in enumerate(((h-H,1.05*r,0),(h-H,1.75*r,.5))):
        for i in range(leaves):
            a=2*pi*(i+o_)/leaves; d=Vector((cos(a),sin(a),0)); P=[d*(r*(.90+.10*t+.42*max(0,t-.62)))+Vector((0,0,z0+l*(t if t<.86 else .86-(t-.86)*.55))) for t in(0,.3,.6,.86,1.0)]; L.append(feather(P,.62*r,(-sin(a),cos(a),0),4,cap,.35,.05))
    return sh,join(L)
PX=(-42,-16,16,42); sh,cp=pillar(74*C,2.7*C,'whitemarble','gold',36,10); again(sh,[T_(x,-.6,FL) for x in PX]); again(cp,[T_(x,-.6,FL) for x in PX])
B(-49.6,49.6,-2.6,.1,FL+74,FL+77,'whitemarble',.15); B(-49.2,49.2,-1.6,.1,FL+77,FL+82.5,'gold',.12); B(-50.2,50.2,-3.2,.1,FL+82.5,FL+84,'whitemarble',.2)
ro_=join([lathe([(0,.5*C),(.55*C,.32*C),(.62*C,0)],14,n=2,sharp=0,mat='gold')]+[feather([Vector((cos(a)*r*C,sin(a)*r*C,(.1+.25*sin(r*1.7))*C)) for r in(.5,1.1,1.75)],.75*C,(-sin(a),cos(a),0),3,'gold',.25,.05) for a in[2*pi*k/8 for k in range(8)]]); again(ro_,[T_(-46+i*4.6,-1.6,FL+79.8)@Matrix.Rotation(pi/2,4,'X') for i in range(21)])
def plate(w,h):
    a=box(w*C,.16*C,h*C,(0,-.08*C,0),.05*C,1,'gold'); b=box((w-.9)*C,.14*C,(h-.9)*C,(0,-.20*C,.45*C),.09*C,2,'gold'); return join([a,b])
pl=plate(3.9,4.9); again(pl,[T_(s*(21+i*4),-.02,FL+1.2+j*5) for s in(1,-1) for i in range(5) for j in range(14)]+[T_((i-2.5)*4,-.02,FL+53+j*5) for i in range(6) for j in range(4)])
p2=plate(2.6,4.9); again(p2,[T_(s*47.2,-.02,FL+1.2+j*5) for s in(1,-1) for j in range(14)])
for i in range(5): B(-11-i,11+i,-.75,.4,FL+40+2*i,FL+41+2*i,'wood',.12)                                          # five beams of oak, each longer than the one below it, a course of stone between (Middot 3:7)
for s in(1,-1): B(s*10,s*11.4,-.7,.2,FL,FL+40,'gold',.12)
door=[box(5*C,.35*C,19.8*C,(2.5*C,0,0),.05*C,1,'gold')]; 
for j in range(5):
    for f in(1,-1): door.append(box(3.9*C,.16*C,3.1*C,(2.5*C,f*.22*C,(.6+j*3.85)*C),.10*C,2,'gold'))
for j in range(6):
    for i in range(4): door.append(lathe([(0,.14*C),(.14*C,.09*C),(.18*C,0)],8,(0,0,0),'gold',n=0,sharp=0)); door[-1].data.transform(Matrix.Translation(((.6+i*1.27)*C,-.17*C,(.3+j*3.85)*C))@Matrix.Rotation(pi/2,4,'X'))
door=join(door); door['bake']='open'; again(door,[T_(-5,20.6,FL+.1,82),T_(5,20.6,FL+.1,98)]); ym=16                        # the doors stand open, turned into the house
for s in(1,-1): B(s*5,s*6.2,15.4,16.05,FL,FL+21,'gold',.1)
B(-7,7,15.3,16.05,FL+20,FL+21.6,'gold',.12); w3=plate(3.9,4.9); again(w3,[T_(s*(9.2+i*4),16,FL+.6+j*5) for s in(1,-1) for i in range(4) for j in range(16)]+[T_((i-.5)*4,16,FL+34+j*5) for i in range(2) for j in range(9)])
def curtain(u,v):                                                                              # the Babylonian curtain, drawn to the south side
    x=-6.4+7.6*u; f=.75*sin(u*2*pi*8)*(.55+.45*v); return Vector((x*C,(14.6+f)*C,(FL+20.6-20.2*v)*C))
o=cloth(curtain,150,22,.02,'yarn'); grain(o,lambda c:(c.x*2.1,c.z*.6,0)); tube([Vector((x*C,14.6*C,(FL+20.8)*C)) for x in(-7.6,0,7.6)],.22*C,10,'gold')
# the golden vine over the gate of the hall; every leaf, berry and cluster was somebody's gift (Middot 3:8)
for s in(1,-1): tube([Vector((s*7.9*C,12.6*C,z*C)) for z in(FL,FL+13,FL+27)],.30*C,12,'gold')
tube([Vector((x*C,12.6*C,(FL+27)*C)) for x in(-9.4,0,9.4)],.28*C,12,'gold')
VN=[]; R=random.Random(8)
for s in(1,-1): VN.append(catmull([(s*(7.9+.5*sin(i*1.9)),12.6-.45*cos(i*1.9),FL+i*1.8) for i in range(16)],5))
for k in range(3): VN.append(catmull([(-9.4+i*1.35,12.4-.4*sin(i*1.3+k*2),FL+27.3+k*.8+.8*sin(i*.9+k*2.1)) for i in range(15)],5))
for P in VN: tube([p*C for p in P],lambda t:(.20-.07*t)*C,7,'gold')
lf=bmesh.new(); ang=[-90,-52,-28,4,28,58,90,122,152,176,208,232]; rad=[.10,.62,.52,.98,.60,.80,1.1,.80,.60,.98,.52,.62]; c0=lf.verts.new((0,-.10*C,.18*C)); V=[lf.verts.new((cos(radians(a))*r*C*.8,0,sin(radians(a))*r*C*.8+.25*C)) for a,r in zip(ang,rad)]
for i in range(12): lf.faces.new((c0,V[i],V[(i+1)%12]))
lf=mesh('leaf',lf,'gold',sharp=0); LF=[]
for P in VN:
    for p in P[2::2]:
        q=p+Vector((R.uniform(-.7,.7),-.42,R.uniform(-.7,.6))); LF.append(Matrix.Translation(q*C)@Matrix.Rotation(R.uniform(-.9,.9),4,'Y')@Matrix.Rotation(R.uniform(-.5,.5),4,'Z')@Matrix.Scale(R.uniform(.8,1.25),4))
again(lf,LF); be=lathe([(0,.30*C),(.21*C,.21*C),(.30*C,0),(.21*C,-.21*C),(0,-.30*C)],8,mat='gold',n=0,sharp=0); MB=[]                # clusters as tall as a man (War 5.210)
for r_ in range(7):
    n=(5,6,6,5,4,3,1)[r_]; w=(.62,.80,.78,.64,.46,.28,0)[r_]
    for i in range(n): a=2*pi*(i+.5*(r_%2))/n; MB.append(Matrix.Translation((cos(a)*w*C,sin(a)*w*C*.8,-(.35+r_*.50)*C)))
cl=copies(be,MB); again(cl,[T_(x,12.0,FL+26.7+dz) for x,dz in((-8.6,.4),(-6.7,0),(-4.9,.5),(-3.1,-.1),(-1.2,.4),(.7,0),(2.6,.5),(4.4,-.1),(6.2,.4),(8.3,0))]+[T_(s*8.6,12.0,FL+z) for s in(1,-1) for z in(9,17.5)])
# ---------------------------------------------------------------- 4 - inside: gold, the lampstand, the table, the altar of incense, two curtains and an empty room
put(step=4,mat='gold')
def skin(x0,x1,y0,y1,z0,z1,part=''): put(part=part); o=B(x0,x1,y0,y1,z0,z1,'gold',0,True); even(o,3); put(part=''); return o
skin(-10,-9.9,22,83,FL+.1,FL+40); skin(-10,10,82.9,83,FL+.1,FL+40); skin(9.9,10,22,83,FL+.1,FL+40,'near'); fl_=B(-10,10,22,83,FL,FL+.1,'gold',0,True); even(fl_,1.1)
ip=plate(3.6,4.7); ip['bake']='open'; again(ip,[T_(-9.9,24.2+i*4,FL+.4+j*5,90) for i in range(9) for j in range(8)]+[T_(-9.9,65.2+i*4,FL+.4+j*5,90) for i in range(5) for j in range(8)]+[T_((i-2)*4,82.9,FL+.4+j*5) for i in range(5) for j in range(8)])
for nm,x,y,most,skip,a,k in(('lampstand',-6.3,52,12000,('smoke',),90,1.25),('table',6.3,52,9000,('smoke',),90,1),('incense',0,46,9000,(),0,1)):
    for o in bring(nm,T_(x,y,FL+.1,a,k),most,skip=skip): o['bake']='open'
def veil(x0,x1,y,fold_):                                                                       # two curtains a cubit apart; one is folded back on the south side, the other on the north (Yoma 5:1)
    def f(u,v):
        x=x0+(x1-x0)*u; w=.10*sin(u*2*pi*17+.7*sin(v*3))*(.4+.6*v); return Vector((x*C,(y+w)*C,(FL+39.7-39.4*v)*C))
    o=cloth(f,110,16,.03,'yarn'); grain(o,lambda c:(c.x*1.1,(c.z-FL*C-9)*1.1,0)); o['bake']='open'
    o=cloth(lambda u,v:Vector(((fold_+(-1 if fold_<0 else 1)*(-1.1*abs(sin(u*pi*3))))*C,(y+.2+.5*u)*C,(FL+39.7-39.4*v)*C)),24,8,.03,'yarn'); grain(o,lambda c:(c.y*2,(c.z-FL*C-9)*1.1,0)); o['bake']='open'
veil(-7.6,9.9,62.0,-7.6); veil(-9.9,7.6,63.4,7.6)
for y in(62,63.4): o=tube([Vector((x*C,y*C,(FL+39.8)*C)) for x in(-9.9,0,9.9)],.2*C,8,'gold'); o['bake']='open'
o=rock((0,73*C,(FL+.02)*C),1.5,5,'stone',.18,.15,3); o['bake']='open'                 # the inmost room was empty; in it a low stone, three fingers high (Yoma 5:2)
# ---------------------------------------------------------------- 5 - the great altar with its ramp, the laver, the place of slaughter
put(step=5,mat='whitewash',part=''); AY=-38; 
def A(e,z0,z1): B(-e,e,AY-e,AY+e,PR+z0,PR+z1,'whitewash',.10)
A(16,0,1); A(15,1,6); A(14,6,9); B(-15.04,15.04,AY-15.04,AY+15.04,PR+4.85,PR+5.05,'redpaint',.02)            # a cubit, five, three; the red line half way up; and the horns
for sx in(1,-1):
    for sy in(1,-1): B(sx*13,sx*14,AY+sy*13,AY+sy*14,PR+9,PR+10,'whitewash',.08)
bm=bmesh.new(); n=32; rows=[[bm.verts.new(((-14-32*i/n)*C,(AY-8+4*k)*C,(PR+9-9*i/n)*C)) for k in range(5)] for i in range(n+1)]; ed=[[bm.verts.new(((-14-32*i/n)*C,(AY+q)*C,PR*C)) for i in range(n+1)] for q in(-8,8)]
for a,b_ in zip(rows,rows[1:]):
    for k in range(4): bm.faces.new((a[k],a[k+1],b_[k+1],b_[k]))
for q,E_ in((0,ed[0]),(4,ed[1])):
    for i in range(n):
        v=[rows[i][q],rows[i+1][q],E_[i+1],E_[i]]; bm.faces.new(v)
o=mesh('ramp',bm,'whitewash',sharp=20); o['bake']='open'
B(-11.6,11.6,AY-11.6,AY+11.6,PR+9,PR+9.16,'charcoal',.03); R=random.Random(4); lg=lathe([(0,-1.6*C),(.17*C,-1.6*C),(.19*C,0),(.16*C,1.6*C),(0,1.6*C)],8,mat='timber',n=0,sharp=40); LG=[]      # the wood laid in order, and three fires
for cx,cy,q in((-4,4,6),(5,-4,4),(-5,-5,3)):
    for l in range(q):
        for i in range(5): a=90*(l%2); d=(i-2)*.72; LG.append(T_(cx+(d if l%2==0 else 0),AY+cy+(d if l%2 else 0),PR+9.36+l*.36)@Matrix.Rotation(pi/2,4,'X' if l%2==0 else 'Y')@Matrix.Rotation(R.uniform(-.05,.05),4,'X'))
    for i in range(9): flame((Vector((cx+R.uniform(-1.3,1.3),AY+cy+R.uniform(-1.3,1.3),PR+9.2+q*.36))*C),R.uniform(.9,1.9)*(1 if q>4 else .65),R.uniform(.16,.30),(R.uniform(-.1,.1),R.uniform(-.1,.1)),'fire' if i%3 else 'fire2',.05,R.uniform(0,6))
again(lg,LG)
bring('laver',T_(-30,-11,PR,0,1.5),16000)
rg=tube([(.55*C*cos(a),0,(.42+.55*sin(a))*C) for a in[2*pi*i/14 for i in range(14)]],.07*C,5,'iron',closed=True); again(rg,[T_(25+i*4,AY-13+j*8.5,PR) for i in range(6) for j in range(4)])           # rings in the floor to hold the animals, north of the altar (Middot 3:5)
sp_=join([lathe([(0,0),(.75*C,0),(.75*C,.3*C),(.55*C,.4*C),(.5*C,4*C),(.7*C,4.3*C),(.7*C,4.6*C),(0,4.6*C)],14,mat='whitemarble',n=0,sharp=40)]); again(sp_,[T_(56,AY-14+i*4,PR) for i in range(8)]); B(55.3,56.7,AY-15,AY+15,PR+4.6,PR+5.9,'cedar',.08)
hk=tube([Vector(p)*C for p in((0,0,0),(-.35,0,-.05),(-.5,0,-.3),(-.38,0,-.55),(-.15,0,-.5))],.05*C,5,'iron'); again(hk,[T_(55.3,AY-13.4+i*1.35,PR+5.0+dz) for i in range(20) for dz in(0,.7)])
tb=join([box(2.2*C,1.3*C,.22*C,(0,0,1.75*C),.03,1,'whitemarble')]+[box(.25*C,.25*C,1.75*C,(x*C,y*C,0),0,1,'whitemarble') for x in(-.9,.9) for y in(-.45,.45)]); again(tb,[T_(52,AY-12+i*8,PR,90) for i in range(4)])
# ---------------------------------------------------------------- 6 - the inner court: its walls, gates, colonnades and the gate of Nicanor
put(step=6,mat=S)
B(-72.5,72.5,-63.5,116,HEL,PR,'pavement'); B(-72.5,72.5,-81,-63.5,HEL,IS,'pavement'); B(-66,66,-65,-63.4,IS,IS+1,S,.06)
for i in range(3): B(-66,66,-64.6+i*.5,-63.2,IS+1+i*.5,IS+1.5+i*.5,'whitemarble',.03)
WT=38.5
def wall(x0,x1,y0,y1,z0,z1,gaps,axis,w=10,h=20,zf=PR):
    o=B(x0,x1,y0,y1,z0,z1)
    for g in gaps: cut(o,b3(x0-1,x1+1,g-w/2,g+w/2,zf-(0 if zf>z0 else 1),zf+h) if axis=='y' else b3(g-w/2,g+w/2,y0-1,y1+1,zf-(0 if zf>z0 else 1),zf+h))
    return plain(o)
IG=(-40,14,60)
for s in(1,-1):
    wall(min(s*67.5,s*72.5),max(s*67.5,s*72.5),-81,116,HEL,WT,IG,'y'); crown(min(s*67.5,s*72.5),max(s*67.5,s*72.5),-81,116,WT,sides='n' if s>0 else 's'); ledge(min(s*67.5,s*72.5),max(s*67.5,s*72.5),-81,116,WT-1.6,.5,.9,sides='n' if s>0 else 's')
wall(-67.5,67.5,111,116,HEL,WT,(-24,24),'x',6,12); crown(-67.5,67.5,111,116,WT,sides='w'); ledge(-72.5,72.5,111,116,WT-1.6,.5,.9,sides='w')
o=wall(-67.5,67.5,-81,-76,HEL,WT,(0,),'x',10,20,IS); crown(-67.5,67.5,-81,-76,WT,sides='e'); ledge(-67.5,67.5,-81,-76,WT-1.6,.5,.9,sides='e')
def leaf(w,h,mat):
    L=[box(w*C,.34*C,h*C,(w/2*C,0,0),.05*C,1,mat)]
    for j in range(5):
        for f in(1,-1): L.append(box((w-1)*C,.16*C,(h/5-.8)*C,(w/2*C,f*.21*C,(.45+j*h/5)*C),.09*C,2,mat))
    return join(L)
lg_=leaf(5,19.8,'gold'); lb=leaf(5,19.8,'bronze')
def tower(zf,ztop,w=22,out=3.2,inn=3.2,mat='gold'):
    """A house over a gate, forty cubits high, the gate cut through; at the origin, its outer side to -y (in cubits)."""
    o=B(-w/2,w/2,-out,5+inn,HEL,ztop); cut(o,b3(-5,5,-out-1,6+inn,zf,zf+20)); 
    for x in(-7.7,7.7): niche(o,(x,-out,ztop-10),1.5,4.5,1.2,'y',-1)
    plain(o); L=[o]
    for x0,x1 in((-w/2-.5,w/2+.5),): L+=[B(x0,x1,-out-.7,5+inn+.7,ztop-2,ztop-.9,S,.12)]
    L+=[plain(box(2.0*C,.8*C,(ztop-2-zf)*C,(x*C,(-out-.25)*C,zf*C),.04,1,S)) for x in(-w/2+1.1,w/2-1.1,-6.9,6.9)]
    M=[]
    for t,n,at in((w,8,lambda t:T_(t,-out+.45,ztop)),(w,8,lambda t:T_(t,5+inn-.45,ztop))): M+=[at(-w/2+1.1+(w-2.2)*i/(n-1)) for i in range(n)]
    for i in range(1,4): M+=[T_(s*(w/2-.45),-out+.45+(5+out+inn-.9)*i/4,ztop,90) for s in(1,-1)]
    q=merlon(); L.append(copies(q,M)); g=[box(12.6*C,.5*C,1.3*C,(0,(-out-.2)*C,(zf+20)*C),.06,1,mat)]+[box(1.3*C,.5*C,20*C,(s*5.65*C,(-out-.2)*C,zf*C),.06,1,mat) for s in(1,-1)]
    return plain(join(L)),join(g)
TW,TG=tower(PR,HEL+42); P=[T_(-72.5,g,0,-90) for g in IG]+[T_(72.5,g,0,90) for g in IG]; again(TW,P); again(TG,P); D_=[M@T_(sx*5,2.5,PR+.1,a) for M in P for sx,a in((-1,84),(1,96))]; again(lg_,D_)
for g in IG:                                                                                   # from the terrace up to the gates
    for s in(1,-1):
        for i in range(10): B(min(s*(75.7),s*(82.2-.62*i)),max(s*75.7,s*(82.2-.62*i)),g-8,g+8,HEL+i,HEL+i+1,'whitemarble')
for x in(-24,24): again(leaf(3,11.9,'gold'),[T_(x-3,113.5,PR+.1,0),T_(x,113.5,PR+.1,0)]); [B(x-5,x+5,116-.0,116+1+i*1.0,HEL+9-i,HEL+10-i,'whitemarble') for i in range(9)]
NZ_=IS; o=B(-17,17,-87,-72,HEL,56); cut(o,b3(-5,5,-90,-70,IS,IS+20))                           # the gate of Nicanor: the largest, its doors of shining Corinthian bronze
for x in(-11,11): niche(o,(x,-87,44),1.7,5.5,1.2,'y',-1); niche(o,(x,-72,44),1.7,5.5,1.2,'y',1)
plain(o); again(lb,[T_(-5,-79,IS+.1,84),T_(5,-79,IS+.1,96)]); B(-17.6,17.6,-87.8,-71.2,54,55.2,S,.12); B(-6.6,6.6,-87.5,-86.9,IS+20,IS+21.6,'bronze',.1)
for s in(1,-1): B(s*5,s*6.4,-87.5,-86.9,IS,IS+20,'bronze',.1); B(s*14.6,s*17,-87.7,-86.9,IS,54,S,.05)
crown(-17,17,-87,-72,56); sh,cp=pillar(26*C,1.55*C,'whitemarble','gold',28,8); again(sh,[T_(x,-88.3,IS) for x in(-11.6,-8.6,8.6,11.6)]); again(cp,[T_(x,-88.3,IS) for x in(-11.6,-8.6,8.6,11.6)]); B(-13.6,13.6,-90,-86.9,IS+26,IS+28.4,'whitemarble',.12); B(-13.2,13.2,-89.6,-87,IS+28.4,IS+30,'gold',.1)
me2=merlon(); 
def porch(x0,x1,y0,y1,z,h,P,rail=False,gaps=()):
    """A colonnade against a wall: a roof of cedar on pillars."""
    B(x0,x1,y0,y1,z+h,z+h+1.1,S,.08); B(x0+.2,x1-.2,y0+.2,y1-.2,z+h-.35,z+h,'cedar',.03); COL.extend(P)
COL=[]; hI=14
for s in(1,-1):
    for a,b_ in((-75.8,-52),(-28,2),(26,48),(72,111)):
        n=max(2,round((b_-a)/5.6)); porch(min(s*61,s*67.4),max(s*61,s*67.4),a,b_,PR if a>-70 else PR,hI,[T_(s*62,a+1+(b_-a-2)*i/(n-1),PR) for i in range(n)])
        for i in range(max(1,int((b_-a)/12))): B(s*67.2,s*67.52,a+5+i*11,a+8.4+i*11,PR,PR+7,'cedar',.05)
sh,cp=pillar(hI*C,1.0*C,'whitemarble','whitemarble',18,6); again(sh,COL); again(cp,COL)
# ---------------------------------------------------------------- 7 - the court of the women, its four corner rooms, the galleries and the fifteen steps
put(step=7,mat=S); WL=31
for s in(1,-1):
    a,b_=min(s*67.5,s*72.5),max(s*67.5,s*72.5); wall(a,b_,-221,-81,HEL,WL,(-148,),'y',10,20,HEL+.01); crown(a,b_,-221,-81,WL,sides='n' if s>0 else 's'); ledge(a,b_,-221,-81,WL-1.6,.5,.9,sides='n' if s>0 else 's')
wall(-67.5,67.5,-221,-216,HEL,WL,(0,),'x',10,20,HEL+.01); crown(-67.5,67.5,-221,-216,WL,sides='e'); ledge(-67.5,67.5,-221,-216,WL-1.6,.5,.9,sides='e'); B(-67.5,67.5,-216,-81,LOW-.3,LOW+.05,'pavement')
T2,G2=tower(HEL,HEL+36); P=[T_(-72.5,-148,0,-90),T_(72.5,-148,0,90),T_(0,-221,0)]; again(T2,P); again(G2,P); l2=leaf(5,19.8,'gold'); again(l2,[M@T_(sx*5,2.5,HEL+.1,a) for M in P for sx,a in((-1,84),(1,96))])
for i in range(15):                                                                            # fifteen steps, round like half a threshing floor; here the Levites sang (Middot 2:5)
    r=9.5+(15-i)*.62; bm=bmesh.new(); n=36; U=[(r*cos(pi+pi*k/n),-87+r*sin(pi+pi*k/n)*.98) for k in range(n+1)]; lo=[bm.verts.new((x*C,y*C,(LOW+i*.5)*C)) for x,y in U]; hi=[bm.verts.new((x*C,y*C,(LOW+(i+1)*.5)*C)) for x,y in U]
    for k in range(n): bm.faces.new((lo[k],lo[k+1],hi[k+1],hi[k]))
    bm.faces.new(hi); mesh('step',bm,'whitemarble',sharp=30)
h=11
for sx in(1,-1):
    for y0,y1 in((-216,-176),(-121,-81)):                                                        # the four rooms of 40 x 40, without a roof
        x0,x1=sorted((sx*27.5,sx*67.5)); yd=y1 if y0<-200 else y0; q=1 if y0<-200 else -1
        o=B(x0,x1,min(yd,yd-2*q),max(yd,yd-2*q),LOW,LOW+h); cut(o,b3((x0+x1)/2-2.2,(x0+x1)/2+2.2,yd-4,yd+4,LOW-.5,LOW+7)); plain(o); o=B(min(sx*27.5,sx*29.5),max(sx*27.5,sx*29.5),y0,y1,LOW,LOW+h); plain(o); B(min(sx*27.2,sx*29.8),max(sx*27.2,sx*29.8),y0,y1,LOW+h,LOW+h+.6,S,.06); B(x0,x1,min(yd+.3*q,yd-2.3*q),max(yd+.3*q,yd-2.3*q),LOW+h,LOW+h+.6,S,.06)
        xi0,xi1=sorted((sx*29.5,sx*67.4)); yi0,yi1=(y0+.1,y1-2) if y0<-200 else (y0+2,y1-.1); 
        for a in(0,1): B(xi0+.1,xi1-.1,(yi0 if a else yi1-6),(yi0+6 if a else yi1),LOW+7.4,LOW+7.9,'cedar'); B(xi0+.1,xi1-.1,(yi0 if a else yi1-6),(yi0+6 if a else yi1),LOW+7.9,LOW+8.2,'plaster')
        cw=join([lathe([(0,0),(.55*C,0),(.5*C,7.4*C),(0,7.4*C)],10,mat='cedar',n=0,sharp=40)]); again(cw,[T_(xi0+3+i*7.8,y,LOW) for i in range(5) for y in(yi0+5.6,yi1-5.6)])
R=random.Random(12); lo=lathe([(0,-3*C),(.34*C,-3*C),(.38*C,0),(.32*C,3*C),(0,3*C)],8,mat='timber',n=0,sharp=40); LO=[]                       # the wood for the altar, in the room of the wood (north-east)
for px in range(3):
    for l in range(6):
        for i in range(7-l): LO.append(T_(40+px*8,-196+(i-(6-l)/2)*.78,LOW+.38+l*.68)@Matrix.Rotation(pi/2,4,'Y')@Matrix.Rotation(R.uniform(0,6),4,'Z'))
again(lo,LO); jr=lathe([(0,0),(.5*C,.1*C),(1.05*C,1.0*C),(1.15*C,2.0*C),(.8*C,3.0*C),(.45*C,3.3*C),(.55*C,3.6*C),(.35*C,3.6*C),(0,3.0*C)],18,mat='pottery',n=2); again(jr,[T_(-62+i*3.1,-112+j*3.1,LOW) for i in range(6) for j in range(3)])        # wine and oil, south-west
COL=[]; h=15
def gallery(x0,x1,y0,y1,P,rail):
    B(x0,x1,y0,y1,LOW+h,LOW+h+1.0,S,.08); B(x0+.2,x1-.2,y0+.2,y1-.2,LOW+h-.35,LOW+h,'cedar',.03); COL.extend(P)
    a,b_=rail; tube([Vector((a[0]*C,a[1]*C,(LOW+h+3)*C)),Vector((b_[0]*C,b_[1]*C,(LOW+h+3)*C))],.16*C,6,'cedar'); L_=(Vector(b_)-Vector(a)).length; n=round(L_/1.1)
    for i in range(n+1): p=Vector(a).lerp(Vector(b_),i/n); RL.append(T_(p.x,p.y,LOW+h+1))
RL=[]
for s in(1,-1):
    for y0,y1 in((-176,-160),(-136,-121)): gallery(min(s*59,s*67.4),max(s*59,s*67.4),y0,y1,[T_(s*60.2,y0+1.5+(y1-y0-3)*i/2,LOW) for i in range(3)],((s*59.3,y0),(s*59.3,y1)))
    gallery(min(s*12.5,s*27.5),max(s*12.5,s*27.5),-215.9,-207.6,[T_(s*(14+i*6),-208.8,LOW) for i in range(3)],((s*12.5,-207.9),(s*27.5,-207.9)))
sh,cp=pillar(h*C,1.05*C,'whitemarble','whitemarble',18,6); again(sh,COL); again(cp,COL); ba=box(.16*C,.16*C,2.0*C,(0,0,0),0,1,'cedar'); again(ba,RL)
# people, so that one can see how large it all was: priests in linen, Levites on the steps, men and women in the courts
R=random.Random(21); PEO=dict(priest=[T_(-22,AY-2,PR+2.2,-90),T_(-33,AY+2,PR+5.4-1.7,90)]+[T_(R.uniform(-18,18),R.uniform(-62,-56),PR,R.uniform(0,360)) for _ in range(6)]+[T_(R.uniform(22,50),R.uniform(-55,-26),PR,R.uniform(0,360)) for _ in range(8)]+[T_(-26,-13,PR,120),T_(4,-9.5,PR+4.5-1,10),T_(-7,-13,PR+3-.5,0)],
  levite=[T_((9.5+(15-i)*.62-.3)*cos(radians(180+a)),-87+(9.5+(15-i)*.62-.3)*sin(radians(180+a))*.98,LOW+(i+1)*.5,a-90) for i,A_ in((3,range(35,150,16)),(7,range(42,142,16))) for a in A_],
  man=[T_(R.uniform(-55,55),R.uniform(-75,-68),IS,R.uniform(150,210)) for _ in range(12)]+[T_(R.uniform(-24,24),R.uniform(-170,-118),LOW,R.uniform(0,360)) for _ in range(14)],
  woman=[T_(R.uniform(-55,55),R.uniform(-172,-125),LOW,R.uniform(130,230)) for _ in range(16)]+[T_(R.uniform(-6,6),R.uniform(-214,-200),LOW,180) for _ in range(4)])
for who,(coat,belt,head) in dict(priest=('whitelinen','bluewool','whitelinen'),levite=('linen','linen','linen'),man=('wool','redwool',None),woman=('bluewool','wool','wool')).items():
    for o in folk(coat,belt,1100,head,man=who!='woman'): again(o,PEO[who])
sc=bpy.context.scene; sc['lifts']=json.dumps(dict(near=[0,0,0])); sc['fades']=json.dumps(['near']); save('herod')
