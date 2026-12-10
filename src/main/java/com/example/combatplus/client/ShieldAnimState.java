package com.example.combatplus.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 盾牌展开/折叠动画的客户端状态 */
@OnlyIn(Dist.CLIENT)
public final class ShieldAnimState {

    /** 0 = 完全折叠，1 = 完全展开 */
    public static float progress = 0f;
    /** 每帧增量：0.025 ≈ 2 秒，0.05 ≈ 1 秒 */
    public static float speed = 0.025f;

    public static boolean wasHolding = false;
    public static boolean wasDeployed = false;
    /** 玩家想切走盾牌：先播完折叠再放行 */
    public static boolean forceFold = false;

    private ShieldAnimState() {}

    /** 每帧调用，根据当前状态推进动画 */
    public static void tick(boolean holding, boolean deployed) {
        if (holding && !wasHolding) {
            speed = 0.05f;          // 切回盾：1 秒展开
            if (progress < 0.06f) {
                progress = 0.06f;   // 跳过完全折叠的瞬间，避免露出原版方块模型
            }
        } else if (!holding && wasHolding) {
            speed = 0.05f;          // 切走：1 秒折叠
        } else if (deployed && !wasDeployed) {
            speed = 0.025f;         // 开盾：2 秒展开
        } else if (!deployed && wasDeployed) {
            speed = 0.025f;         // 主动卸盾：2 秒折叠
        }
        wasHolding = holding;
        wasDeployed = deployed;

        boolean target = holding && deployed && !forceFold;
        if (forceFold && progress <= 0.01f) {
            forceFold = false;   // 折叠播完，解除
        }
        progress += (target ? speed : -speed);
        if (progress > 1f) progress = 1f;
        if (progress < 0f) progress = 0f;
    }

    /** 请求折叠（切物品栏时调用） */
    public static void requestFold() {
        if (progress > 0.01f) {
            forceFold = true;
        }
    }

    /** 平滑曲线 */
    public static float ease() {
        float p = progress;
        return p * p * (3 - 2 * p);
    }
}
