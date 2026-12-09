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
import net.minecraft.world.InteractionHand;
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

    private static ItemStack hidden = ItemStack.EMPTY;
    /** 0 = 正前方，1 = 右侧，用于走路↔跑步的平滑过渡 */
    private static float sideAnim = 0f;

    /** 渲染前把主手物品藏起来，原版就不会再画一个手持盾 */
    @SubscribeEvent
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get()
                && player == Minecraft.getInstance().player
                && ClientShieldState.deployed) {
            hidden = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        // 先把主手恢复，再画盾
        if (!hidden.isEmpty()) {
            event.getEntity().setItemInHand(InteractionHand.MAIN_HAND, hidden);
            hidden = ItemStack.EMPTY;
        }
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
        // 站到玩家身上，再按头部朝向旋转
        pose.translate(0.0, 1.42, 0.0);   // 头部高度
        // 跟随角色身体的朝向（不是相机视角），并做插值避免抖动
        float partial = event.getPartialTick();
        float bodyYaw = player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * partial;
        pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw + 180f));   // 盾面朝外
        pose.mulPose(Axis.XP.rotationDegrees(player.getXRot() * 0.35f));

        // 跑步且在地面才移到右侧；起跳自动回正
        boolean sprinting = player.isSprinting() && player.onGround();
        sideAnim += ((sprinting ? 1f : 0f) - sideAnim) * 0.22f;
        if (sideAnim < 0.01f) {
            sideAnim = 0f;
        }
        float side = sideAnim;

        pose.translate(0.48f * side, 0.0, -0.62f + 0.14f * side);   // 身前
        if (side > 0f) {
            pose.mulPose(Axis.YP.rotationDegrees(-32f * side));
        }
        pose.scale(0.150f, 0.150f, 0.150f);

        VertexConsumer vc = buffer.getBuffer(RenderType.entitySolid(TEX));
        Matrix4f m = pose.last().pose();
        int ov = OverlayTexture.NO_OVERLAY;

        // 窗口缩小到只露头部（宽 ±1.3 单位，高 2.2~4.6）
        // 窗口只够露出头部
        ShieldMesh.drawBodyWithHole(vc, m, light, ov, 0.16f, 0.26f, 0.55f,
                1.15f, 3.3f, 0.1f);
        ShieldMesh.drawShoulders(vc, m, light, ov, 0.20f, 0.32f, 0.62f);
        ShieldMesh.drawGrille(vc, m, light, ov);

        pose.popPose();
    }
}
