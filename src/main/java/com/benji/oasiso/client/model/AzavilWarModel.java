package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.AzavilWarEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AzavilWarModel extends GeoModel<AzavilWarEntity> {
    @Override
    public ResourceLocation getModelResource(AzavilWarEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/azavil_war.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(AzavilWarEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/azavil_war.png");
    }

    @Override
    public ResourceLocation getAnimationResource(AzavilWarEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/azavil_war.animation.json");
    }
}