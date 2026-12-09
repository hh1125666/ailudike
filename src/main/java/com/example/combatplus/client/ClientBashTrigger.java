package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import com.example.combatplus.item.ModItems;
import com.example.combatplus.net.ShieldBashPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 客户端左键点空气时，把盾击请求发给服务端 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public class ClientBashTrigger {

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        Player player = event.getEntity();
        if (player.getMainHandItem().getItem() == ModItems.TACTICAL_SHIELD.get()) {
            com.example.combatplus.net.ClientShieldState.punchAnim = 1f;
            PacketDistributor.sendToServer(new ShieldBashPayload());
        }
    }
}
