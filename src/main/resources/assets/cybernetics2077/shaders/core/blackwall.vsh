#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float NetTime;
uniform float Mode;
uniform float Contact;
uniform vec3 Eye;
out vec2 worldUV;
out vec4 tint;
out vec3 worldPoint;
out float pressure;
out float recoil;
float seed(float n){return fract(sin(n*127.1+311.7)*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);float n=i.x+i.y*71.;return mix(mix(seed(n),seed(n+1.),f.x),mix(seed(n+71.),seed(n+72.),f.x),f.y);}
void main(){
 vec3 p=Position;pressure=0.;recoil=0.;
 if(Mode<1.5){
  vec2 rest=vec2(p.x,p.y-96.);
  // A world-anchored calm crossing corridor: no swell can chase the observer or obscure touch.
  float free=1.-(1.-smoothstep(12.,22.,abs(rest.x)))*(1.-smoothstep(19.,32.,rest.y));
  free*=smoothstep(0.,2.5,rest.y);
  vec3 offset=vec3(0.);
  // Counter-propagating folds, locally accelerated by a slowly evolving flow field.
  vec2 field=vec2(noise(rest*.045+vec2(NetTime*.026,-NetTime*.018)),noise(rest*.06+vec2(-NetTime*.019,NetTime*.021)))-.5;
  float diagonal=rest.x*.14+rest.y*.11+field.x*3.+NetTime*.29;
  float opposed=rest.x*.095-rest.y*.19+field.y*2.4-NetTime*.37;
  float carrier=sin(diagonal)*.65+sin(opposed)*.42;
  offset.z=carrier;
  offset.xy=vec2(sin(opposed)*.20,cos(diagonal)*.24);
  // Each event has its own lifetime/side/tilt. A shoulder pushes, buckles into ridges,
  // rolls sideways and recoils. It is not a single Gaussian stretched along depth.
  for(int i=0;i<4;i++){
   float lane=float(i),period=16.7+lane*4.13;
   float clock=(NetTime+lane*7.19)/period,cycle=floor(clock),phase=fract(clock);
   float id=cycle+lane*73.;
   float rise=smoothstep(.05,.25,phase),fall=1.-smoothstep(.44,.96,phase);
   float envelope=rise*fall;
   float release=smoothstep(.42,.62,phase)*(1.-smoothstep(.72,.99,phase));
   float side=mod(lane,2.)<.5?-1.:1.;
   vec2 center=vec2(side*mix(27.,47.,seed(id)),mix(22.,47.,seed(id+4.)));
   if(i==3)center=vec2(mix(-9.,9.,seed(id)),mix(51.,65.,seed(id+4.)));
   center+=vec2(side*(phase-.35)*5.,sin(phase*4.2)*2.);
   vec2 d=rest-center;
   float tilt=side*mix(.25,.65,seed(id+8.));
   d=mat2(cos(tilt),-sin(tilt),sin(tilt),cos(tilt))*d;
   vec2 q=d/vec2(mix(11.,16.,seed(id+2.)),mix(7.,11.,seed(id+3.)));
   // Inward waist and uneven rim split the crest into overlapping scalloped fingers.
   q.y+=.17*sin(q.x*3.7+phase*4.)+.08*sin(q.x*7.-phase*5.);
   float radius=length(q),body=exp(-dot(q,q)*1.4);
   float crest=exp(-pow((q.y+.22+q.x*q.x*.22)/.28,2.))*exp(-q.x*q.x*1.5);
   float buckles=sin(q.y*13.-phase*8.+q.x*2.)*.5+.5;
   float ridges=crest*(.45+.55*buckles);
   float lip=exp(-pow((radius-.94-phase*.16)/.20,2.));
   float depth=(body*5.6+ridges*2.1-lip*.65)*envelope;
   depth-=body*release*.8;
   // A curled lip displaces both tangentially and in depth; it turns back on itself
   // before relaxing. The surrounding beaded sheet follows the fold continuously.
   float lipBand=exp(-q.x*q.x*1.3-pow((q.y+.18)/.48,2.));
   float roll=q.y*5.6+phase*3.;
   offset.y+=lipBand*envelope*sin(roll)*1.7;
   offset.z+=lipBand*envelope*cos(roll)*1.5;
   offset.z-=depth;
   offset.x+=side*body*envelope*(.8+phase*1.2);
   offset.y+=body*envelope*sin(phase*5.-.7)*1.2+crest*envelope*.4;
   pressure+=(body*.7+ridges*.8)*envelope;
   recoil+=lip*release;
  }
  p+=offset*free;
  pressure*=free;recoil*=free;
  // Crossing contact stays separate from pressure events.
  float hand=exp(-pow(p.x/5.,2.)-pow((p.y-99.)/4.,2.))*Contact;
  p.z=mix(p.z,128.,hand*.9);
  if(Mode>.5)p.z+=Eye.z>128.?.025:-.025;
 }
 worldUV=UV0;worldPoint=p;tint=Color;
 gl_Position=ProjMat*ModelViewMat*vec4(p,1.);
}
