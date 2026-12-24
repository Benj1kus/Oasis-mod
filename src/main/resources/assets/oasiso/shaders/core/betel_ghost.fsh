#version 150

uniform sampler2D Sampler0;
in vec4 tint;
in vec2 uv;
out vec4 fragColor;

const int bayer[16] = int[16](
     0,  8,  2, 10,
    12,  4, 14,  6,
     3, 11,  1,  9,
    15,  7, 13,  5
);

void main() {
    vec4 color = texture(Sampler0, uv) * tint;
    ivec2 cell = ivec2(gl_FragCoord.xy / 2.0) & ivec2(3);
    if (color.a < 0.001 || bayer[cell.y * 4 + cell.x] >= 10) discard;
    fragColor = color;
}
