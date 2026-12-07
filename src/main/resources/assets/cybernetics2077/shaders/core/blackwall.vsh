#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float NetTime;
uniform float Mode;
uniform float Nearness;
uniform vec3 Eye;
out vec2 worldUV;
out vec4 tint;
out vec3 worldPoint;
void main(){
  vec3 p=Position;
  if(Mode<1.5){
    float a=sin(p.x*.062+NetTime*.14)+.48*sin(p.y*.09-p.x*.028+NetTime*.23);
    p.z+=a*(.32+.19*sin(p.x*.11+NetTime*.18));
    p.z+=.12*sin(p.y*.3+NetTime*.2);
    if(Mode>.5)p.z+=Eye.z>128.?.035:-.035;
  }
  worldUV=UV0;worldPoint=p;tint=Color;
  gl_Position=ProjMat*ModelViewMat*vec4(p,1.0);
}
