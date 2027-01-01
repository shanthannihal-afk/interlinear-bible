"""Walls of single stones, roofs, columns and steps, for the buildings of January 2027."""
from kit import *
from mathutils import noise as NZ
class Stones:
    """Collects where each kind of stone goes, and lays them all at the end (lay)."""
    def __init__(s,mat='limestone',seed=1,kinds=4,rough_=.035,size=(.42,.40,.22),bevel=.03):
        s.R=random.Random(seed); s.size=size; s.kinds=[]; s.P=[[] for _ in range(kinds)]
        for k in range(kinds):
            o=box(*size,(0,0,-size[2]/2),bevel,1,mat)
            if rough_: rough(o,rough_,.35,seed*10+k)
            s.kinds.append(o)
    def at(s,M): s.P[s.R.randrange(len(s.P))].append(M)
    def lay(s):
        for o,P in zip(s.kinds,s.P):
            if P: again(o,P)
            else: bpy.data.objects.remove(o)
def drywall(S,P,base,height,slope=.06,gaps=(),top=.25):
    """A wall of field stones along the points P (x, y); base(x, y) is the ground; gaps are pieces (from, to) of its length that stay open."""
    P=[Vector((p[0],p[1],0)) for p in P]; A=[0]
    for a,b in zip(P,P[1:]): A.append(A[-1]+(b-a).length)
    L,W,H=S.size; R=S.R; n=int(height/(H*.92))
    for j in range(n):
        x=-R.uniform(0,L*.6)
        while x<A[-1]:
            l=L*R.uniform(.72,1.25); c=x+l/2; x+=l*.985
            if not 0<=c<=A[-1] or any(g0<c<g1 for g0,g1 in gaps) or (j==n-1 and R.random()<top): continue
            i=max(0,min(len(P)-2,next((k for k in range(len(A)-1) if A[k+1]>=c),len(P)-2))); p=P[i].lerp(P[i+1],(c-A[i])/(A[i+1]-A[i])); d=(P[i+1]-P[i]).normalized(); q=Vector((-d.y,d.x,0))*R.uniform(-.03,.03)
            S.at(Matrix.Translation(p+q+Vector((0,0,base(p.x,p.y)+H*.92*(j+.5)-.03+R.uniform(-.012,.012))))@Matrix.Rotation(math.atan2(d.y,d.x)+R.uniform(-.06,.06)+(pi if R.random()<.5 else 0),4,'Z')@Matrix.Rotation(R.uniform(-.06,.06),4,'Y')@Matrix.Diagonal((l/L,(1-slope*j)*R.uniform(.94,1.05),R.uniform(.96,1.08),1)))
def pieces(a,b,z,gaps):
    """What is left of a row from a to b at the height z when the openings (x0, x1, z0, z1) are taken out."""
    out=[(a,b)]
    for g in gaps:
        if g[2]<z<g[3]: out=[q for p0,p1 in out for q in((p0,min(p1,g[0])),(max(p0,g[1]),p1)) if q[1]-q[0]>.02]
    return out
def ashlar(S,M,length,height,gaps=(),z0=0.,bond=.5):
    """A wall of squared stones: M places its lower left corner, x runs along it; openings as in pieces."""
    L,W,H=S.size; R=S.R
    for j in range(int(round(height/H))):
        z=z0+H*(j+.5)
        for p0,p1 in pieces(0,length,z,gaps):
            x=p0; first=(j%2)*bond
            while x<p1-.01:
                l=L*(first if first and x==p0 else R.uniform(.8,1.2)); first=0
                if p1-x-l<L*.45: l=p1-x if p1-x<L*1.45 else (p1-x)/2
                S.at(M@Matrix.Translation((x+l/2,0,z))@Matrix.Diagonal((l/L,1,1,1))); x+=l
def turned(x,y,a,z=0): return Matrix.Translation((x,y,z))@Matrix.Rotation(a,4,'Z')
def rubble(S,at,r,h,n):
    """A heap of stones."""
    R=S.R
    for k in range(n): a=R.uniform(0,2*pi); q=sqrt(R.random())*r; S.at(Matrix.Translation((at[0]+q*cos(a),at[1]+q*sin(a),at[2]+max(0,h*(1-(q/r)**1.4))*R.uniform(.3,1)))@Matrix.Rotation(R.uniform(0,6),4,'Z')@Matrix.Rotation(R.uniform(-.5,.5),4,'X')@Matrix.Scale(R.uniform(.6,1.0),4))
def column(h,r,mat='limestone',cap='plain',seg=18):
    """A column on a base, with its capital, as one mesh."""
    L=[lathe([(0,0),(r*1.42,0),(r*1.42,r*.34),(r*1.16,r*.36),(r*1.30,r*.50),(r*1.30,r*.62),(r*1.10,r*.74),(r,r*.86),(r*.99,h*.4),(r*.90,h-r*1.05),(r*1.02,h-r*1.03),(r*1.02,h-r*.93),(r*.92,h-r*.90),(r*1.30,h-r*.42),(r*1.32,h-r*.36),(0,h-r*.36)],seg,mat=mat,n=0,sharp=30)]
    L.append(box(r*2.8,r*2.8,r*.37,(0,0,h-r*.37),0,1,mat)); return join(L)
def tiles(M,length,width,rise,mat='pottery',step=.45,thick=.10,up=.05,rows=None):
    """One slope of a tiled roof: M places its lower left corner, x along the eaves, y up the slope."""
    n=max(2,int(length/step)); m=rows or max(1,int(width/2.2)); bm=bmesh.new(); V=[]
    for j in range(m+1):
        r=[]
        for i in range(n):
            x0=length*i/n; w=length/n
            for k,z in((0,0),(.52,0),(.64,up),(.86,up)): r.append(bm.verts.new(M@Vector((x0+w*k,width*j/m,rise*j/m+z))))
        r.append(bm.verts.new(M@Vector((length,width*j/m,rise*j/m)))); V.append(r)
    for a,b in zip(V,V[1:]):
        for i in range(len(a)-1): bm.faces.new((a[i],a[i+1],b[i+1],b[i]))
    o=mesh('tiles',bm,mat,smooth=False); apply(o,'SOLIDIFY',thickness=thick,offset=-1); even(o,4) if length>8 else None; return o
def sitting(coat='wool',belt='redwool',budget=1500,head=None,seat=.42,man=True):
    """One of folk, sitting on a bench of the height seat and looking to -y; his back is at y = 0.16."""
    L=folk(coat,belt,budget,head,man=man); dz=seat-.80; out=[]
    for o in L:
        bm=bmesh.new(); bm.from_mesh(o.data); skin=o['mat']=='skin'; bmesh.ops.delete(bm,geom=[v for v in bm.verts if (v.co.z<.90 and not skin and not(abs(v.co.x)>.25 and v.co.z>.72))],context='VERTS')
        for v in bm.verts:
            if skin and v.co.z<.14: v.co.y-=.43
            else: v.co.z+=dz
        if len(bm.verts)<3: bm.free(); bpy.data.objects.remove(o); continue
        bm.to_mesh(o.data); bm.free(); out.append(o)
    C=catmull([Vector((0,.01,seat+.22)),Vector((0,-.05,seat+.13)),Vector((0,-.25,seat+.095)),Vector((0,-.43,seat+.07)),Vector((0,-.525,seat-.05)),Vector((0,-.535,seat*.5)),Vector((0,-.545,.05))],3); n=len(C)-1; R=[]
    for i,c in enumerate(C):
        t=i/n; d=(C[min(n,i+1)]-C[max(0,i-1)]).normalized(); s=Vector((1,0,0)); u=d.cross(s); w=.185+.03*sin(pi*t)+.03*max(0,t-.7); h=.135-.045*min(1,t*2)+.03*max(0,t-.7); R.append([c+s*(w*cos(a))+u*(h*sin(a)*(1+.10*abs(cos(a*2)))) for a in[2*pi*k/16 for k in range(16)]])
    o=loft(R,coat,sharp=0); out.append(o); G={}
    for o in out: G.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G.values()]
def crowd(K,places):
    """Lays the people K (each a list of parts) at the places, each place (matrix, which)."""
    P=[[] for _ in K]
    for M,i in places: P[i%len(K)].append(M)
    for k,p in zip(K,P):
        for o in k:
            if p: again(o,p)
            else: bpy.data.objects.remove(o)
def lying(K): return Matrix.Rotation(pi/2,4,'X')@Matrix.Diagonal((.9,.85,1,1))
