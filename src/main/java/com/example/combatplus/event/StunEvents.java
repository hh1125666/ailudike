package com.example.combatplus.event;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.effect.ModEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** 僵直期间：不能攻击、不能使用物品 */
@EventBusSubscriber(modid = CombatPlus.MODID)
public class StunEvents {

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof Player p && (p.hasEffect(ModEffects.STUN) || p.hasEffect(ModEffects.HOOKED))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof Player p && (p.hasEffect(ModEffects.STUN) || p.hasEffect(ModEffects.HOOKED))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof Player p && (p.hasEffect(ModEffects.STUN) || p.hasEffect(ModEffects.HOOKED))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof Player p && (p.hasEffect(ModEffects.STUN) || p.hasEffect(ModEffects.HOOKED))) {
            event.setCanceled(true);
        }
    }
}
