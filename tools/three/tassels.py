"""Tassels on the four corners of the cloak, with a cord of blue, Numbers 15:38-39 and Deuteronomy 22:12; the words bound on the hand and the forehead,
Deuteronomy 6:8, in small cases of leather as they were found at Qumran; and the words written on the doorpost, 6:9. Jesus spoke of them in Matthew 23:5."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
new(); random.seed(15); R=random.Random(15)
# ---- 0: a cloak over a bar, so that its four corners hang free
put(step=0,mat='timber',rise=True); BZ=1.12; BW=.50
for s in(1,-1):
    bar([(s*BW,0,.0),(s*BW,0,BZ+.02)],.040,.040,'timber',up=(0,1,0)); bar([(s*BW,-.22,.022),(s*BW,.22,.022)],.044,.044,'timber')
    for q in(1,-1): bar([(s*BW,q*.16,.044),(s*BW,q*.012,.22)],.026,.026,'timber',up=(1,0,0))
tube([(-BW-.06,0,BZ),(0,0,BZ-.006),(BW+.06,0,BZ)],.0165,14,'timber')
put(mat='wool',rise=False); CW,LF,LB=.80,.80,.62; r=.020
def cloak(u,v):
    """v from the front hem over the bar to the back hem."""
    l=v*(LF+LB); x=(u-.5)*CW; f=.016*sin(x*21+.6*sin(x*9))+.007*sin(x*47+1)
    if l<LF-pi*r/2: k=(LF-pi*r/2-l); y=-r-f*min(1,k/.22)-.03*min(1,k/.5); z=BZ-k
    elif l<LF+pi*r/2: a=(l-LF)/r; y=r*sin(a); z=BZ+r*cos(a)+.0015
    else: k=l-LF-pi*r/2; y=r+f*min(1,k/.22)+.03*min(1,k/.5); z=BZ-k
    return Vector((x*(1-.05*min(1,abs(BZ-z)/.4)),y,z+.006*NZ.noise((x*5,z*3,v))))
cloth(cloak,130,190,.0032,'wool',4)
put(mat='bluewool')                                                                 # two woven bands near each hem
for v0 in(.050,.072,.930,.950): cloth(lambda u,v:cloak(u,v0+.010*v)+Vector((0,-.0030 if v0<.5 else .0030,0)),130,3,0,'bluewool',2)
def tassel(at,l,seed,blue=True,mat='wool'):
    """A cord through the corner, wound and knotted, that ends in loose threads; one of its cords is blue."""
    Q=random.Random(seed); at=Vector(at); up=.030; L=[]
    lp=[at+Vector((0,-.006,0)),at+Vector((.004,-.008,up*.6)),at+Vector((0,0,up)),at+Vector((-.004,.008,up*.6)),at+Vector((0,.006,0))]; rope(catmull(lp,8),.0022,7,mat,seg=5)
    z=0; n=5
    for i in range(n):                                                              # knots with windings between them
        k=lathe([(0,-.0060),(.0046,-.0046),(.0066,0),(.0046,.0046),(0,.0060)],14,at-Vector((0,0,z)),mat,n=3)
        if i<n-1:
            m=14; W=[at-Vector((0,0,z+.0055+.0135*j/(m*3)))+Vector((.0040*cos(j*2*pi/m),.0040*sin(j*2*pi/m),0)) for j in range(m*3+1)]; tube(W,.0021,6,'bluewool' if blue and i%2==0 else mat)
            tube([at-Vector((0,0,z)),at-Vector((0,0,z+.024))],.0036,8,mat)
        z+=.024
    z-=.024; c=at-Vector((0,0,z))
    for i in range(8):
        a=2*pi*i/8+.3; d=Vector((cos(a),sin(a),0)); ll=l*Q.uniform(.92,1.06); P=[c,c+d*.0055-Vector((0,0,.012)),c+d*(.0085+.003*Q.random())-Vector((0,0,ll*.45)),c+d*(.010+.008*Q.random())-Vector((0,0,ll))]; m='bluewool' if blue and i in(0,4) else mat; P=catmull(P,7); rope(P,.00185,16,m,seg=5)
        e=P[-1]; lathe([(0,-.003),(.0028,-.0015),(.0032,.001),(0,.0032)],8,e,m,n=2)
        for j in range(4): b=j*1.6; tube([e,e+Vector((cos(b)*.002,sin(b)*.002,-.008)),e+Vector((cos(b)*.004,sin(b)*.004,-.017))],.0006,3,m)
for u,v,s in((.012,.006,1),(.988,.006,2),(.012,.994,3),(.988,.994,4)): p=cloak(u,v); put(mat='wool',rise=True); tassel(p-Vector((0,0,.010)),.125,s)
# ---- 1: the cases for the forehead and the hand, with their straps, on a small board
put(step=1,mat='timber',rise=True); B=Vector((.0,-.42,0)); BH=.34
box(.44,.26,.022,(B.x,B.y,BH-.022),.005,2,'timber')
for sx in(1,-1):
    for sy in(1,-1): bar([(B.x+sx*.17,B.y+sy*.09,BH-.022),(B.x+sx*.195,B.y+sy*.108,0)],.026,.026,'timber',up=(0,1,0))
put(mat='darkskin')
def case(at,w,d,h,cells,turn):
    """A case of dark leather: cells that stand up side by side on a folded base, sewn with sinew."""
    M=Matrix.Translation(Vector(at))@Matrix.Rotation(turn,4,'Z'); L=[box(w*1.45,d*1.55,.0042,(0,.001,0),.0016,3,'darkskin'),box(w*1.42,d*1.50,.0036,(0,.001,.0043),.0015,3,'darkskin')]; cw=w/cells
    for i in range(cells): o=box(cw*.94,d,h,(-w/2+cw*(i+.5),0,.0078),.0032 if cells>1 else .0055,4,'darkskin'); rough(o,.0006,.010,i); L.append(o)
    for o in L: o.data.transform(M)
    st=box(.0032,.0007,.0006,(0,0,0),.0002,1,'gut'); pl=[]
    for s in(1,-1):
        for i in range(int(w*1.3/.0055)): pl.append(M@Matrix.Translation((-w*.65+.0055*(i+.5),s*d*.67,.0082)))
        for i in range(int(d*1.35/.0055)): pl.append(M@Matrix.Translation((s*w*.655,-d*.66+.0055*(i+.5),.0082))@Matrix.Rotation(pi/2,4,'Z'))
    again(st,pl); return M
def strap(P,w=.0085):
    P=catmull([Vector(p) for p in P],9); bar(P,w,.0016,'darkskin',bevel=.2)
H0=BH+.0005; MA=case((B.x-.095,B.y+.01,H0),.030,.022,.019,4,.18); MB=case((B.x+.105,B.y+.03,H0),.021,.021,.018,1,-.2)
strap([MA@Vector((-.022,.004,.003)),MA@Vector((-.045,.010,.002)),MA@Vector((-.072,-.012,.002)),MA@Vector((-.078,-.050,.0015)),MA@Vector((-.030,-.070,.0015)),MA@Vector((.030,-.060,.0015)),MA@Vector((.058,-.040,.0015)),MA@Vector((.050,-.008,.0015)),MA@Vector((.022,.004,.003))])
strap([MA@Vector((-.072,-.030,.0035)),MA@Vector((-.085,-.085,.0025)),MA@Vector((-.040,-.108,.0020)),MA@Vector((.020,-.104,.0020))])
strap([MB@Vector((.015,.002,.003)),MB@Vector((.040,.008,.002)),MB@Vector((.062,-.020,.0015)),MB@Vector((.050,-.068,.0015)),MB@Vector((.000,-.088,.0015)),MB@Vector((-.045,-.070,.0015)),MB@Vector((-.046,-.030,.0015)),MB@Vector((-.010,-.036,.0015)),MB@Vector((.030,-.050,.0032)),MB@Vector((.034,-.100,.0020)),MB@Vector((-.030,-.118,.0020))])
put(mat='parchment')                                                                # a strip of parchment as it lies inside, rolled
q=Vector((B.x+.012,B.y-.072,H0+.0052)); SP=[(.0052-.0009*t/(2*pi))*1.0 for t in[i*.35 for i in range(70)]]
def roll(u,v): t=u*4.2*2*pi; rr=.0052*(1-.72*u); return q+Matrix.Rotation(.35,3,'Z')@Vector(((v-.5)*.036,rr*cos(t),rr*sin(t)))
cloth(roll,110,6,.0002,'parchment',1)
def leaf(u,v): x=.030*u; return q+Matrix.Rotation(.35,3,'Z')@Vector(((v-.5)*.036,-.002-x,-.0046+.0012*sin(u*2)))
cloth(leaf,14,8,.0002,'parchment',1)
put(mat='ink')
for i,t in enumerate(('שמע ישראל','יהוה אלהינו','יהוה אחד')): write(t,.0040,lambda x,y,i=i:leaf(.20+.27*i-y/.030,.5+x/.036)+Vector((0,0,.00035)),.030,'ink',.14)
# ---- 2: the words on the doorpost
put(step=2,mat='timber',rise=True); D=Vector((.98,.05,0)); PH=1.95
def post(w,d,h,at,sd):
    o=box(w,d,h,(0,0,0),.008,3,'timber'); fine(o,3); rough(o,.0030,.09,sd); o.data.transform(Matrix.Translation(at)); return o
post(.17,.15,PH,(D.x-.085,D.y,0),2); post(.56,.15,.15,(D.x+.12,D.y,PH),3); post(.40,.20,.05,(D.x+.19,D.y,0),4)
put(mat='plaster')                                                                  # the wall beside it, of stone under plaster, broken off at the edge
def wall(u,v): z=PH*v; x=D.x-.172-(.34+.06*NZ.noise((z*2.3,1,1))+.02*NZ.noise((z*9,1,1)))*u; return Vector((x,D.y-.055-.006*NZ.noise((x*5,z*4,1)),z))
def wall2(u,v): p=wall(1-u,v); return Vector((p.x,D.y+.075,p.z))
E=[cloth(wall,30,90,0,'plaster',2),cloth(wall2,30,90,0,'plaster',2),cloth(lambda u,v:wall(1,v).lerp(wall2(0,v),u)+Vector((.012*NZ.noise((u*4,v*22,3)),0,0)),8,90,0,'plaster',2),cloth(lambda u,v:wall(u,1).lerp(wall2(1-u,1),v),30,6,0,'plaster',2)]; w_=join(E); bm=bmesh.new(); bm.from_mesh(w_.data); bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=.0005); bmesh.ops.recalc_face_normals(bm,faces=bm.faces); bm.to_mesh(w_.data); bm.free()
put(mat='whitewash'); YF=D.y-.0765                                                   # a field of plaster on the post for the writing
fld=cloth(lambda u,v:Vector((D.x-.085+(u-.5)*.140*(1+.05*NZ.noise((v*6,u*2,1))),YF-.0022-.0012*NZ.noise((u*3,v*12,2)),1.62-.56*v+.012*NZ.noise((u*5,v*2,4)))),16,60,0,'whitewash',1)
for p in fld.data.polygons:
    if p.normal.y>0: p.flip()
apply(fld,'SOLIDIFY',thickness=.004,offset=-1); put(mat='ink')
for i,t in enumerate(('שמע','ישראל','יהוה','אלהינו','יהוה','אחד')): write(t,.042,lambda x,y,i=i:Vector((D.x-.085+x,YF-.0058,1.565-.086*i+y)),.112,'ink',.13)
save('tassels')
