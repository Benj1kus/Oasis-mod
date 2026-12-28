package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.MaronetteEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MaronetteModel extends GeoModel<MaronetteEntity> {
    @Override
    public ResourceLocation getModelResource(MaronetteEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/maronette.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MaronetteEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/maronette.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MaronetteEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/maronette.animation.json");
    }
}