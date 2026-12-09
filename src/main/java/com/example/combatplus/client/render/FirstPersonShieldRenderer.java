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
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;

/**
 * 第一人称：取消原版手部渲染，自己把盾牌画在镜头前。
 * 站立：正前方挡住视野；奔跑：移到右侧、只守右前方。
 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public class FirstPersonShieldRenderer {

    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "textures/item/shield_plate.png");

    private static boolean logged = false;

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.getItem() != ModItems.TACTICAL_SHIELD.get()) {
            return;
        }

        // 只在架设时接管，收起交给原版
        if (!ClientShieldState.deployed) {
            return;
        }

        event.setCanceled(true);

        if (!logged) {
            logged = true;
            System.out.println("[CombatPlus][DIAG] FirstPersonShieldRenderer active");
        }

        boolean sprinting = player.isSprinting();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        pose.pushPose();

        // 镜头坐标系：-Z 向前
        if (sprinting) {
            pose.translate(0.42f, -0.26f, -0.78f);   // 奔跑：挪到右侧
            pose.mulPose(Axis.YP.rotationDegrees(-42f));
        } else {
            pose.translate(0.0f, -0.22f, -0.82f);    // 站立：正前方
        }
        pose.mulPose(Axis.XP.rotationDegrees(4f));
        pose.scale(0.030f, 0.030f, 0.030f);

        VertexConsumer vc = buffer.getBuffer(RenderType.entitySolid(TEX));
        Matrix4f m = pose.last().pose();
        int ov = OverlayTexture.NO_OVERLAY;

        ShieldMesh.drawBody(vc, m, light, ov, 0.16f, 0.26f, 0.55f);
        ShieldMesh.drawShoulders(vc, m, light, ov, 0.20f, 0.32f, 0.62f);
        ShieldMesh.drawWindow(vc, m, light, ov);
        ShieldMesh.drawGrille(vc, m, light, ov);

        pose.popPose();
    }
}
