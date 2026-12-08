package com.example.combatplus.effect;

import com.example.combatplus.CombatPlus;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {

    public static final DeferredRegister<MobEffect> REGISTER =
            DeferredRegister.create(Registries.MOB_EFFECT, CombatPlus.MODID);

    /** 防爆套装：标记用，具体防护逻辑在事件里 */
    public static final DeferredHolder<MobEffect, MobEffect> BLAST_SUIT =
            REGISTER.register("blast_suit", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x2B4C7E) {
            });

    /** 疲劳：移速 -90% */
    public static final DeferredHolder<MobEffect, MobEffect> FATIGUE =
            REGISTER.register("fatigue", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x444444) {
                {
                    addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "fatigue_slow"),
                            -0.9D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                }
            });
}
