package com.example.combatplus.net;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.example.combatplus.CombatPlus;

@EventBusSubscriber(modid = CombatPlus.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModNetworking {

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                ShieldBashPayload.TYPE,
                ShieldBashPayload.STREAM_CODEC,
                ServerPayloadHandler::handleBash
        );
        registrar.playToClient(
                HookLinePayload.TYPE,
                HookLinePayload.STREAM_CODEC,
                ClientHookLineHandler::handle
        );
        registrar.playToServer(
                ShieldHookPayload.TYPE,
                ShieldHookPayload.STREAM_CODEC,
                ServerPayloadHandler::handleShieldHook
        );
        registrar.playToClient(
                ShieldSyncPayload.TYPE,
                ShieldSyncPayload.STREAM_CODEC,
                ClientPayloadHandler::handle
        );
    }
}
