package com.example.combatplus.net;

import com.example.combatplus.CombatPlus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 服务端 → 客户端：某人的钩爪绳子（起点、终点、持续 tick） */
public record HookLinePayload(double x1, double y1, double z1,
                              double x2, double y2, double z2, int ticks)
        implements CustomPacketPayload {

    public static final Type<HookLinePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "hook_line"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HookLinePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeDouble(p.x1());
                        buf.writeDouble(p.y1());
                        buf.writeDouble(p.z1());
                        buf.writeDouble(p.x2());
                        buf.writeDouble(p.y2());
                        buf.writeDouble(p.z2());
                        buf.writeVarInt(p.ticks());
                    },
                    buf -> new HookLinePayload(
                            buf.readDouble(), buf.readDouble(), buf.readDouble(),
                            buf.readDouble(), buf.readDouble(), buf.readDouble(),
                            buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
