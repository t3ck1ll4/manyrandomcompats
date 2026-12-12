package dev.manyrandomcompats.mixin;

import dev.manyrandomcompats.compat.elytra_accessories.CapeElytraAccessory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Accessorify decide qué cuenta como "elytra" con GameplayUtil.isElytra (stack.getItem() instanceof ElytraItem)
 * y TODA su lógica de elytra en el slot de capa (empezar a planear, mantener el vuelo, gastar durabilidad...)
 * pasa por ahí. Las elytras de Better End no son ElytraItem, así que nunca entraban.
 *
 * Este mixin es opcional: si Accessorify no está o cambia ese método, simplemente no se aplica
 * (@Pseudo + require = 0 + config "required": false).
 */
@Pseudo
@Mixin(targets = "me.pajic.accessorify.util.GameplayUtil", remap = false)
public abstract class AccessorifyGameplayUtilMixin {

    @Inject(method = "isElytra", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void manyrandomcompats$moddedElytras(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && CapeElytraAccessory.isElytra(stack)) {
            cir.setReturnValue(true);
        }
    }
}
