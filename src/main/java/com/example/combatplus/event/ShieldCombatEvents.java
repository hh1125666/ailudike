package com.example.combatplus.event;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ShieldData;
import com.example.combatplus.effect.ModEffects;
import com.example.combatplus.util.ShieldUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import com.example.combatplus.item.ModItems;
import com.example.combatplus.item.RiotShieldItem;

/**
 * 伤害拦截。
 *
 * 防护规则：
 *   1. 元素伤害（火/爆炸/闪电）→ 无视无敌，伤害 ×0.5
 *   2. 架设中 + 正面 90 度扇形 → 免疫
 *   3. 架设中 + 远程伤害按概率判"命中头部" → 扣观察窗血量，窗口不碎则免疫本体伤害
 *   4. 切枪前后摇中 → 正面失效，背面上半身免疫
 */
@EventBusSubscriber(modid = CombatPlus.MODID)
public class ShieldCombatEvents {

    /** 远程伤害被判为"命中头部"的概率（原版没有爆头系统，这里是近似） */
    private static final float HEADSHOT_CHANCE = 0.35F;

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }
        ShieldData data = ShieldData.get(player);
        DamageSource source = event.getSource();
        float amount = event.getAmount();

        // 防爆套装：所有伤害 -30%
        if (player.hasEffect(ModEffects.BLAST_SUIT)) {
            amount *= 0.7F;
            event.setAmount(amount);
        }

        // ---- 1. 元素伤害：无视无敌，只减伤 50% ----
        if (ShieldUtil.isElemental(source)) {
            event.setAmount(amount * 0.5F);
            return;
        }

        if (!data.blastSuit && !data.shielded()) {
            return;
        }

        boolean ranged = source.getDirectEntity() != null && !(source.getDirectEntity() instanceof Player);

        // ---- 2. 架设中 ----
        if (data.shielded()) {
            // 2a. 头部命中判定（仅远程）
            if (ranged && !data.windowBroken() && player.getRandom().nextFloat() < HEADSHOT_CHANCE) {
                hitWindow(player, data, amount);
                event.setCanceled(true);
                return;
            }
            // 2b. 观察窗碎了：只有打中头部才吃伤害，身体仍然免疫
            if (data.windowBroken()) {
                if (hitsHead(player, source)) {
                    return;   // 头部暴露，正常受伤
                }
                event.setCanceled(true);   // 打身体仍然免疫
                return;
            }

            // 2c. 正面扇形免疫
            boolean sideGuard = player.isSprinting();   // 跑步侧盾：只护右侧
            boolean guarded = source.getDirectEntity() != null && (sideGuard
                    ? ShieldUtil.inRightSector(player, source.getDirectEntity(), 100.0D)
                    : ShieldUtil.inFrontSector(player, source.getDirectEntity(), 90.0D));
            if (guarded) {
                event.setCanceled(true);
                return;
            }
            // 2d. 无明确实体来源（环境伤害、近战无直接实体）也按正面处理
            if (source.getDirectEntity() == null) {
                event.setCanceled(true);
                return;
            }
            return;
        }

        // ---- 3. 切枪状态：正面失效，背面免疫 ----
        if (data.switchLock && data.blastSuit) {
            if (source.getDirectEntity() != null
                    && !ShieldUtil.inFrontSector(player, source.getDirectEntity(), 180.0D)) {
                event.setCanceled(true);
            }
        }
    }

    /** 把观察窗血量映射到物品耐久，客户端据此切换碎玻璃模型 */
    private static void syncDamageToItem(Player player, ShieldData data) {
        net.minecraft.world.item.ItemStack main = player.getMainHandItem();
        if (main.is(com.example.combatplus.item.ModItems.TACTICAL_SHIELD.get())) {
            main.setDamageValue(Math.min(main.getMaxDamage(), ShieldData.WINDOW_MAX_HP - data.windowHp));
        }
    }

    /** 左键打实体：交给统一的盾击逻辑（120° 2 格） */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            RiotShieldItem.doBash(player);
        }
    }

    /** 命中头部：扣观察窗血量，碎了之后头部不再无敌 */
    private static void hitWindow(Player player, ShieldData data, float amount) {
        int dmg = Math.max(1, Math.round(amount * 10.0F));
        data.windowHp = Math.max(0, data.windowHp - dmg);
        syncDamageToItem(player, data);

        if (data.windowHp > 0) {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.window_hit", data.windowHp, ShieldData.WINDOW_MAX_HP)
                            .withStyle(ChatFormatting.GOLD), true);
            return;
        }

        // 碎裂
        if (player.level() instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            serverLevel.sendParticles(ParticleTypes.ITEM_SNOWBALL, eye.x, eye.y, eye.z, 24, 0.3D, 0.3D, 0.3D, 0.12D);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 1.0F);
        }
        player.displayClientMessage(
                Component.translatable("msg.combatplus.window_broken").withStyle(ChatFormatting.DARK_RED), true);
    }

    /** 判断这次伤害是否打在头部 */
    private static boolean hitsHead(Player player, DamageSource source) {
        double headY = player.getY() + player.getEyeHeight() - 0.28;
        Entity direct = source.getDirectEntity();

        if (direct != null) {
            // 投射物：当前位置是否在头部高度附近
            return direct.getY() >= headY;
        }

        Entity attacker = source.getEntity();
        if (attacker != null) {
            // 近战：攻击者视线是否对准玩家头部
            Vec3 eye = attacker.getEyePosition();
            Vec3 toHead = player.getEyePosition().subtract(eye);
            if (toHead.lengthSqr() < 1.0E-6) {
                return true;
            }
            return attacker.getLookAngle().normalize().dot(toHead.normalize()) > 0.82D;
        }
        return false;
    }
}
