package net.dumbcode.projectnublar;

import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The block break event of Fabric API for the vehicles' GameTest ({@code
 * VehicleTerrainGameTests.BreakEvent}). Fabric keeps a listener for good, so this one is added with
 * the first test that asks for it, and allows every break while no test listens.
 *
 * <p>Server thread only.
 */
final class FabricBreakEvent {
    private static boolean added;
    private static @Nullable BiPredicate<Player, BlockPos> refuses;

    private FabricBreakEvent() {
        throw new AssertionError("No instances");
    }

    static Runnable listen(BiPredicate<Player, BlockPos> newRefuses) {
        if (!added) {
            added = true;
            PlayerBlockBreakEvents.BEFORE.register(FabricBreakEvent::allows);
        }
        refuses = newRefuses;
        return () -> refuses = null;
    }

    private static boolean allows(
            Level level,
            Player player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity) {
        return refuses == null || !refuses.test(player, pos);
    }
}
