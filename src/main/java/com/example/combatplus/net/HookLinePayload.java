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
            StreamCodec.composite(
                    ByteBufCodecs.DOUBLE, HookLinePayload::x1,
                    ByteBufCodecs.DOUBLE, HookLinePayload::y1,
                    ByteBufCodecs.DOUBLE, HookLinePayload::z1,
                    ByteBufCodecs.DOUBLE, HookLinePayload::x2,
                    ByteBufCodecs.DOUBLE, HookLinePayload::y2,
                    ByteBufCodecs.DOUBLE, HookLinePayload::z2,
                    ByteBufCodecs.VAR_INT, HookLinePayload::ticks,
                    HookLinePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
