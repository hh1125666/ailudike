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


    private static final int BAR_WIDTH = 120;
    private static final int BAR_HEIGHT = 6;

    /** 被钩爪命中：屏幕上方红字 */
    private static void renderHookedWarning(GuiGraphics graphics, Minecraft mc) {
        if (mc.player == null || !mc.player.hasEffect(
                com.example.combatplus.effect.ModEffects.HOOKED)) {
            return;
        }
        var font = mc.font;
        var text = net.minecraft.network.chat.Component.translatable("msg.combatplus.hooked");
        int w = font.width(text);
        int x = (graphics.guiWidth() - w) / 2;
        int y = graphics.guiHeight() / 4;
        graphics.drawString(font, text, x, y, 0xFF2222, true);
    }

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        renderHookedWarning(graphics, mc);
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
