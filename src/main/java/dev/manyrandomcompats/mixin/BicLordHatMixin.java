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
 * Perks del sombrero de Lord Pumpkinhead (resistencia al fuego, armas de calabaza, fuego a quien te ataca...).
 * Los procedimientos de Born In Chaos preguntan "¿qué llevo en la cabeza?"; aquí, si ahí no está el
 * sombrero pero sí en el slot Hat de Accessories, se les da ese. Opcional: sin Born In Chaos no se aplica.
 */
@Pseudo
@Mixin(targets = {
        "net.mcreator.borninchaosv.procedures.LordPumpkinheadsHatKazhdyiTikDliaShliemaProcedure",
        "net.mcreator.borninchaosv.procedures.LordPumpkinheadsHatHitProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinPistolshotProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinPistolHitProcedure",
        "net.mcreator.borninchaosv.procedures.BurningoutthesoulProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinStaffSirHitProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinBlockHitProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinLordPistolHitProcedure",
        "net.mcreator.borninchaosv.procedures.SoulStratificationKazhdyiTikVoVriemiaEffiektaProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinLordPistolBlockHitProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinStaffAtacProcedure",
        "net.mcreator.borninchaosv.procedures.PumpkinStaffKoghdaSnariadPopadaietVSushchnostProcedure"
}, remap = false)
public abstract class BicLordHatMixin {

    @Redirect(method = "execute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;", remap = false),
            require = 0, remap = false)
    private static ItemStack manyrandomcompats$hatFromAccessories(LivingEntity entity, EquipmentSlot slot) {
        return BicAccessoryBridge.headOrHat(entity, slot, "born_in_chaos_v1:lord_pumpkinheads_hat_helmet");
    }
}
