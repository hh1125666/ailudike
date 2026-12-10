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

    private static final java.util.Map<java.util.UUID, ItemStack> HIDDEN = new java.util.HashMap<>();
    /** 0 = 正前方，1 = 右侧，用于走路↔跑步的平滑过渡 */
    private static float sideAnim = 0f;
    /** 举盾过渡：0 = 收起，1 = 架设 */
    private static float raiseAnim = 0f;

    /** 渲染前把主手物品藏起来，原版就不会再画一个手持盾 */
    @SubscribeEvent
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get()) {
            HIDDEN.put(player.getUUID(), player.getMainHandItem());
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        // 先把主手恢复，再画盾
        ItemStack restore = HIDDEN.remove(event.getEntity().getUUID());
        if (restore != null && !restore.isEmpty()) {
            event.getEntity().setItemInHand(InteractionHand.MAIN_HAND, restore);
        }
        Player player = event.getEntity();
        if (player == null || !player.isAlive()) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() != ModItems.TACTICAL_SHIELD.get()) {
            return;
        }
        // 其他玩家：主手有盾就渲染（手持即架设）
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        boolean isLocal = player == Minecraft.getInstance().player;
        float ease = isLocal ? com.example.combatplus.client.ShieldAnimState.ease() : 1f;
        if (ease <= 0.001f) {
            return;   // 完全折叠就不画
        }

        pose.pushPose();
        // 站到玩家身上，再按头部朝向旋转
        pose.translate(0.0, 1.01 - (1f - ease) * 0.9f, 0.0);   // 盾顶与头顶齐平   // 收起时从下方滑入   // 头部高度
        // 跟随角色身体的朝向（不是相机视角），并做插值避免抖动
        float partial = event.getPartialTick();
        float bodyYaw = player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * partial;
        pose.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));   // 与实体渲染一致

        // 跑步且在地面才移到右侧；起跳自动回正
        double speed2 = player.getDeltaMovement().horizontalDistanceSqr();
        boolean hooking = isLocal && com.example.combatplus.net.ClientHookState.active;
        boolean sprinting = hooking
                || ((player.isSprinting() || speed2 > 0.02D) && player.onGround());
        sideAnim += ((sprinting ? 1f : 0f) - sideAnim) * 0.22f;
        if (sideAnim < 0.01f) {
            sideAnim = 0f;
        }
        float side = sideAnim;

        ClientShieldState.punchAnim *= 0.80f;
        if (ClientShieldState.punchAnim < 0.01f) {
            ClientShieldState.punchAnim = 0f;
        }
        float push = ClientShieldState.punchAnim * 0.22f;
        // 站立：身前；跑步：转到身体右侧、盾面朝右、贴住身体
        float backOff = 0f;   // 直接在身前展开

        // ---- 走路/跑步摇晃：吃原版行走相位，和腿同步 ----
        float walkPos = player.walkAnimation.position(partial);
        float walkSpeed = Math.min(1f, player.walkAnimation.speed(partial));
        float phase = walkPos * (float) Math.PI * 2f;
        boolean running = player.isSprinting();
        float amp = (running ? 0.026f : 0.010f) * walkSpeed;
        float bobY = (float) Math.cos(phase) * amp;
        float bobX = (float) Math.sin(phase * 0.5f) * amp * 0.5f;
        float rollDeg = (float) Math.sin(phase * 0.5f) * (running ? 2.6f : 1.1f) * walkSpeed;
        float pitchDeg = (float) Math.cos(phase) * (running ? 1.8f : 0.7f) * walkSpeed;

        pose.translate(0.55f * side + bobX, bobY, -0.62f + 0.52f * side + backOff - push);
        if (pitchDeg != 0f) {
            pose.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        }
        if (rollDeg != 0f) {
            pose.mulPose(Axis.ZP.rotationDegrees(rollDeg));
        }
        if (side > 0f) {
            pose.mulPose(Axis.YP.rotationDegrees(-90f * side));   // 整体转 90°
        }
        // 折叠态：角度小、矮；展开态：90° 弧面、满高
        float halfAngle = 4f + 41f * ease;
        float hScale = 0.55f + 0.45f * ease;
        pose.scale(-0.120f, 0.120f * hScale, 0.120f);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        Matrix4f m = pose.last().pose();
        int ov = OverlayTexture.NO_OVERLAY;

        // 窗口缩小到只露头部（宽 ±1.3 单位，高 2.2~4.6）
        // 窗口只够露出头部
        ShieldMesh.drawBodyWithHole(vc, m, light, ov, 0.16f, 0.26f, 0.55f,
                1.10f, 6.6f, 3.0f, halfAngle);
        ShieldMesh.drawShoulders(vc, m, light, ov, 0.20f, 0.32f, 0.62f);
        ShieldMesh.drawGrille(vc, m, light, ov);
        ShieldMesh.drawDetails(vc, m, light, ov, 0.16f, 0.26f, 0.55f);

        VertexConsumer glass = buffer.getBuffer(RenderType.entityTranslucent(TEX));
        float hpRatio = Math.max(0f, Math.min(1f, ClientShieldState.windowHp / 150f));
        ShieldMesh.drawGlass(glass, m, light, ov, 1.10f, 3.0f, 6.6f, hpRatio);

        pose.popPose();
    }
}
