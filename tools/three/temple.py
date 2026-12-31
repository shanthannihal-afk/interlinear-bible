# The Temple of Solomon, 1 Kings 6-7; 2 Chronicles 3-4: 60 x 20 x 30 cubits within, a porch of 10, rooms in three storeys round it. The entrance (east) is towards the viewer.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
new(); random.seed(14); C=CUBIT; W,H=20*C,30*C; T=2.25; Z=1.35; Y0=-18; PY=10*C; N0=Y0+PY+T; N1=N0+40*C; D1=N1+20*C; YE=D1+T; X=W/2+T; R=random.Random(3)
def b_(x0,x1,y0,y1,z0,z1,mat=None,bevel=0,seg=1): return box(x1-x0,y1-y0,z1-z0,((x0+x1)/2,(y0+y1)/2,z0),bevel,seg,mat)
# 0 - the platform of great hewn stones, and its steps
put(step=0,mat='ashlar',rise=True); SR=X+7*C+1.0
b_(-SR-1.6,SR+1.6,Y0-1.2,YE+7*C+2.6,0,Z*.62,bevel=.03); b_(-SR-1.1,SR+1.1,Y0-.6,YE+7*C+2.1,Z*.62,Z,bevel=.03)
for i in range(8): b_(-4.6-.0*i,4.6,Y0-1.2-.36*(8-i),Y0-.55,Z*i/8,Z*(i+1)/8,bevel=.012)
for s in(1,-1): b_(s*5.1-.45,s*5.1+.45,Y0-4.2,Y0-.55,0,Z*.72,bevel=.03)
# 1 - the walls of stone made ready at the quarry; no hammer was heard in the house
put(step=1); TOP=Z+H+1.2
def windows(o,x,side):
    for i in range(6):
        y=N0+2.4+i*4.45
        cut(o,b_(x-3,x+3,y-.42,y+.42,Z+9.0,Z+11.2)); 
        for k in range(3): e=.42+.17*(k+1); d=.20*(3-k); fx=x+side*(T/2); cut(o,b_(min(fx+side*.5,fx-side*d),max(fx+side*.5,fx-side*d),y-e,y+e,Z+9.0-.17*(k+1),Z+11.2+.17*(k+1)))
    return o
for s in(1,-1):
    put(part='near' if s>0 else ''); o=windows(b_(min(s*W/2,s*X),max(s*W/2,s*X),N0-T,YE,Z,TOP),s*(W/2+T/2),s); creases(o,30); o['bake']='open'
    q=b_(min(s*W/2,s*X),max(s*W/2,s*X),Y0,N0-T,Z,TOP); q['bake']='open'
    for i in range(6):
        y=N0+2.4+i*4.45
        for k in(-1,0,1): b_(s*(X-.86)-.04,s*(X-.86)+.04,y+k*.21-.035,y+k*.21+.035,Z+9.0,Z+11.2,'cedar')
        for k in range(5): b_(s*(X-.86)-.035,s*(X-.86)+.035,y-.42,y+.42,Z+9.3+k*.40,Z+9.37+k*.40,'cedar')
put(part=''); o=b_(-W/2,W/2,D1,YE,Z,TOP); o['bake']='open'; DW,DH=10*C/2,6.6
o=cut(b_(-W/2,W/2,N0-T,N0,Z,TOP),b_(-DW,DW,N0-T-1,N0+1,Z-1,Z+DH)); creases(o,30); o['bake']='open'
o=b_(-W/2,W/2,Y0,Y0+1.4,Z+9.6,TOP); o['bake']='open'; put(part='near'); b_(-W/2,W/2,Y0+1.4,N0-T,Z+H-.4,Z+H+.3,'cedar')
def merlons(P):
    for k,(w,h) in enumerate(((.95,.42),(.62,.36),(.30,.32))):
        o=box(w,.55,h,(0,0,sum((.42,.36,.32)[:k])),.02,1,'ashlar'); again(o,P)
E=[]; 
for s in(1,-1):
    P=[Matrix.Translation((s*(X-.30),Y0+.6+i*1.29,TOP))@Matrix.Rotation(pi/2,4,'Z') for i in range(int((YE-Y0)/1.29)+1)]; put(part='near' if s>0 else ''); merlons(P); b_(s*X-.14,s*X+.14,Y0-.14,YE+.14,TOP-.42,TOP-.12,bevel=.05,seg=2)
put(part=''); merlons([Matrix.Translation(((i-5)*1.18,Y0+.30,TOP)) for i in range(11)]+[Matrix.Translation(((i-5)*1.18,YE-.30,TOP)) for i in range(11)]); b_(-X-.14,X+.14,Y0-.14,Y0+.14,TOP-.42,TOP-.12,bevel=.05,seg=2)
# 2 - the rooms against the walls, three storeys, each a cubit wider than the one below
put(step=2); hs=5*C+.32
for s in(1,-1,0):
    put(part='near' if s>0 else '')
    if s: o=b_(min(s*X,s*SR),max(s*X,s*SR),N0-T+1.4,YE+7*C+1.0,Z,Z+3*hs+.35)
    else: o=b_(-X,X,YE,YE+7*C+1.0,Z,Z+3*hs+.35)
    for f in range(3):
        for i in range(13 if s else 5):
            c=(s*SR,N0-T+3.2+i*2.55) if s else ((i-2)*2.5,YE+7*C+1.0); z=Z+f*hs+1.05
            for e,d in((.16,1.2),(.27,.22)): cut(o,b_(c[0]-d if s else c[0]-e,c[0]+d if s else c[0]+e,c[1]-e if s else c[1]-d,c[1]+e if s else c[1]+d,z-(e-.16),z+.85+(e-.16)))
    if s<0: cut(o,b_(-SR-1,-SR+.9,N0+11.5,N0+12.9,Z,Z+2.15)); b_(-SR+.76,-SR+.86,N0+11.5,N0+12.9,Z,Z+2.15,'cedar',.01)  # the one entrance, on the south side (1 Kings 6:8)
    creases(o,30)
    for f in(1,2,3): z=Z+f*hs+.05; (b_(s*SR-.09,s*SR+.09,N0-T+1.3,YE+7*C+1.09,z,z+.20,bevel=.04,seg=2) if s else b_(-SR,SR,YE+7*C+.91,YE+7*C+1.09,z,z+.20,bevel=.04,seg=2))
# 3 - beams and boards of cedar over the house, its walls lined with cedar, its floor with cypress
put(step=3,mat='cedar',part='near'); bm_=box(W+.8,.42,.50,(0,0,0),.02,1,'cedar'); again(bm_,[Matrix.Translation((0,N0+.5+i*1.35,Z+H)) for i in range(20)]); b_(-X+.1,X-.1,N0-T,YE-.1,Z+H+.50,Z+H+.68); b_(-X+.6,X-.6,Y0+.6,YE-.6,Z+H+.68,Z+H+.80,'plaster')
put(part=''); fl=[box(W/7-.012,2.2,.06,(0,0,0),.006,1,'cedar') for _ in range(3)]
for k in range(3): again(fl[k],[Matrix.Translation(((i-3)*W/7,N0+1.1+j*2.21,Z+.005)) for i in range(7) for j in range(12) if (i*5+j*3)%3==k])
for o in fl: o['bake']='open'
def line(x0,x1,y0,y1,z0,z1,mat): o=b_(x0,x1,y0,y1,z0,z1,mat); o['bake']='open'; return o
line(-W/2,-W/2+.08,N0,D1,Z,Z+H,'cedar'); line(-W/2,W/2,D1-.08,D1,Z,Z+H,'cedar'); put(part='near'); line(W/2-.08,W/2,N0,D1,Z,Z+H,'cedar'); put(part='')
PZ=20*C; o=cut(b_(-W/2,W/2,N1-.45,N1,Z,Z+H,'cedar'),b_(-1.8,1.8,N1-1,N1+1,Z-1,Z+5.4)); o['bake']='open'; put(part='near'); line(-W/2,W/2,N1,D1,Z+PZ,Z+PZ+.3,'cedar')
# 4 - gold over the whole house, worked with cherubim, palm trees and open flowers; the two great cherubim
put(step=4,mat='gold',part=''); 
def skin(x0,x1,y0,y1,z0,z1): o=line(x0,x1,y0,y1,z0,z1,'gold'); even(o,2.2); return o
w_,F=W/2-.10,Z+.07                                            # every skin ends where another begins, so that no corner lies hidden and dark
def sheet(y0,y1,half,high): o=cut(b_(-w_,w_,y0,y1,F,Z+H,'gold'),b_(-half,half,y0-1,y1+1,Z-1,Z+high)); even(o,2.2); o['bake']='open'
def side(x0,x1): skin(x0,x1,N0+.02,N1-.47,F,Z+H); skin(x0,x1,N1,D1-.10,F,Z+PZ)
side(-W/2+.08,-w_); skin(-w_,w_,D1-.10,D1-.08,F,Z+PZ); sheet(N1-.47,N1-.45,1.8,5.4); sheet(N0,N0+.02,DW,DH); skin(-w_,w_,N0+.02,N1-.47,F-.004,F); skin(-w_,w_,N1,D1-.10,F-.004,F); skin(-1.8,1.8,N1-.47,N1,F-.004,F); put(part='near'); side(w_,W/2-.08); put(part='')
palm=lambda h=2.6: datepalm(h,'gold')
winged=lambda h=2.5: relief(h,.42,'gold')
rows=[(Z+.75),(Z+4.35),(Z+8.6)]; pl,ch=palm(),winged(); PA=[];CH=[]
for r,z in enumerate(rows):
    for i in range(16):
        y=N0+1.0+i*1.72
        (PA if (i+r)%2 else CH).append(Matrix.Translation((-W/2+.10,y,z))@Matrix.Rotation(pi/2,4,'Z'))
    if r<2:
        for i in range(5): (PA if (i+r)%2 else CH).append(Matrix.Translation(((i-2)*1.72,D1-.10,z)))
for r,z in enumerate(rows):
    for x in(-3.6,-2.55,2.55,3.6) if r<2 else (-3.6,-1.8,0,1.8,3.6): (PA if (round(x*2)+r)%2 else CH).append(Matrix.Translation((x,N1-.47,z)))
twin=lambda o:(lambda q:(setattr(q,'data',o.data.copy()),bpy.context.scene.collection.objects.link(q),q)[-1])(o.copy())
dpl,dch=twin(pl),twin(ch)
for o,M in((pl,PA),(ch,CH)): o['bake']='open'; again(o,M)
for z in(Z+.45,Z+4.0,Z+7.7,Z+12.0):
    for q in range(2): o=tube([(-W/2+.11,N0+(D1-N0)*i/4,z+.10*q) for i in range(5)],.030,8); o['bake']='open'
ro=join([lathe([(0,.045),(.05,.03),(.06,0)],12,n=2,sharp=0)]+[feather([Vector((cos(a)*r,sin(a)*r,.02+.03*sin(r*14))) for r in[.05,.12,.20]],.05,(-sin(a),cos(a),0),2,'gold',.2,.1) for a in[2*pi*k/8 for k in range(8)]]); ro['bake']='open'; dro=twin(ro); again(ro,[Matrix.Translation((-W/2+.10,N0+.5+i*.86,z))@Matrix.Rotation(pi/2,4,'Y') for z in(Z+3.80,Z+7.55) for i in range(31)])
def great():
    """One of the two cherubim of olive wood covered with gold, ten cubits high, its wings ten cubits from tip to tip; it looks towards the house."""
    k=10*C/1.70; L=[]
    for o in load(('body','hair','skirt','tunic','sleeve.L','sleeve.R','eyes'),'figure-person.blend'): m='goldskin' if o.name.split('.')[0] in('body','eyes') else 'goldcloth'; o['mat']=m; o.data=o.data.copy(); o.data.transform(o.matrix_world); o.matrix_world=Matrix(); T_=sum(len(p.vertices)-2 for p in o.data.polygons); apply(o,'DECIMATE',ratio=min(1,3600/T_)); o.data.transform(Matrix.Scale(k,4)); L.append(o)
    o=sash('goldfeather',2*pi,48); o.data.transform(Matrix.Scale(k,4)); L.append(o)
    for s in(1,-1):
        B=catmull([(s*.10,.42,3.45),(s*.55,.50,3.95),(s*1.15,.48,4.22),(s*1.75,.42,4.20),(s*2.18,.36,4.02)],10); n=len(B)-1
        def at(t): j=min(n-1e-6,t*n); i=int(j); return B[i].lerp(B[i+1],j-i)
        for cnt,l0,l1,wd,off in((22,1.55,1.05,.085,.0),(19,1.0,.62,.075,-.045),(17,.58,.36,.065,-.085),(16,.32,.22,.055,-.12)):
            for i in range(cnt): u=i/(cnt-1); p=at(.06+.94*u); a=radians(-96+62*u**1.6); l=l0+(l1-l0)*u+.18*sin(pi*u); c_=min(cos(a),(W/4-.05-abs(p.x))/l); d=Vector((s*c_,0,-(1-c_*c_)**.5)); L.append(feather([p+Vector((0,off-(.012 if i%2 else 0),0))+d*l*j/10+Vector((0,-.10*(j/10)**2,0)) for j in (0,2,4,6,8,10)],wd,(1,0,0) if abs(d.x)<.7 else (0,0,1),5,'goldfeather',.16,.05))
        L.append(tube(B,lambda t:.10*(1-.65*t)+.01,12,'goldcloth'))
    G={}
    for o in L: G.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G.values()]
for o in great(): o['bake']='open'; again(o,[Matrix.Translation((s*W/4,D1-3.6,Z+.07)) for s in(1,-1)])
# 5 - doors of olive wood and cypress, the ark, ten lampstands, the table and the altar of gold
put(step=5,mat='gold')
def leaf(w,h,at,turn):
    L=[box(w,.12,h,(w/2,0,0),.012,2,'gold')]
    for i in range(3): q=panel(w-.12,h/3-.10,Matrix.Translation((w/2,-.06,h*(i+.5)/3))@Matrix.Rotation(pi/2,4,'X'),.07,.02,.11,'gold'); L.append(q)
    o=join(L); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(turn,4,'Z')); o['bake']='open'
def fold(x,a,b): return [(DW/2,DH-.05,(x,N0-.3,Z+.07),a),(DW/2,DH-.05,(x+DW/2*cos(radians(a)),N0-.3+DW/2*sin(radians(a)),Z+.07),b)]
DO=fold(-DW,62,112)+fold(DW,180-62,180-112)+[(1.78,5.35,(-1.79,N1-.15,Z+.07),-68),(1.78,5.35,(1.79,N1-.15,Z+.07),180+68)]; PA=[];CH=[];RO=[]     # each door of the hall has two panels that fold (1 Kings 6:34)
for w,h,at,a in DO:                                               # the doors, carved on both faces with cherubim, palm trees and open flowers (1 Kings 6:32, 35)
    leaf(w,h,at,radians(a)); D=Matrix.Translation(at)@Matrix.Rotation(radians(a),4,'Z'); t=h/3
    for f in(0,1):
        F_=D@(Matrix.Translation((w/2,-.075,0)) if f==0 else Matrix.Translation((w/2,.060,0))@Matrix.Rotation(pi,4,'Z')); k=min(.62*t/2.5,.80*w/2.4)
        CH.append(F_@Matrix.Translation((0,0,t*2+.16*t))@Matrix.Scale(k,4)); PA.append(F_@Matrix.Translation((0,0,t+.16*t))@Matrix.Scale(k,4)); RO+=[F_@Matrix.Translation((x*w*.22,0,t*(.5+z*.2)))@Matrix.Rotation(pi/2,4,'X') for x,z in((-1,1),(1,1),(0,0),(-1,-1),(1,-1))]
for o,M in((dpl,PA),(dch,CH),(dro,RO)): o['bake']='open'; o['step']=5; again(o,M)
link_=join([tube([(.052*cos(q),0,.034*sin(q)) for q in[2*pi*k/14 for k in range(14)]],.012,6,'gold',closed=True)]); M=[]   # chains of gold before the inner room (1 Kings 6:21)
for drop,z in((.55,6.75),(.95,6.75)):
    n=74; P=[Vector((-2.5+5.0*i/n,N1-.62,Z+z-drop*(1-((2*i/n)-1)**2))) for i in range(n+1)]
    for i in range(n): d=P[i+1]-P[i]; M.append(Matrix.Translation(P[i].lerp(P[i+1],.5))@Matrix.Rotation(-math.atan2(d.z,d.x),4,'Y')@Matrix.Rotation(pi/2*(i%2),4,'X'))
link_['bake']='open'; again(link_,M)
for o in bring('ark',Matrix.Translation((0,D1-4.6,Z+.07))@Matrix.Rotation(pi/2*0,4,'Z'),20000,skip=('ink','petal','leaf')): o['bake']='open'
for o in bring('lampstand',Matrix.Translation((0,0,Z+.07))@Matrix.Rotation(pi/2,4,'Z')@Matrix.Scale(1.25,4),3800,skip=('smoke',)): o['bake']='open'; again(o,[Matrix.Translation((s*(W/2-1.25),N0+3.0+i*3.0,0)) for s in(1,-1) for i in range(5)])
for nm,x,y in(('table',1.5,N1-4.2),('incense',0,N1-2.1)):
    for o in bring(nm,Matrix.Translation((x,y,Z+.07)),8000,skip=('smoke',)): o['bake']='open'
# 6 - the pillars Jachin and Boaz, eighteen cubits high, with capitals of network, pomegranates and lilies
put(step=6,mat='bronze'); r=12*C/(2*pi); J=[lathe([(0,0),(r*1.22,0),(r*1.25,.10),(r*1.20,.24),(r*1.06,.32),(r*1.10,.40),(r,.52)]+[(r*(1-.05*t),.52+(18*C-.9)*t) for t in(.25,.5,.75,1)]+[(r*1.08,18*C-.30),(r*1.10,18*C-.18),(r*.98,18*C-.05)],72,n=0,sharp=40)]; z=18*C-.05
J.append(lathe([(r*.98,0),(r*1.18,.18),(r*1.30,.48),(r*1.26,.80),(r*1.08,1.02),(r*1.02,1.10)],72,(0,0,z),n=4)); cq=lambda t:(p:=catmull([(r*.98,0,0),(r*1.18,.18,0),(r*1.30,.48,0),(r*1.26,.80,0),(r*1.08,1.02,0)],8))[min(len(p)-1,round(t*(len(p)-1)))]
for d in(1,-1):
    for k in range(28): J.append(tube([Vector(((q.x+.012)*cos(a),(q.x+.012)*sin(a),z+q.y)) for t in[i/14 for i in range(15)] for q in[cq(t)] for a in[2*pi*k/28+d*t*1.35]],.014,4,caps=False))
pg=join([knob(.052,.095,6,8,4),lathe([(.012,0),(.026,.030),(.020,.026)],8,(0,0,.088),n=0)]); J.append(copies(pg,[Matrix.Translation((r*1.34*cos(a),r*1.34*sin(a),z+h)) for h in(.22,.70) for a in[2*pi*(i+.5*(h>.5))/100 for i in range(100)]]))
for ring_n,(n,l,tilt,z0_) in enumerate(((12,1.05,.62,1.06),(12,1.12,.34,1.04))):
    for i in range(n): a=2*pi*(i+.5*ring_n)/n; o=Vector((cos(a),sin(a),0)); P=[o*(r*.92+l*tilt*(j/9)**1.9)+Vector((0,0,z+z0_+l*(j/9)*(1-.22*(j/9)**3))) for j in range(10)]; J.append(feather(P,.30,(-sin(a),cos(a),0),9,'bronze',.55,.08))
J.append(lathe([(0,1.05),(r*.92,1.05),(r*.95,1.35),(r*.80,1.60),(0,1.62)],40,(0,0,z),n=0,sharp=40)); cap=join(J[1:]); m_=cap.matrix_world.copy(); cap.data.transform(m_.inverted()@Matrix.Translation((0,0,z))@Matrix.Diagonal((1,1,1.152,1))@Matrix.Translation((0,0,-z))@m_); again(join([J[0],cap]),[Matrix.Translation((s*3.35,Y0-.0+.1-.0,Z)) for s in(1,-1)])
# 7 - the sea of bronze in the court, on the south side
put(step=7); bring('sea',Matrix.Translation((-13.4,Y0-9.0,0)),52000)
sc=bpy.context.scene; sc['lifts']=json.dumps(dict(near=[0,0,0])); sc['fades']=json.dumps(['near']); save('temple')
