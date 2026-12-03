"""Editable Blender wrist filament hardware. Two bounded LODs; no subdivision at runtime."""
import bpy,sys,math,struct,json
from pathlib import Path
from mathutils import Vector
ROOT=Path(sys.argv[sys.argv.index('--')+1]);OUT=ROOT/'src/main/resources/assets/cybernetics2077/meshes/monowire';OUT.mkdir(parents=True,exist_ok=True)
bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
colors={'shell':(.12,.16,.18),'steel':(.6,.67,.67),'dark':(.025,.035,.045),'copper':(.62,.32,.17),'ceramic':(.75,.76,.67),'blue':(.14,.56,.72),'green':(.48,.71,.18)}
mats={}
for k,c in colors.items():m=bpy.data.materials.new(k);m.diffuse_color=(*c,1);mats[k]=m
objects=[]
def finish(o,name,mat,group='housing',detail=False,bevel=0):
 o.name=name;o['group']=group;o['detail']=detail;o.data.materials.append(mats[mat]);objects.append(o)
 if bevel:
  m=o.modifiers.new('machined edge','BEVEL');m.width=bevel;m.segments=1;bpy.context.view_layer.objects.active=o;bpy.ops.object.modifier_apply(modifier=m.name)
 return o
def box(name,loc,size,mat,group='housing',detail=False,bevel=0):
 bpy.ops.mesh.primitive_cube_add(size=1,location=loc);o=bpy.context.object;o.scale=size;bpy.ops.object.transform_apply(location=False,rotation=False,scale=True);return finish(o,name,mat,group,detail,bevel)
def cyl(name,loc,radius,depth,mat,group='spool',vertices=16,detail=False):
 bpy.ops.mesh.primitive_cylinder_add(vertices=vertices,radius=radius,depth=depth,location=loc);return finish(bpy.context.object,name,mat,group,detail)
# Thin, palm-side implant. Skin remains opaque underneath the recessed receiver.
box('Ventral wrist receiver',(0,.405,.135),(.16,.225,.033),'shell',bevel=.008)
box('Ceramic service fascia',(0,.365,.158),(.13,.10,.016),'ceramic','cap',bevel=.004)
box('Recessed filament outlet',(0,.531,.149),(.060,.025,.030),'dark')
box('Outlet guide silver lip',(0,.544,.165),(.069,.009,.012),'steel',bevel=.002)
cyl('Concentric reel drum',(0,.445,.161),.048,.014,'dark')
cyl('Machined reel rim',(0,.445,.173),.043,.008,'steel')
cyl('Copper induction winding',(0,.445,.179),.034,.009,'copper',vertices=24)
cyl('Central locking axle',(0,.445,.185),.014,.010,'shell')
for s in [-1,1]:
 box('Load-bearing rail',(s*.071,.414,.163),(.012,.172,.016),'steel',bevel=.002)
 for y in [.333,.490]:cyl('Captive fastener',(s*.058,y,.167),.006,.008,'dark','housing',8)
 for i in range(7):box('Heat dissipation slit',(s*.044,.343+i*.007,.171),(.019,.002,.003),'dark','cap',True)
 for i in range(4):box('Copper printed contacts',(s*(.009+i*.008),.510,.173),(.003,.018,.005),'copper','housing',True)
for i in range(20):
 a=math.tau*i/20
 cyl('Filament reel detent',(.039*math.cos(a),.445+.039*math.sin(a),.180),.002,.003,'dark','spool',8,True)
box('Finger guide left',(-.024,.596,.148),(.014,.037,.022),'shell',bevel=.003)
box('Finger guide right',(.024,.596,.148),(.014,.037,.022),'shell',bevel=.003)
# Variant-specific hardware, each a separate rigid group rather than a palette swap.
for side in [-1,1]:
 for i in range(5):box('Thermal radiator fin',(side*.090,.355+i*.026,.147),(.037,.011,.048),'copper','thermal',False,.002)
 cyl('Insulated electrical capacitor',(side*.086,.405,.180),.018,.055,'blue','electrical',12)
 cyl('Electrical capacitor silver cap',(side*.086,.405,.212),.019,.008,'steel','electrical',12)
 cyl('Sealed chemical cartridge',(side*.086,.405,.177),.019,.055,'green','toxic',12)
 cyl('Cartridge locking collar',(side*.086,.405,.209),.021,.010,'steel','toxic',12)
 box('Cartridge indicator',(side*.086,.370,.190),(.014,.015,.008),'green','toxic')
bpy.ops.wm.save_as_mainfile(filepath=str(ROOT/'art/monowire/monowire.blend'))
report={}
for lod in ['near','far']:
 groups={n:[] for n in ['housing','spool','cap','thermal','electrical','toxic']}
 deps=bpy.context.evaluated_depsgraph_get()
 for o in objects:
  if lod=='far' and o['detail']:continue
  mesh=o.data;mesh.calc_loop_triangles();mat=o.matrix_world;norm=mat.to_3x3().inverted().transposed();c=o.data.materials[0].diffuse_color
  for tri in mesh.loop_triangles:
   for ix in tri.vertices:
    v=mat@mesh.vertices[ix].co;n=(norm@mesh.polygons[tri.polygon_index].normal).normalized();groups[o['group']].append((*v,*n,*c[:3]))
 with (OUT/(lod+'.wmesh')).open('wb') as f:
  f.write(struct.pack('>III',0x57495245,1,len(groups)))
  for name,vs in groups.items():
   b=name.encode();f.write(struct.pack('>H',len(b))+b+struct.pack('>I',len(vs)))
   for v in vs:f.write(struct.pack('>9f',*v))
 report[lod]={'triangles':sum(len(v) for v in groups.values())//3,'bytes':(OUT/(lod+'.wmesh')).stat().st_size}
(ROOT/'art/monowire/export.json').write_text(json.dumps(report,indent=2)+'\n')
