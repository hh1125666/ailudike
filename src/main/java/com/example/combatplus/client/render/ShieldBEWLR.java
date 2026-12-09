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

        ShieldMesh.drawBody(vc, m, light, overlay, 0.16f, 0.26f, 0.55f);
        ShieldMesh.drawShoulders(vc, m, light, overlay, 0.20f, 0.32f, 0.62f);
        ShieldMesh.drawWindow(vc, m, light, overlay);
        ShieldMesh.drawGrille(vc, m, light, overlay);

        pose.popPose();
    }

}
