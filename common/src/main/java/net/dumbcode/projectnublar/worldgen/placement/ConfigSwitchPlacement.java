package net.dumbcode.projectnublar.worldgen.placement;

import com.mojang.serialization.MapCodec;
import java.util.Objects;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.PlacementModifierInit;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Stops a placed feature while its worldgen switch is off (engineering backlog M0.B00 "Worldgen
 * switches"), type {@code projectnublar:config_switch}, one field {@code switch}: the key under
 * {@code worldgen} in {@link NublarConfig#COMMON_FILE}. When {@link NublarConfig#worldgenSwitch}
 * is {@code false} it gives no position, else it passes its position on. It goes first in a
 * placed feature, so an off switch skips the other modifiers too.
 *
 * <p>The switch is read at each placement, so a change applies to the chunks that generate after
 * it. Chunks that generated before keep their blocks.
 *
 * <p>Immutable. Worldgen calls it on worker threads, in parallel; it reads only its final field
 * and the config, which is safe there.
 */
public final class ConfigSwitchPlacement extends PlacementModifier {
    /** The one field, {@code switch}: a non-empty switch name. */
    public static final MapCodec<ConfigSwitchPlacement> CODEC =
            ExtraCodecs.NON_EMPTY_STRING.fieldOf("switch")
                    .xmap(ConfigSwitchPlacement::new, placement -> placement.switchName);

    private final String switchName;

    private ConfigSwitchPlacement(String switchName) {
        this.switchName = switchName;
    }

    /**
     * Returns the modifier for one worldgen switch.
     *
     * @param switchName the key under {@code worldgen}, for example
     *                   {@link NublarConfig#FOSSIL_ORE_SWITCH}
     * @return the modifier
     * @throws IllegalArgumentException if {@code switchName} is empty
     * @throws NullPointerException     if {@code switchName} is null
     */
    public static ConfigSwitchPlacement of(String switchName) {
        Objects.requireNonNull(switchName, "switchName");
        if (switchName.isEmpty()) {
            throw new IllegalArgumentException("The worldgen switch name is empty");
        }
        return new ConfigSwitchPlacement(switchName);
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random,
                                         BlockPos origin) {
        return positions(NublarConfig.worldgenSwitch(switchName), origin);
    }

    /** No position when the switch is off, else {@code origin}. Package-private for tests. */
    static Stream<BlockPos> positions(boolean on, BlockPos origin) {
        return on ? Stream.of(origin) : Stream.empty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return PlacementModifierInit.CONFIG_SWITCH.get();
    }
}
