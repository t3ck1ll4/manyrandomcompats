package dev.manyrandomcompats.compat.borninchaos_accessories;

import io.wispforest.accessories.api.AccessoriesAPI;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Módulo: sombreros y Death Totem de Born In Chaos en los slots Hat y Charm de Accessories.
 * Se activa solo si Accessories y Born In Chaos están instalados.
 *
 * - Los tags (accessories:hat / accessories:charm) van como datos en data/.
 * - Los perks NO se copian: los procedimientos de Born In Chaos comprueban "qué llevo en la cabeza" o
 *   "qué tengo en la mano secundaria". Los mixins de dev.manyrandomcompats.mixin.Bic* hacen que esas
 *   comprobaciones también vean el sombrero del slot Hat o el tótem del slot Charm.
 * - Los efectos que reaccionan a eventos (Misionero, Lord Pumpkinhead al recibir un golpe; Death Totem al morir)
 *   los lanza BicEventCompat sin mixins: llama al handler original de Born In Chaos con el sombrero/tótem puesto
 *   un instante en el slot vanilla que ese handler comprueba.
 * - Los efectos "cada tick" de los sombreros los lanza BicHatAccessory llamando a los procedimientos del propio mod.
 * - El dibujo del sombrero en la cabeza lo hace BicHatRenderer con el modelo del propio sombrero.
 */
public final class BornInChaosAccessoriesCompat {
    private BornInChaosAccessoriesCompat() {}

    static final String[] HATS = {
            "born_in_chaos_v1:lord_pumpkinheads_hat_helmet",
            "born_in_chaos_v1:killer_rabbit_ears_helmet",
            "born_in_chaos_v1:missionary_hat_helmet",
            "born_in_chaos_v1:spiritual_guide_sombrero_helmet",
            "born_in_chaos_v1:damned_demomans_hat_helmet"
    };

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(BornInChaosAccessoriesCompat::onCommonSetup);
        BicEventCompat.register();
        if (FMLEnvironment.dist.isClient()) {
            BicHatClient.register(modEventBus);
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BicHatAccessory accessory = new BicHatAccessory();
            for (String id : HATS) {
                ResourceLocation key = ResourceLocation.parse(id);
                if (BuiltInRegistries.ITEM.containsKey(key)) {
                    AccessoriesAPI.registerAccessory(BuiltInRegistries.ITEM.get(key), accessory);
                }
            }
            BicMixinCheck.run();
        });
    }
}
