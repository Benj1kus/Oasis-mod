package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.ScarabQueenEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ScarabQueenModel extends GeoModel<ScarabQueenEntity> {
    @Override
    public ResourceLocation getModelResource(ScarabQueenEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/scarab_queen.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ScarabQueenEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/scarab_queen.png");
    }

    @Override
    public ResourceLocation getAnimationResource(ScarabQueenEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/scarab_queen.animation.json");
    }
}