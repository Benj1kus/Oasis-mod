package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.BetelProjEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BetelProjModel extends GeoModel<BetelProjEntity> {
    @Override
    public ResourceLocation getModelResource(BetelProjEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/betel_proj.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BetelProjEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/betel.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BetelProjEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/betel_proj.animation.json");
    }
}