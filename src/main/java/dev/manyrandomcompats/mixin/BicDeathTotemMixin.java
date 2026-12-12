package dev.manyrandomcompats.mixin;

import dev.manyrandomcompats.compat.borninchaos_accessories.BicAccessoryBridge;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Death Totem de Born In Chaos: su procedimiento de muerte busca el tótem en la mano secundaria.
 * Aquí, si ahí no está pero sí en el slot Charm de Accessories, se le da ese (y es el que se consume).
 * Opcional: sin Born In Chaos no se aplica.
 */
@Pseudo
@Mixin(targets = "net.mcreator.borninchaosv.procedures.DeathTotemKoghdaPriedmietNakhoditsiaVRukieProcedure", remap = false)
public abstract class BicDeathTotemMixin {

    @Redirect(method = "execute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;", remap = false),
            require = 0, remap = false)
    private static ItemStack manyrandomcompats$totemFromAccessories(LivingEntity entity) {
        return BicAccessoryBridge.offhandOrTotem(entity);
    }
}
