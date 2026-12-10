package com.example.combatplus.net;

import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 客户端收到别人的钩爪绳子，交给渲染器 */
@OnlyIn(Dist.CLIENT)
public final class ClientHookLineHandler {

    private ClientHookLineHandler() {}

    public static void handle(HookLinePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            com.example.combatplus.client.render.GrappleRenderer.showRemote(
                    new Vec3(payload.x1(), payload.y1(), payload.z1()),
                    new Vec3(payload.x2(), payload.y2(), payload.z2()),
                    payload.ticks());
        });
    }
}
