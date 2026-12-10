package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ModItems;
import com.example.combatplus.net.ClientShieldState;
import com.example.combatplus.net.ShieldActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 长按右键 2 秒开盾 / 长按 Shift+右键 2 秒卸盾，松手清零 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public final class ShieldHoldState {

    public static final int HOLD_TICKS = 40;   // 2 秒

    /** 当前累计 tick */
    public static int progress = 0;
    /** 0=无，1=正在开盾，2=正在卸盾 */
    public static int mode = 0;

    private ShieldHoldState() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            progress = 0;
            mode = 0;
            return;
        }
        boolean holding = player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get();
        boolean useDown = mc.options.keyUse.isDown();
        boolean deployed = ClientShieldState.deployed;

        if (!holding || !useDown) {
            progress = 0;
            mode = 0;
            return;
        }
        // 冷却中不累计，也不显示进度条
        if (!deployed && ClientShieldState.cooldown > 0) {
            progress = 0;
            mode = 0;
            return;
        }

        int wantMode;
        if (!deployed) {
            wantMode = 1;                        // 未架设：长按开盾
        } else if (player.isShiftKeyDown()) {
            wantMode = 2;                        // 已架设 + Shift：长按卸盾
        } else {
            progress = 0;                        // 已架设不按 Shift：交给冲刺逻辑
            mode = 0;
            return;
        }

        if (wantMode != mode) {
            mode = wantMode;
            progress = 0;
        }
        progress++;

        if (progress >= HOLD_TICKS) {
            PacketDistributor.sendToServer(new ShieldActionPayload(mode == 1 ? 0 : 1));
            progress = 0;
            mode = 0;
        }
    }

    public static float ratio() {
        return Math.min(1f, progress / (float) HOLD_TICKS);
    }
}
