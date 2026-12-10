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
float seed(float n){return fract(sin(n*127.1+311.7)*43758.5453);}
void main(){
 vec3 p=Position;pressure=0.;
 if(Mode<1.5){
  // Independent swell fronts: rapid pressure, asymmetric fingers, then a slow recoil.
  for(int i=0;i<3;i++){
   float clock=(NetTime+float(i)*5.1)/15.,cycle=floor(clock),phase=fract(clock);
   float id=cycle+float(i)*47.;
   vec2 center=vec2(mix(-29.,29.,seed(id)),mix(8.,27.,seed(id+5.)));
   center.x+=sin(phase*3.14)*3.;
   vec2 d=(p.xy-vec2(center.x,96.+center.y))/vec2(7.+seed(id+2.)*5.,5.+phase*4.);
   float hold=smoothstep(.04,.28,phase)*(1.-smoothstep(.46,.99,phase));
   float mass=exp(-dot(d,d)*1.4);
   // Uneven secondary lobes keep the silhouette from reading as a uniform sine wave.
   vec2 finger=d-vec2(.65,-.35);mass+=.4*exp(-dot(finger,finger)*4.5);
   float wave=mass*hold;pressure+=wave;
   p.z-=wave*(6.+seed(id+8.)*3.);
  }
  float seam=sin(p.x*.07+NetTime*.34)+.5*sin(p.y*.12-p.x*.045-NetTime*.45);
  p.z+=seam*.6;
  p.x+=.18*sin(p.y*.18+NetTime*.6);
  float hand=exp(-pow(p.x/5.,2.)-pow((p.y-99.)/4.,2.))*Contact;
  p.z=mix(p.z,128.,hand*.9);
  if(Mode>.5)p.z+=Eye.z>128.?.035:-.035;
 }
 worldUV=UV0;worldPoint=p;tint=Color;
 gl_Position=ProjMat*ModelViewMat*vec4(p,1.);
}
