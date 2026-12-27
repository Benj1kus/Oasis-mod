package com.benji.oasiso.common.entity;

import com.benji.oasiso.Oasiso;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

import java.util.List;

final class RalseiaBolt {
    private static final float DAMAGE = 5F;
    private static final double SPEED = 3.45;
    private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "ralseia_bolt"));

    private static final Vec3[] MUZZLE = {new Vec3(-0.7397, 2.8992, 2.3650), new Vec3(-0.9886, 2.9182, 2.3779), new Vec3(-1.0103, 2.6771, 2.3155), new Vec3(-0.7613, 2.6581, 2.3027), new Vec3(-0.8637, 2.2250, 1.4961), new Vec3(-1.1128, 2.2463, 1.4985), new Vec3(-1.1340, 2.0050, 1.4366), new Vec3(-0.8849, 1.9837, 1.4341), new Vec3(0.7897, 2.1927, 1.5344), new Vec3(1.0396, 2.1961, 1.5425), new Vec3(1.0447, 1.9521, 1.4881), new Vec3(0.7949, 1.9487, 1.4800),};

    private final Vec3 velocity;
    private final int id;
    private Vec3 pos;
    private int age;

    private RalseiaBolt(Vec3 pos, Vec3 velocity, int id) {
        this.pos = pos;
        this.velocity = velocity;
        this.id = id;
    }

    static void launch(ServerLevel level, RalseiaEntity boss, int barrel, float yaw, Vec3 goal, List<RalseiaBolt> out) {
        Vec3 muzzle = boss.position().add(MUZZLE[barrel].yRot(-yaw * (float) Math.PI / 180));
        Vec3 velocity = goal.subtract(muzzle).normalize().scale(SPEED);
        int id = boss.getRandom().nextInt();
        BlockHitResult wall = clip(level, boss, boss.getBoundingBox().getCenter(), muzzle);
        if (wall.getType() == HitResult.Type.BLOCK) {
            RalseiaVolley.send(boss, id, -1, wall.getLocation(), Vec3.atLowerCornerOf(wall.getDirection().getNormal()));
            return;
        }
        out.add(new RalseiaBolt(muzzle, velocity, id));
        RalseiaVolley.send(boss, id, barrel, muzzle, velocity);
    }

    private static BlockHitResult clip(ServerLevel world, RalseiaEntity boss, Vec3 a, Vec3 b) {
        return world.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
    }

    boolean advance(ServerLevel world, RalseiaEntity boss) {
        if (++age == 1) return false;
        BlockHitResult block = clip(world, boss, pos, pos.add(velocity));
        Vec3 end = block.getLocation();
        Player target = null;
        for (Player p : world.getEntitiesOfClass(Player.class, new AABB(pos, end).inflate(.12))) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || boss.isAlliedTo(p)) continue;
            AABB hit = p.getBoundingBox().inflate(.09);
            Vec3 q = hit.contains(pos) ? pos : hit.clip(pos, end).orElse(null);
            if (q != null) {
                target = p;
                end = q;
            }
        }
        if (target != null) {
            var type = world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE);
            if (target.hurt(new DamageSource(type, boss), DAMAGE)) {
                Vec3 d = velocity.multiply(1, 0, 1).normalize();
                target.push(d.x * .16, .085, d.z * .16);
                target.hurtMarked = true;
            }
            RalseiaVolley.send(boss, id, -2, end, Vec3.ZERO);
            return true;
        }
        if (block.getType() == HitResult.Type.BLOCK) {
            RalseiaVolley.send(boss, id, -1, end, Vec3.atLowerCornerOf(block.getDirection().getNormal()));
            return true;
        }
        pos = end;
        return age >= 34;
    }
}
