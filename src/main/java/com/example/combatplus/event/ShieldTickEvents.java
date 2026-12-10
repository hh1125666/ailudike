package com.example.combatplus.event;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.effect.ModEffects;
import com.example.combatplus.item.ModItems;
import com.example.combatplus.item.ShieldData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.world.phys.Vec3;
import com.example.combatplus.util.ShieldUtil;

/** 每 tick 状态推进：冷却、体力、套装计时、跳跃限制、切枪检测、护甲耐久 */
@EventBusSubscriber(modid = CombatPlus.MODID)
public class ShieldTickEvents {

    private static final ResourceLocation JUMP_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "shield_jump");

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        ShieldData data = ShieldData.get(player);

        tickCooldownAndLock(player, data);
        tickBlastSuit(player, data);
        tickStamina(player, data);
        tickJumpLimit(player, data);
        tickDash(player, data);
        tickHandSwitch(player, data);

        if (player.tickCount % 40 == 0) {
            checkArmorDurability(player);
        }

        // 每 20 tick 检查一次：背包里只允许有一把盾
        if (player.tickCount % 20 == 0) {
            enforceSingleShield(player);
        }

        // 每 5 tick 把状态同步给客户端（HUD 用）
        if (player.tickCount % 5 == 0 && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp,
                    new com.example.combatplus.net.ShieldSyncPayload(
                            data.stamina, data.windowHp, data.deployed, data.windowBroken(), data.cooldown));
        }
    }

    private static void tickCooldownAndLock(Player player, ShieldData data) {
        if (data.cooldown > 0) {
            data.cooldown--;
        }
        if (data.dashCooldown > 0) {
            data.dashCooldown--;
        }
        if (data.bashCooldown > 0) {
            data.bashCooldown--;
        }
        if (data.switchLock) {
            if (--data.switchLockTicks <= 0) {
                data.switchLock = false;
                // 前摇/后摇结束，若手上还是盾则恢复架设
                if (holdingShield(player) && data.resumeAfterSwitch) {
                    data.deployed = true;
                    data.resumeAfterSwitch = false;
                }
            }
        }
    }

    private static void tickBlastSuit(Player player, ShieldData data) {
        if (!data.blastSuit) {
            return;
        }
        if (--data.blastSuitTicks > 0) {
            return;
        }
        data.blastSuit = false;
        data.fatigue = true;
        // 疲劳不卸盾：盾还在手上，只是不能冲刺、不回体力、无击退
        player.removeEffect(ModEffects.BLAST_SUIT);
        player.addEffect(new MobEffectInstance(ModEffects.FATIGUE, 20 * 60, 0, false, false, true));
        player.displayClientMessage(
                Component.translatable("msg.combatplus.fatigue_on").withStyle(ChatFormatting.DARK_RED), true);
    }

    private static void tickStamina(Player player, ShieldData data) {
        boolean actedRecently = player.tickCount - data.lastActionTick < ShieldData.STAMINA_REGEN_DELAY;

        if (data.deployed && player.isSprinting()) {
            if (player.tickCount % 20 == 0 && data.stamina > 0) {
                data.stamina--;
                data.lastActionTick = player.tickCount;
            }
            return;
        }
        if (!actedRecently && !data.fatigue && data.stamina < ShieldData.MAX_STAMINA) {
            if (player.tickCount % 20 == 0) {
                data.stamina = Math.min(ShieldData.MAX_STAMINA, data.stamina + ShieldData.STAMINA_REGEN_PER_SEC);
            }
        }
    }

    /** 冲刺途中每 tick 维持速度并持续判定撞击，撞到目标或时间耗尽就收招 */
    private static void tickDash(Player player, ShieldData data) {
        if (data.dashTicks <= 0) {
            return;
        }
        data.dashTicks--;

        // 保持前冲速度，避免被地面摩擦瞬间吃掉
        Vec3 dir = player.getLookAngle();
        player.setDeltaMovement(dir.x * 0.52D, player.getDeltaMovement().y, dir.z * 0.52D);
        player.hurtMarked = true;

        int hits = ShieldUtil.hitInFront(player, 70.0D, 6.0F, data.fatigue ? 0.0D : 1.2D, data.dashHit);
        if (hits > 0) {
            data.dashTicks = 0;   // 撞上了就停
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.shield_bash").withStyle(ChatFormatting.YELLOW), true);
        }
        if (data.dashTicks == 0) {
            data.dashHit.clear();
        }
    }

    /** 只有持盾架设时才压低跳跃高度，疲劳不碰跳跃 */
    private static void tickJumpLimit(Player player, ShieldData data) {
        AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump == null) {
            return;
        }
        boolean has = jump.getModifier(JUMP_MOD_ID) != null;
        boolean want = data.deployed && !data.switchLock;
        if (want && !has) {
            jump.addTransientModifier(new AttributeModifier(JUMP_MOD_ID, -0.22D,
                    AttributeModifier.Operation.ADD_VALUE));
        } else if (!want && has) {
            jump.removeModifier(JUMP_MOD_ID);
        }
    }

    /** 切走盾 → 0.5s 后摇（无防护）；切回盾 → 0.5s 前摇后自动恢复架设 */
    private static void tickHandSwitch(Player player, ShieldData data) {
        boolean holding = holdingShield(player);
        if (holding == data.wasHolding) {
            return;
        }
        data.wasHolding = holding;

        if (!holding && data.deployed) {
            // 切走：立刻失去防护，进入后摇；记住"合上但没收起"
            data.deployed = false;
            data.switchLock = true;
            data.switchLockTicks = ShieldData.SWITCH_LOCK_TICKS;
            data.resumeAfterSwitch = true;
        } else if (holding && data.resumeAfterSwitch && !data.deployed) {
            // 切回：0.5 秒前摇，结束后自动恢复举盾（不用再按右键）
            data.switchLock = true;
            data.switchLockTicks = ShieldData.SWITCH_LOCK_TICKS;
        }
    }

    private static boolean holdingShield(Player player) {
        ItemStack main = player.getMainHandItem();
        return main.getItem() == ModItems.TACTICAL_SHIELD.get();
    }

    /** 背包里只保留一把盾，多出来的直接掉在地上 */
    private static void enforceSingleShield(Player player) {
        int found = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || stack.getItem() != ModItems.TACTICAL_SHIELD.get()) {
                continue;
            }
            found++;
            if (found > 1) {
                ItemStack extra = stack.copy();
                inv.setItem(i, ItemStack.EMPTY);
                player.drop(extra, false);
            }
        }
    }

    private static void checkArmorDurability(Player player) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.isEmpty() || !stack.isDamageableItem()) {
                continue;
            }
            int max = stack.getMaxDamage();
            int left = max - stack.getDamageValue();
            if (left > 0 && left <= max * 0.2D) {
                player.displayClientMessage(
                        Component.translatable("msg.combatplus.armor_low", stack.getHoverName())
                                .withStyle(ChatFormatting.RED), true);
                return;
            }
        }
    }
}
