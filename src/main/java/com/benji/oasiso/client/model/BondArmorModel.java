package com.benji.oasiso.client.model;

import com.benji.oasiso.Oasiso;
import com.benji.oasiso.common.item.BondArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BondArmorModel extends GeoModel<BondArmorItem> {
    @Override
    public ResourceLocation getModelResource(BondArmorItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "geo/azavil_bond.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BondArmorItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "textures/models/armor/azavil_bond.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BondArmorItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(Oasiso.MODID, "animations/azavil_bond.animation.json");
    }
}