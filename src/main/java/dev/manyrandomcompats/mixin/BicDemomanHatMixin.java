package dev.manyrandomcompats.mixin;

import dev.manyrandomcompats.compat.borninchaos_accessories.BicAccessoryBridge;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sombrero del Damned Demoman: el procedimiento de Lunar Spruce Cowboy (al matar con el sombrero puesto)
 * pregunta "¿qué llevo en la cabeza?"; aquí, si ahí no está el sombrero pero sí en el slot Hat de
 * Accessories, se le da ese. Opcional: sin Born In Chaos no se aplica.
 */
@Pseudo
@Mixin(targets = "net.mcreator.borninchaosv.procedures.LunarSpruceCowboyPProcedure", remap = false)
public abstract class BicDemomanHatMixin {

    @Redirect(method = "execute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            require = 0, remap = false)
    private static ItemStack manyrandomcompats$hatFromAccessories(LivingEntity entity, EquipmentSlot slot) {
        return BicAccessoryBridge.headOrHat(entity, slot, "born_in_chaos_v1:damned_demomans_hat_helmet");
    }
}
