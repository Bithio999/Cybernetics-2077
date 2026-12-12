#version 150
uniform float FieldTime;
uniform float Wave;
uniform vec3 Wake;
in vec2 uv;
in vec4 code;
out vec4 fragColor;

float hash(float x){
    x=fract(x*.1031);
    x*=x+33.33;
    return fract(x*(x+x));
}
float ink(float d, float w){
    return 1.-smoothstep(w,w+max(fwidth(d),.001),abs(d));
}
float bands(float x, float width){
    float aa=max(fwidth(x),.002);
    float d=abs(fract(x)-.5);
    return mix(1.-smoothstep(width,width+aa*.55,d),width*2.,smoothstep(.32,.92,aa));
}

vec4 surge(){
    float t=FieldTime, x=uv.x, y=uv.y;
    if(code.b>.5){
        float drift=x*(Wake.z-1.);
        float flow=y+.18*sin(drift*1.84-t*4.+y*2.);
        float strand=bands(flow*3.,.028);
        float pulses=pow(fract(drift*.3-t*.82+hash(floor(flow*3.))),4.);
        float fade=smoothstep(0.,.18,x)*(1.-smoothstep(.78,1.,x));
        float energy=strand*(.33+.65*pulses)+.32*exp(-y*4.);
        return vec4(.25,.88,1.,fade*energy);
    }
    float activeWake=smoothstep(-.5,.6,Wake.z)*(1.-smoothstep(6.65,7.2,Wake.z));
    // Distance to the two flanks and the lintel of the real aperture.
    vec2 edge=vec2(abs(x-Wake.x)-1.5,y-Wake.y);
    float dist=length(max(edge,vec2(0.)))+min(max(edge.x,edge.y),0.);
    float spill=activeWake*exp(-abs(dist)*1.36);
    float bend=spill*(1.1+.15*sin(y*4.-t*6.));
    float u=x-sign(x-Wake.x)*bend;
    float sweep=y-bend*.93+.33*sin(u*.88-t*2.3)+.13*sin(u*1.56+y*1.2+t*3.6);
    float row=floor(sweep*6.);
    float seed=hash(row+213.);
    float warp=sweep*5.+.25*sin(u*1.6-t*2.);
    float current=bands(warp,.039);
    float packets=fract(u*.15+t*(.49+seed*.9)+seed*14.);
    float stream=pow(packets,6.)*current;
    float line=bands(sweep*1.57,.012);
    float crest=exp(-abs(sweep-4.7)*2.9);
    float trail=exp(-abs(y-.18)*2.8);
    // Staggered fragments peel away above the crest. Keep the middle see-through.
    float col=floor(u*7.);
    float bit=hash(col+floor((y-t*1.8)*10.)*72.);
    float tear=hash(floor(u*3.)+37.)*.53;
    float top=5.37+tear+.28*sin(u*1.67-t*2.2);
    float fringe=1.-smoothstep(top-.49,top+.15,y);
    float debris=step(.84,bit)*bands(u*7.,.3)*bands((y-t*1.8)*10.,.32);
    float signal=.24+.24*current+.38*line+.86*stream+.48*crest+.48*trail+.44*debris;
    vec3 hue=code.r>.5?vec3(1.,.53,.08):vec3(1.,.026,.154);
    vec3 color=hue*(.76+signal*.37)+vec3(.5,.74,.95)*max(0.,signal-.9);
    float opacity=clamp(fringe*signal+debris*.66,.0,.92);
    // A bright, continuous cool edge and lighter threads combed up the sides of the opening.
    float rim=activeWake*ink(dist,.021)*(.48+.52*current);
    float threads=bands(dist*4.5-.68*t,.055)*spill;
    float run=pow(.5+.5*cos(y*3.+abs(x-Wake.x)*2.6-t*5.),4.);
    color=mix(color,vec3(.08,.84,1.),min(1.,spill*1.14+threads));
    color+=vec3(.8,.95,1.)*(rim+.39*threads+.37*run*spill);
    opacity=max(opacity,max(rim,spill*(.4+.48*run)));
    return vec4(color,opacity);
}

vec4 gate(){
    float t=FieldTime, x=abs(uv.x), y=uv.y;
    int state=int(round(code.r*255./70.));
    bool locked=state==0;
    float pulse=.5+.5*sin(t*12.);
    vec3 hue=locked?vec3(1.,.04,.18):state==2?vec3(1.,.55,.10):
        state==3?vec3(.58,.76,1.):vec3(.06,1.,.87);
    if(code.b>.5){
        float d=-y-1.;
        float hatch=bands((d+x*.42)*3.-t*1.4,.095);
        float edge=ink(d-.54,.033)+hatch*step(1.87,x)*.72;
        return vec4(hue*(.72+edge*.4),clamp(edge+.24*exp(-d*1.86),0.,1.));
    }
    float corner=max(x-2.55,y-4.10);
    float bevel=max(corner,(x+y-6.37)*.707);
    float strip=ink(bevel,.033);
    float aura=exp(-abs(bevel)*7.6);
    float rail=ink(x-2.73,.056)*step(.96,y)*step(y,3.92)*bands(y*3.4,.35);
    float meter=ink(y-4.23,.055)*step(x,2.3)*bands(x*4.8,.36);
    float charged=step(x,2.3*code.g);
    float lit=strip+.56*rail+meter*(.2+.8*charged);
    float alpha=clamp(lit+.52*aura,0.,1.);
    vec3 color=hue*(.79+.23*lit)+lit*vec3(.14,.22,.25);
    // Sliding chevrons are tucked into the jambs. The open sightline stays clear.
    float notch=abs(fract((y-1.18)*.77)-.5);
    float arrow=ink(x-2.1-notch*.56,.037)*step(.55,y)*step(y,3.5)*step(notch,.35);
    if(locked){
        float inside=step(x,2.5)*step(y,4.);
        float shutter=x+.77*abs(y-2.);
        float rib=bands(shutter*1.7,.034);
        float dash=bands(y*13.,.072)*step(.52,hash(floor(y*13.)));
        float band=pow(.5+.5*cos(y*1.57+t*3.2),18.);
        float mark=ink(x-abs(y-2.),.056)*step(max(x,abs(y-2.)),.42);
        float outline=ink(x+abs(y-2.)-.95,.032);
        float badge=1.-smoothstep(.91,.99,shutter);
        float field=.27+.36*rib+.12*dash+.35*band;
        color=mix(color,vec3(.12,.02,.073),badge);
        color+=hue*inside*(.45*rib+.33*band)+vec3(1.,.66,.63)*(mark+outline);
        alpha=max(alpha,inside*clamp(field+badge+.7*outline,0.,.97));
    }else{
        float light=state==2?.6+.4*pulse:.74+.26*sin(6.*y+t*4.);
        alpha=max(alpha,arrow*light);
        color+=hue*arrow;
        if(state==3){
            float hold=ink(x-2.39,.023)*step(y,3.94);
            alpha=max(alpha,hold);
        }
    }
    return vec4(color,alpha);
}
void main(){
    fragColor=Wave>.5?surge():gate();
}
