# The tower of Babel, Genesis 11:1-9, as a stepped tower of Babylon (Etemenanki: a base of about 91 m), left unfinished. Burnt brick outside, laid in bitumen with mats of reed.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(11); R=random.Random(11)
def stage(w,d,z,h,n,step,mat='brick',lean=.035,crown=True):
    """One stage: leaning walls with shallow buttresses, lines of reed and bitumen, a parapet."""
    put(step=step,mat=mat,rise=True); bw=w/(2*n+1); dp=min(.9,w*.012)
    def ring(k,zz):
        P=[]; 
        for sx,sy,L_ in((0,-1,w),(1,0,d),(0,1,w),(-1,0,d)):
            m=2*n+1
            for i in range(m):
                for e in(0,1): t=-.5+(i+e)/m; o=(L_ and (d if sy else w)/2)-k+(dp if i%2==0 else 0); a=t*(L_-2*k+2*dp); P.append((a*(1 if sy<0 else -1) if sy else sx*o, sy*o if sy else a*(1 if sx>0 else -1),zz))
        return P
    rows=[ring(0,z)]+[ring(lean*h*i/4,z+h*i/4) for i in range(1,5)]; o=loft(rows,mat,ends=(False,True),smooth=False); even(o,6.5); k=lean*h
    q=max(2,round(h/3.2)); 
    for i in range(1,q): zz=z+h*i/q; r=ring(lean*h*i/q-.13,zz); tube([p for p in r],.13,4,'bitumen',closed=True,up=(0,0,1))
    if crown:
        W_,D_=w-2*k+2*dp,d-2*k+2*dp; moulding(z+h,[(-1.1,0),(.05,0),(.05,1.05),(-.75,1.05),(-.75,.02)],W_,D_,mat,sharp=0); a=box(.95,.80,.55,(0,0,1.05),.03,1,mat); P=[]
        for s in(1,-1): m=round(W_/2.1); P+=[Matrix.Translation((-W_/2+W_*(i+.5)/m,s*(D_/2-.35),z+h)) for i in range(m)]; m2=round(D_/2.1); P+=[Matrix.Translation((s*(W_/2-.35),-D_/2+D_*(i+.5)/m2,z+h))@Matrix.Rotation(pi/2,4,'Z') for i in range(m2)]
        again(a,P)
S=[(91,33,7),(78,18,6),(60,7,5),(51,7,4),(42,7,3)]; z=1.2
put(step=0,mat='mud',rise=True); o=box(112,118,1.2,(0,-6,0),.05,1,'mud'); even(o,7); 
for i in range(40): rock((R.uniform(-60,60),R.choice((-1,1))*R.uniform(60,66)-4,.0),R.uniform(.8,2.2),i,'mud',.25,.5,2)
def stairs(z0,z1,y0,length,w,step):
    n=round((z1-z0)/.62); put(step=step,mat='brick',rise=True); o=box(w,length/n+.02,.62,(0,0,0),0,1,'brick'); again(o,[Matrix.Translation((0,y0+length*(i+.5)/n,z0+(z1-z0)*i/n)) for i in range(n)])
    bm=bmesh.new(); 
    for s in(1,-1):
        for x0,x1 in((s*w/2,s*(w/2+1.3)),):
            q=[(y0-1,z0),(y0+length,z0),(y0+length,z1+1.2),(y0-1,z0+1.4)]; A=[bm.verts.new((x0,y,zz)) for y,zz in q]; B_=[bm.verts.new((x1,y,zz)) for y,zz in q]; bm.faces.new(A); bm.faces.new(B_)
            for j in range(4): bm.faces.new((A[j],A[(j+1)%4],B_[(j+1)%4],B_[j]))
    even(mesh('cheeks',bm,'brick',smooth=False),6); bm=bmesh.new(); A=[bm.verts.new((x,y,zz)) for x in(-w/2,w/2) for y,zz in((y0+.3,z0),(y0+length,z0),(y0+length,z1-.7))]; bm.faces.new(A[:3]); bm.faces.new(A[3:]); [bm.faces.new((A[a],A[b],A[b+3],A[a+3])) for a,b in((0,1),(1,2),(2,0))]; mesh('core',bm,'brick',smooth=False)
z0=1.2; Zs=[]
for i,(w,h,n) in enumerate(S): stage(w,w,z0,h,n,i,'brick'); Zs.append((w,z0,h)); z0+=h
front=-(91/2+.9); stairs(1.2,1.2+33+18,front-29,29+7.4,9,1)      # the great stair to the second stage
def side(s):                                                       # two flights along the front, to the first stage
    n=46; put(step=0,mat='brick',rise=True); L_=39; o=box(L_/n+.02,5.4,.72,(0,0,0),0,1,'brick'); again(o,[Matrix.Translation((s*(45.5-L_*(i+.5)/n),front-2.6,1.2+33*i/n)) for i in range(n)]); bm=bmesh.new(); A=[]
    for y in(front-5.3,front-6.4): A.append([bm.verts.new((s*x,y,zz)) for x,zz in((46.5,1.2),(5.8,1.2),(5.8,35.4),(46.5,2.6))])
    bm.faces.new(A[0]); bm.faces.new(A[1])
    for j in range(4): bm.faces.new((A[0][j],A[0][(j+1)%4],A[1][(j+1)%4],A[1][j]))
    even(mesh('cheek',bm,'brick',smooth=False),6)
    bm=bmesh.new(); A=[[bm.verts.new((s*x,y,zz)) for x,zz in((45.5,1.2),(6,1.2),(6,33.3))] for y in(front-5.3,front+.5)]; bm.faces.new(A[0]); bm.faces.new(A[1]); [bm.faces.new((A[0][a],A[0][b],A[1][b],A[1][a])) for a,b in((0,1),(1,2),(2,0))]; mesh('core',bm,'brick',smooth=False)
side(1); side(-1)
for i in range(2,5): w,zz,h=Zs[i]; stairs(zz,zz+h,-w/2-4.6,5.4,4,i)
# the last stage: walls begun and left, with scaffolds, bricks and a ramp for them
w=33; zz=z0; put(step=5,mat='brick',rise=True); n=5; bw=2.2
for sx,sy,a in((0,-1,0),(1,0,pi/2),(0,1,pi),(-1,0,-pi/2)):
    m=22; b_=[]
    for i in range(m):
        t=(i+.5)/m; h=max(.5,3.6+2.8*NZ.noise((t*3.1+sx*5,sy*7+a,1))+1.5*NZ.noise((t*9,a,4))); h=round(h/.34)*.34; o=box(w/m+.002,bw+(.5 if i%4<2 else 0),h,(0,0,0),0,1,'brick'); o.data.transform(Matrix.Rotation(a,4,'Z')@Matrix.Translation(((t-.5)*w,-(w/2-bw/2),zz))); b_.append(o)
    join(b_)
o=box(w-2*bw,w-2*bw,1.3,(0,0,zz),0,1,'mud'); even(o,3)
pole_=tube([(0,0,i*1.55) for i in range(6)],lambda t:.14*(1-.3*t),7,'bark',grainy=True); P=[]; 
for sx,sy,a in((0,-1,0),(1,0,pi/2)):
    M=Matrix.Rotation(a,4,'Z'); P+=[M@Matrix.Translation(((i-4)*3.6,-(w/2+q),zz)) for i in range(9) for q in(.7,2.3)]
    for lev in(2.2,4.5,6.6):
        for q in(.7,2.3): o=tube([(-15,-(w/2+q),zz+lev-.12),(0,-(w/2+q),zz+lev-.15),(15,-(w/2+q),zz+lev-.12)],.09,6,'bark'); o.data.transform(M)
        if lev<6: o=box(29,1.7,.10,(0,-(w/2+1.5),zz+lev),.01,1,'oldwood'); o.data.transform(M)
again(pole_,P)
br=box(.33,.33,.09,(0,0,0),.008,1,'brick'); Q=[]
for cx,cy,zq in((-8,-19.3,zz),(6,-19.4,zz),(0,-3,zz+1.3),(7,6,zz+1.3),(-9,4,zz+1.3),(-52,-63,1.2),(-46,-64.5,1.2),(47,-63.5,1.2)):
    for k in range(6):
        for i in range(6-k//2):
            for j in range(5-k//2): Q.append(Matrix.Translation((cx+(i-2.5)*.36+R.uniform(-.02,.02),cy+(j-2)*.36,zq+k*.092)))
big=[M for M in Q]; again(br,big); 
for x,y,zq in((3,-19.2,zz),(-3.5,-1,zz+1.3),(2,5,zz+1.3)): lathe([(0,0),(.35,0),(.62,.30),(.66,.62),(.60,.62),(.5,.35),(0,.3)],20,(x,y,zq),'pottery',n=2); lathe([(0,.50),(.60,.50)],18,(x,y,zq),'bitumen',n=0)
for i in range(3): bar([(-14+i*14,-w/2-3.6,zz-.0),(-14+i*14+3.0,-w/2-3.4,zz+2.2)],.5,.10,'oldwood')
save('babel')
