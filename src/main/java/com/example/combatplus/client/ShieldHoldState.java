package com.example.combatplus.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 开盾/卸盾恢复为单击触发，无长按进度 */
@OnlyIn(Dist.CLIENT)
public final class ShieldHoldState {

    public static int progress = 0;
    public static int mode = 0;

    private ShieldHoldState() {}

    public static float ratio() {
        return 0f;
    }
}
