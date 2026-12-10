package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ShieldData;
import com.example.combatplus.net.ClientShieldState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** 体力条 + 观察窗血量，只在架设状态显示 */
public class ShieldHud {

    /** 长按进度条（开盾/卸盾） */
    private static void renderHoldBar(GuiGraphics g) {
        if (com.example.combatplus.client.ShieldHoldState.progress <= 0) {
            return;
        }
        float ratio = com.example.combatplus.client.ShieldHoldState.ratio();
        int w = 120, h = 6;
        int cx = (g.guiWidth() - w) / 2;
        int cy = g.guiHeight() - 60;
        g.fill(cx - 1, cy - 1, cx + w + 1, cy + h + 1, 0xCC000000);
        int color = com.example.combatplus.client.ShieldHoldState.mode == 1 ? 0xFF55FF55 : 0xFFFFAA33;
        g.fill(cx, cy, cx + (int) (w * ratio), cy + h, color);
    }


    private static final int BAR_WIDTH = 120;
    private static final int BAR_HEIGHT = 6;

    public static void render(GuiGraphics graphics) {
        renderHoldBar(graphics);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !ClientShieldState.deployed) {
            return;
        }

        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();
        int x = screenW / 2 - BAR_WIDTH / 2;
        int y = screenH - 58;

        // ---- 体力条 ----
        float ratio = ClientShieldState.stamina / (float) ShieldData.MAX_STAMINA;
        int fill = (int) (BAR_WIDTH * Math.max(0f, Math.min(1f, ratio)));

        graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, 0x90000000);
        graphics.fill(x, y, x + fill, y + BAR_HEIGHT,
                ratio > 0.5f ? 0xFF3FA9F5 : ratio > 0.2f ? 0xFFFFC542 : 0xFFFF4D4D);

        String staminaText = "体力 " + ClientShieldState.stamina + "/" + ShieldData.MAX_STAMINA;
        graphics.drawString(mc.font, staminaText, x, y - 11, 0xFFFFFFFF, true);

        // ---- 观察窗血量 ----
        String winText = ClientShieldState.windowBroken
                ? "观察窗：已碎裂"
                : "观察窗 " + ClientShieldState.windowHp + "/" + ShieldData.WINDOW_MAX_HP;
        int color = ClientShieldState.windowBroken ? 0xFFFF4D4D : 0xFF9BE7FF;
        graphics.drawString(mc.font, winText, x + BAR_WIDTH - mc.font.width(winText), y - 11, color, true);
    }
}
