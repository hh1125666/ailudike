package com.example.combatplus.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 盾牌展开/折叠：直接切换，无过渡动画 */
@OnlyIn(Dist.CLIENT)
public final class ShieldAnimState {

    private ShieldAnimState() {}

    public static float ease() {
        return com.example.combatplus.net.ClientShieldState.deployed ? 1f : 0f;
    }

    public static void tick(boolean holding, boolean deployed) {
        // 无动画
    }

    public static void requestFold() {
        // 无动画
    }
}
