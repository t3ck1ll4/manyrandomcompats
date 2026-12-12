package dev.manyrandomcompats.compat.elytra_accessories;

import dev.manyrandomcompats.ManyRandomCompats;
import io.netty.buffer.ByteBuf;
import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Boost del Soul Elytra de Deeper and Darker cuando está en el slot de capa.
 * El paquete original de Deeper and Darker solo comprueba el slot de pecho, así que se envía uno propio
 * con la misma lógica: volando, sin enfriamiento, lanza un cohete pegado al jugador y aplica el mismo
 * enfriamiento de la config de Deeper and Darker.
 */
public final class SoulElytraCapeBoost {
    private SoulElytraCapeBoost() {}

    static final ResourceLocation SOUL_ELYTRA = ResourceLocation.fromNamespaceAndPath("deeperdarker", "soul_elytra");

    public record Payload() implements CustomPacketPayload {
        public static final Type<Payload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "soul_elytra_cape_boost"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.unit(new Payload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(Payload.TYPE, Payload.CODEC,
                (payload, context) -> context.enqueueWork(() -> handle(context.player())));
    }

    /** Cooldown de la config de Deeper and Darker (en ticks); -1 = desactivado. Devuelve null si no se pudo leer. */
    static Integer configuredCooldown() {
        try {
            Class<?> config = Class.forName("com.kyanite.deeperdarker.DeeperDarkerConfig");
            Object instance = config.getField("CONFIG").get(null);
            Object value = config.getField("soulElytraCooldown").get(instance);
            return ((ModConfigSpec.IntValue) value).get();
        } catch (Throwable t) {
            return null;
        }
    }

    static boolean soulElytraInChest(Player player) {
        Item soul = BuiltInRegistries.ITEM.get(SOUL_ELYTRA);
        return player.getInventory().armor.get(2).is(soul);
    }

    static boolean soulElytraInCape(Player player) {
        Item soul = BuiltInRegistries.ITEM.get(SOUL_ELYTRA);
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        return capability != null && capability.isEquipped(soul);
    }

    private static void handle(Player player) {
        Integer cooldown = configuredCooldown();
        if (cooldown == null || cooldown == -1) {
            return; // desactivado: el mensaje ya lo muestra Deeper and Darker con su propio paquete
        }
        if (!BuiltInRegistries.ITEM.containsKey(SOUL_ELYTRA) || !player.isFallFlying()) {
            return;
        }
        if (soulElytraInChest(player)) {
            return; // en el pecho lo gestiona Deeper and Darker
        }
        if (!soulElytraInCape(player)) {
            return;
        }
        Item soul = BuiltInRegistries.ITEM.get(SOUL_ELYTRA);
        if (player.getCooldowns().isOnCooldown(soul)) {
            return;
        }
        Level level = player.level();
        level.addFreshEntity(new FireworkRocketEntity(level, new ItemStack(Items.FIREWORK_ROCKET), player));
        player.getCooldowns().addCooldown(soul, cooldown);
    }
}
