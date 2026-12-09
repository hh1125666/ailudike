package com.example.combatplus.client.render;

import com.example.combatplus.CombatPlus;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * 手写盾牌渲染器：直接用四边形拼出弧面，不依赖 GeckoLib。
 *
 * 模型坐标：16 单位 = 1 格，渲染前统一 scale(1/16)。
 * 面朝 -Z（北），玩家视线方向。
 */
public class ShieldBEWLR extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "textures/item/shield_geo.png");

    // ---- 形状参数（改这几个数就能调外观）----
    private static final float HALF_W = 6.3f;      // 半宽
    private static final float TOP = 6.6f;         // 顶部 y
    private static final float BOTTOM = -6.6f;     // 底部 y
    private static final float RADIUS = 13.0f;     // 弧半径，越小越弯
    private static final float HALF_ANGLE = 32f;   // 左右张开角度（度）
    private static final float THICK = 0.65f;      // 厚度
    private static final int SEGS = 9;             // 分段数

    private static boolean logged = false;

    public ShieldBEWLR() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
              Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        if (!logged) {
            logged = true;
            System.out.println("[CombatPlus][DIAG] ShieldBEWLR.renderByItem CALLED ctx=" + ctx);
        }

        pose.pushPose();
        pose.scale(0.0625f, 0.0625f, 0.0625f);   // 16 单位 → 1 格

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutout(TEX));
        Matrix4f m = pose.last().pose();

        drawArc(vc, m, light, overlay);
        drawWindow(vc, m, light, overlay);

        pose.popPose();
    }

    /** 主体弧面：每段一个朝前的四边形 + 一个朝后的 */
    private void drawArc(VertexConsumer vc, Matrix4f m, int light, int overlay) {
        for (int i = 0; i < SEGS; i++) {
            float t0 = (float) i / SEGS * 2 - 1;
            float t1 = (float) (i + 1) / SEGS * 2 - 1;
            float a0 = (float) Math.toRadians(HALF_ANGLE * t0);
            float a1 = (float) Math.toRadians(HALF_ANGLE * t1);

            float x0 = RADIUS * (float) Math.sin(a0);
            float z0 = RADIUS * (float) (1 - Math.cos(a0));
            float x1 = RADIUS * (float) Math.sin(a1);
            float z1 = RADIUS * (float) (1 - Math.cos(a1));

            // 前面（朝向 -Z 一侧稍微前移）
            quad(vc, m, light, overlay,
                    x0, TOP, z0 - THICK, x1, TOP, z1 - THICK,
                    x1, BOTTOM, z1 - THICK, x0, BOTTOM, z0 - THICK);
            // 后面
            quad(vc, m, light, overlay,
                    x1, TOP, z1 + THICK, x0, TOP, z0 + THICK,
                    x0, BOTTOM, z0 + THICK, x1, BOTTOM, z1 + THICK);
        }
    }

    /** 观察窗：中间一块半透明面板 */
    private void drawWindow(VertexConsumer vc, Matrix4f m, int light, int overlay) {
        float w = 2.4f;
        float y1 = 3.0f, y2 = 6.2f;
        quad(vc, m, light, overlay,
                -w, y2, -THICK - 0.06f, w, y2, -THICK - 0.06f,
                w, y1, -THICK - 0.06f, -w, y1, -THICK - 0.06f);
    }

    /** 画一个四边形（法线朝外，UV 用整张图） */
    private void quad(VertexConsumer vc, Matrix4f m, int light, int overlay,
                      float x1, float y1, float z1,
                      float x2, float y2, float z2,
                      float x3, float y3, float z3,
                      float x4, float y4, float z4) {
        vc.addVertex(m, x1, y1, z1).setColor(255, 255, 255, 255).setUv(0.05f, 0.05f)
          .setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x2, y2, z2).setColor(255, 255, 255, 255).setUv(0.95f, 0.05f)
          .setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x3, y3, z3).setColor(255, 255, 255, 255).setUv(0.95f, 0.95f)
          .setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x4, y4, z4).setColor(255, 255, 255, 255).setUv(0.05f, 0.95f)
          .setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
    }
}
