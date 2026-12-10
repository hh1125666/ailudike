package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.GrapplingHookItem;
import com.example.combatplus.item.ModItems;
import com.example.combatplus.net.ClientHookState;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import com.example.combatplus.net.ShieldHookPayload;

/**
 * 主手盾 + 副手钩爪枪时，按 X 发射钩爪。
 * 发射期间盾保持侧移姿态，拉到位后回正。
 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public final class HookKeyHandler {

    public static final KeyMapping HOOK_KEY = new KeyMapping(
            "key.combatplus.hook",
            InputConstants.KEY_X,
            "key.categories.combatplus");

    private HookKeyHandler() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(HOOK_KEY);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        com.example.combatplus.net.ClientHookState.tick();
        if (!HOOK_KEY.consumeClick()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (main.getItem() != ModItems.TACTICAL_SHIELD.get()
                || off.getItem() != ModItems.GRAPPLING_HOOK.get()) {
            return;
        }
        // 冷却中不发射，也不进入侧盾姿态
        if (player.getCooldowns().isOnCooldown(off.getItem())) {
            return;
        }
        ClientHookState.active = true;
        ClientHookState.holdTicks = 40;
        PacketDistributor.sendToServer(new ShieldHookPayload());
    }
}
