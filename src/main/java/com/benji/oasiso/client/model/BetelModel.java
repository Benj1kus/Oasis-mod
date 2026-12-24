package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.BetelEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BetelModel extends GeoModel<BetelEntity> {
    @Override
    public ResourceLocation getModelResource(BetelEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/betel.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BetelEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/betel.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BetelEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/betel.animation.json");
    }
}