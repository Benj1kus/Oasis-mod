package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.KetelEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class KetelModel extends GeoModel<KetelEntity> {
    @Override
    public ResourceLocation getModelResource(KetelEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/ketel.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(KetelEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/ketel.png");
    }

    @Override
    public ResourceLocation getAnimationResource(KetelEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/ketel.animation.json");
    }
}