# Noah's ark, Genesis 6:14-16: 300 x 50 x 30 cubits, of gopher wood, with rooms and three decks, a window a cubit high under the roof, a door in its side, and pitch within and without.
# The Bible does not give its outline. Here it is a flat-bottomed ship with full, rising ends, planked like the oldest big ships that were found (the ship of Khufu, about 2500 BC).
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json,functools
from bisect import bisect_right
new(); R=random.Random(6); C=CUBIT; L,W,H=300*C-.45,50*C-.58,30*C; B=1.1     # the planks come outside the frame: with them it is 300 by 50 cubits
SH,ZE,LH,WH=8.9,H-1.45,103.5,W-3.3                                 # the rail amidships, the eaves, and the house on the ship; all heights above the bottom
FL=(.62,4.62,8.62); NX=45; sx=L/NX; X=lambda i:-L/2+sx*i; DX,DH=2.2,3.7                              # the three decks; the door
hb=lambda s:W/2*max(0,1-abs(s)**(6.4 if s>0 else 8.0))**.56
z0=lambda s:6.3*max(0,(abs(s)-.62)/.38)**2.1
sheer=lambda s:SH+2.5*max(0,abs(s)-.30)**2/.49
@functools.lru_cache(None)
def section(s):
    """Half of the cross-section at s, from the keel to the rail: its points and the way along them."""
    n=2.1+3.6*(1-abs(s)**3.2); b,lo,hi=hb(s),z0(s),sheer(s); P=[]
    for i in range(73): a=pi/2*i/72; P.append((b*sin(a)**(2/n),hi-(hi-lo)*max(0,cos(a))**(2/n)))
    l=[0]
    for p,q in zip(P,P[1:]): l.append(l[-1]+math.hypot(q[0]-p[0],q[1]-p[1]))
    return P,[x/l[-1] for x in l],lo,hi
def flat(s,u):
    P,l,lo,hi=section(round(s,6)); i=min(71,max(0,bisect_right(l,u)-1)); f=(u-l[i])/max(1e-9,l[i+1]-l[i]); y=P[i][0]+(P[i+1][0]-P[i][0])*f; z=P[i][1]+(P[i+1][1]-P[i][1])*f
    return Vector((s*L/2-(1 if s>0 else -1)*abs(s)**7*5.2*(1-(z-lo)/(hi-lo))**1.4,y,z))
def hull(s,u,off=0,side=1):
    """A point of the ship's skin: s from stern to bow, u from the keel to the rail, off outwards."""
    p=flat(s,u)
    if off:
        e=.004; a=flat(min(.9999,s+e),u)-flat(max(-.9999,s-e),u); b=flat(s,min(1,u+.01))-flat(s,max(0,u-.01)); n=b.cross(a); n=n.normalized() if n.length>1e-9 else Vector((0,0,-1)); p=p+(n if n.y>=0 or abs(n.y)<1e-6 and n.z<0 else -n)*off
    return Vector((p.x,side*max(0,p.y),p.z+B))
@functools.lru_cache(None)
def wide(x,z):
    """Half the room inside the ship at x, z above the bottom; 0 where there is none."""
    s=x*2/L
    for _ in range(6): q=max(-.998,min(.998,s)); lo,hi=z0(q),sheer(q); s=(x+(1 if x>0 else -1)*abs(q)**7*5.2*(1-min(1,max(0,(z-lo)/(hi-lo))))**1.4)*2/L
    if abs(s)>.985: return 0
    P,l,lo,hi=section(round(s,4))
    if z<lo+.1: return 0
    if z>=hi: return P[-1][0]-.4
    for (a,b),(c,d) in zip(P,P[1:]):
        if b<=z<=d: return max(0,a+(c-a)*(z-b)/max(1e-9,d-b)-.4)
    return 0
def beam_(P,w,h,mat,k=8,**kw):
    """A long timber made of several lengths, one behind the other."""
    for i in range(0,len(P)-1,k): bar(P[i:i+k+1],w,h,mat,**kw)
room=lambda x,d:min(wide(x,FL[d]),wide(x,FL[d]+1.6)) if d<2 else (WH/2-.15 if abs(x)<LH/2 else 0)
floor=lambda x,d:wide(x,FL[d]-.1)
# 0 - the ground sills and the lowest beams
put(step=0,mat='timber',rise=True); again(tube([(0,-W/2-.6+(W+1.2)*i/6,.42) for i in range(7)],.40,12,'bark',grainy=True),[Matrix.Translation((x,0,0)) for x in[-45+3.75*i for i in range(25)]])
for y in(-7.2,-2.6,2.6,7.2): again(box(10.02,.55,.36,(0,0,.80),.03,1,'timber'),[Matrix.Translation(((i-4)*10.0,y,0)) for i in range(9)])
beam_([Vector((p.x,0,p.z-.02)) for p in[hull(-.985+1.97*i/80,0) for i in range(81)]],.62,.46,'timber',6)
# 1 - the ribs, posts and beams, and three decks
put(step=1,mat='timber')
for i in range(1,46):
    s=-.965+1.93*i/46
    for side in(1,-1) if i!=23 else (1,): bar([hull(s,.05+.945*k/22,-.30,side) for k in range(23)],.40,.34,'timber',up=(1,0,0))
top=lambda d:FL[d+1]-.42 if d<2 else ZE-.30
for d in range(3):
    post=box(.34,.34,top(d)-FL[d],(0,0,0),.03,1,'timber'); again(post,[Matrix.Translation((X(i),y,B+FL[d])) for i in range(1,NX) for y in(-W/6,W/6) if room(X(i),d)>W/6+.5])
    beam=box(.32,1,.34,(0,0,0),.03,1,'timber'); again(beam,[Matrix.Translation((X(i),0,B+(FL[d+1]-.44 if d<2 else ZE-.30)))@Matrix.Diagonal((1,2*q,1,1)) for i in range(1,NX) for q in[wide(X(i),FL[d+1]-.3) if d<2 else (WH/2-.1 if abs(X(i))<LH/2 else 0)] if q>1])
for k in range(4):
    q=box(.44,1,.09,(0,0,0),.012,1,'oldwood' if k%2 else 'timber'); P=[]
    for d in range(3):
        for i in range(round(L/.46)):
            x=-L/2+.23+i*.46; w=floor(x,d)
            if w<.6: continue
            for j,(a,b) in enumerate(((-w,-min(w,W/6)),(-min(w,W/6),min(w,W/6)),(min(w,W/6),w))):
                if b-a<.25 or (i*7+j*3+d)%4!=k or (d and j==1 and (abs(x+30)<4.4 or abs(x-24)<4.4)): continue
                P.append(Matrix.Translation((x,(a+b)/2,B+FL[d]-.09))@Matrix.Diagonal((1,b-a-.02,1,1)))
    again(q,P)
for d in(0,1):                                                    # the ways from deck to deck
    for x,s in((-30,1),(24,-1)):
        a=Vector((x-s*4.3,0,B+FL[d])); b=Vector((x+s*4.3,0,B+FL[d+1]-.04))
        for y in(-2.4,2.4): bar([a+Vector((0,y,0)),a.lerp(b,.5)+Vector((0,y,0)),b+Vector((0,y,0))],.22,.30,'timber')
        o=box(.42,4.9,.07,(0,0,0),.01,1,'oldwood'); ang=math.atan2(b.z-a.z,b.x-a.x); again(o,[Matrix.Translation(a.lerp(b,(i+.5)/20)+Vector((0,0,.15)))@Matrix.Rotation(-ang,4,'Y') for i in range(20)])
# 2 - rooms, large ones below, small ones above; fodder and food
put(step=2,mat='oldwood',rise=False)
def gate(w,h,n):
    o=[box(w,.10,.14,(0,0,h*z),.01,1,'oldwood') for z in[(k+.35)/n for k in range(n)]]+[box(.14,.14,h,(s*w/2,0,0),.01,1,'timber') for s in(1,-1)]; return join(o)
free=lambda x,y,d:d==1 and y<0 and abs(x)<3.4                      # the way in from the door
for d,(h,n) in enumerate(((2.6,6),(2.0,7),(1.5,9))):
    again(gate(sx-.36,h,n),[Matrix.Translation((X(i)+sx/2,y*W/6,B+FL[d])) for i in range(NX) for y in(-1,1) if room(X(i)+sx/2,d)>W/6+2 and not free(X(i)+sx/2,y,d)])
    again(box(.08,1,h,(0,0,0),.01,1,'oldwood'),[Matrix.Translation((X(i),y*(W/6+q)/2,B+FL[d]))@Matrix.Diagonal((1,q-W/6-.2,1,1)) for i in range(2,NX,2 if d==0 else 1) for y in(-1,1) for q in[room(X(i),d)] if q>W/6+2 and not free(X(i),y,d)])
heap=lathe([(0,.62),(.35,.52),(.72,.22),(.95,0)],14,n=2,sharp=0,mat='straw'); rough(heap,.09,.25,2); again(heap,[Matrix.Translation((X(i)+sx/2+R.uniform(-.4,.4),y*(q-1.4),B+FL[d]))@Matrix.Rotation(R.uniform(0,6),4,'Z')@Matrix.Scale(R.uniform(.6,1.15),4) for d in range(3) for i in range(NX) for y in(-1,1) for q in[room(X(i)+sx/2,d)] if q>W/6+3 and R.random()<.62 and not free(X(i)+sx/2,y,d)])
again(box(1.5,.5,.34,(0,0,0),.03,1,'timber'),[Matrix.Translation((X(i)+sx/2,y*(W/6+.62),B+FL[d])) for d in range(2) for i in range(0,NX,2) for y in(-1,1) if room(X(i)+sx/2,d)>W/6+2 and not free(X(i)+sx/2,y,d)])
jar=lathe([(0,0),(.16,0),(.30,.28),(.33,.58),(.22,.88),(.15,.98),(.19,1.05),(.15,1.05),(.12,.96)],20,mat='pottery',n=3); again(jar,[Matrix.Translation((X(i)+.8+k*.66,2.6*s,B+FL[2]))@Matrix.Scale(R.uniform(.8,1.1),4) for i in range(7,NX-7,5) for k in range(4) for s in(1,-1)]); sack=lathe([(0,0),(.26,.02),(.34,.22),(.30,.50),(.14,.66),(.17,.74),(0,.72)],16,mat='rope',n=3,sharp=0); again(sack,[Matrix.Translation((X(i)+.6+k*.62,2.6*s,B+FL[1])) for i in range(5,NX-3,6) for k in range(4) for s in(1,-1)])
# 3 - the sides: planks laid edge to edge from the keel to the rail, and the walls of the house on the ship
way=[(0,-.9992)]                                                   # the way along the rail, so that all planks are of one length
for i in range(1,1201): s=-.9992*cos(pi*i/1200); a=flat(way[-1][1],1); b=flat(s,1); way.append((way[-1][0]+(b-a).length,s))
def along_(t): i=min(1199,max(0,bisect_right(way,(t,9))-1)); a,b=way[i],way[i+1]; return a[1]+(b[1]-a[1])*(t-a[0])/(b[0]-a[0])
N=30; T=way[-1][0]; pl=9.4
def skin(o0,o1,mats,gap):
    """The planks of both sides, between o0 and o1 outside the ribs."""
    out={}
    for side in(1,-1):
        for r in range(N):
            u0,u1=r/N,(r+1)/N; zm=flat(0,(u0+u1)/2).z
            for i in range(-1,int(T/pl)+2):
                a,b=max(0,(i+.5*(r%2))*pl),min(T,(i+1+.5*(r%2))*pl)
                if b-a<.05: continue
                S=[(a,b)]; xa,xb=(flat(along_(q),1).x for q in(a,b))
                if side<0 and FL[1]-.2<zm<FL[1]+DH+.1 and xa<DX and xb>-DX: S=[(a,a+(b-a)*(-DX-xa)/(xb-xa)),(a+(b-a)*(DX-xa)/(xb-xa),b)]
                key=(side,mats[R.randrange(len(mats))])
                if key not in out: bm=bmesh.new(); out[key]=(bm,bm.verts.layers.float_vector.new('grain'))
                bm,G=out[key]; z=R.random()*5
                for p,q in S:
                    if q-p<.1: continue
                    n=9 if p<14 or q>T-14 else 3; g=gap/2; V=[]
                    for k in range(n+1):
                        s=round(along_(p+g+(q-p-2*g)*k/n),5); row=[]
                        for u,o in((u0,o1+(.03 if o1>o0 else 0)),(u1,o1),(u1,o0),(u0,o0)): v=bm.verts.new(hull(s,u,o,side)); v[G]=((u-u0)*19+z,(q-p)*k/n+z*1.7,z); row.append(v)
                        V.append(row)
                    j=n//2; e=(V[j][1].co-V[j][0].co).cross(V[j+1][0].co-V[j][0].co).dot(V[j][0].co-V[j][3].co)>0; face=lambda q:bm.faces.new(q if e else q[::-1])    # every face looks out of its plank
                    for c,d in zip(V,V[1:]):
                        for m in range(4): face((c[m],c[(m+1)%4],d[(m+1)%4],d[m]))
                    face(V[0][::-1]); face(V[-1])
    for (side,mt),(bm,G) in out.items():
        me=bpy.data.meshes.new('skin'); bm.to_mesh(me); bm.free(); o=link(bpy.data.objects.new('skin',me),mt); creases(o,30); o['part']='near' if side<0 else ''
put(step=3,mat='timber'); skin(0,.15,('timber','oldwood'),.02)
for side in(1,-1):
    put(part='near' if side<0 else '')
    beam_([hull(along_(T*i/120),1,.06,side)+Vector((0,0,.10)) for i in range(121)],.46,.24,'timber')
put(part=''); hh=ZE-C-FL[2]; nr=round(hh/.42); rh=hh/nr
for sd in(1,-1):
    for k in range(2):
        P=[Matrix.Translation((-LH/2+(i+.5)*LH/11+(LH/22 if r%2 else 0)*0,sd*WH/2,B+FL[2]+r*rh)) for r in range(nr) for i in range(11) if (r+i)%2==k]
        o=box(LH/11-.02,.14,rh-.012,(0,0,0),.018,1,('timber','oldwood')[k]); o['part']='near' if sd<0 else ''; again(o,P)
for k in range(2): again(box(.14,WH/3-.012,rh-.012,(0,0,0),.018,1,('timber','oldwood')[k]),[Matrix.Translation((s*LH/2,(j-1)*WH/3,B+FL[2]+r*rh)) for s in(1,-1) for r in range(nr) for j in range(3) if (r+j+(s>0))%2==k])
# 4 - the window, a cubit high all round, and the roof
put(step=4,mat='timber',part='near'); zt=B+ZE-C; again(box(.22,.22,C+.02,(0,0,0),.02,1,'timber'),[Matrix.Translation((-LH/2+.1+i*(LH-.2)/70,s*(WH/2-.03),zt)) for i in range(71) for s in(1,-1)]+[Matrix.Translation((s*(LH/2-.03),(j-6.5)*(WH-.3)/13,zt)) for s in(1,-1) for j in range(14)])
for s in(1,-1): again(box(LH/9+.02,.34,.20,(0,0,0),.02,1,'timber'),[Matrix.Translation(((i-4)*LH/9,s*(WH/2-.02),B+ZE)) for i in range(9)]); box(.34,WH,.20,(s*(LH/2-.02),0,B+ZE),.02,1,'timber')
ov=.75; ri=H-ZE-.42; ang=math.atan2(ri,WH/2+ov); sl=math.hypot(ri,WH/2+ov); nb=round((LH+2)/1.1)
for k in range(4):
    q=box((LH+2)/nb-.02,sl+.04,.12,(0,0,0),.015,1,'oldwood' if k%2 else 'timber'); P=[]
    for i in range(nb):
        for s in(1,-1):
            if (i*5+(s>0)*2)%4==k: P.append(Matrix.Translation((-(LH+2)/2+(i+.5)*(LH+2)/nb,s*(WH/2+ov)/2,B+ZE+.14+ri/2+.03*(i%2)))@Matrix.Rotation(-s*ang,4,'X'))
    again(q,P)
again(box((LH+2)/9+.02,.8,.16,(0,0,0),.04,1,'timber'),[Matrix.Translation(((i-4)*(LH+2)/9,0,B+H-.16)) for i in range(9)])
for s in(1,-1):                                                   # the gable ends are boarded under the roof
    for i in range(5): w=(WH/2)*(1-(i+.75)/5.4); box(.12,2*w,ri/5.4-.01,(s*(LH/2-.03),0,B+ZE+.18+i*ri/5.4),.01,1,('timber','oldwood')[i%2])
# 5 - pitch within and without
put(step=5,mat='pitched',part=''); skin(.135,.180,('pitched',),0); skin(-.012,-.06,('pitched',),0)
for sd in(1,-1): put(part='near' if sd<0 else ''); again(box(LH/11-.01,.05,rh,(0,0,0),.012,1,'pitched'),[Matrix.Translation((-LH/2+(i+.5)*LH/11,sd*(WH/2+o),B+FL[2]+r_*rh)) for r_ in range(nr) for i in range(11) for o in(.075,-.075)])
put(part=''); again(box(.05,WH+.2,rh,(0,0,0),.012,1,'pitched'),[Matrix.Translation((s*(LH/2+o),0,B+FL[2]+r_*rh)) for s in(1,-1) for r_ in range(nr) for o in(.075,-.075)])
for side in(1,-1):
    put(part='near' if side<0 else '')
    for u,h in((.70,.34),(.86,.34)):
        P=[hull(along_(T*i/120),u,.17,side) for i in range(121)]; P=[P] if side>0 or not FL[1]-.3<flat(0,u).z<FL[1]+DH+.2 else [[p for p in P if p.x<-DX-.1],[p for p in P if p.x>DX+.1]]
        for q in P: beam_(q,.20,h,'pitched')
    beam_([hull(along_(T*i/120),1,.06,side)+Vector((0,0,.10)) for i in range(121)],.50,.28,'pitched')
put(part='')
for s in(1,-1):                                                   # the posts at the ends, which close the planks
    P=[hull(s*(.955+.0440*i/8),0,.10) for i in range(9)]+[Vector((s*(L/2-.30)-s*5.2*(1-k/14)**1.4*1,0,B+z0(1)+(sheer(1)-z0(1))*k/14)) for k in range(1,15)]; P.append(Vector((s*(L/2-.30),0,B+sheer(1)+1.05))); bar(P,.62,.60,'pitched')
# 6 - the door in the side, and the way up to it
put(step=6,mat='timber',part='near'); y0=-W/2-.10; zd=B+FL[1]
for s in(1,-1): box(.36,.62,DH+.25,(s*(DX+.05),y0,zd-.15),.03,2,'timber')
box(2*DX+.95,.66,.40,(0,y0,zd+DH),.03,2,'timber'); box(2*DX+.7,.80,.26,(0,y0,zd-.28),.03,2,'timber'); a=Vector((0,y0-.25,zd-.12)); b=Vector((0,y0-17.5,.10)); n=46
for x in(-1.8,0,1.8): bar([a.lerp(b,i/6)+Vector((x,0,-.12)) for i in range(7)],.26,.30,'timber')
g=math.atan2(a.z-b.z,abs(a.y-b.y)); again(box(2*DX-.1,.375,.08,(0,0,0),.012,1,'oldwood'),[Matrix.Translation(a.lerp(b,(i+.5)/n)+Vector((0,0,.06)))@Matrix.Rotation(g,4,'X') for i in range(n)]); again(box(2*DX-.5,.09,.07,(0,0,0),.012,1,'timber'),[Matrix.Translation(a.lerp(b,(i+1)/n)+Vector((0,0,.14)))@Matrix.Rotation(g,4,'X') for i in range(n-1)])
for t in(.20,.42,.64):
    p=a.lerp(b,t)
    for x in(-1.8,1.8): tube([(x*1.12,p.y,0),(x,p.y,p.z-.2)],.15,10,'bark',grainy=True)
    bar([(-1.95,p.y,p.z*.45),(1.95,p.y,p.z*.45)],.16,.16,'timber'); bar([(-2.0,p.y+.05,.25),(1.8,p.y+.05,p.z-.35)],.13,.13,'timber')
for o in bpy.data.objects: o['bake']='open'
sc=bpy.context.scene; sc['lifts']=json.dumps(dict(near=[0,0,0])); sc['fades']=json.dumps(['near']); save('noah')
