package com.example.combatplus.event;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ModItems;
import com.example.combatplus.item.RiotShieldItem;
import com.example.combatplus.item.ShieldData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * 手持盾牌时，右键不触发任何原版交互：
 * 箱子、门、工作台、按钮、村民、马、展示框……全部拦掉，
 * 统一转给 RiotShieldItem.handleUse 处理。
 */
@EventBusSubscriber(modid = CombatPlus.MODID)
public class ShieldInteractEvents {

    private static boolean holdingShield(Player player) {
        return player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get();
    }

    /** 架设状态下不允许丢出盾牌（服务端拦截，客户端预测也会被回滚） */
    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        ItemStack stack = event.getEntity().getItem();
        if (stack.getItem() != ModItems.TACTICAL_SHIELD.get()) {
            return;
        }
        if (ShieldData.get(player).deployed) {
            event.setCanceled(true);
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.cannot_drop").withStyle(ChatFormatting.RED), true);
        }
    }

    /** 持盾架设时左键不破坏方块 */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (!holdingShield(player)) {
            return;
        }
        if (player.level().isClientSide || ShieldData.get(player).shielded()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!holdingShield(player)) {
            return;
        }
        event.setCanceled(true);          // 客户端也拦，避免本地预测打开方块
        RiotShieldItem.handleUse(player);  // 内部会跳过客户端
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (!holdingShield(player)) {
            return;
        }
        event.setCanceled(true);
        RiotShieldItem.handleUse(player);
    }
}
