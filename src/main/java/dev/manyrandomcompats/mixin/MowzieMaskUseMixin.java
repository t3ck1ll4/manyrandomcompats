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
 * Clic derecho con una máscara Umvuthana en la mano: Mowzie solo invoca al umvuthana si el Sol Visage está en la cabeza
 * (inventory.armor.get(3)). Aquí, si en la cabeza no hay Sol Visage pero sí en el slot Face, se le da ese.
 * Opcional: sin Mowzie's Mobs no se aplica.
 */
@Pseudo
@Mixin(targets = "com.bobmowzie.mowziesmobs.server.item.ItemUmvuthanaMask", remap = false)
public abstract class MowzieMaskUseMixin {

    @Redirect(method = "use",
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
                    target = "Lnet/minecraft/world/entity/player/Inventory;armor:Lnet/minecraft/core/NonNullList;", remap = false),
            require = 0, remap = false)
    private NonNullList<ItemStack> manyrandomcompats$armorWithFaceSolVisage(Inventory inventory) {
        return MowzieMaskBridge.armorWithFaceSolVisage(inventory);
    }
}
