"""The door of the Passover in Egypt, Exodus 12:7 and 12:21-23: blood on the top and on both sides of the doorframe, put there with a bunch of hyssop
from a basin. The wall is of mud brick, as houses in Egypt were (Exodus 1:14 and 5:7 tell of such bricks)."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(12); R=random.Random(12); DW,DH=.92,1.92; WW,WH,WT=2.9,2.55,.42; J=.15
# ---- 0: the wall of brick, plastered with mud, and the frame of the door
put(step=0,mat='mud',rise=True); bw,bh,bd=.37,.115,WT/2
def brick(w,at,seed):
    o=box(w-.012,bd-.006,bh-.014,at,.010,2,'mud')
    for v in o.data.vertices: v.co+=v.normal*(.004*NZ.noise(v.co/.07+Vector((seed,0,0))))
    return o
rows=int(WH/bh); k=0; HO=DW/2+J                                                      # half the hole, with the frame in it
def edge(z,s): return s*(WW/2-.05-.16*abs(NZ.noise((z*1.9,s*3,4)))-.10*(z/WH)**3)
for j in range(rows):
    z=j*bh; t0=edge(z,-1); t1=edge(z,1); top=WH-.10-.10*abs(NZ.noise((j,1,1)))
    for d in(0,1):
        y=(-WT/2+bd/2) if d==0 else (WT/2-bd/2); x=t0-(j%2)*.0; off=(bw/2 if (j+d)%2 else 0); x=-WW/2-bw+off
        while x<WW/2+bw:
            a,b=x,x+bw; x+=bw
            for p,q in(((a,b),) if z>=DH+J-.02 else ((a,min(b,-HO)),(max(a,HO),b))):
                p=max(p,t0); q=min(q,t1)
                if q-p>.06: k+=1; brick(q-p,((p+q)/2,y,z),k)
put(mat='plaster')                                                                  # mud plaster on the front, fallen off here and there
def skin_(u,v):
    x=(u-.5)*(WW-.02); z=v*(WH-.02); return Vector((x,-WT/2-.014-.005*NZ.noise((x*3,z*3,2))-.002*NZ.noise((x*13,z*13,7)),z))
o=cloth(skin_,220,190,0,'plaster',3); bm=bmesh.new(); bm.from_mesh(o.data)
def gone(c):
    x,z=c.x,c.z
    if abs(x)<HO-.008 and z<DH+J-.008: return True
    if x<edge(z,-1)+.05+.05*NZ.noise((z*6,1,1)) or x>edge(z,1)-.05+.05*NZ.noise((z*6,7,1)): return True
    return NZ.noise((x*1.3+2.2,z*1.5,5.5))+.35*NZ.noise((x*5,z*5,1))>.36 or z>WH-.16+.06*NZ.noise((x*5,2,2))
bmesh.ops.delete(bm,geom=[f for f in bm.faces if gone(f.calc_center_median())],context='FACES')
bmesh.ops.delete(bm,geom=[v for v in bm.verts if not v.link_faces],context='VERTS')
for _ in range(9):                                                                  # no steps along the broken edge
    E=[v for v in bm.verts if v.is_boundary and not(abs(abs(v.co.x)-HO)<.03 and v.co.z<DH+J)]; bmesh.ops.smooth_vert(bm,verts=E,factor=.5,use_axis_x=True,use_axis_z=True,use_axis_y=False)
bm.to_mesh(o.data); bm.free(); apply(o,'SOLIDIFY',thickness=.022,offset=1)
put(mat='timber')
def plank(w,d,h,at,turn=None,seed=0):
    o=box(w,d,h,(0,0,0),.008,3,'timber'); fine(o,3); rough(o,.0035,.10,seed)
    if turn: o.data.transform(turn)
    o.data.transform(Matrix.Translation(at)); return o
FY=-WT/2-.030                                                                       # its front stands a little before the plaster
for s in(1,-1): plank(J,.17,DH,(s*(DW/2+J/2),FY+.085,0),seed=s+3)
plank(DW+2*J+.16,.17,J,(0,FY+.085,DH),seed=9); plank(DW+.02,.26,.055,(0,FY+.13,0),seed=11)   # the top of the frame, and the sill
put(mat='darkstone'); rock((-HO-.28,FY-.18,.05),.30,4,'stone',.2,.4,3)
put(mat='earth',rise=False)
def ground(u,v): a=2*pi*u; r=v**.8; e=max(0,(v-.85)/.15); x,y=r*cos(a)*1.72*(1+.05*NZ.noise((cos(a)*2,sin(a)*2,1))),r*sin(a)*1.02*(1+.05*NZ.noise((cos(a)*2,sin(a)*2,5)))-.42; return Vector((x,y,(.022+.006*NZ.noise((x*4,y*4,1)))*(1-e**2)))
cloth(ground,100,40,0,'earth',4)
# ---- 1: the basin with the blood, and a bunch of hyssop
B=Vector((.64,-.74,.020)); put(step=1,mat='pottery',rise=True)
lathe([(0,0),(.075,0),(.080,.006),(.078,.014),(.118,.050),(.142,.092),(.150,.100),(.147,.108),(.136,.103),(.110,.060),(.070,.026),(0,.020)],72,B,'pottery',n=4,sharp=60)
put(mat='blood'); lathe([(0,.064),(.070,.064),(.1135,.0642)],48,B,'blood',n=0,sharp=0)
put(mat='herb')
def hyssop(M,n=15,l=.34,seed=3):
    Q=random.Random(seed); S=[]; LV=[]; bm=bmesh.new()
    for i in range(n):
        a=i*2.4; q=.010*sqrt(i/n); w=.075*sqrt((i+.5)/n); P=[Vector((q*cos(a),q*sin(a),0)),Vector((q*cos(a)*1.1,q*sin(a)*1.1,l*.35)),Vector((w*.6*cos(a),w*.6*sin(a),l*.7)),Vector((w*cos(a),w*sin(a),l*Q.uniform(.92,1.1)))]
        P=catmull(P,5); S.append(tube(P,lambda k:.0022-.0010*k,5,'herb'))
        for j in range(5,len(P)):
            for s_ in range(3):
                p=P[j]; b=Q.uniform(0,6.3); d=Vector((cos(b),sin(b),.55)).normalized(); h=Q.uniform(.012,.020)*(1.15-.4*j/len(P)); t=d.orthogonal().normalized()*h*.34; V=[bm.verts.new(c) for c in(p,p+d*h*.5+t,p+d*h,p+d*h*.5-t)]; bm.faces.new(V)
        S.append(lathe([(0,-.006),(.0055,-.002),(.0065,.006),(.004,.014),(0,.018)],8,P[-1],'herb',n=2))
    o=mesh('leaves',bm,'herb',sharp=0); apply(o,'SOLIDIFY',thickness=.0012); S.append(o); S=join(S); S.data.transform(M); return S
TIP=B+Vector((-.05,.01,.075)); DIR=Vector((-.34,.05,.52)).normalized(); MH=Matrix.Translation(TIP+DIR*.27)@Vector((0,0,1)).rotation_difference(-DIR).to_matrix().to_4x4(); hyssop(MH)
c=TIP+DIR*.215; a_=DIR.orthogonal().normalized(); b_=DIR.cross(a_); rope([c+DIR*.004*i+a_*.0135*cos(i*.9)+b_*.0135*sin(i*.9) for i in range(22)],.0022,30,'rope',seg=5)
# ---- 2: the blood on the top and on the two sides of the frame
put(step=2,mat='blood',rise=False)
def smear(A,B,w,y,seed,vertical=True,k=90,m=14):
    """A mark put on with the bunch of herbs: broad strokes with ragged ends, and drops that have run down."""
    A,B=Vector(A),Vector(B); d=(B-A); l=d.length; d.normalize(); n=Vector((d.z,0,-d.x)); bm=bmesh.new(); V={}
    for i in range(k+1):
        for j in range(m+1):
            s=i/k; t=j/m*2-1; V[i,j]=bm.verts.new(A+d*(l*s)+n*(t*w/2)+Vector((0,-.0016-.0012*max(0,NZ.noise((i*.3,j*1.7,seed))),0)))
    for i in range(k):
        for j in range(m):
            s=(i+.5)/k; t=(j+.5)/m*2-1; streak=NZ.noise((t*6.5+seed,s*l*2.2,seed))+.55*NZ.noise((t*19,s*l*3.1,seed+4)); end=min(s,1-s)*l/.10; lim=.62-.28*max(0,1-end)*1.6-.9*max(0,abs(t)-.72)
            if streak<lim: bm.faces.new((V[i,j],V[i+1,j],V[i+1,j+1],V[i,j+1]))
    bmesh.ops.delete(bm,geom=[v for v in bm.verts if not v.link_faces],context='VERTS'); bmesh.ops.smooth_vert(bm,verts=bm.verts,factor=.45,use_axis_x=True,use_axis_z=True,use_axis_y=False); bmesh.ops.smooth_vert(bm,verts=bm.verts,factor=.45,use_axis_x=True,use_axis_z=True,use_axis_y=False)
    o=mesh('smear',bm,'blood',sharp=0); o.data.transform(Matrix.Translation((0,y,0)))
    for p in o.data.polygons:
        if p.normal.y>0: p.flip()
    return o
Y=FY-.0030
for s in(1,-1):
    x=s*(DW/2+J/2); smear((x,0,.72+.05*s),(x,0,1.70),.112,Y,3+s)
    for i in range(7): xx=x+R.uniform(-.045,.045); z=.72+.05*s+R.uniform(.0,.10); l=R.uniform(.06,.24); tube([(xx,Y-.0008,z),(xx+.002,Y-.0008,z-l*.5),(xx,Y-.0008,z-l)],lambda k:.0026+.0026*max(0,k-.8)/.2,6,'blood',flat=.5)
smear((-.47,0,DH+J/2),(.47,0,DH+J/2+.004),.110,Y,8,k=110)
for i in range(9): xx=R.uniform(-.42,.42); l=R.uniform(.03,.045); z=DH+.040; tube([(xx,Y-.0008,z),(xx,Y-.0008,z-l)],lambda k:.0026+.002*max(0,k-.7)/.3,6,'blood',flat=.5)
# ---- 3: the door is shut: no one goes out until morning
put(step=3,mat='oldwood',rise=True); n=5; w=(DW-.012)/n; YD=FY+.115
for i in range(n): o=box(w-.004,.040,DH-.075,(-DW/2+.006+w*(i+.5),YD,.060),.005,2,'oldwood'); fine(o,2); rough(o,.0022,.09,i)
for z in(.32,.98,1.60): box(DW-.06,.030,.105,(0,YD-.034,z),.006,2,'oldwood'); [lathe([(0,.008),(.009,.006),(.012,0),(0,0)],12,mat='iron',n=2).data.transform(stand((-DW/2+.006+w*(i+.5),YD-.049,z+.0525+(.022 if i%2 else -.022)),(0,-1,0))) for i in range(n)]
put(mat='iron'); P=[Vector((DW/2-.13+.040*cos(t),YD-.062+.012*sin(t*.5),.86+.040*sin(t))) for t in[2*pi*i/28 for i in range(28)]]; tube(P,.0060,10,'iron',closed=True); lathe([(0,.020),(.007,.018),(.010,0),(0,0)],12,mat='iron',n=2).data.transform(stand((DW/2-.13,YD-.030,.90),(0,-1,0)))
save('passover')
