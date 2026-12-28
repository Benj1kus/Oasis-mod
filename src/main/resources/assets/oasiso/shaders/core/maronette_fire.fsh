#version 150

uniform sampler2D Sampler0; // animated head silhouette
uniform sampler2D Sampler1; // head depth
uniform vec2 ViewSize;
uniform vec2 Origin;
uniform float Radius;
uniform vec2 Wind;
uniform float Time;

in vec2 uv;
out vec4 fragColor;

const vec3 WHITE = vec3(1.0);
const vec3 GOLD = vec3(255.0, 242.0, 75.0) / 255.0;
const vec3 JADE = vec3(2.0, 226.0, 149.0) / 255.0;
const vec3 BLUE = vec3(0.0, 153.0, 205.0) / 255.0;
const float PIXELS = 20.0; // cells per head radius
const float SPEED = 4.6;
const float HEIGHT = 2.52;
const float BORDER = .34;

float hash(float n) { return fract(sin(n * 37.15 + 5.12) * 1763.43); }
float bayer2(vec2 p) {
    p = mod(floor(p), 2.);
    return 2. * p.x + 3. * p.y - 4. * p.x * p.y;
}
float bayer(vec2 p) {
    return (4. * bayer2(p) + bayer2(p * .5) + .5) / 16.;
}

// A tapered strand with an asymmetric curl moving toward its tip.
float tongue(float x, float y, float root, float spread, float width, float tip, float t) {
    float f = clamp((y - .18) / tip, 0., 1.);
    float wave = sin(4.4 * y - t) + .36 * sin(8.5 * y - 1.67 * t + root);
    float center = root + spread * f + (.08 + .18 * f) * wave;
    float r = width * pow(1. - f, .78) * (1. + .22 * sin(6.2 * y - 1.23 * t));
    return min(r - abs(x - center), min(y - .05, .18 + tip - y));
}

void main() {
    vec2 d = uv * ViewSize - Origin;
    if (dot(d,d) > 30.25 * Radius * Radius || texture(Sampler0, uv).a > .1) discard;
    float cell = max(1., Radius / PIXELS);
    vec2 grid = floor(d / cell);
    vec2 p = (grid + .5) * cell / Radius;
    float noise = bayer(grid);
    float t = Time * SPEED;
    vec2 axis = normalize(vec2(Wind.x + .085 * sin(t * .55), 1.));
    float y = dot(p, axis);
    float x = dot(p, vec2(axis.y, -axis.x));
    if (y < -1.85 || abs(x) > 2.36) discard;

    // Locate the actual boundary along the ray, not a circular proxy for the skull.
    vec2 dir = p / max(length(p), .0001);
    vec2 anchor = Origin / ViewSize;
    if (texture(Sampler0, anchor).a < .1) discard;
    float lo = 0., hi = 1.48;
    for (int i = 0; i < 6; ++i) {
        float m = .5 * (lo + hi);
        vec2 at = (Origin + dir * (m * Radius)) / ViewSize;
        if (texture(Sampler0, at).a >= .1) lo = m;
        else hi = m;
    }
    vec2 edge = (Origin + dir * (lo * Radius)) / ViewSize;
    float depth = texture(Sampler1, edge).r;
    if (depth >= 1.) discard;
    float dist = max(0., length(p) - lo);
    float curl = .048 * sin(9. * x + 4.5 * y - t) + .028 * sin(14. * y - t * 1.75);
    float thickness = BORDER + .065 * y + curl;
    float heat = (thickness - dist) / max(.12, thickness);
    float stretch = .88 + Wind.y + .16 * abs(Wind.x);
    float h = y / stretch;
    if (h > .04) {
        float sway = .13 * sin(2.85 * h - t * .83) + .065 * sin(h * 6.2 - t * 1.29);
        float s = x - sway * smoothstep(.1, 1.4, h);
        s += .17 * sin(3.45 * h - 1.34 * t) * smoothstep(.2, 1.6, h);
        float warped = h + .12 * sin(5. * s - .85 * t + 2.25 * h);
        float crown = tongue(s, warped, .04, .06, .74, HEIGHT + .40 * sin(t * .79), t);
        float left = tongue(s, warped, -.72, -.36, .46, 1.73 + .38 * sin(t * .94 + 1.), t + 2.5);
        float right = tongue(s, warped, .74, .27, .49, 1.94 + .46 * sin(.81 * t - 1.), t - 1.95);
        float plume = max(crown, max(left, right));
        plume += .031 * sin(8.1 * x + 3. * h - t) + .035 * sin(12. * h - 2. * t);
        heat = max(heat, plume * 2.25 + .06 * sin(12. * h + 5. * s - t * 2.2));
    }

    // Detached fragments have individual trajectories, spin and finite lifetimes.
    if (y > .55) {
        for (int i = 0; i < 12; ++i) {
            float id = float(i);
            float phase = Time * (.74 + .39 * hash(id)) + id * .614;
            float age = fract(phase);
            float seed = 19. * id + floor(phase);
            float side = 2. * step(.5, hash(seed)) - 1.;
            float dx = side * (.32 + .76 * hash(seed + 3.) + age * 1.09)
                     + .14 * sin(7. * age + id);
            float dy = .70 + .56 * hash(seed + 2.) + age * (1.64 + 1.21 * hash(seed + 4.));
            vec2 q = vec2(x - dx, y - dy);
            float a = .62 * sin(t + id);
            q = mat2(cos(a), -sin(a), sin(a), cos(a)) * q;
            float r = (.072 + .096 * hash(seed + 1.)) * sin(3.141593 * age);
            float piece = r - abs(q.x) - .43 * abs(q.y);
            heat = max(heat, piece * 5.5);
        }
    }

    float value = heat + (noise - .5) * .31;
    if (value < -.035) {
        if (heat < -.25 || noise < .43) discard;
        fragColor = vec4(JADE, .22 * smoothstep(-.25, .0, heat));
        gl_FragDepth = depth;
        return;
    }
    vec3 color = value > .82 ? WHITE : value > .54 ? GOLD : value > .245 ? JADE : BLUE;
    float alpha = mix(.66, 1., smoothstep(-.035, .27, value));
    fragColor = vec4(color, alpha);
    gl_FragDepth = depth;
}
