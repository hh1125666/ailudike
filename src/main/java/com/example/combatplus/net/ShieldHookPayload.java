package com.example.combatplus.net;

import com.example.combatplus.CombatPlus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 客户端 → 服务端：主手盾 + 副手钩爪，按 X 发射 */
public record ShieldHookPayload() implements CustomPacketPayload {

    public static final Type<ShieldHookPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "shield_hook"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShieldHookPayload> STREAM_CODEC =
            StreamCodec.unit(new ShieldHookPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
