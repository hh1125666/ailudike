package com.example.combatplus.net;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 客户端只读镜像 */
@OnlyIn(Dist.CLIENT)
public final class ClientShieldState {
    public static int stamina = 100;
    public static int windowHp = 150;
    public static boolean deployed;
    public static boolean windowBroken;
    public static long lastUpdate;

    private ClientShieldState() {
    }
}
