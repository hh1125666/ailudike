package com.example.combatplus.client.geo;

import com.example.combatplus.item.RiotShieldItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class ShieldGeoRenderer extends GeoItemRenderer<RiotShieldItem> {

    public ShieldGeoRenderer() {
        super(new ShieldGeoModel());
    }
}
