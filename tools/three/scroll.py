# A scroll of Isaiah, open at chapters 60 and 61, Luke 4:16-21; its size and hand like the great Isaiah scroll of Qumran (27 cm high). Text from texts.json.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
import json
new(); put(step=0,mat='parchment'); TX=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'texts.json'),encoding='utf-8'))['isaiah']; H=.27; xl,xr=-.265,.265
def spiral(turns,r0,R,c,left):
    n=turns*34; out=[]
    for i in range(n+1): t=i/n; q=r0+(R-r0)*t; a=-pi/2-(1-t)*turns*2*pi if left else -pi/2+(1-t)*turns*2*pi; out.append((c+q*cos(a),R+q*sin(a)))
    return out if left else out[::-1]
A=spiral(11,.007,.033,xl,True); B=spiral(7,.007,.024,xr,False); wave=lambda x,y:.0008+.0011*(1+sin(x*24+1)*cos(y*17))*max(0,1-abs(x/.265)**6); mid=[(xl+(xr-xl)*i/70,0) for i in range(1,70)]; Q=[(x,z,0) for x,z in A]+[(x,z,1) for x,z in mid]+[(x,z,0) for x,z in B]
bm=bmesh.new(); G=bm.verts.layers.float_vector.new('grain'); V=[]; L=0
for i,(x,z,m) in enumerate(Q):
    L+=math.dist(Q[i-1][:2],(x,z)) if i else 0; row=[]
    for j in range(13):
        y=-H/2+H*j/12; e=.0014*NZ.noise((L*16,j//7,3)) if j in(0,12) else 0; v=bm.verts.new((x,y+e+(.0012*sin(L*7) if not m else 0),z+(wave(x,y) if m else 0))); v[G]=(L,y,0); row.append(v)
    V.append(row)
for a,b in zip(V,V[1:]):
    for j in range(12): bm.faces.new((a[j],b[j],b[j+1],a[j+1]))
o=mesh('skin',bm,'parchment',sharp=0); apply(o,'SOLIDIFY',thickness=.0007,offset=0)
for x in(-.081,.091):                                             # sheets of skin sewn together
    P=[(x+.0022*(-1)**i,-H/2+.004+(H-.008)*i/52,wave(x,-H/2+H*i/52)+.0009) for i in range(53)]; tube(P,.00042,5,'linentext')
# 1 - three columns, written from right to left
put(step=1,mat='linentext'); words=' '.join(TX).split(); lines=[]; cur=''
for w in words:
    if len(cur)+1+len(w)>43: lines.append(cur); cur=w
    else: cur=(cur+' '+w).strip()
lines.append(cur); per=27; right=[.236,.080,-.104]; k=0
for c in range(3):
    for r in range(per):
        if k<len(lines): y=H/2-.024-r*.0086; x=right[c]; o=print_(lines[k],.0063,Matrix.Translation((x,y,0)),'linentext','Hebrew',align='RIGHT',res=1); k+=1; [setattr(v.co,'z',wave(v.co.x,v.co.y)+.0008) for v in o.data.vertices]
print('LINES',k,'of',len(lines))
# 2 - the jar in which such scrolls were kept, and a linen wrapper
put(step=2,mat='lampclay'); lathe([(0,0),(.060,0),(.072,.004),(.100,.035),(.116,.09),(.120,.20),(.120,.36),(.114,.44),(.092,.485),(.080,.497),(.079,.520),(.083,.528),(.079,.531),(.071,.520),(.072,.492),(.105,.44),(.111,.36),(.111,.09),(0,.02)],90,(-.21,.335,0),n=3)
lathe([(.094,-.030),(.099,-.029),(.100,-.010),(.096,.012),(.070,.030),(.030,.040),(.022,.044),(.024,.056),(.018,.062),(0,.063)],80,(-.21,.335,.531),n=3)
for z in(.205,.21,.345): tube([(-.21+.1203*cos(a),.335+.1203*sin(a),z) for a in[2*pi*i/90 for i in range(90)]],.0012,5,closed=True)
def fold(u,v): e=min(1,min(u,1-u,v,1-v)*9); return Vector((.13+(u-.5)*.20+.003*sin(v*17),.30+(v-.5)*.15+.003*sin(u*19),.002+e*(.010+.0025*sin(u*9+2)*cos(v*7)+.0012*sin(v*60))))
for i in range(3): cloth(lambda u,v:fold(u,v)+Vector((.005*i,-.004*i,.0095*i)),40,34,.0014,'linen',.22)
save('scroll')
