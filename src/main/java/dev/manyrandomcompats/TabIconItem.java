package dev.manyrandomcompats;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlag;
import net.minecraft.world.flag.FeatureFlagRegistry;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;

/**
 * Item SOLO para el icono de la pestaña del creativo (usa la textura del Paxel de Netherita-Diamante).
 *
 * Es "imposible de obtener": exige una feature flag que pertenece a un universo de flags propio, distinto
 * al de Minecraft. Como Minecraft solo puede activar flags de su universo, esta nunca está activa, ni
 * siquiera con experimentos. Efecto: /give, /loot, /item dicen "Unknown item" y no lo sugieren; no sale
 * en JEI/EMI/REI; y no está en ninguna pestaña. Solo se dibuja como icono de la pestaña.
 *
 * Solo usa clases de Minecraft, así que puede vivir en el paquete principal.
 */
public class TabIconItem extends Item {
    private static final FeatureFlag IMPOSSIBLE = new FeatureFlagRegistry.Builder(ManyRandomCompats.MODID + "_hidden")
            .create(ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "impossible"));
    private static final FeatureFlagSet REQUIRED = FeatureFlagSet.of(IMPOSSIBLE);

    public TabIconItem() {
        super(new Item.Properties());
    }

    @Override
    public FeatureFlagSet requiredFeatures() {
        return REQUIRED;
    }
}
