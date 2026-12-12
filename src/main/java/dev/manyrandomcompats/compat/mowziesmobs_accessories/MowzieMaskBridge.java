package dev.manyrandomcompats.compat.mowziesmobs_accessories;

import java.util.function.Predicate;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * Lo que usan los mixins de Mowzie's Mobs (Mowzie*Mixin). Mowzie mira siempre "qué llevo en la cabeza"
 * (inventory.armor.get(3) o getItemBySlot(HEAD)); aquí, si en la cabeza no hay lo que busca pero sí en el slot Face
 * de Accessories, se le da eso. No toca la lista real de armadura: devuelve una copia con la máscara de Face en la
 * posición 3 (la misma instancia de ItemStack, así que el desgaste del Sol Visage se aplica al ítem real).
 * Cualquier fallo devuelve lo que habría devuelto el juego sin el mixin.
 */
public final class MowzieMaskBridge {
    private MowzieMaskBridge() {}

    private static final String NAMESPACE = "mowziesmobs";
    private static final String MASK_PREFIX = "umvuthana_mask_";
    private static final String SOL_VISAGE = "sol_visage";

    private static final class AccessoriesLoaded {
        static final boolean YES = ModList.get().isLoaded("accessories");
    }

    private static String pathOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key.getNamespace().equals(NAMESPACE) ? key.getPath() : "";
    }

    /** Cualquier máscara Umvuthana o el Sol Visage (lo que Mowzie llama UmvuthanaMask). */
    static boolean isUmvuthanaMask(ItemStack stack) {
        String path = pathOf(stack);
        return path.startsWith(MASK_PREFIX) || path.equals(SOL_VISAGE);
    }

    static boolean isSolVisage(ItemStack stack) {
        return pathOf(stack).equals(SOL_VISAGE);
    }

    /** Para las comprobaciones "¿lleva una máscara?" (los umvuthanas no atacan, comercian, logro de sigilo). */
    public static NonNullList<ItemStack> armorWithFaceMask(Inventory inventory) {
        return armorWith(inventory, MowzieMaskBridge::isUmvuthanaMask);
    }

    /** Para invocar umvuthanas con clic derecho: Mowzie exige el Sol Visage en la cabeza. */
    public static NonNullList<ItemStack> armorWithFaceSolVisage(Inventory inventory) {
        return armorWith(inventory, MowzieMaskBridge::isSolVisage);
    }

    /** Sustituye a player.getItemBySlot(slot) en la comprobación de comercio de los umvuthanas. */
    public static ItemStack headOrFaceMask(Player player, EquipmentSlot slot) {
        ItemStack original = player.getItemBySlot(slot);
        if (slot != EquipmentSlot.HEAD || isUmvuthanaMask(original)) {
            return original;
        }
        ItemStack face = find(player, MowzieMaskBridge::isUmvuthanaMask);
        return face.isEmpty() ? original : face;
    }

    private static NonNullList<ItemStack> armorWith(Inventory inventory, Predicate<ItemStack> wanted) {
        NonNullList<ItemStack> armor = inventory.armor;
        try {
            if (armor.size() < 4 || wanted.test(armor.get(3))) {
                return armor;
            }
            ItemStack face = find(inventory.player, wanted);
            if (face.isEmpty()) {
                return armor;
            }
            NonNullList<ItemStack> copy = NonNullList.withSize(armor.size(), ItemStack.EMPTY);
            for (int i = 0; i < armor.size(); i++) {
                copy.set(i, armor.get(i));
            }
            copy.set(3, face);
            return copy;
        } catch (Throwable t) {
            return armor;
        }
    }

    private static ItemStack find(Player player, Predicate<ItemStack> wanted) {
        try {
            return AccessoriesLoaded.YES ? MowzieMaskLookup.find(player, wanted) : ItemStack.EMPTY;
        } catch (Throwable t) {
            return ItemStack.EMPTY;
        }
    }
}
