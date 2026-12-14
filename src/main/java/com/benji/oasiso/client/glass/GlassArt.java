package com.benji.oasiso.client.glass;

import java.util.Random;

import static java.lang.Math.*;

final class GlassArt {
    static final int W = 448, H = 266, X = W / 2, Y = 132;
    static final int ICE = 0xff64FFCE, CYAN = 0xff2BDDA3, INK = 0xff073F34;
    static final int ITEM_OUTLINE = 0xff78FFC2, PALE_MINT = 0xff8DFDD0;
    static final int[] NEUTRAL = {0xff1ED3B5, 0xff44FFB0, 0xff55E78E};
    private static final int[] D = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    int[] pixels;
    int canvasW, canvasH, marginX, marginY;
    private GlassSky sky;

    boolean resize(int width, int height, double scale) {
        int mx = max(0, (int) ceil((width / scale - W) * .5));
        int my = max(0, (int) ceil((height / scale - H) * .5));
        if (pixels != null && marginX == mx && marginY == my) return false;
        marginX = mx;
        marginY = my;
        canvasW = W + 2 * mx;
        canvasH = H + 2 * my;
        pixels = new int[canvasW * canvasH];
        sky = new GlassSky(canvasW, canvasH, pixels);
        return true;
    }

    static final double STEP = 0.32;

    static double angle(int i) {
        return ((i & 7) - 3.5) * STEP;
    }

    static int ox(int i, double a) {
        return X + (i < 8 ? -1 : 1) * (int) round(166 * cos(a));
    }

    static int oy(double a) {
        return Y + (int) round(118 * sin(a));
    }

    static int x(int i) {
        return i == 16 ? X : ox(i, angle(i));
    }

    static int y(int i) {
        return i == 16 ? Y : oy(angle(i));
    }

    static double unit(double t) {
        return min(1, max(0, t));
    }

    static double smooth(double t) {
        t = unit(t);
        return t * t * (3 - 2 * t);
    }

    static int mix(int a, int b, double p) {
        int t = (int) (unit(p) * 256);
        return 0xff000000 | (((a & 0xff00ff) * (256 - t) + (b & 0xff00ff) * t) >>> 8 & 0xff00ff) | (((a & 0xff00) * (256 - t) + (b & 0xff00) * t) >>> 8 & 0xff00);
    }

    static int gradient(int[] colors, double phase) {
        double u = (phase - floor(phase)) * 3;
        int i = (int) u;
        return mix(colors[i % 3], colors[(i + 1) % 3], smooth(u - i));
    }

    void dot(int x, int y, int color) {
        if (x >= 0 && y >= 0 && x < W && y < H) pixels[(y + marginY) * canvasW + x + marginX] = color;
    }

    void disk(int x, int y, int r, int color) {
        for (int j = -r; j <= r; j++) {
            int dx = (int) sqrt(r * r - j * j);
            for (int k = -dx; k <= dx; k++) dot(x + k, y + j, color);
        }
    }

    void star(int x, int y, int r, int color) {
        for (int j = -r; j <= r; j++) {
            int w = (int) (r * .54 * pow(1 - abs(j) / (double) r, 2));
            for (int i = -w; i <= w; i++) dot(x + i, y + j, color);
        }
        if (r >= 5) disk(x, y, 1, ICE);
    }

    void line(int x, int y, int a, int b, int color) {
        int n = max(1, max(abs(a - x), abs(b - y)));
        for (int i = 0; i <= n; i++) dot(x + (a - x) * i / n, y + (b - y) * i / n, color);
    }

    void ring(int x, int y, double r, int color, int step) {
        for (int j = 0; j < 720; j += step) {
            double u = j * PI / 360;
            dot(x + (int) round(r * cos(u)), y + (int) round(r * sin(u)), color);
        }
    }

    static int dither(int x, int y) {
        return D[(x & 3) + 4 * (y & 3)];
    }

    void background(int mx, int my) {
        sky.paint(mx + marginX, my + marginY);
        for (int j = 0; j < 720; j++) {
            double a = j * PI / 360;
            int x = X + (int) round(cos(a) * 185), y = Y + (int) round(sin(a) * 127);
            if (abs(x - X) > 62 && j % 3 != 0) dot(x, y, 0xff389C77);
        }
        int y = Y + 107;
        for (int sx : new int[]{-1, 1}) {
            line(X + sx * 11, y, X + sx * 54, y, CYAN);
            for (int k = 17; k < 49; k += 7) disk(X + sx * k, y, 1, ICE);
            disk(X + sx * 41, y, 2, ICE);
        }
        disk(X, y, 11, 0xff093A2F);
        ring(X, y, 11, CYAN, 2);
        ring(X, y, 9, ICE, 2);
        for (int j = -5; j <= 5; j++) {
            int half = (5 - abs(j)) * 3 / 5;
            line(X - half, y + j, X + half, y + j, ICE);
        }
    }

    void bridge(int i, int[] a, int[] b, double time, double reveal) {
        for (int k = 0; k <= 64 * unit(reveal); k++) {
            double f = k / 64., u = angle(i) + STEP * f;
            int x = ox(i, u), y = oy(u);
            double phase = time * .27 + u * .68 + sin(time * 2 + u * 4) * .11;
            int c = mix(gradient(a, phase), gradient(b, phase + .25), smooth(f));
            disk(x, y, 2, mix(c, INK, .48));
            disk(x, y, 1, c);
        }
    }

    void flask(int index, int[] palette, double t, double scale, boolean focus, double hold, boolean pulse) {
        if (scale <= 0) return;
        int x = x(index), y = y(index);
        boolean center = index == 16;
        double radius = (center ? 33 : 14) * scale;
        if (center) {
            ring(x, y, radius + 8, 0xff76D5AB, 2);
            ring(x, y, radius + 11, CYAN, 12);
            for (int i = 0; i < 24; i++) {
                double a = i * PI / 12 + t * .13;
                int dx = (int) round(cos(a) * (radius + 8)), dy = (int) round(sin(a) * (radius + 8));
                disk(x + dx, y + dy, 1, CYAN);
            }
            for (int sign : new int[]{-1, 1}) {
                int edge = x + sign * (int) (radius + 9);
                for (int j = -5; j <= 5; j++)
                    line(edge, y + j, edge + sign * (26 - abs(j) * 4), y, mix(CYAN, ICE, 1 - abs(j) / 6.));
            }
        }
        int extent = (int) ceil(radius + 5);
        for (int j = -extent; j <= extent; j++)
            for (int i = -extent; i <= extent; i++) {
                double dist = sqrt(i * i + j * j);
                double a = atan2(j, i);
                double wave = sin(a * 5 + t * 2 + index) + .47 * cos(a * 9 - t * 2.9);
                double edge = radius + scale * wave * (center ? 1.25 : .75) - dist;
                int c = gradient(palette, a / (PI * 2) + t * .24 + index * .18 + wave * .06);
                int pattern = dither(x + i, y + j);
                if (edge < -1.2) {
                    if (focus && edge > -4 && pattern < (edge + 4) * 4) dot(x + i, y + j, mix(c, ICE, .52));
                    continue;
                }
                int color;
                if (edge < -.2) color = focus ? ICE : INK;
                else if (edge < .85) color = mix(c, ICE, .69);
                else if (edge < (center ? 4.3 : 3)) color = mix(c, ICE, focus ? .36 : 0);
                else if (edge < (center ? 5.5 : 4)) color = 0xff11473E;
                else {
                    color = 0xff397A62;
                    if (j > radius * .18 && pattern < j / radius * 16) color = 0xff25594E;
                    if (j < -radius * .25 && pattern < -j / radius * 13) color = 0xff60A589;
                    if (pulse && pattern < 7 + 6 * sin(t * 5 - dist * .2)) color = mix(color, ICE, .77);
                }
                if (hold > 0 && edge < 2.5 && (a / PI / 2 + 1.25) % 1 < hold) color = ICE;
                dot(x + i, y + j, color);
            }
        if (focus && !center) star(x + extent - 6, y - extent + 7, 4, ICE);
    }

    void crack(int i, double hold) {
        for (int j = 0; j < hold * 7; j++) {
            double a = j * 2.4 + i;
            int x = x(i), y = y(i);
            for (int k = 0; k < 4; k++) {
                int dx = x + (int) round(4 * cos(a + k * .27)), dy = y + (int) round(4 * sin(a - k * .27));
                line(x, y, dx, dy, ICE);
                x = dx;
                y = dy;
            }
        }
    }

    void shards(int i, int[] palette, double t) {
        Random random = new Random(301L + i);
        for (int j = 0; j < 38; j++) {
            double a = random.nextDouble() * PI * 2;
            double u = unit((t - random.nextDouble() * .14) / .84);
            if (u >= 1) continue;
            double travel = smooth((u - .13) / .87);
            double r = (11 + random.nextDouble() * 25) * (1 - travel) * (.36 + sin(min(1, u * 3) * 1.57));
            int x = (int) round(x(i) * (1 - travel) + X * travel + cos(a) * r);
            int y = (int) round(y(i) * (1 - travel) + Y * travel + sin(a) * r - 24 * sin(u * PI));
            int c = j % 5 == 0 ? ICE : palette[j % 3];
            int length = (int) ((1 - u) * (2 + random.nextInt(5)));
            for (int k = 0; k <= length; k++) {
                int dx = x + (int) round(k * cos(a + u * 7)), dy = y + (int) round(k * sin(a + u * 7));
                if (dither(dx, dy) < (1 - u) * 21) disk(dx, dy, k < length / 2 ? 1 : 0, c);
            }
        }
    }

    void vanish(double amount) {
        int cutoff = (int) round(16 * unit(amount));
        if (cutoff == 0) return;
        for (int i = 0; i < pixels.length; i++) if (dither(i % canvasW, i / canvasW) < cutoff) pixels[i] = 0;
    }
}
