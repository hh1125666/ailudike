package com.example.combatplus.item;

import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 玩家盾牌状态（服务端权威）。
 * 重启服务器会重置——盾牌状态是瞬时状态，可接受。
 */
public class ShieldData {

    public static final int MAX_STAMINA = 100;
    public static final int WINDOW_MAX_HP = 150;

    public static final int COOLDOWN_TICKS = 60 * 20;       // 60 秒冷却
    public static final int SWITCH_LOCK_TICKS = 10;         // 0.5 秒前后摇
    /** 防爆套装：持盾期间无限，卸盾即失效 */
    public static final int BLAST_SUIT_TICKS = Integer.MAX_VALUE;
    public static final int STAMINA_REGEN_DELAY = 20;       // 停手 1 秒后恢复
    public static final int STAMINA_REGEN_PER_SEC = 10;
    /** 右键冲刺冷却：2 秒 */
    public static final int DASH_COOLDOWN = 40;
    /** 左键盾击冷却：1 秒 */
    public static final int BASH_COOLDOWN = 20;

    private static final Map<UUID, ShieldData> SERVER = new ConcurrentHashMap<>();

    // ---- 持久状态 ----
    public boolean deployed;        // 架设中
    public boolean switchLock;      // 切枪前后摇
    public boolean blastSuit;       // 防爆套装生效

    public int windowHp = WINDOW_MAX_HP;
    public int stamina = MAX_STAMINA;
    public int cooldown;
    /** 防爆套装期间被冻结的负面效果：效果 → {剩余时长, 等级} */
    public final java.util.Map<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>, int[]> frozenEffects
            = new java.util.HashMap<>();

    public int dashCooldown;
    public int bashCooldown;
    /** 冲刺剩余 tick（>0 表示正在冲撞） */
    public int dashTicks;
    /** 本次冲刺已命中的目标，避免重复吃伤害 */
    public final java.util.Set<java.util.UUID> dashHit = new java.util.HashSet<>();
    public int blastSuitTicks;
    public int switchLockTicks;
    public int lastActionTick;
    public int kills;
    public int lastKillTick;

    // ---- 内部追踪（不持久）----
    public boolean wasHolding;      // 上一 tick 是否手持盾牌
    public boolean resumeAfterSwitch; // 切回盾后是否要自动恢复架设
    public int lastWindowSyncTick;

    public static ShieldData get(Player player) {
        return SERVER.computeIfAbsent(player.getUUID(), k -> new ShieldData());
    }

    public static void remove(UUID id) {
        SERVER.remove(id);
    }

    public void reset() {
        deployed = false;
        switchLock = false;
        blastSuit = false;
        windowHp = WINDOW_MAX_HP;
        stamina = MAX_STAMINA;
        cooldown = 0;
        dashCooldown = 0;
        bashCooldown = 0;
        dashTicks = 0;
        dashHit.clear();
        blastSuitTicks = 0;
        switchLockTicks = 0;
        kills = 0;
        wasHolding = false;
        resumeAfterSwitch = false;
    }

    public boolean windowBroken() {
        return windowHp <= 0;
    }

    /** 有效防护：架设中且不在前后摇 */
    public boolean shielded() {
        return deployed && !switchLock;
    }

    public float staminaRatio() {
        return stamina / (float) MAX_STAMINA;
    }
}
