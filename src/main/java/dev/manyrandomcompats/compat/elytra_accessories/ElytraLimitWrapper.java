package dev.manyrandomcompats.compat.elytra_accessories;

import dev.manyrandomcompats.compat.headgear.HeadgearRules;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.slot.SlotReference;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Accessorify solo considera "elytra" a lo que es ElytraItem, así que con una elytra de Better End equipada
 * dejaba poner además la vanilla. Se envuelve el accesorio de la elytra vanilla (el de Accessorify) para que
 * su canEquip también tenga en cuenta las elytras de este módulo. Todo lo demás se delega tal cual.
 */
final class ElytraLimitWrapper {
    private ElytraLimitWrapper() {}

    static void install() {
        Accessory existing = AccessoriesAPI.getAccessory(Items.ELYTRA);
        if (existing == null || Proxy.isProxyClass(existing.getClass())) {
            return;
        }
        Accessory wrapped = (Accessory) Proxy.newProxyInstance(Accessory.class.getClassLoader(),
                new Class<?>[]{Accessory.class}, (proxy, method, args) -> {
                    if (method.getName().equals("canEquip") && args != null && args.length == 2
                            && args[0] instanceof ItemStack stack && args[1] instanceof SlotReference reference) {
                        // Se sustituye el canEquip de Accessorify: el suyo no deja cambiar la elytra vanilla por otra
                        // elytra que ya esté en el mismo slot de Cape. Aquí: solo una elytra a la vez (en otro slot)
                        // y sin chocar con la elytra del slot vanilla (ver HeadgearRules).
                        return CapeElytraAccessory.canEquipSingleElytra(stack, reference) && HeadgearRules.allows(stack, reference);
                    }
                    try {
                        return method.invoke(existing, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        AccessoriesAPI.registerAccessory(Items.ELYTRA, wrapped);
    }
}
