package dev.manyrandomcompats.compat.mowziesmobs_accessories;

import dev.manyrandomcompats.compat.AccessoryStatsDedupe;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Solo cliente: registra el renderer de las máscaras para el slot Face y limpia stats repetidas del tooltip. */
final class MowzieMaskClient {
    private MowzieMaskClient() {}

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(MowzieMaskClient::onClientSetup);
        AccessoryStatsDedupe.register(MowziesMobsAccessoriesCompat.MASKS);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MowzieMaskRenderer renderer = new MowzieMaskRenderer();
            for (String id : MowziesMobsAccessoriesCompat.MASKS) {
                ResourceLocation key = ResourceLocation.parse(id);
                if (BuiltInRegistries.ITEM.containsKey(key)) {
                    AccessoriesRendererRegistry.registerRenderer(BuiltInRegistries.ITEM.get(key), () -> renderer);
                }
            }
        });
    }
}
