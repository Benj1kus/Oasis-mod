#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec2 FieldSize;
uniform vec2 Origin;
uniform float WidthScale;
uniform float Time;
uniform float Opacity;
uniform int RageFlames;
uniform vec3 EmotionColor;
in vec2 texCoord;
out vec4 fragColor;
const int BAYER[16]=int[16](0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5);
void main(){
    if(texture(Sampler0,texCoord).a>0.1)discard;
    float best=64.0,depth=1.0;
    for(int y=-16;y<=16;y++){
        vec2 uv=texCoord+vec2(0.0,float(y))/FieldSize;
        if(any(lessThan(uv,vec2(0.0)))||any(greaterThan(uv,vec2(1.0))))continue;
        vec2 field=texture(Sampler1,uv).rg;
        float d=length(vec2(field.x,float(y)));
        if(d<best){best=d;depth=field.y;}
    }
    if(RageFlames!=0){
        vec2 p=floor(texCoord*FieldSize)-Origin;
        float pulse=0.5+0.5*sin(Time*14.0);
        float w=WidthScale*(3.35+1.5*pulse+0.52*sin(p.y*.18+Time*4.0)+0.42*sin(p.x*.22-Time*5.6));
        float body=1.0-smoothstep(w-.8,w+1.1,best);
        float fire=0.0;
        for(int j=1;j<=32;j++){
            float h=float(j);
            float x=p.x+sin(p.y*.083-Time*6.8+h*.12)*h*.14+sin(Time*3.7+p.x*.14)*h*.08;
            float lane=floor((x+4.0)/12.0);
            float seed=fract(sin(lane*37.13+8.94)*4375.91);
            if(seed<.34)continue;
            float height=WidthScale*(9.0+19.0*seed)*(0.83+0.17*sin(Time*8.0+seed*28.0));
            float t=h/height;
            if(t>1.0)continue;
            float side=abs(x+4.0-lane*12.0-6.0);
            float taper=(4.9+0.8*sin(Time*5.3+lane))*(1.0-t*t);
            if(side>taper+1.0)continue;
            vec2 uv=texCoord+vec2(x-p.x,-h)/FieldSize;
            if(uv.y<0.0 || uv.x<0.0 || uv.x>1.0)continue;
            vec2 field=texture(Sampler1,uv).rg;
            if(field.y>=1.0 || field.x>2.1)continue;
            float tongue=(1.0-smoothstep(taper-.7,taper+1.0,side))*(1.0-smoothstep(.62,1.0,t));
            if(tongue>fire){
                fire=tongue;
                if(body<.01)depth=field.y;
            }
        }
        float coverage=max(body,fire)*Opacity*(.70+.30*pulse);
        ivec2 cell=ivec2(floor(gl_FragCoord.xy/2.0));
        if(depth>=1.0 || coverage<(float(BAYER[(cell.x&3)+4*(cell.y&3)])+.5)/16.0)discard;
        vec3 rgb=mix(EmotionColor,vec3(1.0),.27*(1.0-smoothstep(.0,w,best)));
        fragColor=vec4(rgb*(.86+.14*pulse),Opacity*(.78+.22*pulse));
        gl_FragDepth=max(0.0,depth-.000002);
        return;
    }
    vec2 p=floor(texCoord*FieldSize)-Origin;
    float wave=sin(p.y*0.15-Time*2.6)+0.45*sin(p.x*0.22+p.y*0.09+Time*1.8);
    float width=(3.0+0.8*wave)*WidthScale;
    if(best>width+1.5 || depth>=1.0)discard;
    float coverage=(1.0-smoothstep(width-0.6,width+1.5,best))*Opacity;
    ivec2 cell=ivec2(floor(gl_FragCoord.xy/2.0));
    float threshold=(float(BAYER[(cell.x&3)+4*(cell.y&3)])+0.5)/16.0;
    if(coverage<threshold)discard;
    float edge=clamp(best/max(width,0.1),0.0,1.0);
    vec3 bright=mix(EmotionColor,vec3(1.0),0.28);
    vec3 color=mix(bright,EmotionColor,smoothstep(0.1,0.5,edge));
    color*=0.92+0.08*sin(p.y*0.16-Time*2.6);
    fragColor=vec4(color,0.92*Opacity);
    gl_FragDepth=max(0.0,depth-0.000002);
}
