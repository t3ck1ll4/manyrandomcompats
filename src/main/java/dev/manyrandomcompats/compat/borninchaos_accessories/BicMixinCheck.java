package dev.manyrandomcompats.compat.borninchaos_accessories;

import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Diagnóstico: al arrancar escribe en el log si los mixins de Born In Chaos se aplicaron a cada procedimiento.
 * Busca en latest.log "ManyRandomCompats/BicMixinCheck". Un método fusionado con "manyrandomcompats$" en
 * el nombre significa que el mixin se aplicó a esa clase.
 */
final class BicMixinCheck {
    private BicMixinCheck() {}

    private static final Logger LOGGER = LoggerFactory.getLogger("ManyRandomCompats/BicMixinCheck");
    private static final String PROCEDURES = "net.mcreator.borninchaosv.procedures.";

    private static final String[] TARGETS = {
            "LordPumpkinheadsHatKazhdyiTikDliaShliemaProcedure", "LordPumpkinheadsHatHitProcedure", "PumpkinPistolshotProcedure",
            "PumpkinPistolHitProcedure", "BurningoutthesoulProcedure", "PumpkinStaffSirHitProcedure", "PumpkinBlockHitProcedure",
            "PumpkinLordPistolHitProcedure", "SoulStratificationKazhdyiTikVoVriemiaEffiektaProcedure",
            "PumpkinLordPistolBlockHitProcedure", "PumpkinStaffAtacProcedure", "PumpkinStaffKoghdaSnariadPopadaietVSushchnostProcedure",
            "KillerRabbitEarsKazhdyiTikDliaShliemaProcedure", "MissionaryHatpProcedure",
            "StaffoftheSummonerPriShchielchkiePravoiKnopkoiMyshiNaBlokieProcedure", "LunarSpruceCowboyPProcedure",
            "DeathTotemKoghdaPriedmietNakhoditsiaVRukieProcedure"
    };

    static void run() {
        for (String name : TARGETS) {
            try {
                Class<?> clazz = Class.forName(PROCEDURES + name);
                boolean applied = Arrays.stream(clazz.getDeclaredMethods()).anyMatch(m -> m.getName().contains("manyrandomcompats$"));
                LOGGER.info("{}: mixin {}", name, applied ? "APLICADO" : "NO aplicado");
            } catch (Throwable t) {
                LOGGER.info("{}: no se pudo cargar ({})", name, t.toString());
            }
        }
    }
}
