"""The armour of Ephesians 6:13-17, in the order of the text: belt, breastplate, shoes, shield, helmet and sword, in the form that Roman soldiers of the first
century wore (finds from Corbridge, Kalkriese and Mainz; the curved shield from Dura-Europos). The figure is the one of goliath.py, made as tall as other men."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
_s=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'goliath.py'),encoding='utf-8').read(); _i=_s.index('# how far each point of the coat'); _j=_s.index('def limb('); _k=_s.index('# a broad belt that takes')
exec(compile(_s[:_i],'goliath.py','exec')); exec(compile(_s[_j:_k],'goliath.py','exec'))
S_=HIGH/1.74; SUIT=bvh([SK,TN]); BODY=bvh([B]); bpy.data.objects.remove(SK)           # all below is measured in the size of a man, times S_
for o in list(bpy.context.scene.objects):                                             # the plain sandals go, the shoes come later
    if o.type=='MESH' and o['mat']=='leather' and max(v.co.z for v in o.data.vertices)<.45: bpy.data.objects.remove(o)
W0=WA/S_
# ---- 1: the belt round his waist
put(step=1,mat='darkskin'); ZB_=WA-.030*S_; BG=[max(x) for x in zip(*[ring(ZB_+h*S_,0,110,0,SUIT,.60) for h in(-.02,0,.02)])]; SKR=bvh([o for o in bpy.context.scene.objects if o.type=='MESH' and o['mat']=='redwool'])
BG=[max(a,b) for a,b in zip(BG,ring(ZB_,0,110,0,SKR,.60))]
for _ in range(6): BG=[(BG[i-1]+2*BG[i]+BG[(i+1)%110])/4 for i in range(110)]
def BT(u,v,more=0): x=(u%1)*110; i=int(x)%110; r=BG[i]*(1-x+int(x))+BG[(i+1)%110]*(x-int(x))+.008*S_+more*S_; return Vector((r*sin(2*pi*u),CY-r*cos(2*pi*u),ZB_+(.046*v-.023)*S_))
cloth(lambda u,v:BT(u,v),110,3,.004*S_,'darkskin')
for i in range(22):                                                                  # plates of bronze on it
    if i==0: continue
    u=i/22; e=.0165; cloth(lambda a,b:BT(u+(a-.5)*2*e,.06+.88*b,.0042),4,3,.0018*S_,'bronze'); lathe([(0,.006),(.005,.005),(.008,.0015),(.009,0)],14,mat='bronze',n=2).data.transform(stand(BT(u,.5,.0055),BT(u,.5,.1)-BT(u,.5),0,S_))
P=[BT(x*.021,.5+.62*y,.008) for x,y in[(cos(2*pi*i/28)*(1 if abs(cos(2*pi*i/28))<.75 else .98),sin(2*pi*i/28)) for i in range(28)]]; tube(P,.0032*S_,8,'bronze',closed=True); tube([BT(0,-.10,.008),BT(0,1.10,.008)],.0026*S_,8,'bronze')
for k in range(5):                                                                   # the straps with studs that hang from it
    u0=(k-2)*.0175
    def st(u,v,more=0): p=BT(u0+(u-.5)*.0125,0,.005+more); return p+Vector((0,-.012*S_*sin(pi*min(1,v)*.5)-.016*S_*v,-.205*S_*v))
    cloth(st,3,12,.0028*S_,'darkskin')
    for j in range(7): lathe([(0,.0042),(.0042,.0034),(.0068,0)],10,mat='bronze',n=2,sharp=0).data.transform(stand(st(.5,.10+.125*j,.003),(0,-1,0),0,S_))
    lathe([(0,.0),(.006,-.004),(.0085,-.016),(.004,-.030),(0,-.034)],12,st(.5,1.0)/S_,'bronze',n=2).data.transform(Matrix.Scale(S_,4))
# ---- 2: the breastplate: bands of iron round the body, plates on breast and back, and bands over the shoulders
put(step=2,mat='iron'); Z0,Z1=ZB_+.030*S_,J['upperarm01.L'].z-.085*S_; NH=6; HZ=(Z1-Z0)/NH
RR=[[max(a,b) for a,b in zip(ring(Z0+(Z1-Z0)*j/12,.036,144,8,TORSO,.42),[0]*144 if j>6 else ring(Z0+(Z1-Z0)*j/12,0,144,6,SUIT,.40))] for j in range(13)]
for _ in range(4): RR=[[(RR[max(0,j-1)][i]+2*RR[j][i]+RR[min(12,j+1)][i])/4 for i in range(144)] for j in range(13)]
def body(u,z,more=0):
    x=(u%1)*144; i=int(x)%144; f=x-int(x); y=max(0,min(11.999,(z-Z0)/(Z1-Z0)*12)); j=int(y); g=y-j; r=(RR[j][i]*(1-f)+RR[j][(i+1)%144]*f)*(1-g)+(RR[j+1][i]*(1-f)+RR[j+1][(i+1)%144]*f)*g+more*S_; return Vector((r*sin(2*pi*u),CY-r*cos(2*pi*u),z))
def edgeof(f,nu,nv): return [f(0,i/nv) for i in range(nv)]+[f(i/nu,1) for i in range(nu)]+[f(1,1-i/nv) for i in range(nv)]+[f(1-i/nu,0) for i in range(nu)]
for h in range(NH):
    for a,b in((.006,.494),(.506,.994)):
        f=lambda u,v:body(a+(b-a)*u,Z0+HZ*(h-.06+1.22*v),.0035+.0042*(1-v)+.0006*sin(pi*v)); cloth(f,54,5,.0016*S_,'iron'); tube([f(i/54,0) for i in range(55)],.0016*S_,6,'iron')
    for c in(0,.5):                                                                  # loops of bronze and the lacing that closes the bands
        for s in(1,-1): q=body(c+s*.016,Z0+HZ*(h+.5),.0085); tube([q+Vector((.0055*S_*cos(t),0,.0055*S_*sin(t))) for t in[2*pi*i/14 for i in range(14)]],.0016*S_,6,'bronze',closed=True); lathe([(0,.0030),(.0045,.0022),(.0062,0)],10,mat='bronze',n=2,sharp=0).data.transform(stand(body(c+s*.026,Z0+HZ*(h+.5),.0062),q-Vector((0,CY,q.z)),0,S_))
        if h<NH-1: P=[body(c+x,Z0+HZ*(h+.5+y),.0105) for x,y in((.016,0),(0,.5),(-.016,1))]; tube(P,.0017*S_,6,'leather'); P=[body(c-x,Z0+HZ*(h+.5+y),.0105) for x,y in((.016,0),(0,.5),(-.016,1))]; tube(P,.0017*S_,6,'leather')
def face(x,z,back):                                                                   # the surface of breast or back at x and z
    q=SUIT.ray_cast(Vector((x,(2 if back else -2),z)),Vector((0,-1 if back else 1,0)),4)[0]; return q.y if q else None
def plate(s,back):
    n,m=12,12; X0,X1=.006*S_,.142*S_; ZL=Z1-.030*S_; zt=lambda x:(1.412 if not back else 1.440)*S_+.030*S_*(x/X1)-(.055*S_*(1-min(1,x/(.062*S_)))**1.5*(1 if not back else .35)); G=[[None]*(m+1) for _ in range(n+1)]
    for i in range(n+1):
        for j in range(m+1): x=X0+(X1-X0)*i/n; z=ZL+(zt(x)-ZL)*j/m; G[i][j]=[s*x,face(s*x,z,back),z]
    k=[c[1] for r in G for c in r if c[1] is not None]; d=sum(k)/len(k)
    for r in G:
        for c in r: c[1]=d if c[1] is None else c[1]
    for _ in range(5):
        Y=[[(G[max(0,i-1)][j][1]+G[min(n,i+1)][j][1]+G[i][max(0,j-1)][1]+G[i][min(m,j+1)][1]+2*G[i][j][1])/6 for j in range(m+1)] for i in range(n+1)]
        for i in range(n+1):
            for j in range(m+1): G[i][j][1]=Y[i][j]
    sg=1 if back else -1; f=lambda u,v:(lambda c:Vector((c[0],c[1]+sg*.0085*S_,c[2])))(G[min(n,int(u*n+.5))][min(m,int(v*m+.5))]); cloth(f,n,m,.0018*S_,'iron'); tube(edgeof(f,n,m),.0019*S_,6,'iron',closed=True)
    for u,v in((.2,.15),(.2,.55),(.8,.15),(.8,.8)): lathe([(0,.0034),(.0055,.0026),(.0078,0)],12,mat='bronze',n=2,sharp=0).data.transform(stand(f(u,v)+Vector((0,sg*.001*S_,0)),(0,sg,0),0,S_))
    return f
for s in(1,-1):
    for back in(False,True): plate(s,back)
for i in(0,1): q=Vector((0,face(0,(1.27+.055*i)*S_,False)-.0125*S_,(1.27+.055*i)*S_)); bar([q+Vector((-.024*S_,0,0)),q,q+Vector((.024*S_,0,0))],.003*S_,.011*S_,'bronze'); tube([q+Vector((.005*S_*cos(t),-.003*S_,.0075*S_*sin(t))) for t in[2*pi*k/14 for k in range(14)]],.0016*S_,6,'bronze',closed=True)
for s,S in((1,'L'),(-1,'R')):                                                         # the bands over the shoulder
    a=J['upperarm01.'+S]; e=J['lowerarm01.'+S]; AX_=catmull([Vector((s*.060*S_,a.y+.012*S_,a.z+.004*S_)),Vector((s*.130*S_,a.y+.006*S_,a.z-.010*S_)),a+Vector((-s*.006*S_,0,-.022*S_)),a.lerp(e,.22),a.lerp(e,.44),a.lerp(e,.60)],8); n=len(AX_)-1
    def ax(t): y=max(0,min(n-1e-6,t*n)); i=int(y); return AX_[i].lerp(AX_[i+1],y-i)
    NT,NA=30,28; A0=radians(112); GG=[]
    for j in range(NT+1):
        c=ax(j/NT); d=(ax(min(1,j/NT+.06))-ax(max(0,j/NT-.06))).normalized(); fr=Vector((0,-1,0)); fr=(fr-d*d.dot(fr)).normalized(); up=d.cross(fr)*(1 if s<0 else -1); up=up if up.z>0 or up.x*s>0 else -up; row=[]
        for i in range(NA+1):
            t=-A0+2*A0*i/NA; r_=(up*cos(t)+fr*sin(t)); q=SUIT.ray_cast(c+r_*.34*S_,-r_,.34*S_)[0]; row.append((c,r_,(q-c).length if q else .07*S_))
        GG.append(row)
    RG=[[x[2] for x in r] for r in GG]; RG=[[min(x,.125*S_) for x in r] for r in RG]
    for _ in range(7): RG=[[(RG[max(0,j-1)][i]+RG[min(NT,j+1)][i]+RG[j][max(0,i-1)]+RG[j][min(NA,i+1)]+2*RG[j][i])/6 for i in range(NA+1)] for j in range(NT+1)]
    def sh(t,a_,more):
        y=max(0,min(NT-1e-6,t*NT)); j=int(y); g=y-j; x=max(0,min(NA-1e-6,a_*NA)); i=int(x); f=x-i; L=lambda A:(A[j][i]*(1-f)+A[j][i+1]*f)*(1-g)+(A[j+1][i]*(1-f)+A[j+1][i+1]*f)*g; c=GG[j][0][0].lerp(GG[j+1][0][0],g); d=(GG[j][i][1]*(1-f)+GG[j][i+1][1]*f)*(1-g)+(GG[j+1][i][1]*(1-f)+GG[j+1][i+1][1]*f)*g; return c+d.normalized()*(L(RG)+more*S_)
    BN=7
    for k in range(BN):
        t0,t1=.05+.95*k/BN,.05+.95*(k+1.30)/BN; cut_=.02+.012*k
        f=lambda u,v:sh(t0+(min(1,t1)-t0)*v,cut_+(1-2*cut_)*u,.0120+.0045*v*1.0-.0012*k*0); cloth(f,28,5,.0016*S_,'iron'); tube([f(i/28,1) for i in range(29)],.0016*S_,6,'iron'); tube([f(0,0),f(0,.5),f(0,1)],.0016*S_,6,'iron'); tube([f(1,0),f(1,.5),f(1,1)],.0016*S_,6,'iron')
        for u in(.12,.5,.88): q=f(u,.45); lathe([(0,.0028),(.0040,.0022),(.0058,0)],10,mat='bronze',n=2,sharp=0).data.transform(stand(q,q-ax(t0),0,S_))
# ---- 3: shoes of straps of leather, with nails under the soles
put(step=3,mat='leather')
for s,S in((1,'L'),(-1,'R')):
    FT=[v.co for v in B.data.vertices if v.co.z<.10 and v.co.x*s>0]; fx,fy=sum(p.x for p in FT)/len(FT),sum(p.y for p in FT)/len(FT); an=.5*math.atan2(2*sum((p.x-fx)*(p.y-fy) for p in FT),sum((p.x-fx)**2-(p.y-fy)**2 for p in FT)); ax_=Vector((cos(an),sin(an),0)); ax_=ax_ if ax_.y<0 else -ax_; sd=Vector((-ax_.y,ax_.x,0)); O=Vector((fx,fy,0)); L1=max((p-O).dot(ax_) for p in FT)+.010; L0=min((p-O).dot(ax_) for p in FT)-.010; W1=max(abs((p-O).dot(sd)) for p in FT)+.010
    out=lambda t,h:O+ax_*((L0+L1)/2+(L1-L0)/2*cos(t))+sd*(W1*(.86+.14*cos(t))*sin(t))+Vector((0,0,h)); loft([[out(2*pi*i/44,h) for i in range(44)] for h in(.004,.022)],'leather'); copies(lathe([(0,.0),(.006,.002),(.0075,.006)],8,mat='iron',n=0),[Matrix.Translation(out(2*pi*i/16,0)*.9+O*.1) for i in range(16)])
    def on(p,c): q=BODY.ray_cast(p,(c-p).normalized(),1)[0]; return (q or c)+(p-c).normalized()*.006
    for y in(.22,.34,.46,.58,.70,.81):                                                 # the straps across the foot
        c=O+ax_*(L0+(L1-L0)*y)+Vector((0,0,.035)); P=[on(c+(sd*cos(t)*.30+Vector((0,0,1))*sin(t)*.42)+(-ax_*.10*sin(t)),c) for t in[-.25+(pi+.5)*i/20 for i in range(21)]]; P=[p if p.z>.014 else Vector((p.x,p.y,.014)) for p in P]
        for _ in range(2): P=[P[0]]+[(P[i-1]+2*P[i]+P[i+1])/4 for i in range(1,20)]+[P[-1]]
        tube(P,.0115,8,'leather',flat=.42)
    lg=limb(J['foot.'+S]+Vector((0,0,.02)),J['foot.'+S].lerp(J['lowerleg01.'+S],.42),BODY,.006,32,8,.2,3)
    for k in range(4): tube([lg(u/40,.10+.24*k+.03*sin(2*pi*u/40)) for u in range(40)],.0105,8,'leather',closed=True,flat=.42)
    for u0 in(.0,.25,.5,.75): tube([lg(u0+.012*sin(5*v),v) for v in[.02+.90*i/16 for i in range(17)]],.0095,8,'leather',flat=.42)
    for w in(-1,1): tube(catmull([on(O+ax_*(L0+(L1-L0)*.70)+sd*w*.0+Vector((0,0,.4)),O+ax_*(L0+(L1-L0)*.70)+Vector((0,0,.03))),on(O+ax_*(L0+(L1-L0)*.52)+sd*w*.03+Vector((0,0,.4)),O+ax_*(L0+(L1-L0)*.50)+Vector((0,0,.03))),lg(w*.06,.08)],8),.0085,8,'leather',flat=.42)
# ---- 4: the shield on his left arm
put(step=4,mat='redskin'); HN=(J['finger3-1.L']+J['wrist.L'])/2; TS,WS,RS=1.05*S_,.62*S_,.46*S_; MS=Matrix.Translation(Vector((HN.x+.055*S_,HN.y-.085*S_,HN.z-.02*S_)))@Matrix.Rotation(radians(64),4,'Z')
def sf(u,v,more=0): a=(u-.5)*WS/RS; r=RS+more*S_; return MS@Vector((r*sin(a),RS-r*cos(a),(v-.5)*TS))
cloth(lambda u,v:sf(u,v),34,24,.009*S_,'redskin'); cloth(lambda u,v:sf(u,v,-.0095),34,24,.001*S_,'timber')
E=[(0,i/24) for i in range(24)]+[(i/34,1) for i in range(34)]+[(1,1-i/24) for i in range(24)]+[(1-i/34,0) for i in range(34)]; tube([sf(u,v,-.004) for u,v in E],.0085*S_,8,'bronze',closed=True)
for a,b in(((.5,.02),(.5,.36)),((.5,.64),(.5,.98)),((.02,.5),(.30,.5)),((.70,.5),(.98,.5))): tube([sf(a[0]+(b[0]-a[0])*i/10,a[1]+(b[1]-a[1])*i/10,.003) for i in range(11)],.007*S_,8,'gold',flat=.5)
for w,h in((.84,.90),(.44,.30)): P=[((1-w)/2,(1-h)/2+h*i/12) for i in range(12)]+[((1-w)/2+w*i/16,(1+h)/2) for i in range(16)]+[((1+w)/2,(1+h)/2-h*i/12) for i in range(12)]+[((1+w)/2-w*i/16,(1-h)/2) for i in range(16)]; tube([sf(u,v,.0022) for u,v in P],.0042*S_,6,'gold',closed=True,flat=.5)
bs=join([lathe([(0,.072),(.028,.066),(.054,.042),(.066,.014),(.074,.006),(.080,.005)],36,mat='iron',n=3),box(.215,.235,.004,(0,0,.002),.0015,2,'iron')]); 
for v in bs.data.vertices: v.co.z-=(v.co.x**2)/(2*.46) 
nr=(sf(.5,.5,.1)-sf(.5,.5)).normalized(); bs.data.transform(Matrix.Translation(sf(.5,.5,.0005))@Matrix.Rotation(radians(64),4,'Z')@Matrix.Rotation(pi/2,4,'X')@Matrix.Scale(S_,4))
for x in(-1,1):
    for y in(-1,1): lathe([(0,.004),(.005,.003),(.0075,0)],10,mat='bronze',n=2,sharp=0).data.transform(stand(sf(.5+x*.15,.5+y*.098,.0055),sf(.5+x*.15,.5,.1)-sf(.5+x*.15,.5),0,S_))
tube([sf(.5+(i/10-.5)*.34,.5,-.022-.010*sin(pi*i/10)) for i in range(11)],.013*S_,10,'timber')
# ---- 5: the helmet
put(step=5,mat='bronze'); HC=Vector((0,J['head'].y+.012,HIGH-.130))
def skull(a,z):
    d=Vector((sin(a),-cos(a),0)); o=Vector((HC.x,HC.y,z)); q=BODY.ray_cast(o+d*.5,-d,.5)[0]; return (q-o).length if q else None
ZR=HC.z+.034; rg=[skull(2*pi*i/72,ZR) or .13 for i in range(72)]
for _ in range(8): rg=[(rg[i-1]+2*rg[i]+rg[(i+1)%72])/4 for i in range(72)]
def helm(u,v,more=0): x=(u%1)*72; i=int(x)%72; r=rg[i]*(1-x+int(x))+rg[(i+1)%72]*(x-int(x))+.020; a=2*pi*u; r=r*(max(0,1-v**2.4))**.5+more*(1 if v<.97 else 0); return Vector((HC.x+r*sin(a),HC.y-r*cos(a),ZR+.158*v))
cloth(lambda u,v:helm(u,v*.9995),72,26,0,'bronze')
hr=twin(B,'hair'); trim(hr,lambda c:c.z<J['head'].z+.020 or (c.z<ZR+.002 and c.y<HC.y+.055) or (c.z<ZR+.045 and c.y<HC.y+.055-3.6*(c.z-ZR-.002))); hr['step']=0
for v,n_ in [(v,v.normal.copy()) for v in hr.data.vertices]: v.co+=n_*.0045
def neck(u,v): a=.22+.56*u; p=helm(a,0,.002); k=max(0,sin(pi*u))**.45; o=Vector((sin(2*pi*a),-cos(2*pi*a),0)); return p+Vector((0,0,-.135*min(1,v/.62)*k))+o*(.004+.115*max(0,(v-.58)/.42)**.9*k)+Vector((0,0,-.022*max(0,(v-.6)/.4)*k))
cloth(neck,44,16,.0035,'bronze'); tube([neck(i/44,1) for i in range(45)],.0050,8,'bronze')
for w in(.25,.42): tube([neck(.06+.88*i/40,w)+Vector((0,.003,0)) for i in range(41)],.0036,6,'bronze')
tube([helm(i/72,0,.003) for i in range(72)],.0062,8,'bronze',closed=True)
br=[helm(-.20+.40*i/30,.10,.0) for i in range(31)]; cloth(lambda u,v:helm(-.19+.38*u,.085,.002)+(lambda o:o*(.034*v*max(0,sin(pi*u))**.4)+Vector((0,0,-.004*v)))(Vector((sin(2*pi*(-.19+.38*u)),-cos(2*pi*(-.19+.38*u)),0))),30,3,.0035,'bronze'); tube([helm(-.19+.38*i/30,.085,.002)+Vector((sin(2*pi*(-.19+.38*i/30)),-cos(2*pi*(-.19+.38*i/30)),-.1))*(.034*max(0,sin(pi*i/30))**.4) for i in range(31)],.0042,8,'bronze')
for s in(1,-1):                                                                      # eyebrows in relief, guards over the ears, cheek pieces
    for k in range(3): tube([helm(s*(.018+.105*i/12),.26+.05*k+.10*sin(pi*i/12),.0015) for i in range(13)],lambda q:.0042*sin(pi*(.1+.85*q)),6,'bronze')
    P=[(lambda p:p+Vector((s*.014,0,0)))(Vector((HC.x+s*((skull(s*pi/2,HC.z) or .12)+.012),HC.y+.030+.040*cos(t),HC.z-.012+.052*sin(t)))) for t in[pi*i/14 for i in range(15)]]; tube(P,.0062,8,'bronze',flat=.5)
    def cheek(u,v): w=1-.25*v; a=s*(.214-.118*u*w-.012*v-.020*max(0,sin(pi*min(1,v*1.25)))*(u>.9)); z=ZR-.006-.205*v; r=skull(2*pi*a,max(z,HC.z-.145)) or .11; return Vector((HC.x+(min(r,.155)+.013)*sin(2*pi*a),HC.y-(min(r,.155)+.013)*cos(2*pi*a),z))
    G2=[[cheek(i/12,j/16) for j in range(17)] for i in range(13)]
    for _ in range(4): G2=[[(G2[max(0,i-1)][j]+G2[min(12,i+1)][j]+G2[i][max(0,j-1)]+G2[i][min(16,j+1)]+2*G2[i][j])/6 for j in range(17)] for i in range(13)]
    ck=lambda u,v:G2[min(12,int(u*12+.5))][min(16,int(v*16+.5))]; cloth(ck,12,16,.0035,'bronze'); tube(edgeof(ck,12,16),.0042,6,'bronze',closed=True)
    for u,v in((.5,.12),(.45,.5),(.45,.86)): q=ck(u,v); lathe([(0,.006),(.007,.0045),(.011,0)],14,mat='bronze',n=2,sharp=0).data.transform(stand(q,(s*1,-.55,0),0,1))
lathe([(0,0),(.016,0),(.014,.006),(.007,.012),(.008,.022),(.013,.030),(.009,.040),(0,.044)],20,(HC.x,HC.y,ZR+.156),'bronze',n=3)
# ---- 6: the sword in his right hand
put(step=6,mat='steel' if 'steel' in MATS else 'iron'); G0=GR['R']; c=Vector([sum(p[k] for p in G0)/len(G0) for k in range(3)]); ds=Vector((-.10,-.16,1)).normalized(); side=Vector((1,-.35,0)); side=(side-ds*ds.dot(side)).normalized(); tk=ds.cross(side); g=c-ds*.052*S_; R=[]; BL=.53*S_
for i in range(25):
    k=i/24; w=.0265*S_*(1-.06*sin(pi*min(1,k/.78))) if k<.78 else .0265*S_*(1-((k-.78)/.22))**.95+.0004; t=.0042*S_*(1-.5*k); q=c+ds*(.060*S_+BL*k); R.append([q+side*w,q+tk*t,q-side*w,q-tk*t])
loft(R,sharp=15)
loft([[g+ds*h*S_+side*(w*S_*cos(e))+tk*(t*S_*sin(e)) for e in[2*pi*j/24 for j in range(24)]] for h,w,t in((.100,.030,.016),(.104,.036,.020),(.112,.036,.020),(.120,.020,.012))],'timber')
loft([[g+ds*h*S_+side*(w*S_*cos(e))+tk*(w*.86*S_*sin(e)) for e in[2*pi*j/20 for j in range(20)]] for h,w in((.0,.0165),(.012,.0195),(.025,.0170),(.038,.0195),(.050,.0170),(.062,.0195),(.075,.0170),(.088,.0195),(.101,.0165))],'ivory'); q=lathe([(0,-.026),(.016,-.023),(.0235,-.010),(.024,0),(.020,.012),(.012,.020),(0,.021)],24,mat='timber',n=3); q.data.transform(stand(g-ds*.016*S_,ds,0,S_))
for o in list(bpy.context.scene.objects):
    if o.type=='MESH': o.matrix_world=Matrix.Scale(1/S_,4)@o.matrix_world
centre(); save('armour')
