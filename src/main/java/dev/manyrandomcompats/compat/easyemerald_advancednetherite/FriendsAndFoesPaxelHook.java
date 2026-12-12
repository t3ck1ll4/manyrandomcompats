package dev.manyrandomcompats.compat.easyemerald_advancednetherite;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Friends & Foes decide si un item puede raspar/quitar cera a sus bloques (p. ej. el lightning rod)
 * con "item instanceof AxeItem", y el paxel no es un AxeItem. Aquí se replica esa lógica usando
 * SOLO reflexión (sin dependencia de compilación): si Friends & Foes no está instalado o cambia sus
 * clases, simplemente no hace nada y el paxel sigue con su comportamiento normal.
 */
final class FriendsAndFoesPaxelHook {
    private FriendsAndFoesPaxelHook() {}

    private static final String NAMESPACE = "friendsandfoes";
    private static boolean initialized;
    private static boolean available;
    private static Method getPrevious;                 // FriendsAndFoesOxidizable.getPrevious(BlockState)
    private static Supplier<Map<Block, Block>> waxedToUnwaxed; // WaxableBlocksMap.WAXED_TO_UNWAXED_BLOCKS
    private static Method triggerWaxOff;               // AdvancementHelper.triggerWaxOff(Level, ServerPlayer)

    @SuppressWarnings("unchecked")
    private static synchronized void init() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> oxidizable = Class.forName("com.faboslav.friendsandfoes.common.block.FriendsAndFoesOxidizable");
            getPrevious = oxidizable.getMethod("getPrevious", BlockState.class);
            Class<?> waxMap = Class.forName("com.faboslav.friendsandfoes.common.util.WaxableBlocksMap");
            waxedToUnwaxed = (Supplier<Map<Block, Block>>) waxMap.getField("WAXED_TO_UNWAXED_BLOCKS").get(null);
            Class<?> advancements = Class.forName("com.faboslav.friendsandfoes.common.util.AdvancementHelper");
            triggerWaxOff = advancements.getMethod("triggerWaxOff", Level.class, ServerPlayer.class);
            available = true;
        } catch (Throwable ignored) {
            available = false; // Friends & Foes no está o es otra versión: no se hace nada
        }
    }

    /** Devuelve PASS si no aplica (otro bloque, mod ausente, nada que raspar). */
    @SuppressWarnings("unchecked")
    static InteractionResult use(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!NAMESPACE.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace())) {
            return InteractionResult.PASS;
        }
        init();
        if (!available) return InteractionResult.PASS;

        Player player = context.getPlayer();
        try {
            BlockState newState = null;
            SoundEvent sound = null;
            int levelEvent = 0;

            Block unwaxed = waxedToUnwaxed.get().get(state.getBlock());
            if (unwaxed != null) {
                newState = unwaxed.withPropertiesOf(state);
                sound = SoundEvents.AXE_WAX_OFF;
                levelEvent = 3004;
            } else {
                Optional<BlockState> previous = (Optional<BlockState>) getPrevious.invoke(null, state);
                if (previous.isPresent()) {
                    newState = previous.get();
                    sound = SoundEvents.AXE_SCRAPE;
                    levelEvent = 3005;
                }
            }
            if (newState == null) return InteractionResult.PASS;

            ItemStack stack = context.getItemInHand();
            level.playSound(player, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.levelEvent(player, levelEvent, pos, 0);
            if (player instanceof ServerPlayer serverPlayer) {
                CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
                triggerWaxOff.invoke(null, level, serverPlayer);
            }
            level.setBlock(pos, newState, 11);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
            if (player != null) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        } catch (Throwable t) {
            return InteractionResult.PASS;
        }
    }
}
