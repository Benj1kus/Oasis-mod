package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.entity.QueenProjEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class QueenProjModel extends GeoModel<QueenProjEntity> {
    @Override
    public ResourceLocation getModelResource(QueenProjEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/queen_proj.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(QueenProjEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/entity/queen_proj.png");
    }

    @Override
    public ResourceLocation getAnimationResource(QueenProjEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/queen_proj.animation.json");
    }
}