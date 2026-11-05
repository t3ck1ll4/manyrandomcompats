package dev.manyrandomcompats.compat.aether_advancednetherite;

import com.aetherteam.aether.item.accessories.gloves.GlovesItem;
import dev.manyrandomcompats.ManyRandomCompats;
import io.wispforest.accessories.api.attributes.AccessoryAttributeBuilder;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Guantes de Netherita del Aether con un tier de Advanced Netherite.
 * Se comportan como los guantes de Netherita del Aether (mismo daño de puño, misma durabilidad,
 * mismo material para encantar/reparar) y además suman tenacidad al jugador: +1 (iron), +2 (gold),
 * +3 (emerald) y +4 (diamond). No añaden ningún perk de pacificación.
 *
 * Los guantes del Aether son accesorios (Accessories), no armadura, así que la tenacidad se aplica
 * como atributo dinámico del accesorio, igual que el Aether aplica el daño de puño.
 */
public class AdvancedGlovesItem extends GlovesItem {
    private static final ResourceLocation TOUGHNESS_ID =
            ResourceLocation.fromNamespaceAndPath(ManyRandomCompats.MODID, "advanced_gloves_toughness");

    private final double toughness;

    public AdvancedGlovesItem(double punchDamage, double toughness, ResourceLocation texture, Item.Properties properties) {
        super(ArmorMaterials.NETHERITE, punchDamage, texture, SoundEvents.ARMOR_EQUIP_NETHERITE, properties);
        this.toughness = toughness;
    }

    @Override
    public void getDynamicModifiers(ItemStack stack, SlotReference reference, AccessoryAttributeBuilder builder) {
        super.getDynamicModifiers(stack, reference, builder); // daño de puño del Aether
        builder.addStackable(Attributes.ARMOR_TOUGHNESS,
                new AttributeModifier(TOUGHNESS_ID, this.toughness, AttributeModifier.Operation.ADD_VALUE));
    }
}
