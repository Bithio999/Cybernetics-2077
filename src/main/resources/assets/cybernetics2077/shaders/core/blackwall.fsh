#version 150
uniform float NetTime;
uniform float Signal;
uniform float Mode;
uniform float Nearness;
uniform float Contact;
uniform vec3 Eye;
uniform vec4 ColorModulator;
in vec2 worldUV;
in vec4 tint;
in vec3 worldPoint;
in float pressure;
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
 vec2 p=worldUV;
 float x=p.x,y=p.y-96.;
 float fold=.7*sin(x*.08+time*.34)+.28*sin(y*.13-x*.05-time*.55);
 float flow=y+fold*2.8-time*(1.4+.4*sin(x*.05));
 float drift=.16*sin(flow*.26+time*.5)+pressure*.38;
 float strand=filament(x+drift,6.8,.055);
 float hair=filament(x+drift*.6,19.2,.022);
 float cells=floor((x+drift)*6.8);
 float grain=noise(vec2(cells*.15,flow*.23));
 float gap=smoothstep(.16,.43,grain);
 float stitch=.65+.35*sin(flow*7.+cells*.2);
 float lines=(strand*.78+hair*.22)*gap*stitch;
 float ribbon=pow(.5+.5*sin(flow*.19+noise(vec2(x*.035,flow*.035))*5.),8.);
 float tension=clamp(pressure,0.,1.4);
 float spark=pow(noise(vec2(cells*.7,floor(flow*3.))),24.)*strand;
 vec3 red=vec3(.86,.012,.12),violet=vec3(.65,.04,.42),blue=vec3(.05,.20,.48);
 float sweep=.5+.5*sin(x*.065+flow*.04+time*.31);
 vec3 threads=mix(red,violet,sweep*.65);
 threads=mix(threads,blue,(.2+.25*sweep)*smoothstep(.12,.85,grain));
 threads=mix(threads,vec3(.9,.49,.85),clamp(tension*.45,0.,.65));
 vec3 c=threads*(.025+lines*(.8+tension*2.2)+ribbon*.10);
 c+=vec3(.95,.30,.62)*lines*pow(tension,2.)*.45;
 c+=vec3(.85,.52,.88)*spark*(.15+tension);
 float spot=exp(-pow(x/5.,2.)-pow((y-3.2)/5.,2.));
 float contact=exp(-pow((y-3.2-Contact*2.)/.085,2.))*Contact*spot;
 c+=vec3(1.,.04,.14)*contact*2.;
 if(Mode<.5)fragColor=vec4(c*.85,.96)*tint*ColorModulator;
 else{float glow=lines*(.12+tension*.22)+spark*.2;fragColor=vec4(c*(.2+glow)+vec3(.4,.01,.08)*contact,clamp(glow,.015,.65))*tint*ColorModulator;}
}
