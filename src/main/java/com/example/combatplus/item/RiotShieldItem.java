package com.example.combatplus.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

import com.example.combatplus.effect.ModEffects;
import com.example.combatplus.util.ShieldUtil;

import java.util.List;

/**
 * 战术防爆盾本体。
 *
 * 未架设 + 右键        → 架设（松手不取消），首次触发防爆套装
 * 已架设 + 右键        → 冲刺撞击（30 体力）
 * 已架设 + Shift+右键  → 主动卸盾（进入 60 秒冷却）
 * 已架设 + 左键        → 盾击（20 体力），在 ShieldCombatEvents 里处理
 */
public class RiotShieldItem extends Item {







    public RiotShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            // 客户端：架设中右键即冲刺，播前顶动画
            if (com.example.combatplus.net.ClientShieldState.deployed) {
                com.example.combatplus.net.ClientShieldState.punchAnim = 1f;
            }
            return InteractionResultHolder.success(stack);
        }
        handleUse(player);
        return InteractionResultHolder.success(stack);
    }

    /** 长按完成的动作：0=开盾，1=卸盾 */
    public static void doAction(Player player, int action) {
        ShieldData data = ShieldData.get(player);
        if (player.getMainHandItem().getItem() != ModItems.TACTICAL_SHIELD.get()) {
            return;
        }
        if (action == 0) {
            if (data.deployed) {
                return;
            }
            if (data.cooldown > 0) {
                int sec = (data.cooldown + 19) / 20;
                player.displayClientMessage(
                        Component.translatable("msg.combatplus.cooldown", sec).withStyle(ChatFormatting.RED), true);
                return;
            }
            data.deployed = true;
            syncFoldedVisual(player, false);
            data.stamina = Math.max(data.stamina, ShieldData.MAX_STAMINA / 2);
            if (!data.blastSuit) {
                data.blastSuit = true;
                data.blastSuitTicks = 0;   // 不再倒计时
                player.addEffect(new MobEffectInstance(ModEffects.BLAST_SUIT,
                        Integer.MAX_VALUE, 0, false, false, true));
                player.displayClientMessage(
                        Component.translatable("msg.combatplus.blast_suit_on").withStyle(ChatFormatting.AQUA), true);
            }
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.shield_up").withStyle(ChatFormatting.GREEN), true);
        } else {
            if (!data.deployed) {
                return;
            }
            lowerShield(player, data, true);
        }
    }

    /** 左键盾击：前方 120°、2 格内全部命中 */
    public static void doBash(Player player) {
        ShieldData data = ShieldData.get(player);
        if (!data.shielded()) {
            return;
        }
        if (player.getMainHandItem().getItem() != ModItems.TACTICAL_SHIELD.get()) {
            return;
        }
        if (data.bashCooldown > 0) {
            return;
        }
        if (data.stamina < 20) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.no_stamina").withStyle(ChatFormatting.RED), true);
            return;
        }
        data.stamina -= 20;
        data.bashCooldown = ShieldData.BASH_COOLDOWN;
        data.lastActionTick = player.tickCount;

        int hits = ShieldUtil.hitInFront(player, 120.0D, 6.0F, 1.2D);
        if (hits > 0) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.shield_bash").withStyle(ChatFormatting.YELLOW), true);
        }
    }

    /** 右键统一入口：开盾 / 卸盾 / 冲刺。方块与实体交互被拦截后也会走到这里。 */
    public static void handleUse(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() != ModItems.TACTICAL_SHIELD.get()) {
            return;
        }
        ShieldData data = ShieldData.get(player);

        // ---- 主动卸盾 ----
        if (player.isShiftKeyDown()) {
            if (data.deployed) {
                lowerShield(player, data, true);
            }
            return;
        }

        // ---- 未架设：开盾 ----
        if (!data.deployed) {
            if (data.cooldown > 0) {
                int sec = (data.cooldown + 19) / 20;
                player.displayClientMessage(
                        Component.translatable("msg.combatplus.cooldown", sec).withStyle(ChatFormatting.RED), true);
                return;
            }
            data.deployed = true;
            syncFoldedVisual(player, false);
            data.stamina = Math.max(data.stamina, ShieldData.MAX_STAMINA / 2);
            if (!data.blastSuit) {
                data.blastSuit = true;
                player.addEffect(new MobEffectInstance(ModEffects.BLAST_SUIT,
                        Integer.MAX_VALUE, 0, false, false, true));
                player.displayClientMessage(
                        Component.translatable("msg.combatplus.blast_suit_on").withStyle(ChatFormatting.AQUA), true);
            }
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.shield_up").withStyle(ChatFormatting.GREEN), true);
            return;
        }
        // ---- 已架设：冲刺撞击 ----
        if (data.switchLock) {
            return;
        }
        if (data.dashCooldown > 0) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.dash_cd",
                            (data.dashCooldown + 19) / 20).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (data.stamina < 30) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.no_stamina").withStyle(ChatFormatting.RED), true);
            return;
        }
        data.stamina -= 30;
        data.dashCooldown = ShieldData.DASH_COOLDOWN;
        data.lastActionTick = player.tickCount;
        // 启动持续冲撞：接下来 12 tick 内一路判定，撞到人就停
        data.dashTicks = 8;
        data.dashHit.clear();

        Vec3 look = player.getLookAngle().scale(0.85D);
        player.setDeltaMovement(look.x, player.getDeltaMovement().y * 0.2D + 0.12D, look.z);
        player.hurtMarked = true;

        {
            ShieldUtil.hitInFront(player, 60.0D, 3.0F, 0.9D);
        } else {
            ShieldUtil.hitInFront(player, 60.0D, 3.0F, 0.0D);
        }

        player.displayClientMessage(
                Component.translatable("msg.combatplus.shield_bash").withStyle(ChatFormatting.YELLOW), true);
    }

    /** 折叠/展开视觉切换：未架设 = 折叠态 */
    public static void syncFoldedVisual(Player player, boolean folded) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() == ModItems.TACTICAL_SHIELD.get()) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean("folded", folded));
        }
    }

    public static void lowerShield(Player player, ShieldData data, boolean applyCooldown) {
        data.deployed = false;
        syncFoldedVisual(player, true);
        data.switchLock = false;
        data.switchLockTicks = 0;

        // 卸盾时把防爆套装与疲劳一并清除
        data.blastSuit = false;
        data.blastSuitTicks = 0;
        data.resumeAfterSwitch = false;
        player.removeEffect(ModEffects.BLAST_SUIT);
        

        if (applyCooldown) {
            data.cooldown = ShieldData.COOLDOWN_TICKS;
        }
        player.displayClientMessage(
                Component.translatable("msg.combatplus.shield_lowered").withStyle(ChatFormatting.YELLOW), true);
    }

    /** 架设状态下禁止丢弃 */
    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        ShieldData data = ShieldData.get(player);
        if (data.deployed) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.cannot_drop").withStyle(ChatFormatting.RED), true);
            return false;
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.combatplus.shield.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.combatplus.shield.2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.combatplus.shield.3").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
