package com.example.combatplus.util;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 方向判定、扇形命中、元素判定 */
public final class ShieldUtil {

    private ShieldUtil() {
    }

    /** 目标是否在玩家正前方的扇形内（angleDeg 是总张角，90 表示左右各 45 度） */
    public static boolean inFrontSector(Player player, Entity target, double angleDeg) {
        Vec3 look = player.getLookAngle();
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0)
                .subtract(player.position().add(0, player.getEyeHeight() * 0.5, 0));
        if (to.lengthSqr() < 1.0E-6) {
            return true;
        }
        double cos = look.normalize().dot(to.normalize());
        double half = Math.toRadians(angleDeg * 0.5);
        return cos >= Math.cos(half);
    }

    /** 目标是否在玩家右侧扇形内（跑步侧盾时只有这一侧有防护） */
    public static boolean inRightSector(Player player, Entity target, double angleDeg) {
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();   // 玩家右手方向
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0)
                .subtract(player.position().add(0, player.getEyeHeight() * 0.5, 0));
        if (to.lengthSqr() < 1.0E-6) {
            return true;
        }
        double cos = right.dot(to.normalize());
        return cos >= Math.cos(Math.toRadians(angleDeg * 0.5));
    }

    /** 对前方扇形内的生物造成伤害并可击退，返回命中数量（hitSet 非空时跳过已命中目标） */
    public static int hitInFront(Player player, double angleDeg, float damage, double knockback,
                                 java.util.Set<java.util.UUID> hitSet) {
        List<Entity> targets = player.level().getEntities(player,
                player.getBoundingBox().inflate(2.0D, 1.2D, 2.0D),
                e -> e instanceof LivingEntity && e != player && e.isAlive());
        int hit = 0;
        for (Entity e : targets) {
            if (!inFrontSector(player, e, angleDeg)) {
                continue;
            }
            if (hitSet != null && hitSet.contains(e.getUUID())) {
                continue;
            }
            LivingEntity le = (LivingEntity) e;
            if (le.hurt(player.damageSources().playerAttack(player), damage)) {
                hit++;
                if (hitSet != null) {
                    hitSet.add(e.getUUID());
                }
                // 命中玩家：不击退，改为僵直 1 秒
                if (le instanceof Player victim) {
                    victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            com.example.combatplus.effect.ModEffects.STUN, 20, 0, false, false, true));
                    continue;
                }
                if (knockback > 0) {
                    Vec3 dir = e.position().subtract(player.position()).normalize().scale(knockback);
                    e.push(dir.x, 0.35D, dir.z);
                    e.hurtMarked = true;
                }
            }
        }
        return hit;
    }

    public static int hitInFront(Player player, double angleDeg, float damage, double knockback) {
        return hitInFront(player, angleDeg, damage, knockback, null);
    }

    /** 火焰 / 爆炸 / 魔法视为元素伤害：无视盾牌无敌，只享受 50% 减免 */
    public static boolean isElemental(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_LIGHTNING)
                || source.is(DamageTypeTags.WITCH_RESISTANT_TO);
    }
}
