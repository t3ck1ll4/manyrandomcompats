package dev.manyrandomcompats.compat.headgear;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Para los mixins: no importa la API de Accessories, así que es seguro cargarla aunque Accessories no esté instalado. */
public final class HeadgearBridge {
    private HeadgearBridge() {}

    private static final class AccessoriesLoaded {
        static final boolean YES = ModList.get().isLoaded("accessories");
    }

    public static boolean canPlaceInVanillaSlot(Player player, EquipmentSlot slot, ItemStack stack) {
        try {
            return !AccessoriesLoaded.YES || HeadgearRules.canPlaceInVanillaSlot(player, slot, stack);
        } catch (Throwable t) {
            return true;
        }
    }
}
