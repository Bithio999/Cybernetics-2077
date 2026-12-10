"""Original pixel art, static chair geometry and utility recipes. No game artwork is redistributed."""
from pathlib import Path
from PIL import Image,ImageDraw
import json
R=Path(__file__).resolve().parents[2];A=R/'src/main/resources/assets/cybernetics2077';D=R/'src/main/resources/data/cybernetics2077'
PALETTES=[['#081923','#244653','#497a89','#7dd8df','#d5f4ef'],['#1a1514','#514032','#977b50','#e0b169','#f3e0b1'],['#20121f','#4f304b','#985572','#e57d9a','#f5d0d5']]
ids=['temporal_echo_regulator','distributed_pain_matrix','predatory_motor_lattice'];names=['Temporal Echo Regulator','Distributed Pain Matrix','Predatory Motor Lattice'];ais=['PALINODE','MERCATOR','VORAX']
def export(name,im):
 (A/'textures/item').mkdir(exist_ok=True);im.save(A/'textures/item'/f'{name}.png');im.save(R/'docs/wiki/assets/icons'/f'{name}.png');(A/'models/item'/f'{name}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'cybernetics2077:item/{name}'}},indent=2)+'\n')
for k,name in enumerate(ids):
 p=PALETTES[k];im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 if k==0:
  for offset in [3,0]:
   d.polygon([(6+offset,6),(17+offset,4),(23+offset,9),(23+offset,21),(15+offset,26),(6+offset,22)],fill=p[0],outline=p[2])
  d.polygon([(8,8),(17,6),(21,10),(21,21),(15,24),(8,21)],fill=p[1]);d.line([(10,10),(17,9),(19,11),(19,19),(14,21)],fill=p[3],width=2)
  for y in [12,16,20]:d.line((4,y,7,y),fill=p[4]);d.rectangle((12,12,15,15),fill=p[4])
 elif k==1:
  d.polygon([(5,6),(23,5),(27,11),(25,25),(8,27),(4,21)],fill=p[1],outline=p[2]);d.rectangle((8,8,22,23),fill=p[0]);
  for y in [10,15,20]:d.line([(7,y),(13,y+2),(20,y),(24,y+1)],fill=p[3],width=2)
  d.rectangle((11,7,13,24),fill=p[2]);d.rectangle((20,8,22,22),fill=p[2]);d.point((24,7),fill=p[4])
 else:
  d.polygon([(16,4),(23,8),(26,14),(25,23),(19,27),(10,26),(6,20),(7,11)],fill=p[0],outline=p[2]);d.polygon([(10,13),(18,9),(23,14),(17,19)],fill=p[3]);d.rectangle((15,12,18,15),fill=p[4]);d.line([(16,5),(15,9),(10,14),(11,22),(16,26)],fill=p[2],width=2)
  for x,y in [(6,9),(4,15),(5,23),(25,8),(27,18)]:d.line((x,y,x+2,y+1),fill=p[3])
 export(name,im)
 core=Image.new('RGBA',(32,32));d=ImageDraw.Draw(core)
 d.polygon([(8,4),(22,4),(27,9),(27,23),(22,28),(8,28),(4,24),(4,8)],fill=p[1],outline=p[2]);d.rectangle((8,8,23,23),fill=p[0]);d.line((7,6,22,6),fill=p[4]);
 if k==0:
  for y in [10,14,18]:d.rectangle((10,y,21,y+2),fill=p[3]);d.point((20,22),fill=p[4])
 elif k==1:
  d.line([(10,11),(21,11),(21,16),(15,16),(12,21),(10,19)],fill=p[3],width=2)
 else:
  d.polygon([(10,16),(16,10),(22,16),(16,22)],outline=p[3]);d.rectangle((15,14,17,17),fill=p[4])
 for y in [9,13,18,22]:d.line((2,y,4,y),fill=p[3]);d.line((27,y,29,y),fill=p[3])
 export(ais[k].lower()+'_component',core)
# Chair surfaces are small static textures, using modeled grooves instead of transparent holes.
for kind,bg,edge,accent in [('frame','#18242e','#364854','#6d8c95'),('cushion','#191c25','#343441','#60606b'),('circuit','#0a151d','#344b56','#7ebfc8')]:
 im=Image.new('RGB',(32,32),bg);d=ImageDraw.Draw(im);d.rectangle((1,1,30,30),outline=edge)
 if kind=='cushion':
  for x in [5,15,25]:d.line((x,4,x,27),fill=edge)
  d.line((4,5,27,5),fill=accent);d.line((4,26,27,26),fill=edge)
 elif kind=='circuit':
  for y in [5,11,17,23]:d.line([(4,y),(11,y),(15,y+3),(27,y+3)],fill=accent)
  for x in [6,25]:d.rectangle((x,25,x+2,27),fill=edge)
 else:
  for x,y in [(4,4),(27,4),(4,27),(27,27)]:d.rectangle((x,y,x+1,y+1),fill=accent)
 im.save(A/'textures/block'/f'chair_{kind}.png')
def model(foot):
 elements=[]
 def box(a,b,material):elements.append({'from':a,'to':b,'faces':{f:{'texture':'#'+material} for f in ['up','down','north','south','east','west']}})
 if not foot:
  box([2,0,2],[14,2,14],'frame');box([5,2,5],[11,6,12],'frame');box([2,5,1],[14,7,14],'frame');box([3,7,1],[13,9,12],'cushion')
  box([1,7,3],[3,11,12],'frame');box([13,7,3],[15,11,12],'frame');box([3,8,12],[13,24,15],'frame');box([4,10,11],[12,23,13],'cushion');box([5,23,10],[11,28,15],'frame');box([5.5,24,9.5],[10.5,27,11],'cushion')
  for y in [12,15,18,21]:box([2,y,13],[3,y+1,15],'circuit');box([13,y,13],[14,y+1,15],'circuit')
  box([13,11,3],[16,12,9],'circuit');box([14,12,6],[16,17,9],'frame');box([13.5,13,5.5],[16,16,6],'circuit')
 else:
  box([4,0,2],[12,2,14],'frame');box([5,2,5],[11,4,13],'frame');box([2,4,1],[14,5,16],'frame');box([3,5,2],[13,7,16],'cushion');box([2,5,1],[3,8,4],'frame');box([13,5,1],[14,8,4],'frame')
 return {'textures':{k:f'cybernetics2077:block/chair_{k}' for k in ['frame','cushion','circuit']}|{'particle':'cybernetics2077:block/chair_frame'},'elements':elements}
for foot in [False,True]:(A/'models/block'/('netrunning_chair_'+('foot' if foot else 'head')+'.json')).write_text(json.dumps(model(foot),indent=2)+'\n')
variants={}
for facing,angle in [('north',0),('east',90),('south',180),('west',270)]:
 for foot in [False,True]:variants[f'facing={facing},foot={str(foot).lower()}']={'model':'cybernetics2077:block/netrunning_chair_'+('foot' if foot else 'head'),'y':angle}
(A/'blockstates/netrunning_chair.json').write_text(json.dumps({'variants':variants},indent=2)+'\n')
im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);d.polygon([(8,4),(18,3),(22,7),(22,19),(28,22),(27,26),(13,28),(6,23)],fill='#354956');d.polygon([(10,6),(17,5),(19,8),(19,19),(11,21)],fill='#666470');d.polygon([(10,20),(20,19),(26,22),(16,25)],fill='#484c59');d.line([(8,7),(8,20),(16,26)],fill='#71bac4',width=1);d.rectangle((23,15,27,19),fill='#6eabb5');d.line((16,26,16,29),fill='#26333c');d.line((24,25,24,28),fill='#26333c');export('netrunning_chair',im)
(D/'recipe/netrunning_chair.json').write_text(json.dumps({'type':'minecraft:crafting_shaped','pattern':['IRI','LTL','III'],'key':{'I':{'item':'minecraft:iron_ingot'},'R':{'item':'minecraft:redstone'},'L':{'item':'minecraft:leather'},'T':{'item':'cybernetics2077:neural_access_terminal'}},'result':{'id':'cybernetics2077:netrunning_chair','count':1}},indent=2)+'\n')
(D/'loot_table/blocks/netrunning_chair.json').write_text(json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'cybernetics2077:netrunning_chair'}],'conditions':[{'condition':'minecraft:survives_explosion'},{'condition':'minecraft:block_state_property','block':'cybernetics2077:netrunning_chair','properties':{'foot':'false'}}]}]},indent=2)+'\n')
p=A/'lang/en_us.json';lang=json.loads(p.read_text());lang.update({'block.cybernetics2077.netrunning_chair':'Netrunning Chair','item.cybernetics2077.netrunning_chair':'Netrunning Chair'})
for i,id in enumerate(ids):lang['item.cybernetics2077.'+id]=names[i];lang['item.cybernetics2077.'+ais[i].lower()+'_component']=ais[i]+' Component'
p.write_text(json.dumps(lang,indent=2,ensure_ascii=False)+'\n')
print('Exported static two-cell chair, 7 pixel sprites, models, translations, recipe and single-drop loot.')
