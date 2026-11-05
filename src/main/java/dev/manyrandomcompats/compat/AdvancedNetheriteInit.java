package dev.manyrandomcompats.compat;

import com.autovw.advancednetherite.core.ModItems;

/**
 * Inicializa de forma segura las clases estáticas de Advanced Netherite 2.3.1.
 *
 * AN tiene una dependencia circular de inicialización estática (ModToolTiers <-> ModItems, y
 * ModArmorMaterials <-> ModItems): ModItems debe inicializarse PRIMERO. Pero ModItems construye
 * objetos Item, y Minecraft solo permite crear un Item mientras los registros están descongelados,
 * es decir, durante el RegisterEvent. Si se inicializa en el constructor del mod (como hacía la
 * versión 1.0.0 con un campo estático), el juego se cae con "Registry is already frozen".
 *
 * Por eso esto se llama SIEMPRE desde dentro de los suppliers de registro (nunca desde un
 * inicializador estático ni desde el constructor del mod). Es idempotente y barato.
 * Solo se debe cargar esta clase si Advanced Netherite está instalado.
 */
public final class AdvancedNetheriteInit {
    private AdvancedNetheriteInit() {}

    public static void ensure() {
        // Leer un campo estático de ModItems (el lingote se declara antes que las herramientas)
        // fuerza el orden seguro: lingotes -> armaduras -> herramientas.
        @SuppressWarnings("unused")
        Object forceInit = ModItems.NETHERITE_IRON_INGOT;
    }
}
