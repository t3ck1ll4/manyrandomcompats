package dev.manyrandomcompats.compat.mowziesmobs_accessories;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Aparte de MowzieMaskBridge para que esa clase no cargue la API de Accessories si Accessories no está. */
final class MowzieMaskLookup {
    private MowzieMaskLookup() {}

    static ItemStack find(LivingEntity entity, Predicate<ItemStack> wanted) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) {
            return ItemStack.EMPTY;
        }
        SlotEntryReference ref = capability.getFirstEquipped(wanted);
        return ref == null ? ItemStack.EMPTY : ref.stack();
    }
}
