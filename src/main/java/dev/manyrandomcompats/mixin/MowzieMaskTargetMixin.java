package dev.manyrandomcompats.mixin;

import dev.manyrandomcompats.compat.mowziesmobs_accessories.MowzieMaskBridge;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Los umvuthanas (Umvuthana, Crane, Minion y Umvuthi) miran inventory.armor.get(3) para saber si el jugador lleva
 * una máscara: si la lleva no lo atacan, pueden comerciar con él y el logro de sigilo cuenta. Aquí, si en la cabeza
 * no hay máscara pero sí una en el slot Face, se les da esa. Opcional: sin Mowzie's Mobs no se aplica.
 * Los nombres lambda$... son los de Mowzie's Mobs 1.8.2: si cambian, MowzieMixinCheck lo avisa en el log.
 */
@Pseudo
@Mixin(targets = {
        "com.bobmowzie.mowziesmobs.server.entity.umvuthana.EntityUmvuthana",
        "com.bobmowzie.mowziesmobs.server.entity.umvuthana.EntityUmvuthanaCrane",
        "com.bobmowzie.mowziesmobs.server.entity.umvuthana.EntityUmvuthanaMinion",
        "com.bobmowzie.mowziesmobs.server.entity.umvuthana.EntityUmvuthi"
}, remap = false)
public abstract class MowzieMaskTargetMixin {

    @Redirect(method = {
            "lambda$registerHuntingTargetGoals$8", // EntityUmvuthana
            "lambda$registerGoals$1",              // EntityUmvuthanaCrane
            "lambda$registerTargetGoals$0",        // EntityUmvuthanaMinion
            "lambda$registerGoals$8",              // EntityUmvuthi
            "tick",                                // EntityUmvuthi (logro de sigilo)
            "canTradeWith"                         // EntityUmvuthi
    }, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/world/entity/player/Inventory;armor:Lnet/minecraft/core/NonNullList;", remap = false),
            require = 0, remap = false)
    private NonNullList<ItemStack> manyrandomcompats$armorWithFaceMask(Inventory inventory) {
        return MowzieMaskBridge.armorWithFaceMask(inventory);
    }
}
