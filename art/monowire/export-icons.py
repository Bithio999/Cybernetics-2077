"""Normalize the authored sheet into hard-edged, centered 32px production sprites."""
from pathlib import Path
from PIL import Image
import json
ROOT=Path(__file__).resolve().parents[2];HERE=Path(__file__).parent
im=Image.open(HERE/'icon-source.png').convert('RGBA');w,h=im.size;split=round(h*.525)
report=[]
for name,rect in zip(['monowire','thermal_monowire','electrical_monowire','toxic_monowire'],[(0,0,w//2,split),(w//2,0,w,split),(0,split,w//2,h),(w//2,split,w,h)]):
 crop=im.crop(rect);a=crop.getchannel('A').point(lambda x:255 if x>=128 else 0);crop.putalpha(a);crop=crop.crop(a.getbbox())
 crop.thumbnail((26,26),Image.Resampling.NEAREST)
 alpha=crop.getchannel('A');rgb=crop.convert('RGB').quantize(colors=9,method=Image.Quantize.MEDIANCUT).convert('RGB');crop=rgb.convert('RGBA');crop.putalpha(alpha)
 out=Image.new('RGBA',(32,32));out.paste(crop,((32-crop.width)//2,(32-crop.height)//2))
 for folder in ['src/main/resources/assets/cybernetics2077/textures/item','docs/wiki/assets/icons']:out.save(ROOT/folder/(name+'.png'))
 report.append({'id':name,'bounds':out.getchannel('A').getbbox(),'colors':len(set(p for p in out.getdata() if p[3]))})
(HERE/'icons.json').write_text(json.dumps(report,indent=2)+'\n');print(report)
