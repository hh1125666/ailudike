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

        boolean holdingShield = player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get();
        // 动画推进放在这里，渲染器只读状态
        ShieldAnimState.tick(holdingShield, com.example.combatplus.net.ClientShieldState.deployed);

        boolean animating = ShieldAnimState.progress > 0.01f && ShieldAnimState.progress < 0.99f;

        int cur = player.getInventory().selected;
        if (lockedSlot < 0) {
            lockedSlot = cur;
            return;
        }
        if (cur != lockedSlot) {
            // 玩家想切走
            if (ShieldAnimState.progress > 0.01f) {
                // 盾还没收：拒绝切换，开始折叠动画
                ShieldAnimState.requestFold();
                player.getInventory().selected = lockedSlot;
            } else {
                // 已经收好了，放行
                lockedSlot = cur;
            }
        }
        if (!holdingShield) {
            lockedSlot = cur;
        }
    }
}
