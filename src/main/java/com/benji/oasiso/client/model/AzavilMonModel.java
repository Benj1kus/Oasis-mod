package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.AzavilMonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AzavilMonModel extends GeoModel<AzavilMonEntity> {
    @Override
    public ResourceLocation getModelResource(AzavilMonEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/azavil_mon.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(AzavilMonEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/azavil_mon.png");
    }

    @Override
    public ResourceLocation getAnimationResource(AzavilMonEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/azavil_mon.animation.json");
    }
}