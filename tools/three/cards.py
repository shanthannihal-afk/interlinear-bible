"""The pictures on the cards of the Today tab and on the banners: rendered in Blender from the app's own models.
blender -b -P cards.py -- TEX_DIR OUT_DIR [samples] name ...     TEX_DIR holds the colour halves of the photo tiles; cards_webp.py makes the assets."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
A=sys.argv[sys.argv.index('--')+1:]; TEX,OUT=A[0],A[1]; SAMPLES=int(A[2]) if A[2].isdigit() else 160; NAMES=[a for a in A[2:] if not a.isdigit()]
MEAN={k:v['mean'] for k,v in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'photos.json'),encoding='utf-8')).items()}
MATS.update(grape=('3a1a45',0,.28,0,1),pomegranate=('9c2a24',0,.38,0,1),olive_=('59662c',0,.35,0,1),barley=('d9b25a',0,.6,0,1),stalk=('c9b05e',0,.7,0,1),leafgreen=('5f7434',0,.6,0,1),oliveleaf=('6f7f55',0,.55,0,1),clay2=('a8683f',0,.75,12,.3),bluecoat=('33507c',0,.95,6,1.6),greencoat=('66703a',0,.95,6,1.6),redcoat=('8e3a2a',0,.95,6,1.6),route=('b3261a',0,.35,0,1),pin=('e6b04a',1,.25,0,1))
WEAR.update(clay2=('clay',.3,1.2,1,1),bluecoat=('wool',.16,1,1.6,.6),greencoat=('wool',.16,1,1.6,.6),redcoat=('wool',.16,1,1.6,.6),stalk=('straw',.1,.8,1,1))
lin=lambda h:[((int(h[i:i+2],16)/255)**2.2) for i in(0,2,4)]
GLASS=dict(emerald=1.58,peridot=1.67,beryl=1.58,amethyst=1.55,crystal=1.55,carnelian=1.54,amber=1.54,chrysolite=1.65,chrysoprase=1.54,chalcedony=1.54)
def shade_of(name,size):
    """A Blender material for one of the kit's materials."""
    k=f'{name}'; m=bpy.data.materials.get(k)
    if m: return m
    m=bpy.data.materials.new(k); m.use_nodes=True; N,L=m.node_tree.nodes,m.node_tree.links; b=N['Principled BSDF']; col,metal,rough,_,_=MATS[name]; base=lin(col) if col!='photo' else MEAN[WEAR[name][0]]
    b.inputs['Base Color'].default_value=(*base,1); b.inputs['Metallic'].default_value=1 if metal>.9 and name not in GLASS else 0; b.inputs['Roughness'].default_value=max(.06,rough)
    if name in('fire','fire2','ember'): b.inputs['Emission Color'].default_value=(1,.36,.06,1) if name!='fire2' else (1,.62,.18,1); b.inputs['Emission Strength'].default_value=9; return m
    if name in GLASS: b.inputs['Transmission Weight'].default_value=.85; b.inputs['IOR'].default_value=GLASS[name]; b.inputs['Roughness'].default_value=.02; b.inputs['Base Color'].default_value=(*[c**.55 for c in base],1)
    if name=='water': b.inputs['Base Color'].default_value=(.02,.10,.13,1); b.inputs['Roughness'].default_value=.08
    if name in('wool','linen','whitelinen','bluecoat','redcoat','greencoat','sail'): b.inputs['Sheen Weight'].default_value=.3
    if name=='skin': b.inputs['Subsurface Weight'].default_value=.12; b.inputs['Subsurface Scale'].default_value=.01
    w=WEAR.get(name)
    if w and name not in GLASS:
        a=N.new('ShaderNodeAttribute'); a.attribute_name='grain'; co=N.new('ShaderNodeTexCoord'); mix=N.new('ShaderNodeMix'); mix.data_type='VECTOR'; L.new(co.outputs['Object'],mix.inputs[4]); L.new(a.outputs['Vector'],mix.inputs[5])
        g=N.new('ShaderNodeVectorMath'); g.operation='LENGTH'; L.new(a.outputs['Vector'],g.inputs[0]); gt=N.new('ShaderNodeMath'); gt.operation='GREATER_THAN'; gt.inputs[1].default_value=1e-6; L.new(g.outputs['Value'],gt.inputs[0]); L.new(gt.outputs[0],mix.inputs[0])
        s=N.new('ShaderNodeVectorMath'); s.operation='SCALE'; s.inputs['Scale'].default_value=1/w[1]; L.new(mix.outputs[1],s.inputs[0])
        t=N.new('ShaderNodeTexImage'); t.image=bpy.data.images.load(os.path.join(TEX,w[0]+'.jpg'),check_existing=True); t.projection='BOX'; t.projection_blend=.25; L.new(s.outputs[0],t.inputs[0])
        d=N.new('ShaderNodeVectorMath'); d.operation='MULTIPLY'; mean=MEAN[w[0]]; d.inputs[1].default_value=[min(6,c/max(.01,q)) for c,q in zip(base,mean)]; L.new(t.outputs[0],d.inputs[0])
        q=N.new('ShaderNodeMix'); q.data_type='VECTOR'; q.inputs[0].default_value=min(1,w[2]); q.inputs[4].default_value=base; L.new(d.outputs[0],q.inputs[5]); L.new(q.outputs[1],b.inputs['Base Color'])
        u=N.new('ShaderNodeBump'); u.inputs['Strength'].default_value=.35*w[3]; u.inputs['Distance'].default_value=.004*w[1]/.3; L.new(t.outputs[0],u.inputs['Height']); L.new(u.outputs[0],b.inputs['Normal'])
    if name in('ashlar','whitestone','brick'):                        # courses of stone
        pass
    return m
def dress():
    for o in bpy.context.scene.objects:
        if o.type=='MESH' and 'mat' in o and not o.get('own'): o.data.materials.clear(); o.data.materials.append(shade_of(o['mat'],1))
def stage(ground,sky,floor=None,far=2.2,rise=.85):
    """A floor that rises into a wall in one curve, in the card's own colour, brighter behind the things."""
    bm=bmesh.new(); P=[(-3,0),(far*.75,0)]+[(far*.75+.6*sin(a),.6-.6*cos(a)) for a in[pi/2*i/12 for i in range(1,13)]]+[(far*.75+.6,4)]; V=[[bm.verts.new((x,y,z-.055)) for y,z in P] for x in(-7,7)]
    for i in range(len(P)-1): bm.faces.new((V[0][i],V[0][i+1],V[1][i+1],V[1][i]))
    o=mesh('stage',bm,'plaster',sharp=0); o['own']=1; m=bpy.data.materials.new('stage'); m.use_nodes=True; N,L=m.node_tree.nodes,m.node_tree.links; b=N['Principled BSDF']; b.inputs['Roughness'].default_value=.75
    co=N.new('ShaderNodeTexCoord'); x=N.new('ShaderNodeSeparateXYZ'); L.new(co.outputs['Object'],x.inputs[0]); r=N.new('ShaderNodeMapRange'); r.inputs[1].default_value=.0; r.inputs[2].default_value=rise; L.new(x.outputs[2],r.inputs[0]); c=N.new('ShaderNodeMix'); c.data_type='RGBA'; c.inputs[6].default_value=(*lin(ground),1); c.inputs[7].default_value=(*lin(sky),1); L.new(r.outputs[0],c.inputs[0]); L.new(c.outputs[2],b.inputs['Base Color']); L.new(c.outputs[2],b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value=.0; o.data.materials.append(m)
    if floor:
        f=box(14,4.2,.04,(0,-.4,-.0399),0,1,floor); return f
def light(v,size,power,col=(1,1,1),at=(0,0,.15)):
    l=bpy.data.lights.new('l','AREA'); l.size=size; l.energy=power; l.color=col; o=bpy.data.objects.new('l',l); o.location=v; o.rotation_euler=(Vector(at)-Vector(v)).to_track_quat('-Z','Y').to_euler(); bpy.context.scene.collection.objects.link(o); return o
def spot(v,power,col=(1,.6,.25),r=.02):
    l=bpy.data.lights.new('p','POINT'); l.energy=power; l.color=col; l.shadow_soft_size=r; o=bpy.data.objects.new('p',l); o.location=v; bpy.context.scene.collection.objects.link(o)
def shoot(name,eye,at,wide=1.9,focus=None,f=2.8,world=(.5,.5,.55),dim=.35,exposure=0.,size=(1120,400)):
    sc=bpy.context.scene; dress(); sc.render.engine='CYCLES'; p=bpy.context.preferences.addons['cycles'].preferences; p.compute_device_type='OPTIX'; p.get_devices()
    for d in p.devices: d.use=d.type!='CPU'
    sc.cycles.device='GPU'; sc.cycles.samples=SAMPLES; sc.cycles.use_denoising=True; sc.cycles.denoiser='OPENIMAGEDENOISE'; sc.render.resolution_x,sc.render.resolution_y=size; sc.view_settings.view_transform='AgX'; sc.view_settings.look='AgX - Medium High Contrast'; sc.view_settings.exposure=exposure; sc.cycles.max_bounces=8
    w=bpy.data.worlds.new('w'); sc.world=w; w.use_nodes=True; b=w.node_tree.nodes['Background']; b.inputs[0].default_value=(*world,1); b.inputs[1].default_value=dim
    c=bpy.data.cameras.new('c'); cam=bpy.data.objects.new('c',c); sc.collection.objects.link(cam); sc.camera=cam; cam.location=eye; cam.rotation_euler=(Vector(at)-Vector(eye)).to_track_quat('-Z','Y').to_euler(); c.lens=36*(Vector(at)-Vector(eye)).length/wide; c.dof.use_dof=True; c.dof.focus_distance=(Vector(focus or at)-Vector(eye)).length; c.dof.aperture_fstop=f; c.clip_start=.01
    sc.render.image_settings.file_format='PNG'; sc.render.filepath=os.path.join(OUT,name+'.png'); bpy.ops.render.render(write_still=True); print('CARD',name)
def place(blend,at,size,yaw=0,by='z',most=300000,skip=('smoke',),steps=None,pick=None,tilt=None):
    """A finished model, size long along the axis named, standing on at."""
    L=bring(blend,Matrix(),most,skip=skip,steps=steps)
    if pick:
        for o in L[:]:
            if o['mat'] not in pick: L.remove(o); bpy.data.objects.remove(o)
    if tilt:
        for o in L: o.data.transform(tilt)
    P=[o.matrix_world@v.co for o in L for v in o.data.vertices]; lo=Vector([min(p[i] for p in P) for i in range(3)]); hi=Vector([max(p[i] for p in P) for i in range(3)]); d=hi-lo; k=size/(max(d) if by=='max' else d['xyz'.index(by)]); mid=Vector(((lo.x+hi.x)/2,(lo.y+hi.y)/2,lo.z))
    M=Matrix.Translation(at)@Matrix.Rotation(radians(yaw),4,'Z')@Matrix.Scale(k,4)@Matrix.Translation(-mid)
    for o in L:
        if 'grain' not in o.data.attributes and WEAR.get(o['mat']): grain(o,lambda c:(c.x,c.y,c.z))
        o.data.transform(M)
    return L
def ball(at,r,mat,seg=24): return lathe([(0,-r)]+[(r*cos(a),r*sin(a)) for a in[-pi/2+pi*i/12 for i in range(1,12)]]+[(0,r)],seg,at,mat,n=0,sharp=0)
# ---------------------------------------------------------------- things that only the cards need
def pomegranate(at,r,turn=0,tilt=.3):
    b=lathe([(0,-r*.94),(r*.55,-r*.82),(r*.93,-r*.35),(r,.05*r),(r*.86,r*.52),(r*.45,r*.86),(r*.24,r*.95),(r*.22,r*1.06),(r*.30,r*1.30)],36,mat='pomegranate',n=5,sharp=0); L=[b]
    for i in range(6): a=2*pi*i/6; d=Vector((cos(a),sin(a),0)); L.append(feather([d*r*.20+Vector((0,0,r*1.02)),d*r*.27+Vector((0,0,r*1.22)),d*r*.42+Vector((0,0,r*1.42))],r*.24,(-sin(a),cos(a),0),4,'pomegranate',.2,.02))
    o=join(L); o.data.transform(Matrix.Translation(Vector(at)+Vector((0,0,r*.92)))@Matrix.Rotation(turn,4,'Z')@Matrix.Rotation(tilt,4,'X')); return o
def grapes(at,l,seed=1,mat='grape',lean=(0,0,0)):
    R=random.Random(seed); b=ball((0,0,0),.0105,mat,14); M=[]
    for i in range(46):
        t=(i+.5)/46; w=.040*(1-t)**.7+.006; a=i*2.399; M.append(Matrix.Translation(Vector(at)+Vector((cos(a)*w*R.uniform(.55,1),-t*l,.012+abs(sin(a))*w*.75))))
    again(b,M); tube(catmull([(at[0],at[1]+.05,at[2]+.03),(at[0],at[1]+.01,at[2]+.045),(at[0],at[1]-.02,at[2]+.03)],6),.0025,6,'bark')
def barley(at,h,bend,turn,L):
    P=catmull([(0,0,0),(bend*.12,0,h*.45),(bend*.5,0,h*.85),(bend,0,h)],8); M=Matrix.Translation(at)@Matrix.Rotation(turn,4,'Z'); q=tube(P,.0011*h/.3,5,'stalk',caps=False); q.data.transform(M); L[0].append(q); d=(P[-1]-P[-4]).normalized(); s=Vector((-d.z,0,d.x)); e=h*.25; 
    for i in range(9):
        for k in(-1,1):
            p=P[-1]+d*(e*i/9*.8); g=[p,p+d*e*.10+s*k*e*.07,p+d*e*.20+s*k*e*.045]; o=tube(g,lambda t:e*.045*(sin(pi*min(1,.12+t*.9))+.05),6,'barley'); L[1].append(o); o2=tube([g[2],g[2]+d*e*.55+s*k*e*.16],lambda t:e*.006*(1.1-t),4,'barley',caps=False); L[1].append(o2)
    for o in L[1][-36:]: o.data.transform(M)
def clayjar(at,h,mat='clay2',turn=0):
    r=h*.32; o=lathe([(0,0),(r*.38,0),(r*.42,.01*h),(r*.62,.10*h),(r*.95,.34*h),(r,.50*h),(r*.90,.66*h),(r*.55,.80*h),(r*.40,.86*h),(r*.38,.92*h),(r*.50,.98*h),(r*.53,h),(r*.46,h),(r*.33,.92*h),(r*.30,.86*h),(0,.80*h)],72,mat=mat,n=4,sharp=0); L=[o]
    for s in(1,-1): L.append(tube(catmull([(s*r*.40,0,.93*h),(s*r*.80,0,.93*h),(s*r*.98,0,.82*h),(s*r*.84,0,.68*h)],8),lambda t:.022*h,10,mat,flat=.7))
    for z in(.60,.63): L.append(lathe([(r*(.965 if z<.62 else .94)+.000,z*h-.004*h),(r*(.985 if z<.62 else .955),z*h),(r*(.955 if z<.62 else .93),z*h+.004*h)],72,mat=mat,n=0,sharp=0))
    o=join(L); o.data.transform(Matrix.Translation(at)@Matrix.Rotation(turn,4,'Z')); return o
def bowl(at,r,mat='clay2'): return lathe([(0,0),(r*.42,0),(r*.44,.05*r),(r*.72,.18*r),(r*.98,.46*r),(r*1.02,.50*r),(r*.96,.50*r),(r*.68,.24*r),(0,.12*r)],72,at,mat,n=4,sharp=0)
def tree(at,h,seed=3,wide=1.,leaves=16):
    """An old olive tree."""
    R=random.Random(seed); T=[]; tips=[]
    def grow(p,d,l,r,k):
        P=[p]; 
        for i in range(4): d=(d+Vector((R.uniform(-.28,.28),R.uniform(-.28,.28),R.uniform(-.05,.22)))).normalized(); P.append(P[-1]+d*l/4)
        T.append(tube(catmull(P,4),lambda t,r=r:r*(1-.42*t),9 if k<3 else 5,'bark',caps=False))
        if k>=4: tips.extend((P[i],d,l) for i in(2,3,4)); return
        for i in range(3 if k<3 else 3): a=R.uniform(0,2*pi); s=R.uniform(.55,1.0); e=(d*R.uniform(.55,.9)+Vector((cos(a)*s,sin(a)*s,R.uniform(-.05,.35)))).normalized(); grow(P[-1] if i else P[3],e,l*R.uniform(.62,.80),r*.55,k+1)
    grow(Vector((0,0,-.02*h)),Vector((.08,0,1)),h*.30,h*.055,0)
    for i in range(6): a=2*pi*i/6+.3; T.append(tube(catmull([(cos(a)*h*.10,sin(a)*h*.10,-.01*h),(cos(a)*h*.05,sin(a)*h*.05,.03*h),(cos(a)*h*.02,sin(a)*h*.02,.12*h)],5),lambda t:h*.018*(1.1-t*.5),7,'bark'))
    tr=join(T); lf=feather([Vector((0,0,0)),Vector((0,.5,.03)),Vector((0,1,0))],.24,(1,0,0),4,'oliveleaf',.2,.01); bm=bmesh.new(); src=lf.data; V=[v.co.copy() for v in src.vertices]; F=[tuple(p.vertices) for p in src.polygons]
    for p,d,l in tips:
        for _ in range(leaves):
            q=p+Vector((R.gauss(0,.35),R.gauss(0,.35),R.gauss(0,.30)))*l*(.55 if leaves<20 else .75); M=Matrix.Translation(q)@Matrix.Rotation(R.uniform(0,6.28),4,'Z')@Matrix.Rotation(R.uniform(-1.1,.9),4,'X')@Matrix.Rotation(R.uniform(-.8,.8),4,'Y')@Matrix.Scale(h*R.uniform(.028,.045),4); W=[bm.verts.new(M@v) for v in V]
            for f in F: bm.faces.new([W[i] for i in f])
    bpy.data.objects.remove(lf); me=bpy.data.meshes.new('leaves'); bm.to_mesh(me); bm.free(); lv=link(bpy.data.objects.new('leaves',me),'oliveleaf')
    for o in(tr,lv): o.data.transform(Matrix.Translation(at)@Matrix.Diagonal((wide,1,1,1)))
def people(L):
    for (x,y),h,turn,coat,belt,head in L:
        for o in folk(coat,belt,26000,head): o.data.transform(Matrix.Translation((x,y,0))@Matrix.Rotation(radians(turn),4,'Z')@Matrix.Scale(h/1.72,4))
def wedges(rows,cols,w,h,seed,mat='cutink',k=1.):
    """Rows of cuneiform signs in the plane x, z: strokes with a head."""
    R=random.Random(seed); bm=bmesh.new(); g=h/rows
    def stroke(x,z,a,l):
        c,s=cos(a),sin(a); q=g*.10*k
        for tri in(((0,q*1.5),(0,-q*1.5),(q*2.2,0)),((q*.8,q*.42),(q*.8,-q*.42),(l,0))): bm.faces.new([bm.verts.new((x+c*u-s*v,0,z+s*u+c*v)) for u,v in tri])
    for r in range(rows):
        x=-w/2; z=h-(r+.5)*g
        while x<w/2-g*.7:
            for _ in range(R.randint(2,4)): stroke(x+R.uniform(0,g*.55),z+R.uniform(-.28,.28)*g,R.choice((0,0,-pi/2,-pi/2,-.8)),g*R.uniform(.40,.62))
            x+=g*R.uniform(.72,1.0)
    return mesh('signs',bm,mat,smooth=False)
S={}
def scene(f): S[f.__name__]=f; return f
@scene
def timeline():
    stage('704511','ffd488',far=1.7); box(5,.95,.16,(0,.10,-.16),.014,3,'stone'); Z=0
    X=(-.84,-.415,0,.40,.82); tube([(-3,-.30,.0015),(0,-.30,.0015),(3,-.30,.0015)],.0045,8,'gold')
    for x in X: lathe([(0,.017),(.018,.013),(.025,.003),(.026,-.002)],32,(x,-.30,Z),'gold',n=0,sharp=0)
    place('noah',(X[0],.03,Z),.52,64,'max'); place('babel',(X[1]-.01,.10,Z),.36,28,'max'); place('temple',(X[2]-.01,.12,Z),.52,38,'max',500000,skip=('smoke',)); place('cross',(X[3],.02,Z),.44,14,'z'); place('boat',(X[4],.02,Z),.52,58,'max')
    light((-1.6,-1.7,1.9),.6,120,(1,.92,.78)); light((2.2,-.8,1.0),1.0,30,(1,.78,.55)); light((0,.9,1.5),.8,34,(1,.82,.55),(0,1.2,.5)); shoot('timeline',(0,-3.5,.98),(0,0,.190),1.95,(0,-.05,.2),6.3,exposure=.35)
@scene
def law():
    """The two tablets of the covenant on the granite of Sinai, with the mountain behind them in the first light (Exodus 19:16-20, 31:18)."""
    from mathutils import noise
    stage('5B2418','ffd9a0',far=3.4,rise=.75); MATS.update(granite=('8a4a34',0,.85,10,.5),granite2=('6e3a2c',0,.85,10,.5)); WEAR.update(granite=('limestone',.5,.9,2.2,1),granite2=('limestone',.8,.9,2.4,1))
    ridge=lambda p: 1-abs(noise.noise(p))*2
    def peaks(y,wide,high,seed,mat,shape):
        def at(u,v):
            x=(u-.5)*wide; k=shape(x); d=(v-.5)*2; q=Vector((x*2.2,d*.8+y,seed)); h=k*max(0,1-abs(d))**.8*high*(.62+.30*ridge(q)+.16*ridge(q*2.3)+.08*ridge(q*5.1)+.04*ridge(q*11.7)); return Vector((x,y+d*.55+.05*noise.noise(q*3),h-.03))
        o=cloth(at,420,90,0,mat); o.data.attributes.remove(o.data.attributes['grain']); return o
    peaks(1.75,6.4,.92,5,'granite2',lambda x:.42+.62*math.exp(-((x-.05)/.62)**2)+.20*math.exp(-((x+1.5)/.5)**2)+.24*math.exp(-((x-1.45)/.45)**2))
    peaks(1.05,5.2,.36,11,'granite',lambda x:.30+.55*math.exp(-((x+1.15)/.42)**2)+.60*math.exp(-((x-1.12)/.40)**2))
    floor=lambda x,y:.030*noise.noise(Vector((x*2.6,y*2.6,2)))+.012*noise.noise(Vector((x*9,y*9,7)))+.006*noise.noise(Vector((x*27,y*27,3)))
    e=cloth(lambda u,v:Vector(((u-.5)*5,-.95+2.2*v,floor((u-.5)*5,-.95+2.2*v))),460,240,0,'granite'); e.data.attributes.remove(e.data.attributes['grain'])
    R=random.Random(4)
    for i in range(130): x,y=R.uniform(-1.5,1.5),R.uniform(-.55,.8); (abs(x)>.40 or y<-.22 or y>.22) and rock((x,y,floor(x,y)-.006),R.uniform(.018,.075)*(1 if y<.1 else 1.9),i,R.choice(('granite','granite2','granite')),.35,.7,2)
    for x,y,r,k in((-.66,.18,.20,3),(.70,.20,.22,8),(-1.02,-.02,.15,5),(1.08,.02,.16,12),(-.44,.34,.13,17),(.46,.36,.14,21)): rock((x,y,.01),r*1.5,k,'granite2' if k%2 else 'granite',.34,.80,4)
    MATS.update(slab=('b9aa95',0,.8,10,.4)); WEAR.update(slab=('stone',.34,.75,1.6,1))
    for o in place('tablets',(0,.0,.004),.47,0,'z',900000):
        if o['mat']=='limestone': o['mat']='slab'; 'grain' in o.data.attributes and o.data.attributes.remove(o.data.attributes['grain'])
    light((-1.7,-1.5,1.25),.35,95,(1,.80,.56),(0,0,.25)); light((1.7,-1.2,1.0),1.0,14,(.72,.74,1)); light((0,2.6,1.9),2.4,330,(1,.74,.42),(0,4.6,.9)); shoot('law',(0,-3.1,.52),(0,0,.262),1.62,(0,-.05,.25),5,exposure=.45)
@scene
def objects():
    stage('3A1B33','8a4a80',far=1.6); box(4,1.6,.05,(0,.1,-.05),.01,2,'cedar')
    cl=cloth(lambda u,v:Vector(((u-.5)*3.6,.62+.045*sin(u*2*pi*17)+.015*sin(u*61),1.05-1.05*v)),340,20,.004,'purple')
    place('ark',(0,.02,0),.62,28,'max',900000); place('lampstand',(-.47,.14,0),.50,14,'z',500000); place('laver',(.50,.18,0),.36,10,'z',300000); place('jars',(1.02,.2,0),.30,20,'z',200000,steps=None); place('altar',(-1.05,.2,0),.44,30,'max',300000)
    for i,(k,x,y,s) in enumerate((('emerald',.30,-.24,.13),('amethyst',.44,-.14,.12),('carnelian',.17,-.27,.11),('lapis',-.30,-.22,.12),('crystal',-.17,-.28,.11),('turquoise',-.44,-.12,.12))): place('gem-'+k,(x,y,0),s,30*i,'max',60000)
    light((-1.4,-1.5,1.7),.6,85,(1,.90,.76)); light((1.7,-.9,.9),.7,22,(1,.7,.5)); light((0,.45,1.6),.7,14,(1,.7,.9),(0,.6,.5)); shoot('objects',(0,-3.0,.85),(0,0,.225),1.85,(0,-.1,.2),4.5,exposure=.45)
@scene
def life():
    stage('82371F','eab183',far=1.6); box(4,1.2,.05,(0,.05,-.05),.008,2,'wood')
    cloth(lambda u,v:Vector(((u-.5)*.95+.05,-.42+.62*v,.010+.004*sin(u*23+v*9)*sin(v*17)+.002*sin(u*60))),160,90,.003,'linen')
    clayjar((-.30,.14,0),.40,'clay2',.4); clayjar((-.60,.22,0),.30,'pottery',1.1); clayjar((.86,.20,0),.36,'clay2',.2); clayjar((-1.0,.18,0),.38,'clay2',.9)
    for o in place('table',(.0,.02,.015),.36,8,'max',400000,pick=('flour',)): pass
    bowl((.36,.03,.016),.125,'pottery'); 
    for i,(x,y,z) in enumerate(((.31,.02,.045),(.41,.05,.045),(.36,-.03,.05),(.365,.05,.095))): pomegranate((x,y,z-.008),.043,i*1.7,.35 if i%2 else -.3)
    pomegranate((.21,-.20,.016),.043,2.2,1.1); grapes((-.10,-.14,.022),.13,2); grapes((.62,.02,.004),.14,5)
    place('oillamp',(.09,-.24,.016),.14,-34,'max',200000); spot((.05,-.29,.09),1.0)
    light((-1.5,-1.3,1.5),.6,56,(1,.92,.80)); light((1.6,-.6,.8),.7,16,(1,.80,.62)); shoot('life',(0,-2.5,.78),(.0,0,.170),1.42,(.02,-.12,.1),3.5,exposure=.4)
# The plates of the family card: middle (x, z) in metres, width, height, colour. The app writes the names on them, in the reader's language (ui/theme/Pictures.kt).
PLATES=dict(adam=(-.215,.655,.36,.145,'pl_blue'),eve=(.215,.655,.36,.145,'pl_red'),cain=(-.43,.385,.36,.145,'pl_olive'),abel=(0,.385,.36,.145,'pl_clay'),seth=(.43,.385,.36,.145,'pl_gold'),enoch=(-.43,.115,.36,.145,'pl_olive'),enosh=(.43,.115,.36,.145,'pl_gold'))
MATS.update(pl_blue=('2f5f8c',0,.38,0,1),pl_red=('a33a2b',0,.38,0,1),pl_olive=('5b6b2b',0,.38,0,1),pl_clay=('8a4a24',0,.38,0,1),pl_gold=('8a6412',0,.38,0,1))
@scene
def family():
    """A family tree as one draws it: Adam and Eve, their sons Cain, Abel and Seth, and a son of Cain and of Seth (Genesis 4:1-2, 17, 25-26)."""
    stage('38521F','e6efc0',far=1.5,rise=.6); box(4,1.4,.05,(0,.1,-.05),.01,2,'wood')
    def rod(*P): tube([Vector((x,.0,z)) for x,z in P],.0105,14,'gold')
    def knot(x,z): ball((x,0,z),.022,'gold',28)
    rod((-.215,.655),(.215,.655)); knot(0,.655); rod((0,.655),(0,.52)); rod((-.43,.52),(.43,.52)); knot(0,.52)
    for x in(-.43,0,.43): rod((x,.52),(x,.385)); knot(x,.52)
    for x in(-.43,.43): rod((x,.385),(x,.115)); rod((x,.115),(x,.0)); lathe([(0,0),(.075,0),(.078,.008),(.05,.016),(.014,.024),(0,.024)],48,(x,0,0),'gold',n=2)
    rod((0,.385),(0,0)); lathe([(0,0),(.075,0),(.078,.008),(.05,.016),(.014,.024),(0,.024)],48,(0,0,0),'gold',n=2)
    for k,(x,z,w,h,m) in PLATES.items():
        o=box(w,.050,h,(x,0,z-h/2),.022,5,m); o['own']=0; box(w+.020,.034,h+.020,(x,.010,z-h/2-.010),.028,5,'gold')
    for x,z,s_ in((-.86,.0,.40),(.88,.0,.34)): clayjar((x,.22,z),s_,'clay2',.5)
    light((-1.5,-2.0,1.8),.7,95,(1,.95,.84),(0,0,.35)); light((1.8,-1.2,.9),.9,20,(.92,1,.88)); shoot('family',(0,-4.2,.62),(0,0,.385),2.22,(0,-.02,.4),8,exposure=.35)
@scene
def finds():
    stage('4B2E1B','e0c298',far=1.7); R=random.Random(6); from mathutils import noise
    hill=lambda x,y:.045*noise.noise(Vector((x*2.1,y*2.4,3)))+.016*noise.noise(Vector((x*9,y*9,1)))+.006*noise.noise(Vector((x*31,y*31,1)))+.10*math.exp(-((x+.50)**2+(y-.30)**2)/.10)+.05*math.exp(-((x-.50)**2+(y-.35)**2)/.12)
    e=cloth(lambda u,v:Vector(((u-.5)*4.6,-.75+1.9*v,hill((u-.5)*4.6,-.75+1.9*v))),520,220,0,'earth'); e.data.attributes.remove(e.data.attributes['grain'])
    for i in range(60): x,y=R.uniform(-1.5,1.5),R.uniform(-.55,.7); rock((x,y,hill(x,y)-.004),R.uniform(.008,.028),i,R.choice(('stone','pebble','pebble')),.25,.7,2)
    j=clayjar((0,0,0),.46,'pottery'); j.data.transform(Matrix.Translation((-.60,.20,.12))@Matrix.Rotation(radians(-20),4,'Z')@Matrix.Rotation(radians(62),4,'Y')@Matrix.Translation((0,0,-.16)))
    place('scroll',(.0,.0,hill(0,0)+.004),.44,4,'max',500000); place('oillamp',(-.36,-.26,hill(-.36,-.26)+.002),.17,30,'max',150000,skip=('smoke','fire','fire2','oil')); place('coins',(.40,-.22,hill(.40,-.22)+.004),.22,20,'max',200000)
    M=Matrix.Translation((.47,.16,hill(.47,.16)-.045))@Matrix.Rotation(radians(-14),4,'Z')@Matrix.Rotation(radians(-12),4,'X'); s=box(.42,.08,.34,(0,0,0),.010,3,'stone'); rough(s,.002,.05,3); s.data.attributes.remove(s.data.attributes['grain']); s.data.transform(M)
    for i,l in enumerate(('ΜΗΘΕΝΑΑΛΛΟΓΕΝΗ','ΕΙΣΠΟΡΕΥΕΣΘΑΙΕΝ','ΤΟΣΤΟΥΠΕΡΙΤΟΙΕ','ΡΟΝΤΡΥΦΑΚΤΟΥΚΑΙ','ΠΕΡΙΒΟΛΟΥΟΣΔΑΝ')): print_(l,.032,M@Matrix.Translation((0,-.0425,.290-.048*i))@Matrix.Rotation(pi/2,4,'X'),'redpaint',res=1)
    clayjar((1.02,.24,-.05),.34,'clay2',.5); clayjar((-1.10,.30,-.03),.32,'clay2',.5)
    # the brush of the digger
    B_=Matrix.Translation((-.10,-.345,hill(-.1,-.345)+.018))@Matrix.Rotation(radians(12),4,'Z'); o=lathe([(0,-.12),(.008,-.118),(.011,-.08),(.008,-.02),(.012,.02),(.013,.035),(0,.035)],20,mat='wood',n=4); o.data.transform(B_@Matrix.Rotation(pi/2,4,'Y')); o=box(.022,.050,.018,(0,0,-.009),.003,2,'iron'); o.data.transform(B_@Matrix.Translation((.045,0,0)))
    q=tube([(0,0,0),(.024,0,0),(.048,.001,-.002)],.0011,4,'straw',caps=False); again(q,[B_@Matrix.Translation((.054,R.uniform(-.023,.023),R.uniform(-.007,.007)))@Matrix.Rotation(R.uniform(-.10,.10),4,'Z') for _ in range(260)])
    light((-1.6,-1.2,1.4),.4,62,(1,.90,.74)); light((1.6,-.9,.9),.8,16,(.95,.88,1)); shoot('finds',(0,-2.6,.98),(0,0,.155),1.78,(0,-.10,.08),4,exposure=.45)
@scene
def evidence():
    stage('263746','9db4c4',far=1.7); box(4,1.3,.05,(0,.1,-.05),.008,2,'cedar')
    L=[]; r,h=.090,.36; p=lathe([(0,0),(r*.92,0),(r,.012),(r,h-.012),(r*.92,h),(0,h)],6,mat='clay2',n=0,sharp=20); L.append(p)            # a prism of clay with six written sides, like Sennacherib's
    for i in range(6): w=wedges(26,9,r*.94,h-.05,i,'cutink',.85); w.data.transform(Matrix.Rotation(pi/3*i+pi/6,4,'Z')@Matrix.Rotation(pi/2,4,'Z')@Matrix.Translation((0,-r*cos(pi/6)-.0006,.025))); L.append(w)
    for o in L: o.data.transform(Matrix.Translation((-.02,.17,.0))@Matrix.Rotation(radians(16),4,'Z'))
    bm=bmesh.new(); P=[(-.15,0),(.15,0),(.15,.31)]+[(.15*cos(a),.31+.12*sin(a)) for a in[pi*i/18 for i in range(1,18)]]+[(-.15,.31)]; F=[bm.verts.new((x,-.045,z)) for x,z in P]; Bk=[bm.verts.new((x,.045,z)) for x,z in P]; n=len(P); bm.faces.new(F); bm.faces.new(Bk[::-1])
    for i in range(n): bm.faces.new((F[i],Bk[i],Bk[(i+1)%n],F[(i+1)%n]))
    st=mesh('stele',bm,'darkstone',smooth=False); apply(st,'BEVEL',width=.006,segments=2,limit_method='ANGLE'); T=Matrix.Translation((.38,.22,0))@Matrix.Rotation(radians(-16),4,'Z'); q=[write('אנכ·משע·בנ·כמש',.020,lambda x,y,i=i:Vector((x,-.0456,.335-.030*i+y)),.25,'chalk',.13) for i in range(10)]; q=join(q)       # a stele with Old Hebrew letters, like that of King Mesha
    for o in(st,q): o.data.transform(T)
    tb=box(.20,.05,.155,(0,0,0),.016,4,'clay2'); w=wedges(10,8,.17,.135,40,'cutink',.8); w.data.transform(Matrix.Translation((0,-.0258,.010)))
    for o in(tb,w): o.data.transform(Matrix.Translation((-.37,-.02,.012))@Matrix.Rotation(radians(18),4,'Z')@Matrix.Rotation(radians(-28),4,'X'))
    place('scroll',(-.02,-.17,.004),.40,-3,'max',500000,skip=('clay','lampclay','clay2','pottery','linen','smoke','rope')); place('oillamp',(-.60,-.08,0),.16,-30,'max',150000); spot((-.665,-.10,.09),.8); place('coins',(.60,-.12,.0),.16,10,'max',150000); clayjar((-.92,.2,0),.36,'clay2',.2); clayjar((.95,.22,0),.33,'pottery',.8)
    light((-1.5,-1.3,1.5),.5,62,(1,.93,.82)); light((1.6,-.7,.9),.7,22,(.75,.88,1)); shoot('evidence',(0,-2.7,.86),(0,0,.195),1.86,(0,-.02,.15),4.5,exposure=.45)
LON,LAT=(24,48),(27,40); KX=cos(radians(33.5)); U=.10                                     # a tenth of a metre for each degree
at_=lambda lon,lat,z=0:Vector(((lon-36)*KX*U,(lat-32.6)*U,z))
@scene
def maps():
    import numpy as np
    stage('125063','a9d3d6',far=1.9); H=np.fromfile(os.path.join(TEX,'land.f32'),np.float32).reshape(390,720); ny,nx=H.shape; Z=np.where(H>-450,H,0); up=lambda h:.0045+(max(0,h)/3000)**.8*.105 if h>0 else(-.004 if h>-20 else .002)
    hgt=lambda lon,lat:float(Z[min(ny-1,max(0,round((40-lat)*30))),min(nx-1,max(0,round((lon-24)*30)))])
    sea=np.zeros((ny,nx),bool); todo=[(round((40-la)*30),round((lo-24)*30)) for lo,la in((30,34),(25.5,38),(36.2,27.3),(34.6,28.2),(32.75,29.4),(47.8,40) if 0 else (28.6,40-1/30))]          # only what the open sea reaches is water, not the hollows below its level
    todo=[q for q in todo if q[0]<ny and q[1]<nx and Z[q]<=0]
    while todo:
        i,j=todo.pop()
        if 0<=i<ny and 0<=j<nx and not sea[i,j] and Z[i,j]<=0: sea[i,j]=1; todo+=[(i+1,j),(i-1,j),(i,j+1),(i,j-1)]
    V=[]; F=[]; C_=[]
    for i in range(ny):
        for j in range(nx):
            h=Z[i,j]; lon,lat=24+j/30,40-i/30; land=not sea[i,j]; p=at_(lon,lat); z=up(max(1,h)) if land else -.006; V.append((p.x,p.y,z))
            dry=min(1,max(0,(33.6-lat)/2.2+(.55 if lon>37 else 0)*max(0,(36.2-lat)/3))); t=min(1,max(0,h)/2300); low=(.13*(1-dry)+.52*dry,.20*(1-dry)+.36*dry,.055*(1-dry)+.17*dry); hi=(.36,.25,.14); c=[a+(b-a)*t**.7 for a,b in zip(low,hi)]; sn=max(0,min(1,(h-2500)/900)) if lat>33 else 0; c=[a+(.85-a)*sn for a in c]; C_.append((*c,1))
    for i in range(ny-1):
        for j in range(nx-1): a=i*nx+j; F.append((a,a+nx,a+nx+1,a+1))
    me=bpy.data.meshes.new('land'); me.from_pydata(V,[],F); at=me.color_attributes.new('c','FLOAT_COLOR','POINT'); at.data.foreach_set('color',np.array(C_,np.float32).ravel()); me.shade_smooth(); o=link(bpy.data.objects.new('land',me),'earth'); o['own']=1; m=bpy.data.materials.new('land'); m.use_nodes=True; n=m.node_tree.nodes.new('ShaderNodeAttribute'); n.attribute_name='c'; m.node_tree.links.new(n.outputs[0],m.node_tree.nodes['Principled BSDF'].inputs['Base Color']); m.node_tree.nodes['Principled BSDF'].inputs['Roughness'].default_value=.85; o.data.materials.append(m)
    a,b=at_(24,27),at_(48,40); w=box(b.x-a.x,b.y-a.y,.045,((a.x+b.x)/2,(a.y+b.y)/2,-.045),0,1,'water')
    w['own']=1; m=bpy.data.materials.new('sea'); m.use_nodes=True; q=m.node_tree.nodes['Principled BSDF']; q.inputs['Base Color'].default_value=(.012,.13,.19,1); q.inputs['Roughness'].default_value=.16; nz=m.node_tree.nodes.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value=60; bu=m.node_tree.nodes.new('ShaderNodeBump'); bu.inputs['Strength'].default_value=.12; bu.inputs['Distance'].default_value=.004; m.node_tree.links.new(nz.outputs[0],bu.inputs['Height']); m.node_tree.links.new(bu.outputs[0],q.inputs['Normal']); w.data.materials.append(m)
    for x0,x1,y0,y1 in((a.x-.05,b.x+.05,a.y-.05,a.y),(a.x-.05,b.x+.05,b.y,b.y+.05),(a.x-.05,a.x,a.y,b.y),(b.x,b.x+.05,a.y,b.y)): box(x1-x0,y1-y0,.075,((x0+x1)/2,(y0+y1)/2,-.05),.006,2,'cedar')
    # the way of Abraham: Ur, Babylon, Mari, Haran, Damascus, Shechem, Hebron, Beersheba, Egypt
    W=[(46.1,30.96),(44.42,32.54),(40.9,34.55),(39.03,36.86),(36.75,35.6),(36.3,33.5),(35.28,32.21),(35.10,31.53),(34.79,31.25),(33.2,30.9),(31.3,30.1)]; P=[]
    for k in range(len(W)-1):
        n=max(6,int(math.dist(W[k],W[k+1])*9))
        for i in range(n): t=i/n; lo,la=W[k][0]+(W[k+1][0]-W[k][0])*t,W[k][1]+(W[k+1][1]-W[k][1])*t; P.append(at_(lo,la,up(max(1,max(hgt(lo+d,la+e) for d in(-.1,0,.1) for e in(-.1,0,.1))))+.009))
    P=[sum((P[max(0,min(len(P)-1,i+d))] for d in range(-3,4)),Vector())/7 for i in range(len(P))]; tube(P,.0062,10,'route')
    for k,(lo,la) in enumerate(W):
        if k in(2,4,7,9): continue
        p=at_(lo,la,up(max(1,hgt(lo,la)))); big=1.25 if k in(0,3,6) else 1.; tube([p,p+Vector((0,0,.055*big))],.0028,8,'pin'); ball(p+Vector((0,0,.066*big)),.0155*big,'route' if k%5==0 else 'pin',28)
    place('boat',at_(31.2,33.55,-.002),.17,62,'max',400000,skip=('stone','timber2')); 
    light((-1.7,-1.0,1.35),.35,64,(1,.92,.78)); light((1.6,-1.2,1.0),.8,14,(.8,.92,1)); shoot('maps',(-.05,-1.95,1.28),(-.05,-.06,.0),1.56,(0,-.1,.0),5.6,exposure=.45)
def sheaf(at,h,n=70,seed=1,lean=0.,mat=None):
    """A sheaf of barley, tied with straw."""
    R=random.Random(seed); L=([],[])
    for i in range(n): a=R.uniform(0,2*pi); r=(R.random()**.5); barley((at[0]+cos(a)*r*h*.13,at[1]+sin(a)*r*h*.11,at[2]),h*R.uniform(.88,1.05),h*(.05+.26*r),a+R.uniform(-.3,.3),L)
    A_,B_=join(L[0]),join(L[1])
    def tie(c):
        t=(c.z-at[2])/h; k=1-.62*math.exp(-((t-.42)/.20)**2); c.x=at[0]+(c.x-at[0])*k+lean*(c.z-at[2]); c.y=at[1]+(c.y-at[1])*k
    for o in(A_,B_):
        for v in o.data.vertices: tie(v.co)
    for k in range(3): tube([(at[0]+lean*h*.42+cos(q)*h*.062,at[1]+sin(q)*h*.056,at[2]+h*(.405+.016*k)+.004*sin(q*2+k)) for q in[2*pi*i/40 for i in range(40)]],h*.0085,6,'straw',closed=True)
def fig(at,r,turn=0,tilt=.6):
    o=lathe([(0,-r),(r*.62,-r*.80),(r*.98,-r*.25),(r*.90,r*.25),(r*.50,r*.72),(r*.22,r*1.02),(r*.13,r*1.28),(0,r*1.32)],32,mat='grape',n=5,sharp=0); o.data.transform(Matrix.Translation(Vector(at)+Vector((0,0,r*.9)))@Matrix.Rotation(turn,4,'Z')@Matrix.Rotation(tilt,4,'X'))
def loaves(at,k=1.,seed=1,flat=False):
    R=random.Random(seed)
    for i in range(5 if flat else 3): o=lathe([(0,0),(.075,0),(.086,.006),(.084,.014),(.06,.020 if flat else .036),(0,.021 if flat else .042)],48,mat='flour',n=3,sharp=0); rough(o,.003,.03,seed+i); o.data.transform(Matrix.Translation((at[0]+R.uniform(-.008,.008),at[1]+R.uniform(-.008,.008),at[2]+i*(.019 if flat else .036)*k))@Matrix.Rotation(R.uniform(0,6),4,'Z')@Matrix.Scale(k,4))
def leaf_(q,e,d,size,mat):
    bm=bmesh.new(); s=e.cross(Vector((0,-1,0)) if abs(e.y)<.8 else Vector((0,0,1))).normalized(); u=s.cross(e).normalized(); M=[]; L_=[]; R_=[]; n=9
    for i in range(n+1): t=i/n; w=size*.17*sin(pi*t**.8)**.85 if 0<t<1 else 0; c=q+e*size*t-u*size*.06*sin(pi*t); M.append(bm.verts.new(c)); L_.append(bm.verts.new(c+s*w+u*w*.35)); R_.append(bm.verts.new(c-s*w+u*w*.35))
    for i in range(n): bm.faces.new((M[i],M[i+1],L_[i+1],L_[i])); bm.faces.new((R_[i],R_[i+1],M[i+1],M[i]))
    bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=1e-6); return mesh('leaf',bm,mat,sharp=0)
def blossom(at,size,k):
    R=random.Random(k); L=[]; T=Matrix.Translation(at)@Matrix.Rotation(R.uniform(-.5,.5),4,'Z')@Matrix.Rotation(pi/2+R.uniform(-.5,.4),4,'X')@Matrix.Rotation(R.uniform(0,6),4,'Z')
    for i in range(5):
        a=2*pi*i/5; o=lathe([(0,0),(.55,.10),(.92,.26),(1.0,.40)],14,mat='petal',n=2,sharp=0); o.data.transform(T@Matrix.Rotation(a,4,'Z')@Matrix.Translation((size*.30,0,0))@Matrix.Diagonal((size*.30,size*.25,size*.22,1))); L.append(o)
    o=lathe([(0,.12),(.12,.10),(.14,0)],10,mat='barley',n=0); o.data.transform(T@Matrix.Scale(size,4)); 
    return join(L)
def sprig(P,n,size,seed=1,mat='oliveleaf',stem='bark',r=.004,fruit=None):
    R=random.Random(seed); P=catmull(P,10); tube(P,lambda t:r*(1-.6*t),7,stem); L=[]
    for i in range(n):
        q=P[int((i+.5)/n*(len(P)-2))]; d=(P[min(len(P)-1,int((i+.5)/n*(len(P)-2))+1)]-q).normalized(); s=Vector((-d.z,0,d.x))*(1 if i%2 else -1); e=(d*.7+s+Vector((0,R.uniform(-.6,.3),0))).normalized(); L.append(blossom(q+e*size*.45,size*.62,i) if mat=='petal' else leaf_(q,e,d,size,mat))
        if fruit and i%3==0 and mat!='petal': ball(q-s*size*.30+Vector((0,-size*.1,-size*.1)),size*.15,fruit,14)
    join(L)
FLAT=Matrix.Rotation(-pi/2,4,'X')
def still(ground,sky,floor,cloth_=None):
    stage(ground,sky,far=1.6,rise=.62); box(4,1.2,.05,(0,.05,-.05),.008,2,floor)
    if cloth_: cloth(lambda u,v:Vector(((u-.5)*1.1,-.42+.62*v,.010+.004*sin(u*23+v*9)*sin(v*17)+.002*sin(u*60))),160,90,.003,cloth_)
@scene
def calendar():
    still('242C5C','5b6cb4','cedar'); 
    for i in range(7):                                                                         # the moon of a Hebrew month, waxing and waning
        x=(i-3)*.200; r=.045+.018*(1-abs(i-3)/3); o=ball((x,.55,.355-.045*(abs(i-3)/3)**2),r,'pearl',64); o['own']=1; m=bpy.data.materials.new('moon'); m.use_nodes=True; N,L=m.node_tree.nodes,m.node_tree.links; b=N['Principled BSDF']; b.inputs['Base Color'].default_value=(.03,.035,.07,1); g=N.new('ShaderNodeNewGeometry'); dt=N.new('ShaderNodeVectorMath'); dt.operation='DOT_PRODUCT'; a=pi*(i+.55)/6.1 if i<3 else pi if i==3 else pi*(i+.45-.0)/6.1; a=pi*(i+1)/4 if i<=3 else pi*(i+1)/4; dt.inputs[1].default_value=(sin(a),cos(a),0); L.new(g.outputs['Normal'],dt.inputs[0]); rp=N.new('ShaderNodeMapRange'); rp.inputs[1].default_value=-.03; rp.inputs[2].default_value=.12; L.new(dt.outputs['Value'],rp.inputs[0]); nz=N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value=26; nz.inputs['Detail'].default_value=6; mr=N.new('ShaderNodeMapRange'); mr.inputs[1].default_value=.35; mr.inputs[2].default_value=.62; mr.inputs[3].default_value=.30; mr.inputs[4].default_value=.80; L.new(nz.outputs[0],mr.inputs[0]); mu=N.new('ShaderNodeMath'); mu.operation='MULTIPLY'; L.new(mr.outputs[0],mu.inputs[0]); L.new(rp.outputs[0],mu.inputs[1]); b.inputs['Emission Color'].default_value=(1,.90,.66,1); L.new(mu.outputs[0],b.inputs['Emission Strength']); o.data.materials.append(m)
    place('shofar',(.02,-.05,0),.42,70,'max',300000,tilt=FLAT); sheaf((-.44,.14,0),.235,46,3); clayjar((.47,.16,0),.215,'clay2',.4); pomegranate((.33,-.10,0),.045,1,.4); pomegranate((.42,-.05,0),.042,2.2,-.4); loaves((-.30,-.14,0),.8,2,True)
    light((-1.4,-1.4,1.5),.6,42,(1,.90,.76)); light((1.6,-.7,1.0),.7,14,(.6,.7,1)); shoot('calendar',(0,-2.6,.60),(0,0,.195),1.42,(0,-.05,.1),4,exposure=.4)
@scene
def spring():
    still('5d6a24','cfe0a0','wood','linen'); sheaf((-.27,.12,0),.335,54,4); sheaf((-.60,.20,0),.30,44,9); loaves((.10,-.06,.016),1.15,3,True); bowl((.36,.06,.0),.11,'pottery')
    for i in range(420): R=random.Random(i); a=R.uniform(0,6.28); q=R.random()**.5*.086; ball((.36+cos(a)*q,.06+sin(a)*q,.040+.034*(1-(q/.09)**2)+R.uniform(0,.005)),.0058,'barley',7)
    sprig([(-.10,-.24,.02),(.04,-.27,.025),(.22,-.25,.03),(.38,-.29,.03)],20,.075,2,'leafgreen','bark',.004); clayjar((.68,.18,0),.32,'clay2',.4)
    light((-1.5,-1.3,1.5),.6,70,(1,.95,.84)); light((1.6,-.6,.8),.7,16,(.9,1,.8)); shoot('spring',(0,-2.5,.78),(0,0,.205),1.55,(0,-.1,.1),4,exposure=.4)
@scene
def summer():
    still('7a4a10','ffdf98','wood','linen'); bowl((-.16,.05,.012),.125,'pottery'); [grapes((-.16+x,.03+y,.070+z),.10,i,'grape' if i!=1 else 'olive_') for i,(x,y,z) in enumerate(((-.05,-.03,0),(.06,-.05,.006),(.0,.05,.03)))]
    for i,(x,y) in enumerate(((.12,-.14),(.20,-.10),(.17,-.20),(.26,-.17))): fig((x,y,.014),.030,i*1.9,.7+.3*(i%2))
    loaves((.34,.06,.012),1.15,5); clayjar((-.46,.18,0),.38,'clay2',.3); sheaf((.60,.20,0),.33,46,5); clayjar((-.82,.22,0),.30,'pottery',.9); grapes((-.34,-.20,.02),.13,7)
    light((-1.5,-1.3,1.5),.6,62,(1,.92,.76)); light((1.6,-.6,.8),.7,18,(1,.85,.6)); shoot('summer',(0,-2.5,.78),(0,0,.19),1.5,(0,-.1,.1),4,exposure=.4)
@scene
def autumn():
    still('6e2f14','f3bd84','wood','linen'); place('shofar',(-.02,-.05,.014),.44,70,'max',300000,tilt=FLAT)
    for i,(x,y) in enumerate(((.27,-.02),(.36,.03),(.33,-.12))): pomegranate((x,y,.014),.048,i*2,.4-.5*(i%2))
    bowl((-.42,.10,0),.12,'pottery'); [ball((-.42+cos(i*2.4)*.075*(i/60)**.5,.10+sin(i*2.4)*.075*(i/60)**.5,.052+.022*(1-i/60)),.0115,'olive_',14) for i in range(60)]
    sprig([(-.62,-.10,.01),(-.52,-.16,.02),(-.40,-.19,.02),(-.26,-.24,.02)],18,.085,4,'oliveleaf','bark',.004,'olive_'); clayjar((.60,.18,0),.38,'clay2',.4); clayjar((-.78,.22,0),.36,'clay2',.7)
    for s,x0 in((1,-1.02),(-1,1.02)): sprig([(x0,.36,.0),(x0+s*.05,.35,.26),(x0+s*.16,.34,.36),(x0+s*.40,.33,.40)],20,.15,6,'leafgreen','bark',.010)
    light((-1.5,-1.3,1.5),.6,60,(1,.90,.74)); light((1.6,-.6,.8),.7,16,(1,.78,.6)); shoot('autumn',(0,-2.5,.78),(0,0,.19),1.5,(0,-.1,.1),4,exposure=.4)
@scene
def winter():
    still('23405a','86aac6','cedar','wool')
    for i in range(5): x=(i-2)*.17-.03; place('oillamp',(x,-.10+.02*(i%2),.016),.135,-20+i*8,'max',90000,pick=('lampclay','clay','clay2','oil','fire','fire2','pottery','cord','linen')); spot((x-.035,-.135,.075),.45)
    sprig([(-.50,.10,.0),(-.44,.08,.16),(-.30,.06,.28),(-.08,.05,.34)],17,.075,3,'petal','bark',.008); sprig([(-.44,.08,.16),(-.34,.05,.19),(-.18,.04,.20)],11,.065,5,'petal','bark',.005); clayjar((.46,.16,0),.36,'clay2',.4); bowl((.74,.08,0),.11,'pottery'); [ball((.74+cos(i*2.4)*.07*(i/50)**.5,.08+sin(i*2.4)*.07*(i/50)**.5,.048+.022*(1-i/50)),.0115,'olive_',14) for i in range(50)]; clayjar((-.80,.2,0),.32,'pottery',.8)
    light((-1.5,-1.3,1.5),.6,36,(.85,.92,1)); light((1.6,-.6,.8),.7,10,(.7,.85,1)); shoot('winter',(0,-2.5,.78),(0,0,.19),1.5,(0,-.1,.1),4,exposure=.4)
if __name__=='__main__':
    for n in NAMES: new(); S[n]()
