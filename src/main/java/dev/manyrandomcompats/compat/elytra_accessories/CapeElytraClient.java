package dev.manyrandomcompats.compat.elytra_accessories;

import dev.manyrandomcompats.compat.AccessoryStatsDedupe;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Solo cliente: registra el renderer de alas del slot de capa para las 3 elytras. */
final class CapeElytraClient {
    private CapeElytraClient() {}

    private static final String[] ELYTRAS = {
            "deeperdarker:soul_elytra", "betterend:elytra_armored", "betterend:elytra_crystalite"
    };

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(CapeElytraClient::onClientSetup);
        AccessoryStatsDedupe.register(ELYTRAS);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CapeElytraRenderer renderer = new CapeElytraRenderer();
            for (String id : ELYTRAS) {
                ResourceLocation key = ResourceLocation.parse(id);
                if (BuiltInRegistries.ITEM.containsKey(key)) {
                    AccessoriesRendererRegistry.registerRenderer(BuiltInRegistries.ITEM.get(key), () -> renderer);
                }
            }
        });
    }
}
