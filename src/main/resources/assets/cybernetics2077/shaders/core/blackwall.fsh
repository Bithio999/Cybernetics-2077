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
out vec4 fragColor;
float hash(float n){float p=fract(n*.1031);p*=p+33.33;p*=p+p;return fract(p);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);float n=i.x+i.y*37.;return mix(mix(hash(n),hash(n+1.),f.x),mix(hash(n+37.),hash(n+38.),f.x),f.y);}
float filament(float x,float scale,float width){float p=x*scale;float aa=max(fwidth(p),.001);float sharp=1.-smoothstep(width,width+aa*.5,abs(fract(p)-.5));return mix(sharp,width*2.,smoothstep(.45,.95,aa));}
float platform(vec2 p){
 float v=1.-step(34.,length(p));
 v=max(v,(1.-step(8.,abs(p.x)))*step(-40.,p.y)*(1.-step(280.,p.y)));
 v=max(v,(1.-step(44.,abs(p.x)))*step(104.,p.y)*(1.-step(144.,p.y)));
 v=max(v,1.-step(42.,length(p-vec2(0,240))));
 for(int i=0;i<3;i++){vec2 at=i==0?vec2(-24,24):i==1?vec2(24,52):vec2(-24,82);v=max(v,(1.-step(9.,abs(p.x-at.x)))*(1.-step(9.,abs(p.y-at.y))));v=max(v,(1.-step(abs(at.x),abs(p.x)))*(1.-step(3.,abs(p.y-at.y))));}
 v=max(v,(1.-step(58.,abs(p.x)))*(1.-step(3.,abs(p.y-240.))));
 v=max(v,(1.-step(10.,abs(abs(p.x)-54.)))*(1.-step(12.,abs(p.y-240.))));
 return v;
}
void main(){
 float time=NetTime;
 if(Mode>2.5&&Mode<3.5){float distanceFog=exp(-length(worldPoint-Eye)*.004);float pulse=.6+.4*sin(worldPoint.y*.3-NetTime*.7);vec3 hue=Signal<.5?vec3(.2,.65,.8):Signal<1.5?vec3(.8,.52,.18):vec3(.8,.12,.3);float lum=max(max(tint.r,tint.g),tint.b);fragColor=vec4(hue*lum*distanceFog*pulse,tint.a)*ColorModulator;return;}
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
 // A woven curtain: slow folds, independently moving wisps and fine, persistent vertical threads.
 float fold=.25*sin(x*.095+time*.09)+.10*sin(y*.025-x*.035-time*.10);
 float flow=y+fold*7.+time*(.4+.15*sin(x*.03));
 float strand=filament(x+fold*.03,7.4,.055);
 float hair=filament(x+fold*.012,19.8,.017);
 float cells=floor(x*7.4);
 float heightNoise=noise(vec2(cells*.13,flow*.13));
 float gap=smoothstep(.17,.37,heightNoise);
 float ribs=.5+.5*sin(x*.032+noise(vec2(x*.014,flow*.01))*4.+time*.035);
 float wave=pow(.5+.5*sin(flow*.17+noise(vec2(x*.04,flow*.04))*6.),7.);
 float folds=pow(abs(fold),3.);
 float body=.03+.12*noise(vec2(x*.045,flow*.028));
 float lines=(strand*.68+hair*.14)*gap*(.35+heightNoise);
 float sparks=pow(noise(vec2(cells*.8,floor(flow*2.4))),42.)*strand;
 float bloom=wave*(.20+.8*folds)*gap;
 float contactSpot=exp(-pow(x/5.,2.)-pow((y-3.2)/5.,2.));
 float cool=max(.4*(1.-smoothstep(2.,25.,abs(x)))+wave*.45,Contact*contactSpot);
 vec3 red=vec3(.74,.008,.105),pink=vec3(1.0,.065,.38),blue=vec3(.035,.14,.34);
 vec3 thread=mix(red,mix(blue,pink,ribs),.7);
 thread=mix(thread,vec3(.32,.68,.85),clamp(cool,0.,.9));
 vec3 c=thread*(body+lines*.68)+pink*bloom*.14; c*=.8+.2*Nearness;
 c+=vec3(.85,.40,.63)*sparks*.05;
 // Sparse horizontal packet seams: the vertical field remains dominant.
 float seam=pow(.5+.5*sin(y*.31+noise(vec2(x*.035,time*.08))*5.),24.);
 c+=vec3(.32,.022,.11)*seam*strand*.4;
 float sweep=exp(-pow((y-3.2-Contact*2.)/.085,2.))*Contact*contactSpot;
 c+=vec3(1.,.025,.08)*sweep*2.;
 float veil=.5+.5*noise(vec2(x*.1,flow*.04));
 if(Mode<.5){fragColor=vec4(c*.68, .96)*tint*ColorModulator;}
 else{float glow=max(lines*.18+bloom*.38+sparks*.15,0.);fragColor=vec4(c*(.16+glow)+vec3(.36,.012,.08)*sweep,clamp(glow,.02,.5))*tint*ColorModulator;}
}
