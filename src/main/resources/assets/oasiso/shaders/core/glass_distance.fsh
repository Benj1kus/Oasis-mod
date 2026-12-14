#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 Grid;
uniform vec3 Origin;
out vec4 fragColor;

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    int stride = int(Grid.z);
    int reach = int(abs(Grid.w));
    int x = min(at.x * stride + stride / 2, int(Grid.x)-1);
    if (Grid.w > 0.) {
        int dx = reach + 1;
        int left = min(x,reach), right = min(int(Grid.x)-1-x,reach);
        for (int i=0; i<=reach; ++i) {
            if (i<=left && texelFetch(Sampler0,ivec2(x-i,at.y),0).r>.5) { dx=-i; break; }
            if (i<=right && texelFetch(Sampler0,ivec2(x+i,at.y),0).r>.5) { dx=i; break; }
        }
        fragColor=vec4(float(dx),0.,0.,1.);
        return;
    }

    int y = min(at.y * stride + stride / 2, int(Grid.y)-1);
    float best = float((reach+1)*(reach+1));
    ivec2 source = ivec2(x,y);
    for (int dy=max(-reach,-y); dy<=min(reach,int(Grid.y)-1-y); ++dy) {
        float dx=texelFetch(Sampler0,ivec2(at.x,y+dy),0).r;
        float d2=dx*dx+float(dy*dy);
        if (d2 < best) {
            best=d2;
            source=ivec2(x+int(dx),y+dy);
        }
    }
    float z=Origin.z>.5 ? texelFetch(Sampler1,source+ivec2(Origin.xy),0).r : 0.;
    fragColor=vec4(sqrt(best),z,0.,1.);
}
