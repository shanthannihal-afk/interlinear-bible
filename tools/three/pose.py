# A robed figure: a CC0 MakeHuman body made by the MPFB add-on, posed for cloth.py to dress (1.6 m, z up, facing -y).
# FIGURE=cherub (arms spread over the mercy seat) or person (standing at ease, to compare sizes with).
import bpy,bmesh,sys,time,math,os,json,functools
print=functools.partial(print,flush=True)
from mathutils import Vector,Matrix,Euler
OUT=os.environ['THREE_BUILD']; FIG=os.environ.get('FIGURE','cherub'); EASE=FIG=='person'
bpy.ops.wm.read_factory_settings(use_empty=True); sc=bpy.context.scene
import addon_utils; addon_utils.enable('bl_ext.user_default.mpfb')
from bl_ext.user_default.mpfb.services.humanservice import HumanService as HS
from bl_ext.user_default.mpfb.services.targetservice import TargetService as TS
m=TS.get_default_macro_info_dict(); m.update(gender=.62,age=.42,muscle=.5,weight=.42,proportions=.85,height=.5)
h=HS.create_human(macro_detail_dict=m,scale=.1,feet_on_ground=True); rig=HS.add_builtin_rig(h,'default')
DATA=os.path.expandvars(r'%APPDATA%\Blender Foundation\Blender\5.2\extensions\.user\user_default\mpfb\data')
hair=HS.add_mhclo_asset(DATA+r'\hair\long01\long01.mhclo',h,asset_type='Hair',subdiv_levels=0,material_type='NONE') if '--hair' in sys.argv else None
bpy.context.view_layer.objects.active=rig; bpy.ops.object.mode_set(mode='POSE')
def turn(bone,axis,deg):   # turns a bone about an axis of the world, through its head
    b=rig.pose.bones[bone]; bpy.context.view_layer.update(); M=rig.matrix_world@b.matrix; p=M.to_translation()
    R=Matrix.Translation(p)@Matrix.Rotation(math.radians(deg),4,axis)@Matrix.Translation(-p); b.matrix=rig.matrix_world.inverted()@(R@M); bpy.context.view_layer.update()
def aim(bone,to):          # points a bone in a direction of the world
    b=rig.pose.bones[bone]; bpy.context.view_layer.update(); a=(rig.matrix_world@b.tail-rig.matrix_world@b.head).normalized(); q=a.rotation_difference(Vector(to).normalized()); ax,an=q.to_axis_angle(); turn(bone,ax,math.degrees(an))
for s,S in((1,'L'),(-1,'R')):
    # legs nearly together, arms held out a little, open hands towards the mercy seat
    aim('upperleg01.'+S,(s*.02,-.02,-1)); aim('upperleg02.'+S,(s*.01,-.01,-1)); aim('lowerleg01.'+S,(s*.01,.03,-1)); aim('lowerleg02.'+S,(s*.01,.03,-1))
    if EASE: aim('upperarm01.'+S,(s*.36,.02,-1)); aim('upperarm02.'+S,(s*.34,.02,-1)); aim('lowerarm01.'+S,(s*.20,-.24,-1)); aim('lowerarm02.'+S,(s*.18,-.26,-1)); aim('wrist.'+S,(s*.10,-.22,-1)); continue
    aim('upperarm01.'+S,(s*.30,-.20,-1)); aim('upperarm02.'+S,(s*.27,-.24,-1)); aim('lowerarm01.'+S,(-s*.02,-.92,-.42)); aim('lowerarm02.'+S,(-s*.04,-.92,-.42)); aim('wrist.'+S,(-s*.02,-.94,-.30))
for b,d in() if EASE else (('neck01',7),('neck02',7),('head',12),('spine01',3),('spine02',3)): turn(b,'X',d)
bpy.ops.object.mode_set(mode='OBJECT')
dg=bpy.context.evaluated_depsgraph_get()
def bake(o,name,keep=None):
    for q in o.modifiers:
        if q.type=='MASK': q.show_viewport=False
    dg.update(); me=bpy.data.meshes.new_from_object(o.evaluated_get(dg)); me.transform(o.matrix_world); n=bpy.data.objects.new(name,me); sc.collection.objects.link(n)
    if keep:
        ids={o.vertex_groups[g].index for g in keep}; bm=bmesh.new(); bm.from_mesh(me); L=bm.verts.layers.deform.active; bmesh.ops.delete(bm,geom=[v for v in bm.verts if not ids&set(v[L].keys())],context='VERTS'); bm.to_mesh(me); bm.free()
    for p in me.polygons: p.use_smooth=True
    return n
body=bake(h,'body',['body']); tights=bake(h,'tights',['helper-tights']); eyes=bake(h,'eyes',['helper-l-eye','helper-r-eye'])
if hair: hm=bake(hair,'hair')
J={b.name:rig.matrix_world@b.head for b in rig.pose.bones}; T={b.name:rig.matrix_world@b.tail for b in rig.pose.bones}
print('JOINTS',{k:tuple(round(x,3) for x in J[k]) for k in('pelvis.L','spine03','neck01','head','upperarm01.L','lowerarm01.L','wrist.L','finger3-1.L','foot.L')},'top',max(v.co.z for v in body.data.vertices))
json.dump({k:tuple(v) for k,v in J.items()},open(OUT+f'/joints-{FIG}.json','w'))
for o in list(sc.objects):
    if o not in(body,tights,eyes) and not(hair and o==hm): bpy.data.objects.remove(o)
bpy.ops.wm.save_as_mainfile(filepath=OUT+f'/posed-{FIG}.blend')
