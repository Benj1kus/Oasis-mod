#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform float Stride;
uniform vec4 Bounds;
uniform vec4 Style;
out vec4 fragColor;

const vec3 JADE = vec3(26.0,255.0,168.0) / 255.0;
const vec3 AQUA = vec3(0.0,232.0,228.0) / 255.0;
const float BAYER[16] = float[16](
     0., 8., 2.,10., 12., 4.,14., 6.,
     3.,11., 1., 9., 15., 7.,13., 5.);
float noiseCell(vec2 cell) {
    vec3 q = fract(vec3(cell.xyx)*vec3(.1031,.1030,.0973));
    q += dot(q,q.yzx+33.33);
    return fract((q.x+q.y)*q.z);
}

void main() {
    ivec2 p=ivec2(gl_FragCoord.xy-Bounds.xy);
    if (texelFetch(Sampler0,p,0).r>.5) discard;
    float radius=Style.x, phase=clamp(Style.z,0.,1.);
    bool gui=Style.w==1., armor=Style.w==2.;
    float grid=gui ? 1. : clamp(floor(radius*.25+.5),1.,6.);
    vec2 xy=floor(vec2(p)/grid);
    float b=(BAYER[(int(xy.x)&3)+4*(int(xy.y)&3)]+.5)/16.;
    float seed=noiseCell(floor(xy/(gui?2.:2.5)));
    ivec2 sampleAt=p;
    float release=smoothstep(0.,.94,phase);
    if (phase>0.) {
        vec2 drift=vec2((seed-.5)*1.7,.65+seed*1.9);
        sampleAt-=ivec2(round(drift*radius*release));
        if (any(lessThan(sampleAt,ivec2(0))) || any(greaterThanEqual(sampleAt,ivec2(Bounds.zw)))) discard;
        if (texelFetch(Sampler0,sampleAt,0).r>.5) discard;
    }
    vec2 pixel=floor(vec2(sampleAt)/grid)*grid+floor(grid*.5);
    vec2 cell=(pixel-floor(Stride*.5))/Stride;
    cell=clamp(cell,vec2(0.),ceil(Bounds.zw/Stride)-1.);
    vec2 uvField=(cell+.5)/vec2(textureSize(Sampler1,0));
    float d=textureLod(Sampler1,uvField,0.).r;
    if (d>radius*1.23+.5) discard;
    if (armor) {
        float z=texelFetch(Sampler1,sampleAt,0).g;
        if (texelFetch(Sampler2,p,0).r+.000002<z) discard;
    }
    vec2 uv=xy*grid/max(radius,1.);
    if (gui) uv*=2.4;
    if (!gui) uv*=clamp(radius/6.,1.,3.);
    float a=6.2831853*(Style.y/120.);
    float wave=sin(uv.y*.117+uv.x*.055+a*37.+1.32*sin(uv.x*.098-a*19.));
    float hue=.5+.5*wave;
    float levels=gui ? 3. : 2.;
    float band=clamp(floor(levels*hue+b)/levels,0.,1.);
    vec3 color=mix(JADE,AQUA,band);
    float alpha;
    if (gui) {
        if (d>floor(radius+.5)+.01) discard;
        alpha=d<=max(1.,round(radius*.53))?1.:.71;
        if (b>.71+.10*wave) alpha*=.68;
    } else {
        float swell=.15*wave+.075*sin(uv.x*.24-uv.y*.18-a*29.);
        float width=max(1.5,radius*(1.+swell));
        float edge=1.-smoothstep(.32,1.,max(d-.5,0.)/width);
        alpha=floor(edge*3.+b)/3.;
    }
    float start=.04+seed*.60+b*.10;
    float keep=1.-smoothstep(start,start+.26,phase);
    if (alpha*keep<.004 || phase>=1.) discard;
    fragColor=vec4(color,alpha*keep*(1.-.34*release));
}
