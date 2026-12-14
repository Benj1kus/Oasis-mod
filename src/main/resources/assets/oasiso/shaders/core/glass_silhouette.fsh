#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform vec3 Origin;
out vec4 fragColor;

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    ivec2 q = p + ivec2(Origin.xy);
    float dz = texelFetch(Sampler1,p,0).r - texelFetch(Sampler3,q,0).r;
    float hit = step(0.00000024, dz);
    if (Origin.z < .5) {
        vec3 c = abs(texelFetch(Sampler0,p,0).rgb - texelFetch(Sampler2,q,0).rgb);
        hit = max(step(0.00000024,abs(dz)),step(1.5/255.,max(c.r,max(c.g,c.b))));
    }
    fragColor=vec4(hit,0.,0.,1.);
}
