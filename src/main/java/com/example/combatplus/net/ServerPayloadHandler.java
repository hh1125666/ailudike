package com.example.combatplus.net;

import com.example.combatplus.item.RiotShieldItem;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ServerPayloadHandler {

    private ServerPayloadHandler() {}

    public static void handleBash(ShieldBashPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer sp) {
                RiotShieldItem.doBash(sp);
            }
        });
    }
}
