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

    /** 别人的钩爪绳（可同时存在多根） */
    private static final java.util.List<RemoteLine> REMOTE = new java.util.ArrayList<>();

    private record RemoteLine(Vec3 from, Vec3 to, int ticks) {}

    private GrappleRenderer() {}

    /** 发射时调用（客户端本地预测，纯视觉） */
    public static void show(Vec3 from, Vec3 to, int durationTicks) {
        start = from;
        end = to;
        ticks = durationTicks;
    }

    /** 收到别人的绳子 */
    public static void showRemote(Vec3 from, Vec3 to, int durationTicks) {
        REMOTE.add(new RemoteLine(from, to, durationTicks));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        boolean hasOwn = ticks > 0 && start != null && end != null;
        if (!hasOwn && REMOTE.isEmpty()) {
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (hasOwn) {
            ticks--;
        }

        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 cam = event.getCamera().getPosition();

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Matrix4f m = pose.last().pose();
        if (hasOwn) {
            line(lines, m, start, end);
            cross(lines, m, end);
        }
        // 别人的绳子
        for (int i = REMOTE.size() - 1; i >= 0; i--) {
            RemoteLine rl = REMOTE.get(i);
            line(lines, m, rl.from(), rl.to());
            cross(lines, m, rl.to());
            int left = rl.ticks() - 1;
            if (left <= 0) {
                REMOTE.remove(i);
            } else {
                REMOTE.set(i, new RemoteLine(rl.from(), rl.to(), left));
            }
        }

        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void cross(VertexConsumer vc, Matrix4f m, Vec3 at) {
        double s = 0.16D;
        line(vc, m, at.add(-s, 0, 0), at.add(s, 0, 0));
        line(vc, m, at.add(0, -s, 0), at.add(0, s, 0));
        line(vc, m, at.add(0, 0, -s), at.add(0, 0, s));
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
