"""A person of 1.7 m in the clothes of an Israelite, to compare sizes with: a woollen tunic, a girdle and sandals."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
new(); J={k:Vector(v) for k,v in json.load(open(BUILD+'/joints-person.json')).items()}; put(mat='wool')
fig={o.name:o for o in load(('body','hair','skirt','tunic','sleeve.L','sleeve.R','eyes'),'figure-person.blend')}
b=fig['body']; bm=bmesh.new(); bm.from_mesh(b.data); bmesh.ops.delete(bm,geom=[v for v in bm.verts if not(v.co.z>1.28 and abs(v.co.x)<.13 or abs(v.co.x)>.235 and v.co.z<.95 or v.co.z<.12)],context='VERTS'); bm.to_mesh(b.data); bm.free()
for n,r in(('skirt',.22),('tunic',.14),('sleeve.L',.2),('sleeve.R',.2),('hair',.6),('body',.8)): apply(fig[n],'DECIMATE',ratio=r)
for n,m in(('body','skin'),('hair','hair'),('eyes','eye'),('sleeve.L','wool'),('sleeve.R','wool')): fig[n]['mat']=m
z=J['spine03'].z; T=[v.co for v in fig['tunic'].data.vertices if abs(v.co.z-z)<.03 and abs(v.co.x)<.17]; rx=max(abs(p.x) for p in T)+.012; y0=min(p.y for p in T)-.012; y1=max(p.y for p in T)+.012; cy=(y0+y1)/2; ry=(y1-y0)/2
N=72; rows=[(-.034,-.004),(-.034,.004),(-.012,.0075),(.012,.0075),(.034,.004),(.034,-.004)]; bm=bmesh.new(); V=[[bm.verts.new(((rx+o)*cos(2*pi*i/N),cy+(ry+o)*sin(2*pi*i/N),z+h+.004*sin(4*pi*i/N))) for i in range(N)] for h,o in rows]
for a,c in zip(V,V[1:]):
    for i in range(N): bm.faces.new((a[i],a[(i+1)%N],c[(i+1)%N],c[i]))
mesh('girdle',bm,'redwool')
for k,s in((0,-1),(1,1)):
    P=[Vector((.05+s*.012+s*.02*t,y0-.006-.030*sin(t*2.2),z-.42*t)) for t in[i/20 for i in range(21)]]; bm=bmesh.new(); R=[[bm.verts.new(p+Vector((x*(.022-.004*cos(i)),.0016*y,0))) for x,y in((-1,1),(1,1),(1,-1),(-1,-1))] for i,p in enumerate(P)]
    for a,c in zip(R,R[1:]):
        for j in range(4): bm.faces.new((a[j],a[(j+1)%4],c[(j+1)%4],c[j]))
    mesh('end',bm,'redwool')
for s in(1,-1):
    F=[v.co for v in b.data.vertices if v.co.z<.06 and v.co.x*s>0]; x0,x1=min(p.x for p in F),max(p.x for p in F); a,c=min(p.y for p in F),max(p.y for p in F); m=(x0+x1)/2; lo=min(p.z for p in F)
    lathe([(0,0),(.95,0),(1,.004),(1,.010),(.95,.013),(0,.013)],40,(m,(a+c)/2,lo-.013),'leather',n=0,size=((x1-x0)/2+.004,(c-a)/2+.006,1))
    for y,h in((a+.075,.050),(a+.135,.075)): tube([(m+((x1-x0)/2+.003)*cos(t),y+.01*sin(t),lo+h*sin(t)) for t in[pi*i/16 for i in range(17)]],.0042,8,'leather',flat=.5)
for s in(1,-1):   # irises, as caps on the eyeballs
    E=[v.co for v in fig['eyes'].data.vertices if v.co.x*s>0]; c=(Vector([min(p[k] for p in E) for k in range(3)])+Vector([max(p[k] for p in E) for k in range(3)]))/2; r=(max(p.x for p in E)-min(p.x for p in E))/2; c.y=min(p.y for p in E)+r; R=Matrix.Rotation(pi/2,3,'X'); print('EYE',tuple(c),r,min(p.y for p in E),max(p.y for p in E))
    for a,k,m in((30,1.012,'iris'),(13,1.022,'hair')): lathe([(r*k*sin(radians(a*i/8)),r*k*cos(radians(a*i/8))) for i in range(9)],24,c,m,n=0,turn=R)
top=max(v.co.z for o in fig.values() for v in o.data.vertices); lo=min((o.matrix_world@v.co).z for o in bpy.data.objects for v in o.data.vertices); S=Matrix.Scale(1.7/(top-lo),4)@Matrix.Translation((0,0,-lo))
for o in bpy.data.objects: o.data.transform(S)
save('person')
