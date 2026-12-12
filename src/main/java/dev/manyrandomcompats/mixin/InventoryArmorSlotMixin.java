package dev.manyrandomcompats.mixin;

import dev.manyrandomcompats.compat.headgear.HeadgearBridge;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Slots de armadura del inventario: no deja poner en el slot de casco/peto un sombrero, máscara o elytra de este mod
 * si ya hay uno en Accessories (ver HeadgearRules). Los cascos y petos normales no se ven afectados.
 * Apunta a ArmorSlot (1.21.x) y, por si acaso, a la clase anónima InventoryMenu$1; el que no exista se ignora (@Pseudo).
 * Si ninguno se aplica, la red de seguridad de HeadgearRules devuelve el ítem al inventario igualmente.
 */
@Pseudo
@Mixin(targets = {"net.minecraft.world.inventory.ArmorSlot", "net.minecraft.world.inventory.InventoryMenu$1"}, remap = false)
public abstract class InventoryArmorSlotMixin {

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void manyrandomcompats$blockConflictingHeadgear(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Slot self = (Slot) (Object) this;
        if (!(self.container instanceof Inventory inventory)) {
            return;
        }
        EquipmentSlot slot = switch (self.getContainerSlot()) {
            case 39 -> EquipmentSlot.HEAD;
            case 38 -> EquipmentSlot.CHEST;
            default -> null;
        };
        if (slot != null && !HeadgearBridge.canPlaceInVanillaSlot(inventory.player, slot, stack)) {
            cir.setReturnValue(false);
        }
    }
}
