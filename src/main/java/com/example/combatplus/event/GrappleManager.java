package com.example.combatplus.event;

import com.example.combatplus.CombatPlus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 钩爪牵引：被钩住的实体每 tick 朝发射者水平移动一小段，贴地滑行。
 */
@EventBusSubscriber(modid = CombatPlus.MODID)
public final class GrappleManager {

    /** 目标 UUID → 发射者 UUID */
    private static final Map<UUID, UUID> HOOKED = new ConcurrentHashMap<>();
    /** 目标 UUID → 剩余 tick */
    private static final Map<UUID, Integer> TIMEOUT = new ConcurrentHashMap<>();

    /** 每 tick 水平移动量 */
    private static final double STEP = 0.55D;
    /** 拉到位判定距离 */
    private static final double ARRIVE = 1.8D;
    /** 最长持续时间 */
    private static final int MAX_TICKS = 60;

    private GrappleManager() {}

    public static void hook(Entity target, Player owner) {
        HOOKED.put(target.getUUID(), owner.getUUID());
        TIMEOUT.put(target.getUUID(), MAX_TICKS);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (HOOKED.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, UUID> e : HOOKED.entrySet()) {
            UUID targetId = e.getKey();
            UUID ownerId = e.getValue();

            Entity target = findEntity(event, targetId);
            int left = TIMEOUT.getOrDefault(targetId, 0) - 1;
            if (left <= 0) {
                release(targetId, target);
                continue;
            }
            TIMEOUT.put(targetId, left);

            Player owner = findPlayer(event, ownerId);
            if (target == null || owner == null || !target.isAlive()) {
                release(targetId, target);
                continue;
            }
            if (target.level() != owner.level()) {
                release(targetId, target);
                continue;
            }

            Vec3 tp = target.position();
            Vec3 op = owner.position();
            double dx = op.x - tp.x;
            double dz = op.z - tp.z;
            double dyFull = op.y - tp.y;
            double dist = Math.sqrt(dx * dx + dz * dz);
            // 到位判定用三维距离，否则目标在正下方会被误判为已到位
            double dist3 = Math.sqrt(dx * dx + dyFull * dyFull + dz * dz);
            if (dist3 <= ARRIVE) {
                release(targetId, target);
                continue;
            }

            // 水平牵引；前方有障碍就抬升翻越
            double nx = dist > 0.01D ? dx / dist * Math.min(STEP, dist) : 0;
            double nz = dist > 0.01D ? dz / dist * Math.min(STEP, dist) : 0;

            // 垂直靠拢：目标比玩家高就往下拽，比玩家低就往上提
            double dy = op.y - tp.y;
            double ny = 0;
            if (Math.abs(dy) > 0.4D) {
                ny = Math.signum(dy) * Math.min(0.55D, Math.abs(dy) - 0.3D);
            }

            var ahead = target.getBoundingBox().move(nx, ny, nz);
            if (target.level().noCollision(target, ahead)) {
                target.setPos(tp.x + nx, tp.y + ny, tp.z + nz);
                target.setDeltaMovement(0, 0, 0);
            } else {
                // 被挡住：先试着抬高越过；如果是往上拉（dy > 0），抬得更高
                double lift = Math.max(0.62D, ny > 0 ? ny : 0);
                var upAhead = target.getBoundingBox().move(nx, lift, nz);
                if (target.level().noCollision(target, upAhead)) {
                    target.setPos(tp.x + nx, tp.y + lift, tp.z + nz);
                } else {
                    target.setPos(tp.x, tp.y + lift * 0.8D, tp.z);
                }
                target.setDeltaMovement(0, 0.20D, 0);
            }
            target.fallDistance = 0;
            target.hurtMarked = true;
        }
    }

    private static Entity findEntity(ServerTickEvent event, UUID id) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            Entity e = level.getEntity(id);
            if (e != null) {
                return e;
            }
        }
        return null;
    }

    private static Player findPlayer(ServerTickEvent event, UUID id) {
        return event.getServer().getPlayerList().getPlayer(id);
    }

    private static void release(UUID id, net.minecraft.world.entity.Entity target) {
        if (target instanceof net.minecraft.world.entity.player.Player pl) {
            pl.removeEffect(com.example.combatplus.effect.ModEffects.HOOKED);
        }
        HOOKED.remove(id);
        TIMEOUT.remove(id);
    }

    private static void release(UUID id) {
        HOOKED.remove(id);
        TIMEOUT.remove(id);
    }
}
