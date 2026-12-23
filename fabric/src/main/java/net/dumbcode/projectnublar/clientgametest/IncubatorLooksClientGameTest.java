package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.BASE_TICKS;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.CLOSED;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.ORIGIN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.SIDES;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.TIMEOUT;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.machine;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.show;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.studio;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** F1.8 I3. Body, port, glass and lamp comparisons and the actual six-row screen on the tower. */
public final class IncubatorLooksClientGameTest implements FabricClientGameTest {
    private static final String SCENE = "F1.8 I3 IncubatorLooksClientGameTest";
    private static final String BODY = "2026-12-08-dyes-incubator.png";
    private static final String GLASS = "2026-12-08-dyes-incubator-glass.png";
    private static final Vec3 COPPER = ORIGIN.add(-0.47, 0.53, 0.947);
    private static final Vec3 FRAME = ORIGIN.add(-0.53, 0.594, 1);
    private static final int PORT_TOLERANCE = 10;
    private static final int FULL = EggPrinterScene.FULL_ENERGY_FE;
    private static final AABB SCREEN = new AABB(0.35, 0.55, 0.13, 0.85, 1.2, 0.38).move(MASTER);
    private static final AABB STAMP = new AABB(-0.58, 1.08, -0.14, -0.1, 1.64, 0.32).move(MASTER);
    private static final AABB GROUND = new AABB(-2, 0, -2, 2, 2.2, 1.5).move(MASTER);
    private static final List<Integer> LIGHTS = List.of(9, 11, 13, 15);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = studio(context, world);
            try (Restore _ = scene.studio(EggPrinterScene.SHEET_WINDOW)) {
                scene.frames.daylight("noon");
                bodies(scene, FULL);
                bodies(scene, 0);
                scene.placeSource();
                glass(scene);
                screens(scene);
                lamps(scene);
            }
        }
    }

    private static void bodies(EggPrinterScene scene, int energy) {
        String look = energy == 0 ? "dark" : "lit";
        List<Path> front = new ArrayList<>();
        List<Path> back = new ArrayList<>();
        for (DyeColor colour : PictureSheet.DYE_ORDER) {
            String name = "f18_i03_body_" + look + "_" + PictureSheet.dyeName(colour);
            show(scene, Bed.LEAVES, new MachineDye(colour, null), energy, 0);
            scene.look(CLOSED, EggPrinterScene.SHEET);
            front.add(scene.picture(name));
            scene.look(CLOSED, EggPrinterScene.BACK);
            back.add(scene.picture(name + "_back"));
            checkPort(scene, back);
        }
        PictureSheet.dyes(BODY, "f18_i03_sheet_body_" + look, front);
    }

    /** Compare like lighting and camera angles, always against the first (undyed) tile. */
    private static void checkPort(EggPrinterScene scene, List<Path> back) {
        var first = Pictures.read(back.getFirst());
        var current = Pictures.read(back.getLast());
        for (Vec3 point : List.of(COPPER, FRAME)) {
            int before = scene.colourAt(first, point);
            int now = scene.colourAt(current, point);
            EggPrinterScene.checkGuessedLimit(
                    SCENE,
                    Difference.distance(before, now) <= PORT_TOLERANCE,
                    back.getLast()
                            + " port at "
                            + point
                            + " changed from "
                            + Integer.toHexString(before)
                            + " to "
                            + Integer.toHexString(now));
        }
    }

    private static void glass(EggPrinterScene scene) {
        List<Path> tiles = new ArrayList<>();
        List<Path> back = new ArrayList<>();
        for (DyeColor colour : PictureSheet.DYE_ORDER) {
            String name = "f18_i03_glass_" + PictureSheet.dyeName(colour);
            show(scene, Bed.THREE, new MachineDye(null, colour), FULL, 0);
            scene.look(CLOSED, EggPrinterScene.SHEET);
            tiles.add(scene.picture(name));
            scene.context.runOnClient(IncubatorLooksClientGameTest::requireEggs);
            IncubatorBuildAndTurnClientGameTest.above(scene, name + "_top", 5.5, 36);
            for (Direction side : SIDES) {
                scene.look(CLOSED, new Vec3(side.getStepX(), 0.08, side.getStepZ()));
                Path view = scene.picture(name + "_" + side.getName());
                if (side == Direction.SOUTH) {
                    back.add(view);
                    checkPort(scene, back);
                }
            }
            if (colour == DyeColor.CYAN) {
                scene.look(STAMP, new Vec3(0, 0.16, -1));
                scene.context.runOnClient(IncubatorLooksClientGameTest::requireEggs);
                scene.picture("f18_i03_stamp_cyan");
            }
        }
        PictureSheet.dyes(GLASS, "f18_i03_sheet_glass", tiles);
    }

    private static void requireEggs(Minecraft client) {
        var sprites = Pictures.submittedItemSprites(client, MASTER);
        for (Species species :
                List.of(Species.VELOCIRAPTOR, Species.TRICERATOPS, Species.GALLIMIMUS)) {
            require(
                    sprites.contains(species.sprite("stamp"))
                            && sprites.contains(species.sprite("shell")),
                    "Missing shell or stamp of " + species + " behind glass, got " + sprites);
        }
    }

    private static void lamps(EggPrinterScene scene) {
        scene.frames.daylight("midnight");
        List<ItemStack> bulbs =
                List.of(
                        ItemStack.EMPTY,
                        new ItemStack(ItemInit.WARM_BULB.get()),
                        new ItemStack(ItemInit.WARMER_BULB.get()),
                        new ItemStack(ItemInit.HOT_BULB.get()));
        show(scene, Bed.LEAVES);
        // The smoke of the power loss before.
        scene.context.waitFor(client -> ProcessorScene.particles(client) == 0, TIMEOUT);
        for (int tier = 0; tier < LIGHTS.size(); tier++) {
            ItemStack bulb = bulbs.get(tier);
            scene.world
                    .getServer()
                    .runOnServer(server ->
                            scene.frames.machine(server).setItem(IncubatorMachine.SLOT_BULB, bulb));
            waitForLight(scene, LIGHTS.get(tier));
            String name = "f18_i03_lamp_" + LIGHTS.get(tier);
            scene.look(CLOSED, new Vec3(-0.3, -0.05, -1));
            scene.picture(name);
            scene.look(GROUND, EggPrinterScene.ABOVE);
            scene.picture(name + "_ground");
        }
    }

    static void waitForLight(EggPrinterScene scene, int light) {
        scene.context.waitFor(
                client ->
                        client.level.getBlockState(MASTER).getLightEmission() == light
                                && client.level.getBrightness(LightLayer.BLOCK, MASTER) == light
                                && client.level.getBrightness(LightLayer.BLOCK, MASTER.north())
                                        == Math.max(0, light - 1),
                TIMEOUT);
        scene.settleChunks();
    }

    private static void screens(EggPrinterScene scene) {
        show(scene, Bed.LEAVES, new MachineDye(DyeColor.LIGHT_BLUE, null), FULL, 0);
        scene.look(SCREEN, new Vec3(0, 0.32, -1));
        scene.picture("f18_i03_royal");
        show(scene, Bed.LEAVES);
        scene.picture("f18_i03_idle");
        show(scene, Bed.SINGLE);
        try (Restore _ = scene.frames.freeze()) {
            RunClock clock = scene.context.computeOnClient(client -> machine(client).clock(0));
            long start = ScreenFrames.runTime(clock, 0);
            try (Restore _ = atStart(scene, start)) {
                progress(scene, clock, 0);
            }
            progress(scene, clock, 50);
            progress(scene, clock, 100);
        }
        fade(scene);
    }

    private static void progress(EggPrinterScene scene, RunClock clock, int percent) {
        Path picture =
                scene.pictureAt("f18_i03_screen_" + percent, ScreenFrames.runTime(clock, percent));
        Rows rows = Rows.read(scene, picture);
        // The six rows fill from below. At half progress only the lower probe is blue.
        boolean upper =
                percent == 100
                        ? rows.upper() >= Pictures.CHANGE
                        : Math.abs(rows.upper()) < Pictures.CHANGE;
        boolean lower =
                percent == 0
                        ? Math.abs(rows.lower()) < Pictures.CHANGE
                        : rows.lower() >= Pictures.CHANGE;
        EggPrinterScene.checkGuessedLimit(SCENE, upper && lower, rows.describe(picture));
    }

    /** The first paid tick already lights one row. Rewind just that tick in the client update. */
    private static Restore atStart(EggPrinterScene scene, long start) {
        CompoundTag original =
                scene.context.computeOnClient(
                        client -> machine(client).getUpdateTag(client.level.registryAccess()));
        CompoundTag zero = original.copy();
        var clock = zero.getCompoundOrEmpty("sync").getListOrEmpty("clocks").getCompoundOrEmpty(0);
        clock.putInt("ticks_at_edge", 0);
        clock.putLong("edge_game_time", start);
        scene.context.runOnClient(client -> {
            readUpdate(client, zero);
            var run = machine(client).clock(0);
            require(run.running() && run.ticksAt(start) == 0, "Cannot show the start of " + run);
        });
        return () -> scene.context.runOnClient(client -> readUpdate(client, original));
    }

    private static void readUpdate(Minecraft client, CompoundTag update) {
        machine(client)
                .loadWithComponents(
                        TagValueInput.create(
                                ProblemReporter.DISCARDING, client.level.registryAccess(), update));
    }

    private static void fade(EggPrinterScene scene) {
        // Leave room for the grace ticks before the fourth row lights.
        show(scene, Bed.SINGLE, MachineDye.NONE, FULL, BASE_TICKS / 2 - 100);
        try (Restore _ = scene.frames.freeze()) {
            scene.removeSource();
            scene.world
                    .getServer()
                    .runOnServer(
                            server -> scene.frames.machine(server).getEnergyStorage().setEnergy(0));
            scene.frames.stepUntil(machine -> !machine.isPowered(), 80, "Power loss");
            long flip =
                    scene.world
                            .getServer()
                            .computeOnServer(
                                    server -> scene.frames.machine(server).powerFlipGameTime());
            scene.frames.awaitFlip(false, flip);
            List<Path> pictures = new ArrayList<>();
            for (int tick : List.of(0, 5, 10)) {
                float light =
                        scene.frames.frame(
                                ScreenFrames.frameTime(flip, tick),
                                (machine, screens) -> screens.housingLight());
                require(
                        switch (tick) {
                            case 0 -> light > 1 - ScreenFrames.TOLERANCE;
                            case 5 -> light > 0 && light < 1;
                            default -> light < ScreenFrames.TOLERANCE;
                        },
                        "Housing light at " + tick + " was " + light);
                pictures.add(scene.pictureAt("f18_i03_fade_" + tick, flip + tick));
            }
            PictureSheet.beside(
                    pictures.getFirst(),
                    "f18_i03_fade",
                    Pictures.read(pictures.getFirst()),
                    Pictures.read(pictures.get(1)),
                    Pictures.read(pictures.getLast()));
            checkRows(scene, pictures);
        }
    }

    /** The upper half must stay unlit while the lower half loses its blue. */
    private static void checkRows(EggPrinterScene scene, List<Path> pictures) {
        int previous = Integer.MAX_VALUE;
        for (Path picture : pictures) {
            Rows rows = Rows.read(scene, picture);
            int upper = rows.upper();
            int lower = rows.lower();
            EggPrinterScene.checkGuessedLimit(
                    SCENE,
                    Math.abs(upper) < Pictures.CHANGE
                            && lower < previous
                            && (picture.equals(pictures.getLast())
                                    ? Math.abs(lower) < Pictures.CHANGE
                                    : lower > 0),
                    rows.describe(picture));
            previous = lower;
        }
    }

    /** Blue minus red on the same two rows throughout progress and the power fade. */
    private record Rows(int upper, int lower) {
        static Rows read(EggPrinterScene scene, Path picture) {
            var image = Pictures.read(picture);
            return new Rows(
                    blue(scene.colourAt(image, ORIGIN.add(0.59, 0.96, 0.27))),
                    blue(scene.colourAt(image, ORIGIN.add(0.59, 0.78, 0.21))));
        }

        private static int blue(int rgb) {
            return (rgb & 255) - ((rgb >> 16) & 255);
        }

        String describe(Path picture) {
            return picture + " blue over red in upper and lower rows " + upper + ", " + lower;
        }
    }
}
