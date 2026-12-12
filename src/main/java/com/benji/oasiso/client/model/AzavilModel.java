package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.AzavilEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AzavilModel extends GeoModel<AzavilEntity> {
    @Override
    public ResourceLocation getModelResource(AzavilEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/azavil.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(AzavilEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/azavil.png");
    }

    @Override
    public ResourceLocation getAnimationResource(AzavilEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/azavil.animation.json");
    }
}