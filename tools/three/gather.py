import bpy,os
OUT=os.environ['THREE_BUILD']; FIG=os.environ.get('FIGURE','cherub'); bpy.ops.wm.open_mainfile(filepath=OUT+f'/posed-{FIG}.blend'); bpy.data.objects.remove(bpy.data.objects['tights'])
for p in('skirt','tunic','sleeve.L','sleeve.R'):
    f=OUT+f'/cloth-{FIG}-{p}.blend'
    if os.path.exists(f):
        with bpy.data.libraries.load(f) as (a,b): b.objects=[p]
        bpy.context.scene.collection.objects.link(b.objects[0])
bpy.ops.wm.save_as_mainfile(filepath=OUT+f'/figure-{FIG}.blend')
