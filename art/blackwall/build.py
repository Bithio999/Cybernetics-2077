"""Original Net props, pixel inventory sprites and synthesized ambience. No game audio is copied."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,math,wave,subprocess
import numpy as np
R=Path(__file__).resolve().parents[2];A=R/'src/main/resources/assets/cybernetics2077'
colors={'terminal':('#08151d','#63bac8'),'relay':('#0d1720','#b6589a'),'core':('#100d18','#e95185')}
for kind,(bg,accent) in colors.items():
 im=Image.new('RGB',(32,32),bg);d=ImageDraw.Draw(im)
 for x in [0,1,30,31]:d.line((x,0,x,31),fill='#253746')
 for y in [0,1,30,31]:d.line((0,y,31,y),fill='#253746')
 d.rectangle((4,5,27,23),fill='#020709',outline=accent,width=1)
 for x in range(7,26,3):
  d.line((x,8,x,20-(x%4)),fill=accent)
 d.rectangle((6,26,12,27),fill=accent);d.rectangle((22,26,25,27),fill=accent)
 im.save(A/'textures/block'/('net_'+kind+'.png'))
for name,kind in [('neural_access_terminal','terminal'),('net_relay','relay'),('archive_core','core')]:
 texture='cybernetics2077:block/net_'+kind
 elements=[]
 def box(a,b,tex=texture):elements.append({'from':a,'to':b,'faces':{f:{'texture':'#surface'} for f in ['up','down','north','south','east','west']}})
 box([1,0,1],[15,2,15]);box([3,2,4],[13,9,13]);box([1,9,2],[15,11,15]);box([2,11,9],[14,16,13]);box([3,11,8],[13,15,9]);box([2,10,2],[14,11,7])
 (A/'models/block'/f'{name}.json').write_text(json.dumps({'textures':{'surface':texture,'particle':texture},'elements':elements},indent=2)+'\n')
 (A/'blockstates'/f'{name}.json').write_text(json.dumps({'variants':{f'facing={d}':{'model':f'cybernetics2077:block/{name}','y':a} for d,a in [('north',0),('east',90),('south',180),('west',270)]}},indent=2)+'\n')
for name in ['neural_access_terminal','rogue_ai_fragment']:
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 if name=='neural_access_terminal':
  d.polygon([(5,22),(24,22),(28,27),(3,27)],fill='#344c5a');d.rectangle((7,16,24,22),fill='#162b37');d.polygon([(8,5),(24,5),(25,17),(7,17)],fill='#526d77');d.rectangle((10,7,22,14),fill='#07131c');d.line([(11,12),(13,9),(16,12),(20,8)],fill='#69b3c1',width=1);d.rectangle((10,20,20,21),fill='#69b3c1')
 else:
  d.polygon([(16,3),(27,13),(22,27),(9,28),(4,14)],fill='#284b60');d.polygon([(16,6),(24,14),(20,24),(11,25),(7,14)],fill='#8b548a');d.line([(16,6),(16,15),(24,14)],fill='#98c5d0');d.line([(7,14),(16,15),(11,25)],fill='#98c5d0');d.line([(16,15),(20,24)],fill='#dd7ba3');d.rectangle((14,12,18,17),fill='#102333')
 im.save(A/'textures/item'/f'{name}.png');(R/'docs/wiki/assets/icons').mkdir(parents=True,exist_ok=True);im.save(R/'docs/wiki/assets/icons'/f'{name}.png')
 (A/'models/item'/f'{name}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'cybernetics2077:item/{name}'}},indent=2)+'\n')
# A periodic low-frequency sound bed, informed by the supplied ambience's spectral character.
SR=22050;DURATION=32;n=SR*DURATION;f=np.fft.rfftfreq(n,1/SR);rng=np.random.default_rng(2077)
amp=np.zeros(len(f));mask=(f>24)&(f<650);amp[mask]=(1/f[mask]**.6)*np.exp(-f[mask]/280)
for hz,gain,width in [(42,5,2.8),(53,2,4),(107,.5,7),(171,.7,10),(374,.25,16)]:amp+=gain*np.exp(-.5*((f-hz)/width)**2)*.02
spectrum=amp*(rng.normal(size=len(f))+1j*rng.normal(size=len(f)));s=np.fft.irfft(spectrum,n);s/=np.sqrt(np.mean(s*s));t=np.arange(n)/SR
s*=.042*(.8+.13*np.sin(2*np.pi*t*3/DURATION)+.1*np.sin(2*np.pi*t*7/DURATION+.4));s=np.clip(s,-.25,.25)
WORK=R/'art/blackwall';WORK.mkdir(exist_ok=True)
for name,data in [('blackwall_ambience',s),('blackwall_breach',None)]:
 if data is None:
  q=np.arange(SR*5)/SR;env=np.sin(np.pi*q/5)**1.5
  noise=rng.normal(size=len(q));z=np.fft.rfft(noise);hz=np.fft.rfftfreq(len(noise),1/SR);z*=np.exp(-hz/900);noise=np.fft.irfft(z);noise/=np.sqrt(np.mean(noise*noise))
  data=(.022*noise+.05*np.sin(2*np.pi*(43*q+8*q*q))+.009*np.sin(2*np.pi*(180*q+35*q*q)))*env
 wav=WORK/(name+'.wav')
 with wave.open(str(wav),'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(SR);w.writeframes((data*32767).astype('<i2').tobytes())
 subprocess.run(['ffmpeg','-v','error','-y','-i',str(wav),'-c:a','libvorbis','-q:a','4',str(A/'sounds'/(name+'.ogg'))],check=True);wav.unlink()
p=A/'sounds.json';sounds=json.loads(p.read_text()) if p.exists() else {}
for name in ['blackwall_ambience','blackwall_breach']:sounds[name]={'subtitle':'subtitles.cybernetics2077.'+name,'sounds':[{'name':'cybernetics2077:'+name,'stream':False}]}
p.write_text(json.dumps(sounds,indent=2)+'\n')
p=A/'lang/en_us.json';lang=json.loads(p.read_text());lang.update({'block.cybernetics2077.neural_access_terminal':'Neural Access Terminal','item.cybernetics2077.neural_access_terminal':'Neural Access Terminal','block.cybernetics2077.net_relay':'Authentication Relay','block.cybernetics2077.archive_core':'PALINODE Archive','item.cybernetics2077.rogue_ai_fragment':'PALINODE Cipher','entity.cybernetics2077.neural_body':'Linked Body','entity.cybernetics2077.palinode':'PALINODE','key.cybernetics2077.net_uplink':'Neural Uplink','subtitles.cybernetics2077.blackwall_ambience':'Blackwall resonates','subtitles.cybernetics2077.blackwall_breach':'Blackwall handshake builds'})
p.write_text(json.dumps(lang,indent=2,ensure_ascii=False)+'\n')
recipe=R/'src/main/resources/data/cybernetics2077/recipe/neural_access_terminal.json';recipe.write_text(json.dumps({'type':'minecraft:crafting_shaped','pattern':['CCC','ROR','III'],'key':{'C':{'item':'minecraft:copper_ingot'},'R':{'item':'minecraft:redstone'},'O':{'item':'minecraft:observer'},'I':{'item':'minecraft:iron_ingot'}},'result':{'id':'cybernetics2077:neural_access_terminal','count':1}},indent=2)+'\n')
loot=R/'src/main/resources/data/cybernetics2077/loot_table/blocks/neural_access_terminal.json';loot.write_text(json.dumps({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'cybernetics2077:neural_access_terminal'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]},indent=2)+'\n')
print('Original Net props, pixel sprites, low-frequency 32-second loop and 5-second breach sound exported.')
