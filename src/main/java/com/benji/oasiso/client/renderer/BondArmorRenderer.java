package com.benji.oasiso.client.renderer;

import com.benji.oasiso.client.model.BondArmorModel;
import com.benji.oasiso.common.item.BondArmorItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class BondArmorRenderer extends GeoArmorRenderer<BondArmorItem> {
    public BondArmorRenderer() {
        super(new BondArmorModel());
    }
}