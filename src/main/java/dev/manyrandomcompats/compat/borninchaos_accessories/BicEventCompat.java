package dev.manyrandomcompats.compat.borninchaos_accessories;

import io.wispforest.accessories.api.slot.SlotEntryReference;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Efectos de Born In Chaos que reaccionan a EVENTOS (te pegan, mueres) y que dependen de lo que llevas en la cabeza
 * o en la mano secundaria:
 *
 *  - Sombrero de Misionero: al recibir un golpe de un monstruo invoca un esqueletito.
 *  - Sombrero de Lord Pumpkinhead: al recibir un golpe prende fuego a quien te pega.
 *  - Death Totem: al morir te salva.
 *
 * Esos procedimientos de Born In Chaos son handlers con un {@code private static execute(Event, ...)} y los
 * {@code @Redirect} de dev.manyrandomcompats.mixin.Bic* no llegaban a ejecutarse en ellos (el log no mostraba ni una
 * sola llamada de BicBridge para ellos). Por eso aquí NO se depende de ningún mixin: se escucha el mismo evento,
 * y si el sombrero / tótem está en Accessories (y no en la cabeza / mano secundaria), se coloca un instante en el
 * slot vanilla que Born In Chaos mira, se llama al handler ORIGINAL de Born In Chaos con el mismo evento y se
 * deja todo como estaba (siempre, con try/finally).
 *
 * Es idempotente con los mixins: si algún día los @Redirect funcionaran, el propio Born In Chaos corta la segunda
 * ejecución (efecto "magic depletion" / "infernal flame" ya puesto, evento ya cancelado, tótem ya gastado).
 * Todo por reflexión: Born In Chaos sigue siendo opcional.
 */
public final class BicEventCompat {
    private BicEventCompat() {}

    private static final Logger LOGGER = LoggerFactory.getLogger("ManyRandomCompats/BicEvents");
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();
    private static final Map<String, Method> METHODS = new HashMap<>();
    private static final String PROCEDURES = "net.mcreator.borninchaosv.procedures.";

    private static final String MISSIONARY_HAT = "born_in_chaos_v1:missionary_hat_helmet";
    private static final String LORD_HAT = "born_in_chaos_v1:lord_pumpkinheads_hat_helmet";
    private static final String DEATH_TOTEM = "born_in_chaos_v1:death_totem";

    static void register() {
        NeoForge.EVENT_BUS.addListener(BicEventCompat::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(BicEventCompat::onDeath);
        NeoForge.EVENT_BUS.addListener(BicEventCompat::onDamaged);
    }

    // ---- Durabilidad: los sombreros del slot Hat se desgastan como un casco ----

    /** Igual que vanilla (Player.hurtArmor): cada pieza pierde max(1, daño/4) de durabilidad, salvo daño que ignora armadura. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            return;
        }
        int amount = (int) Math.max(1.0F, event.getOriginalDamage() / 4.0F);
        ItemStack head = player.getInventory().armor.get(EquipmentSlot.HEAD.getIndex());
        for (String hatId : BornInChaosAccessoriesCompat.HATS) {
            if (BicAccessoryBridge.isItem(head, hatId)) {
                continue; // en la cabeza lo desgasta vanilla
            }
            SlotEntryReference entry = BicAccessoryBridge.findEntry(player, hatId);
            if (entry == null || !entry.stack().isDamageableItem()) {
                continue;
            }
            entry.stack().hurtAndBreak(amount, player, EquipmentSlot.HEAD);
            if (entry.stack().isEmpty()) {
                clearSlot(entry); // se rompió
            }
        }
    }

    // ---- Sombreros: te pegan ----

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        runWithHat(player, MISSIONARY_HAT, "MissionaryHatpProcedure", event);
        runWithHat(player, LORD_HAT, "LordPumpkinheadsHatHitProcedure", event);
    }

    private static void runWithHat(Player player, String hatId, String procedure, Event event) {
        int headIndex = EquipmentSlot.HEAD.getIndex();
        ItemStack head = player.getInventory().armor.get(headIndex);
        if (BicAccessoryBridge.isItem(head, hatId)) {
            return; // ya lo lleva en la cabeza: Born In Chaos lo gestiona solo
        }
        SlotEntryReference entry = BicAccessoryBridge.findEntry(player, hatId);
        if (entry == null || entry.stack().isEmpty()) {
            return;
        }
        // Se pone el sombrero (la misma instancia del slot Hat) en la cabeza SOLO mientras corre el handler.
        // Se escribe directo en la lista del inventario para no disparar sonidos ni eventos de equipar.
        player.getInventory().armor.set(headIndex, entry.stack());
        try {
            invoke(procedure, "onEntityAttacked", event);
            logOnce("hat|" + procedure, "{} ejecutado con el sombrero del slot Hat (jugador {})", procedure, player.getName().getString());
        } finally {
            player.getInventory().armor.set(headIndex, head);
        }
    }

    // ---- Death Totem: mueres ----

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack offhand = player.getInventory().offhand.get(0);
        if (BicAccessoryBridge.isItem(offhand, DEATH_TOTEM) || BicAccessoryBridge.isItem(player.getMainHandItem(), DEATH_TOTEM)) {
            return; // en la mano: Born In Chaos lo gestiona solo
        }
        SlotEntryReference entry = BicAccessoryBridge.findEntry(player, DEATH_TOTEM);
        if (entry == null || entry.stack().isEmpty()) {
            return;
        }
        ItemStack totem = entry.stack();
        int before = totem.getCount();
        player.getInventory().offhand.set(0, totem);
        try {
            invoke("DeathTotemKoghdaPriedmietNakhoditsiaVRukieProcedure", "onEntityDeath", event);
            logOnce("totem", "Death Totem del slot Charm ejecutado (evento cancelado: {})", event.isCanceled());
        } finally {
            player.getInventory().offhand.set(0, offhand);
        }
        int consumed = before - totem.getCount();
        // Se vuelve a buscar el slot: si Accessories entregó una copia del stack, el gasto se aplica al stack real.
        SlotEntryReference fresh = BicAccessoryBridge.findEntry(player, DEATH_TOTEM);
        if (fresh != null && consumed > 0 && fresh.stack().getCount() == before) {
            fresh.stack().shrink(consumed);
        }
        if (consumed > 0 && (fresh == null || fresh.stack().isEmpty())) {
            clearSlot(fresh != null ? fresh : entry);
        }
    }

    /** Born In Chaos hace shrink(1) del tótem: si se gastó, se vacía el slot de Accessories para que se sincronice. */
    private static void clearSlot(SlotEntryReference entry) {
        try {
            Object reference = entry.reference();
            reference.getClass().getMethod("setStack", ItemStack.class).invoke(reference, ItemStack.EMPTY);
        } catch (Throwable t) {
            logOnce("clear", "No se pudo vaciar el slot Charm tras gastar el tótem: {}", t.toString());
        }
    }

    // ---- reflexión ----

    private static void invoke(String procedure, String methodName, Event event) {
        try {
            String key = procedure + "#" + methodName;
            Method method;
            synchronized (METHODS) {
                method = METHODS.get(key);
                if (method == null && !METHODS.containsKey(key)) {
                    method = Class.forName(PROCEDURES + procedure).getMethod(methodName, event.getClass());
                    METHODS.put(key, method);
                }
            }
            if (method != null) {
                method.invoke(null, event);
            }
        } catch (InvocationTargetException e) {
            logOnce("err|" + procedure, "{} lanzó una excepción: {}", procedure, String.valueOf(e.getCause()));
        } catch (Throwable t) {
            logOnce("err|" + procedure, "No se pudo llamar a {}.{}: {}", procedure, methodName, t.toString());
        }
    }

    private static void logOnce(String key, String message, Object... args) {
        if (LOGGED.add(key)) {
            LOGGER.info(message, args);
        }
    }
}
