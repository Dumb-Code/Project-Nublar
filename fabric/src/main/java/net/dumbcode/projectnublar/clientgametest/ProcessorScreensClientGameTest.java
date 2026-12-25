package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.WATER_STEPS;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.ScreenFrames.TOLERANCE;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.clientgametest.Pictures.Pixel;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.2 P8. The Fossil Processor's screens and meters in each state (D568, D569), seen close from
 * the front at noon and at midnight, with the hover box and the status panel hidden. A Creative
 * Generator stands east of the machine while it has power. The renderer draws the Processor at all
 * times.
 *
 * <p>Code checks per state, on the server and the client: the powered, working and dark flags, the
 * run clock, the synced water level ({@code waterLevel}, 0 to {@value
 * ProcessorBlockEntity#WATER_STEPS}) and the renderer's screen state. The meter order of {@code
 * ProcessorScreens} is the progress meter (left drum meter), then the water meter (right drum
 * meter).
 *
 * <ul>
 *   <li>Idle with power, a half tank and then a full tank: the synced level is 16 and then 32 of 32
 *       on both sides; the water meter shows 0.5 and then 1.0 of its height; the progress meter is
 *       empty; the picture is whole and still.
 *   <li>Working, at two set times of one run: at 40 % and at 70 % of the run's time ({@link
 *       ScreenFrames#FIRST_WORK_PERCENT}, {@link ScreenFrames#SECOND_WORK_PERCENT}), in a frozen
 *       world, each after the frames of the {@link ScreenFrames#LEAD_IN_TICKS} ticks before it, and
 *       moved on by D568 column steps of 10 ticks until both thin columns (meters 2 and 3) stand at
 *       other heights than the painted ones (2 and 3 of 6) in the first and than in the first
 *       picture in the second. The progress meter equals the run clock's progress at each frame and
 *       covers more whole pixels of its 8 in the second; the water meter shows the tank.
 *   <li>Stopped partway with power: the test tube was taken out at half the run. The clock is
 *       stopped with its progress, and the progress meter shows that progress.
 *   <li>No power: no generator and an empty buffer. Not dark (no run asks for power); a turn-off
 *       later, the screens are black and the housing is faded to the unpowered look.
 * </ul>
 *
 * <p>Pictures ({@code _noon} and {@code _midnight} of each; the noon ones are the day view of the
 * Processor that the Task 13 art check left to this line). A close view at a field of view of 30
 * degrees, from 70 % of the distance of the F1.3 Processor camera: the left screen with the fossil
 * picture, the right screen with its two thin columns, the console screen at the front left and the
 * two thin drum meters fill most of the picture; every cell of the machine is at least partly in
 * view:
 *
 * <ul>
 *   <li>{@code f12_p8_idle_half_tank}: lit and still. The left drum meter (progress) shows only its
 *       dark track; the right drum meter (water) is blue up to half its height with a lighter top
 *       row; the console shows its first readout rows; the columns show their painted green.
 *   <li>{@code f12_p8_idle_full_tank}: as the half tank, with the water meter blue over its whole
 *       height.
 *   <li>{@code f12_p8_working_t1}: the left drum meter is green over about 3 of its 8 pixels (open
 *       item 7: say whether its fill can be seen at this size); the console readout rows differ
 *       from the idle ones; the two thin columns stand at other heights than the painted ones.
 *   <li>{@code f12_p8_working_t2}: as t1, with the left drum meter green over about 5 or 6 of 8
 *       pixels, other console rows and other column heights than in t1.
 *   <li>{@code f12_p8_stopped}: the left drum meter keeps a green fill of 4 of its 8 pixels; the
 *       readout is still and the columns show their painted green.
 *   <li>{@code f12_p8_no_power}: the three screens and the small glass are black, the drum meters
 *       are dark, nothing shines; the housing is only a little darker than with power.
 * </ul>
 *
 * <p>F1.4c P12 (Task 17), in the idle full-tank state at noon, with the same close camera: the
 * player opens the screen with a right-click, puts a Common Tyrannosaurus skull fossil into the
 * input slot with the mouse, closes the screen and comes back to the camera; later the player takes
 * the fossil out the same way. Code checks: with the fossil in the slot the renderer submits an
 * item whose faces are the fossil item's own sprites; with the slot empty it submits no item. The
 * test projects the submitted item's faces through the game camera to find the item's box on the
 * picture, and from it the left screen's glass (10 x 8 glass pixels, the item 8 x 8 in its middle).
 * The pictures are compared pixel for pixel: on the glass, the changed pixels that are shades of
 * the fossil sprite's colours cover at least {@value #FOSSIL_AREA_SHARE} of the item's box; in the
 * middle part of the picture at most {@value #STILL_NOISE_PIXELS} pixels outside the glass changed;
 * the picture after the fossil is out equals the one before it went in (at most {@value
 * #STILL_NOISE_PIXELS} changed pixels in the middle part and on the glass). With no power (the
 * ribcage of the work pictures still in the slot) no item is submitted, and the screens are dark.
 *
 * <ul>
 *   <li>{@code f14c_p12_left_screen_skull}: the left screen with the painted skull, as in the idle
 *       pictures.
 *   <li>{@code f14c_p12_left_screen_fossil}: the same view with the fossil item drawn on the blue
 *       glass of the left screen, in place of the painted skull.
 *   <li>{@code f14c_p12_left_screen_skull_again}: the painted skull back, equal to the first.
 * </ul>
 *
 * <p>F1.14:
 *
 * <ul>
 *   <li>{@code f114_p33_side_east} and {@code f114_p33_side_west}: the two sides of a Processor
 *       with no tank upgrade. No thin plate hangs loose in the air beside the housing (P33). In
 *       code: no corner of the drawn model is where the spout of the Diamond tanks is, and with a
 *       Diamond Tank Upgrade some are.
 *   <li>{@code f114_p34_screens}: the left and the right screen from near, idle with power. The
 *       pictures fill their frames, with no light edge of the housing that shines through (P34).
 *       Thin black lines at the edges are known and stay open.
 * </ul>
 */
public final class ProcessorScreensClientGameTest implements FabricClientGameTest {
    /** The meter indexes of {@code ProcessorScreens}: progress, then water. */
    static final int PROGRESS = 0;

    static final int WATER = 1;

    /** The meter indexes of the two thin columns of {@code ProcessorScreens}. */
    private static final int COLUMN_A = 2;

    private static final int COLUMN_B = 3;

    /** The painted heights of the two thin columns, 2 and 3 of their 6 pixels (D568). */
    private static final Columns PAINTED = new Columns(2.0 / 6, 3.0 / 6);

    /** D568 {@code COLUMN_STEP}: the columns take new heights every 10 ticks. */
    private static final int COLUMN_STEP_TICKS = 10;

    /** The column steps tried before a picture gives up on new heights. */
    private static final int COLUMN_TRIES = 12;

    /** The height of a drum meter in texture pixels. */
    private static final int DRUM_PIXELS = 8;

    /** Ticks for the pulse (0.3 s) and a meter's ease (0.5 s) to settle. */
    private static final int SETTLE_TICKS = 20;

    private static final int SYNC_TIMEOUT_TICKS = 80;

    /** The camera of the close pictures and the point that it looks at. */
    private static final Vec3 CLOSE_UP_EYE = new Vec3(4.91, -59.61, -2.08);

    private static final Vec3 CLOSE_UP_TARGET = new Vec3(4.0, -58.7, 1.0);

    /** An empty hotbar slot for the right-click that opens the screen. */
    private static final int EMPTY_HOTBAR = 8;

    /** The middle share of each side of a picture that the pixel checks read. */
    private static final double MIDDLE_SHARE = 0.6;

    /**
     * The least share of the item's box on the picture whose pixels change to the fossil sprite's
     * colours. The skull's sprite covers about half of its 16 x 16 pixels. A first value: the
     * controller sets it from the first passed run.
     */
    private static final double FOSSIL_AREA_SHARE = 0.25;

    /**
     * The most changed pixels that a still view may show where nothing changed: near 0. A first
     * value: the controller sets it from the first passed run.
     */
    private static final int STILL_NOISE_PIXELS = 4;

    /**
     * The left screen's glass is 10 x 8 of its pixels, and the item fills its height (8 x 8): the
     * glass reaches one eighth of the item's width past each side of it.
     */
    private static final int GLASS_SIDE_EIGHTHS = 8;

    /** The picture pixels added round the glass for the soft edge of a drawn face. */
    private static final int EDGE_PIXELS = 2;

    /** How far the camera of the side pictures stands from the west end of the master cell. */
    private static final double SIDE_VIEW_BLOCKS = 4.5;

    /** The share of the way from the screens to the close camera, for a nearer one. */
    private static final double NEAR_SHARE = 0.6;

    /**
     * The spout in processor.geo.json, at the model's x 17.5 to 23.5, y 10 to 14 and z 12.975 to
     * 13, on either side of the master cell and from its corner. No other cube has a corner here.
     */
    private static final List<AABB> SPOUT =
            List.of(
                    new AABB(-0.99, 0.61, 1.295, -0.57, 0.89, 1.325),
                    new AABB(1.57, 0.61, 1.295, 1.99, 0.89, 1.325));

    /** The field of view of the close pictures, the least that the game allows. */
    private static final int CLOSE_UP_FOV = 30;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            ScreenFrames frames = frames(scene);
            scene.place(MASTER);
            try (Restore _ = scene.hideReadouts()) {
                // Before the Creative Generator, which stands in the view from the east.
                showBaseSides(scene);
            }
            scene.power(MASTER);
            try (Restore _ = scene.hideReadouts();
                    Restore _ = closeUp(frames)) {
                showIdle(scene, frames, WATER_STEPS / 2, "f12_p8_idle_half_tank");
                showIdle(scene, frames, WATER_STEPS, "f12_p8_idle_full_tank");
                showScreensFromNear(scene);
                showFossilOnScreen(scene, frames);
                showWork(scene, frames);
                showStopped(scene, frames);
                showNoPower(scene, frames);
            }
        }
    }

    /** P33: the spout of the Diamond tanks shows only with them. */
    private static void showBaseSides(ProcessorScene scene) {
        for (String side : List.of("east", "west")) {
            double away = side.equals("east") ? SIDE_VIEW_BLOCKS : 1 - SIDE_VIEW_BLOCKS;
            scene.scene.view(
                    MASTER.getX() + away,
                    MASTER.getY() + 0.5,
                    MASTER.getZ() + 0.5,
                    MASTER.getX() + 0.5,
                    MASTER.getY() + 0.5,
                    MASTER.getZ() + 1.0);
            scene.context.waitTicks(SETTLE_TICKS);
            requireSpout(scene, false);
            scene.capture("f114_p33_side_" + side);
        }
        setTank(scene, new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()), 3);
        requireSpout(scene, true);
        setTank(scene, ItemStack.EMPTY, 0);
        requireSpout(scene, false);
    }

    private static void setTank(ProcessorScene scene, ItemStack upgrade, int tier) {
        scene.change(machine -> machine.setItem(SLOT_TANK_UPGRADE, upgrade));
        scene.context.waitFor(
                client -> processor(client.level).tier(ProcessorMachine.TANK_UPGRADE) == tier,
                SYNC_TIMEOUT_TICKS);
        scene.context.waitTicks(2);
    }

    private static void requireSpout(ProcessorScene scene, boolean expected) {
        int corners =
                scene.context.computeOnClient(client -> {
                    DrawnMachine drawn = DrawnMachine.of(client, MASTER);
                    return SPOUT.stream().mapToInt(box -> drawn.cornersIn(box).length).sum();
                });
        require(
                corners > 0 == expected,
                "The spout of the Diamond tanks has " + corners + " drawn corners");
    }

    /** P34: both screens from near. */
    private static void showScreensFromNear(ProcessorScene scene) {
        Vec3 eye = CLOSE_UP_TARGET.lerp(CLOSE_UP_EYE, NEAR_SHARE);
        scene.scene.view(
                eye.x, eye.y, eye.z, CLOSE_UP_TARGET.x, CLOSE_UP_TARGET.y, CLOSE_UP_TARGET.z);
        scene.context.waitTicks(SETTLE_TICKS);
        scene.capture("f114_p34_screens");
    }

    /** Returns the frames of the Processor at {@code MASTER}, with its whole front in view. */
    static ScreenFrames frames(ProcessorScene scene) {
        return new ScreenFrames(
                scene, MASTER, client -> ProcessorScene.requireInView(client, MASTER));
    }

    /**
     * Looks at the Processor's screens and drum meters along the line of the camera of {@code
     * ProcessorGlowClientGameTest}, from 70 % of its distance, with a field of view of {@value
     * #CLOSE_UP_FOV} degrees (the game's least), so the two screens, the console and the two drum
     * meters fill most of the picture.
     */
    static Restore closeUp(ScreenFrames frames) {
        return frames.closeUp(CLOSE_UP_EYE, CLOSE_UP_TARGET, CLOSE_UP_FOV);
    }

    /**
     * The skull fossil on the left screen (F1.4c P12): the painted skull, the fossil put in with
     * the mouse, then taken out again. Leaves the slot empty and the camera at the close view.
     */
    private static void showFossilOnScreen(ProcessorScene scene, ScreenFrames frames) {
        PlayerInput input = new PlayerInput(scene.context, scene.world);
        ProcessorPlayer player = new ProcessorPlayer(input, scene);
        ItemStack skull =
                FossilItem.create(
                        EntityInit.TYRANNOSAURUS_REX.getId(),
                        FossilPiece.TYRANNOSAURUS_SKULL,
                        Quality.COMMON,
                        // A mined fossil always has the biome group of its ore.
                        BiomeGroup.DESERT);
        frames.daylight("noon");
        BufferedImage before = closeLook(scene, "f14c_p12_left_screen_skull");
        scene.context.runOnClient(client ->
                require(
                        Pictures.submittedItemSprites(client, MASTER).isEmpty(),
                        "The idle Processor with an empty slot draws an item"));

        input.put(Map.of(ProcessorPlayer.FOSSIL_INDEX, skull));
        player.open(MASTER, EMPTY_HOTBAR);
        scene.moveToMachine(ProcessorPlayer.FOSSIL_INDEX, SLOT_INPUT);
        input.closeScreen();
        Set<Identifier> sprites =
                scene.context.computeOnClient(client ->
                        ItemQuads.sprites(ItemQuads.of(client, skull, ItemDisplayContext.FIXED)));
        scene.context.waitFor(
                client -> Pictures.submittedItemSprites(client, MASTER).equals(sprites),
                SYNC_TIMEOUT_TICKS);
        BufferedImage fossil = closeLook(scene, "f14c_p12_left_screen_fossil");
        PixelBox glass = requireFossilOnGlass(scene, sprites, before, fossil);

        takeOutAgain(scene, player, before, glass);
    }

    /**
     * Requires that the fossil's sprite colours changed a share of the item's box on the left
     * screen and nothing else changed; returns the left screen's glass on the picture.
     */
    private static PixelBox requireFossilOnGlass(
            ProcessorScene scene,
            Set<Identifier> sprites,
            BufferedImage before,
            BufferedImage fossil) {
        PixelBox item =
                scene.context.computeOnClient(client ->
                        Pictures.submittedItemBox(
                                client, MASTER, fossil.getWidth(), fossil.getHeight()));
        PixelBox glass = leftGlass(item);
        Set<Integer> colours =
                scene.context.computeOnClient(client -> {
                    Set<Integer> all = new HashSet<>();
                    for (Identifier sprite : sprites) {
                        all.addAll(Pictures.spriteColours(client, sprite));
                    }
                    return Set.copyOf(all);
                });
        List<Pixel> changed = Pictures.changedPixels(before, fossil);
        List<Pixel> onGlass = changed.stream().filter(glass::contains).toList();
        long fossilPixels =
                onGlass.stream().filter(pixel -> Pictures.isShadeOf(pixel.rgb(), colours)).count();
        require(
                fossilPixels >= FOSSIL_AREA_SHARE * item.area(),
                "Of "
                        + onGlass.size()
                        + " changed pixels on the left screen "
                        + glass
                        + ", "
                        + fossilPixels
                        + " have the fossil sprite's colours; the item covers "
                        + item.area());
        requireStill(changed, glass, Pictures.middle(fossil, MIDDLE_SHARE), "The fossil");
        return glass;
    }

    /** Returns the left screen's glass on the picture from the box of the item drawn on it. */
    private static PixelBox leftGlass(PixelBox item) {
        int side = (item.right() - item.left()) / GLASS_SIDE_EIGHTHS;
        return item.grow(side + EDGE_PIXELS, EDGE_PIXELS);
    }

    /**
     * Requires that at most {@value #STILL_NOISE_PIXELS} of the changed pixels lie in the middle
     * part of the picture outside the glass: the change is on the left screen only.
     */
    private static void requireStill(
            List<Pixel> changed, PixelBox glass, PixelBox middle, String change) {
        long outside =
                changed.stream()
                        .filter(pixel -> middle.contains(pixel) && !glass.contains(pixel))
                        .count();
        require(
                outside <= STILL_NOISE_PIXELS,
                change + " changed " + outside + " pixels outside the left screen " + glass);
    }

    /** Takes the fossil out with the mouse; the painted skull comes back as it was. */
    private static void takeOutAgain(
            ProcessorScene scene, ProcessorPlayer player, BufferedImage before, PixelBox glass) {
        player.takeFossil(MASTER, EMPTY_HOTBAR);
        player.input.closeScreen();
        scene.context.waitFor(
                client -> Pictures.submittedItemSprites(client, MASTER).isEmpty(),
                SYNC_TIMEOUT_TICKS);
        BufferedImage after = closeLook(scene, "f14c_p12_left_screen_skull_again");
        PixelBox middle = Pictures.middle(before, MIDDLE_SHARE);
        long still =
                Pictures.changedPixels(before, after).stream()
                        .filter(pixel -> middle.contains(pixel) || glass.contains(pixel))
                        .count();
        require(
                still <= STILL_NOISE_PIXELS,
                still + " pixels differ between the painted skull before and after the fossil");
    }

    /** Goes back to the close camera, lets the screens settle and saves a picture. */
    private static BufferedImage closeLook(ProcessorScene scene, String picture) {
        scene.scene.view(
                CLOSE_UP_EYE.x,
                CLOSE_UP_EYE.y,
                CLOSE_UP_EYE.z,
                CLOSE_UP_TARGET.x,
                CLOSE_UP_TARGET.y,
                CLOSE_UP_TARGET.z);
        scene.context.waitTicks(SETTLE_TICKS);
        scene.context.runOnClient(client -> ProcessorScene.requireInView(client, MASTER));
        return Pictures.read(scene.capture(picture));
    }

    /** Adds water up to a level of the tank's capacity on the server. Server thread only. */
    static void fillTank(ProcessorBlockEntity machine, int level) {
        int amount = machine.tankMb() * level / WATER_STEPS;
        require(machine.waterMb() <= amount, "The tank already holds more than level " + level);
        machine.getFluidTank().fill(0, Fluids.WATER, amount - machine.waterMb(), false);
    }

    private static void showIdle(
            ProcessorScene scene, ScreenFrames frames, int level, String picture) {
        scene.change(machine -> fillTank(machine, level));
        scene.world
                .getServer()
                .waitFor(server -> {
                    var machine = ProcessorScene.machine(server.overworld(), MASTER);
                    return machine.waterLevel() == level
                            && machine.isPowered()
                            && !machine.isActive();
                });
        awaitClient(scene, level);
        // The Generator powered the machine just before: its meters load for 1.95 s (D518).
        frames.awaitMetersLoaded();
        scene.context.waitTicks(SETTLE_TICKS);
        frames.live((machine, screens) -> {
            requireWhole(screens, picture);
            require(
                    screens.fill(PROGRESS) == 0,
                    picture + ": the idle progress meter shows " + screens.fill(PROGRESS));
            requireWater(screens, level, picture);
            return null;
        });
        frames.captureStill(picture);
    }

    private static void awaitClient(ProcessorScene scene, int level) {
        scene.context.waitFor(
                client -> {
                    if (!(client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity m)) {
                        return false;
                    }
                    return m.waterLevel() == level
                            && m.isPowered()
                            && !m.isActive()
                            && !m.isDark()
                            && m.getBlockState().getValue(MachineBlock.ANIMATED);
                },
                SYNC_TIMEOUT_TICKS);
    }

    private static void showWork(ProcessorScene scene, ScreenFrames frames) {
        scene.change(machine -> {
            machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
            machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(
                    SLOT_INPUT,
                    ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
        });
        scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity m
                                && m.isActive()
                                && m.clock(0).running(),
                SYNC_TIMEOUT_TICKS);
        RunClock clock = scene.context.computeOnClient(client -> processor(client.level).clock(0));
        long first = ScreenFrames.runTime(clock, ScreenFrames.FIRST_WORK_PERCENT);
        long second = ScreenFrames.runTime(clock, ScreenFrames.SECOND_WORK_PERCENT);
        for (String time : ScreenFrames.DAYLIGHTS) {
            frames.daylight(time);
            try (Restore _ = frames.freeze()) {
                frames.requireBefore(first, "f12_p8_working_t1_" + time);
                Work early = captureWork(frames, first, "f12_p8_working_t1_" + time, PAINTED);
                Work late =
                        captureWork(frames, second, "f12_p8_working_t2_" + time, early.columns());
                require(
                        (int) (late.progress() * DRUM_PIXELS)
                                > (int) (early.progress() * DRUM_PIXELS),
                        "The progress meter did not grow by a pixel from "
                                + early.progress()
                                + " to "
                                + late.progress());
            }
        }
    }

    /**
     * Draws the lead-in of a working frame, then moves on a column step at a time until both thin
     * columns stand at other heights than {@code avoid}. Checks that frame, saves its picture and
     * returns its progress fill and column fills.
     */
    private static Work captureWork(
            ScreenFrames frames, long gameTime, String picture, Columns avoid) {
        frames.leadIn(gameTime, (machine, screens) -> null);
        long time = gameTime;
        Columns columns = frames.frame(time, ProcessorScreensClientGameTest::columns);
        for (int step = 0; !differ(columns, avoid); step++) {
            require(step < COLUMN_TRIES, picture + ": the columns stayed at " + columns);
            frames.frames(time + 1, time + COLUMN_STEP_TICKS, (machine, screens) -> null);
            time += COLUMN_STEP_TICKS;
            columns = frames.frame(time, ProcessorScreensClientGameTest::columns);
        }
        long at = time;
        double fill =
                frames.frame(
                        at,
                        (machine, screens) -> {
                            require(
                                    machine.isPowered() && machine.isActive() && !machine.isDark(),
                                    picture + ": the Processor must work with power");
                            requireWhole(screens, picture);
                            double progress =
                                    machine.progressFraction(
                                            0, at, ScreenFrames.FROZEN_PARTIAL_TICK);
                            require(
                                    Math.abs(screens.fill(PROGRESS) - progress) < TOLERANCE
                                            && progress > 0
                                            && progress < 1,
                                    picture
                                            + ": the progress meter shows "
                                            + screens.fill(PROGRESS)
                                            + ", the run is at "
                                            + progress);
                            requireWater(
                                    screens,
                                    ((ProcessorBlockEntity) machine).waterLevel(),
                                    picture);
                            return screens.fill(PROGRESS);
                        });
        frames.capture(picture, at);
        return new Work(fill, columns);
    }

    private static boolean differ(Columns columns, Columns avoid) {
        return Math.abs(columns.first() - avoid.first()) > TOLERANCE
                && Math.abs(columns.second() - avoid.second()) > TOLERANCE;
    }

    /**
     * One picture of work.
     *
     * @param progress the progress meter's fill
     * @param columns the fills of the two thin columns
     */
    private record Work(double progress, Columns columns) {}

    /**
     * The fills of the two thin columns of the right screen.
     *
     * @param first the left column's fill, 0 to 1
     * @param second the right column's fill, 0 to 1
     */
    private record Columns(double first, double second) {}

    /** Returns the fills of the two thin columns, each 0 to 1. */
    private static Columns columns(MachineBlockEntity machine, ScreenState screens) {
        Columns columns = new Columns(screens.fill(COLUMN_A), screens.fill(COLUMN_B));
        require(
                columns.first() >= 0
                        && columns.first() <= 1
                        && columns.second() >= 0
                        && columns.second() <= 1,
                "A column shows " + columns);
        return columns;
    }

    private static void showStopped(ProcessorScene scene, ScreenFrames frames) {
        int held;
        try (Restore _ = frames.freeze()) {
            int half =
                    scene.world
                            .getServer()
                            .computeOnServer(server ->
                                    processor(server.overworld())
                                                    .tasks()
                                                    .getFirst()
                                                    .currentRunTimeTicks()
                                            / 2);
            scene.advanceRunTo(half);
            scene.change(machine -> machine.setItem(SLOT_TEST_TUBE, ItemStack.EMPTY));
            frames.stepUntil(
                    machine -> !machine.isActive() && !machine.clock(0).running(),
                    SYNC_TIMEOUT_TICKS,
                    "The stop of the run");
            held =
                    scene.world
                            .getServer()
                            .computeOnServer(server -> {
                                var machine = processor(server.overworld());
                                int progress = machine.tasks().getFirst().progressTicks();
                                require(
                                        machine.isPowered()
                                                && progress >= half
                                                && machine.clock(0).ticksAtEdge() == progress,
                                        "The stopped run holds "
                                                + machine.clock(0)
                                                + " at "
                                                + progress
                                                + ", not "
                                                + half);
                                return progress;
                            });
        }
        scene.context.waitFor(
                client -> {
                    if (!(client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity m)) {
                        return false;
                    }
                    return m.isPowered()
                            && !m.isActive()
                            && !m.isDark()
                            && !m.clock(0).running()
                            && m.clock(0).ticksAtEdge() == held;
                },
                SYNC_TIMEOUT_TICKS);
        scene.context.waitTicks(SETTLE_TICKS);
        frames.live((machine, screens) -> {
            requireWhole(screens, "the stopped run");
            double share = (double) held / machine.clock(0).runTimeTicks();
            require(
                    Math.abs(screens.fill(PROGRESS) - share) < TOLERANCE,
                    "The stopped run's meter shows " + screens.fill(PROGRESS) + ", not " + share);
            return null;
        });
        frames.captureStill("f12_p8_stopped");
    }

    private static void showNoPower(ProcessorScene scene, ScreenFrames frames) {
        frames.cutPower();
        scene.world
                .getServer()
                .waitFor(server -> {
                    var machine = ProcessorScene.machine(server.overworld(), MASTER);
                    return !machine.isPowered() && !machine.isDark();
                });
        scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity m
                                && !m.isPowered()
                                && m.powerFlipGameTime() >= 0
                                && client.level.getGameTime() - m.powerFlipGameTime()
                                        > ScreenTimes.TURN_OFF,
                SYNC_TIMEOUT_TICKS);
        frames.live((machine, screens) -> {
            require(
                    screens.pictureLight() < TOLERANCE && screens.housingLight() < TOLERANCE,
                    "The unpowered Processor still shines: " + ScreenFrames.describe(screens));
            return null;
        });
        scene.context.runOnClient(client -> {
            require(
                    !processor(client.level).shownInput().isEmpty(),
                    "The no-power check needs a fossil in the slot");
            require(
                    Pictures.submittedItemSprites(client, MASTER).isEmpty(),
                    "The unpowered Processor draws its fossil on the dark left screen");
        });
        frames.captureStill("f12_p8_no_power");
    }

    private static void requireWhole(ScreenState screens, String what) {
        require(
                screens.height() > 1 - TOLERANCE && screens.width() > 1 - TOLERANCE,
                what + ": the picture is not whole: " + ScreenFrames.describe(screens));
    }

    private static void requireWater(ScreenState screens, int level, String what) {
        double share = (double) level / WATER_STEPS;
        require(
                Math.abs(screens.fill(WATER) - share) < TOLERANCE,
                what + ": the water meter shows " + screens.fill(WATER) + ", the tank " + share);
    }

    static ProcessorBlockEntity processor(BlockGetter level) {
        return ProcessorScene.machine(level, MASTER);
    }
}
