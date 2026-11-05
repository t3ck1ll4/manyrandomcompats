package dev.manyrandomcompats.compat.aether_advancednetherite;

import com.aetherteam.aether.client.renderer.accessory.GlovesRenderer;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Solo cliente: registra el renderer 3D de los guantes del Aether (con soporte de trims) para nuestros guantes.
 * Accessories dibuja un accesorio únicamente si su item tiene un renderer registrado con
 * AccessoriesRendererRegistry; el Aether hace esto con cada uno de sus guantes en su client setup.
 */
public final class AetherAdvancedNetheriteClient {
    private AetherAdvancedNetheriteClient() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(AetherAdvancedNetheriteClient::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item gloves : AetherAdvancedNetheriteCompat.gloves()) {
                AccessoriesRendererRegistry.registerRenderer(gloves, GlovesRenderer::new);
            }
        });
    }
}
