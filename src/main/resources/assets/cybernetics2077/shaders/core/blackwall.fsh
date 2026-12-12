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

float hash(float n){
    float p=fract(n*.1031);
    p*=p+33.33;
    return fract(p*(p+p));
}
float noise(vec2 p){
    vec2 i=floor(p), f=fract(p);
    f=f*f*(3.-2.*f);
    float n=i.x+i.y*37.;
    return mix(mix(hash(n),hash(n+1.),f.x),mix(hash(n+37.),hash(n+38.),f.x),f.y);
}
float bell(float u){return exp(-u*u);}
float filament(float x,float scale,float width){
    float p=x*scale, aa=max(fwidth(p),.001);
    float sharp=1.-smoothstep(width,width+aa*.5,abs(fract(p)-.5));
    return mix(sharp,width*2.,smoothstep(.45,.95,aa));
}
// Integrate narrow stripes over the pixel footprint at grazing angles.
float strip(float p,float w){
    float aa=max(fwidth(p),.001), d=abs(fract(p)-.5);
    float hi=min(w,d+.5*aa), lo=max(-w,d-.5*aa);
    return mix(max(hi-lo,0.)/aa,2.*w,smoothstep(.42,.95,aa));
}
vec3 sky(){
    vec3 ray=normalize(worldPoint);
    vec2 q=vec2(atan(ray.x,ray.z),asin(clamp(ray.y,-1.,1.)));
    float horizon=bell(ray.y*3.);
    vec3 col=vec3(.042,.032,.044)+vec3(.043,.008,.026)*horizon;
    col+=vec3(.043,.035,.032)*smoothstep(.05,.85,ray.y);
    for(int i=0;i<2;i++){
        vec2 grid=q*(i==0?64.:136.);
        grid.y-=NetTime*(i==0?.16:.38);
        vec2 cell=floor(grid);
        float h=hash(cell.x+cell.y*397.);
        vec2 f=fract(grid)-.5;
        float blink=.5+.5*sin(h*975.+NetTime*(1.+h));
        float light=bell(length(f*vec2(10.,23.)))*step(.977,h)*blink;
        col+=vec3(.58,.35,.4)*light;
    }
    // Two recessed banks of server stacks. Ray intersections keep their parallax
    // world-locked outside the platform, even at the lowest chunk view distance.
    for(int i=0;i<2;i++){
        float r=i==0?92.:57.;
        vec2 dir=ray.xz;
        vec2 extent=vec2(r,r*.87);
        vec2 centre=vec2(0.,97.);
        vec2 face=mix(vec2(-1.),vec2(1.),step(vec2(0.),dir));
        vec2 exitPlane=(extent+face*(centre-Eye.xz))/max(abs(dir),vec2(.00001));
        float depth=min(exitPlane.x,exitPlane.y);
        vec3 at=Eye+ray*depth;
        float u=(exitPlane.x<exitPlane.y?at.z:at.x)*.119;
        float seed=hash(floor(u)+float(i)*75.);
        float top=3.+seed*seed*32.;
        float y=at.y-96.;
        float x=fract(u);
        float crown=top-y;
        float edge=min(x,1.-x);
        float mask=step(0.,crown)*step(.065,edge)*step(.31,seed)*step(at.z,122.);
        float ribs=strip(x*13.,.09);
        float rows=strip(y*.56,.045);
        float edgeLight=bell((edge-.08)*70.)+.65*bell(crown*4.);
        float column=hash(floor(u*13.));
        float data=pow(fract(y*.054-NetTime*.095+column),9.);
        float light=.35*edgeLight+.22*ribs*(.27+data)+.3*ribs*rows;
        vec3 stacks=mix(vec3(.043,.033,.072),vec3(.014,.01,.024),float(i));
        stacks+=mix(vec3(.22,.36,.58),vec3(.75,.06,.22),smoothstep(70.,118.,at.z))*light;
        stacks+=vec3(.91,.04,.16)*bell((crown-.52)*7.)*step(.29,x)*step(x,.52);
        col=mix(col,stacks,mask*exp(-depth*.008));
    }
    return col;
}

vec3 spire(vec2 p){
    float x=abs(p.x),y=p.y;
    float rim=bell((x-5.41)*15.)+bell((y-21.84)*13.)+bell((y-.14)*13.);
    float panel=floor((x+.45)*.85);
    float run=fract(.044*y-NetTime*.08+hash(panel)*4.);
    float pins=strip(y*3.5,.17)*strip(x*3.4,.18);
    float d=hash(floor(y*3.5)+floor(x*3.4)*65.);
    float rail=strip((x+.45)*.85,.026);
    float socket=bell((y-2.)*.76)+bell((y-19.4)*.85);
    vec3 color=vec3(.11,.51,.69)*(.61*rim+rail*(.18+pow(run,10.))+.18*socket);
    color+=vec3(.78,.08,.24)*(pow(run,5.)+.23*socket)*pins*step(.56,d);
    float trace=bell((x-4.91)*15.)+bell((x-4.68)*19.);
    color+=vec3(.21,.64,.94)*pins*step(.82,d)*(.24+socket*.74);
    color+=vec3(.65,.08,.31)*(.22*rail+.46*trace)*smoothstep(.15,.85,run);
    color+=vec3(.14,.47,.63)*strip(y*.32,.012)*(.22+rail);
    return color;
}

vec3 approach(vec2 p){
    // Individual lines meet the roots of the five ribs per block.
    vec2 q=p*5.;
    float z=abs(128.-p.y), id=floor(q.x);
    float root=exp(-z*.089), h=hash(id);
    float train=fract(q.y*.011-NetTime*(.08+h*.14)+h*10.);
    float flow=.12+.88*pow(train,5.);
    float rib=strip(q.x,.092);
    float points=strip(q.y,.14)*strip(q.x,.14);
    float sparkle=hash(id+floor(q.y)*81.);
    float glow=noise(vec2(p.x*.17+NetTime*.06,z*.2));
    float lit=(.22+.78*h)*(.61+glow)*(.55+flow);
    float edge=min(min(p.x+44.,45.-p.x),min(p.y-64.,145.-p.y));
    float bus=bell((edge-.1)*23.)+.26*bell((edge-.1)*4.);
    vec3 red=vec3(.99,.025,.22),cyan=vec3(.16,.74,.96);
    vec3 col=mix(vec3(.095,.18,.32),red,exp(-z*.082));
    col*=.041+lit*(1.2*points*(.45+sparkle)+rib*root*.79+.16*root);
    float reflectivity=bell(z*.2)*(.15+.85*h);
    float sheen=noise(vec2(p.x*1.9,z*.8-NetTime*.27));
    col+=mix(vec3(.13,.24,.7),red,glow)*reflectivity*(.18+.69*rib+.62*points)*sheen;
    float pack=abs(fract(p.x*.0625)-.5);
    col+=cyan*.07*bell(pack*100.)*(.27+points);
    col+=cyan*bus*.59;
    // Route guidance is laid into the deck, away from the centre of the view.
    vec2 local=p-vec2(.5,116.5);
    float ring=abs(length(local)-1.46);
    float path=abs(abs(local.x)-1.46);
    float pulse=fract((p.y-NetTime*2.3)*.14);
    float route=bell(path*36.)*(.24+.76*pow(pulse,7.))+.08*bell(path*4.);
    col+=mix(cyan,red,smoothstep(0.,10.,local.y))*route*smoothstep(-9.,-2.,local.y);
    col+=cyan*(bell(ring*29.)*.75+.105*bell(ring*4.));
    return col;
}

// Keep the three arenas' own colour coding and floor marks.
vec4 arena(vec2 p){
    if(Mode<3.5){
        float fog=exp(-length(worldPoint-Eye)*.004);
        float pulse=.6+.4*sin(worldPoint.y*.3-NetTime*.7);
        vec3 hue=Signal<.5?vec3(.2,.65,.8):Signal<1.5?vec3(.8,.52,.18):vec3(.8,.12,.3);
        return vec4(hue*max(max(tint.r,tint.g),tint.b)*fog*pulse,tint.a);
    }
    vec2 q=p*3.;q.y+=.1*sin(p.x*.1+NetTime*.18);
    vec2 id=floor(q), f=fract(q)-.5;
    float aa=max(length(fwidth(q)),.01);
    float dots=(1.-smoothstep(.035,.07+aa,length(f)))*(.25+.75*hash(id.x+id.y*51.));
    float coarse=max(filament(p.x,.0625,.015),filament(p.y,.0625,.015));
    float run=mod(p.y-NetTime*1.7+hash(floor(p.x))*7.,22.)-11.;
    float lum=dots*(.3+.7*noise(p*.07+vec2(0,NetTime*.15)))+coarse*.055+exp(-run*run*.8)*dots*.8;
    vec3 c=Signal<.5?vec3(.08,.55,.7):Signal<1.5?vec3(.75,.4,.06):vec3(.8,.025,.2);
    return vec4(c*lum*exp(-length(worldPoint-Eye)*.003),clamp(lum,.02,.85))*tint;
}

vec4 membrane(vec2 p){
    float t=NetTime, x=p.x, y=p.y;
    float tension=min(pressure,1.5);
    float energy=smoothstep(.03,.92,tension);
    vec3 ray=worldPoint-Eye;
    float view=abs(normalize(ray).z);
    float crest=smoothstep(0.,1.,1.-view);
    float side=Eye.z<128.?1.:-1.;
    float shear=ray.x/max(abs(ray.z),1.);
    // One broad spectral field behind the ribs and a separate, moving interference layer.
    float broad=noise(vec2(x*.078+t*.025,y*.039-t*.027));
    float plume=noise(vec2(x*.038-t*.042,y*.109+t*.034));
    float wind=sin(y*.45+.68*sin(x*.42-t*.42)+t*.55);
    float strand=x*5.+(.17*wind+.19*sin(y*.68-x*.24-t*.6))*smoothstep(.0,3.,y-1.);
    strand+=energy*(.63*sin(y*1.7-t*2.+x*.13)+.21*sin(y*5.3+t*2.));
    float column=floor(strand);
    float id=hash(column);
    float top=1.-smoothstep(51.,67.,y+6.*broad+3.*plume+id*1.8);
    float distanceFade=1.-smoothstep(57.,129.,length(ray));
    float visibility=top*distanceFade;
    // Isolated pinpricks in horizontal fronts, travelling with the folding fabric.
    float arc=y*.43+sin(.24*x+t*.42)*.51+plume*3.+wind*.19;
    float front=pow(.5+.5*sin(arc*1.31+t*1.26),5.);
    float back=pow(.5+.5*cos(arc*2.34-t*1.63+x*.21),8.);
    float sheet=noise(vec2(x*.044-t*.19,y*.32+t*.07));
    float surge=tension*(.25+.66*front+.32*back+.24*sheet)+.12*recoil;
    float grain=noise(vec2(column*.87,y*4.7-t*(.37+1.3*id)));
    float sparks=smoothstep(.52,.96,grain);
    vec3 violet=vec3(.63,.065,.48), red=vec3(1.,.026,.093), ice=vec3(.28,.65,1.);
    if(Mode>.5&&Mode<1.5){
        float scattered=strip(strand*.97+plume, .14)*(.35+sparks);
        float dust=strip(arc*5.3-t*.32,.14);
        float packet=surge*(scattered+.22*dust+.19*front)*(.44+sparks);
        return vec4(vec3(1.,.26,.61)*packet+ice*.23*recoil,visibility*.64);
    }
    // Long, ragged horizontal threads run across the columns even in quiet areas.
    float folds=strip(y*1.73+plume*2.4+wind*.22,.095);
    float broken=noise(vec2(x*.16+NetTime*.34,y*2.1+wind));
    float crossflow=(.24+.76*folds)*smoothstep(.48,.85,broken);
    float channel=noise(vec2(floor(x*.55)*.47,y*.055+t*.092));
    float current=noise(vec2(column*.29,y*.44+t*(id-.5)));
    float shard=.19+.81*smoothstep(.15,.72,current);
    float row=strip(y*5.3+wind*.11,.29);
    float core=strip(strand,.126);
    float haze=strip(strand,.31);
    float edge=strip(strand+.175,.063);
    float echo=strip(strand+.21+shear*.77,.105);
    float hot=smoothstep(.22,.60,broad+.16*plume);
    float pink=smoothstep(.4,.85,plume+.16*channel);
    vec3 spectrum=mix(vec3(.048,.16,.44),red,hot);
    spectrum=mix(spectrum,violet,pink*.67);
    vec3 cold=vec3(.076,.25,.62);
    float fade=.37+.48*broad+.28*channel;
    vec3 base=vec3(.031,.013,.031)+spectrum*(.045+.12*channel+.05*crest)*fade;
    float ribs=(.21+.51*shard+.17*row)*(.42+.58*id);
    vec3 c=base+spectrum*fade*(core+.34*haze)*ribs;
    c+=cold*(edge*.46+echo*.21)*(.23+channel)+red*echo*.18*plume;
    // Areas under pressure turn pink through to a nearly white scattering edge.
    vec3 flare=mix(vec3(.93,.038,.38),vec3(.46,.33,.94),smoothstep(.43,.86,broad));
    c+=flare*(.14*energy+surge*(.23+.28*row+.5*haze+.24*core));
    c+=vec3(1.,.59,.79)*surge*(core+.19)*sparks*(.73+row);
    c+=ice*recoil*(core*.24+.035);
    c+=mix(red,ice,channel)*crossflow*(.06+.44*surge+.25*front*plume);
    float pillar=noise(vec2(x*.36-t*.023,y*.03));
    float flareLine=pow(smoothstep(.38,.94,pillar),3.)*(.22+.64*channel);
    c+=mix(vec3(.28,.17,.64),red,plume)*flareLine*(.22+shard*haze);
    c+=vec3(.66,.032,.18)*crest*(.12+.17*plume+.34*core)*(.3+shard);
    c+=vec3(.96,.13,.45)*bell((x-.5)*.17)*(.046+.31*row*core)*(.37+.63*channel);
    c+=vec3(.66,.23,.56)*smoothstep(.41,.93,sheet)*(.065+.15*crest+.12*surge);
    c=1.24*c/(1.+.68*c);
    // Cool blue fibres around the hand, then a narrow red line when the hand meets the wall.
    vec2 palm=vec2((x-Eye.x)*side,worldPoint.y-Eye.y);
    float close=bell((Eye.z-128.)*.18)*bell((Eye.x-.5)*.15);
    float hold=smoothstep(.025,.28,Contact)*(1.-smoothstep(.8,1.,Contact));
    float halo=bell(length(palm)*.65)*close;
    float split=bell((Contact-.47)*6.)*halo;
    float slit=palm.x*5.+.082*sin(palm.y*3.+t*.71)+split*palm.x*2.9+split*.26*sin(palm.y*7.);
    float wire=strip(slit,.079);
    float frost=strip(slit,.19);
    float shimmer=.8+.2*row;
    vec3 coldWire=ice*(.035+.56*wire+.18*frost)*shimmer;
    coldWire+=vec3(.78,.91,1.)*hold*halo*(wire+.19*frost)*shimmer;
    c=mix(c,coldWire+base*.46,close*bell(length(palm)*.26));
    c+=ice*(strip(slit+.14,.021)+strip(slit-.16,.032))*.33*halo;
    c+=vec3(.99,.05,.14)*bell((Contact-.35)*11.)*halo*noise(vec2(palm.x*.9,palm.y*6.+t))*.23;
    float flash=bell((Contact-.327)*17.)*close;
    float beam=bell(palm.y*28.)+.4*bell(palm.y*6.);
    c+=vec3(1.,.006,.052)*flash*(1.35*beam+.38*halo);
    vec3 mist=mix(vec3(.08,.04,.062),vec3(.086,.070,.076),smoothstep(10.,66.,y));
    return vec4(mix(mist,c,visibility),1.);
}

void main(){
    if(Mode<1.5||Mode>6.5)fragColor=membrane(worldUV-vec2(0.,96.));
    else if(Mode<2.5){
        fragColor=vec4(approach(worldUV),1.);
    }else if(Mode<3.5&&Signal<-.5)fragColor=vec4(spire(worldUV),1.);
    else if(Mode<4.5)fragColor=arena(worldUV);
    else if(Mode<5.5)fragColor=vec4(sky(),1.);
    else{
        float glow=bell(length(worldUV)*1.37);
        fragColor=vec4(mix(vec3(1.,.16,.32),vec3(.92,.66,1.),recoil),glow*pressure);
    }
    fragColor*=ColorModulator;
}
