package com.example.combatplus.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * 盾牌几何：所有顶点都在这里算，BEWLR 和第一人称渲染共用。
 * 坐标系：16 单位 = 1 格，面朝 -Z。
 */
public final class ShieldMesh {

    public static final float HALF_W = 6.3f;
    public static final float TOP = 6.6f;
    public static final float BOTTOM = -6.6f;
    public static final float RADIUS = 9.0f;
    public static final float HALF_ANGLE = 45f;   // 总张开 90°
    public static final float THICK = 1.30f;
    public static final int SEGS = 13;

    private ShieldMesh() {}

    /** 主体弧面 */
    public static void drawBody(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                float r, float g, float b) {
        for (int i = 0; i < SEGS; i++) {
            float t0 = (float) i / SEGS * 2 - 1;
            float t1 = (float) (i + 1) / SEGS * 2 - 1;
            float a0 = (float) Math.toRadians(HALF_ANGLE * t0);
            float a1 = (float) Math.toRadians(HALF_ANGLE * t1);
            float x0 = RADIUS * (float) Math.sin(a0);
            float z0 = RADIUS * (float) (1 - Math.cos(a0));
            float x1 = RADIUS * (float) Math.sin(a1);
            float z1 = RADIUS * (float) (1 - Math.cos(a1));

            quad(vc, m, light, overlay, r, g, b,
                    x0, TOP, z0 - THICK, x1, TOP, z1 - THICK,
                    x1, BOTTOM, z1 - THICK, x0, BOTTOM, z0 - THICK);
            quad(vc, m, light, overlay, r * 0.7f, g * 0.7f, b * 0.7f,
                    x1, TOP, z1 + THICK, x0, TOP, z0 + THICK,
                    x0, BOTTOM, z0 + THICK, x1, BOTTOM, z1 + THICK);
        }
    }

    /** 主体弧面，但观察窗区域挖空（第一人称用，能看到外面） */
    public static void drawBodyWithHole(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                        float r, float g, float b) {
        drawBodyWithHole(vc, m, light, overlay, r, g, b, 4.8f, 5.0f, -1.4f);
    }

    /** 可指定窗口尺寸：第三人称用更小的窗，只露出头部 */
    public static void drawBodyWithHole(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                        float r, float g, float b,
                                        float holeW, float holeTop, float holeBottom) {
        for (int i = 0; i < SEGS; i++) {
            float t0 = (float) i / SEGS * 2 - 1;
            float t1 = (float) (i + 1) / SEGS * 2 - 1;
            float a0 = (float) Math.toRadians(HALF_ANGLE * t0);
            float a1 = (float) Math.toRadians(HALF_ANGLE * t1);
            float x0 = RADIUS * (float) Math.sin(a0);
            float z0 = RADIUS * (float) (1 - Math.cos(a0));
            float x1 = RADIUS * (float) Math.sin(a1);
            float z1 = RADIUS * (float) (1 - Math.cos(a1));

            boolean inHole = (x0 < holeW || x1 > -holeW) && !(x0 >= holeW && x1 >= holeW)
                             && !(x0 <= -holeW && x1 <= -holeW);
            boolean overlapsHole = Math.max(x0, x1) > -holeW && Math.min(x0, x1) < holeW;

            // 弧面明暗：正对镜头的段最亮，两侧渐暗
            float mid = (x0 + x1) * 0.5f;
            float shade = 1.0f - Math.min(0.55f, Math.abs(mid) / 8.0f);
            float sr = r * shade, sg = g * shade, sb = b * shade;

            if (!overlapsHole) {
                seg(vc, m, light, overlay, sr, sg, sb, x0, BOTTOM, x1, TOP, z0, z1);
            } else {
                seg(vc, m, light, overlay, sr, sg, sb, x0, holeTop, x1, TOP, z0, z1);
                seg(vc, m, light, overlay, sr, sg, sb, x0, BOTTOM, x1, holeBottom, z0, z1);
            }
        }
    }

    private static void seg(VertexConsumer vc, Matrix4f m, int light, int overlay,
                            float r, float g, float b,
                            float x0, float y0, float x1, float y1, float z0, float z1) {
        if (y1 - y0 < 0.01f) {
            return;
        }
        // 正面：亮
        quad(vc, m, light, overlay, r, g, b,
                x0, y1, z0 - THICK, x1, y1, z1 - THICK,
                x1, y0, z1 - THICK, x0, y0, z0 - THICK);
        // 背面：暗
        quad(vc, m, light, overlay, r * 0.45f, g * 0.45f, b * 0.45f,
                x1, y1, z1 + THICK, x0, y1, z0 + THICK,
                x0, y0, z0 + THICK, x1, y0, z1 + THICK);
        // 上下边缘：中等亮度，做出厚度
        quad(vc, m, light, overlay, r * 0.75f, g * 0.75f, b * 0.75f,
                x0, y1, z0 - THICK, x1, y1, z1 - THICK,
                x1, y1, z1 + THICK, x0, y1, z0 + THICK);
        quad(vc, m, light, overlay, r * 0.6f, g * 0.6f, b * 0.6f,
                x0, y0, z0 - THICK, x1, y0, z1 - THICK,
                x1, y0, z1 + THICK, x0, y0, z0 + THICK);
        // 左右侧面：把正反两面之间的空腔封死
        quad(vc, m, light, overlay, r * 0.55f, g * 0.55f, b * 0.55f,
                x0, y1, z0 - THICK, x0, y1, z0 + THICK,
                x0, y0, z0 + THICK, x0, y0, z0 - THICK);
        quad(vc, m, light, overlay, r * 0.55f, g * 0.55f, b * 0.55f,
                x1, y1, z1 - THICK, x1, y1, z1 + THICK,
                x1, y0, z1 + THICK, x1, y0, z1 - THICK);
    }

    /** 观察窗（深色玻璃） */
    public static void drawWindow(VertexConsumer vc, Matrix4f m, int light, int overlay) {
        float w = 4.8f, y1 = -1.4f, y2 = 5.0f, z = -THICK - 0.05f;
        quad(vc, m, light, overlay, 30, 60, 90,
                -w, y2, z, w, y2, z, w, y1, z, -w, y1, z);
    }

    /** 顶部两肩：同样带弧度和厚度 */
    public static void drawShoulders(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                     float r, float g, float b) {
        float y0 = TOP - 0.1f, y1 = TOP + 2.4f;
        for(int i = 0; i < SEGS; i++){
            float t0 = (float) i / SEGS * 2 - 1;
            float t1 = (float) (i + 1) / SEGS * 2 - 1;
            float a0 = (float) Math.toRadians(HALF_ANGLE * t0);
            float a1 = (float) Math.toRadians(HALF_ANGLE * t1);
            float x0 = RADIUS * (float) Math.sin(a0);
            float x1 = RADIUS * (float) Math.sin(a1) + 0.12f;
            float z0 = RADIUS * (float) (1 - Math.cos(a0));
            float z1 = RADIUS * (float) (1 - Math.cos(a1));
            // 只画两肩（中间凹口跳空）
            boolean left  = x1 <= -1.6f;
            boolean right = x0 >= 1.6f;
            if(!left && !right) continue;
            seg(vc, m, light, overlay, r, g, b, x0, y0, x1, y1, z0, z1);
        }
    }

    /** 下部格栅 */
    public static void drawGrille(VertexConsumer vc, Matrix4f m, int light, int overlay) {
        float z = -THICK - 0.05f, x = 3.6f, h = 0.45f;
        for (int i = 0; i < 3; i++) {
            float y = -5.2f + i * 1.1f;
            quad(vc, m, light, overlay, 20, 20, 26,
                    -x, y + h, z, x, y + h, z, x, y, z, -x, y, z);
        }
    }

    public static void quad(VertexConsumer vc, Matrix4f m, int light, int overlay,
                            float r, float g, float b,
                            float x1, float y1, float z1, float x2, float y2, float z2,
                            float x3, float y3, float z3, float x4, float y4, float z4) {
        int cr = (int) (r * 255), cg = (int) (g * 255), cb = (int) (b * 255);
        vc.addVertex(m, x1, y1, z1).setColor(cr, cg, cb, 255).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x2, y2, z2).setColor(cr, cg, cb, 255).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x3, y3, z3).setColor(cr, cg, cb, 255).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x4, y4, z4).setColor(cr, cg, cb, 255).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
    }
}
