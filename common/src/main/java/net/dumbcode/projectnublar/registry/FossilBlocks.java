package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredSupplier;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Shared ore registrations, ordered by host stone. */
public final class FossilBlocks {
    private static final Map<FossilBase, DeferredSupplier<Block>> AMBER = registerAmber();

    private FossilBlocks() {
        throw new AssertionError("No instances");
    }

    /** Loads the ore registrations while BlockInit is registering blocks and items. */
    static void init() {
        // Class initialization registers each ore before the deferred registers are submitted.
    }

    private static Map<FossilBase, DeferredSupplier<Block>> registerAmber() {
        var ores = new EnumMap<FossilBase, DeferredSupplier<Block>>(FossilBase.class);
        for (FossilBase base : FossilBase.values()) {
            String id = base.getName() + "_amber_ore";
            ores.put(base, BlockInit.registerBlock(id, ignored -> new AmberOreBlock(
                    BlockBehaviour.Properties.ofLegacyCopy(base.getBlock()).noOcclusion()
                            .setId(BlockInit.blockKey(id)))));
        }
        return Collections.unmodifiableMap(ores);
    }

    /** Returns the registered amber ore for this host stone. */
    public static Block amber(FossilBase base) {
        return AMBER.get(base).get();
    }

    /** Returns all registered amber ores in host stone order. */
    public static List<Block> amberOres() {
        return AMBER.values().stream().map(DeferredSupplier::get).toList();
    }
}
