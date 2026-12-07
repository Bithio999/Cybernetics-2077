"""Original 32px chip glyphs, drawn on an integer grid with hard alpha and safe margins."""
from pathlib import Path
from PIL import Image, ImageDraw
import json
ROOT=Path(__file__).resolve().parents[2];ASSET=ROOT/'src/main/resources/assets/cybernetics2077';WIKI=ROOT/'docs/wiki/assets/icons';WIKI.mkdir(parents=True,exist_ok=True)
BG='#111b29';EDGE='#5d7185';PIN='#c2ccd0';INK='#eff3e5';DARK='#26394b'
report=[]
for name,color in [('suicide','#ed6379'),('system_collapse','#6ad8eb'),('cyberpsychosis','#c69aee'),('detonate_grenade','#e9b55d'),('frag_grenade','#8eac83')]:
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 if name!='frag_grenade':
  d.polygon([(7,5),(23,5),(26,8),(26,24),(23,27),(5,27),(5,8)],fill=EDGE);d.polygon([(8,7),(22,7),(24,9),(24,23),(22,25),(7,25),(7,9)],fill=BG)
  for p in [9,13,17,21]:d.rectangle((p,3,p+1,5),fill=PIN);d.rectangle((p,27,p+1,28),fill=PIN);d.rectangle((3,p,5,p+1),fill=PIN);d.rectangle((26,p,28,p+1),fill=PIN)
 if name=='suicide':
  d.polygon([(12,9),(19,9),(22,12),(22,17),(19,19),(19,22),(12,22),(12,19),(9,17),(9,12)],fill=INK)
  d.rectangle((10,13,13,16),fill=BG);d.rectangle((18,13,21,16),fill=BG);d.rectangle((15,17,16,18),fill=BG)
  d.line([(15,20),(15,23)],fill=BG);d.line([(18,20),(18,23)],fill=BG)
  d.line([(8,10),(8,8),(13,8),(16,12)],fill=color,width=2);d.rectangle((20,19,23,22),fill=color)
 elif name=='system_collapse':
  d.arc((9,9,23,23),215,505,fill=INK,width=2);d.rectangle((15,8,17,16),fill=color)
  d.line([(11,18),(15,22),(21,16)],fill=INK,width=2);d.rectangle((9,24,22,25),fill=color)
 elif name=='cyberpsychosis':
  d.polygon([(11,11),(14,9),(19,9),(22,12),(22,17),(19,19),(20,23),(11,23),(12,19),(10,17)],fill=INK)
  d.polygon([(16,9),(19,9),(22,12),(22,17),(19,19),(20,23),(16,23)],fill=color)
  d.line([(16,9),(14,13),(18,15),(14,18),(16,23)],fill=BG,width=2)
  d.rectangle((9,13,12,14),fill=color);d.rectangle((20,16,23,17),fill=BG)
 elif name=='detonate_grenade':
  d.polygon([(13,12),(19,12),(22,16),(21,22),(18,24),(12,22),(11,16)],fill=INK)
  d.rectangle((14,10,18,12),fill=EDGE);d.line([(16,10),(20,8),(23,10)],fill=color,width=2)
  d.line([(15,14),(15,21)],fill=BG,width=2);d.line([(19,14),(19,21)],fill=BG);d.line([(12,17),(22,17)],fill=BG,width=2)
  for p in [(9,9,10,10),(24,18,25,19),(21,24,23,25)]:d.rectangle(p,fill=color)
 else:
  d.polygon([(13,9),(20,9),(24,15),(24,24),(21,28),(11,28),(8,24),(8,15)],fill=EDGE)
  d.polygon([(13,11),(19,11),(22,16),(22,23),(19,26),(13,26),(10,23),(10,16)],fill=color)
  for x in [13,18]:d.rectangle((x,13,x+1,24),fill=BG)
  d.line([(10,17),(22,17)],fill=BG,width=2);d.line([(10,22),(22,22)],fill=BG,width=2)
  d.rectangle((13,5,19,10),fill=PIN);d.line([(18,5),(23,9),(24,19)],fill=PIN,width=2);d.ellipse((7,4,13,10),outline=PIN,width=2);d.rectangle((14,12,16,13),fill='#ed6379')
 path=ASSET/'textures/item'/f'{name}.png';im.save(path);im.save(WIKI/f'{name}.png')
 for tier in ([4,5] if name!='frag_grenade' else [None]):
  item=name+(f'_tier_{tier}' if tier else '');(ASSET/'models/item'/f'{item}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'cybernetics2077:item/{name}'}},indent=2)+'\n')
 report.append({'name':name,'bounds':im.getbbox(),'colors':len(im.getcolors())-1})
(ROOT/'art/ultimate/export.json').write_text(json.dumps(report,indent=2)+'\n')
lang=json.loads((ASSET/'lang/en_us.json').read_text())
for id,title,desc in [('suicide','Suicide','Forces a self-attack. Lethal to ordinary mobs; heavy damage to bosses and players.'),('system_collapse','System Collapse','Nonlethal shutdown. Damage wakes the target. Shorter on bosses and players.'),('cyberpsychosis','Cyberpsychosis','Temporary hostility override. No permanent cyberpsychosis progression.'),('detonate_grenade','Detonate Grenade','Consumes a carried explosive and detonates it. Never damages blocks.')]:
 for t in [4,5]:lang[f'item.cybernetics2077.{id}_tier_{t}']=f'{title} — Tier {t}'
 lang[f'cybernetics2077.hack.{id}.description']=desc
for id in ['suicide','detonate_grenade']:
 lang['death.attack.'+id]='%1$s was overcome by a neural intrusion';lang['death.attack.'+id+'.player']='%1$s was overcome by %2$s’s neural intrusion'
lang['item.cybernetics2077.frag_grenade']='F-GX Frag Grenade';lang['entity.cybernetics2077.frag_grenade']='F-GX Frag Grenade'
(ASSET/'lang/en_us.json').write_text(json.dumps(lang,indent=2,ensure_ascii=False)+'\n')
print(report)
