package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import com.example.combatplus.client.render.ShieldBEWLR;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.renderer.item.ItemProperties;
import com.example.combatplus.item.ModItems;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = CombatPlus.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientInit {

    private static ShieldBEWLR shieldRenderer;

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        System.out.println("[CombatPlus][DIAG] registerClientExtensions fired");
        if (shieldRenderer == null) {
            shieldRenderer = new ShieldBEWLR();
        }
        final ShieldBEWLR renderer = shieldRenderer;
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                System.out.println("[CombatPlus][DIAG] getCustomRenderer called");
                return renderer;
            }
        }, ModItems.TACTICAL_SHIELD.get());
    }

    @SubscribeEvent
    public static void registerItemProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ModItems.TACTICAL_SHIELD.get(),
                ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "folded"),
                (stack, level, entity, seed) -> {
                    var cd = stack.get(DataComponents.CUSTOM_DATA);
                    return (cd != null && cd.copyTag().getBoolean("folded")) ? 1.0F : 0.0F;
                }));
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(
                VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "shield_hud"),
                (guiGraphics, deltaTracker) -> ShieldHud.render(guiGraphics)
        );
    }
}
