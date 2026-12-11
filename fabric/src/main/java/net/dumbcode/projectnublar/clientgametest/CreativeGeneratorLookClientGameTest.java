package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.generator;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Baked Creative Generator cube with the legacy textures.
 *
 * <p>{@code f111_p06_north}: the Creative Generator's north/front face, west face and top. {@code
 * f111_p06_south}: the south/back face, east face and top of the same cube are clear of the hover
 * box. The model has five distinct textures across its six faces, including the shared south and
 * bottom texture.
 *
 * <p>Both views aim at the floor beside the cube, so the cube's hover box never shows.
 *
 * <p>Golden templates: each picture compares the cube and the floor around it. The hand, which
 * sways after the turn, and the far floor edge are left out.
 */
public final class CreativeGeneratorLookClientGameTest implements FabricClientGameTest {
    private static final BlockPos GENERATOR = Fixture.MASTER;
    // The flight that Scene.view turns on widens the field of view by half the remaining step
    // each tick. Every compared frame comes some ticks after the capture, so the view must settle.
    private static final int FOV_SETTLE_TICKS = 10;
    private static final int REBUILD_TIMEOUT_TICKS = 100;
    private static final Region NORTH_CUBE = new Region(340, 90, 260, 220);
    private static final Region SOUTH_CUBE = new Region(330, 90, 260, 220);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            // The view settles before the cube lands, so its section is the only one to rebuild.
            scene.view(2.5, -59, -2.5, 4.5, -60, -0.5);
            context.waitTicks(FOV_SETTLE_TICKS);
            placeDrawnCube(scene);
            context.waitFor(client ->
                    GeneratorLookClientGameTest.targets(client, GENERATOR.north().below())
                            && GeneratorHoverClientGameTest.hudText(client).isEmpty());
            context.runOnClient(CreativeGeneratorLookClientGameTest::requireCube);
            ClientGameTestScreenshots.captureAndCompare(
                    context, "f111_p06_north", NORTH_CUBE, List.of());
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

    /**
     * Places the cube and waits until its section has a new compiled mesh, so the cube is drawn.
     * The dispatcher's empty queue alone does not prove it: a section leaves the queue when its
     * compile starts, and a changed block is queued only by a later frame.
     */
    private static void placeDrawnCube(Scene scene) {
        scene.world.getConnection().waitForChunksRender();
        SectionMesh before =
                scene.context.computeOnClient(client -> {
                    var section = section(client);
                    require(section != null, "No render section holds " + GENERATOR);
                    return section.getSectionMesh();
                });
        scene.place(GENERATOR, BlockInit.CREATIVE_GENERATOR.get());
        scene.world.getConnection().waitForClientboundPackets();
        try {
            scene.context.waitFor(
                    client -> {
                        var section = section(client);
                        if (section == null) {
                            return false;
                        }
                        SectionMesh mesh = section.getSectionMesh();
                        return client.level
                                        .getBlockState(GENERATOR)
                                        .is(BlockInit.CREATIVE_GENERATOR.get())
                                && mesh != before
                                && mesh != CompiledSectionMesh.UNCOMPILED
                                && client.levelRenderer.hasRenderedAllSections();
                    },
                    REBUILD_TIMEOUT_TICKS);
        } catch (AssertionError timeout) {
            throw new IllegalStateException(
                    "The section of the Creative Generator at "
                            + GENERATOR
                            + " was not rebuilt within "
                            + REBUILD_TIMEOUT_TICKS
                            + " ticks of its placement",
                    timeout);
        }
    }

    private static @Nullable SectionRenderDispatcher.RenderSection section(Minecraft client) {
        var viewArea = client.levelRenderer.viewArea();
        return viewArea == null ? null : viewArea.getRenderSectionAt(GENERATOR);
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
