package dev.manyrandomcompats.compat.elytra_accessories;

import io.wispforest.accessories.api.AccessoriesAPI;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Módulo: elytras de otros mods en el slot de capa de Accessories.
 * Se activa si Accessories está instalado y también Deeper and Darker o Better End.
 *
 * - Los tags (accessories:cape, c:elytras, etc.) van como datos en data/.
 * - Atributos (armadura, tenacidad...) de las elytras mientras están en el slot de capa.
 * - Better End: el vuelo y el dibujo de sus alas en el slot de capa (por reflexión, sin dependencia).
 * - Deeper and Darker: el boost del Soul Elytra desde el slot de capa.
 * - Dibujo de las alas en el slot de capa, límite de una sola elytra y Soaring Winds (Better Archeology).
 *
 * Nada de Better End / Deeper and Darker se importa aquí: todo va por reflexión o por id de registro.
 */
public final class ElytraAccessoriesCompat {
    private ElytraAccessoriesCompat() {}

    private static final String[] ELYTRAS = {
            "deeperdarker:soul_elytra",
            "betterend:elytra_armored",
            "betterend:elytra_crystalite"
    };

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(ElytraAccessoriesCompat::onCommonSetup);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            CapeElytraClient.register(modEventBus);
        }
        if (ModList.get().isLoaded("betterarcheology")) {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(SoaringWindsCapeBoost::onPlayerTick);
        }
        if (ModList.get().isLoaded("deeperdarker")) {
            modEventBus.addListener(ElytraAccessoriesCompat::registerPayloads);
            if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
                SoulElytraCapeBoostClient.register();
            }
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CapeElytraAccessory accessory = new CapeElytraAccessory();
            for (String id : ELYTRAS) {
                ResourceLocation key = ResourceLocation.parse(id);
                if (BuiltInRegistries.ITEM.containsKey(key)) {
                    Item item = BuiltInRegistries.ITEM.get(key);
                    AccessoriesAPI.registerAccessory(item, accessory);
                }
            }
            ElytraLimitWrapper.install();
            if (ModList.get().isLoaded("betterend")) {
                BetterEndElytraSlotHook.install();
            }
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        SoulElytraCapeBoost.register(event);
    }
}
