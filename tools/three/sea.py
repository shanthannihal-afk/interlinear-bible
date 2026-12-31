# The sea of cast bronze on twelve oxen, 1 Kings 7:23-26; 2 Chronicles 4:2-6: ten cubits across, five high, a handbreadth thick.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
new(); random.seed(12)
def ox():
    """An ox at a stand, looking towards -y, modelled as a cast statue."""
    d=bpy.data.metaballs.new('ox'); d.resolution=.045; d.threshold=.35; O=bpy.data.objects.new('ox',d); bpy.context.scene.collection.objects.link(O)
    def ball(x,y,z,r,sx=1,sy=1,sz=1,rot=None):
        e=d.elements.new(); e.type='ELLIPSOID'; e.co=(x,y,z); e.radius=r*1.55; e.size_x,e.size_y,e.size_z=sx,sy,sz
        if rot: e.rotation=rot
    def limb(P,n=7):
        for (a,ra),(b,rb) in zip(P,P[1:]):
            for i in range(n): t=i/n; p=Vector(a).lerp(Vector(b),t); ball(p.x,p.y,p.z,ra+(rb-ra)*t)
    for y,z,r,sx,sz in((.62,.98,.30,.82,.95),(.38,.95,.33,.86,.98),(.12,.92,.355,.90,1.0),(-.15,.92,.355,.88,1.02),(-.40,.96,.34,.80,1.08),(-.56,1.02,.28,.72,1.15)): ball(0,y,z,r,sx,1,sz)
    ball(0,-.42,1.24,.17,.62,1.3,.8); ball(0,.66,1.14,.17,.9,1,.7)                       # the hump, the hips
    limb([((0,-.62,1.10),.235),((0,-.84,1.20),.185),((0,-.98,1.26),.150)]); limb([((0,-.66,.80),.13),((0,-.80,.92),.11),((0,-.93,1.06),.08)])   # neck, dewlap
    limb([((0,-1.02,1.30),.145),((0,-1.18,1.20),.118),((0,-1.34,1.07),.088),((0,-1.40,1.03),.080)]); ball(0,-1.06,1.40,.10,1.15,.8,.7)
    for s in(1,-1):
        ball(s*.085,-1.12,1.29,.050); ball(s*.045,-1.41,1.05,.045)
        limb([((s*.17,-.46,.84),.17),((s*.165,-.47,.60),.095),((s*.160,-.46,.42),.070),((s*.158,-.47,.14),.052),((s*.158,-.50,.07),.066)]); limb([((s*.17,.60,.90),.23),((s*.185,.50,.68),.135),((s*.170,.68,.50),.075),((s*.165,.66,.16),.055),((s*.165,.62,.07),.068)])
    bpy.context.view_layer.update(); me=bpy.data.meshes.new_from_object(O.evaluated_get(bpy.context.evaluated_depsgraph_get())); bpy.data.objects.remove(O); o=link(bpy.data.objects.new('body',me),'bronze'); apply(o,'REMESH',mode='VOXEL',voxel_size=.016,use_smooth_shade=True); apply(o,'SMOOTH',factor=.5,iterations=3)
    for v in o.data.vertices: v.co.z=max(v.co.z,.0)
    apply(o,'DECIMATE',ratio=.085); L=[o]
    for s in(1,-1):
        L.append(tube(catmull([(s*.055,-1.05,1.43),(s*.16,-1.06,1.50),(s*.265,-1.10,1.60),(s*.285,-1.16,1.74),(s*.245,-1.20,1.84)],7),lambda t:.036*(1-t)**.7+.004,14,'bronze'))      # horns
        L.append(loft([[(s*(.105+.17*t),-1.03+.035*cos(a)*w+.02*t,1.335-.02*t+.048*sin(a)*w) for a in[2*pi*k/14 for k in range(14)]] for t,w in((0,.45),(.25,.95),(.55,1.05),(.8,.75),(1,.12))],'bronze',sharp=0))   # ears
        e=lathe([(0,.020),(.012,.016),(.021,0)],16,mat='bronze',n=3,sharp=0); e.data.transform(stand((s*.112,-1.155,1.285),(s*1,-.42,.18))); L.append(e); L.append(tube([(s*.112+s*.003,-1.155+.030*cos(a),1.285+.021*sin(a)) for a in[2*pi*k/20 for k in range(20)]],.0055,6,'bronze',closed=True)); L.append(lathe([(0,.0),(.012,.001),(.016,.004)],12,mat='bronze',n=0)); L[-1].data.transform(stand((s*.040,-1.478,1.055),(s*.4,-1,.1)))
        for y,x in((-.505,.158),(.615,.165)):
            for k in(1,-1): L.append(lathe([(0,0),(.050,0),(.046,.045),(.036,.085),(0,.09)],16,(s*x+k*.027,y-.02,0),'bronze',size=(.62,1.35,1)))    # cloven hoofs
    L.append(tube(catmull([(0,.86,1.14),(0,.955,1.02),(.01,.965,.80),(.015,.945,.58)],8),lambda t:.030-.012*t,10,'bronze')); L.append(lathe([(0,-.14),(.020,-.09),(.036,-.02),(.026,.05),(0,.09)],14,(.016,.945,.50),'bronze'))
    for i in range(26): a=random.uniform(-1.9,1.9); r=random.random()**.5*.10; p=Vector((sin(a)*r*.9,-1.03-.05*random.random(),1.475-r*.35)); L.append(lathe([(0,.018),(.016,.012),(.022,0)],8,p,'bronze',n=2,sharp=0))   # curls on the forehead
    return join(L)
B=1.40; Rr=2.25; H=2.25
# 0 - twelve oxen, three towards each wind, their hinder parts inward
put(step=0,mat='bronze'); o=ox(); M=[]
for q in range(4):
    for k in(-1,0,1): M.append(Matrix.Rotation(q*pi/2,4,'Z')@Matrix.Translation((k*.80,-1.22-.02*(k==0),0))@Matrix.Rotation(k*.20,4,'Z')@Matrix.Scale(.93,4))
again(o,M); lathe([(0,B-.06),(1.55,B-.06),(1.62,B-.02),(1.60,B+.03),(1.45,B+.06),(0,B+.06)],96,n=0); lathe([(0,0),(.62,0),(.64,.05),(.60,.09),(.56,.12),(.56,B-.12),(.70,B-.06)],64,n=0,sharp=40)
# 1 - the sea, cast in one piece
put(step=1); th=.075; out=[(0,0),(.9,.0),(1.42,.06),(1.84,.24),(2.06,.55),(2.13,.95),(2.10,1.40),(2.06,1.72),(2.08,1.92),(2.115,2.10),(2.165,2.22),(2.182,2.27)]; P=[(p.x,p.y) for p in catmull([(a,b,0) for a,b in out],6)]; inn=[(max(0,r-th*(.55 if z>1.9 else 1)),z+(th if z<.3 else .03 if z<1 else .012)) for r,z in P]
bm=bmesh.new(); V=[]; seg=192; pet=24                             # its brim like the flower of a lily
for r,z in P+[(2.178,2.285)]+inn[::-1][1:]:
    k=max(0,(z-1.86)/.41); V.append([bm.verts.new(((r*(1+.030*k*k*abs(cos(pet*a/2))**.6))*cos(a),(r*(1+.030*k*k*abs(cos(pet*a/2))**.6))*sin(a),B+.06+z-.075*k**2*(1-abs(cos(pet*a/2))**.6)+(.010*k*cos(pet*a) if z>1.9 else 0))) for a in[2*pi*j/seg for j in range(seg)]] if r>1e-4 else None)
rows=[v for v in V if v]
for a,b in zip(rows,rows[1:]):
    for j in range(seg): bm.faces.new((a[j],a[(j+1)%seg],b[(j+1)%seg],b[j]))
o=mesh('sea',bm,sharp=0); o['bake']='open'; lathe([(0,B+.06+.076),(.95,B+.06+.078)],64,n=0,sharp=0)['bake']='open'
for z,r in((1.90,2.075),(1.60,2.075),(1.33,2.110)): tube([(r*cos(a),r*sin(a),B+.06+z) for a in[2*pi*i/240 for i in range(240)]],.014,8,closed=True)
# 2 - two rows of gourds under the brim, ten to a cubit, cast with it
put(step=2); g=knob(.0215,.050,6,12,5); n=300; again_=[Matrix.Translation(((2.095-.006*(k==1))*cos(a),(2.095-.006*(k==1))*sin(a),B+.06+(1.785 if k==0 else 1.655)-.02))@Matrix.Rotation(a,4,'Z') for k in range(2) for a in[2*pi*(i+.5*k)/n for i in range(n)]]; copies(g,again_)
# 3 - the water, in which the priests washed
put(step=3,mat='water'); o=lathe([(0,B+.06+1.96),(1,B+.06+1.96),(1.7,B+.06+1.96),(2.03,B+.06+1.96)],120,n=0,sharp=0); o['bake']='open'; save('sea')
