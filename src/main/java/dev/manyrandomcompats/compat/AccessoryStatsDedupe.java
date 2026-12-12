package dev.manyrandomcompats.compat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Evita que las stats de armadura / tenacidad / resistencia al empuje salgan repetidas en el tooltip de los
 * items de armadura que este mod convierte en accesorios (elytras y sombreros).
 *
 * - {@link #firstTime}: al construir los modificadores, ignora uno si ya se añadió otro igual
 *   (mismo atributo, misma cantidad y misma operación).
 * - {@link #register}: red de seguridad solo visual (cliente): quita del tooltip las líneas de atributos
 *   repetidas en los items indicados, después de que Accessories y los demás mods hayan escrito el suyo.
 *
 * No importa clases de otros mods: solo Minecraft y NeoForge.
 */
public final class AccessoryStatsDedupe {
    private AccessoryStatsDedupe() {}

    /** Líneas de atributo: "+7.83 Armor [+7.83]", "+50% Knockback Resistance", "-2 Attack Speed", "= 8 Armor"... */
    private static final Pattern ATTRIBUTE_LINE = Pattern.compile("^[+\\-=]\\s?\\d.*");

    private static final Set<String> TOOLTIP_ITEMS = new HashSet<>();
    private static boolean listenerRegistered = false;

    /** true la primera vez que se ve esta combinación atributo + cantidad + operación; false si es repetida. */
    public static boolean firstTime(Set<String> seen, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        String key = attribute.getRegisteredName() + "|" + Double.doubleToLongBits(amount) + "|" + operation.name();
        return seen.add(key);
    }

    /** Cliente: registra los ids de item (ej. "betterend:elytra_armored") a los que limpiar el tooltip. */
    public static synchronized void register(String... itemIds) {
        TOOLTIP_ITEMS.addAll(List.of(itemIds));
        if (!listenerRegistered) {
            listenerRegistered = true;
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AccessoryStatsDedupe::onTooltip);
        }
    }

    private static void onTooltip(ItemTooltipEvent event) {
        String id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString();
        if (!TOOLTIP_ITEMS.contains(id)) {
            return;
        }
        List<Component> lines = event.getToolTip();
        Set<String> seenAttributeLines = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            String text = lines.get(i).getString().trim();
            if (ATTRIBUTE_LINE.matcher(text).matches() && !seenAttributeLines.add(text)) {
                lines.remove(i--);
            }
        }
    }
}
