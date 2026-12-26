package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.phys.Vec3;

/**
 * A dinosaur does not draw the sides of its boxes that nobody can see. A male and a female of each
 * species stand in a frozen world, and the camera looks at them from four sides and from above.
 * Each view is drawn twice in the same moment, with the hidden sides ({@link
 * DebugFlags#drawHiddenSides}) and without them. The two pictures must be equal, but for a few
 * single pixels: at the rim of a box a near and a far side have the same depth, and either can win.
 */
public final class HiddenSidesClientGameTest implements FabricClientGameTest {
    /** The most pixels that may differ, in a million. */
    private static final int MOST_IN_A_MILLION = 20;

    private static final int SKIN_TICKS = 60;
    private static final int LOOK_TICKS = 5;
    private static final double PAIR_BLOCKS = 4;
    private static final double SPECIES_BLOCKS = 60;

    /** How far away the camera is: farther than the body reaches, or nothing is left out. */
    private static final Map<Body, Double> BLOCKS =
            new EnumMap<>(
                    Map.of(
                            Body.TYRANNOSAURUS, 18.0,
                            Body.VELOCIRAPTOR, 10.0,
                            Body.DILOPHOSAURUS, 13.0,
                            Body.GALLIMIMUS, 12.0,
                            Body.TRICERATOPS, 14.0,
                            Body.BRACHIOSAURUS, 28.0));

    private static final List<Vec3> SIDES =
            List.of(
                    new Vec3(0, 0.2, -1),
                    new Vec3(1, 0.3, 0.2),
                    new Vec3(-0.6, 0.1, 0.8),
                    new Vec3(-0.7, 0.9, -0.4));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = CrowdCostClientGameTest.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.noHud();
                    Restore _ =
                            scene.eggs.processor.window(CrowdCostClientGameTest.LARGE_WINDOW)) {
                double x = 0;
                for (Body body : Body.values()) {
                    compare(scene, body, new Vec3(x, EggScene.FLOOR_Y, 0));
                    x += SPECIES_BLOCKS;
                }
            }
            scene.report();
        } finally {
            DebugFlags.drawHiddenSides = false;
        }
    }

    private static void compare(StillAnimalScene scene, Body body, Vec3 middle) {
        ClientGameTestContext context = scene.eggs.context;
        look(scene, body, middle, SIDES.getFirst());
        List<UUID> pair =
                scene.eggs.onServer(level -> {
                    List<UUID> ids = new ArrayList<>();
                    for (Gender sex : Gender.values()) {
                        double side = sex == Gender.MALE ? PAIR_BLOCKS / 2 : -PAIR_BLOCKS / 2;
                        ids.add(
                                HerdCostCases.addStill(
                                        level,
                                        body,
                                        Crowd.coloured(body, sex, ids.size(), 2),
                                        middle.add(0, 0, side)));
                    }
                    return ids;
                });
        context.waitFor(
                client -> pair.stream().allMatch(id -> client.level.getEntity(id) != null));
        context.waitTicks(SKIN_TICKS);
        scene.eggs.input.command("tick freeze");
        for (int side = 0; side < SIDES.size(); side++) {
            look(scene, body, middle, SIDES.get(side));
            boolean isKnown =
                    context.computeOnClient(client ->
                            pair.stream()
                                    .map(id -> EggScene.dinosaur(client.level, id))
                                    .map(animal -> SkinLooks.skinOf(animal, FrameCount.now()))
                                    .allMatch(skin -> SkinBaker.get().holesOf(skin) != null));
            require(isKnown, body + " has no finished skin yet");

            String name =
                    "hidden_sides_%s_%d".formatted(body.name().toLowerCase(Locale.ROOT), side);
            Path without = picture(context, name + "_without", false);
            Path with = picture(context, name + "_with", true);
            Path again = picture(context, name + "_with_again", true);
            int chance = difference(with, again);
            int found = difference(with, without);
            Constants.LOG.info(
                    "Hidden sides: {} differs in {} pixels; two equal pictures in {}",
                    name,
                    found,
                    chance);
            scene.check(chance == 0, name + ": the world is not still: " + chance);
            long pixels =
                    (long) CrowdCostClientGameTest.LARGE_WINDOW.width()
                            * CrowdCostClientGameTest.LARGE_WINDOW.height();
            scene.check(
                    found <= pixels * MOST_IN_A_MILLION / 1_000_000,
                    name + " differs in " + found + " pixels");
        }
        scene.eggs.input.command("tick unfreeze");
        pair.forEach(scene::discard);
    }

    private static void look(StillAnimalScene scene, Body body, Vec3 middle, Vec3 side) {
        Vec3 target = middle.add(0, body.modelTop / 2, 0);
        Vec3 eye = target.add(side.normalize().scale(BLOCKS.get(body)));
        double eyeHeight =
                scene.eggs.context.computeOnClient(
                        client -> (double) client.player.getEyeHeight());
        scene.eggs.input.stand(eye.subtract(0, eyeHeight, 0), target);
        scene.eggs.world.getConnection().waitForChunksRender(false, 1200);
        scene.eggs.context.waitTicks(LOOK_TICKS);
    }

    private static Path picture(ClientGameTestContext context, String name, boolean drawsAll) {
        context.runOnClient(_ -> DebugFlags.drawHiddenSides = drawsAll);
        return ClientGameTestScreenshots.capture(context, name);
    }

    /** Counts the pixels that differ. */
    private static int difference(Path first, Path second) {
        try {
            var a = ImageIO.read(first.toFile());
            var b = ImageIO.read(second.toFile());
            require(a.getWidth() == b.getWidth(), "The pictures have two sizes");
            int differing = 0;
            for (int y = 0; y < a.getHeight(); y++) {
                for (int x = 0; x < a.getWidth(); x++) {
                    differing += a.getRGB(x, y) == b.getRGB(x, y) ? 0 : 1;
                }
            }
            return differing;
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read a picture", exception);
        }
    }
}
