"""The basket of papyrus in which Moses lay among the reeds by the bank of the Nile, Exodus 2:3-6, coated with bitumen and pitch. The word is
tevah, the word for Noah's ark; it has a cover, for Pharaoh's daughter opened it (2:6). It is coiled, the way baskets of Egypt were made."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
from mathutils import noise as NZ
new(); random.seed(2); R=random.Random(2); A,B,H=.37,.215,.25                          # half its length, half its width, its height
def oval(a,t,k=2.5): c,s=cos(t),sin(t); return (abs(c)**(2/k)*(1 if c>=0 else -1),abs(s)**(2/k)*(1 if s>=0 else -1))
def wall(t,z,out=0):
    q=z/H; f=.80+.20*sin(min(1,q*1.12)*pi/2); x,y=oval(1,t); d=Vector((x/A,y/B,0)).normalized(); return Vector((x*A*f,y*B*f,z+.016*abs(x)**3*q))+d*out
def coil(P,r,mat,n=7):
    """One round of the coil: a bundle of papyrus sewn over with strips, which shows as slanting ridges."""
    P=[Vector(p) for p in P]; L=[0]
    for a,b in zip(P,P[1:]+P[:1]): L.append(L[-1]+(b-a).length)
    F=frames(P+[P[0]],up=(0,0,1)); bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); rg=[]; k=round(L[-1]/.021)
    for i,p in enumerate(P):
        s,u=F[i]; ph=2*pi*k*L[i]/L[-1]; rg.append([])
        for j in range(n): a=2*pi*j/n; q=r*(1+.16*max(0,sin(ph+a))**.6); v=bm.verts.new(p+s*q*cos(a)+u*q*sin(a)); v[G]=(r*a*1.2,L[i]*.9,0); rg[-1].append(v)
    for i in range(len(rg)):
        a,b=rg[i],rg[(i+1)%len(rg)]
        for j in range(n): bm.faces.new((a[j],a[(j+1)%n],b[(j+1)%n],b[j]))
    return mesh('coil',bm,mat,sharp=0)
N=210; TT=[2*pi*i/N for i in range(N)]; rc=.0125; DZ=.0205
put(step=0,mat='straw',rise=True)
base=cloth(lambda u,v:Vector((wall(2*pi*u,.010).x*v,wall(2*pi*u,.010).y*v,.006)),60,8,.010,'straw')
m=int((H-.01)/DZ)
for j in range(m+1): coil([wall(t,.0125+j*DZ) for t in TT],rc,'straw')
lin=cloth(lambda u,v:wall(2*pi*u,.008+(H-.012)*v,-.010),90,10,0,'straw')               # closes the gaps between the rounds
for s in(0,pi): P=[wall(s+x*.30,H-.012+.045*(1-(x)**2),.012) for x in[-1+2*i/16 for i in range(17)]]; rope(P,.0075,9,'rope',strands=3,seg=6)
# ---- 1: coated with bitumen and pitch, which keeps the water out
put(step=1,mat='bitumen',rise=True); ZP=.165
def pitch(u,v):
    t=2*pi*u; e=ZP+.016*NZ.noise((cos(t)*3,sin(t)*3,1))+.010*sin(t*9+1)+.006*sin(t*23); z=-.001+e*v; j=(z-.0125)/DZ; k=.0042*abs(cos(pi*j)); return wall(t,max(0,z),.0150+k*.8+.0016*NZ.noise((cos(t)*14,sin(t)*14,z*40)))-Vector((0,0,.001))
cloth(pitch,220,48,0,'bitumen'); rimp=[pitch(i/220,1) for i in range(220)]; tube([p-Vector((0,0,.002)) for p in rimp],lambda k:.0032+.0014*sin(k*80),6,'bitumen',closed=True)
for i in range(13):                                                                 # where it ran down from the brush, or up
    t=R.uniform(0,2*pi); P=[wall(t+.004*sin(j),ZP+.030-j*.008,.0140) for j in range(6)]; tube(P,lambda k:.0038*(.45+.55*k),6,'bitumen')
cloth(lambda u,v:Vector((wall(2*pi*u,0).x*v*1.05,wall(2*pi*u,0).y*v*1.05,-.0015)),60,4,0,'bitumen')
# ---- 2: the child, wrapped in linen, on a bed of cloth
put(step=2,rise=False,mat='linen')
def bed(u,v): x,y=(u-.5)*2,(v-.5)*2; f=.93; px,py=x*A*f*.92*sqrt(1-.32*y*y),y*B*f*.92*sqrt(1-.32*x*x); e=max(abs(x),abs(y)); return Vector((px,py,.070+.062*e**5+.006*sin(x*9+y*4)*sin(y*8)+.004*NZ.noise((x*6,y*6,2))))
cloth(bed,54,40,.004,'whitelinen')
def child(u,v):
    """The wrapped body, u round it and v from the feet to the neck."""
    x=-.205+.315*v; w=.046+.030*sin(pi*min(1,.15+v*.72))**1.1; w*=min(1,sqrt(max(0,1-((.10-v)/.10)**2)) if v<.10 else 1)+.0; h=w*.86; a=2*pi*u; f=.0022*sin(v*58+2.2*sin(a+.6))+.0014*sin(v*97-a*2); return Vector((x,(w+f)*cos(a),.128+(h+f)*sin(a)))
cloth(child,56,90,.0,'linen')
for k in range(7):                                                                  # the bands round it
    v0=.13+.125*k; cloth(lambda u,v:(lambda p,c:p+(p-c).normalized()*.0030)(child(u,v0+.050*v+.030*sin(2*pi*u+k)),Vector((-.205+.315*(v0+.05*v),0,.128))),50,4,.0016,'whitelinen')
L=load(('body',),'posed-baby.blend')+load(('eyes',),'posed-baby.blend'); J={k:Vector(v) for k,v in json.load(open(BUILD+'/joints-baby.json')).items()}; B_=L[0]; zt=max(v.co.z for v in B_.data.vertices); nz=J['neck01'].z; K=.142/(zt-nz+.01)
bm=bmesh.new(); bm.from_mesh(B_.data); bmesh.ops.delete(bm,geom=[v for v in bm.verts if v.co.z<nz-.02],context='VERTS'); bm.to_mesh(B_.data); bm.free()
HEAD=Matrix.Translation((.095,0,.128))@Matrix.Rotation(radians(6),4,'X')@Matrix.Rotation(pi/2-.20,4,'Y')@Matrix.Rotation(-pi/2,4,'Z')@Matrix.Scale(K,4)@Matrix.Translation(-Vector((J['neck01'].x,J['neck01'].y,nz)))
bpy.data.objects.remove(L[1]); B_.data.transform(HEAD); B_['mat']='skin'; print('BABY',K,[round(f(v.co[k] for v in B_.data.vertices),3) for k in range(3) for f in(min,max)])
# ---- 3: the cover
put(step=3,part='lid',mat='straw',rise=False)
def cover(t,q,out=0): x,y=oval(1,t); return Vector((x*(A+.014)*q,y*(B+.014)*q,H+.018+.016*abs(x*q)**3+.050*(1-q**2.2)+out))
Q=int(B/ .0215)
for j in range(Q+1):
    q=1-j/(Q+.6); n=max(40,int(N*q)); coil([cover(2*pi*i/n,q) for i in range(n)],.0122,'straw')
cloth(lambda u,v:cover(2*pi*u,v,-.006),90,12,0,'straw')
P=[Vector((-.060+.12*i/12,0,H+.066+.034*sin(pi*i/12))) for i in range(13)]; rope(P,.0075,7,'rope',strands=3,seg=6)
# ---- 4: among the reeds by the bank of the Nile
put(step=4,part='',mat='water',rise=True)
def nile(u,v):
    a=2*pi*u; x0,y0=oval(1,a); x0*=A*.80; y0*=B*.80; k=1+.05*sin(a*3+1)+.03*sin(a*7); x1,y1=.80*k*cos(a),.56*k*sin(a); x,y=x0+(x1-x0)*v,y0+(y1-y0)*v; return Vector((x,y,.030+(.0028*sin(x*19+y*7)+.0022*sin(y*31-x*9)+.0016*sin(x*41+y*23))*min(1,v*8)-.004*max(0,v*20-19)))
cloth(nile,150,40,0,'water')
def stalk(x,y,h,lean,kind):
    d=Vector((lean[0],lean[1],0)); P=[Vector((x,y,0))+d*(h*q**1.8)+Vector((0,0,h*q)) for q in[i/8 for i in range(9)]]; tube(P,lambda k:.0062*(1-.45*k),6,'leaf'); e=P[-1]; dd=(P[-1]-P[-2]).normalized()
    if kind:                                                                        # papyrus: a head of thin rays
        for i in range(34): a=R.uniform(0,2*pi); s=R.uniform(.25,1.05); l=R.uniform(.11,.17); q=(Vector((cos(a)*s,sin(a)*s,1))).normalized(); tube([e,e+q*l*.5,e+q*l+Vector((cos(a),sin(a),-.5))*l*.16*s],.0011,3,'leaf')
    else:
        for i in range(3): a=R.uniform(0,2*pi); z=R.uniform(.12,.6); o=P[int(z*8)]; l=R.uniform(.25,.42); tube([o,o+Vector((cos(a)*l*.16,sin(a)*l*.16,l*.55)),o+Vector((cos(a)*l*.5,sin(a)*l*.5,l*.86)),o+Vector((cos(a)*l*.82,sin(a)*l*.82,l*.84))],lambda k:.0070*(1-.85*k),4,'leaf',flat=.16)
for i in range(58):
    a=R.uniform(radians(12),radians(168)) if i<44 else R.choice((R.uniform(radians(172),radians(200)),R.uniform(radians(-20),radians(8)))); r=R.uniform(1.0,1.0+.55*R.random()); x,y=cos(a)*.53*r,sin(a)*.34*r; stalk(x,y,R.uniform(.62,1.15),(R.uniform(-.14,.14),R.uniform(-.10,.14)),i%3==0)
bpy.context.scene['lifts']=json.dumps({'lid':[0,.12,.30]})
save('basket')
