package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.entity.dinosaur.LeafShapes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;

/**
 * The GameTest environment of a test that moves the world border or turns the leaf rule off ({@code
 * projectnublar:world_state}). Its teardown puts both back when the batch ends, whether the test
 * passed, failed, timed out or was stopped. So neither reaches another batch.
 *
 * <p>Such a test calls {@link #require} first. Each environment needs its own instance, because a
 * registry refuses one value under two keys; so this is a class and no record, whose instances
 * would be equal. {@link GameTestInit} registers its type.
 */
public final class WorldStateTestEnvironment
        implements TestEnvironmentDefinition<WorldStateTestEnvironment.Border> {
    /** The codec of the type {@code projectnublar:world_state}; it has no settings. */
    static final MapCodec<WorldStateTestEnvironment> CODEC =
            MapCodec.unit(WorldStateTestEnvironment::new);

    private static final String REFUSAL =
            "This test changes the world outside its arena. It runs only on the GameTest server.";

    /** Whether a batch with such an environment runs now. Batches run one after the other. */
    private static boolean active;

    /** Makes a world state environment definition; it has no settings. */
    public WorldStateTestEnvironment() {}

    /**
     * Fails the test at once, before it changes anything, when players can use its server, or when
     * its environment would not put the change back. Call it as the first statement.
     */
    static void require(GameTestHelper helper) {
        requireTestServer(helper);
        helper.assertTrue(
                active,
                "This test needs an environment that puts the world back: add its key to"
                        + " ModGameTestProvider.WORLD_STATE_ENVIRONMENTS.");
    }

    /**
     * Fails the test at once when players can use its server. For a test that changes the world
     * outside its arena and puts it back in the same tick.
     */
    static void requireTestServer(GameTestHelper helper) {
        if (!SpeciesRecordSwap.allowedOn(helper.getLevel().getServer().getClass())) {
            helper.fail(REFUSAL);
        }
    }

    /** Returns the world border at the start of the batch; it changes nothing. */
    @Override
    public Border setup(ServerLevel level) {
        active = true;
        return Border.of(level.getWorldBorder());
    }

    /**
     * Puts the leaf rule and the border back. It does not touch a border that no test has moved: in
     * a normal world that one can be on its way to another size.
     */
    @Override
    public void teardown(ServerLevel level, Border start) {
        active = false;
        LeafShapes.switchRule(true);
        LeafShapes.count(false);
        WorldBorder border = level.getWorldBorder();
        if (!Border.of(border).equals(start)) {
            border.setCenter(start.middleX(), start.middleZ());
            border.setSize(start.size());
        }
    }

    @Override
    public MapCodec<WorldStateTestEnvironment> codec() {
        return CODEC;
    }

    /**
     * The place of a world border.
     *
     * @param middleX the x of its middle
     * @param middleZ the z of its middle
     * @param size the size to which it goes, in blocks; one that stands has it already
     */
    public record Border(double middleX, double middleZ, double size) {
        private static Border of(WorldBorder border) {
            return new Border(border.getCenterX(), border.getCenterZ(), border.getLerpTarget());
        }
    }
}
