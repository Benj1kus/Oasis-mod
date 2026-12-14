package com.benji.oasiso.client.glass;

import static java.lang.Math.*;
import static com.benji.oasiso.client.glass.GlassArt.*;


final class GlassSky {
    private static final int GREEN = 0x00D19D;
    private static final int EDGE = 0xff041711;
    private static final int LIGHT = 0x21FFC3;
    private static final int RADIUS = 15;
    private static final double STRENGTH = 0.25;

    private final int w, h;
    private final int[] pixels, base;

    GlassSky(int width, int height, int[] buffer) {
        w = width;
        h = height;
        pixels = buffer;
        base = new int[w * h];
        for (int y = 0; y < h; y++) {
            double dy = (2.0 * y + 1 - h) / (1.09 * h);
            for (int x = 0; x < w; x++) {
                double dx = (2.0 * x + 1 - w) / (0.97 * w);
                double falloff = 1.0 - unit(dx * dx + dy * dy);
                double grain = dither(x, y) / 16.0;
                double shade = floor(14 * falloff * falloff * falloff + grain) / 14.0;
                int alpha = 201 + (int) round(35 * falloff);
                base[y * w + x] = (alpha << 24) | (mix(EDGE, GREEN, shade) & 0xffffff);
            }
        }
    }

    void paint(int mx, int my) {
        System.arraycopy(base, 0, pixels, 0, base.length);
        for (int y = max(0, my - RADIUS); y <= min(h - 1, my + RADIUS); y++) {
            int dy = y - my;
            for (int x = max(0, mx - RADIUS); x <= min(w - 1, mx + RADIUS); x++) {
                int dx = x - mx;
                double f = 1.0 - (dx * dx + dy * dy) / (double) (RADIUS * RADIUS);
                if (f <= 0) continue;
                double intensity = STRENGTH * f * f * f;
                int i = y * w + x;
                int color = mix(base[i], LIGHT, intensity);
                pixels[i] = (base[i] & 0xff000000) | (color & 0xffffff);
            }
        }
    }
}
