package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 盾牌展开/折叠动画播放期间，锁住快捷栏槽位。
 * 玩家按数字键或滚轮都会被弹回去，动画播完才允许真正切换。
 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public class ShieldSlotLock {

    private static int lockedSlot = -1;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            lockedSlot = -1;
            return;
        }

        boolean animating = ShieldAnimState.progress > 0.01f && ShieldAnimState.progress < 0.99f;
        boolean holdingShield = player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get();

        if (animating && holdingShield) {
            if (lockedSlot < 0) {
                lockedSlot = player.getInventory().selected;
            } else if (player.getInventory().selected != lockedSlot) {
                // 动画没播完，把槽位弹回去
                player.getInventory().selected = lockedSlot;
            }
        } else {
            lockedSlot = -1;
        }
    }
}
