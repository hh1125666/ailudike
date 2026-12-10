package com.example.combatplus.effect;

import com.example.combatplus.CombatPlus;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {

    public static final DeferredRegister<MobEffect> REGISTER =
            DeferredRegister.create(Registries.MOB_EFFECT, CombatPlus.MODID);

    /** 防爆套装：标记用，具体防护逻辑在事件里 */
    public static final DeferredHolder<MobEffect, MobEffect> BLAST_SUIT =
            REGISTER.register("blast_suit",
                    () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x2B4C7E) {});

    /** 僵直：盾击命中，无法移动/跳跃/攻击/使用物品 */
    public static final DeferredHolder<MobEffect, MobEffect> STUN =
            REGISTER.register("stun", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x404850) {
                {
                    addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "stun_slow"),
                            -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                    addAttributeModifier(Attributes.JUMP_STRENGTH,
                            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "stun_jump"),
                            -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                }
            });

    /** 被钩爪命中：拉拽期间完全僵直 */
    public static final DeferredHolder<MobEffect, MobEffect> HOOKED =
            REGISTER.register("hooked", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xAA2222) {
                {
                    addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "hooked_slow"),
                            -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                    addAttributeModifier(Attributes.JUMP_STRENGTH,
                            ResourceLocation.fromNamespaceAndPath(CombatPlus.MODID, "hooked_jump"),
                            -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                }
            });
}
