# a quick grey or gold picture of a .blend: look.py -- file.blend out.png yaw pitch size [names to aim at]
import bpy,math,sys,os
from mathutils import Vector
a=sys.argv[sys.argv.index('--')+1:]; bpy.ops.wm.open_mainfile(filepath=os.path.abspath(a[0])); sc=bpy.context.scene
yaws=[float(x) for x in a[2].split(',')]; q=math.radians(float(a[3])); size=int(a[4]); zoom=float(a[5]) if len(a)>5 else 1; aimz=float(a[6]) if len(a)>6 else None
O=[o for o in sc.objects if o.type=='MESH']; P=[o.matrix_world@Vector(c) for o in O for c in o.bound_box]; lo=[min(p[k] for p in P) for k in range(3)]; hi=[max(p[k] for p in P) for k in range(3)]; mid=Vector([(l+h)/2 for l,h in zip(lo,hi)]); R=(Vector(hi)-Vector(lo)).length/2
if aimz is not None: mid.z=lo[2]+(hi[2]-lo[2])*aimz
m=bpy.data.materials.new('look'); m.use_nodes=True; b=m.node_tree.nodes['Principled BSDF']; b.inputs['Base Color'].default_value=(.84,.52,.12,1); b.inputs['Metallic'].default_value=1; b.inputs['Roughness'].default_value=.3
for o in O: o.data.materials.clear(); o.data.materials.append(m); o.hide_render=bool(o.get('alone'))
sc.render.engine='CYCLES'; p=bpy.context.preferences.addons['cycles'].preferences; p.compute_device_type='OPTIX'; p.get_devices()
for d in p.devices: d.use=d.type!='CPU'
sc.cycles.device='GPU'; sc.cycles.samples=32; sc.cycles.use_denoising=True; sc.render.resolution_x=sc.render.resolution_y=size; sc.render.use_persistent_data=True
def area(v,s,e):
    l=bpy.data.lights.new('l','AREA'); l.size=s*R; l.energy=e*R*R; o=bpy.data.objects.new('l',l); o.location=mid+Vector(v)*R; o.rotation_euler=(-Vector(v)).to_track_quat('-Z','Y').to_euler(); sc.collection.objects.link(o)
area((-2.4,-2.2,2.6),1.6,150); area((3,-.6,1),1.2,60); area((0,3,2.4),2,60)
w=bpy.data.worlds.new('w'); sc.world=w; w.use_nodes=True; w.node_tree.nodes['Background'].inputs[0].default_value=(.55,.55,.55,1); w.node_tree.nodes['Background'].inputs[1].default_value=.6
cam=bpy.data.objects.new('cam',bpy.data.cameras.new('cam')); cam.data.angle=math.radians(28); sc.collection.objects.link(cam); sc.camera=cam; D=R/math.sin(math.radians(14))/zoom; cam.data.clip_start=D*.01
for i,y in enumerate(yaws):
    y=math.radians(y); cam.location=mid+Vector((math.cos(q)*math.sin(y),-math.cos(q)*math.cos(y),math.sin(q)))*D; cam.rotation_euler=(math.pi/2-q,0,y); sc.render.filepath=os.path.abspath(a[1]).replace('.png',f'-{i}.png'); bpy.ops.render.render(write_still=True)
