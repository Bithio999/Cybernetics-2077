"""Hand-authored 32px silhouettes. New pixel artwork, not downscaled game screenshots."""
from pathlib import Path
from PIL import Image, ImageDraw
import json
ROOT=Path(__file__).resolve().parents[2]
report=[]
for variant in ['physical','thermal','electrical','toxic']:
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 ink='#15222b';dark='#33434b';mid='#70898c';light='#c7d1bd';metal='#9ab2b1';copper='#927341'
 d.polygon([(3,24),(5,19),(9,14),(12,14),(14,18),(8,28),(4,28)],fill=ink)
 d.polygon([(5,24),(7,19),(11,16),(12,18),(7,26)],fill=mid)
 d.line([(6,24),(11,17)],fill=light,width=1)
 d.polygon([(9,13),(12,10),(15,12),(17,18),(14,22),(11,20)],fill=ink)
 d.polygon([(10,14),(12,12),(14,13),(16,17),(14,20),(12,19)],fill=light)
 d.line([(11,14),(14,18)],fill=dark,width=2)
 d.polygon([(12,10),(14,6),(24,4),(28,7),(28,14),(25,18),(19,21),(15,19)],fill=ink)
 d.polygon([(14,10),(16,8),(23,6),(26,8),(26,13),(23,16),(18,18),(16,16)],fill=dark)
 d.polygon([(15,11),(17,9),(23,7),(24,10),(21,13),(17,14)],fill=light)
 d.line([(17,12),(23,9)],fill=metal,width=1)
 for x,y in [(15,7),(19,6),(23,5),(26,8)]:
  d.rectangle((x,y,x+2,y+3),fill=mid);d.point((x,y),fill=light)
 d.polygon([(19,15),(22,13),(26,13),(26,16),(22,19),(19,18)],fill=metal)
 d.line([(21,16),(24,15)],fill=light,width=1)
 d.rectangle((13,16,14,18),fill=copper)
 if variant=='thermal':
  for x,y in [(16,7),(20,6),(24,6)]:d.line([(x,y),(x+1,y+2)],fill='#d39857',width=1)
  d.rectangle((9,19,10,22),fill='#7f5837');d.point((11,18),fill='#d39857')
 elif variant=='electrical':
  d.rectangle((12,9,13,12),fill=ink);d.rectangle((13,10,14,13),fill='#66b5cf')
  d.rectangle((23,16,25,18),fill='#66b5cf');d.point((24,16),fill=light)
 elif variant=='toxic':
  d.rectangle((9,15,11,20),fill=ink);d.rectangle((10,16,11,18),fill='#93ad57')
  d.rectangle((24,12,26,14),fill='#93ad57');d.point((25,12),fill=light)
 family='gorilla_arms' if variant=='physical' else variant+'_gorilla_arms'
 for folder in ['src/main/resources/assets/cybernetics2077/textures/item','docs/wiki/assets/icons']:
  im.save(ROOT/folder/(family+'.png'))
 report.append({'family':family,'bounds':im.getbbox(),'colors':len(im.getcolors())})
 for tier in range(2,6):
  p=ROOT/f'src/main/resources/assets/cybernetics2077/models/item/{family}_tier_{tier}.json'
  p.write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'cybernetics2077:item/'+family}},indent=2)+'\n')
path=ROOT/'src/main/resources/assets/cybernetics2077/lang/en_us.json';lang=json.loads(path.read_text())
for r in report:
 title=r['family'].replace('_',' ').title().replace('Electrical','Electrifying')
 for tier in range(2,6):lang['item.cybernetics2077.'+r['family']+'_tier_'+str(tier)]=title+' — Tier '+str(tier)
path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+'\n')
(ROOT/'art/gorilla/icons.json').write_text(json.dumps(report,indent=2)+'\n')
print(report)
