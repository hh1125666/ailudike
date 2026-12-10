package com.example.combatplus.net;

import com.example.combatplus.item.RiotShieldItem;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ServerPayloadHandler {

    private ServerPayloadHandler() {}

    public static void handleShieldHook(ShieldHookPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                var main = sp.getMainHandItem();
                var off = sp.getOffhandItem();
                if (main.getItem() == com.example.combatplus.item.ModItems.TACTICAL_SHIELD.get()
                        && off.getItem() == com.example.combatplus.item.ModItems.GRAPPLING_HOOK.get()) {
                    com.example.combatplus.item.GrapplingHookItem.fire(
                            sp.level(), sp, off, net.minecraft.world.InteractionHand.OFF_HAND);
                }
            }
        });
    }

    public static void handleBash(ShieldBashPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                RiotShieldItem.doBash(sp);
            }
        });
    }
}
