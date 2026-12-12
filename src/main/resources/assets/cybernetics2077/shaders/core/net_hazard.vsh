#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float Wave;
uniform float FieldTime;
uniform vec3 Wake;
out vec2 uv;
out vec4 code;

void main(){
    uv=UV0;
    code=Color;
    vec3 p=Position;
    if(Wave>.5 && Color.b<.5){
        float t=FieldTime;
        float gap=abs(uv.x-Wake.x)-1.5;
        float curl=exp(-abs(gap)*1.8)*smoothstep(-.1,.7,Wake.z)*(1.-smoothstep(6.,7.,Wake.z));
        // The lip trails upstream while the outer sheet rolls over it.
        float fold=.24*sin(uv.x*1.39+uv.y*.57-t*4.)+.13*sin(uv.x*.56-uv.y*1.2+t*2.);
        p.z+=(fold-.68*curl*(1.-smoothstep(Wake.y-.3,Wake.y+1.,uv.y)))*(1.-curl*.55);
        p.y+=smoothstep(4.,6.,uv.y)*(.22*sin(uv.x*1.73-t*3.)+.28*sin(uv.x*.66+t*1.39));
    }
    gl_Position=ProjMat*ModelViewMat*vec4(p,1.);
}
