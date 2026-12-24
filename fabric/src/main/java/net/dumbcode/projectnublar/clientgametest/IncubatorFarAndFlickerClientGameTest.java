package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.FULL_ENERGY_FE;
import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.BASE_TICKS;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.CLOSED;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.ORIGIN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.TIMEOUT;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.await;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.show;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.studio;
import static net.dumbcode.projectnublar.clientgametest.IncubatorLooksClientGameTest.PORT_TOLERANCE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntPredicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.8 checklist lines F2, F1 (the vents), E3 and F6: dyes and a wet sponge by hand, the blue
 * screen in a short power cut, and the Incubator from far away.
 *
 * <p>What a correct picture shows:
 *
 * <ul>
 *   <li>{@code f18_f2_before}: an Incubator with no dye. {@code f18_f2_body_red}: its pedestal, arm
 *       base and lamp cap are red and the dome is clear. {@code f18_f2_glass_cyan}: the same with a
 *       cyan dome. {@code f18_f2_body_clean}: no red any more, and the dome still cyan. {@code
 *       f18_f2_glass_clean}: the same picture as {@code f18_f2_before}.
 *   <li>{@code f18_f2_sheet}: these five, left to right.
 *   <li>{@code f18_f1_vents_undyed}, {@code _red}, {@code _white}, {@code _black}: the outer side
 *       of the arm base. Its two black slots, one over the other near the floor, look the same on
 *       each, and the metal around them has the dye. {@code f18_f1_sheet_vents} has the four.
 *   <li>{@code f18_e3_gap<n>_lit}: the working screen on the arm base with its six blue rows.
 *       {@code f18_e3_gap<n>_<tick>}: the end of each tick from the power loss on, with the power
 *       back {@code n} (2, 5 or 9) ticks after it. The rows fade out and come back. {@code
 *       f18_e3_gap<n>_return}: the moment in which the power is back. Say if the rows go dark once
 *       more there.
 *   <li>{@code f18_e3_sheet_gap<n>}: all of one try in the order of the time, row by row from the
 *       top left. The working screen is the first, and the moment of the return comes before its
 *       tick.
 *   <li>{@code f18_f6_40}: a red working Incubator from 40 blocks through a spyglass, with the
 *       lower three rows of its screen lit. {@code f18_f6_60}: the same from 60 blocks. Say how
 *       many rows are lit; it is known that all six are. The red body and the green leaves are
 *       there.
 *   <li>{@code f18_f6_60_bare}: from 60 blocks with no dye, no leaves and no egg, to compare.
 *   <li>{@code f18_f6_sheet}: these three, left to right.
 * </ul>
 */
public final class IncubatorFarAndFlickerClientGameTest implements FabricClientGameTest {
    private static final String SCENE = "F1.8 IncubatorFarAndFlickerClientGameTest";

    /** The middle of the dome's front, from the master's corner. */
    private static final Vec3 DOME = new Vec3(-0.5, 1.4, -0.125);

    // The outer side of the arm base: a slot, the metal between the two slots, a slot.
    private static final Vec3 UPPER_VENT = ORIGIN.add(0.75, 5.5 / 16, 0.5);
    private static final Vec3 BETWEEN_VENTS = ORIGIN.add(0.75, 4.5 / 16, 0.5);
    private static final Vec3 LOWER_VENT = ORIGIN.add(0.75, 3.5 / 16, 0.5);
    private static final Vec3 VENT_SIDE = new Vec3(1, 0.08, 0);

    /** A black slot is darker than this on its shaded side; the metal is not. */
    private static final double VENT_BRIGHTNESS = 40;

    /** A faint tint over the machine would shift the mean by more than this, of 255. */
    private static final double MOST_LEFT_TINT = 0.5;

    /**
     * The camera leaves the machine and comes back between the two pictures, and then a few single
     * pixels on the edges of faces can fall to the other side: 23 in the first run.
     */
    private static final double MOST_EDGE_SHARE = 0.000_1;

    private static final int ROWS = 6;
    private static final int COLUMNS = 5;

    /** A column in the lighter left part of the screen. */
    private static final int LEFT_COLUMN = 1;

    // The front of the leaning screen in model pixels: its cube, its pivot and its turn.
    private static final double SCREEN_LEFT = -4;
    private static final double SCREEN_PIVOT_Y = 14.385_82;
    private static final double SCREEN_PIVOT_Z = -3.675_97;
    private static final double SCREEN_BOTTOM = -3.5;
    private static final double SCREEN_FRONT = -0.5;
    private static final double SCREEN_LEAN = Math.toRadians(17.5);

    private static final List<Integer> GAPS = List.of(2, 5, 9);
    private static final int AFTER_RETURN_TICKS = 15;
    private static final int MOST_TICKS = 40;
    private static final int GRACE_LIMIT_TICKS = 80;
    private static final int SETTLED_TICKS = 40;
    private static final int SCREEN_MARGIN_PX = 40;
    private static final int SHEET_COLUMNS = 7;

    /** A fall of the brightness by less than this, of 255, is no blink. */
    private static final double BLINK = 5;

    /** All six rows are lit from five sixths on. */
    private static final int ALL_ROWS_TICKS = BASE_TICKS * 90 / 100;

    /** Three of six rows are lit. */
    private static final int HALF_TICKS = BASE_TICKS * 42 / 100;

    private static final int NEAR = 40;
    private static final int FAR = 60;
    private static final Vec3 FAR_TARGET = ORIGIN.add(-0.2, 1, 0.3);
    private static final AABB PEDESTAL_BOX =
            new AABB(-0.93, 0.1, 0.07, -0.07, 0.95, 0.9).move(MASTER);
    private static final AABB NEST_BOX = new AABB(-1.1, 1.19, -0.1, 0.1, 1.5, 1.1).move(MASTER);

    /** The spyglass takes a tenth of the field of view, by halves from tick to tick. */
    private static final int ZOOM_TICKS = 20;

    private static final double MOST_ZOOM_FOV = 3.1;
    private static final int LEAST_COLOURED_PIXELS = 100;
    private static final int RED_MARGIN = 40;
    private static final int GREEN_MARGIN = 6;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = studio(context, world);
            try (Restore _ = scene.studio(EggPrinterScene.SHEET_WINDOW)) {
                scene.frames.daylight("noon");
                scene.placeSource();
                dyes(scene);
                for (int gap : GAPS) {
                    shortCut(scene, gap);
                }
                far(scene);
            }
        }
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    // F2 and F1.

    private static void dyes(EggPrinterScene scene) {
        show(scene, Bed.LEAVES);
        List<Path> pictures = new ArrayList<>();
        pictures.add(machinePicture(scene, "f18_f2_before"));
        List<Path> vents = new ArrayList<>();
        vents(scene, "undyed", vents);

        use(scene, new ItemStack(Items.DYE.pick(DyeColor.RED)), false, DyeColor.RED, null);
        pictures.add(machinePicture(scene, "f18_f2_body_red"));
        requireChange(scene, pictures);
        vents(scene, "red", vents);
        use(scene, new ItemStack(Items.DYE.pick(DyeColor.CYAN)), true, DyeColor.RED, DyeColor.CYAN);
        pictures.add(machinePicture(scene, "f18_f2_glass_cyan"));
        requireChange(scene, pictures);
        use(scene, new ItemStack(Items.WET_SPONGE), false, null, DyeColor.CYAN);
        pictures.add(machinePicture(scene, "f18_f2_body_clean"));
        requireChange(scene, pictures);
        use(scene, new ItemStack(Items.WET_SPONGE), true, null, null);
        pictures.add(machinePicture(scene, "f18_f2_glass_clean"));
        requireChange(scene, pictures);

        PictureSheet.beside(
                pictures.getFirst(),
                "f18_f2_sheet",
                pictures.stream().map(Pictures::read).toArray(BufferedImage[]::new));
        Difference left =
                Difference.of(
                        Pictures.read(pictures.getFirst()),
                        Pictures.read(pictures.getLast()),
                        scene.boxOf(CLOSED));
        Constants.LOG.info("[F18] F2 after both sponges against before the dyes: {}", left);
        EggPrinterScene.checkGuessedLimit(
                SCENE,
                left.changedShare() < MOST_EDGE_SHARE && left.mean() < MOST_LEFT_TINT,
                "The sponges left a colour: " + left);

        for (DyeColor colour : List.of(DyeColor.WHITE, DyeColor.BLACK)) {
            show(scene, Bed.LEAVES, new MachineDye(colour, null), FULL_ENERGY_FE, 0);
            vents(scene, colour.getName(), vents);
        }
        PictureSheet.beside(
                vents.getFirst(),
                "f18_f1_sheet_vents",
                vents.stream().map(Pictures::read).toArray(BufferedImage[]::new));
    }

    private static Path machinePicture(EggPrinterScene scene, String name) {
        scene.look(CLOSED, EggPrinterScene.SHEET);
        scene.context.waitFor(client -> ProcessorScene.particles(client) == 0, TIMEOUT);
        return scene.picture(name);
    }

    /** Uses an item with the right mouse button and requires the two colours that it leaves. */
    private static void use(
            EggPrinterScene scene, ItemStack item, boolean onDome, DyeColor body, DyeColor glass) {
        PlayerInput input = scene.input;
        Vec3 feet = ORIGIN.add(IncubatorBench.IN_FRONT);
        Vec3 target = ORIGIN.add(onDome ? DOME : IncubatorBench.PEDESTAL);
        input.stand(feet, target);
        input.gameMode(GameType.SURVIVAL);
        input.give(Map.of(0, item));
        input.select(0);
        input.useAt(
                feet,
                target,
                hit ->
                        IncubatorBench.isOn(hit, MASTER)
                                && IncubatorMachine.isGlass(hit.getLocation().subtract(ORIGIN))
                                        == onDome);
        scene.context.runOnClient(client ->
                require(
                        client.gui.screen() == null,
                        item
                                + " opened "
                                + client.gui.screen()
                                + " in place of a change of colour"));
        MachineDye wanted = new MachineDye(body, glass);
        MachineDye found =
                scene.world
                        .getServer()
                        .computeOnServer(
                                server -> IncubatorBench.at(server.overworld(), MASTER).dye());
        Constants.LOG.info(
                "[F18] F2 {} on the {} gives {}, {} left in the hand",
                item,
                onDome ? "dome" : "pedestal",
                found,
                input.stack(0));
        require(found.equals(wanted), item + " gave " + found + ", not " + wanted);
        await(scene, client -> client.dye().equals(wanted));
        input.give(Map.of());
        input.gameMode(GameType.SPECTATOR);
    }

    private static void requireChange(EggPrinterScene scene, List<Path> pictures) {
        Path after = pictures.getLast();
        Path before = pictures.get(pictures.size() - 2);
        Difference change =
                Difference.of(Pictures.read(before), Pictures.read(after), scene.boxOf(CLOSED));
        Constants.LOG.info("[F18] F2 {}: {}", after.getFileName(), change);
        require(change.changedShare() > 0, after + " looks as " + before);
    }

    /** Photographs the vents and holds them and the metal beside them against the first picture. */
    private static void vents(EggPrinterScene scene, String name, List<Path> pictures) {
        scene.look(CLOSED, VENT_SIDE);
        pictures.add(scene.picture("f18_f1_vents_" + name));
        BufferedImage undyed = Pictures.read(pictures.getFirst());
        BufferedImage dyed = Pictures.read(pictures.getLast());
        for (Vec3 vent : List.of(UPPER_VENT, LOWER_VENT)) {
            int before = scene.colourAt(undyed, vent);
            int now = scene.colourAt(dyed, vent);
            String found =
                    String.format(
                            Locale.ROOT,
                            "%s: the vent at height %.2f is %06x, undyed %06x",
                            name,
                            vent.y - ORIGIN.y,
                            now,
                            before);
            Constants.LOG.info("[F18] F1 {}", found);
            require(
                    IncubatorBench.brightness(before) < VENT_BRIGHTNESS,
                    "No black slot at " + vent + ", " + found);
            EggPrinterScene.checkGuessedLimit(
                    SCENE, Difference.distance(before, now) <= PORT_TOLERANCE, found);
        }
        int before = scene.colourAt(undyed, BETWEEN_VENTS);
        int now = scene.colourAt(dyed, BETWEEN_VENTS);
        String found =
                String.format(
                        Locale.ROOT,
                        "%s: the metal between the vents is %06x, undyed %06x",
                        name,
                        now,
                        before);
        Constants.LOG.info("[F18] F1 {}", found);
        EggPrinterScene.checkGuessedLimit(
                SCENE,
                pictures.size() == 1 || Difference.distance(before, now) > PORT_TOLERANCE,
                found);
    }

    // The screen on the arm base.

    /**
     * Returns the middle of a texel of the screen in the world.
     *
     * @param column 0 at the viewer's left to 4
     * @param row 0 at the bottom to 5
     */
    private static Vec3 texel(int column, int row) {
        double up = SCREEN_BOTTOM + row + 0.5;
        double x = SCREEN_LEFT + column + 0.5;
        double y =
                SCREEN_PIVOT_Y + up * Math.cos(SCREEN_LEAN) - SCREEN_FRONT * Math.sin(SCREEN_LEAN);
        double z =
                SCREEN_PIVOT_Z + SCREEN_FRONT * Math.cos(SCREEN_LEAN) + up * Math.sin(SCREEN_LEAN);
        return ORIGIN.add((8 - x) / 16, y / 16, (z + 8) / 16);
    }

    private static double screenBrightness(EggPrinterScene scene, BufferedImage image) {
        double total = 0;
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                total += IncubatorBench.brightness(scene.colourAt(image, texel(column, row)));
            }
        }
        return total / (ROWS * COLUMNS);
    }

    /** Returns blue minus red of each row from the bottom; an unlit row is grey. */
    private static List<Integer> blueOfRows(EggPrinterScene scene, BufferedImage image) {
        List<Integer> blue = new ArrayList<>();
        for (int row = 0; row < ROWS; row++) {
            int colour = scene.colourAt(image, texel(LEFT_COLUMN, row));
            blue.add((colour & 0xFF) - ((colour >> 16) & 0xFF));
        }
        return List.copyOf(blue);
    }

    private static int litRows(List<Integer> blue) {
        return (int) blue.stream().filter(value -> value >= Pictures.CHANGE).count();
    }

    // E3.

    /**
     * The screen in one frame of a power cut.
     *
     * @param tick the ticks after the power loss
     * @param picture the whole saved picture
     * @param screen the screen cut from it
     */
    private record Moment(
            int tick, boolean powered, double brightness, Path picture, BufferedImage screen) {}

    /**
     * What one try of a short cut gave.
     *
     * @param lit the working screen before the loss
     * @param ticks the end of each tick, from the loss on
     * @param back the tick in which the power is back
     * @param atReturn the start of that tick
     */
    private record Cut(Moment lit, List<Moment> ticks, int back, Moment atReturn) {
        /** Returns every frame in the order of the time. */
        private List<Moment> frames() {
            List<Moment> frames = new ArrayList<>(ticks);
            frames.add(back, atReturn);
            frames.addFirst(lit);
            return List.copyOf(frames);
        }
    }

    private static void shortCut(EggPrinterScene scene, int gap) {
        scene.placeSource();
        show(scene, Bed.SINGLE, MachineDye.NONE, FULL_ENERGY_FE, ALL_ROWS_TICKS);
        scene.look(IncubatorLooksClientGameTest.SCREEN, new Vec3(0, 0.32, -1));
        // The lights are still fading in after the try before.
        scene.context.waitTicks(SETTLED_TICKS);
        String prefix = "f18_e3_gap" + gap + "_";
        try (Restore _ = scene.frames.freeze()) {
            Moment lit = screen(scene, -1, true, scene.picture(prefix + "lit"));
            scene.removeSource();
            energy(scene, 0);
            scene.frames.stepUntil(
                    machine -> !machine.isPowered(), GRACE_LIMIT_TICKS, "The power loss");
            long lost = scene.frames.gameTime();
            List<Moment> ticks = new ArrayList<>();
            ticks.add(moment(scene, prefix, 0));
            int back = -1;
            Moment atReturn = null;
            for (int tick = 1; back < 0 || tick <= back + AFTER_RETURN_TICKS; tick++) {
                require(tick <= MOST_TICKS, "The power did not come back: " + brightness(ticks));
                if (tick == gap) {
                    // The next tick finds a full buffer.
                    energy(scene, FULL_ENERGY_FE);
                }
                scene.frames.step(1);
                ticks.add(moment(scene, prefix, tick));
                if (back < 0 && ticks.getLast().powered()) {
                    back = tick;
                    // A frozen frame shows the end of its tick, one tick into the new light.
                    atReturn =
                            screen(
                                    scene,
                                    tick,
                                    true,
                                    scene.pictureAt(prefix + "return", scene.frames.gameTime()));
                }
            }
            require(
                    scene.frames.gameTime() == lost + ticks.size() - 1,
                    "The cut ran " + (scene.frames.gameTime() - lost) + " ticks");
            report(gap, new Cut(lit, List.copyOf(ticks), back, atReturn));
        }
    }

    private static void energy(EggPrinterScene scene, int energy) {
        scene.world
                .getServer()
                .runOnServer(server ->
                        scene.frames.machine(server).getEnergyStorage().setEnergy(energy));
    }

    /** Waits for this tick's power on the client and photographs the screen. */
    private static Moment moment(EggPrinterScene scene, String prefix, int tick) {
        var server = scene.world.getServer();
        boolean powered = server.computeOnServer(s -> scene.frames.machine(s).isPowered());
        long flip = server.computeOnServer(s -> scene.frames.machine(s).powerFlipGameTime());
        scene.frames.awaitFlip(powered, flip);
        scene.frames.restoreClock();
        String name = prefix + String.format(Locale.ROOT, "%02d", tick);
        return screen(scene, tick, powered, scene.picture(name));
    }

    /** Reads the screen in a picture of the present view. */
    private static Moment screen(EggPrinterScene scene, int tick, boolean powered, Path picture) {
        BufferedImage image = Pictures.read(picture);
        // The left column is at the least pixel x, and the top row at the least pixel y.
        PixelBox top = scene.boxOf(point(texel(0, ROWS - 1)));
        PixelBox bottom = scene.boxOf(point(texel(COLUMNS - 1, 0)));
        PixelBox box =
                new PixelBox(top.left(), top.top(), bottom.right(), bottom.bottom())
                        .grow(SCREEN_MARGIN_PX, SCREEN_MARGIN_PX);
        return new Moment(
                tick,
                powered,
                screenBrightness(scene, image),
                picture,
                IncubatorBench.crop(image, box));
    }

    private static AABB point(Vec3 place) {
        return new AABB(place, place);
    }

    private static List<String> brightness(List<Moment> moments) {
        return moments.stream().map(moment -> number(moment.brightness())).toList();
    }

    private static void report(int gap, Cut cut) {
        List<Moment> ticks = cut.ticks();
        double beforeReturn = ticks.get(cut.back() - 1).brightness();
        Moment lowest = cut.atReturn();
        for (Moment moment : ticks.subList(cut.back(), ticks.size())) {
            if (moment.brightness() < lowest.brightness()) {
                lowest = moment;
            }
        }
        double end = ticks.getLast().brightness();
        Constants.LOG.info(
                "[F18] E3 gap {}: power lost at tick 0 and back at tick {}; mean brightness of the"
                        + " screen {} before the loss, then at the end of each tick {}",
                gap,
                cut.back(),
                number(cut.lit().brightness()),
                brightness(ticks));
        Constants.LOG.info(
                "[F18] E3 gap {}: {} in the last tick with no power, {} at the moment of the return,"
                        + " lowest from there on {} in tick {}, {} at the end: {}",
                gap,
                number(beforeReturn),
                number(cut.atReturn().brightness()),
                number(lowest.brightness()),
                lowest.tick(),
                number(end),
                beforeReturn - lowest.brightness() >= BLINK && end - lowest.brightness() >= BLINK
                        ? "the screen DIPS at the return and rises again"
                        : "no dip at the return");
        IncubatorBench.grid(
                cut.lit().picture(),
                "f18_e3_sheet_gap" + gap,
                SHEET_COLUMNS,
                cut.frames().stream().map(Moment::screen).toList());
        // Without this the pictures would show no working screen at all.
        EggPrinterScene.checkGuessedLimit(
                SCENE,
                Math.abs(end - cut.lit().brightness()) < BLINK,
                "The screen ends at "
                        + number(end)
                        + ", before the loss it had "
                        + number(cut.lit().brightness()));
    }

    // F6.

    /**
     * What a picture through the spyglass shows.
     *
     * @param blue blue minus red of each row of the screen, from the bottom
     * @param red the red pixels on the pedestal
     * @param green the green pixels in the nest
     */
    private record FarLook(Path picture, List<Integer> blue, int red, int green) {}

    private static void far(EggPrinterScene scene) {
        scene.placeSource();
        MachineDye red = new MachineDye(DyeColor.RED, null);
        show(scene, Bed.SINGLE, red, FULL_ENERGY_FE, HALF_TICKS);
        scene.context.waitTicks(SETTLED_TICKS);
        FarLook near = zoomed(scene, NEAR, "f18_f6_40");
        FarLook far = zoomed(scene, FAR, "f18_f6_60");
        show(scene, Bed.EMPTY);
        FarLook bare = zoomed(scene, FAR, "f18_f6_60_bare");
        PictureSheet.beside(
                near.picture(),
                "f18_f6_sheet",
                Pictures.read(near.picture()),
                Pictures.read(far.picture()),
                Pictures.read(bare.picture()));

        int expected = IncubatorRules.screenRows((float) HALF_TICKS / BASE_TICKS);
        Constants.LOG.info(
                "[F18] F6 lit rows of the screen at {} % progress: {} of 6 at {} blocks (blue over"
                        + " red from the bottom {}), {} of 6 at {} blocks ({}); the right count is {}",
                HALF_TICKS * 100 / BASE_TICKS,
                litRows(near.blue()),
                NEAR,
                near.blue(),
                litRows(far.blue()),
                FAR,
                far.blue(),
                expected);
        Constants.LOG.info(
                "[F18] F6 at {} blocks: {} red pixels on the pedestal, {} with no dye; {} green"
                        + " pixels in the nest, {} with no leaves",
                FAR,
                far.red(),
                bare.red(),
                far.green(),
                bare.green());
        checkFar(near, far, bare, expected);
    }

    private static void checkFar(FarLook near, FarLook far, FarLook bare, int expected) {
        EggPrinterScene.checkGuessedLimit(
                SCENE,
                litRows(near.blue()) == expected,
                litRows(near.blue()) + " rows are lit at " + NEAR + " blocks, not " + expected);
        EggPrinterScene.checkGuessedLimit(
                SCENE,
                far.red() >= LEAST_COLOURED_PIXELS && bare.red() < far.red() / 10,
                "The red body at "
                        + FAR
                        + " blocks: "
                        + far.red()
                        + " pixels, undyed "
                        + bare.red());
        EggPrinterScene.checkGuessedLimit(
                SCENE,
                far.green() >= LEAST_COLOURED_PIXELS && bare.green() < far.green() / 10,
                "The leaves at "
                        + FAR
                        + " blocks: "
                        + far.green()
                        + " pixels, none laid "
                        + bare.green());
    }

    /** Looks at the Incubator through a spyglass from the north and photographs it. */
    private static FarLook zoomed(EggPrinterScene scene, int blocks, String name) {
        PlayerInput input = scene.input;
        Vec3 feet = new Vec3(FAR_TARGET.x, MASTER.getY(), MASTER.getZ() + 0.5 - blocks);
        input.stand(feet, FAR_TARGET);
        input.gameMode(GameType.CREATIVE);
        input.give(Map.of(0, new ItemStack(Items.SPYGLASS)));
        input.select(0);
        input.stand(feet, FAR_TARGET);
        scene.world.getConnection().waitForChunksRender();
        scene.context.getInput().holdKey(options -> options.keyUse);
        try {
            scene.context.waitTicks(ZOOM_TICKS);
            double distance =
                    scene.context.computeOnClient(client -> {
                        var camera = client.gameRenderer.mainCamera();
                        require(
                                client.player.isScoping() && camera.getFov() <= MOST_ZOOM_FOV,
                                name + " has no zoom, the view is " + camera.getFov() + " degrees");
                        GeneratorLookClientGameTest.requireInView(client, MASTER);
                        return Math.sqrt(MASTER.distToCenterSqr(camera.position()));
                    });
            Constants.LOG.info("[F18] F6 {}: {} blocks away", name, number(distance));
            Path picture = scene.picture(name);
            BufferedImage image = Pictures.read(picture);
            // Read with the zoom still on: the places in the picture come from the camera.
            return new FarLook(
                    picture,
                    blueOfRows(scene, image),
                    count(scene, image, PEDESTAL_BOX, IncubatorFarAndFlickerClientGameTest::red),
                    count(scene, image, NEST_BOX, IncubatorFarAndFlickerClientGameTest::green));
        } finally {
            scene.context.getInput().releaseKey(options -> options.keyUse);
        }
    }

    private static int count(
            EggPrinterScene scene, BufferedImage image, AABB box, IntPredicate colour) {
        PixelBox pixels = scene.boxOf(box);
        int found = 0;
        for (int y = pixels.top(); y < pixels.bottom(); y++) {
            for (int x = pixels.left(); x < pixels.right(); x++) {
                if (colour.test(image.getRGB(x, y))) {
                    found++;
                }
            }
        }
        return found;
    }

    private static boolean red(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        return red > ((rgb >> 8) & 0xFF) + RED_MARGIN && red > (rgb & 0xFF) + RED_MARGIN;
    }

    private static boolean green(int rgb) {
        int green = (rgb >> 8) & 0xFF;
        return green > ((rgb >> 16) & 0xFF) + GREEN_MARGIN && green > (rgb & 0xFF) + GREEN_MARGIN;
    }
}
