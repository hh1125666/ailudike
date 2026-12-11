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
    public static final float THICK = 0.42f;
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
        drawBodyWithHole(vc, m, light, overlay, r, g, b, 5.4f, 6.6f, 2.5f, HALF_ANGLE);
    }

    /** 可指定窗口尺寸 */
    public static void drawBodyWithHole(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                        float r, float g, float b,
                                        float holeW, float holeTop, float holeBottom) {
        drawBodyWithHole(vc, m, light, overlay, r, g, b, holeW, holeTop, holeBottom, HALF_ANGLE);
    }

    /** 带张开角度：控制折叠 ↔ 展开 */
    public static void drawBodyWithHole(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                        float r, float g, float b,
                                        float holeW, float holeTop, float holeBottom,
                                        float halfAngleDeg) {
        for (int i = 0; i < SEGS; i++) {
            float t0 = (float) i / SEGS * 2 - 1;
            float t1 = (float) (i + 1) / SEGS * 2 - 1;
            float a0 = (float) Math.toRadians(halfAngleDeg * t0);
            float a1 = (float) Math.toRadians(halfAngleDeg * t1);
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

    /** 玻璃 + 裂纹：血量越低裂纹越多，碎了只留角落碎片 */
    public static void drawGlass(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                 float w, float y1, float y2, float hpRatio) {
        float z = -THICK - 0.03f;
        float x0 = -w, x1 = w;
        int alpha = (int) (12 + 18 * Math.max(0f, hpRatio));   // 几乎全透，不挡视线

        // 玻璃本体（半透明，带一点冷色）
        glassQuad(vc, m, light, overlay, 160, 220, 255, alpha,
                x0, y2, z, x1, y2, z, x1, y1, z, x0, y1, z);

        // 窗框：四条亮边，让玻璃边界清晰
        float t = 0.14f;
        glassQuad(vc, m, light, overlay, 210, 240, 255, 235, x0, y2, z - 0.01f, x1, y2, z - 0.01f, x1, y2 - t, z - 0.01f, x0, y2 - t, z - 0.01f);
        glassQuad(vc, m, light, overlay, 210, 240, 255, 235, x0, y1 + t, z - 0.01f, x1, y1 + t, z - 0.01f, x1, y1, z - 0.01f, x0, y1, z - 0.01f);
        glassQuad(vc, m, light, overlay, 190, 225, 255, 200, x0, y2, z - 0.01f, x0 + t, y2, z - 0.01f, x0 + t, y1, z - 0.01f, x0, y1, z - 0.01f);
        glassQuad(vc, m, light, overlay, 190, 225, 255, 200, x1 - t, y2, z - 0.01f, x1, y2, z - 0.01f, x1, y1, z - 0.01f, x1 - t, y1, z - 0.01f);

        // 斜向反光纹
        glassQuad(vc, m, light, overlay, 235, 250, 255, 45,
                x0 + (x1 - x0) * 0.18f, y2, z - 0.005f,
                x0 + (x1 - x0) * 0.30f, y2, z - 0.005f,
                x0 + (x1 - x0) * 0.52f, y1, z - 0.005f,
                x0 + (x1 - x0) * 0.40f, y1, z - 0.005f);

        // 裂纹：血量越低越多，固定位置
        float dmg = 1f - Math.max(0f, Math.min(1f, hpRatio));
        if (dmg > 0.05f) {
            crack(vc, m, light, overlay, 255, 255, 255, 150,
                    -w * 0.55f, y2, w * 0.05f, y1 + (y2 - y1) * 0.35f, z);
        }
        if (dmg > 0.30f) {
            crack(vc, m, light, overlay, 255, 255, 255, 150,
                    w * 0.6f, y2, w * 0.1f, y1 + (y2 - y1) * 0.2f, z);
            crack(vc, m, light, overlay, 230, 240, 255, 130,
                    x0, (y1 + y2) * 0.5f, x1, (y1 + y2) * 0.42f, z);
        }
        if (dmg > 0.55f) {
            crack(vc, m, light, overlay, 255, 255, 255, 160,
                    x0, y2 * 0.9f, w * 0.35f, y1, z);
            crack(vc, m, light, overlay, 255, 255, 255, 160,
                    x1, y2 * 0.8f, -w * 0.2f, y1, z);
        }
        // 完全碎裂：只剩角落碎片
        if (hpRatio <= 0.01f) {
            shard(vc, m, light, overlay, x0, y2, 0.9f, 0.9f, z);
            shard(vc, m, light, overlay, x1 - 0.9f, y2, 0.9f, 0.9f, z);
            shard(vc, m, light, overlay, x0, y1, 0.7f, 0.7f, z);
            shard(vc, m, light, overlay, x1 - 0.7f, y1, 0.7f, 0.7f, z);
        }
    }

    private static void glassQuad(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                  int r, int g, int b, int a,
                                  float x1, float y1, float z1, float x2, float y2, float z2,
                                  float x3, float y3, float z3, float x4, float y4, float z4) {
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        vc.addVertex(m, x4, y4, z4).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
    }

    /** 一条裂纹：细长四边形 */
    private static void crack(VertexConsumer vc, Matrix4f m, int light, int overlay,
                              int r, int g, int b, int a,
                              float ax, float ay, float bx, float by, float z) {
        float w = 0.10f;
        glassQuad(vc, m, light, overlay, r, g, b, a,
                ax - w, ay, z, ax + w, ay, z, bx + w, by, z, bx - w, by, z);
    }

    /** 角落碎片 */
    private static void shard(VertexConsumer vc, Matrix4f m, int light, int overlay,
                              float x, float y, float w, float h, float z) {
        glassQuad(vc, m, light, overlay, 190, 230, 255, 140,
                x, y, z, x + w, y, z, x + w, y - h, z, x, y - h, z);
    }

    /** 观察窗（深色玻璃） */
    public static void drawWindow(VertexConsumer vc, Matrix4f m, int light, int overlay) {
        float w = 4.8f, y1 = -1.4f, y2 = 5.0f, z = -THICK - 0.05f;
        quad(vc, m, light, overlay, 30, 60, 90,
                -w, y2, z, w, y2, z, w, y1, z, -w, y1, z);
    }

    /** 细节：中央脊线 + 两侧边缘高光 + 铆钉，增强立体感 */
    public static void drawDetails(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                   float r, float g, float b) {
        // 中央竖向脊线（略凸出）
        // 脊线只在观察窗下方（窗口占 3.0~6.6），避免挡住视线
        for (int i = 0; i < 2; i++) {
            float y0 = -6.0f + i * 3.4f;
            float y1 = y0 + 3.0f;
            quad(vc, m, light, overlay, r * 1.5f, g * 1.5f, b * 1.5f,
                    -0.28f, y1, -THICK - 0.22f, 0.28f, y1, -THICK - 0.22f,
                    0.28f, y0, -THICK - 0.22f, -0.28f, y0, -THICK - 0.22f);
            quad(vc, m, light, overlay, r * 0.8f, g * 0.8f, b * 0.8f,
                    -0.28f, y1, -THICK - 0.22f, -0.28f, y1, -THICK,
                    -0.28f, y0, -THICK, -0.28f, y0, -THICK - 0.22f);
            quad(vc, m, light, overlay, r * 0.8f, g * 0.8f, b * 0.8f,
                    0.28f, y1, -THICK - 0.22f, 0.28f, y1, -THICK,
                    0.28f, y0, -THICK, 0.28f, y0, -THICK - 0.22f);
        }

        // 左右边缘高光条
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            float ang = (float) Math.toRadians(HALF_ANGLE * 0.92f * sgn);
            float x = RADIUS * (float) Math.sin(ang);
            float z = RADIUS * (float) (1 - Math.cos(ang)) - THICK - 0.03f;
            quad(vc, m, light, overlay, r * 1.35f, g * 1.35f, b * 1.35f,
                    x - 0.22f, TOP - 0.3f, z, x + 0.22f, TOP - 0.3f, z,
                    x + 0.22f, BOTTOM + 0.3f, z, x - 0.22f, BOTTOM + 0.3f, z);
        }

        // 四角铆钉
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = 0; sy < 2; sy++) {
                float yy = sy == 0 ? TOP - 0.9f : BOTTOM + 0.9f;
                float ang = (float) Math.toRadians(HALF_ANGLE * 0.55f * sx);
                float x = RADIUS * (float) Math.sin(ang);
                float z = RADIUS * (float) (1 - Math.cos(ang)) - THICK - 0.10f;
                quad(vc, m, light, overlay, r * 1.7f, g * 1.7f, b * 1.7f,
                        x - 0.30f, yy + 0.30f, z, x + 0.30f, yy + 0.30f, z,
                        x + 0.30f, yy - 0.30f, z, x - 0.30f, yy - 0.30f, z);
            }
        }
    }

    /** 顶部两肩：同样带弧度和厚度 */
    public static void drawShoulders(VertexConsumer vc, Matrix4f m, int light, int overlay,
                                     float r, float g, float b) {
        float y0 = 3.0f, y1 = 6.6f;   // 与观察窗同高，分列左右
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
            boolean left  = x1 <= -1.6f && x0 >= -4.4f;
            boolean right = x0 >= 1.6f && x1 <= 4.4f;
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
