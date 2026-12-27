package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.RalseiaEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class RalseiaModel extends GeoModel<RalseiaEntity> {
    @Override
    public ResourceLocation getModelResource(RalseiaEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/ralseia.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(RalseiaEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/ralseia.png");
    }

    @Override
    public ResourceLocation getAnimationResource(RalseiaEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/ralseia.animation.json");
    }
}