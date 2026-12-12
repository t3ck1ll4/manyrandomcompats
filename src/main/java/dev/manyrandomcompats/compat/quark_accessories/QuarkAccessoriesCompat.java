package dev.manyrandomcompats.compat.quark_accessories;

import io.wispforest.accessories.api.AccessoriesAPI;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Módulo: Forgotten Hat de Quark en el slot Hat de Accessories. Se activa solo si Accessories y Quark están instalados.
 *
 * - Los tags (accessories:hat y manyrandomcompats:hat_items) van como datos en data/.
 * - Los atributos del sombrero (armadura, suerte, alcance de entidades y de bloques) son del propio ítem y solo valen
 *   en la cabeza; ForgottenHatAccessory los copia al slot Hat. El Forgotten Hat no tiene más efectos.
 * - El dibujo lo hace el BicHatRenderer genérico (modelo y textura del propio sombrero).
 * - Nada de Quark se importa aquí: todo va por id de registro.
 */
public final class QuarkAccessoriesCompat {
    private QuarkAccessoriesCompat() {}

    static final String[] HATS = {"quark:forgotten_hat"};

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(QuarkAccessoriesCompat::onCommonSetup);
        if (FMLEnvironment.dist.isClient()) {
            QuarkHatClient.register(modEventBus);
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ForgottenHatAccessory accessory = new ForgottenHatAccessory();
            for (String id : HATS) {
                ResourceLocation key = ResourceLocation.parse(id);
                if (BuiltInRegistries.ITEM.containsKey(key)) {
                    AccessoriesAPI.registerAccessory(BuiltInRegistries.ITEM.get(key), accessory);
                }
            }
        });
    }
}
