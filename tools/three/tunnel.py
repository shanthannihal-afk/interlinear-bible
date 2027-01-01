"""Hezekiah's tunnel, 2 Kings 20:20; 2 Chronicles 32:2-4, 30: a piece of it near the place where the two crews met, cut open on one side. It is 533 m long, about 60 cm
wide and mostly about 1.8 m high; the marks of the picks point to each other. The inscription (now in Istanbul) was cut near its end at the pool."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(24); R_=random.Random(24); L=9.6; HB=3.5; DB=2.0; F=.62
def mid(x): return .44+.16*sin(x*.75+.4)+(.20 if x>.35 else .20*max(0,(x+.25)/.6) if x>-.25 else 0)*1.0
def high(x): s=max(0,min(1,(x+.05)/.35)); s=s*s*(3-2*s); return (1.82+.05*sin(x*1.3))*(1-s)+(2.18+.06*sin(x*1.1+1))*s
def marks(x,z,side):                                                                  # strokes of the pick, slanting away from the crew that made them
    q=(x*side*.86+z*.50)/.115+.9*NZ.noise((x*1.7,z*1.7,4)); c=(z*.86-x*side*.5)/.42+1.3*NZ.noise((x*1.1,z*1.1,9)); return .017*abs(sin(pi*q))**1.5*(.45+.55*abs(sin(pi*c)))
def bore(x,v):
    """v from 0 (front edge of the floor) over the back wall to 1 (front edge of the ceiling)."""
    h=high(x); back=mid(x)+.33; f0=.0; r=.10; side=-1 if x<.15 else 1
    if v<.18: t=v/.18; y=f0+(back-r-f0)*t; z=F+.012*NZ.noise((x*3,y*3,1)); n=Vector((0,0,1)); m=.35
    elif v<.24: t=(v-.18)/.06*pi/2; y=back-r+r*sin(t); z=F+r-r*cos(t); n=Vector((0,-sin(t),cos(t))); m=.6
    elif v<.80: t=(v-.24)/.56; y=back+.035*sin(pi*t); z=F+r+(h-2*r-.06)*t; n=Vector((0,-1,0)); m=1
    elif v<.87: t=(v-.80)/.07*pi/2; q=.16; y=back-q+q*cos(t); z=F+h-q+q*sin(t); n=Vector((0,-cos(t),-sin(t))); m=.8
    else: t=(v-.87)/.13; y=(back-.16)*(1-t); z=F+h+.02*sin(x*4+y*5); n=Vector((0,0,-1)); m=.6
    d=marks(x,z+y*.7,side)*m+.035*NZ.noise((x*1.4,y*2,z*1.4))+.012*NZ.noise((x*6,y*6,z*6)); e=max(0,1-abs(x-.15)/.10)*.05*m
    return Vector((x,y,z))+n*(-d+e)*(1 if 0<v<1 else .25)
def part(x0,x1,step):
    put(step=step,mat='limestone',rise=True); n=int((x1-x0)/.0245); m=70; o=cloth(lambda u,v:bore(x0+(x1-x0)*u,v),n,m,0,'limestone',1); grain(o,lambda c:(c.x,c.z+c.y,c.y)); o['bake']='open' if 0 else ''
    lip0=[bore(x0+(x1-x0)*i/n,0) for i in range(n+1)]; lip1=[bore(x0+(x1-x0)*i/n,1) for i in range(n+1)]; fy=-.02
    def skirt(A,zf,k):
        R=[]
        for j in range(k+1): t=j/k; R.append([Vector((p.x,(p.y if j==0 else fy+.05*NZ.noise((p.x*2,(p.z+(zf(p.x)-p.z)*t)*2,3))),p.z+(zf(p.x)-p.z)*t)) for p in A])
        loft(R,'stone',closed=False,sharp=50)
    top=lambda x:HB+.16*NZ.noise((x*.5,0,8))+.05*NZ.noise((x*2,0,8)); skirt(lip0,lambda x:0,5); skirt(lip1,top,8)
    tp=lambda u,v:(lambda x:Vector((x,-.02+(DB+.02)*v,top(x)+(.10*NZ.noise((x*.8,v*2,8))+.03*NZ.noise((x*3,v*6,8)))*min(1,v*4) if v>0 else top(x))))(x0+(x1-x0)*u); cloth(tp,70,14,0,'stone',5); m2=40
    bk=lambda u,v:(lambda x:Vector((x,DB+.05*NZ.noise((x*1.5,v*4,2)) if 0<v<1 else DB,tp(u,1).z*v)))(x0+(x1-x0)*u); cloth(bk,40,10,0,'stone',5)
    for x,out in((x0,step==0),(x1,step==1)):
        if not out: continue
        S_=[bore(x,i/70) for i in range(71)]; bm=bmesh.new(); u=0 if x==x0 else 1; edge=[Vector((x,S_[0].y,0))]+S_+[Vector((x,-.02,top(x)))]+[tp(u,i/8) for i in range(1,9)]+[Vector((x,DB,0))]; bm.faces.new([bm.verts.new(p) for p in edge]); bmesh.ops.triangulate(bm,faces=bm.faces); mesh('end',bm,'stone',smooth=False)
# ---- 0: the crew that came from the spring    1: the crew that came from the pool
part(-L/2,.15,0); part(.15,L/2,1)
# ---- 2: the inscription
put(step=2,mat='plaster',rise=False); TX=['הנקבה · וזה · היה · דבר · הנקבה · בעוד · מנפם · את','הגרזן · אש · אל · רעו · ובעוד · שלש · אמת · להנקב · נשמע · קל · אש · ק','רא · אל · רעו · כי · הית · זדה · בצר · מימן · ומשמאל · ובים · ה','נקבה · הכו · החצבם · אש · לקרת · רעו · גרזן · על · גרזן · וילכו','המים · מן · המוצא · אל · הברכה · במאתים · ואלף · אמה · ומא','ת · אמה · היה · גבה · הצר · על · ראש · החצבם']
IX,IZ=3.15,F+1.34; IW,IH=.92,.36
def tab(x,z,out=0): q=[mid(IX+a)+.33 for a in(-.5,0,.5)]; s=(q[2]-q[0]); return Vector((IX+x,q[1]+s*x-.020-out,IZ+z))
cloth(lambda u,v:tab((u-.5)*IW,(v-.5)*IH),12,6,.03,'limestone')
tube([tab(x,z,.004) for x,z in((-IW/2,-IH/2),(IW/2,-IH/2),(IW/2,IH/2),(-IW/2,IH/2))],.008,6,'limestone',closed=True)
for k,l in enumerate(TX): write(l,.030,lambda x,y:tab(x,IH/2-.052-k*.051+y,.0012),IW-.09,'cutink',.15)
# ---- 3: the water of the spring runs through it into the city
put(step=3,mat='water',rise=True); ZW=F+.34
def wat(u,v): x=-L/2+.01+(L-.02)*u; b=mid(x)+.30; return Vector((x,-.015+(b+.015)*v,ZW+.006*sin(x*9+v*5)+.005*sin(x*23-v*9)))
cloth(wat,200,8,0,'water',4); loft([[wat(i/200,0) for i in range(201)],[Vector((wat(i/200,0).x,-.015,F-.01)) for i in range(201)]],'water',closed=False)
# ---- 4: a man walks through it with a lamp
put(step=4,mat='wool',rise=False); X0=-2.1; M=Matrix.Translation((X0,mid(X0)+.0,F))@Matrix.Rotation(radians(72),4,'Z')
for o in folk('wool','bluewool',5200,'whitelinen'): o.data.transform(M@Matrix.Diagonal((.86,.9,.97,1)))
h=M@Vector((-.285,-.17,.86)); lp=saucer(.040,.018); lp['mat']='pottery'; lp.data.transform(Matrix.Translation(h)); flame(h+Vector((0,-.035,.016)),.035,.006)
save('tunnel')
