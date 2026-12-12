package dev.manyrandomcompats.compat.headgear;

import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotReference;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Un solo sombrero/máscara/elytra a la vez: evita llevar el mismo tipo de prenda en el slot vanilla (cabeza / pecho)
 * y en un slot de Accessories (hat / face / cape). Los cascos y petos normales NO se tocan: solo cuentan los ítems
 * que estén en los tags de este mod, así que otro mod puede añadir los suyos con un datapack:
 *
 *   manyrandomcompats:hat_items          -> slot Accessories "hat"  (compite con la cabeza)
 *   manyrandomcompats:face_items         -> slot Accessories "face" (compite con la cabeza)
 *   manyrandomcompats:cape_items         -> slot Accessories "cape" (compite con el pecho)
 *   manyrandomcompats:face_locking_items -> con uno de estos puesto (Sol Visage) no se puede cambiar de máscara;
 *                                           el clic derecho con otra máscara la deja actuar (invocar) en vez de equiparla
 *
 * Reglas:
 *  1. Clic derecho con uno de estos ítems: se equipa SIEMPRE en su slot de Accessories, nunca en el vanilla, y si había
 *     uno en el slot vanilla se desequipa (vuelve al inventario).
 *  2. No se puede poner uno en el slot vanilla si ya hay uno en Accessories (menú de inventario; y si se cuela por otra
 *     vía, se devuelve al inventario al tick siguiente).
 *  3. No se puede poner uno en Accessories si hay uno en el slot vanilla (salvo con el clic derecho, que lo desequipa).
 *     Lo comprueban los Accessory de este mod en su canEquip mediante {@link #allows}.
 *  4. Con un ítem "locking" puesto no se puede cambiar de máscara (ni en el menú ni con clic derecho).
 *
 * No usa clases de Fabric API (no están en el classpath de compilación).
 */
public final class HeadgearRules {
    private HeadgearRules() {}

    private static final Logger LOGGER = LoggerFactory.getLogger("ManyRandomCompats/Headgear");
    private static long lastBlockLog = 0;

    private static final TagKey<Item> HAT = tag("hat_items");
    private static final TagKey<Item> FACE = tag("face_items");
    private static final TagKey<Item> CAPE = tag("cape_items");
    private static final TagKey<Item> FACE_LOCK = tag("face_locking_items");

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("manyrandomcompats", path));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, HeadgearRules::onRightClick);
        NeoForge.EVENT_BUS.addListener(HeadgearRules::onEquipmentChange);
        NeoForge.EVENT_BUS.addListener(HeadgearRules::onServerStarted);
        LOGGER.info("Reglas de exclusividad sombrero/máscara/elytra registradas (v6)");
    }

    /** Diagnóstico: cuántos ítems tiene cada tag al arrancar el mundo (si salen 0, los tags no se cargaron). */
    private static void onServerStarted(ServerStartedEvent event) {
        for (TagKey<Item> tag : List.of(HAT, FACE, CAPE, FACE_LOCK)) {
            int size = BuiltInRegistries.ITEM.getTag(tag).map(HolderSet::size).orElse(0);
            LOGGER.info("Tag {}: {} ítems", tag.location(), size);
        }
    }

    // ---------- consultas ----------

    /** Slot vanilla con el que compite este ítem, o null si no es un ítem de este sistema. */
    static EquipmentSlot vanillaSlotOf(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(HAT) || stack.is(FACE)) return EquipmentSlot.HEAD;
        if (stack.is(CAPE)) return EquipmentSlot.CHEST;
        return null;
    }

    private static boolean vanillaHolds(LivingEntity entity, EquipmentSlot vanilla) {
        return vanillaSlotOf(entity.getItemBySlot(vanilla)) == vanilla;
    }

    private static boolean accessoryHolds(LivingEntity entity, EquipmentSlot vanilla) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        return capability != null && capability.getFirstEquipped(stack -> vanillaSlotOf(stack) == vanilla) != null;
    }

    private static boolean faceLocked(LivingEntity entity) {
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(FACE_LOCK)) return true;
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        return capability != null && capability.getFirstEquipped(stack -> stack.is(FACE_LOCK)) != null;
    }

    private static boolean isSwappableMask(ItemStack stack) {
        return stack.is(FACE) && !stack.is(FACE_LOCK);
    }

    /** Lo usa el mixin del menú de inventario: ¿se puede poner este ítem en el slot de armadura vanilla? */
    public static boolean canPlaceInVanillaSlot(LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        return vanillaSlotOf(stack) != slot || !accessoryHolds(entity, slot);
    }

    // ---------- reglas 3 y 4: Accessories ----------

    /** Lo llaman los Accessory de este mod desde su canEquip. false = no se puede equipar ahora en ese slot. */
    public static boolean allows(ItemStack stack, SlotReference reference) {
        EquipmentSlot vanilla = vanillaSlotOf(stack);
        if (vanilla == null) return true;
        // Revalidación de un ítem que ya está en el slot: no se toca (Accessories lo soltaría al suelo).
        if (reference.getStack() == stack) return true;
        LivingEntity entity = reference.entity();
        String why = null;
        if (vanillaHolds(entity, vanilla)) {
            why = "hay uno en el slot vanilla " + vanilla;
        } else if (isSwappableMask(stack) && faceLocked(entity)) {
            why = "hay un ítem bloqueante (Sol Visage) puesto";
        }
        if (why == null) return true;
        long now = System.currentTimeMillis();
        if (now - lastBlockLog > 1000) {
            lastBlockLog = now;
            LOGGER.info("canEquip DENEGADO: {} en slot '{}' porque {}", BuiltInRegistries.ITEM.getKey(stack.getItem()), reference.slotName(), why);
        }
        return false;
    }

    // ---------- regla 1: clic derecho ----------

    private static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        EquipmentSlot vanilla = vanillaSlotOf(held);
        if (vanilla == null || player.isSpectator()) return;
        // Si Accessories no tiene ningún slot válido para este ítem (p. ej. la elytra vanilla sin Accessorify),
        // no se interviene: el ítem se equipa como siempre en el slot vanilla.
        if (AccessoriesAPI.getValidSlotTypes(player, held).isEmpty()) return;
        // Con el Sol Visage puesto, otra máscara no se equipa: se deja que el ítem actúe (invocar al umvuthana).
        if (isSwappableMask(held) && faceLocked(player)) return;

        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) return;

        // Estos ítems nunca se equipan en el slot vanilla con el clic derecho. El cliente también cancela (así no
        // predice el cambio vanilla y no se ve el parpadeo); el paquete se envía igualmente y decide el servidor.
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(true));
            return;
        }

        String heldId = String.valueOf(BuiltInRegistries.ITEM.getKey(held.getItem()));
        LOGGER.info("Clic derecho con {} (slot vanilla {}, mano {}): gestionado por el servidor", heldId, vanilla, event.getHand());

        ItemStack removedFromVanilla = ItemStack.EMPTY;
        ItemStack inVanilla = player.getItemBySlot(vanilla);
        if (vanillaSlotOf(inVanilla) == vanilla) {
            if (isBound(player, inVanilla)) {
                // No se puede quitar (Maldición de Ligamiento): no se hace nada.
                LOGGER.info("  -> el del slot vanilla tiene Maldición de Ligamiento; no se cambia nada");
                refuse(event, serverPlayer);
                return;
            }
            removedFromVanilla = inVanilla.copy();
            player.setItemSlot(vanilla, ItemStack.EMPTY);
        }

        var target = capability.canEquipAccessory(held, true);
        if (target == null) {
            // No se puede equipar en Accessories (slot ocupado por algo que no se puede quitar, bloqueo, etc.):
            // se deja todo como estaba y NO se deja que el juego lo ponga en el slot vanilla.
            if (!removedFromVanilla.isEmpty()) player.setItemSlot(vanilla, removedFromVanilla);
            LOGGER.info("  -> no se puede equipar en Accessories ahora mismo; no se cambia nada");
            refuse(event, serverPlayer);
            return;
        }

        playEquipSound(player, held, target.left());
        ItemStack newHand = held.copy();
        Optional<ItemStack> swapped = target.right().equipStack(newHand);
        if (swapped.isPresent()) {
            ItemStack old = swapped.get();
            if (newHand.isEmpty()) {
                newHand = old;
            } else if (ItemStack.isSameItemSameComponents(newHand, old) && newHand.getCount() + old.getCount() <= newHand.getMaxStackSize()) {
                newHand.grow(old.getCount());
            } else {
                giveBack(player, old);
            }
        }
        player.setItemInHand(event.getHand(), newHand);
        boolean returnedVanilla = !removedFromVanilla.isEmpty();
        if (returnedVanilla) giveBack(player, removedFromVanilla);

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(false));
        LOGGER.info("  -> equipado en Accessories ({}){}", target.left().slotName(),
                returnedVanilla ? "; devuelto al inventario el del slot vanilla" : "");
        serverPlayer.inventoryMenu.sendAllDataToRemote();
        serverPlayer.containerMenu.sendAllDataToRemote();
    }

    /**
     * Sonido de equipar. Accessory#onEquipFromUse usa Entity#playSound, que en un jugador no hace nada en el servidor
     * (solo suena en el cliente que lo llama), así que aquí se emite desde el nivel para que lo oigan todos.
     */
    private static void playEquipSound(Player player, ItemStack stack, SlotReference reference) {
        if (player.isSilent()) return;
        var sound = AccessoriesAPI.getOrDefaultAccessory(stack).getEquipSound(stack, reference);
        if (sound == null) return;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound.event().value(), SoundSource.PLAYERS, sound.volume(), sound.pitch());
    }

    /** Cancela el clic sin cambiar nada (y vuelve a sincronizar por si el cliente había predicho algo). */
    private static void refuse(PlayerInteractEvent.RightClickItem event, ServerPlayer player) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        player.inventoryMenu.sendAllDataToRemote();
        player.containerMenu.sendAllDataToRemote();
    }

    /** Maldición de Ligamiento: el ítem no se puede quitar (salvo en creativo, igual que en vanilla). */
    private static boolean isBound(Player player, ItemStack stack) {
        if (player.isCreative()) return false;
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.BINDING_CURSE)) return true;
        }
        return false;
    }

    // ---------- regla 2: red de seguridad ----------

    private static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
        EquipmentSlot slot = event.getSlot();
        if (slot != EquipmentSlot.HEAD && slot != EquipmentSlot.CHEST) return;
        ItemStack now = player.getItemBySlot(slot);
        if (vanillaSlotOf(now) == slot && accessoryHolds(player, slot)) {
            String id = String.valueOf(BuiltInRegistries.ITEM.getKey(now.getItem()));
            player.setItemSlot(slot, ItemStack.EMPTY);
            giveBack(player, now);
            LOGGER.info("Revertido: {} no puede ir en {} porque ya hay uno en Accessories", id, slot);
        }
    }

    private static void giveBack(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
