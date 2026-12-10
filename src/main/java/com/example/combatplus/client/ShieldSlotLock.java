package com.example.combatplus.client;

import com.example.combatplus.CombatPlus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;

/** 动画已移除，不再锁定快捷栏 */
@EventBusSubscriber(modid = CombatPlus.MODID, value = Dist.CLIENT)
public final class ShieldSlotLock {

    private ShieldSlotLock() {}
}
