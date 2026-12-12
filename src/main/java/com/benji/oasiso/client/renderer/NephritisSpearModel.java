package com.benji.oasiso.client.renderer;

import com.benji.oasiso.Oasiso;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.*;

@Mod.EventBusSubscriber(modid = Oasiso.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NephritisSpearModel {
    private NephritisSpearModel() {
    }

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((id, original) -> {
            if (!id.toString().equals(Oasiso.MODID + ":nephritis_spear#inventory")) return original;
            TextureAtlasSprite sprite = original.getParticleIcon();
            if (!sprite.contents().name().getPath().equals("item/nephritis_spear")) return original;
            List<BakedQuad> mesh = buildMesh(sprite, id);
            if (mesh.isEmpty()) return original;

            ItemOverrides poses = new ItemOverrides() {
                private final Map<BakedModel, BakedModel> variants = new IdentityHashMap<>();

                @Override
                public BakedModel resolve(BakedModel base, ItemStack stack, ClientLevel level, LivingEntity holder, int seed) {
                    BakedModel selected = original.getOverrides().resolve(original, stack, level, holder, seed);
                    if (selected == original || selected == null) return base;
                    if (selected.getParticleIcon() != sprite) return selected;
                    return variants.computeIfAbsent(selected, variant -> withMesh(variant, mesh, variant.getOverrides()));
                }
            };
            return withMesh(original, mesh, poses);
        });
    }

    private static BakedModel withMesh(BakedModel source, List<BakedQuad> mesh, ItemOverrides poses) {
        Map<Direction, List<BakedQuad>> sides = new EnumMap<>(Direction.class);
        for (Direction d : Direction.values()) sides.put(d, List.of());
        return new SimpleBakedModel(mesh, sides, source.useAmbientOcclusion(), source.usesBlockLight(), source.isGui3d(), source.getParticleIcon(), source.getTransforms(), poses);
    }

    private static boolean clear(SpriteContents pixels, int x, int y) {
        return x < 0 || y < 0 || x >= pixels.width() || y >= pixels.height() || pixels.isTransparent(0, x, y);
    }

    private static List<BakedQuad> buildMesh(TextureAtlasSprite sprite, ResourceLocation id) {
        SpriteContents pixels = sprite.contents();
        int w = pixels.width(), h = pixels.height();
        List<BakedQuad> faces = new ArrayList<>();
        FaceBakery bakery = new FaceBakery();
        Direction[] directions = Direction.values();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (clear(pixels, x, y)) continue;
                Vector3f min = new Vector3f(16f * x / w, 16f * (h - y - 1) / h, 7.5f);
                Vector3f max = new Vector3f(16f * (x + 1) / w, 16f * (h - y) / h, 8.5f);
                float u = (x + 0.5f) * 16f / w;
                float v = (y + 0.5f) * 16f / h;
                BlockElementFace face = new BlockElementFace(null, -1, "#layer0", new BlockFaceUV(new float[]{u, v, u, v}, 0));
                for (Direction d : directions) {
                    if (d.getAxis() != Direction.Axis.Z && !clear(pixels, x + d.getStepX(), y - d.getStepY())) continue;
                    faces.add(bakery.bakeQuad(min, max, face, sprite, d, BlockModelRotation.X0_Y0, null, true, id));
                }
            }
        }
        return List.copyOf(faces);
    }
}
