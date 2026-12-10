package com.example.combatplus.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * 护盾维修包：手持长按 5 秒，把背包里盾牌的观察窗修满。
 */
public class RepairKitItem extends Item {

    /** 5 秒 */
    public static final int USE_TICKS = 100;

    public RepairKitItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // 背包里没盾就别浪费维修包
        if (!hasDamagedShield(player)) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.no_shield_to_repair")
                            .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player && !level.isClientSide) {
            repairAll(player);
            stack.shrink(1);
        }
        return stack;
    }

    private static boolean hasDamagedShield(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() == ModItems.TACTICAL_SHIELD.get() && s.isDamaged()) {
                return true;
            }
        }
        return false;
    }

    private static void repairAll(Player player) {
        var inv = player.getInventory();
        boolean any = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() == ModItems.TACTICAL_SHIELD.get() && s.isDamaged()) {
                s.setDamageValue(0);
                any = true;
            }
        }
        ShieldData data = ShieldData.get(player);
        data.windowHp = ShieldData.WINDOW_MAX_HP;
        if (any) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.repaired").withStyle(ChatFormatting.GREEN), true);
        }
    }
}
