package dev.manyrandomcompats.mixin;

import dev.manyrandomcompats.compat.mowziesmobs_accessories.MowzieMaskBridge;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Los umvuthanas Minion solo comercian con quien lleva una máscara en la cabeza (player.getItemBySlot(HEAD)).
 * Aquí, si en la cabeza no hay máscara pero sí una en el slot Face, se les da esa. Opcional: sin Mowzie's Mobs no se aplica.
 */
@Pseudo
@Mixin(targets = "com.bobmowzie.mowziesmobs.server.entity.umvuthana.EntityUmvuthanaMinion", remap = false)
public abstract class MowzieMinionTradeMixin {

    @Redirect(method = "canTradeWith",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            require = 0, remap = false)
    private ItemStack manyrandomcompats$headOrFaceMask(Player player, EquipmentSlot slot) {
        return MowzieMaskBridge.headOrFaceMask(player, slot);
    }
}
