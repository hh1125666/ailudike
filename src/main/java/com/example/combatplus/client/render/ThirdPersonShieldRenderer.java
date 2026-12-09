package com.example.combatplus.client.render;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ModItems;
import com.example.combatplus.net.ClientShieldState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;

/**
 * 第三人称：在玩家身前画盾牌，让队友也能看见你举着盾。
 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public class ThirdPersonShieldRenderer {

    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "textures/item/shield_plate.png");

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (player == null || !player.isAlive()) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() != ModItems.TACTICAL_SHIELD.get()) {
            return;
        }
        // 目前只有本地玩家有同步状态
        if (player != Minecraft.getInstance().player) {
            return;
        }
        if (!ClientShieldState.deployed) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        pose.pushPose();
        // 身前：胸前高度，前方 0.45 格
        pose.translate(0.0, 1.05, -0.42);
        // 面朝玩家前方（模型默认朝 -Z，玩家朝向也是 -Z，所以不用转）
        pose.scale(0.055f, 0.055f, 0.055f);

        VertexConsumer vc = buffer.getBuffer(RenderType.entitySolid(TEX));
        Matrix4f m = pose.last().pose();
        int ov = OverlayTexture.NO_OVERLAY;

        ShieldMesh.drawBodyWithHole(vc, m, light, ov, 0.16f, 0.26f, 0.55f);
        ShieldMesh.drawShoulders(vc, m, light, ov, 0.20f, 0.32f, 0.62f);
        ShieldMesh.drawGrille(vc, m, light, ov);

        pose.popPose();
    }
}
