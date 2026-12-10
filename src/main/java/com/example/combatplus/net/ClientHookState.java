package com.example.combatplus.net;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 钩爪进行中：盾保持侧移，拉到位后回正 */
@OnlyIn(Dist.CLIENT)
public final class ClientHookState {

    public static boolean active = false;
    public static int holdTicks = 0;

    private ClientHookState() {}

    public static void tick() {
        if (holdTicks > 0) {
            holdTicks--;
            if (holdTicks == 0) {
                active = false;
            }
        }
    }
}
