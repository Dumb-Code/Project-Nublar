package net.dumbcode.projectnublar;

import java.util.function.BiPredicate;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * The block break event of NeoForge for the vehicles' GameTest ({@code
 * VehicleTerrainGameTests.BreakEvent}).
 */
final class NeoForgeBreakEvent {
    private NeoForgeBreakEvent() {
        throw new AssertionError("No instances");
    }

    static Runnable listen(BiPredicate<Player, BlockPos> refuses) {
        Consumer<BreakBlockEvent> listener =
                event -> {
                    if (refuses.test(event.getPlayer(), event.getPos())) {
                        event.setCanceled(true);
                    }
                };
        NeoForge.EVENT_BUS.addListener(BreakBlockEvent.class, listener);
        return () -> NeoForge.EVENT_BUS.unregister(listener);
    }
}
