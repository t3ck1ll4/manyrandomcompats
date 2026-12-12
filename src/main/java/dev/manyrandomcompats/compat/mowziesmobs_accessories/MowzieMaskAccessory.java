package dev.manyrandomcompats.compat.mowziesmobs_accessories;

import dev.manyrandomcompats.ManyRandomCompats;
import dev.manyrandomcompats.compat.AccessoryStatsDedupe;
import dev.manyrandomcompats.compat.headgear.HeadgearRules;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.attributes.AccessoryAttributeBuilder;
import io.wispforest.accessories.api.slot.SlotReference;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Accesorio de las máscaras de Mowzie's Mobs en el slot Face.
 * - Atributos: las máscaras son cascos, así que su armadura solo vale en la cabeza; aquí se copian al slot Face.
 * - Efecto: Mowzie lo da en cada tick a quien lleva la máscara en la cabeza (50 ticks, ambiental, sin partículas);
 *   aquí se hace igual desde el tick del accesorio. El efecto sale del propio ítem (getPotion), por reflexión.
 *   El Sol Visage no tiene efecto.
 */
final class MowzieMaskAccessory implements Accessory {
    private static final Map<Class<?>, Optional<Method>> POTION_GETTERS = new ConcurrentHashMap<>();

    @Override
    public boolean canEquip(ItemStack stack, SlotReference reference) {
        return HeadgearRules.allows(stack, reference);
    }

    @Override
    public void getDynamicModifiers(ItemStack stack, SlotReference reference, AccessoryAttributeBuilder builder) {
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        int index = 0;
        boolean hasArmor = false;
        Set<String> seen = new HashSet<>();
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            EquipmentSlotGroup group = entry.slot();
            if (group != EquipmentSlotGroup.HEAD && group != EquipmentSlotGroup.ARMOR && group != EquipmentSlotGroup.ANY) {
                continue;
            }
            if (!AccessoryStatsDedupe.firstTime(seen, entry.attribute(), entry.modifier().amount(), entry.modifier().operation())) {
                continue;
            }
            if (entry.attribute().equals(Attributes.ARMOR)) {
                hasArmor = true;
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "mowzie_mask_" + index++);
            builder.addStackable(entry.attribute(), id, entry.modifier().amount(), entry.modifier().operation());
        }
        // Si los atributos no vienen como componente, se leen del material de armadura.
        if (!hasArmor && stack.getItem() instanceof ArmorItem armor) {
            double defense = armor.getDefense();
            if (defense != 0) {
                builder.addStackable(Attributes.ARMOR, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "mowzie_mask_material_armor"),
                        defense, AttributeModifier.Operation.ADD_VALUE);
            }
            float toughness = armor.getToughness();
            if (toughness != 0) {
                builder.addStackable(Attributes.ARMOR_TOUGHNESS, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "mowzie_mask_material_toughness"),
                        toughness, AttributeModifier.Operation.ADD_VALUE);
            }
            double knockback = armor.getMaterial().value().knockbackResistance();
            if (knockback > 0) {
                builder.addStackable(Attributes.KNOCKBACK_RESISTANCE, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "mowzie_mask_material_knockback"),
                        knockback, AttributeModifier.Operation.ADD_VALUE);
            }
        }
    }

    @Override
    public void tick(ItemStack stack, SlotReference reference) {
        LivingEntity entity = reference.entity();
        if (entity.level().isClientSide()) {
            return;
        }
        try {
            Holder<MobEffect> potion = potionOf(stack);
            if (potion == null) {
                return;
            }
            // Igual que EffectHandler.addOrCombineEffect de Mowzie's Mobs.
            MobEffectInstance fresh = new MobEffectInstance(potion, 50, 0, true, false);
            MobEffectInstance existing = entity.getEffect(potion);
            if (existing != null) {
                existing.update(fresh);
            } else {
                entity.addEffect(fresh);
            }
        } catch (Throwable ignored) {
            // un fallo del efecto nunca debe romper el tick del jugador
        }
    }

    @SuppressWarnings("unchecked")
    private static Holder<MobEffect> potionOf(ItemStack stack) throws ReflectiveOperationException {
        Class<?> clazz = stack.getItem().getClass();
        Optional<Method> getter = POTION_GETTERS.computeIfAbsent(clazz, c -> {
            try {
                return Optional.of(c.getMethod("getPotion"));
            } catch (Throwable t) {
                return Optional.empty(); // Sol Visage: sin efecto
            }
        });
        if (getter.isEmpty()) {
            return null;
        }
        return (Holder<MobEffect>) getter.get().invoke(stack.getItem());
    }
}
