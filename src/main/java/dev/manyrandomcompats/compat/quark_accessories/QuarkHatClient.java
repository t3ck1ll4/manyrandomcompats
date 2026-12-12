package dev.manyrandomcompats.compat.quark_accessories;

import dev.manyrandomcompats.compat.AccessoryStatsDedupe;
import dev.manyrandomcompats.compat.borninchaos_accessories.BicHatRenderer;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Solo cliente: registra el renderer del sombrero para el slot Hat y limpia stats repetidas del tooltip. */
final class QuarkHatClient {
    private QuarkHatClient() {}

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(QuarkHatClient::onClientSetup);
        AccessoryStatsDedupe.register(QuarkAccessoriesCompat.HATS);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            BicHatRenderer renderer = new BicHatRenderer();
            for (String id : QuarkAccessoriesCompat.HATS) {
                ResourceLocation key = ResourceLocation.parse(id);
                if (BuiltInRegistries.ITEM.containsKey(key)) {
                    AccessoriesRendererRegistry.registerRenderer(BuiltInRegistries.ITEM.get(key), () -> renderer);
                }
            }
        });
    }
}
