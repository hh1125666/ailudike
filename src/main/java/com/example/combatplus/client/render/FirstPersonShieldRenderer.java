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
    /** 0 = 完全收起，1 = 完全架设，每帧向目标插值 */
    private static float animProgress = 0f;
    /** 0 = 正前，1 = 右侧，跑步切盾的过渡 */
    private static float sideAnim = 0f;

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

        // 只要主手是盾就由我们接管，避免切出瞬间露出原版方块模型
        event.setCanceled(true);

        if (!logged) {
            logged = true;
            System.out.println("[CombatPlus][DIAG] FirstPersonShieldRenderer active");
        }

        boolean sprinting = player.isSprinting();

        // 平滑过渡：架设 1，收起 0
        float target = ClientShieldState.deployed ? 1f : 0f;
        animProgress += (target - animProgress) * 0.28f;
        if (animProgress < 0.01f) {
            animProgress = 0f;
        }

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();

        float p = animProgress;
        float ease = p * p * (3 - 2 * p);   // 平滑曲线

        // ---- 走路/跑步摇晃 ----
        float partial = event.getPartialTick();
        float time = player.tickCount + partial;
        boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.0025
                && player.onGround();
        float bobY = 0f, bobX = 0f, rollDeg = 0f, pitchDeg = 0f;
        if (moving) {
            // 直接吃原版行走动画的相位，跟手臂和腿同步，不会各晃各的
            float walkPos = player.walkAnimation.position(partial);
            float walkSpeed = Math.min(1f, player.walkAnimation.speed(partial));
            float amp = (sprinting ? 0.020f : 0.008f) * walkSpeed;
            float phase = walkPos * (float) Math.PI * 2f;
            bobY = (float) Math.cos(phase) * amp;
            bobX = (float) Math.sin(phase * 0.5f) * amp * 0.45f;
            rollDeg = (float) Math.sin(phase * 0.5f) * (sprinting ? 2.0f : 0.8f) * walkSpeed;
            pitchDeg = (float) Math.cos(phase) * (sprinting ? 1.4f : 0.5f) * walkSpeed;
        }
        bobY *= ease;
        bobX *= ease;
        rollDeg *= ease;
        pitchDeg *= ease;

        pose.pushPose();

        // 只有跑步且在地面才侧移，起跳回正
        double fspeed = player.getDeltaMovement().horizontalDistanceSqr();
        boolean hooking = com.example.combatplus.net.ClientHookState.active;
        boolean shiftSide = hooking
                || ((player.isSprinting() || fspeed > 0.02D) && player.onGround());
        sideAnim += ((shiftSide ? 1f : 0f) - sideAnim) * 0.20f;
        if (sideAnim < 0.01f) {
            sideAnim = 0f;
        }
        float side = sideAnim;

        // 镜头坐标系：-Z 向前
        float baseX = 1.25f * side * ease;
        // 撞击：向前顶一下，随后衰减
        ClientShieldState.punchAnim *= 0.80f;
        if (ClientShieldState.punchAnim < 0.01f) {
            ClientShieldState.punchAnim = 0f;
        }
        float push = ClientShieldState.punchAnim * 0.20f;
        float baseY = 0.07f - (1f - ease) * 0.80f;   // 昨晚的高度
        float baseZ = -0.90f;   // 固定在身前展开

        pose.translate(baseX + bobX, baseY + bobY, baseZ - push);
        if (side > 0f) {
            pose.mulPose(Axis.YP.rotationDegrees(-34f * side * ease));
        }
        pose.mulPose(Axis.XP.rotationDegrees(4f + pitchDeg + (1f - ease) * 35f));
        if (rollDeg != 0f) {
            pose.mulPose(Axis.ZP.rotationDegrees(rollDeg));
        }

        float sc = 0.132f * (0.55f + 0.45f * ease);
        float halfAngle = 4f + 41f * ease;
        float hScale = 0.60f + 0.40f * ease;
        pose.scale(sc, sc * hScale, sc);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        Matrix4f m = pose.last().pose();
        int ov = OverlayTexture.NO_OVERLAY;

        // 观察窗区域不画任何东西 → 真正镂空，能看到外面
        // 先把所有不透明部件画完
        ShieldMesh.drawBodyWithHole(vc, m, light, ov, 0.16f, 0.26f, 0.55f, 4.8f, 5.0f, -1.4f, halfAngle);
        ShieldMesh.drawShoulders(vc, m, light, ov, 0.20f, 0.32f, 0.62f);
        ShieldMesh.drawGrille(vc, m, light, ov);
        ShieldMesh.drawDetails(vc, m, light, ov, 0.16f, 0.26f, 0.55f);

        // 最后画半透明玻璃，避免中途切换 RenderType 打乱 BufferBuilder
        VertexConsumer glass = buffer.getBuffer(RenderType.entityTranslucent(TEX));
        float hpRatio = Math.max(0f, Math.min(1f, ClientShieldState.windowHp / 150f));
        ShieldMesh.drawGlass(glass, m, light, ov, 4.8f, -1.4f, 5.0f, hpRatio);

        pose.popPose();
    }
}
