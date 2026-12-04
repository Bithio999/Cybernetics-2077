"""Original Gorilla Arms hardware: rigid finger joints, telescopic tendons and bounded LODs.
Run: blender -b --python art/gorilla/build.py -- /absolute/repository
"""
import bpy,sys,math,struct,json
from pathlib import Path
from mathutils import Vector
ROOT=Path(sys.argv[sys.argv.index('--')+1]);OUT=ROOT/'src/main/resources/assets/cybernetics2077/meshes/gorilla';OUT.mkdir(parents=True,exist_ok=True)
bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
colors={'shell':(.105,.13,.15),'black':(.025,.032,.038),'steel':(.48,.56,.57),'ceramic':(.72,.74,.69),'copper':(.55,.32,.15),'yellow':(.8,.61,.13),'blue':(.14,.5,.7),'green':(.35,.55,.12)}
mats={}
for k,c in colors.items():m=bpy.data.materials.new(k);m.diffuse_color=(*c,1);mats[k]=m
objects=[];pivots={}
def box(name,loc,size,mat,group='brace',bevel=0,detail=False):
 bpy.ops.mesh.primitive_cube_add(size=1,location=loc);o=bpy.context.object;o.name=name;o.scale=size;bpy.ops.object.transform_apply(location=False,rotation=False,scale=True)
 o.data.materials.append(mats[mat]);o['group']=group;o['detail']=detail;objects.append(o)
 if bevel:
  b=o.modifiers.new('Machined edges','BEVEL');b.width=bevel;b.segments=1;bpy.context.view_layer.objects.active=o;bpy.ops.object.modifier_apply(modifier=b.name)
 return o
def cyl(name,loc,r,depth,mat,group='brace',detail=False,axis='Z'):
 bpy.ops.mesh.primitive_cylinder_add(vertices=12 if not detail else 8,radius=r,depth=depth,location=loc);o=bpy.context.object;o.name=name
 if axis=='X':o.rotation_euler[1]=math.pi/2
 if axis=='Y':o.rotation_euler[0]=math.pi/2
 o.data.materials.append(mats[mat]);o['group']=group;o['detail']=detail;objects.append(o);return o
# Dorsal receiver, split ceramic edging and short side rails leave native forearm skin exposed.
box('Dorsal tendon spine',(0,.282,-.132),(.115,.236,.027),'shell',bevel=.006)
for side in [-1,1]:
 box('Ceramic wrist reinforcement',(side*.092,.350,-.128),(.044,.105,.034),'ceramic',bevel=.005)
 box('Cuff hinge',(side*.119,.378,0),(.025,.045,.22),'shell',bevel=.005)
 cyl('Load piston sleeve',(side*.068,.281,-.155),.014,.158,'shell','brace',axis='Y')
 cyl('Polished piston shaft',(side*.068,.354,-.158),.009,.116,'steel','piston',axis='Y')
 for y in [.19,.375]:cyl('Cuff captive bolt',(side*.039,y,-.151),.008,.009,'steel',detail=True)
 for i in range(5):box('Spine ventilation slot',(side*.027,.205+i*.022,-.149),(.025,.004,.004),'black',detail=True)
 box('Tendon conduit',(side*.112,.295,-.067),(.013,.18,.019),'copper',bevel=.003)
# Reinforced hand: palm shell and separate MCP/PIP/DIP phalanges, rather than a large glove box.
box('Palm hydraulic block',(0,.446,0),(.238,.123,.20),'shell','palm',.012)
box('Dorsal plate',(0,.447,-.109),(.213,.116,.028),'ceramic','dorsal',.008)
box('Dorsal flexible recess',(0,.45,-.128),(.142,.073,.014),'black','dorsal',.004)
for i in range(5):box('Backhand transverse rib',(0,.42+i*.014,-.139),(.13,.004,.009),'steel','dorsal',.001,True)
box('Pressure indicator',(.078,.454,-.133),(.012,.037,.01),'yellow','dorsal',.002)
box('Palm traction pad',(0,.445,.108),(.145,.079,.021),'black','palm',.008)
# Each phalanx is exported around its own hinge, and parented in the source .blend rig.
for finger,x in enumerate([-.084,-.028,.028,.084]):
 lengths=[.064,.052,.037];base=Vector((x,.493,0))
 for joint,length in enumerate(lengths):
  group=f'f{finger}_{joint}';pivots[group]=list(base)
  box('Finger actuator core',(x,base.y+length/2,.012),(.041,length,.07),'black',group,.004)
  box('Segmented knuckle guard',(x,base.y+length/2,-.031),(.049,length-.007,.026),'steel',group,.004)
  box('Contact armor',(x,base.y+length/2,.055),(.043,length-.01,.020),'shell',group,.003)
  cyl('Finger hinge',(x,base.y,.006),.019,.05,'steel',group,axis='X')
  box('Finger flexor strap',(x,base.y+length/2,.071),(.019,length-.01,.006),'copper',group,detail=True)
  base.y+=length
# Abducted thumb opposes the curled fingertips.
for joint,(pos,length) in enumerate([((-.133,.431,.045),.075),((-.150,.495,.055),.060)]):
 group='thumb'+str(joint);pivots[group]=list(pos)
 box('Opposing thumb core',(pos[0],pos[1]+length/2,pos[2]),(.065,length,.078),'shell',group,.008)
 box('Thumb ceramic cap',(pos[0],pos[1]+length/2,pos[2]-.046),(.069,length-.014,.024),'ceramic',group,.004)
 cyl('Thumb bearing',pos,.022,.075,'steel',group,axis='X')
# Structural variant changes: copper radiator knuckles, insulated capacitors, chemical ampoules.
for side in [-1,1]:
 for i in range(5):box('Thermal dorsal radiator',(side*.10,.402+i*.02,-.145),(.027,.009,.034),'copper','thermal',.002)
 cyl('Insulated capacitor',(side*.115,.30,-.135),.017,.08,'blue','electrical',axis='Y')
 cyl('Capacitor terminal',(side*.115,.347,-.135),.018,.015,'steel','electrical',axis='Y')
 cyl('Sealed toxin ampoule',(side*.115,.29,-.135),.017,.085,'green','toxic',axis='Y')
 for y in [.245,.33]:cyl('Ampoule clamp',(side*.115,y,-.135),.021,.012,'steel','toxic',axis='Y')
# Finger roots sit on the palm's front edge. Curling around the old mid-palm plane
# buried the fingertips inside the palm instead of closing them over its surface.
for o in objects:
 if o['group'].startswith('f') and len(o['group'])==4:o.location.z+=.06
for group,pivot in pivots.items():
 if group.startswith('f') and len(group)==4:pivot[2]=.06
# Editable hierarchy and exact runtime pivots; geometry is never subdivided in game.
parents={}
for group,pivot in pivots.items():
 empty=bpy.data.objects.new(group+' hinge',None);bpy.context.collection.objects.link(empty);empty.location=pivot;parents[group]=empty
bpy.context.view_layer.update()
for name,node in parents.items():
 parent_name = name[:-1]+str(int(name[-1])-1) if name.startswith('f') and int(name[-1])>0 else ('thumb0' if name=='thumb1' else None)
 if parent_name:
  world=node.matrix_world.copy();node.parent=parents[parent_name];node.matrix_parent_inverse=node.parent.matrix_world.inverted();node.matrix_world=world
bpy.context.view_layer.update()
for o in objects:
 if o['group'] in parents:
  world=o.matrix_world.copy();o.parent=parents[o['group']];o.matrix_parent_inverse=o.parent.matrix_world.inverted();o.matrix_world=world
bpy.context.view_layer.update()
bpy.ops.wm.save_as_mainfile(filepath=str(ROOT/'art/gorilla/gorilla_arms.blend'))
groups=sorted(set(o['group'] for o in objects));report={'groups':groups,'pivots':pivots}
for lod in ['near','far']:
 data={g:[] for g in groups}
 for o in objects:
  if lod=='far' and o['detail']:continue
  modifier=None
  if lod=='far':
   modifier=o.modifiers.new('Offline distant mesh','DECIMATE');modifier.ratio=.32
   evaluated=o.evaluated_get(bpy.context.evaluated_depsgraph_get());mesh=evaluated.to_mesh()
  else:mesh=o.data
  mesh.calc_loop_triangles();mat=o.matrix_world;norm=mat.to_3x3().inverted().transposed();color=o.data.materials[0].diffuse_color
  for tri in mesh.loop_triangles:
   for ix in tri.vertices:
    v=mat@mesh.vertices[ix].co;n=(norm@mesh.polygons[tri.polygon_index].normal).normalized();data[o['group']].append((*v,*n,*color[:3]))
  if modifier:
   evaluated.to_mesh_clear();o.modifiers.remove(modifier)
 with (OUT/(lod+'.gmesh')).open('wb') as f:
  f.write(struct.pack('>III',0x474f5241,1,len(groups)))
  for group,vs in data.items():
   b=group.encode();f.write(struct.pack('>H',len(b))+b+struct.pack('>I',len(vs)))
   for v in vs:f.write(struct.pack('>9f',*v))
 report[lod]={'triangles':sum(len(v) for v in data.values())//3,'bytes':(OUT/(lod+'.gmesh')).stat().st_size}
(ROOT/'art/gorilla/export.json').write_text(json.dumps(report,indent=2)+'\n')
print(report)
