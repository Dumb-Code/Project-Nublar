package net.dumbcode.projectnublar.worldgen.placement;

import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.PlacementModifierInit;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Stateless uniform placement inside the inclusive configured fossil column. Amber ore generates
 * at this height. A fossil vein try reads its biome group here, then picks its own height in its
 * species' depth band (D542).
 */
public final class FossilColumnPlacement extends PlacementModifier {
    public static final FossilColumnPlacement INSTANCE = new FossilColumnPlacement();
    public static final MapCodec<FossilColumnPlacement> CODEC = MapCodec.unit(INSTANCE);

    private FossilColumnPlacement() {
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random,
                                         BlockPos pos) {
        int bottom = NublarConfig.fossilColumnBottomY();
        int top = NublarConfig.fossilColumnTopY();
        return bottom > top ? Stream.empty()
                : Stream.of(pos.atY(random.nextIntBetweenInclusive(bottom, top)));
    }

    @Override
    public PlacementModifierType<?> type() {
        return PlacementModifierInit.FOSSIL_COLUMN.get();
    }
}
