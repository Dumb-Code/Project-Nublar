package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.generator;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/**
 * Baked Creative Generator cube with the legacy textures.
 *
 * <p>{@code f111_p06_north}: the Creative Generator's north/front face, west face and top. {@code
 * f111_p06_south}: the south/back face, east face and top of the same cube are clear of the hover
 * box. The model has five distinct textures across its six faces, including the shared south and
 * bottom texture.
 *
 * <p>Golden template: the south picture compares the cube and the floor around it. The hand, which
 * sways after the turn, and the far floor edge are left out. The north picture stays with the
 * judges: its crosshair rests on the cube, so the hover box covers the cube once the view settles.
 */
public final class CreativeGeneratorLookClientGameTest implements FabricClientGameTest {
    private static final BlockPos GENERATOR = Fixture.MASTER;
    // The flight that Scene.view turns on widens the field of view by half the remaining step
    // each tick. Every compared frame comes some ticks after the capture, so the view must settle.
    private static final int FOV_SETTLE_TICKS = 10;
    private static final Region SOUTH_CUBE = new Region(330, 90, 260, 220);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            scene.place(GENERATOR, BlockInit.CREATIVE_GENERATOR.get());
            scene.view(2.5, -59, -2.5, 4.5, -59.5, 0.5);
            context.runOnClient(CreativeGeneratorLookClientGameTest::requireCube);
            scene.capture("f111_p06_north");
            scene.view(6.5, -59, 3.5, 4.5, -60, 1.5);
            context.waitFor(client ->
                    GeneratorLookClientGameTest.targets(client, GENERATOR.south().below())
                            && GeneratorHoverClientGameTest.hudText(client).isEmpty());
            context.waitTicks(FOV_SETTLE_TICKS);
            context.runOnClient(CreativeGeneratorLookClientGameTest::requireCube);
            ClientGameTestScreenshots.captureAndCompare(
                    context, "f111_p06_south", SOUTH_CUBE, List.of());
        }
    }

    private static void requireCube(Minecraft client) {
        var state = client.level.getBlockState(GENERATOR);
        require(
                state.is(BlockInit.CREATIVE_GENERATOR.get()),
                "The Creative Generator is missing at " + GENERATOR);
        generator(client.level, GENERATOR);
        GeneratorLookClientGameTest.requireInView(client, GENERATOR);
        require(
                GeneratorLookClientGameTest.requireTexturedModel(client, GENERATOR).size() == 5,
                "Expected five different Creative Generator face textures");
        var model = client.getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(state.getSeed(GENERATOR)), parts);
        for (Direction face : Direction.values()) {
            String texture =
                    switch (face) {
                        case DOWN, SOUTH -> "bottom";
                        case EAST -> "left";
                        case NORTH -> "front";
                        case UP -> "top";
                        case WEST -> "right";
                    };
            long matching =
                    parts.stream()
                            .flatMap(part -> part.getQuads(face).stream())
                            .filter(quad ->
                                    quad.materialInfo()
                                            .sprite()
                                            .contents()
                                            .name()
                                            .equals(
                                                    Constants.modLoc(
                                                            "block/coal_generator_" + texture)))
                            .count();
            require(matching == 1, "Expected the legacy " + texture + " texture on " + face);
        }
    }
}
