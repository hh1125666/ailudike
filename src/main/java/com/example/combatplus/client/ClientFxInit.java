package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.client.render.GrappleRenderer;
import com.example.combatplus.net.ClientShieldState;
import com.example.combatplus.util.ClientFxBridge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** 客户端把特效桥接到真正的渲染器 */
@EventBusSubscriber(modid = CombatPlus.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientFxInit {

    private ClientFxInit() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ClientFxBridge.HOOK_FX = GrappleRenderer::show;
            ClientFxBridge.PUNCH_FX = () -> {
                if (ClientShieldState.deployed) {
                    ClientShieldState.punchAnim = 1f;
                }
            };
        });
    }
}
