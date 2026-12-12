package dev.manyrandomcompats.compat.elytra_accessories;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Soaring Winds (Better Archeology) da un impulso al empezar a planear, pero solo mira la elytra del pecho
 * (y el slot "back" de Curios). Aquí se aplica el mismo impulso (misma fórmula y misma config de Better
 * Archeology) cuando la elytra encantada está en el slot de capa de Accessories.
 */
final class SoaringWindsCapeBoost {
    private SoaringWindsCapeBoost() {}

    private static final ResourceKey<Enchantment> SOARING_WINDS =
            ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath("betterarcheology", "soaring_winds"));

    // Jugadores que ya estaban planeando el tick anterior (uno por lado: cliente y servidor integrado comparten UUID).
    private static final Set<UUID> CLIENT_FLYING = new HashSet<>();
    private static final Set<UUID> SERVER_FLYING = new HashSet<>();

    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        Set<UUID> flyingSet = player.level().isClientSide ? CLIENT_FLYING : SERVER_FLYING;
        boolean flying = player.isFallFlying();
        boolean wasFlying = flying ? !flyingSet.add(player.getUUID()) : flyingSet.remove(player.getUUID());
        if (!flying || wasFlying) {
            return; // solo en el primer tick de vuelo
        }
        try {
            applyBoost(player);
        } catch (Throwable ignored) {
            // Better Archeology cambió algo: no se hace nada
        }
    }

    private static void applyBoost(Player player) throws ReflectiveOperationException {
        Class<?> config = Class.forName("net.Pandarix.config.BAConfig");
        if (!config.getField("artifactsEnabled").getBoolean(null) || !config.getField("soaringWindsEnabled").getBoolean(null)) {
            return;
        }
        Optional<Holder.Reference<Enchantment>> holder =
                player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(SOARING_WINDS);
        if (holder.isEmpty()) {
            return;
        }
        Holder<Enchantment> enchantment = holder.get();

        // Si la elytra del pecho ya cumple, Better Archeology aplica el impulso por su cuenta.
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.canElytraFly(player) && EnchantmentHelper.getItemEnchantmentLevel(enchantment, chest) >= 1) {
            return;
        }
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) {
            return;
        }
        SlotEntryReference found = capability.getFirstEquipped((java.util.function.Predicate<ItemStack>) stack ->
                CapeElytraAccessory.isElytra(stack) && EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack) >= 1);
        if (found == null) {
            return;
        }

        float boost = (float) (config.getField("soaringWindsBoost").getDouble(null) * 0.5);
        Vec3 look = player.getLookAngle();
        Vec3 delta = player.getDeltaMovement();
        player.setDeltaMovement(delta.add(
                look.x * 0.1 + (look.x * 1.5 - delta.x) * boost,
                look.y * 0.1 + (look.y * 1.5 - delta.y) * boost / 1.8,
                look.z * 0.1 + (look.z * 1.5 - delta.z) * boost));
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.POOF, player.position().x, player.position().y, player.position().z,
                    7, 0.0, 0.1, -0.05, 0.1);
        }
    }
}
