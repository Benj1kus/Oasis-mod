package com.benji.oasiso.client.soulcast;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.util.RenderUtils;

/**
 * Feed the animated player pose into Forge's normal armor pipeline.
 */
final class SoulCastArmor implements RenderLayerParent<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
    private static SoulCastArmor cached;
    private final Object owner;
    private final HumanoidModel<AbstractClientPlayer> rig;
    private final HumanoidArmorLayer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>,
            HumanoidModel<AbstractClientPlayer>> layer;
    private boolean hideHead;

    private SoulCastArmor(Minecraft mc, Object owner) {
        this.owner = owner;
        var models = mc.getEntityModels();
        rig = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        HumanoidModel<AbstractClientPlayer> inner = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        HumanoidModel<AbstractClientPlayer> outer = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        layer = new HumanoidArmorLayer<>(this, inner, outer, mc.getModelManager()) {
            @Override
            protected Model getArmorModelHook(AbstractClientPlayer player, ItemStack stack, EquipmentSlot slot,
                                              HumanoidModel<AbstractClientPlayer> original) {
                if (hideHead && slot == EquipmentSlot.HEAD) {
                    original.setAllVisible(false);
                    return original;
                }
                return super.getArmorModelHook(player, stack, slot, original);
            }
        };
    }

    @Override
    public HumanoidModel<AbstractClientPlayer> getModel() {
        return rig;
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) {
        return player.getSkinTextureLocation();
    }

    static void draw(SoulPlayerVisual visual, GeoRenderer<SoulPlayerVisual> renderer, PoseStack pose,
                     MultiBufferSource buffers, int light, boolean hideHead) {
        var mc = Minecraft.getInstance();
        var owner = mc.getEntityRenderDispatcher().getRenderer(visual.player);
        if (cached == null || cached.owner != owner) cached = new SoulCastArmor(mc, owner);
        cached.render(visual.player, renderer, pose, buffers, light, hideHead);
    }

    private void render(AbstractClientPlayer player, GeoRenderer<SoulPlayerVisual> renderer, PoseStack pose,
                        MultiBufferSource buffers, int light, boolean firstPerson) {
        hideHead = firstPerson;
        rig.young = false;
        rig.riding = player.isPassenger();
        rig.crouching = player.isCrouching();
        var model = renderer.getGeoModel();
        bind(rig.head, model.getBone("Head").orElse(null));
        rig.hat.copyFrom(rig.head);
        bind(rig.body, model.getBone("Body").orElse(null));
        bind(rig.rightArm, model.getBone("Right Arm").orElse(null));
        bind(rig.leftArm, model.getBone("Left Arm").orElse(null));
        bind(rig.rightLeg, model.getBone("Right Leg").orElse(null));
        bind(rig.leftLeg, model.getBone("Left Leg").orElse(null));

        var mc = Minecraft.getInstance();
        var main = mc.renderBuffers().bufferSource();
        boolean separate = buffers instanceof MultiBufferSource.BufferSource && buffers != main;
        if (separate) ((MultiBufferSource.BufferSource) buffers).endBatch();
        pose.pushPose();
        try {
            model.getBone("player").ifPresent(root -> RenderUtils.prepMatrixForBone(pose, root));
            pose.translate(0, 1.5, 0);
            pose.scale(-1, -1, 1);
            float partial = mc.getFrameTime();
            layer.render(pose, separate ? main : buffers, light, player,
                    player.walkAnimation.position(partial), player.walkAnimation.speed(partial),
                    partial, player.tickCount + partial, player.yHeadRot - player.yBodyRot, player.getXRot());
            if (separate) main.endBatch();
        } finally {
            pose.popPose();
            hideHead = false;
        }
    }

    private static void relativePose(PoseStack pose, GeoBone bone) {
        if (bone == null || "player".equals(bone.getName())) return;
        relativePose(pose, bone.getParent());
        RenderUtils.prepMatrixForBone(pose, bone);
    }

    private static void bind(ModelPart part, GeoBone bone) {
        part.resetPose();
        part.xScale = part.yScale = part.zScale = 1;
        if (bone == null) return;

        PoseStack chain = new PoseStack();
        relativePose(chain, bone);
        Matrix4f m = new Matrix4f().translation(0, 1.5F, 0).scale(-1, -1, 1)
                .mul(chain.last().pose())
                .translate(bone.getPivotX() / 16F, bone.getPivotY() / 16F, bone.getPivotZ() / 16F)
                .scale(-1, -1, 1);
        part.setPos(m.m30() * 16F, m.m31() * 16F, m.m32() * 16F);
        Vector3f scale = m.getScale(new Vector3f());
        part.xScale = scale.x;
        part.yScale = scale.y;
        part.zScale = scale.z;
        if (Math.min(scale.x, Math.min(scale.y, scale.z)) < .0001F) return;
        Vector3f r = m.getUnnormalizedRotation(new Quaternionf()).normalize().getEulerAnglesZYX(new Vector3f());
        part.setRotation(r.x, r.y, r.z);
    }
}
