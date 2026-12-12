package dev.manyrandomcompats.compat.quark_accessories;

import dev.manyrandomcompats.ManyRandomCompats;
import dev.manyrandomcompats.compat.AccessoryStatsDedupe;
import dev.manyrandomcompats.compat.headgear.HeadgearRules;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.attributes.AccessoryAttributeBuilder;
import io.wispforest.accessories.api.slot.SlotReference;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Accesorio del Forgotten Hat de Quark en el slot Hat. El sombrero es un casco: sus atributos (armadura +1, suerte +1,
 * alcance de entidades +2 y de bloques +2) solo valen en la cabeza, así que aquí se copian tal cual al slot Hat.
 */
final class ForgottenHatAccessory implements Accessory {

    @Override
    public boolean canEquip(ItemStack stack, SlotReference reference) {
        return HeadgearRules.allows(stack, reference);
    }

    @Override
    public void getDynamicModifiers(ItemStack stack, SlotReference reference, AccessoryAttributeBuilder builder) {
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        int index = 0;
        Set<String> seen = new HashSet<>();
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            EquipmentSlotGroup group = entry.slot();
            if (group != EquipmentSlotGroup.HEAD && group != EquipmentSlotGroup.ARMOR && group != EquipmentSlotGroup.ANY) {
                continue;
            }
            if (!AccessoryStatsDedupe.firstTime(seen, entry.attribute(), entry.modifier().amount(), entry.modifier().operation())) {
                continue;
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "forgotten_hat_" + index++);
            builder.addStackable(entry.attribute(), id, entry.modifier().amount(), entry.modifier().operation());
        }
    }
}
