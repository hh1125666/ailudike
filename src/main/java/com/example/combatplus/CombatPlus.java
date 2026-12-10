package com.example.combatplus;

import com.example.combatplus.effect.ModEffects;
import com.example.combatplus.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Combat Plus —— 战术防爆盾（深蓝盾构）
 *
 * 结构：
 *   item/       盾牌物品与状态机
 *   effect/     防爆套装 / 疲劳
 *   event/      交互、伤害、tick
 *   net/        客户端同步
 *   client/     HUD 与第一人称渲染
 */
@Mod(CombatPlus.MODID)
public class CombatPlus {

    public static final String MODID = "combatplus";

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MODID))
                    .icon(() -> new ItemStack(ModItems.TACTICAL_SHIELD.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.TACTICAL_SHIELD.get());
                        output.accept(ModItems.REPAIR_KIT.get());
                        output.accept(ModItems.GRAPPLING_HOOK.get());
                    })
                    .build());

    public CombatPlus(IEventBus modBus) {
        ModItems.REGISTER.register(modBus);
        ModEffects.REGISTER.register(modBus);
        TABS.register(modBus);
    }
}
