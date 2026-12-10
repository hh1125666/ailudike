package com.example.combatplus.item;

import com.example.combatplus.CombatPlus;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(CombatPlus.MODID);

    public static final DeferredItem<Item> REPAIR_KIT = REGISTER.registerItem(
            "repair_kit",
            RepairKitItem::new,
            new Item.Properties().stacksTo(16));

    public static final DeferredItem<Item> GRAPPLING_HOOK = REGISTER.registerItem(
            "grappling_hook",
            GrapplingHookItem::new,
            new Item.Properties().stacksTo(1).durability(400));

    public static final DeferredItem<Item> TACTICAL_SHIELD = REGISTER.registerItem(
            "tactical_shield",
            RiotShieldItem::new,
            new Item.Properties().stacksTo(1).durability(ShieldData.WINDOW_MAX_HP));
}
