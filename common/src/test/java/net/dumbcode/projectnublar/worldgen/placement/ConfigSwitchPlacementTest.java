package net.dumbcode.projectnublar.worldgen.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The worldgen switch placement modifier, {@code projectnublar:config_switch} (engineering backlog
 * M0.B00 "Worldgen switches"): its one {@code switch} field, and the positions it passes on. In
 * the modifier's own package, for its package-private {@code positions}.
 */
class ConfigSwitchPlacementTest {
    private static final BlockPos ORIGIN = new BlockPos(16, 40, -32);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void codecRoundTrip() {
        Codec<ConfigSwitchPlacement> codec = ConfigSwitchPlacement.CODEC.codec();
        JsonElement json = codec.encodeStart(JsonOps.INSTANCE,
                ConfigSwitchPlacement.of(NublarConfig.FOSSIL_ORE_SWITCH)).getOrThrow();
        JsonObject expected = new JsonObject();
        expected.addProperty("switch", NublarConfig.FOSSIL_ORE_SWITCH);
        assertEquals(expected, json);

        ConfigSwitchPlacement decoded = codec.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(json, codec.encodeStart(JsonOps.INSTANCE, decoded).getOrThrow());
    }

    @Test
    void anEmptySwitchNameDoesNotDecode() {
        JsonObject json = new JsonObject();
        json.addProperty("switch", "");

        assertTrue(ConfigSwitchPlacement.CODEC.codec().parse(JsonOps.INSTANCE, json).isError());
    }

    @Test
    void aFalseSwitchGivesNoPositions() {
        assertEquals(List.of(), ConfigSwitchPlacement.positions(false, ORIGIN).toList());
    }

    @Test
    void aTrueSwitchKeepsThePosition() {
        assertEquals(List.of(ORIGIN), ConfigSwitchPlacement.positions(true, ORIGIN).toList());
    }

    @Test
    void theFossilOreSwitchOffInTheFileGivesNoPositions() {
        assertEquals(List.of(), positionsWithFossilOre(false));
    }

    @Test
    void theFossilOreSwitchOnInTheFileKeepsThePosition() {
        assertEquals(List.of(ORIGIN), positionsWithFossilOre(true));
    }

    /**
     * The positions of the fossil ore modifier with {@code worldgen.fossil_ore} at {@code on} in
     * a loaded common file. The modifier reads neither the context nor the random source, so the
     * context is null: a real one needs a level.
     */
    private static List<BlockPos> positionsWithFossilOre(boolean on) {
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.COMMON_SPEC.correct(file);
        file.set("worldgen." + NublarConfig.FOSSIL_ORE_SWITCH, on);
        NublarConfig.COMMON_SPEC.acceptConfig(new InMemoryConfig(file));
        try {
            return ConfigSwitchPlacement.of(NublarConfig.FOSSIL_ORE_SWITCH)
                    .getPositions(null, RandomSource.create(0L), ORIGIN).toList();
        } finally {
            NublarConfig.COMMON_SPEC.acceptConfig(null);
        }
    }
}
