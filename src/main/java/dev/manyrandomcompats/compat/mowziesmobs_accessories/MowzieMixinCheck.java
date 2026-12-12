package dev.manyrandomcompats.compat.mowziesmobs_accessories;

import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Diagnóstico: al arrancar escribe en el log si los mixins de Mowzie's Mobs se aplicaron a cada clase.
 * Busca en latest.log "ManyRandomCompats/MowzieMixinCheck". Un método fusionado con "manyrandomcompats$"
 * en el nombre significa que el mixin se aplicó a esa clase.
 */
final class MowzieMixinCheck {
    private MowzieMixinCheck() {}

    private static final Logger LOGGER = LoggerFactory.getLogger("ManyRandomCompats/MowzieMixinCheck");
    private static final String BASE = "com.bobmowzie.mowziesmobs.server.";

    private static final String[] TARGETS = {
            "item.ItemUmvuthanaMask", "entity.umvuthana.EntityUmvuthana", "entity.umvuthana.EntityUmvuthanaCrane",
            "entity.umvuthana.EntityUmvuthanaMinion", "entity.umvuthana.EntityUmvuthi"
    };

    static void run() {
        for (String name : TARGETS) {
            try {
                Class<?> clazz = Class.forName(BASE + name);
                boolean applied = Arrays.stream(clazz.getDeclaredMethods()).anyMatch(m -> m.getName().contains("manyrandomcompats$"));
                LOGGER.info("{}: mixin {}", name, applied ? "APLICADO" : "NO aplicado");
            } catch (Throwable t) {
                LOGGER.info("{}: no se pudo cargar ({})", name, t.toString());
            }
        }
    }
}
