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

        // 服务端方向的包：handler 在 common 包，安全
        registrar.playToServer(
                ShieldBashPayload.TYPE,
                ShieldBashPayload.STREAM_CODEC,
                ServerPayloadHandler::handleBash
        );
        registrar.playToServer(
                ShieldHookPayload.TYPE,
                ShieldHookPayload.STREAM_CODEC,
                ServerPayloadHandler::handleShieldHook
        );

        // 客户端方向的包：用 lambda 包一层，
        // 让客户端类只在收到包时才解析，服务端注册阶段不会加载它们
        registrar.playToClient(
                HookLinePayload.TYPE,
                HookLinePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        ClientHookLineHandler.handle(payload, context))
        );
        registrar.playToClient(
                ShieldSyncPayload.TYPE,
                ShieldSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        ClientPayloadHandler.handle(payload, context))
        );
    }
}
