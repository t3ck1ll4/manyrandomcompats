package dev.manyrandomcompats.compat.elytra_accessories;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Parte de cliente: al pulsar la tecla de boost de Deeper and Darker con el Soul Elytra en el slot de capa. */
final class SoulElytraCapeBoostClient {
    private SoulElytraCapeBoostClient() {}

    private static KeyMapping boostKey;
    private static boolean lookedUp;

    static void register() {
        NeoForge.EVENT_BUS.addListener(SoulElytraCapeBoostClient::onKey);
        NeoForge.EVENT_BUS.addListener(SoulElytraCapeBoostClient::onClientTick);
    }

    private static KeyMapping boostKey() {
        if (!lookedUp) {
            lookedUp = true;
            try {
                Class<?> keybinds = Class.forName("com.kyanite.deeperdarker.client.Keybinds");
                boostKey = (KeyMapping) keybinds.getField("BOOST").get(null);
            } catch (Throwable t) {
                boostKey = null;
            }
        }
        return boostKey;
    }

    private static void onKey(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || !player.isFallFlying()) {
            return;
        }
        KeyMapping key = boostKey();
        if (key == null || !key.matches(event.getKey(), event.getScanCode())) {
            return;
        }
        if (SoulElytraCapeBoost.soulElytraInChest(player) || !SoulElytraCapeBoost.soulElytraInCape(player)) {
            return;
        }
        PacketDistributor.sendToServer(new SoulElytraCapeBoost.Payload());
    }

    /**
     * Texto con los segundos que faltan para recargar el boost (barra de acciones), como el que muestra
     * Deeper and Darker cuando el Soul Elytra está en el pecho.
     */
    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused() || !BuiltInRegistries.ITEM.containsKey(SoulElytraCapeBoost.SOUL_ELYTRA)) {
            return;
        }
        Item soul = BuiltInRegistries.ITEM.get(SoulElytraCapeBoost.SOUL_ELYTRA);
        if (!player.getCooldowns().isOnCooldown(soul)
                || SoulElytraCapeBoost.soulElytraInChest(player)
                || !SoulElytraCapeBoost.soulElytraInCape(player)) {
            return;
        }
        Integer cooldown = SoulElytraCapeBoost.configuredCooldown();
        if (cooldown == null) {
            return;
        }
        float percent = player.getCooldowns().getCooldownPercent(soul, 0.0F);
        int seconds = (int) Math.ceil(percent * cooldown / 20.0F);
        player.displayClientMessage(Component.translatable("item.deeperdarker.soul_elytra.cooldown", seconds), true);
    }
}
