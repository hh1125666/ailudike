package com.example.combatplus.net;

import com.example.combatplus.CombatPlus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 服务端 → 客户端：体力、观察窗血量、架设状态 */
public record ShieldSyncPayload(int stamina, int windowHp, boolean deployed, boolean windowBroken, int cooldown)
        implements CustomPacketPayload {

    public static final Type<ShieldSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "shield_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShieldSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ShieldSyncPayload::stamina,
                    ByteBufCodecs.VAR_INT, ShieldSyncPayload::windowHp,
                    ByteBufCodecs.BOOL, ShieldSyncPayload::deployed,
                    ByteBufCodecs.BOOL, ShieldSyncPayload::windowBroken,
                    ByteBufCodecs.VAR_INT, ShieldSyncPayload::cooldown,
                    ShieldSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
