#version 150
uniform vec4 Tint;
uniform vec3 Mist;
out vec4 fragColor;
const float bayer[16] = float[16](0.,8.,2.,10.,12.,4.,14.,6.,3.,11.,1.,9.,15.,7.,13.,5.);
void main() {
    vec2 cell = floor(gl_FragCoord.xy / 5.0);
    ivec2 id = ivec2(mod(cell, 4.0));
    float noise = (bayer[id.x + 4 * id.y] + 0.5) / 16.0 - 0.5;
    float drift = 0.50 + 0.25 * sin(dot(cell, vec2(.035,.061)) + Mist.z * .046)
                       + 0.25 * cos(dot(cell, vec2(.018,-.083)) - Mist.z * .031);
    float base = clamp(Tint.a, 0.0, 1.0) * Mist.x;
    float haze = clamp((.009 + .055 * drift + .030 * noise) * Mist.y, 0.0, .65) * Mist.x;
    float alpha = haze + base * (1.0 - haze);
    vec3 premul = vec3(0.0, .961, .690) * haze + Tint.rgb * base * (1.0 - haze);
    fragColor = vec4(premul / max(alpha, .00001), alpha);
}
