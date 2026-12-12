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
float sqr(float x){return x*x;}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);float n=i.x+i.y*71.;return mix(mix(seed(n),seed(n+1.),f.x),mix(seed(n+71.),seed(n+72.),f.x),f.y);}
void main(){
 vec3 p=Position;pressure=0.;recoil=0.;
 if(Mode>6.5){
  // The first-person crossing is a near-plane view of the same fibres.
  vec2 onWall=UV0*vec2(Eye.z-128.,abs(Eye.z-128.))/vec2(ProjMat[0][0],ProjMat[1][1]);
  worldPoint=vec3(Eye.xy+onWall,128.);
  worldUV=worldPoint.xy;
  tint=Color;
  gl_Position=vec4(Position.xy,-.9999,1.);
  return;
 }
 if(Mode<1.5||Mode>5.5){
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
   vec2 center=vec2(side*mix(24.,41.,seed(id)),mix(11.,32.,seed(id+4.)));
   if(i==3)center=vec2(mix(-9.,9.,seed(id)),mix(32.,44.,seed(id+4.)));
   center+=vec2(side*(phase-.35)*11.,sin(phase*4.2)*2.);
   vec2 d=rest-center;
   float tilt=side*mix(.25,.65,seed(id+8.));
   d=mat2(cos(tilt),-sin(tilt),sin(tilt),cos(tilt))*d;
   vec2 q=d/vec2(mix(15.,23.,seed(id+2.)),mix(10.,15.,seed(id+3.)));
   // Inward waist and uneven rim split the crest into overlapping scalloped fingers.
   q.y+=.17*sin(q.x*3.7+phase*4.)+.08*sin(q.x*7.-phase*5.);
   float radius=length(q),body=exp(-dot(q,q)*1.4);
   float crest=exp(-sqr((q.y+.22+q.x*q.x*.22)/.28))*exp(-q.x*q.x*1.5);
   float buckles=sin(q.y*13.-phase*8.+q.x*2.)*.5+.5;
   float ridges=crest*(.45+.55*buckles);
   float lip=exp(-sqr((radius-.94-phase*.16)/.20));
   float depth=(body*5.6+ridges*2.1-lip*.65)*envelope;
   depth-=body*release*.8;
   // A curled lip displaces both tangentially and in depth; it turns back on itself
   // before relaxing. The surrounding beaded sheet follows the fold continuously.
   float lipBand=exp(-q.x*q.x*1.3-sqr((q.y+.18)/.48));
   float roll=q.y*5.6+phase*3.;
   offset.y+=lipBand*envelope*sin(roll)*1.7;
   offset.z+=lipBand*envelope*cos(roll)*1.5;
   // Broad front with travelling corrugations that break along the rim.
   float ripple=sin(q.y*16.+q.x*1.8-phase*12.+field.x*3.);
   offset.z-=depth+envelope*(body*ripple*.63+lip*.29*sin(phase*15.+q.x*6.));
   offset.y+=envelope*body*.29*ripple;

   offset.x+=side*body*envelope*(.8+phase*1.2);
   offset.y+=body*envelope*sin(phase*5.-.7)*1.2+crest*envelope*.4;
   float tail=exp(-sqr((q.y-.17*ripple)*1.6)-sqr((q.x+.42)*.66));
   pressure+=(body*(.58+.12*ripple)+ridges*.38+tail*.28)*envelope;
   // Release ripples lag the moving shoulder and decay into short windward streaks.
   recoil+=lip*release*max(0.,.23-q.x*.28+field.x*.47);
  }
  p+=offset*free;
  pressure*=free;recoil*=free;
  // Shed a second, sparse veil of light above the moving folds. The silicon
  // ribs remain registered at the bottom and in the safe crossing corridor.
  float side=Eye.z>128.?1.:-1.;
  if(Mode>5.5){
    float id=seed(rest.x+rest.y*17.);
    float age=fract(id*50.+NetTime*(.18+.4*id));
    float lit=smoothstep(.025,.58,pressure+recoil*.5);
    float fade=sin(age*3.141593);
    p+=vec3((id-.48)*9.,1.+id*5.,side*(.55+id*4.))*age;
    p.z+=side*.13;
    float size=(.012+id*.047)*(.5+lit)*fade;
    p.x+=UV0.x*size*(1.+lit*3.);
    p.y+=UV0.y*size;
    pressure=lit*fade*(.65+id);
    recoil=id;
  }else if(Mode>.5){
    float drift=.23+.17*sin(.7*rest.y+.21*rest.x+NetTime*1.2);
    p.z+=side*(.028+drift*(1.9*pressure+recoil));
    p.x+=pressure*.39*sin(rest.y*1.3+NetTime*.8);
    p.y+=pressure*drift;
  }
 }
 worldUV=UV0;worldPoint=p;tint=Color;
 gl_Position=ProjMat*ModelViewMat*vec4(p,1.);
 if(Mode>4.5&&Mode<5.5){
    gl_Position=ProjMat*vec4(mat3(ModelViewMat)*p,1.);
    gl_Position.z=gl_Position.w*.99999;
 }
}
