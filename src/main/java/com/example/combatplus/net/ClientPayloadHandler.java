package com.example.combatplus.net;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 只在客户端存在 */
@OnlyIn(Dist.CLIENT)
public class ClientPayloadHandler {

    public static void handle(ShieldSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (Minecraft.getInstance().player == null) {
                return;
            }
            ClientShieldState.stamina = payload.stamina();
            ClientShieldState.windowHp = payload.windowHp();
            ClientShieldState.deployed = payload.deployed();
            ClientShieldState.windowBroken = payload.windowBroken();
            ClientShieldState.cooldown = payload.cooldown();
            ClientShieldState.lastUpdate = System.currentTimeMillis();
        });
    }
}
