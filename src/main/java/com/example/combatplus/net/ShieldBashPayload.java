package com.example.combatplus.net;

import com.example.combatplus.CombatPlus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 客户端 → 服务端：左键盾击（点空气也触发） */
public record ShieldBashPayload() implements CustomPacketPayload {

    public static final Type<ShieldBashPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "shield_bash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShieldBashPayload> STREAM_CODEC =
            StreamCodec.unit(new ShieldBashPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
