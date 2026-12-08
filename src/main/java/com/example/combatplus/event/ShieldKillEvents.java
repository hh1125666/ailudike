package com.example.combatplus.event;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ShieldData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** 击杀统计与连杀播报：10 秒内连杀 3 / 5 / 10 全服广播 */
@EventBusSubscriber(modid = CombatPlus.MODID)
public class ShieldKillEvents {

    private static final int COMBO_WINDOW = 10 * 20;

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) {
            return;
        }
        if (killer.level().isClientSide) {
            return;
        }
        ShieldData data = ShieldData.get(killer);
        int now = killer.tickCount;

        if (now - data.lastKillTick > COMBO_WINDOW) {
            data.kills = 0;
        }
        data.lastKillTick = now;
        data.kills++;

        if (data.kills == 3 || data.kills == 5 || data.kills == 10) {
            var server = killer.getServer();
            if (server == null) {
                return;
            }
            Component msg = Component.translatable("msg.combatplus.combo", killer.getDisplayName(), data.kills)
                    .withStyle(switch (data.kills) {
                        case 10 -> ChatFormatting.DARK_PURPLE;
                        case 5 -> ChatFormatting.GOLD;
                        default -> ChatFormatting.YELLOW;
                    });
            server.getPlayerList().broadcastSystemMessage(msg, false);
        }
    }
}
