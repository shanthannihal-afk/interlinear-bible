"""The two cherubim of the innermost room of Solomon's Temple, 1 Kings 6:20-28; 2 Chronicles 3:10-13: olive wood overlaid with gold, ten cubits high, each wing
five cubits; they stand on their feet and look towards the house; under their wings stood the Ark (1 Kings 8:6-7)."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(8); C=CUBIT; W=20*C; D1=W/2; GX=.0
# ---- 0: the innermost room, twenty cubits each way, cut open
put(step=0,mat='gold',rise=True); T=.25
nx=10
for i in range(nx):
    for j in range(nx): box(W/nx-.006,W/nx-.006,.10,(-W/2+W/nx*(i+.5),-W/2+W/nx*(j+.5),-.0),.006,1)
ZF=.10; bays=8
pn=join([box(W/bays-.01,.10,W,(0,0,0),.012,1)]+[tube([(x,-.055,z) for x,z in((-W/bays/2+.10,a),(W/bays/2-.10,a),(W/bays/2-.10,b),(-W/bays/2+.10,b))],.020,6,closed=True) for a,b in((.35,2.9),(3.3,5.9),(6.3,8.7))]); pn['bake']='open'
again(pn,[Matrix.Translation((-W/2+W/bays*(i+.5),W/2+.05,ZF)) for i in range(bays)])
low=join([box(W/bays-.01,.10,2.6,(0,0,0),.012,1)]+[tube([(x,-.055,z) for x,z in((-W/bays/2+.10,.35),(W/bays/2-.10,.35),(W/bays/2-.10,2.3),(-W/bays/2+.10,2.3))],.020,6,closed=True)]); low['bake']='open'
again(low,[Matrix.Translation((s*(W/2+.05),-W/2+W/bays*(i+.5),ZF))@Matrix.Rotation(-s*pi/2,4,'Z') for s in(1,-1) for i in range(bays//2,bays)])
def rose():
    L=[lathe([(0,.045),(.05,.03),(.06,0)],12,n=2,sharp=0)]
    for k in range(8): a=2*pi*k/8; L.append(feather([Vector((cos(a)*r,sin(a)*r,.02+.03*sin(r*14))) for r in[.05,.12,.20]],.06,(-sin(a),cos(a),0),3,'gold',.2,.1))
    return join(L)
again(rose(),[Matrix.Translation((-W/2+W/bays*(i+.5),W/2-.01,ZF+z))@Matrix.Rotation(pi/2,4,'X') for i in range(bays) for z in(3.10,6.10)])
# ---- 1: two cherubim of olive wood overlaid with gold, ten cubits high, ten cubits from wing tip to wing tip
put(step=1,mat='gold',rise=True)
def great():
    k=10*C/1.70; L=[]
    for o in load(('body','hair','skirt','tunic','sleeve.L','sleeve.R','eyes'),'figure-person.blend'):
        n=o.name.split('.')[0]; o['mat']='goldskin' if n in('body','eyes') else 'goldcloth'; o.data=o.data.copy(); o.data.transform(o.matrix_world); o.matrix_world=Matrix(); T_=sum(len(p.vertices)-2 for p in o.data.polygons)
        if n=='body': bm=bmesh.new(); bm.from_mesh(o.data); bmesh.ops.delete(bm,geom=[v for v in bm.verts if not(v.co.z>1.28 and abs(v.co.x)<.14 or abs(v.co.x)>.22 and v.co.z<1.0 or v.co.z<.14)],context='VERTS'); bm.to_mesh(o.data); bm.free(); T_=sum(len(p.vertices)-2 for p in o.data.polygons)
        apply(o,'DECIMATE',ratio=min(1,dict(body=12000,hair=4500,skirt=7000,tunic=5000,eyes=600).get(n,2600)/T_)); o.data.transform(Matrix.Scale(k,4)); L.append(o)
    o=sash('goldfeather',2*pi,64); o.data.transform(Matrix.Scale(k,4)); L.append(o)
    for s in(1,-1):
        B=catmull([(s*.10,.42,3.45),(s*.55,.50,3.95),(s*1.15,.48,4.22),(s*1.75,.42,4.20),(s*2.18,.36,4.02)],10); n=len(B)-1
        def at(t): j=min(n-1e-6,t*n); i=int(j); return B[i].lerp(B[i+1],j-i)
        for cnt,l0,l1,wd,off in((24,1.60,1.05,.085,.0),(22,1.18,.75,.080,-.035),(20,.84,.52,.074,-.065),(18,.55,.34,.066,-.095),(17,.32,.22,.056,-.125)):
            for i in range(cnt): u=i/(cnt-1); p=at(.05+.95*u); a=radians(-96+62*u**1.6); l=l0+(l1-l0)*u+.18*sin(pi*u); c_=min(cos(a),(W/4-.02-abs(p.x))/l); d=Vector((s*c_,0,-(1-c_*c_)**.5)); L.append(feather([p+Vector((0,off-(.012 if i%2 else 0),0))+d*l*j/10+Vector((0,-.10*(j/10)**2,0)) for j in range(0,11,2)],wd,(1,0,0) if abs(d.x)<.7 else (0,0,1),9,'goldfeather',.16,.05))
        L.append(tube(B,lambda t:.10*(1-.65*t)+.01,14,'goldcloth'))
    lo=min(v.co.z for o in L for v in o.data.vertices); hi=max(v.co.z for o in L for v in o.data.vertices); G={}
    for o in L: o.data.transform(Matrix.Translation((0,0,0))@Matrix.Diagonal((1,1,10*C/(hi-lo),1))@Matrix.Translation((0,0,-lo))); G.setdefault(o['mat'],[]).append(o)
    return [join(g) for g in G.values()]
for o in great(): again(o,[Matrix.Translation((s*W/4,1.2,ZF)) for s in(1,-1)])
for s in(-1,1): box(1.5,1.1,.02,(s*W/4,1.15,ZF),.008,2)
# ---- 2: the Ark under their wings
put(step=2,rise=True); bring('ark',Matrix.Translation((0,.9,ZF)),26000)
save('cherubim')
