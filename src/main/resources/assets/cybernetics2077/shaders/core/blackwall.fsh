#version 150
uniform float NetTime;
uniform float Signal;
uniform float Mode;
uniform float Contact;
uniform vec3 Eye;
uniform vec4 ColorModulator;
in vec2 worldUV;
in vec4 tint;
in vec3 worldPoint;
in float pressure;
in float recoil;
out vec4 fragColor;
float hash(float n){float p=fract(n*.1031);p*=p+33.33;p*=p+p;return fract(p);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);float n=i.x+i.y*37.;return mix(mix(hash(n),hash(n+1.),f.x),mix(hash(n+37.),hash(n+38.),f.x),f.y);}
float filament(float x,float scale,float width){float p=x*scale;float aa=max(fwidth(p),.001);float sharp=1.-smoothstep(width,width+aa*.5,abs(fract(p)-.5));return mix(sharp,width*2.,smoothstep(.45,.95,aa));}
float platform(vec2 p){return step(abs(p.x),44.)*step(64.,p.y)*step(p.y,144.);}
void main(){
 float time=NetTime;
 if(Mode>2.5&&Mode<3.5){if(Signal<-.5&&worldPoint.z>144.||Signal>-.5&&worldPoint.z<196.)discard;float distanceFog=exp(-length(worldPoint-Eye)*.004);float pulse=.6+.4*sin(worldPoint.y*.3-NetTime*.7);vec3 hue=Signal<.5?vec3(.2,.65,.8):Signal<1.5?vec3(.8,.52,.18):vec3(.8,.12,.3);float lum=max(max(tint.r,tint.g),tint.b);fragColor=vec4(hue*lum*distanceFog*pulse,tint.a)*ColorModulator;return;}
 if(Mode>1.5){
  vec2 p=worldUV;
  if(Mode>3.5){if(length(p-vec2(0,240))>42.)discard;}else if(platform(p)<.5)discard;
  float proximity=exp(-abs(p.y-128.)/55.);
  vec2 q=p*3.;q.y+=.1*sin(p.x*.1+time*.18);
  vec2 id=floor(q),f=fract(q)-.5;
  float aa=max(length(fwidth(q)),.01);
  float dots=(1.-smoothstep(.035,.07+aa,length(f)))*(.25+.75*hash(id.x+id.y*51.));
  float coarse=max(filament(p.x,.0625,.015),filament(p.y,.0625,.015));
  float runs=exp(-pow(mod(p.y-time*1.7+hash(floor(p.x))*7.,22.)-11.,2.)*.8);
  float lum=dots*(.3+.7*noise(p*.07+vec2(0,time*.15)))+coarse*.055+runs*dots*.8;
  vec3 cold=vec3(.055,.38,.49),hot=vec3(.85,.018,.16);
  vec3 c=mix(cold,hot,max(proximity,step(128.,p.y)*.95))*lum;
  if(Mode>3.5)c=(Signal<.5?vec3(.08,.55,.7):Signal<1.5?vec3(.75,.4,.06):vec3(.8,.025,.2))*lum;
  float fog=exp(-length(worldPoint-Eye)*.003);
  fragColor=vec4(c*fog,clamp(lum,.02,.85))*tint*ColorModulator;return;
 }
 vec2 p=vec2(worldUV.x,worldUV.y-96.);
 // Fine fibres belong to the membrane. Independent local currents shear and curl them;
 // the texture never scrolls upward as one sheet.
 vec2 current=vec2(noise(p*.072+vec2(time*.037,-time*.029)),noise(p*.061+vec2(-time*.043,time*.024)))-.5;
 vec2 woven=p+current*vec2(1.8,2.5);
 float curl=sin(p.y*.29+current.y*4.+time*.41)*.11+sin(p.x*.23-p.y*.13-time*.27)*.08;
 float fibre=woven.x+curl;
 float strand=filament(fibre,6.8,.055),hair=filament(fibre+current.x*.1,19.2,.022);
 float cells=floor(fibre*6.8);
 float direction=noise(vec2(floor(p.x*.10)*.71,3.1))*2.-1.;
 float grain=noise(vec2(cells*.21,woven.y*.46+time*.38*direction));
 float gap=.22+.78*smoothstep(.14,.45,grain);
 // Beaded stitches, irregular horizontal wakelets and quiet spaces between bundles.
 float beads=filament(woven.y+current.x*.7,4.2,.15);
 float lines=(strand*.77+hair*.23)*gap*(.55+.45*beads);
 float wake=pow(.5+.5*sin(woven.y*.55+woven.x*.12+current.x*4.-time*.53),12.);
 float counterWake=pow(.5+.5*sin(woven.y*.31-woven.x*.17+current.y*3.+time*.39),16.);
 float tension=clamp(pressure,0.,1.6);
 vec3 n=normalize(cross(dFdx(worldPoint),dFdy(worldPoint)));
 float slope=1.-abs(n.z);
 float rim=pow(1.-abs(dot(n,normalize(Eye-worldPoint))),2.);
 float fleck=noise(vec2(cells*.63,woven.y*2.4)+vec2(time*.21,-time*.17));
 float sparks=pow(fleck,20.)*(strand+hair*.3);
 float sheen=(wake*.65+counterWake*.35)*(tension*.65+slope*1.1);
 float bands=noise(p*.032+vec2(time*.018,-time*.013));
 vec3 red=vec3(.68,.009,.085),violet=vec3(.62,.025,.34),blue=vec3(.055,.12,.43);
 vec3 threads=mix(red,violet,smoothstep(.24,.65,bands)*.85);
 threads=mix(threads,blue,smoothstep(.48,.72,bands)*.78);
 threads=mix(threads,vec3(.64,.12,.56),smoothstep(.12,.75,tension)*.72);
 threads=mix(threads,blue,clamp(slope*.6,0.,.5));
 vec3 c=threads*(.02+lines*(1.+tension*.85)+strand*sheen*.65);
 c+=vec3(.85,.12,.42)*strand*(wake+counterWake)*(.04+tension*.13);
 // Sparse cool/white rim glints distinguish folded crests from stretched red rubber.
 float glint=(sheen*.4+rim*tension*.22+recoil*.25)*smoothstep(.52,.83,fleck);
 c+=vec3(.72,.44,.84)*(lines*glint*2.2+sparks*(.4+tension*1.3));
 float spot=exp(-pow(p.x/5.,2.)-pow((p.y-3.2)/5.,2.));
 float contact=exp(-pow((p.y-3.2-Contact*2.)/.085,2.))*Contact*spot;
 c+=vec3(1.,.04,.14)*contact*2.;
 if(Mode<.5)fragColor=vec4(c,.97)*tint*ColorModulator;
 else{float glow=lines*(.14+tension*.17)+sparks*.25+glint*strand*.12;fragColor=vec4(c*(.25+glow)+vec3(.4,.01,.08)*contact,clamp(glow,.01,.60))*tint*ColorModulator;}
}
