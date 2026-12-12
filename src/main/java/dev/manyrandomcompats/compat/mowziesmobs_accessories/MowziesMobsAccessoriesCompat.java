package dev.manyrandomcompats.compat.mowziesmobs_accessories;

import io.wispforest.accessories.api.AccessoriesAPI;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Módulo: máscaras de Mowzie's Mobs (las 6 máscaras Umvuthana y el Sol Visage) en el slot Face de Accessories.
 * Se activa solo si Accessories y Mowzie's Mobs están instalados.
 *
 * - El tag accessories:face va como dato en data/.
 * - Atributos (armadura...) y el efecto de cada máscara: los pone MowzieMaskAccessory mientras la máscara está en Face.
 * - Lo que Mowzie comprueba mirando la cabeza (invocar umvuthanas con el Sol Visage, que los umvuthanas no ataquen
 *   ni comercien con quien lleva máscara, el logro de sigilo) lo ven también las máscaras del slot Face
 *   gracias a los mixins Mowzie*Mixin, que usan MowzieMaskBridge. Opcional: sin Mowzie's Mobs no se aplican.
 * - El dibujo de la máscara en la cara lo hace MowzieMaskRenderer con el modelo de armadura de la propia máscara.
 * - Nada de Mowzie's Mobs se importa aquí: todo va por reflexión o por id de registro.
 */
public final class MowziesMobsAccessoriesCompat {
    private MowziesMobsAccessoriesCompat() {}

    static final String[] MASKS = {
            "mowziesmobs:umvuthana_mask_fury",
            "mowziesmobs:umvuthana_mask_rage",
            "mowziesmobs:umvuthana_mask_fear",
            "mowziesmobs:umvuthana_mask_bliss",
            "mowziesmobs:umvuthana_mask_misery",
            "mowziesmobs:umvuthana_mask_faith",
            "mowziesmobs:sol_visage"
    };

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(MowziesMobsAccessoriesCompat::onCommonSetup);
        if (FMLEnvironment.dist.isClient()) {
            MowzieMaskClient.register(modEventBus);
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MowzieMaskAccessory accessory = new MowzieMaskAccessory();
            for (String id : MASKS) {
                ResourceLocation key = ResourceLocation.parse(id);
                if (BuiltInRegistries.ITEM.containsKey(key)) {
                    AccessoriesAPI.registerAccessory(BuiltInRegistries.ITEM.get(key), accessory);
                }
            }
            MowzieMixinCheck.run();
        });
    }
}
