package com.example.combatplus.client.render;

import com.example.combatplus.CombatPlus;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * 钩爪绳子与钩子的可视化。
 * 发射时记录起点/终点，之后若干 tick 内画出绳子和末端的钩子方块。
 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public final class GrappleRenderer {

    private static Vec3 start = null;
    private static Vec3 end = null;
    private static int ticks = 0;

    private GrappleRenderer() {}

    /** 发射时调用（客户端本地预测，纯视觉） */
    public static void show(Vec3 from, Vec3 to, int durationTicks) {
        start = from;
        end = to;
        ticks = durationTicks;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (ticks <= 0 || start == null || end == null) {
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        ticks--;

        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 cam = event.getCamera().getPosition();

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Matrix4f m = pose.last().pose();
        // 绳子
        line(lines, m, start, end);
        // 末端钩子：一个十字
        double s = 0.16D;
        line(lines, m, end.add(-s, 0, 0), end.add(s, 0, 0));
        line(lines, m, end.add(0, -s, 0), end.add(0, s, 0));
        line(lines, m, end.add(0, 0, -s), end.add(0, 0, s));

        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void line(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b) {
        Vec3 dir = b.subtract(a).normalize();
        vc.addVertex(m, (float) a.x, (float) a.y, (float) a.z)
          .setColor(200, 200, 210, 255)
          .setNormal((float) dir.x, (float) dir.y, (float) dir.z);
        vc.addVertex(m, (float) b.x, (float) b.y, (float) b.z)
          .setColor(200, 200, 210, 255)
          .setNormal((float) dir.x, (float) dir.y, (float) dir.z);
    }
}
