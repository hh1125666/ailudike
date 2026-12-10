package com.example.combatplus.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 多功能钩爪枪：右键向前发射 28 格钩爪。
 * 半径 1 格自动锁定，命中实体把它拉到身前；
 * 超距或撞方块则收回。发射即进入 15 秒冷却。
 */
public class GrapplingHookItem extends Item {

    /** 最大射程 */
    public static final double RANGE = 28.0D;
    /** 锁定半径 */
    public static final double LOCK_RADIUS = 1.0D;
    /** 冷却 */
    public static final int COOLDOWN_TICKS = 15 * 20;

    public GrapplingHookItem(Properties properties) {
        super(properties);
    }

    /** 供盾牌+副手钩爪的按键路径调用；返回是否成功发射 */
    public static boolean fire(Level level, Player player, ItemStack stack, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return false;
        }
        player.getCooldowns().addCooldown(stack.getItem(), COOLDOWN_TICKS);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(RANGE));

        Entity target = null;
        double bestDist = RANGE;
        AABB box = new AABB(eye, end).inflate(LOCK_RADIUS + 1.0D);
        List<Entity> candidates = level.getEntities(player, box,
                e -> e != player && e.isAlive() && !e.isSpectator());

        for (Entity e : candidates) {
            Vec3 center = e.position().add(0, e.getBbHeight() * 0.5, 0);
            Vec3 toE = center.subtract(eye);
            double along = toE.dot(look);
            if (along < 0.5D || along > RANGE) {
                continue;
            }
            double perp = toE.subtract(look.scale(along)).length();
            if (perp <= LOCK_RADIUS + e.getBbWidth() * 0.5 && along < bestDist) {
                bestDist = along;
                target = e;
            }
        }

        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean blocked = blockHit.getType() == HitResult.Type.BLOCK
                && blockHit.getLocation().distanceTo(eye) < bestDist;

        if (target != null && !blocked) {
            // 命中伤害
            target.hurt(player.damageSources().playerAttack(player), 3.0F);
            if (target instanceof net.minecraft.world.entity.player.Player victim) {
                victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        com.example.combatplus.effect.ModEffects.HOOKED, 60, 0, false, false, true));
            }
            com.example.combatplus.event.GrappleManager.hook(target, player);
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.hook_hit")
                            .withStyle(ChatFormatting.GREEN), true);
        } else {
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.hook_return")
                            .withStyle(ChatFormatting.GRAY), true);
        }
        // 广播绳子给附近玩家
        broadcastLine(player, eye.add(look.scale(0.4D)), end);

        player.swing(hand, true);
        return true;
    }

    private static void broadcastLine(Player player, Vec3 from, Vec3 to) {
        if (!(player.level() instanceof net.minecraft.server.level.ServerLevel sl)) {
            return;
        }
        var payload = new com.example.combatplus.net.HookLinePayload(
                from.x, from.y, from.z, to.x, to.y, to.z, 20);
        for (var p : sl.players()) {
            if (p.distanceToSqr(player) < 64 * 64) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
                        (net.minecraft.server.level.ServerPlayer) p, payload);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            // 客户端：记录绳子起点与终点，用于渲染
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            com.example.combatplus.client.render.GrappleRenderer.show(
                    eye.add(look.scale(0.4D)), eye.add(look.scale(RANGE)), 20);
            return InteractionResultHolder.success(stack);
        }

        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(RANGE));

        // ---- 找锁定的实体 ----
        Entity target = null;
        double bestDist = RANGE;
        AABB box = new AABB(eye, end).inflate(LOCK_RADIUS + 1.0D);
        List<Entity> candidates = level.getEntities(player, box,
                e -> e != player && e.isAlive() && !e.isSpectator());

        for (Entity e : candidates) {
            Vec3 center = e.position().add(0, e.getBbHeight() * 0.5, 0);
            Vec3 toE = center.subtract(eye);
            double along = toE.dot(look);
            if (along < 0.5D || along > RANGE) {
                continue;
            }
            double perp = toE.subtract(look.scale(along)).length();
            if (perp <= LOCK_RADIUS + e.getBbWidth() * 0.5 && along < bestDist) {
                bestDist = along;
                target = e;
            }
        }

        // ---- 方块阻挡 ----
        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean blocked = blockHit.getType() == HitResult.Type.BLOCK
                && blockHit.getLocation().distanceTo(eye) < bestDist;

        if (target != null && !blocked) {
            com.example.combatplus.event.GrappleManager.hook(target, player);
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.hook_hit")
                            .withStyle(ChatFormatting.GREEN), true);
        } else {
            // 空放或撞方块：钩爪回收，没有额外效果
            player.displayClientMessage(
                    Component.translatable("msg.combatplus.hook_return")
                            .withStyle(ChatFormatting.GRAY), true);
        }

        player.swing(hand, true);
        return InteractionResultHolder.success(stack);
    }

}
