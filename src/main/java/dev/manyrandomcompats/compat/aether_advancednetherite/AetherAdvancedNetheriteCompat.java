package dev.manyrandomcompats.compat.aether_advancednetherite;

import dev.manyrandomcompats.ManyRandomCompats;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.AccessoriesAPI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Módulo: Aether + Advanced Netherite.
 * Crea, para cada tier de Advanced Netherite (iron, gold, emerald, diamond), una versión de los
 * Guantes de Netherita del Aether (aether:netherite_gloves) que da +1/+2/+3/+4 de tenacidad.
 * Esta clase solo se carga si el Aether y Advanced Netherite están instalados.
 * (Deep Aether no es necesario: los guantes de Netherita pertenecen al Aether base.)
 */
public final class AetherAdvancedNetheriteCompat {
    private AetherAdvancedNetheriteCompat() {}

    /** Igual que los guantes de Netherita del Aether. */
    private static final double PUNCH_DAMAGE = 1.0;
    private static final int DURABILITY = 2031;

    private static final String[] TIERS = {"iron", "gold", "emerald", "diamond"};
    private static final List<DeferredItem<Item>> ALL_ITEMS = new ArrayList<>();

    static {
        for (int i = 0; i < TIERS.length; i++) {
            String id = "netherite_" + TIERS[i] + "_gloves";
            double toughness = i + 1; // iron +1 ... diamond +4
            ALL_ITEMS.add(ManyRandomCompats.ITEMS.register(id, () -> new AdvancedGlovesItem(
                    PUNCH_DAMAGE, toughness,
                    ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, id), // textura propia del tier
                    new Item.Properties().durability(DURABILITY).fireResistant())));
        }
    }

    /** Los guantes de este módulo (usado por el registro del renderer en el cliente). */
    public static List<Item> gloves() {
        List<Item> list = new ArrayList<>();
        for (DeferredItem<Item> item : ALL_ITEMS) {
            list.add(item.get());
        }
        return list;
    }

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(AetherAdvancedNetheriteCompat::onCommonSetup);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            AetherAdvancedNetheriteClient.register(modEventBus);
        }
        modEventBus.addListener(AetherAdvancedNetheriteCompat::addToCreativeTab);
    }

    /**
     * Accessories solo llama a getDynamicModifiers() de los items que están REGISTRADOS como accesorio
     * (AccessoriesAPI.registerAccessory); el resto se tratan como un accesorio por defecto, sin atributos.
     * El Aether registra así cada uno de sus guantes en el common setup; hacemos lo mismo con los nuestros.
     * Sin esto los guantes se pueden equipar, pero no dan tenacidad (ni daño de puño).
     */
    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredItem<Item> item : ALL_ITEMS) {
                AccessoriesAPI.registerAccessory(item.get(), (Accessory) item.get());
            }
        });
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (DeferredItem<Item> item : ALL_ITEMS) {
                event.accept(item.get());
            }
        }
    }
}
