package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F2.1A: the player places an egg with a right-click, and the animal from it grows up. When it is
 * adult, his screen shows the toast of the advancement.
 *
 * <ul>
 *   <li>{@code raised_toast_made}: an adult Velociraptor on the floor and, at the top right of the
 *       screen, the advancement toast: a picture of a stone fossil and "Advancement Made!".
 *   <li>{@code raised_toast_title}: the same a moment later; the toast now reads "Velociraptor,
 *       raised to adult", all of it inside the toast.
 * </ul>
 */
public final class RaisedToAdultClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1260, 720, 3);
    private static final BlockPos FLOOR = BlockPos.containing(StillAnimalScene.SPOT).below();
    private static final Vec3 PLACE_FEET = StillAnimalScene.SPOT.add(0, 0, -3);

    private static final String MADE = "Advancement Made!";
    private static final String TITLE = "Velociraptor, raised to adult";

    /** Vanilla counts a toast in real time: it slides in for 0.6 s and stays for 5 s. */
    private static final long TOAST_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(6);

    /** A toast is in its place after 0.6 s, and changes its text 1.5 s later. */
    private static final long SLIDE_NANOS = TimeUnit.MILLISECONDS.toNanos(1_000);

    /** The text of a toast fades in for 0.3 s. */
    private static final long FADE_NANOS = TimeUnit.MILLISECONDS.toNanos(500);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.eggs.narrowView()) {
                raise(scene);
            }
        }
    }

    private static void raise(StillAnimalScene scene) {
        Egg egg = placeByHand(scene);
        UUID animal = scene.eggs.hatch(egg);
        scene.change(animal, young -> young.setNoAi(true));
        // The open shell would hide its feet.
        scene.eggs.context.waitFor(
                client ->
                        client.level.getEntity(egg.id()) == null
                                && client.level
                                        .getEntitiesOfClass(
                                                EggShellEntity.class,
                                                AABB.ofSize(StillAnimalScene.SPOT, 8, 8, 8))
                                        .isEmpty(),
                EggOpening.LIFE_TICKS + 40);
        // Above three quarters it is adult.
        scene.change(animal, young -> young.setGrowthFraction(0.74));
        // A clone rolls its own size.
        scene.awaitHeight(
                animal,
                scene.eggs.onServer(
                        level -> (double) EggScene.dinosaur(level, animal).getBbHeight()));
        scene.eggs.input.gameMode(GameType.SPECTATOR);
        Vec3 feet = scene.onClient(animal, (client, young) -> young.position());
        AABB body = Body.VELOCIRAPTOR.sideView(feet, 1);
        scene.look(new AABB(body.minX, body.minY, body.minZ, body.maxX, body.maxY + 1, body.maxZ));
        String early = toastText(scene);
        require(
                !early.contains("raised") && !early.contains(MADE),
                "The toast shows for a young animal: " + early);
        scene.eggs.context.runOnClient(client -> client.gui.toastManager().clear());

        scene.change(animal, young -> young.setGrowthFraction(1));
        awaitToast(scene, MADE);
        waitNanos(scene, SLIDE_NANOS);
        picture(scene, "raised_toast_made", MADE);
        awaitToast(scene, TITLE);
        waitNanos(scene, FADE_NANOS);
        ClientGameTestScreenshots.requireEntityInView(
                scene.eggs.context, animal, "raised_toast_title");
        picture(scene, "raised_toast_title", TITLE);
    }

    /** Places an egg with a right-click on the floor; returns it. */
    private static Egg placeByHand(StillAnimalScene scene) {
        Species species = Species.VELOCIRAPTOR;
        scene.eggs.input.gameMode(GameType.CREATIVE);
        scene.eggs.input.give(Map.of(0, species.stack(GenderChoice.FEMALE)));
        scene.eggs.input.select(0);
        scene.eggs.input.useOn(PLACE_FEET, FLOOR, Direction.UP);
        UUID id =
                scene.eggs.onServer(level -> {
                    List<? extends Entity> placed =
                            level.getEntities(EntityInit.PLACED_EGG.get(), Entity::isAlive);
                    require(placed.size() == 1, "The right-click placed " + placed);
                    return placed.getFirst().getUUID();
                });
        return scene.eggs.await(id, species);
    }

    private static void awaitToast(StillAnimalScene scene, String text) {
        long start = System.nanoTime();
        String shown = "";
        while (System.nanoTime() - start < TOAST_TIMEOUT_NANOS) {
            shown = toastText(scene);
            if (shown.contains(text)) {
                return;
            }
            scene.eggs.context.waitTick();
        }
        throw new IllegalStateException("The toast shows \"" + shown + "\", not " + text);
    }

    /** Takes a picture whose toast still shows this text after it. */
    private static void picture(StillAnimalScene scene, String name, String text) {
        scene.picture(name);
        String shown = toastText(scene);
        require(shown.contains(text), name + " was late: the toast shows \"" + shown + "\"");
    }

    private static void waitNanos(StillAnimalScene scene, long nanos) {
        long start = System.nanoTime();
        while (System.nanoTime() - start < nanos) {
            scene.eggs.context.waitTick();
        }
    }

    /** Returns the text of the toasts in this frame, its lines joined by a space. */
    private static String toastText(StillAnimalScene scene) {
        return scene.eggs.context.computeOnClient(RaisedToAdultClientGameTest::toastText);
    }

    private static String toastText(Minecraft client) {
        GuiRenderState state = new GuiRenderState();
        client.gui.toastManager().extractRenderState(new GuiGraphicsExtractor(client, state, 0, 0));
        return String.join(
                " ", GuiProbe.text(state).stream().map(GuiProbe.DrawnText::value).toList());
    }
}
