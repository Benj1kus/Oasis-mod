package com.benji.oasiso.client.ketel;

import com.benji.oasiso.common.entity.*;
import com.benji.oasiso.client.renderer.BetelProjRenderer;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import com.benji.oasiso.client.renderer.NephritisTrailPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.event.GeoRenderEvent;
import software.bernie.geckolib.util.RenderUtils;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.*;

@Mod.EventBusSubscriber(modid = "oasiso", value = Dist.CLIENT)
public final class PairFx {
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    private static final int[] JADE = {0x16FAB7, 0xB3FCFF, 0x0095C2, 0x16FAB7};
    private static final int SMOKE_LIFE = 18;
    private static final float SMOKE_SIZE = 1.12F;

    private record Mark(Vec3 from, Vec3 to, Vec3 side, Vec3 forward, long born, int seed, int step) {
    }

    private record Pulse(Vec3 pos, long born, boolean finale) {
    }

    private record Pixel(Vec3 pos, double born) {
    }

    private record Warp(Vec3 start, Vec3 end, List<Vec3> shape) {
    }

    private static final Map<BetelEntity, Warp> warps = new HashMap<>();
    private static final Map<BetelProjEntity, Deque<Pixel>> tails = new HashMap<>();
    private static final Map<KetelEntity, Integer> serial = new WeakHashMap<>();
    private static final List<Mark> dust = new ArrayList<>();

    static void puff(Vec3 from, Vec3 to, Vec3 side, Vec3 forward, long tick, int seed, int step) {
        dust.add(new Mark(from, to, side, forward, tick, seed, step));
    }

    private static final List<Pulse> steam = new ArrayList<>();
    private static final List<KetelEntity> running = new ArrayList<>();
    private static final Deque<Pixel> dash = new ArrayDeque<>();
    private static boolean held, carried;

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        if (!e.getLevel().isClientSide()) return;
        warps.clear();
        tails.clear();
        serial.clear();
        dust.clear();
        steam.clear();
        running.clear();
        dash.clear();
        held = carried = false;
    }

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent e) {
        if (!held && !carried) return;
        var in = e.getInput();
        in.left = in.right = in.up = in.down = in.shiftKeyDown = in.jumping = false;
        in.leftImpulse = in.forwardImpulse = 0;
        e.getEntity().setSprinting(false);
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        var w = Minecraft.getInstance().level;
        if (!carried || w == null) return;
        double t = w.getGameTime() + e.getPartialTick();
        e.setPitch(e.getPitch() + (float) (1.3 * Math.sin(t * 2.44)));
        e.setYaw(e.getYaw() + (float) (.8 * Math.cos(t * 3.1)));
        e.setRoll(e.getRoll() + (float) (1.1 * Math.sin(t * 1.62)));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        held = carried = false;
        running.clear();
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        dust.removeIf(m -> now - m.born >= SMOKE_LIFE || now < m.born);
        steam.removeIf(m -> now - m.born >= 24 || now < m.born);
        dash.removeIf(m -> now - m.born >= 9 || now < m.born);
        warps.keySet().removeIf(b -> !b.isAlive() || !b.warping());
        tails.entrySet().removeIf(entry -> {
            var q = entry.getValue();
            while (!q.isEmpty() && now - q.getFirst().born > 7) q.removeFirst();
            return q.isEmpty();
        });
        for (var entity : mc.level.entitiesForRendering()) {
            if (!entity.isAlive() || entity.distanceToSqr(mc.player) > 80 * 80) continue;
            if (entity instanceof BetelProjEntity hand) held |= hand.holds(mc.player);
            if (entity instanceof BetelEntity boss && boss.dashing()) {
                Vec3 from = new Vec3(boss.xo, boss.yo, boss.zo);
                int count = Math.min(14, (int) Math.ceil(from.distanceTo(boss.position()) / .24));
                for (int i = 0; i < count; i++)
                    dash.add(new Pixel(from.lerp(boss.position(), i / (double) count), now - 1 + i / (double) count));
            }
            if (!(entity instanceof KetelEntity k)) continue;
            int current = k.steamPulse();
            Integer last = serial.put(k, current);
            if (last != null && current != last) steam.add(new Pulse(k.position(), now, current < 0));
            if (!k.ramming()) continue;
            running.add(k);
            carried |= k.dragging(mc.player);
            Vec3 forward = Vec3.directionFromRotation(0, k.getYRot()), side = new Vec3(forward.z, 0, -forward.x);
            Vec3 old = new Vec3(k.xo, k.yo, k.zo);
            if (old.distanceToSqr(k.position()) < .001) continue;
            for (int s = 0; s < 2; s++) {
                Vec3 offset = side.scale(s == 0 ? -.37 : .37);
                dust.add(new Mark(old.add(offset), k.position().add(offset), side, forward, now, k.getId() * 91 + k.tickCount * 37 + s, k.tickCount + s));
            }
        }
    }

    private static void sample(GeoBone bone, PoseStack pose, List<Vec3> out) {
        if (bone.isHidden() || out.size() > 5000) return;
        pose.pushPose();
        RenderUtils.prepMatrixForBone(pose, bone);
        for (var cube : bone.getCubes()) {
            pose.pushPose();
            RenderUtils.translateToPivotPoint(pose, cube);
            RenderUtils.rotateMatrixAroundCube(pose, cube);
            RenderUtils.translateAwayFromPivotPoint(pose, cube);
            for (var quad : cube.quads()) {
                if (quad == null) continue;
                var q = quad.vertices();
                var mat = pose.last().pose();
                Vector3f a = mat.transformPosition(new Vector3f(q[0].position()));
                Vector3f u = mat.transformPosition(new Vector3f(q[1].position())).sub(a);
                Vector3f v = mat.transformPosition(new Vector3f(q[3].position())).sub(a);
                if (!a.isFinite() || !u.isFinite() || !v.isFinite() || u.length() * v.length() < .001) continue;
                int nx = Math.min(26, (int) Math.ceil(u.length() * 5)), ny = Math.min(26, (int) Math.ceil(v.length() * 5));
                for (int i = 0; i < nx; i++)
                    for (int j = 0; j < ny; j++) {
                        Vector3f p = new Vector3f(a).fma((i + .5F) / nx, u).fma((j + .5F) / ny, v);
                        out.add(new Vec3(p.x, p.y, p.z));
                    }
            }
            pose.popPose();
        }
        for (var child : bone.getChildBones()) sample(child, pose, out);
        pose.popPose();
    }

    private static void chain(PoseStack p, GeoBone b) {
        if (b.getParent() != null) chain(p, b.getParent());
        RenderUtils.prepMatrixForBone(p, b);
    }

    @SubscribeEvent
    public static void post(GeoRenderEvent.Entity.Post e) {
        float t = e.getPartialTick();
        if (e.getEntity() instanceof BetelEntity boss && boss.warping() && !warps.containsKey(boss)) {
            PoseStack pose = new PoseStack();
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(t, boss.yBodyRotO, boss.yBodyRot)));
            List<Vec3> points = new ArrayList<>();
            for (var root : e.getModel().topLevelBones()) sample(root, pose, points);
            Collections.shuffle(points, new Random(boss.getId()));
            warps.put(boss, new Warp(boss.getPosition(t), boss.destination(), points.subList(0, Math.min(1700, points.size()))));
        }
        if (!(e.getEntity() instanceof BetelProjEntity hand) || hand.fading()) return;
        GeoBone bone = e.getModel().getBone("trail").orElse(null);
        if (bone == null) return;
        double time = hand.level().getGameTime() + (double) t;
        var q = tails.computeIfAbsent(hand, key -> new ArrayDeque<>());
        if (!q.isEmpty() && time - q.getLast().born < .16) return;
        PoseStack pose = new PoseStack();
        BetelProjRenderer.transform(pose, hand, t);
        pose.translate(0, .01, 0);
        chain(pose, bone);
        RenderUtils.translateToPivotPoint(pose, bone);
        Vector3f p = pose.last().pose().getTranslation(new Vector3f());
        if (p.isFinite()) q.addLast(new Pixel(hand.getPosition(t).add(p.x, p.y, p.z), time));
    }

    private static float random(int n) {
        n = (n ^ (n >>> 16)) * 0x7feb352d;
        n = (n ^ (n >>> 15)) * 0x846ca68b;
        return ((n ^ (n >>> 16)) & 65535) / 65536F;
    }

    private static float dither(int x, int y) {
        return (BAYER[(x & 3) + 4 * (y & 3)] + .5F) / 16F;
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || (running.isEmpty() && dust.isEmpty() && steam.isEmpty() && warps.isEmpty() && tails.isEmpty() && dash.isEmpty()))
            return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = e.getCamera().getPosition();
        var rotation = e.getCamera().rotation();
        var xAxis = rotation.transform(new org.joml.Vector3f(1, 0, 0));
        var yAxis = rotation.transform(new org.joml.Vector3f(0, 1, 0));
        Vec3 right = new Vec3(xAxis.x, xAxis.y, xAxis.z), up = new Vec3(yAxis.x, yAxis.y, yAxis.z);
        float partial = e.getPartialTick();
        NephritisTrailPass.submit(e.getPoseStack(), mc.renderBuffers().bufferSource(), (pose, buffers) -> draw(pose.last().pose(), camera, right, up, partial));
    }

    private static void draw(Matrix4f mat, Vec3 camera, Vec3 right, Vec3 up, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var previous = RenderSystem.getShader();
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE), write = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        float[] tint = RenderSystem.getShaderColor().clone();
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            double now = mc.level.getGameTime() + (double) partial;
            for (Mark mark : dust)
                smoke(b, mat, mark, mark.from.subtract(camera), mark.to.subtract(camera), (float) (now - mark.born), right, up);
            for (var entry : warps.entrySet()) {
                BetelEntity boss = entry.getKey();
                if (!boss.warping()) continue;
                Warp w = entry.getValue();
                double t = boss.elapsed(partial) / BetelEntity.WARP_TIME;
                int i = 0;
                for (Vec3 p : w.shape) {
                    int k = ++i * 67;
                    double f = smooth((t - .19 * random(k)) / .79);
                    double wave = Math.sin(f * Math.PI);
                    Vec3 at = w.start.lerp(w.end, f).add(p).add((random(k + 1) - .5) * wave * 3.4, (random(k + 2) * 3 - .5) * wave, (random(k + 3) - .5) * wave * 3.4);
                    double size = .043 + .052 * random(k + 4);
                    double fade = smooth(t * 5) * smooth((1 - t) * 5);
                    dot(b, mat, at.subtract(camera), right, up, size, JADE[k & 3], fade, i, i >> 3);
                }
            }
            for (var q : tails.values()) {
                Pixel prev = null;
                for (Pixel next : q) {
                    if (prev != null) {
                        int n = Math.min(48, (int) Math.ceil(next.pos.distanceTo(prev.pos) / .085));
                        for (int i = 0; i < n; i++) {
                            double f = i / (double) n;
                            Vec3 at = prev.pos.lerp(next.pos, f).subtract(camera);
                            double life = 1 - (now - Mth.lerp(f, prev.born, next.born)) / 7;
                            for (int j = -3; j <= 3; j++)
                                dot(b, mat, at.add(up.scale(j * .078)), right, up, .044, j == 0 ? 0xB3FCFF : 0x00FFBB, life * (1 - .21 * Math.abs(j)), i + (int) (next.born * 6), j);
                        }
                    }
                    prev = next;
                }
            }
            for (Pixel mark : dash) {
                double life = 1 - (now - mark.born) / 9;
                int seed = (int) (mark.born * 23);
                for (int i = 0; i < 46; i++) {
                    Vec3 at = mark.pos.subtract(camera).add(right.scale((random(seed + i) - .5) * 1.85)).add(0, .35 + i * .11, 0);
                    dot(b, mat, at, right, up, .105, i % 12 == 0 ? 0xB3FCFF : 0x16FAB7, life * .89, i, seed);
                }
            }
            for (Pulse puff:steam) plume(b,mat,puff,now-puff.born,camera,right,up);
            for (KetelEntity k:running) bow(b,mat,k,now,partial,camera,right,up);
            BufferUploader.drawWithShader(b.end());
        } finally {
            RenderSystem.setShaderColor(tint[0], tint[1], tint[2], tint[3]);
            if (cull) RenderSystem.enableCull();
            else RenderSystem.disableCull();
            RenderSystem.depthMask(write);
            if (depth) RenderSystem.enableDepthTest();
            else RenderSystem.disableDepthTest();
            if (blend) RenderSystem.enableBlend();
            else RenderSystem.disableBlend();
            if (previous != null) RenderSystem.setShader(() -> previous);
        }
    }


    private static void dot(BufferBuilder b, Matrix4f m, Vec3 p, Vec3 right, Vec3 up, double size, int rgb, double alpha, int x, int y) {
        if (alpha < .02 || p.lengthSqr() < .1 || dither(x, y) > alpha * 1.5) return;
        tile(b, m, p.x, p.y, p.z, right.scale(size), up.scale(size), rgb, (int) (Math.min(1, alpha) * 225));
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private record Lobe(double x, double y, double z, double radius) {
    }

    private static void smoke(BufferBuilder b, Matrix4f mat, Mark m, Vec3 from, Vec3 to, float age, Vec3 right, Vec3 up) {
        double t = age / SMOKE_LIFE;
        double expand = 1 - Math.pow(1 - t, 3);
        double growth = (.36 + .76 * expand) * (1 - .49 * smooth((t - .62) / .38));
        int sign = (m.step & 1) == 0 ? 1 : -1;
        int k = m.seed;
        double size = SMOKE_SIZE * (.19 + .15 * random(k + 14)) * growth;
        double spin = t * 4.6 + random(k + 8) * 2.1;
        double lateral = .065 + (.16 + .20 * random(k + 3)) * expand + .066 * Math.sin(spin);
        double height = .05 + size * .45 + t * (.29 + .36 * random(k + 1)) + .08 * Math.sin(t * Math.PI);
        Vec3 center = from.lerp(to, .35).add(m.side.scale(sign * lateral)).subtract(m.forward.scale(.06 + expand * (.23 + .18 * random(k + 2)))).add(0, height, 0);
        if (center.lengthSqr() < .12) return;
        double opacity = smooth(age / 1.25) * (1 - smooth((t - .44) / .56));
        if (opacity <= .02) return;
        cloud(b,mat,m,center,right,up,k,t,size,opacity,height,spin,sign,false);
    }

    // Each puff is a depth-shaded cluster. Floor puffs roll outwards, vents curl upwards.
    private static void plume(BufferBuilder b, Matrix4f m, Pulse puff, double age,
                              Vec3 camera, Vec3 right, Vec3 up) {
        int count=puff.finale?27:15;
        for (int i=0;i<count;i++) {
            int seed=i*211+(int)(puff.born%10007);
            double t=(age-random(seed+2)*2.4)/21;
            if (t<=0 || t>=1) continue;
            double expand=1-Math.pow(1-t,3);
            boolean vent=i%4==0;
            double turn=i*2.39996+seed*.001+Math.sin(t*4+i)*.14;
            Vec3 dir=new Vec3(Math.cos(turn),0,Math.sin(turn));
            Vec3 side=new Vec3(-dir.z,0,dir.x);
            double size=(puff.finale?.83:.61)*(.74+random(seed+4)*.52)*(.23+.88*expand);
            double reach=(vent?1.28:puff.finale?5.3:3.1)*(.78+.36*random(seed+5));
            double height=vent?.64+t*2.36:size*.52+.46*t*t;
            Vec3 center=puff.pos.subtract(camera).add(dir.scale(.72+reach*expand))
                    .add(side.scale(.26*Math.sin(6*t+i))).add(0,height,0);
            if (center.lengthSqr()<.55 || center.lengthSqr()>64*64) continue;
            double opacity=smooth(t*7)*(1-smooth((t-.4)/.6));
            if (opacity<.025) continue;
            Mark basis=new Mark(center,center,side,dir,puff.born,seed,i);
            cloud(b,m,basis,center,right,up,seed,t,size,opacity,height,5.3*t+random(seed)*4,(i&1)==0?1:-1,true);
        }
    }

    // Rings cut through a paraboloid on a fixed pixel grid in Ketel's local coordinates.
    private static void bow(BufferBuilder b,Matrix4f m,KetelEntity k,double now,float partial,
                            Vec3 camera,Vec3 right,Vec3 up) {
        Vec3 dir=Vec3.directionFromRotation(0,k.getYRot()), side=new Vec3(dir.z,0,-dir.x);
        Vec3 origin=k.getPosition(partial).subtract(camera).add(0,1.68,0);
        double pitch=.125;
        Vec3 u=right.scale(.076), v=up.scale(.076);
        for (int y=-15;y<=15;y++) for (int x=-15;x<=15;x++) {
            double r=Math.sqrt(x*x+y*y)/14;
            if (r>1.09) continue;
            double a=Math.atan2(y,x);
            double ripple=.048*Math.sin(5*a-now*.52)+.028*Math.cos(9*a+now*.68);
            double ring=r+ripple;
            double sweep=now*.34+2*a;
            double band=ring*3.35-sweep*.34;
            band-=Math.floor(band);
            boolean crest=Math.abs(ring-.77)<.068 || (ring<.53 && band<.2);
            double cover=crest?.98:.25+.29*Math.cos(band*6.283);
            if (ring>.85) cover=.58*(1-smooth((ring-.85)/.22));
            if (r<.22) cover=1;
            if (cover<dither(x,y)) continue;
            double depth=Math.rint((2.68-2.24*r*r+ripple)*8)*pitch;
            Vec3 p=origin.add(dir.scale(depth)).add(side.scale(x*pitch)).add(0,y*pitch,0);
            if (p.lengthSqr()<.7) continue;
            int rgb=r<.2 || (crest && band<.48)?0xB3FCFF:crest?0x00FFBB:ring>.82?0x0095A6:0x16FAB7;
            tile(b,m,p.x,p.y,p.z,u,v,rgb,crest?224:r<.22?232:126);
        }
        // Broken trailing arcs and tapered speed streaks leave a hollow centre.
        for (int i=0;i<32;i++) {
            double angle=i*Math.PI/16+.09*Math.sin(now*.28+i);
            Vec3 radial=side.scale(Math.cos(angle)).add(0,Math.sin(angle),0);
            int n=8+(int)(random(i*173)*24);
            for (int j=0;j<n;j++) {
                double t=j/(double)n;
                if (dither(i,j)>1.08-t*t || Math.sin(j*.62+now*.85+i)<-.84) continue;
                double r=Math.rint((1.3+.44*t+.14*Math.sin(t*4+i+now*.37))*8)*pitch;
                Vec3 p=origin.add(dir.scale(1.4-j*pitch)).add(radial.scale(r));
                if (p.lengthSqr()<.7) continue;
                tile(b,m,p.x,p.y,p.z,u,v,j<4?0xB3FCFF:0x00FFBB,(int)(210*(1-t)));
            }
        }
    }

    private static void cloud(BufferBuilder b,Matrix4f mat,Mark m,Vec3 center,Vec3 right,Vec3 up,
                              int k,double t,double size,double opacity,double height,double spin,int sign,boolean cyan) {
        Vec3 view = right.cross(up);
        int res = center.lengthSqr() > 625 ? 3 : center.lengthSqr() > 144 ? 5 : 8;
        double pitch = size / res;
        Vec3 xAxis = right.scale(pitch), yAxis = up.scale(pitch);
        Vec3 dx = xAxis.scale(.505), dy = yAxis.scale(.505);
        Lobe[] cloud = new Lobe[5];
        cloud[0] = new Lobe(0, 0, 0, .93);
        for (int n = 1; n <= 4; ++n) {
            double turn = spin * .59 + n * 2.4;
            double spread = n == 4 ? 1.12 + .54 * t : .68 + .26 * random(k + 23 * n);
            double r = n == 4 ? .25 + .10 * random(k + 4) : .49 + .24 * random(k + n * 7);
            Vec3 offset = m.side.scale(sign * spread * Math.cos(turn)).add(m.forward.scale(.49 * Math.sin(turn * 1.38))).add(0, spread * .79 * Math.sin(turn), 0);
            cloud[n] = new Lobe(offset.dot(right), offset.dot(up), offset.dot(view), r);
        }
        int limit = res * 2;
        for (int y = -limit; y <= limit; ++y) {
            double py = y / (double) res;
            if (height + py * size * up.y < -.025 && up.y > .9) continue;
            for (int x = -limit; x <= limit; ++x) {
                double px = x / (double) res;
                double z = -10, shade = 0, rim = 0;
                for (Lobe l : cloud) {
                    double sx = px - l.x, sy = py - l.y;
                    double depth2 = l.radius * l.radius - sx * sx - sy * sy;
                    if (depth2 <= 0) continue;
                    double normal = Math.sqrt(depth2);
                    if (l.z + normal <= z) continue;
                    z = l.z + normal;
                    rim = normal / l.radius;
                    shade = (.84 * sy - .33 * sx + .39 * normal) / l.radius + .10 * py;
                }
                if (z < -9) continue;
                float d = dither(x + k, y);
                double cover = 1.28 * opacity + rim * .34 - .23;
                if (cover < d) continue;
                double tone = shade + .19 * (d - .5);
                int rgb = tone > .85 ? 0xFFFFFF : tone > .54 ? 0xF3F5F6 : tone > -.12 ? 0xADB7C0 : 0x818D99;
                if (rim < .25 && tone < .48) rgb = 0x7F8A95;
                if (cyan) {
                    rgb=tone>.79?0x99FFE6:tone>.39?0x36FFC6:tone>-.08?0x00FFBB:0x00AD91;
                    if (rim<.24 && tone<.43) rgb=0x008782;
                }
                int alpha = (int) (opacity * (tone > .54 ? 210 : 148) * (.70 + .30 * rim));
                double px0 = center.x + xAxis.x * x + yAxis.x * y;
                double py0 = center.y + xAxis.y * x + yAxis.y * y;
                double pz0 = center.z + xAxis.z * x + yAxis.z * y;
                tile(b, mat, px0, py0, pz0, dx, dy, rgb, alpha);
            }
        }
    }

    private static void tile(BufferBuilder b, Matrix4f m, double x, double y, double z, Vec3 u, Vec3 v, int rgb, int alpha) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, blue = rgb & 255;
        b.vertex(m, (float) (x - u.x - v.x), (float) (y - u.y - v.y), (float) (z - u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x - v.x), (float) (y + u.y - v.y), (float) (z + u.z - v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x + u.x + v.x), (float) (y + u.y + v.y), (float) (z + u.z + v.z)).color(r, g, blue, alpha).endVertex();
        b.vertex(m, (float) (x - u.x + v.x), (float) (y - u.y + v.y), (float) (z - u.z + v.z)).color(r, g, blue, alpha).endVertex();
    }

}
