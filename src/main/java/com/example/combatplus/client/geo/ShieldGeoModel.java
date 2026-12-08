package com.example.combatplus.client.geo;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.RiotShieldItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShieldGeoModel extends GeoModel<RiotShieldItem> {

    @Override
    public ResourceLocation getModelResource(RiotShieldItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "geo/shield.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(RiotShieldItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "textures/item/shield_geo.png");
    }

    @Override
    public ResourceLocation getAnimationResource(RiotShieldItem animatable) {
        return ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "animations/shield.animation.json");
    }
}
