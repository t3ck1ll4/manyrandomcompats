package dev.manyrandomcompats.compat.elytra_accessories;

import dev.manyrandomcompats.ManyRandomCompats;
import dev.manyrandomcompats.compat.AccessoryStatsDedupe;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import dev.manyrandomcompats.compat.headgear.HeadgearRules;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.attributes.AccessoryAttributeBuilder;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import io.wispforest.accessories.api.slot.SlotReference;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Accesorio para las elytras con atributos de armadura (Soul Elytra, elytras de Better End).
 * Copia al slot de capa los atributos que la elytra da en el slot de pecho (armadura, tenacidad,
 * resistencia al empuje...). Los demás atributos (los de mano, por ejemplo) no se tocan.
 */
public final class CapeElytraAccessory implements Accessory {
    private static final Set<String> MODDED_ELYTRAS = Set.of(
            "deeperdarker:soul_elytra", "betterend:elytra_armored", "betterend:elytra_crystalite");
    private static final ResourceLocation ADD_CAPE_ID =
            ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "add_cape");

    /** Cualquier elytra: las vanilla/derivadas (ElytraItem) y las 3 de este módulo (Better End no es ElytraItem). */
    public static boolean isElytra(ItemStack stack) {
        return stack.getItem() instanceof ElytraItem
                || MODDED_ELYTRAS.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    /**
     * Igual que Accessorify con la elytra normal: al equiparla se crea una copia del slot de capa para poder
     * llevar una capa aparte. Si Accessorify está instalado y su modo de slots no es "DEFAULT_SLOT", se respeta.
     */
    private static boolean shouldAddCapeCopy() {
        try {
            Class<?> accessorify = Class.forName("me.pajic.accessorify.Accessorify");
            Object config = accessorify.getField("CONFIG").get(null);
            Object slotMode = config.getClass().getField("slotMode").get(config);
            Object value = slotMode.getClass().getMethod("get").invoke(slotMode);
            return value instanceof Enum<?> e && e.name().equals("DEFAULT_SLOT");
        } catch (ClassNotFoundException e) {
            return true; // sin Accessorify: comportamiento por defecto
        } catch (Throwable t) {
            return true;
        }
    }

    private static Multimap<String, AttributeModifier> capeSlotModifier() {
        Multimap<String, AttributeModifier> map = HashMultimap.create();
        map.put("cape", new AttributeModifier(ADD_CAPE_ID, 1, AttributeModifier.Operation.ADD_VALUE));
        return map;
    }

    @Override
    public void onEquip(ItemStack stack, SlotReference reference) {
        if (shouldAddCapeCopy()) {
            reference.capability().addPersistentSlotModifiers(capeSlotModifier());
        }
    }

    @Override
    public void onUnequip(ItemStack stack, SlotReference reference) {
        if (shouldAddCapeCopy()) {
            reference.capability().removeSlotModifiers(capeSlotModifier());
        }
    }

    /** Solo una elytra a la vez en los accesorios (igual que Accessorify). */
    @Override
    public boolean canEquip(ItemStack stack, SlotReference reference) {
        return canEquipSingleElytra(stack, reference) && HeadgearRules.allows(stack, reference);
    }

    /** true si el ítem no es una elytra o si no hay ya otra elytra en otro slot de accesorios. */
    static boolean canEquipSingleElytra(ItemStack stack, SlotReference reference) {
        if (!isElytra(stack)) {
            return true;
        }
        for (SlotEntryReference other : reference.capability().getAllEquipped()) {
            if (!other.reference().equals(reference) && isElytra(other.stack())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void getDynamicModifiers(ItemStack stack, SlotReference reference, AccessoryAttributeBuilder builder) {
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        int index = 0;
        boolean hasArmor = false;
        Set<String> seen = new HashSet<>(); // evita stats repetidas (mismo atributo, cantidad y operación)
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            EquipmentSlotGroup group = entry.slot();
            if (group != EquipmentSlotGroup.CHEST && group != EquipmentSlotGroup.ARMOR && group != EquipmentSlotGroup.ANY) {
                continue;
            }
            if (!AccessoryStatsDedupe.firstTime(seen, entry.attribute(), entry.modifier().amount(), entry.modifier().operation())) {
                continue;
            }
            if (entry.attribute().equals(Attributes.ARMOR)) {
                hasArmor = true;
            }
            // Id propio y único por modificador, para no chocar con los del slot de pecho.
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "cape_elytra_" + index++);
            builder.addStackable(entry.attribute(), id, entry.modifier().amount(), entry.modifier().operation());
        }
        // Las elytras de Better End son ArmorItem: si los atributos no vienen como componente, se leen del material.
        if (!hasArmor && stack.getItem() instanceof ArmorItem armor) {
            builder.addStackable(Attributes.ARMOR, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "cape_elytra_material_armor"),
                    armor.getDefense(), AttributeModifier.Operation.ADD_VALUE);
            builder.addStackable(Attributes.ARMOR_TOUGHNESS, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "cape_elytra_material_toughness"),
                    armor.getToughness(), AttributeModifier.Operation.ADD_VALUE);
            double knockback = armor.getMaterial().value().knockbackResistance();
            if (knockback > 0) {
                builder.addStackable(Attributes.KNOCKBACK_RESISTANCE, ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "cape_elytra_material_knockback"),
                        knockback, AttributeModifier.Operation.ADD_VALUE);
            }
        }
    }
}
