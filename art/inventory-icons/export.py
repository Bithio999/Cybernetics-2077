#!/usr/bin/env python3
"""Export the image-generated cyberware source atlas; ImageMagick handles texture packing only."""
from pathlib import Path
import argparse, hashlib, json, subprocess
from PIL import Image
ROOT=Path(__file__).resolve().parents[2]
ASSET=ROOT/'src/main/resources/assets/cybernetics2077'
ATLAS=Path(__file__).with_name('atlas.png')
catalogue=json.loads(Path(__file__).with_name('manifest.json').read_text())
entries=catalogue['icons']
assert len(entries)==64
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--only',nargs='+',help='Export selected registry texture names without overwriting other art passes')
args=parser.parse_args()
selected=set(args.only) if args.only else {e['name'] for e in entries}
unknown=selected-{e['name'] for e in entries}
if unknown:parser.error('Unknown icons: '+', '.join(sorted(unknown)))
size=subprocess.check_output(['magick','identify','-format','%w %h',str(ATLAS)],text=True).split()
w,h=map(int,size)
exported=0
for entry in entries:
 name=entry['name']
 if name not in selected:continue
 col,row=entry['cell']
 x,y=round(col*w/8),round(row*h/8)
 width,height=round((col+1)*w/8)-x,round((row+1)*h/8)-y
 if 'contentCrop' in entry:
  # These bounds isolate the original artwork from label fragments at the top of its atlas cell.
  # Apply BEFORE fitting: otherwise those fragments shrink and displace the visible item.
  left,top,cw,ch=entry['contentCrop']
  assert left>=0 and top>=0 and cw>0 and ch>0 and left+cw<=width and top+ch<=height
  x+=left;y+=top;width=cw;height=ch
 resolution=128 if name=='mod_badge' else 32
 out=ASSET/('textures/gui' if name=='mod_badge' else 'textures/item')/(name+'.png')
 subprocess.run(['magick',str(ATLAS),'-crop',f'{width}x{height}+{x}+{y}','+repage','-channel','A','-threshold','35%','+channel','-trim','+repage','-filter','Point','-resize','24x24','-gravity','center','-background','none','-extent','32x32','-channel','A','-threshold','35%','+channel','-dither','None','-colors','20','-filter','Point','-resize',f'{resolution}x{resolution}','-strip','PNG32:'+str(out)],check=True)
 if name!='mod_badge':
  wiki=ROOT/'docs/wiki/assets/icons'/(name+'.png')
  if wiki.exists():wiki.write_bytes(out.read_bytes())
 exported+=1
print('Exported',exported,'icons')
if any(name.startswith('damaged_cybernetic_part_tier_') for name in selected):
 report=[]
 for tier in range(1,6):
  out=ASSET/'textures/item'/f'damaged_cybernetic_part_tier_{tier}.png'
  with Image.open(out) as image:
   assert image.mode=='RGBA' and image.size==(32,32)
   bounds=image.getchannel('A').getbbox()
   assert bounds==(4,5,28,26),(out.name,bounds)
   pixels=[image.getpixel((x,y)) for y in range(32) for x in range(32)]
   assert {p[3] for p in pixels}<={0,255}
   colors=len({p for p in pixels if p[3]})
  report.append({'tier':tier,'canvas':[32,32],'bounds':bounds,'binaryAlpha':True,'opaqueColors':colors,'sha256':hashlib.sha256(out.read_bytes()).hexdigest()})
 Path(__file__).with_name('damaged-parts-export-report.json').write_text(json.dumps({'source':'atlas.png','sourceArtworkChanged':False,'pixelFilter':'Point','sprites':report},indent=2)+'\n')
 print('Audited five centered salvage sprites: matching 24x21 visible bounds, binary alpha.')
