# The ark of the covenant, Exodus 25:10-22 and 37:1-9: 2.5 x 1.5 x 1.5 cubits.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
new(); W,D,H=2.5*CUBIT,1.5*CUBIT,1.5*CUBIT; F=.045; T=.028    # F: height of the feet, T: thickness of the boards
random.seed(7)
# 0 - the chest of acacia wood, boards joined at the corners with dovetails and pegs
put(step=0,mat='wood',alone=True)
rows=4; hh=(H-F-.012)/rows
for r in range(rows):
    z=F+r*hh
    for s in(-1,1):
        box(W-.02,T,hh-.0012,(0,s*(D/2-T/2-.008),z),.002); box(T,D-.016-2*T-.001,hh-.0012,(s*(W/2-T/2-.010),0,z),.002)
        for x in(-1,1):
            for k in(.27,.73): lathe([(0,0),(.006,0),(.006,.004),(.0045,.006),(0,.0062)],14,(0,0,0),n=0).data.transform(Matrix.Translation((x*(W/2-.024),s*(D/2-.0085),z+hh*k))@Matrix.Rotation(-s*pi/2,4,'X'))
for i in range(5): box((W-.03-2*T)/5-.0012,D-.02-2*T,.022,((i-2)*(W-.03-2*T)/5,0,F),.002)
# 1 - gold inside and out
put(step=1,mat='gold',alone=False)
def shell(w,d,z0,z1,inside=False):
    bm=bmesh.new(); q=[(w/2,d/2),(-w/2,d/2),(-w/2,-d/2),(w/2,-d/2)]; a=[bm.verts.new((x,y,z0)) for x,y in q]; b=[bm.verts.new((x,y,z1)) for x,y in q]
    for i in range(4): bm.faces.new((a[i],a[(i+1)%4],b[(i+1)%4],b[i]))
    bm.faces.new(a); return mesh('shell',bm,smooth=False)
shell(W,D,F,H-.004); q=shell(W-.02-2*T-.004,D-.016-2*T-.004,F+.0235,H-.004); q['bake']='open'
bm=bmesh.new(); o=[(W/2,D/2),(-W/2,D/2),(-W/2,-D/2),(W/2,-D/2)]; wi,di=W/2-.01-T-.002,D/2-.008-T-.002; n=[(wi,di),(-wi,di),(-wi,-di),(wi,-di)]
a=[bm.verts.new((x,y,H-.004)) for x,y in o]; b=[bm.verts.new((x,y,H-.004)) for x,y in n]
for i in range(4): bm.faces.new((a[i],a[(i+1)%4],b[(i+1)%4],b[i]))
q=mesh('rim',bm,smooth=False); q['bake']='open'
zc=(F+.036+H-.052)/2; ph=H-.052-F-.036
for s in(-1,1):
    panel(W-.006,ph,Matrix.Translation((0,s*D/2,zc))@Matrix.Rotation(0 if s<0 else pi,4,'Z')@Matrix.Rotation(pi/2,4,'X'))
    panel(D-.006,ph,Matrix.Translation((s*W/2,0,zc))@Matrix.Rotation(s*pi/2,4,'Z')@Matrix.Rotation(pi/2,4,'X'))
moulding(F,[(0,-.0),(.022,0),(.026,.003),(.026,.012),(.022,.016),(.018,.017),(.0165,.021),(.013,.027),(.007,.031),(.004,.033),(.004,.037),(0,.038)],W,D)
for x in(-1,1):
    for y in(-1,1): lathe([(0,0),(.026,.001),(.034,.010),(.036,.020),(.030,.031),(.024,.036),(.027,.041),(.030,.046),(0,.046)],40,(x*(W/2-.022),y*(D/2-.022),0))
# 2 - the moulding of gold round about (zer)
put(step=2)
zer(W,D,H)
# 3 - four rings, and poles of acacia overlaid with gold
put(step=3)
RY,RZ=D/2+.052,F+.105
for x in(-1,1):
    for y in(-1,1):
        X=x*(W/2-.085); tube([(X,y*RY+.031*cos(2*pi*i/40),RZ+.031*sin(2*pi*i/40)) for i in range(40)],.0068,14,closed=True)
        lathe([(0,0),(.021,0),(.022,.003),(.019,.007),(.011,.009),(.0095,.014),(.0115,.018),(0,.0205)],28,n=3).data.transform(Matrix.Translation((X,y*(D/2),RZ))@Matrix.Rotation(-y*pi/2,4,'X'))
        for k in range(8): lathe([(0,.0),(.003,.0005),(.0028,.002),(0,.0032)],8,n=2).data.transform(Matrix.Translation((X,y*(D/2),RZ))@Matrix.Rotation(-y*pi/2,4,'X')@Matrix.Translation((.0165*cos(k*pi/4),.0165*sin(k*pi/4),.0055)))
end=POLE_END
PLN=2.05
for y in(-1,1):
    e=[(max(0,p.x),p.y) for p in catmull([(r,h,0) for r,h in end],5)]; prof=e+[(r,PLN-h) for r,h in reversed(e)]; lathe(prof,36,n=0,sharp=50).data.transform(Matrix.Translation((-PLN/2,y*RY,RZ))@Matrix.Rotation(pi/2,4,'Y'))
# 4 - what lay inside: the two tablets; the jar of manna and Aaron's rod (Hebrews 9:4)
put(step=4)
for i,(x,a) in enumerate(((-.16,-3),(.09,2.5))):
    o=box(.225,.30,.034,(0,0,0),.006,3,'stone'); o.data.transform(Matrix.Translation((x,-.03+.02*i,F+.026))@Matrix.Rotation(radians(a),4,'Z')); o['bake']='open'
    bm=bmesh.new()
    for r in range(9):
        y=.118-r*.0285; X_=-.092
        while X_<.088:
            w=random.uniform(.004,.0085); bmesh.ops.create_cube(bm,size=1,matrix=Matrix.Translation((X_+w/2,y+random.uniform(-.002,.002),.0338))@Matrix.Rotation(random.uniform(-.9,.9),4,'Z')@Matrix.Diagonal((w,.0016,.0012,1))); X_+=w*random.choice((.9,1.1,2.1))
    q=mesh('letters',bm,'ink',smooth=False); q.data.transform(Matrix.Translation((x,-.03+.02*i,F+.026))@Matrix.Rotation(radians(a),4,'Z')); q['bake']='open'
jar=lathe([(0,0),(.026,.0),(.027,.004),(.019,.010),(.030,.022),(.047,.048),(.052,.075),(.046,.10),(.030,.118),(.022,.128),(.022,.142),(.029,.150),(.030,.153),(.024,.156),(.020,.16),(.012,.170),(.006,.174),(.009,.180),(.006,.187),(0,.189)],40,(.36,.10,F+.024)); jar['bake']='open'
rod=[Vector((-.40+.80*i/40,-.235+.006*sin(i*.7),F+.05+.004*sin(i*1.3))) for i in range(41)]; o=tube(rod,lambda t:.0095*(1.15-.4*t)+.0014*sin(t*47),12,'wood',grainy=True); o['bake']='open'
for i in range(9):
    p=rod[20+2*i]; d=Vector((.25,random.uniform(-.8,.8),1)).normalized(); c=p+d*random.uniform(.016,.026); q=tube([p,p.lerp(c,.6),c],.0016,6,'wood'); q['bake']='open'
    if i%2==0:
        for k in range(5):
            a=2*pi*k/5+i; e=Vector((cos(a),sin(a),.35)); bm=bmesh.new(); bmesh.ops.create_uvsphere(bm,u_segments=8,v_segments=6,radius=1); q=mesh('petal',bm,'petal',sharp=0); q.data.transform(Matrix.Translation(c+e*.0068)@Vector((0,0,1)).rotation_difference(e).to_matrix().to_4x4()@Matrix.Diagonal((.0052,.0052,.0075,1))@Matrix.Diagonal((1,.45,1,1))); q['bake']='open'
    else:
        bm=bmesh.new(); bmesh.ops.create_uvsphere(bm,u_segments=10,v_segments=8,radius=1); q=mesh('almond',bm,'leaf',sharp=0); q.data.transform(Matrix.Translation(c+d*.006)@Vector((0,0,1)).rotation_difference(d).to_matrix().to_4x4()@Matrix.Diagonal((.006,.0045,.0105,1))); q['bake']='open'
# 5 - the mercy seat of pure gold
put(step=5,part='lid')
TOP=H+.040; moulding(H+.003,[(-.06,0),(.026,0),(.031,.003),(.032,.007),(.030,.011),(.026,.013),(.026,.024),(.023,.029),(.018,.034),(.012,.0365),(.0,.037),(-.012,.037)],W,D)
bm=bmesh.new(); w,d=W/2-.012,D/2-.012; bm.faces.new([bm.verts.new(p) for p in((w,d,TOP),(-w,d,TOP),(-w,-d,TOP),(w,-d,TOP))]); mesh('top',bm,smooth=False)
bm=bmesh.new(); w,d=W/2-.06,D/2-.06; bm.faces.new([bm.verts.new(p) for p in((w,d,H+.003),(-w,d,H+.003),(-w,-d,H+.003),(w,-d,H+.003))]); mesh('under',bm,smooth=False)
# a braid between two fine cords round the top
for off in(.020,.052): tube(path_round(W-2*off,D-2*off,TOP+.0005,.003,96),.0024,6,closed=True)
P=path_round(W-.072,D-.072,TOP+.0018,.012,600); Fm=frames(P,True); braids=round((2*(W+D))/.052)
for k in range(2): tube([p+s*(.0098*sin(2*pi*(braids*i/600+k/2)))+Vector((0,0,.0016*cos(4*pi*(braids*i/600+k/2)))) for i,(p,(s,u)) in enumerate(zip(P,Fm))],.0030,5,closed=True)
boss=lathe([(0,.0052),(.0025,.0047),(.0042,.0028),(.0046,0)],10,n=0,sharp=0); copies(boss,[Matrix.Translation(P[int((j+.25)*600/(2*braids))%600]+Vector((0,0,-.001))) for j in range(2*braids)])
# 6 - the two cherubim of beaten work, one at each end, their faces towards each other and the mercy seat
put(step=6)
S=.285; T0=Matrix.Rotation(pi/2,4,'Z')@Matrix.Scale(S,4); own=[]; J={k:Vector(v) for k,v in json.load(open(os.path.join(BUILD,'joints-cherub.json'))).items()}
fig={o.name:o for o in load(('body','hair','skirt','tunic','sleeve.L','sleeve.R','eyes'),'figure-cherub.blend')}
def thin(o,ratio): apply(o,'DECIMATE',ratio=ratio)
b=fig['body']; bm=bmesh.new(); bm.from_mesh(b.data); bmesh.ops.delete(bm,geom=[v for v in bm.verts if not(v.co.z>1.27 and abs(v.co.x)<.13 or v.co.y<-.21 and v.co.z>.9 or v.co.z<.09)],context='VERTS'); bm.to_mesh(b.data); bm.free(); thin(b,.62)
for n_,r in(('skirt',.17),('tunic',.11),('sleeve.L',.17),('sleeve.R',.17),('hair',.6),('eyes',.5)):
    if n_ in fig: thin(fig[n_],r); fig[n_]['mat']='goldcloth'
b['mat']='goldskin'; fig['hair']['mat']='goldcloth'; fig['eyes']['mat']='goldskin'
for o in fig.values(): o.data.transform(T0); own.append(o)
belt=J['spine03'].z; ell=lambda z,a,b,cy,n=90:[T0@Vector((a*cos(2*pi*i/n),cy+b*sin(2*pi*i/n),z)) for i in range(n)]
own.append(rope(ell(belt+.006,.158,.120,-.030),.0056,26,closed=True,seg=8)); own.append(rope(ell(belt-.022,.160,.121,-.030),.0040,34,closed=True,seg=6))
for s in(-1,1): own.append(rope([T0@Vector((s*.012+s*.012*t+.004*sin(t*9),-.150-.022*t-.012*sin(t*3.1),belt-.02-.42*t)) for t in[i/40 for i in range(41)]],.0036,16,seg=6)); own.append(lathe([(0,0),(.0052,.001),(.0040,.012),(.0028,.017),(.0036,.020),(.0022,.024),(0,.025)],14,T0@Vector((s*.024,-.175,belt-.53))))
own.append(lathe([(0,0),(.088,.0),(.091,.003),(.090,.008),(.086,.010),(.085,.016),(.081,.019),(0,.0195)],72,(-.005,0,-.0195),size=(1,.98,1)))
def curve(K):
    """A smooth function through (place, value) pairs."""
    def f(t):
        t=min(max(t,K[0][0]),K[-1][0]); i=next(i for i in range(len(K)-1) if t<=K[i+1][0]); a,b=K[i],K[i+1]; m=lambda k:0 if len(K)<3 else (K[min(k+1,len(K)-1)][1]-K[max(k-1,0)][1])/(K[min(k+1,len(K)-1)][0]-K[max(k-1,0)][0]); h=b[0]-a[0]; q=(t-a[0])/h
        return (2*q**3-3*q*q+1)*a[1]+(q**3-2*q*q+q)*h*m(i)+(3*q*q-2*q**3)*b[1]+(q**3-q*q)*h*m(i+1)
    return f
def wing(s):
    """A bird's wing as the ivories of Arslan Tash and Samaria show them: a strong arm rising from the shoulder, small feathers like scales along it, then two rows of longer ones, then the long pinions spread like a fan above the mercy seat."""
    B=catmull([(-.034,s*.026,.392),(-.100,s*.060,.462),(-.136,s*.094,.560),(-.116,s*.112,.664),(-.052,s*.106,.722),(.036,s*.090,.744)],24); N=len(B)-1; out=[]
    turn=curve([(0,-108),(.32,-88),(.60,-56),(.80,-26),(1,3)]); long=curve([(0,.120),(.30,.185),(.58,.225),(.78,.315),(.92,.385),(1,.392)]); away=curve([(0,.10),(.35,.22),(.62,.42),(.82,.26),(1,-.06)])
    def at(t,r):                                                  # the point of the wing's face r metres from its front edge
        k=min(N-1e-6,max(0,t*N)); i=int(k); p=B[i].lerp(B[i+1],k-i); L=long(t); a=radians(turn(t)); n=12; d=Vector()
        for j in range(n): v=(j+.5)/n*r/L; q=a-radians(9)*v*abs(v); g=away(t)*(1-.35*max(0,v)); d+=Vector((cos(q)*(1-g*g*.5),s*g,sin(q)*(1-g*g*.5)))*(r/n)
        return p+d
    def row(count,t0,t1,r0,r1,wide,off,n,lean=9,camber=.16):
        for i in range(count):
            t=t0+(t1-t0)*i/(count-1); a,b=r0(t),r1(t); e=(t1-t0)/(count-1)*.5; P=[at(t,a+(b-a)*j/n) for j in range(n+1)]
            across=at(min(1,t+e),(a+b)/2)-at(max(0,t-e),(a+b)/2); run=(P[-1]-P[0]).normalized(); across=across-run*run.dot(across); w=across.length*wide*(1 if 0<i<count-1 else 1.6); across.normalize(); nn=across.cross(run)*s
            side=across*cos(radians(lean))+nn*sin(radians(lean))*(1 if off>=0 else -1); P=[p+nn*(off+(0 if off==0 else .0016*(1 if off>0 else -1)*(1-j/n))) for j,p in enumerate(P)]; out.append(feather(P,min(max(w,.0052),.0215),side if off>=0 else -side,n,camber=camber))
    row(25,.05,1,lambda t:0,lambda t:long(t),.66,0,14)
    for f in(1,-1):
        row(24,.04,.985,lambda t:0,lambda t:.022+.40*long(t),.70,.0034*f,8)
        row(24,.04,.97,lambda t:0,lambda t:.016+.21*long(t),.72,.0060*f,6)
        for k in range(3): row(27-k,.035+.012*(k%2),.965-.012*(k%2),lambda t:.026-.017*k,lambda t:.026-.017*k+.030,.80,(.0078+.0014*k)*f,4,6,.24)
    out.append(tube(B,lambda t:.0118*(1-.55*t),14,'goldfeather')); out.append(lathe([(0,-.007),(.005,-.004),(.0062,0),(.004,.004),(0,.006)],14,B[-1],'goldfeather')); return out
own+=wing(1)+wing(-1)
o=join(own_:=[x for x in own if x['mat']=='goldfeather']); rest=[x for x in own if x not in own_[1:] and x is not o]
groups={}
for x in rest: groups.setdefault(x['mat'],[]).append(x)
kinds=[o]+[join(L) for L in groups.values()]
CX=W/2-.105
for k in kinds:
    k['shared']=True; q=k.copy(); bpy.context.scene.collection.objects.link(q); k.matrix_world=Matrix.Translation((-CX,0,TOP+.019)); q.matrix_world=Matrix.Translation((CX,0,TOP+.019))@Matrix.Rotation(pi,4,'Z')
sc=bpy.context.scene; sc['lifts']=json.dumps(dict(lid=[0,.62,.30])); save('ark')
