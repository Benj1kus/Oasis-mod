#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec2 FieldSize;
uniform float WidthScale;
uniform float Opacity;
uniform vec3 DuelColor;
in vec2 texCoord;
out vec4 fragColor;

const int BAYER[16] = int[16](0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5);

void main() {
    if (texture(Sampler0, texCoord).a > 0.1) discard;
    float best = 64.0;
    float nearestDepth = 1.0;
    for (int y = -10; y <= 10; ++y) {
        vec2 uv = texCoord + vec2(0.0, float(y)) / FieldSize;
        if (uv.y < 0.0 || uv.y > 1.0) continue;
        vec2 field = texture(Sampler1, uv).rg;
        float d = length(vec2(field.x, float(y)));
        if (d < best) {
            best = d;
            nearestDepth = field.y;
        }
    }
    float width = (1.35 + 2.15 * Opacity) * WidthScale;
    if (nearestDepth >= 1.0 || best > width + 1.4) discard;
    float coverage = (1.0 - smoothstep(width - 0.75, width + 1.4, best)) * (0.42 + 0.58 * Opacity);
    ivec2 cell = ivec2(floor(gl_FragCoord.xy * 0.5));
    float threshold = (float(BAYER[(cell.x & 3) + 4 * (cell.y & 3)]) + 0.5) / 16.0;
    if (coverage < threshold) discard;
    float edge = best / width;
    vec3 tint = mix(DuelColor, vec3(1.0), 0.32 * (1.0 - smoothstep(0.0, 0.5, edge)));
    tint *= 1.0 - 0.52 * smoothstep(0.65, 1.12, edge);
    fragColor = vec4(tint, Opacity);
    gl_FragDepth = max(0.0, nearestDepth - 0.000002);
}
