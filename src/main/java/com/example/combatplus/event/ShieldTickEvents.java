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

    private static final ResourceLocation STEP_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "shield_step");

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
        tickStamina(player, data);
        tickJumpLimit(player, data);
        tickStepHeight(player, data);
        tickFrozenEffects(player, data);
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
                            data.stamina, data.windowHp, data.deployed, data.windowBroken(), 0));
        }
    }

    private static void tickCooldownAndLock(Player player, ShieldData data) {
        if (data.dashCooldown > 0) {
            data.dashCooldown--;
        }
        if (data.bashCooldown > 0) {
            data.bashCooldown--;
        }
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
        if (!actedRecently && data.stamina < ShieldData.MAX_STAMINA) {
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

        int hits = ShieldUtil.hitInFront(player, 70.0D, 6.0F, 1.2D, data.dashHit);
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
        boolean want = data.deployed;
        if (want && !has) {
            jump.addTransientModifier(new AttributeModifier(JUMP_MOD_ID, -0.22D,
                    AttributeModifier.Operation.ADD_VALUE));
        } else if (!want && has) {
            jump.removeModifier(JUMP_MOD_ID);
        }
    }

    /** 切走盾 → 0.5s 后摇（无防护）；切回盾 → 0.5s 前摇后自动恢复架设 */
    /** 手持即架设：拿在手上就是开盾状态，切走自动卸下 */
    private static void tickHandSwitch(Player player, ShieldData data) {
        boolean holding = player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get();
        if (holding == data.deployed) {
            return;
        }
        data.deployed = holding;
        data.switchLock = false;
        data.resumeAfterSwitch = false;
        if (holding) {
            data.stamina = Math.max(data.stamina, ShieldData.MAX_STAMINA / 2);
            if (!data.blastSuit) {
                data.blastSuit = true;
                player.addEffect(new MobEffectInstance(ModEffects.BLAST_SUIT,
                        Integer.MAX_VALUE, 0, false, false, true));
            }
        } else {
            data.blastSuit = false;
            player.removeEffect(ModEffects.BLAST_SUIT);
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

    /** 持盾时能直接上一格台阶 */
    private static void tickStepHeight(Player player, ShieldData data) {
        AttributeInstance step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (step == null) {
            return;
        }
        boolean has = step.getModifier(STEP_MOD_ID) != null;
        boolean want = data.deployed;
        if (want && !has) {
            step.addTransientModifier(new AttributeModifier(STEP_MOD_ID, 0.4D,
                    AttributeModifier.Operation.ADD_VALUE));
        } else if (!want && has) {
            step.removeModifier(STEP_MOD_ID);
        }
    }

    /** 防爆套装期间冻结负面效果，套装消失后按原剩余时长恢复 */
    private static void tickFrozenEffects(Player player, ShieldData data) {
        boolean hasSuit = player.hasEffect(ModEffects.BLAST_SUIT);

        if (hasSuit) {
            java.util.List<MobEffectInstance> toFreeze = new java.util.ArrayList<>();
            for (MobEffectInstance inst : player.getActiveEffects()) {
                if (inst.getEffect().value().getCategory()
                        == net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
                    toFreeze.add(inst);
                }
            }
            for (MobEffectInstance inst : toFreeze) {
                data.frozenEffects.put(inst.getEffect(),
                        new int[]{inst.getDuration(), inst.getAmplifier()});
                player.removeEffect(inst.getEffect());
            }
        } else if (!data.frozenEffects.isEmpty()) {
            for (var e : data.frozenEffects.entrySet()) {
                player.addEffect(new MobEffectInstance(e.getKey(), e.getValue()[0], e.getValue()[1],
                        false, true, true));
            }
            data.frozenEffects.clear();
        }
    }
}
