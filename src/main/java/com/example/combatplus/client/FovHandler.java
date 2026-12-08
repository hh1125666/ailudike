package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.effect.ModEffects;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

/**
 * 疲劳期间锁住 FOV。
 * 原版 FOV 会随移动速度变化，移速被压后视野会缩，这里强制改回 1.0。
 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public class FovHandler {

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        if (event.getPlayer().hasEffect(ModEffects.FATIGUE)) {
            event.setNewFovModifier(1.0F);
        }
    }
}
