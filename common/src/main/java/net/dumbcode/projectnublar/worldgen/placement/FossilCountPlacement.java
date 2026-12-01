package net.dumbcode.projectnublar.worldgen.placement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.dumbcode.projectnublar.api.fossil.FossilRarity;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.PlacementModifierInit;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.placement.RepeatingPlacement;

/** Immutable per-chunk attempt count with stochastic rounding. */
public final class FossilCountPlacement extends RepeatingPlacement {
    public static final MapCodec<FossilCountPlacement> CODEC = RecordCodecBuilder.mapCodec(i ->
            i.group(ExtraCodecs.NON_EMPTY_STRING.fieldOf("key").forGetter(p -> p.key),
                    Codec.BOOL.fieldOf("scaled_by_period_rarity").forGetter(p -> p.scaled))
                    .apply(i, FossilCountPlacement::new));

    private final String key;
    private final boolean scaled;

    /** Selects the ore rarity setting and whether the maximum period rarity scales it. */
    public FossilCountPlacement(String key, boolean scaledByPeriodRarity) {
        this.key = key;
        scaled = scaledByPeriodRarity;
    }

    @Override
    protected int count(RandomSource random, BlockPos pos) {
        double expected = NublarConfig.oreRarity(key)
                * (scaled ? FossilTable.current().maxPeriodRarity() : 1);
        return FossilRarity.wholeAttempts(expected, random.nextDouble());
    }

    @Override
    public PlacementModifierType<?> type() {
        return PlacementModifierInit.FOSSIL_COUNT.get();
    }
}
