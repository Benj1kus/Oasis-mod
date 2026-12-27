package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ToolActions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

import java.util.List;

final class RalseiaBolt {
    private static final float SHIELD_CHANCE = .80F;
    private int lastShield = -1;
    private int ignoreUntil;
    private static final float SPECIAL_CHANCE = .30F;
    private static final double BLAST_RADIUS = 1.65;
    private static final double HIT_RADIUS = .30;
    private static final float DAMAGE = 5F;
    private static final double SPEED = 3.45;
    private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "ralseia_bolt"));

    private static final Vec3[] MUZZLE = {new Vec3(-0.7397, 2.8992, 2.3650), new Vec3(-0.9886, 2.9182, 2.3779), new Vec3(-1.0103, 2.6771, 2.3155), new Vec3(-0.7613, 2.6581, 2.3027), new Vec3(-0.8637, 2.2250, 1.4961), new Vec3(-1.1128, 2.2463, 1.4985), new Vec3(-1.1340, 2.0050, 1.4366), new Vec3(-0.8849, 1.9837, 1.4341), new Vec3(0.7897, 2.1927, 1.5344), new Vec3(1.0396, 2.1961, 1.5425), new Vec3(1.0447, 1.9521, 1.4881), new Vec3(0.7949, 1.9487, 1.4800),
            new Vec3(-2.2093, 1.7489, .4213), new Vec3(-2.3893, 1.9208, .4483),
            new Vec3(-2.4023, 1.9406, .1571), new Vec3(-2.2223, 1.7687, .1301),
            new Vec3(2.1778, 2.0520, .1902), new Vec3(2.3293, 2.2498, .1660),
            new Vec3(2.2926, 2.2522, -.1233), new Vec3(2.1411, 2.0544, -.0991),
            new Vec3(1.9015, 2.3731, 1.2502),
            new Vec3(1.9304, 2.4187, 1.4942),
            new Vec3(1.9462, 2.1732, 1.5382),
            new Vec3(1.9173, 2.1276, 1.2942),
            new Vec3(1.7572, 2.8171, -0.5224),
            new Vec3(1.7147, 2.8608, -0.7647),
            new Vec3(1.6932, 2.6152, -0.8053),
            new Vec3(1.7357, 2.5714, -0.5629),
    };

    private Vec3 velocity;
    private final boolean explosive;
    private int bounces;
    private final int id;
    private Vec3 pos;
    private int age;

    private RalseiaBolt(Vec3 pos, Vec3 velocity, int id, RalseiaEntity boss) {
        var rng = boss.getRandom();
        boolean special = rng.nextFloat() < SPECIAL_CHANCE;
        explosive = special && rng.nextBoolean();
        bounces = special && !explosive ? 1 + rng.nextInt(2) : 0;
        this.pos = pos;
        this.velocity = velocity;
        this.id = id;
    }

    static void launch(ServerLevel level, RalseiaEntity boss, int barrel, float yaw, Vec3 goal, List<RalseiaBolt> out) {
        Vec3 muzzle = boss.position().add(MUZZLE[barrel].yRot(-yaw * (float) Math.PI / 180));
        Vec3 velocity = goal.subtract(muzzle).normalize().scale(SPEED);
        int id = boss.getRandom().nextInt();
        RalseiaBolt bolt = new RalseiaBolt(muzzle, velocity, id, boss);
        BlockHitResult wall = clip(level, boss, boss.getBoundingBox().getCenter(), muzzle);
        if (wall.getType() == HitResult.Type.BLOCK) {
            bolt.velocity = muzzle.subtract(boss.getBoundingBox().getCenter()).normalize().scale(SPEED);
            if (!bolt.wall(level, boss, wall)) out.add(bolt);
            return;
        }
        out.add(bolt);
        int port = barrel < 12 ? barrel : 4 + (barrel - 12) % 8;
        RalseiaVolley.send(boss, id, port, muzzle, velocity);
    }

    private static BlockHitResult clip(ServerLevel world, RalseiaEntity boss, Vec3 a, Vec3 b) {
        return world.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
    }

    boolean advance(ServerLevel world, RalseiaEntity boss) {
        if (++age == 1) return false;
        if (age > 34) {
            RalseiaVolley.send(boss, id, RalseiaVolley.EXPIRE, pos, Vec3.ZERO);
            return true;
        }
        BlockHitResult block = clip(world, boss, pos, pos.add(velocity));
        Vec3 end = block.getLocation();
        Player target = null;
        for (Player p : world.getEntitiesOfClass(Player.class, new AABB(pos, end).inflate(HIT_RADIUS + .03))) {
            if (immune(p) || !p.isAlive() || p.isSpectator() || p.isCreative() || boss.isAlliedTo(p)) continue;
            AABB hit = p.getBoundingBox().inflate(HIT_RADIUS);
            Vec3 q = hit.contains(pos) ? pos : hit.clip(pos, end).orElse(null);
            if (q != null) {
                target = p;
                end = q;
            }
        }
        if (target != null) {
            if (deflect(world, boss, target, end)) return false;
            if (explosive) burst(world, boss, end, Vec3.ZERO, target);
            else {
                hit(world, boss, target, DAMAGE);
                impactSound(world, end, false);
                RalseiaVolley.send(boss, id, RalseiaVolley.PLAYER, end, velocity.normalize().scale(-1));
            }
            return true;
        }
        if (block.getType() == HitResult.Type.BLOCK && wall(world, boss, block)) return true;
        if (block.getType() != HitResult.Type.BLOCK) pos = end;
        return false;
    }

    private boolean immune(Player p) {
        return (p.getId() == lastShield && age <= ignoreUntil)
                || (p instanceof net.minecraft.server.level.ServerPlayer sp
                && com.benji.oasiso.common.queen.QueenDuel.held(sp));
    }

    private boolean deflect(ServerLevel world, RalseiaEntity boss, Player player, Vec3 contact) {
        if (!player.isBlocking() || !player.getUseItem().canPerformAction(ToolActions.SHIELD_BLOCK))
            return false;
        Vec3 normal = player.getLookAngle();
        double incidence = velocity.dot(normal);
        if (incidence >= 0 || world.random.nextFloat() >= SHIELD_CHANCE) return false;
        Vec3 reflected = velocity.subtract(normal.scale(2 * incidence));
        velocity = new Vec3(reflected.x, Math.max(.18, reflected.y), reflected.z)
                .normalize().scale(velocity.length() * .87);
        pos = contact.add(velocity.normalize().scale(.04));
        lastShield = player.getId();
        ignoreUntil = age + 2;
        world.playSound(null, contact.x, contact.y, contact.z, SoundEvents.SHIELD_BLOCK,
                SoundSource.PLAYERS, .72F, 1.42F + world.random.nextFloat() * .2F);
        RalseiaVolley.send(boss, id, RalseiaVolley.BOUNCE, pos, velocity);
        return true;
    }

    private boolean wall(ServerLevel world, RalseiaEntity boss, BlockHitResult block) {
        Vec3 at = block.getLocation();
        Vec3 n = Vec3.atLowerCornerOf(block.getDirection().getNormal());
        if (explosive) {
            burst(world, boss, at, n, null);
            return true;
        }
        if (bounces > 0 && velocity.dot(n) < -.001 && !block.isInside()) {
            bounces--;
            velocity = velocity.subtract(n.scale(2 * velocity.dot(n))).scale(.87);
            pos = at.add(n.scale(.035));
            world.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE,
                    .32F, 1.68F + world.random.nextFloat() * .28F);
            RalseiaVolley.send(boss, id, RalseiaVolley.BOUNCE, pos, velocity);
            return false;
        }
        impactSound(world, at, false);
        RalseiaVolley.send(boss, id, RalseiaVolley.BLOCK, at, n);
        return true;
    }

    private void burst(ServerLevel world, RalseiaEntity boss, Vec3 at, Vec3 n, Player direct) {
        Vec3 center = at.add(n.scale(.04));
        if (direct != null) hit(world, boss, direct, DAMAGE);
        for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(BLAST_RADIUS))) {
            if (p == direct || immune(p) || !p.isAlive() || p.isSpectator() || p.isCreative() || boss.isAlliedTo(p)) continue;
            AABB box = p.getBoundingBox();
            Vec3 closest = new Vec3(Math.max(box.minX, Math.min(box.maxX, center.x)),
                    Math.max(box.minY, Math.min(box.maxY, center.y)),
                    Math.max(box.minZ, Math.min(box.maxZ, center.z)));
            double d = center.distanceTo(closest);
            if (d > BLAST_RADIUS || clip(world, boss, center, box.getCenter()).getType() == HitResult.Type.BLOCK) continue;
            hit(world, boss, p, DAMAGE * (float)(1 - .65 * d / BLAST_RADIUS));
        }
        impactSound(world, at, true);
        RalseiaVolley.send(boss, id, RalseiaVolley.BURST, at, n);
    }

    private static void impactSound(ServerLevel world, Vec3 at, boolean blast) {
        world.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE,
                blast ? .72F : .36F, (blast ? .90F : 1.65F) + world.random.nextFloat() * .18F);
    }

    private void hit(ServerLevel world, RalseiaEntity boss, Player p, float damage) {
        var type = world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE);
        if (p.hurt(new DamageSource(type, boss), damage)) {
            Vec3 d = velocity.multiply(1, 0, 1).normalize();
            p.push(d.x * .16, .085, d.z * .16);
            p.hurtMarked = true;
        }
    }
}
