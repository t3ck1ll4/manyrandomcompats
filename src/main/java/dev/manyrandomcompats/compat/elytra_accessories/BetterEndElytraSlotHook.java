package dev.manyrandomcompats.compat.elytra_accessories;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Better End (con BCLib) busca su elytra con BCLElytraUtils.slotProvider:
 * getElytra(LivingEntity, Function&lt;EquipmentSlot, ItemStack&gt;) -> ItemStack. Por defecto solo mira el pecho.
 * BCLib lo usa para el vuelo y Better End para dibujar sus alas (la "pechera" la dibuja la armadura del pecho).
 *
 * Aquí se envuelve el proveedor: se mantiene el comportamiento original (o, si no hay proveedor, la elytra del
 * pecho) y, si ahí no hay una elytra de BCLib, se busca en los accesorios (slot de capa).
 * Todo por reflexión y a prueba de errores: cualquier fallo devuelve el comportamiento por defecto,
 * porque este código se ejecuta en cada render de entidades.
 */
final class BetterEndElytraSlotHook {
    private BetterEndElytraSlotHook() {}

    private static final Logger LOGGER = LoggerFactory.getLogger("ManyRandomCompats/BetterEndElytra");
    private static Class<?> bclElytraItem;

    static void install() {
        try {
            bclElytraItem = Class.forName("org.betterx.bclib.items.elytra.BCLElytraItem");
            Class<?> utils = Class.forName("org.betterx.bclib.items.elytra.BCLElytraUtils");
            Class<?> providerType = Class.forName("org.betterx.bclib.items.elytra.BCLElytraUtils$SlotProvider");
            Field field = utils.getDeclaredField("slotProvider");
            field.setAccessible(true);
            Object original = field.get(null);
            if (original != null && Proxy.isProxyClass(original.getClass())
                    && Proxy.getInvocationHandler(original) instanceof CapeAwareProvider) {
                return; // ya instalado
            }
            Object proxy = Proxy.newProxyInstance(providerType.getClassLoader(), new Class<?>[]{providerType},
                    new CapeAwareProvider(original));
            field.set(null, proxy);
            LOGGER.info("Elytras de Better End habilitadas para el slot de capa de Accessories");
        } catch (Throwable t) {
            LOGGER.warn("No se pudo enganchar BCLElytraUtils.slotProvider; las elytras de Better End seguirán solo en el pecho: {}", t.toString());
        }
    }

    private static boolean isBclElytra(ItemStack stack) {
        return bclElytraItem != null && !stack.isEmpty() && bclElytraItem.isInstance(stack.getItem());
    }

    private record CapeAwareProvider(Object original) implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> "ManyRandomCompats cape-aware elytra slot provider";
                };
            }
            boolean isGetElytra = method.getName().equals("getElytra") && args != null && args.length == 2
                    && args[0] instanceof LivingEntity && args[1] instanceof Function<?, ?>;
            try {
                return isGetElytra ? getElytra(method, args) : delegate(method, args);
            } catch (Throwable t) {
                // Nunca romper el render: comportamiento por defecto (elytra del pecho)
                return isGetElytra ? defaultElytra((LivingEntity) args[0]) : defaultFor(method);
            }
        }

        private Object delegate(Method method, Object[] args) throws Throwable {
            if (original == null) {
                return defaultFor(method);
            }
            try {
                return method.invoke(original, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }

        private ItemStack getElytra(Method method, Object[] args) throws Throwable {
            LivingEntity entity = (LivingEntity) args[0];
            ItemStack result = ItemStack.EMPTY;
            if (original != null) {
                Object value = delegate(method, args);
                if (value instanceof ItemStack stack) {
                    result = stack;
                }
            } else {
                result = entity.getItemBySlot(EquipmentSlot.CHEST);
            }
            if (isBclElytra(result)) {
                return result;
            }
            // El dibujo de las alas en el slot de capa lo hace CapeElytraRenderer: no se le da a la capa de Better End.
            if (!isRenderCall()) {
                ItemStack fromCape = findInAccessories(entity);
                if (!fromCape.isEmpty()) {
                    return fromCape;
                }
            }
            return result;
        }

        private static ItemStack defaultElytra(LivingEntity entity) {
            return entity.getItemBySlot(EquipmentSlot.CHEST);
        }

        private static Object defaultFor(Method method) {
            return method.getReturnType() == ItemStack.class ? ItemStack.EMPTY : null;
        }

        private static boolean isRenderCall() {
            return StackWalker.getInstance().walk(frames ->
                    frames.anyMatch(frame -> frame.getClassName().endsWith("ArmoredElytraLayer")));
        }

        private static ItemStack findInAccessories(LivingEntity entity) {
            AccessoriesCapability capability = AccessoriesCapability.get(entity);
            if (capability == null) {
                return ItemStack.EMPTY;
            }
            SlotEntryReference ref = capability.getFirstEquipped((Predicate<ItemStack>) BetterEndElytraSlotHook::isBclElytra);
            return ref == null ? ItemStack.EMPTY : ref.stack();
        }
    }
}
