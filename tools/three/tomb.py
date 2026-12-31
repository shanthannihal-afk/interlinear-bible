# A tomb cut in the rock and closed with a rolling stone, as around Jerusalem in the first century: Matthew 27:57-60; Mark 16:1-4; John 20:1-8.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from mathutils import noise as NZ
import json
new(); R=random.Random(9); FY=-1.55; put(step=0,mat='tombrock')
def block(w,d,h,at): o=box(w,d,h,at,0,1); return o
def finely(o,n):
    bm=bmesh.new(); bm.from_mesh(o.data)
    for _ in range(8):
        e=[e for e in bm.edges if e.calc_length()>n]
        if not e: break
        bmesh.ops.subdivide_edges(bm,edges=e,cuts=1,use_grid_fill=True); bmesh.ops.triangulate(bm,faces=[f for f in bm.faces if len(f.verts)>4])
    bmesh.ops.triangulate(bm,faces=bm.faces); bm.to_mesh(o.data); bm.free(); return o
o=finely(block(4.5,3.9,2.75,(0,FY+1.95,0)),.085)
for v in o.data.vertices:
    c=v.co.copy(); s=lambda a,b,x:min(1,max(0,(x-a)/(b-a))); flat=(1-s(0,.35,c.y-FY))*(1-s(1.75,2.15,abs(c.x)))*(1-s(2.0,2.5,c.z)); k=.010*flat+.17*(1-flat); n=NZ.noise_vector(c/.75)+NZ.noise_vector(c/.28)*.45+NZ.noise_vector(c/.11)*.16
    m=Vector((c.x/2.25,(c.y-FY-1.95)/1.95,(c.z-1.0)/1.75)); inn=max(0,m.length-1.0)*(1-flat); v.co+=n*k; v.co-=Vector((m.x*1.0,m.y*1.0,max(0,m.z)*.9))*inn*.75
    if c.z<.01: v.co.z=0
IN=.10; cy=FY+.62; room=block(2.10,1.95,1.72,(0,cy+.975,IN)); apply(room,'BEVEL',width=.05,segments=2); cut(o,room)
n=lathe([(0,0),(.98,0),(.98,.72),(0,.72)],56,mat='tombrock',n=0); n.data.transform(Matrix.Translation((0,cy+1.95-.03,.72))@Matrix.Rotation(-pi/2,4,'X')@Matrix.Diagonal((1,.86,1,1))); below=block(2.4,1.2,1.2,(0,cy+2.3,-.48)); cut(n,below); cut(o,n)   # the arched place where the body lay
door=block(.70,1.2,.98,(0,FY+.35,.16)); cut(o,door); rim=block(.86,.10,1.07,(0,FY,.115)); cut(o,rim)
cut(o,block(.9,.5,.30,(0,cy+.20,-.02+.0)),'DIFFERENCE') if False else None
apply(o,'REMESH',mode='VOXEL',voxel_size=.042,use_smooth_shade=True); apply(o,'SMOOTH',factor=.5,iterations=2)
for v in o.data.vertices:                                         # the strokes of the chisel
    c=v.co.copy(); inside=abs(c.x)<1.12 and FY+.05<c.y<cy+2.8; v.co+=NZ.noise_vector(c/.16)*(.010 if inside else .004)+NZ.noise_vector(Vector((c.x+c.z*.8,c.y+c.z*.8,(c.x+c.y-c.z)*.25))/.05)*(.0045 if inside else .003)
    if c.z<.03: v.co.z=0
apply(o,'DECIMATE',ratio=.42)
top=o.copy(); top.data=o.data.copy(); bpy.context.scene.collection.objects.link(top); CZ=1.63
cut(o,block(9,9,3,(0,0,CZ))); cut(top,block(9,9,3,(0,0,CZ-3))); top['part']='roof'
[(creases(q,48),apply(q,'EDGE_SPLIT',split_angle=radians(70),use_edge_sharp=False)) for q in(o,top)]; o['bake']='open'
s=box(.92,.34,.14,(0,cy+.16,IN-.005),.02,2); rough(fine(s,3),.006,.08); s['bake']='open'                                        # a step down inside
# the court before the door, with the channel in which the stone runs
g=finely(block(4.5,1.60,.16,(0,FY-.43,0)),.09); 
for v in g.data.vertices: c=v.co.copy(); v.co+=NZ.noise_vector(c/.3)*(.012 if c.z>.1 and c.y>FY-1.1 else .05)*Vector((1,1,.6)).length*.6 if c.z>.01 else Vector((0,0,0))
cut(g,block(3.35,.40,.30,(.72,FY-.170,.055))); creases(g,32)
c=finely(block(1.62,.20,.52,(1.36,FY-.480,.10)),.07); rough(c,.018,.22,4); rough(c,.006,.05,2); creases(c,40)
for i in range(26): a=R.uniform(-2.3,2.3); rock((a,FY-R.uniform(.95,1.30),.03),R.uniform(.06,.20),i,'tombrock',.25,.6,3)
# 1 - the bench and the linen cloths
put(step=1,mat='linen'); BZ=.72; by=cy+1.95+.32
def shroud(u,v):
    x=-.74+1.36*u; w=.21+.03*sin(u*9); y=by+(v-.5)*2*w; h=.055+.028*NZ.noise((u*5,v*3,1))+.05*sin(pi*v)**.7*(.55+.35*sin(u*pi)); f=.016*sin(v*34+3*sin(u*5))*sin(pi*v)+.008*sin(u*52+v*7); edge=min(1,min(v,1-v)*9,min(u,1-u)*14); return Vector((x+.014*sin(v*19),y+.015*sin(u*23),BZ+.006+(h+f)*edge))
o=cloth(shroud,150,60,.0025,'linen',1.3); o['bake']='open'
def napkin(u,v): e=min(1,min(u,1-u,v,1-v)*7); return Vector((.80+(u-.5)*.21+.004*sin(v*21),by+(v-.5)*.19,BZ+.006+e*(.048+.006*sin(u*8+v*5)+.004*sin(v*31))))
for k in range(3): o=cloth(lambda u,v,k=k:napkin(u,v)*1+Vector((.004*k,-.003*k,.012*k)),30,30,.002,'linen',.25); o['bake']='open'
for k in range(3): P=catmull([(-.55+.35*k,by-.20,BZ+.030),(-.42+.35*k,by-.27,BZ+.020),(-.40+.35*k,by-.335,BZ-.02),(-.38+.35*k,by-.345,BZ-.16-.05*k)],12); F=frames(P); o=loft([[p+s_*(q*.030)+u_*(.003*sin(i*.5+q*2)) for q in(-1,-.5,0,.5,1)] for i,(p,(s_,u_)) in enumerate(zip(P,F))],'linen',closed=False); apply(o,'SOLIDIFY',thickness=.002); o['bake']='open'
for x,y,h in((-.93,cy+.35,.22),(-.80,cy+.20,.15)): j=lathe([(0,0),(.30*h,0),(.42*h,.18*h),(.46*h,.42*h),(.34*h,.70*h),(.17*h,.82*h),(.16*h,.92*h),(.23*h,h),(.20*h,h),(.13*h,.92*h),(.14*h,.80*h)],48,(x,y,IN+.004),'pottery'); j['bake']='open'         # spices and ointments
# 2 - the stone
put(step=2,mat='tombrock',part='stone'); r=.70; t=.30; prof=[(0,0)]+[(r*k/12,0) for k in range(1,12)]+[(r-.03,.002),(r-.006,.018),(r,.05),(r,.10),(r,.15),(r,.20),(r,t-.05),(r-.006,t-.018),(r-.03,t-.002)]+[(r*k/12,t) for k in range(11,0,-1)]+[(0,t)]
o=lathe(prof,110,n=0); rough(o,.016,.30,3); rough(o,.006,.06,5); o.data.transform(Matrix.Translation((0,FY-.055,.055+r))@Matrix.Rotation(pi/2,4,'X')); creases(o,40)
sc=bpy.context.scene; sc['lifts']=json.dumps(dict(stone=[1.36,0,0],roof=[0,0,0])); sc['fades']=json.dumps(['roof']); save('tomb')
