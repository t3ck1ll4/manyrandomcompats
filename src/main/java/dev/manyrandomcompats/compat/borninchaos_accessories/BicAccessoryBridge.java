package dev.manyrandomcompats.compat.borninchaos_accessories;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lo que usan los mixins de Born In Chaos. Devuelve el sombrero/tótem de los accesorios cuando el
 * procedimiento de Born In Chaos pregunta por la cabeza/mano secundaria y ahí no está lo que busca.
 * Cualquier fallo devuelve lo que habría devuelto el juego sin el mixin.
 */
public final class BicAccessoryBridge {
    private BicAccessoryBridge() {}

    private static final String DEATH_TOTEM = "born_in_chaos_v1:death_totem";
    private static final Logger LOGGER = LoggerFactory.getLogger("ManyRandomCompats/BicBridge");
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    /** Diagnóstico: una línea por (procedimiento que llama, ítem, resultado). Busca "ManyRandomCompats/BicBridge" en el log. */
    private static void log(String what, String wanted, ItemStack original, ItemStack found) {
        String caller = StackWalker.getInstance().walk(frames -> frames
                .map(StackWalker.StackFrame::getClassName)
                .filter(name -> !name.equals(BicAccessoryBridge.class.getName()))
                .findFirst().orElse("?"));
        String key = what + "|" + caller + "|" + wanted + "|" + !found.isEmpty();
        if (LOGGED.add(key)) {
            LOGGER.info("{} llamado por {} (busca {}): original={}, accesorio={}", what,
                    caller.substring(caller.lastIndexOf('.') + 1), wanted,
                    BuiltInRegistries.ITEM.getKey(original.getItem()), found.isEmpty() ? "NO encontrado" : "ENCONTRADO");
        }
    }

    /** Sustituye a entity.getItemBySlot(slot) dentro de un procedimiento que espera el sombrero {@code hatId}. */
    public static ItemStack headOrHat(LivingEntity entity, EquipmentSlot slot, String hatId) {
        ItemStack original = entity.getItemBySlot(slot);
        if (slot != EquipmentSlot.HEAD || isItem(original, hatId)) {
            return original;
        }
        ItemStack fromAccessories = find(entity, hatId);
        log("headOrHat", hatId, original, fromAccessories);
        return fromAccessories.isEmpty() ? original : fromAccessories;
    }

    /** Sustituye a entity.getOffhandItem() dentro del procedimiento del Death Totem. */
    public static ItemStack offhandOrTotem(LivingEntity entity) {
        ItemStack original = entity.getOffhandItem();
        if (isItem(original, DEATH_TOTEM)) {
            return original;
        }
        ItemStack fromAccessories = find(entity, DEATH_TOTEM);
        log("offhandOrTotem", DEATH_TOTEM, original, fromAccessories);
        return fromAccessories.isEmpty() ? original : fromAccessories;
    }

    static boolean isItem(ItemStack stack, String id) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(id);
    }

    private static ItemStack find(LivingEntity entity, String id) {
        SlotEntryReference ref = findEntry(entity, id);
        return ref == null ? ItemStack.EMPTY : ref.stack();
    }

    /** La entrada de Accessories (slot + stack) donde está el ítem {@code id}, o null si no está equipado. */
    static SlotEntryReference findEntry(LivingEntity entity, String id) {
        try {
            AccessoriesCapability capability = AccessoriesCapability.get(entity);
            if (capability == null) {
                return null;
            }
            return capability.getFirstEquipped((Predicate<ItemStack>) stack -> isItem(stack, id));
        } catch (Throwable t) {
            if (LOGGED.add("error|" + t)) {
                LOGGER.warn("Error buscando {} en los accesorios: {}", id, t.toString());
            }
            return null;
        }
    }
}
