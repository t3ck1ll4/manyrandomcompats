package dev.manyrandomcompats.compat.borninchaos_accessories;

import dev.manyrandomcompats.ManyRandomCompats;
import dev.manyrandomcompats.compat.AccessoryStatsDedupe;
import dev.manyrandomcompats.compat.headgear.HeadgearRules;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.attributes.AccessoryAttributeBuilder;
import io.wispforest.accessories.api.slot.SlotReference;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;

/**
 * Accesorio de los sombreros de Born In Chaos. Cada tick llama al procedimiento "cada tick para el casco"
 * del propio sombrero (el mismo que Born In Chaos llama cuando va en la cabeza). Esos procedimientos
 * comprueban el slot de cabeza, y los mixins (Bic*Mixin) hacen que también vean el sombrero del slot Hat.
 * Todo por reflexión: si Born In Chaos cambia, no pasa nada.
 */
final class BicHatAccessory implements Accessory {
    private static final String PROCEDURES = "net.mcreator.borninchaosv.procedures.";
    private static final Map<String, Method> METHODS = new HashMap<>();
    // 0 = execute(Entity); 1 = execute(world, x, y, z, Entity); 2 = execute(world, x, y, z, Entity, ItemStack)
    private static final Map<String, Integer> SIGNATURE = new HashMap<>();

    /**
     * Los sombreros son cascos: sus atributos (armadura, dureza, resistencia al empuje...) solo valen en el slot
     * de cabeza. Aquí se copian al slot Hat con ids propios y únicos.
     */
    @Override
    public boolean canEquip(ItemStack stack, SlotReference reference) {
        return HeadgearRules.allows(stack, reference);
    }

    @Override
    public void getDynamicModifiers(ItemStack stack, SlotReference reference, AccessoryAttributeBuilder builder) {
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        int index = 0;
        boolean hasArmor = false;
        Set<String> seen = new HashSet<>(); // evita stats repetidas (mismo atributo, cantidad y operación)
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
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "hat_" + index++);
            builder.addStackable(entry.attribute(), id, entry.modifier().amount(), entry.modifier().operation());
        }
        // Los cascos hechos con MCreator pueden no traer los atributos como componente: se leen del material de armadura.
        if (!hasArmor && stack.getItem() instanceof ArmorItem armor) {
            builder.addStackable(Attributes.ARMOR, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "hat_material_armor"),
                    armor.getDefense(), AttributeModifier.Operation.ADD_VALUE);
            builder.addStackable(Attributes.ARMOR_TOUGHNESS, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "hat_material_toughness"),
                    armor.getToughness(), AttributeModifier.Operation.ADD_VALUE);
            double knockback = armor.getMaterial().value().knockbackResistance();
            if (knockback > 0) {
                builder.addStackable(Attributes.KNOCKBACK_RESISTANCE, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "hat_material_knockback"),
                        knockback, AttributeModifier.Operation.ADD_VALUE);
            }
        }
    }

    @Override
    public void tick(ItemStack stack, SlotReference reference) {
        LivingEntity entity = reference.entity();
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String procedure = switch (id) {
            case "born_in_chaos_v1:lord_pumpkinheads_hat_helmet" -> "LordPumpkinheadsHatKazhdyiTikDliaShliemaProcedure";
            case "born_in_chaos_v1:killer_rabbit_ears_helmet" -> "KillerRabbitEarsKazhdyiTikDliaShliemaProcedure";
            case "born_in_chaos_v1:missionary_hat_helmet" -> "MissionaryHatKazhdyiTikDliaShliemaProcedure";
            case "born_in_chaos_v1:damned_demomans_hat_helmet" -> "DamnedDemomansHatKazhdyiTikDliaShliemaProcedure";
            default -> null; // el sombrero espiritual no tiene efecto por tick
        };
        if (procedure == null) {
            return;
        }
        try {
            Method method = METHODS.get(procedure);
            if (method == null && !METHODS.containsKey(procedure)) {
                method = lookup(procedure);
                METHODS.put(procedure, method);
            }
            if (method == null) {
                return;
            }
            switch (SIGNATURE.get(procedure)) {
                case 2 -> method.invoke(null, (LevelAccessor) entity.level(), entity.getX(), entity.getY(), entity.getZ(), (Entity) entity, stack);
                case 1 -> method.invoke(null, (LevelAccessor) entity.level(), entity.getX(), entity.getY(), entity.getZ(), (Entity) entity);
                default -> method.invoke(null, (Entity) entity);
            }
        } catch (Throwable ignored) {
            // un fallo de un efecto de Born In Chaos nunca debe romper el tick del jugador
        }
    }

    private static Method lookup(String procedure) {
        try {
            Class<?> clazz = Class.forName(PROCEDURES + procedure);
            try {
                Method method = clazz.getMethod("execute", LevelAccessor.class, double.class, double.class, double.class, Entity.class, ItemStack.class);
                SIGNATURE.put(procedure, 2);
                return method;
            } catch (NoSuchMethodException e) {
                // probar la siguiente firma
            }
            try {
                Method method = clazz.getMethod("execute", LevelAccessor.class, double.class, double.class, double.class, Entity.class);
                SIGNATURE.put(procedure, 1);
                return method;
            } catch (NoSuchMethodException e) {
                Method method = clazz.getMethod("execute", Entity.class);
                SIGNATURE.put(procedure, 0);
                return method;
            }
        } catch (Throwable t) {
            return null;
        }
    }
}
