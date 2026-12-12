package com.example.combatplus.util;

import net.minecraft.world.phys.Vec3;

/**
 * 服务端也能安全调用的客户端特效桥。
 * 默认实现是空操作；客户端初始化时替换成真正的渲染调用。
 */
public final class ClientFxBridge {

    /** (from, to, durationTicks) */
    public static volatile HookFx HOOK_FX = (from, to, ticks) -> {};

    /** 撞击前顶动画触发 */
    public static volatile Runnable PUNCH_FX = () -> {};

    private ClientFxBridge() {}

    public interface HookFx {
        void show(Vec3 from, Vec3 to, int ticks);
    }
}
