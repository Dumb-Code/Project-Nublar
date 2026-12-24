package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import net.dumbcode.projectnublar.block.LargeGeneratorCells;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.LargeGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.power.LargeGeneratorFixtures;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.LargeGeneratorDisplay;
import net.dumbcode.projectnublar.power.rule.LargeGeneratorDisplay.Phase;
import net.dumbcode.projectnublar.power.rule.LargeGeneratorDisplay.Reading;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Lines F3, H3 and H4 of the 0.0.34 checklist: the rear door of a Large Generator while it starts
 * and stops, and the overload by one Egg Printer (Max Upgraded) with a raised power draw.
 *
 * <p>In each strip the first frame is at the top left, and the frames run to the right, row by row.
 * Each shows the generator from behind and from its right side, where the flags, the buttons and
 * the lamps of the seven drawers are. There is one frame for each tick in which a digit, the bolt,
 * a lamp, a flag or a button of the door switches. The log names what switched.
 *
 * <ul>
 *   <li>{@code w34_f3_start}: the first start of a new generator. The door is dark, its two flags
 *       come up, the engine starts, the lamps come on, all three displays read 88, then the bolt
 *       comes back and the seven lamps of the drawers go on from the top and off again. The order
 *       is clear, with no part that flashes.
 *   <li>{@code w34_f3_stop}: the stop of a generator with energy left. The displays and the lamps
 *       stay lit, the output shows two dashes, the open button goes in and the bolt changes.
 *   <li>{@code w34_f3_dark}: a stop with no energy left. The three displays go dark one after the
 *       other, then the whole door is dark.
 *   <li>{@code w34_h3_before}: the generator runs beside the idle Egg Printer, with a power cable
 *       between the two.
 *   <li>{@code w34_h3_overload}: the output display is red and reads 99, and darker smoke comes
 *       out.
 *   <li>{@code w34_h3_trip}: the red bolt, two dashes and no smoke; the printer is dark.
 *   <li>{@code w34_h4_running}: the printer is gone and the generator runs as in the first picture.
 * </ul>
 */
public final class LargeGeneratorDoorAndTripClientGameTest implements FabricClientGameTest {
    private static final WindowSize DOOR_WINDOW = new WindowSize(720, 540, 1);
    private static final WindowSize TRIP_WINDOW = new WindowSize(1280, 720, 2);
    private static final int DOOR_COLUMNS = 4;

    private static final BlockPos CORE = new BlockPos(0, -60, 0);
    private static final Direction FACING = Direction.SOUTH;

    /** From behind and from the right side, which has the flags, the buttons and the drawers. */
    private static final Vec3 DOOR_VIEW = new Vec3(-0.7, 0.3, -1);

    /** Where each part of the door is, in the model's units. The others lie elsewhere. */
    private static final Map<String, AABB> PLACES =
            Map.of(
                    "stored digits", new AABB(-7.75, 25.55, 26.7, -4.25, 28.05, 26.8),
                    "output digits", new AABB(-1.75, 25.55, 26.7, 1.75, 28.05, 26.8),
                    "fuel digits", new AABB(4.25, 25.55, 26.7, 7.75, 28.05, 26.8),
                    "bolt", new AABB(-2.5, 12.05, 26.2, 2.5, 19.05, 26.6),
                    "lamps", new AABB(5, 14, 25.1, 6, 15, 25.2),
                    "tail lamps", new AABB(10.5, 11, 26.1, 12.5, 16, 26.2),
                    "charged flag", new AABB(15.5, 23, 12.25, 15.6, 24, 13.75),
                    "closed flag", new AABB(15.5, 23, 9.75, 15.6, 24, 11.25));

    private static final double DRAWER_TOP = 26.5;
    private static final double DRAWER_STEP = 2.5;

    /** The engine shakes the whole model at these ages, so every pixel can change. */
    private static final int SHAKE_FROM = 63;

    private static final int SHAKE_TO = 83;
    private static final int PIXEL_CHANGE = 8;
    private static final int LEAST_CHANGED_PIXELS = 3;

    /** The show after a start ends 146 ticks after the click. */
    private static final int START_WATCH_TICKS = 152;

    private static final int STOP_WATCH_TICKS = 24;

    private static final int LEAST_START_SWITCHES = 15;
    private static final int LEAST_STOP_SWITCHES = 4;
    private static final int TEST_NUMBER = 88;
    private static final int DRAWERS = 7;
    private static final String DRAWER = "drawer ";

    // H3: the cells of the printer reach west, so its second cell touches the cable.
    private static final BlockPos PRINTER = new BlockPos(4, -60, 0);
    private static final List<BlockPos> CABLES =
            List.of(new BlockPos(1, -60, 0), new BlockPos(2, -60, 0));
    private static final String DRAW_KEY = "power.machine_draw.printer.diamond";
    private static final int DRAW_FE = 1000;
    private static final Vec3 BESIDE_PRINTER = new Vec3(3.5, -60, -3.5);
    private static final Vec3 PUMP = LargeGeneratorCells.toWorld(CORE, FACING, 16, 22.5, 6.75);
    private static final Vec3 PUMP_FEET = new Vec3(PUMP.x - 2.5, -60, PUMP.z);
    private static final Vec3 TRIP_VIEW = new Vec3(0.35, 0.35, -1);

    /** About 20 seconds. */
    private static final int LEAST_OVERLOAD_TICKS = 300;

    private static final int MOST_OVERLOAD_TICKS = 500;
    private static final int OVERLOAD_TIMEOUT_TICKS = 100;
    private static final int PICTURE_AFTER_TICKS = 100;
    private static final int TRIP_SETTLE_TICKS = 40;
    private static final int SECOND_TICKS = 20;
    private static final int BLINK_TICKS = 10;
    private static final int STATE_TIMEOUT_TICKS = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        GapParts parts = new GapParts("The Large Generator's door and its trip");
        parts.run("F3", () -> door(context, parts));
        parts.run("H3 and H4", () -> overload(context, parts));
        parts.finish();
    }

    // F3: what switches on the rear door.

    private static void door(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = site.scene.processor.window(DOOR_WINDOW);
                    Restore _ = site.scene.narrowView()) {
                site.scene.input.gameMode(GameType.SPECTATOR);
                LargeGeneratorFixtures generator = site.place(CORE, FACING);
                site.server(_ -> generator.fuel(4));
                site.look(LargeGeneratorCells.footprint(CORE, FACING), DOOR_VIEW);
                site.scene.freeze();
                parts.run("F3 start", () -> start(site, generator));
                parts.run("F3 stop", () -> stop(site, generator, false));
                parts.run(
                        "F3 dark",
                        () -> {
                            // The generator runs again, so that this stop is a real one too.
                            clickPump(site, generator, State.STARTING);
                            step(site, START_WATCH_TICKS);
                            stop(site, generator, true);
                        });
            }
        }
    }

    private static void start(Site site, LargeGeneratorFixtures generator) {
        DoorWatch watch = new DoorWatch(site, "w34_f3_start");
        clickPump(site, generator, State.STARTING);
        watch.follow(START_WATCH_TICKS);
        watch.finish(LEAST_START_SWITCHES);
        Map<String, String> end = watch.look;
        require(
                end.get("bolt").equals("ON")
                        && end.get("lamps").equals("on")
                        && end.get("stored digits").equals("a number")
                        && end.get("output digits").equals("a number")
                        && end.get("fuel digits").equals("a number"),
                "The door is not lit at the end of the start: " + end);
    }

    /** Stops the running generator; {@code isEmpty} takes its energy away in the same tick. */
    private static void stop(Site site, LargeGeneratorFixtures generator, boolean isEmpty) {
        DoorWatch watch = new DoorWatch(site, isEmpty ? "w34_f3_dark" : "w34_f3_stop");
        clickPump(site, generator, State.OFF);
        if (isEmpty) {
            site.server(_ -> generator.core().getEnergyStorage().setEnergy(0));
        }
        watch.follow(STOP_WATCH_TICKS);
        watch.finish(LEAST_STOP_SWITCHES);
        String power = watch.look.get("power");
        require(
                power.equals(isEmpty ? "off" : "on"),
                "After the stop the light of the door is " + power + ": " + watch.look);
    }

    /** Clicks the pump on the server, as the other Large Generator scenes do. */
    private static void clickPump(Site site, LargeGeneratorFixtures generator, State expected) {
        site.act(_ -> {
            generator.pump();
            State state = generator.core().breakerState();
            require(state == expected, "The pump gave " + state + ", not " + expected);
            return null;
        });
    }

    /** Runs ticks of the stopped world and waits until the client shows the last one. */
    private static void step(Site site, int ticks) {
        long target = site.scene.onServer(level -> level.getGameTime()) + ticks;
        site.scene.input.command("tick step " + ticks);
        site.world
                .getServer()
                .waitFor(
                        server -> server.overworld().getGameTime() == target,
                        ticks + STATE_TIMEOUT_TICKS);
        site.world.getConnection().waitForClientboundPackets();
        // The client runs its own ticks of the step. A clock that is set before them goes on by
        // them, and until the frame after them the partial tick is not that of a stopped world.
        StoppedWorld.awaitStill(site.context);
        site.scene.freeze();
    }

    /** Returns what the client's renderer shows of each part of the door in a stopped world. */
    private static Map<String, String> doorLook(Minecraft client) {
        Reading reading = shownReading(client);
        int stored = LargeGeneratorDisplay.storedNumber(reading);
        int output = LargeGeneratorDisplay.outputNumber(reading);
        int fuel = LargeGeneratorDisplay.fuelNumber(reading);
        boolean isTest = stored == TEST_NUMBER && output == TEST_NUMBER && fuel == TEST_NUMBER;
        Map<String, String> look = new LinkedHashMap<>();
        look.put("power", onOrOff(LargeGeneratorDisplay.powered(reading)));
        look.put(
                "stored digits",
                digits(LargeGeneratorDisplay.storedShown(reading), stored, isTest));
        look.put(
                "output digits",
                digits(LargeGeneratorDisplay.outputDigitsShown(reading), output, isTest));
        look.put("fuel digits", digits(LargeGeneratorDisplay.fuelShown(reading), fuel, isTest));
        look.put("bolt", LargeGeneratorDisplay.bolt(reading).name());
        look.put("lamps", onOrOff(LargeGeneratorDisplay.lightsShown(reading)));
        look.put("tail lamps", onOrOff(LargeGeneratorDisplay.tailAndMarkerShown(reading)));
        look.put("harness lamp", onOrOff(LargeGeneratorDisplay.harnessShown(reading)));
        look.put("port lamps", onOrOff(LargeGeneratorDisplay.portLampsShown(reading)));
        for (int drawer = 1; drawer <= DRAWERS; drawer++) {
            look.put(DRAWER + drawer, onOrOff(LargeGeneratorDisplay.drawerShown(reading, drawer)));
        }
        look.put("charged flag", onOrOff(LargeGeneratorDisplay.chargedFlagShown(reading)));
        look.put("closed flag", onOrOff(LargeGeneratorDisplay.closedFlagShown(reading)));
        look.put("close button", LargeGeneratorDisplay.closePressed(reading) ? "in" : "out");
        look.put("open button", LargeGeneratorDisplay.openPressed(reading) ? "in" : "out");
        return look;
    }

    /** Returns the place of a part in the model's units, or null for one that the view hides. */
    private static @Nullable AABB place(String part) {
        if (!part.startsWith(DRAWER)) {
            return PLACES.get(part);
        }
        int drawer = Integer.parseInt(part.substring(DRAWER.length()));
        double top = DRAWER_TOP + 2 - DRAWER_STEP * (drawer - 1);
        return new AABB(15.4, top - 2, -16, 15.5, top, -7);
    }

    /** Returns the pixels that a box in the model's units covers in a picture of this view. */
    private static PixelBox onScreen(Minecraft client, AABB place) {
        int width = client.getWindow().getWidth();
        int height = client.getWindow().getHeight();
        AABB covered = null;
        for (double x : new double[] {place.minX, place.maxX}) {
            for (double y : new double[] {place.minY, place.maxY}) {
                for (double z : new double[] {place.minZ, place.maxZ}) {
                    Vec3 corner = LargeGeneratorCells.toWorld(CORE, FACING, x, y, z);
                    Vec3 seen = client.gameRenderer.projectPointToScreen(corner);
                    AABB point = new AABB(seen, seen);
                    covered = covered == null ? point : covered.minmax(point);
                }
            }
        }
        PixelBox box =
                new PixelBox(
                        (int) ((covered.minX + 1) / 2 * width),
                        (int) ((1 - covered.maxY) / 2 * height),
                        (int) Math.ceil((covered.maxX + 1) / 2 * width),
                        (int) Math.ceil((1 - covered.minY) / 2 * height));
        require(
                box.left() >= 0 && box.top() >= 0 && box.right() <= width && box.bottom() <= height,
                "The view cuts " + place + " at " + box);
        return box;
    }

    private static Reading shownReading(Minecraft client) {
        Reading reading = new Reading();
        Site.core(client.level, CORE)
                .read(reading, client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        return reading;
    }

    private static String onOrOff(boolean isOn) {
        return isOn ? "on" : "off";
    }

    private static String digits(boolean isShown, int number, boolean isTest) {
        if (!isShown) {
            return "off";
        }
        if (number < 0) {
            return "two dashes";
        }
        return isTest ? "the test 88" : "a number";
    }

    // H3 and H4: the overload by a real printer, the trip and the way back.

    private static void overload(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = printerDraw(site, DRAW_FE);
                    Restore _ = site.scene.processor.window(TRIP_WINDOW);
                    Restore _ = site.scene.narrowView()) {
                build(site);
                parts.run(
                        "H3",
                        () -> {
                            rig(site);
                            watchOverload(site);
                        });
                parts.run("H4", () -> startAgain(site));
            }
        }
    }

    /** Sets the draw of a printer with a diamond chip until the restore. */
    private static Restore printerDraw(Site site, int drawFe) {
        Object entry = NublarConfig.COMMON_SPEC.getValues().get(DRAW_KEY);
        if (!(entry instanceof ModConfigSpec.IntValue draw)) {
            throw new IllegalStateException("The common config has no number " + DRAW_KEY);
        }
        int before = site.scene.onServer(_ -> draw.getAsInt());
        site.server(_ -> draw.set(drawFe));
        return () -> site.server(_ -> draw.set(before));
    }

    private static void build(Site site) {
        site.scene.input.gameMode(GameType.CREATIVE);
        site.scene.input.command("projectnublar machine turbo off");
        LargeGeneratorFixtures generator = site.place(CORE, FACING);
        for (BlockPos cable : CABLES) {
            site.scene.processor.scene.place(cable, BlockInit.POWER_CONDUIT.get());
        }
        site.act(level -> {
            var player = site.scene.input.player();
            // The player looks south, so the printer faces north and reaches west.
            player.setYRot(Direction.SOUTH.toYRot());
            ItemStack item = new ItemStack(BlockInit.EGG_PRINTER.maxUpgradedItem().get());
            player.setItemInHand(InteractionHand.MAIN_HAND, item);
            var top =
                    new BlockHitResult(
                            Vec3.atCenterOf(PRINTER), Direction.UP, PRINTER.below(), false);
            item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
            require(
                    level.getBlockEntity(PRINTER) instanceof EggPrinterBlockEntity,
                    "The item placed no Egg Printer at " + PRINTER);
            return null;
        });
        Fixture.waitForMachine(site.context, PRINTER, EggPrinterFixtures.block());

        site.server(_ -> {
            generator.core().setItem(0, new ItemStack(Items.COAL_BLOCK, 4));
            generator.fill();
        });
        pressPump(site, State.STARTING);
        site.waitAge(CORE, Site.RUNNING_AGE);
        site.context.runOnClient(client -> {
            Reading reading = Site.reading(client, CORE);
            require(
                    reading.burning()
                            && !reading.overloaded()
                            && LargeGeneratorDisplay.storedNumber(reading) == 99,
                    "The generator does not run with a full buffer: " + hover(client));
        });
        show(site, "w34_h3_before");
    }

    /** Fills the printer by the tester command, given at a place beside the printer. */
    private static void rig(Site site) {
        site.scene.input.command(
                "execute as @p positioned %s %s %s run projectnublar machine rig egg_printer"
                        .formatted(BESIDE_PRINTER.x, BESIDE_PRINTER.y, BESIDE_PRINTER.z));
        site.world
                .getServer()
                .waitFor(
                        server -> printer(server.overworld()).powerDraw() > 0, STATE_TIMEOUT_TICKS);
        int draw = site.scene.onServer(level -> printer(level).powerDraw());
        require(draw == DRAW_FE, "The rigged printer draws " + draw + " FE, not " + DRAW_FE);
    }

    private static EggPrinterBlockEntity printer(BlockGetter level) {
        require(
                level.getBlockEntity(PRINTER) instanceof EggPrinterBlockEntity,
                "Missing the Egg Printer at " + PRINTER);
        return (EggPrinterBlockEntity) level.getBlockEntity(PRINTER);
    }

    private static void watchOverload(Site site) {
        site.context.waitFor(
                client -> Site.reading(client, CORE).overloaded(), OVERLOAD_TIMEOUT_TICKS);
        long start =
                site.context.computeOnClient(client -> {
                    require(
                            hover(client).contains("Overload"),
                            "The hover box says " + hover(client));
                    return client.level.getGameTime();
                });
        site.context.waitTicks(PICTURE_AFTER_TICKS);
        // The red digits blink, 5 ticks on and 5 off, and the picture comes a few ticks later.
        site.context.waitFor(
                client -> Site.reading(client, CORE).stateAge() % BLINK_TICKS < 1, SECOND_TICKS);
        site.context.runOnClient(client -> {
            Reading reading = Site.reading(client, CORE);
            Phase smoke = LargeGeneratorDisplay.phase(reading);
            float shake = LargeGeneratorDisplay.shakeDegrees(reading);
            GapParts.log(
                    "H3",
                    "on the overload: smoke %s, shake %.2f degrees, output number %d, red meter %s"
                            .formatted(
                                    smoke,
                                    shake,
                                    LargeGeneratorDisplay.outputNumber(reading),
                                    LargeGeneratorDisplay.overloadMeterShown(reading)));
            require(
                    smoke == Phase.RIDE
                            && shake > 0
                            && LargeGeneratorDisplay.overloadMeterShown(reading),
                    "The generator does not show its overload");
        });
        site.scene.picture("w34_h3_overload");

        site.context.waitFor(
                client -> Site.reading(client, CORE).state() == State.TRIPPED, MOST_OVERLOAD_TICKS);
        // The state age counts from the trip itself, so a late look does not count.
        long ticks =
                site.context.computeOnClient(client ->
                        client.level.getGameTime()
                                - (long) Site.reading(client, CORE).stateAge()
                                - start);
        GapParts.log("H3", "the trip came " + ticks + " ticks after the start of the overload");
        site.context.waitTicks(TRIP_SETTLE_TICKS);
        site.context.runOnClient(client ->
                require(hover(client).contains("Tripped"), "The hover box says " + hover(client)));
        site.scene.picture("w34_h3_trip");
        require(
                ticks >= LEAST_OVERLOAD_TICKS && ticks <= MOST_OVERLOAD_TICKS,
                "The overload lasted " + ticks + " ticks, not about 400");
    }

    /**
     * H4: takes the printer away, clears the trip and starts the engine, with two clicks. It needs
     * a trip, but not one at the right time.
     */
    private static void startAgain(Site site) {
        site.context.waitFor(
                client -> Site.reading(client, CORE).state() == State.TRIPPED, MOST_OVERLOAD_TICKS);
        site.server(level -> level.destroyBlock(PRINTER, false));
        site.context.waitFor(client -> client.level.getBlockState(PRINTER).isAir());
        pressPump(site, State.OFF);
        site.context.waitTicks(SECOND_TICKS);
        pressPump(site, State.STARTING);
        site.waitAge(CORE, Site.RUNNING_AGE);
        site.context.runOnClient(client -> {
            Reading reading = Site.reading(client, CORE);
            require(
                    reading.state() == State.ON && reading.burning() && !reading.overloaded(),
                    "The generator does not run again: " + hover(client));
            GapParts.log("H4", "after two clicks the generator says " + hover(client));
        });
        show(site, "w34_h4_running");
    }

    /** Clicks the pump with the right mouse button and an empty hand. */
    private static void pressPump(Site site, State expected) {
        site.scene.input.gameMode(GameType.CREATIVE);
        site.scene.input.give(Map.of());
        site.scene.input.useAt(
                PUMP_FEET,
                PUMP,
                hit -> LargeGeneratorCells.isPumpHit(CORE, FACING, hit.getLocation()));
        site.context.waitFor(
                client -> Site.reading(client, CORE).state() == expected, STATE_TIMEOUT_TICKS);
    }

    private static List<String> hover(Minecraft client) {
        return GeneratorHoverClientGameTest.hoverLines(client, CORE);
    }

    private static AABB tripBox() {
        return LargeGeneratorCells.footprint(CORE, FACING)
                .minmax(new AABB(PRINTER))
                .expandTowards(0, 1, 0);
    }

    private static void show(Site site, String name) {
        site.scene.input.gameMode(GameType.SPECTATOR);
        site.look(tripBox(), TRIP_VIEW);
        site.scene.picture(name);
    }

    /**
     * What the client shows of the door at one time.
     *
     * @param age the ticks since the state changed
     * @param look each part and its state
     */
    private record Moment(int age, Map<String, String> look) {}

    /** Takes a frame each time a part of the door switches. GameTest thread only. */
    private static final class DoorWatch {
        private final Site site;
        private final String name;
        private final FrameStrip strip = new FrameStrip(DOOR_COLUMNS);
        private final StringJoiner order = new StringJoiner("; ");
        private Map<String, String> look;
        private final List<String> undrawn = new ArrayList<>();
        private Path last;
        private int switches;

        DoorWatch(Site site, String name) {
            this.site = site;
            this.name = name;
            StoppedWorld.awaitStill(site.context);
            Moment before = moment();
            this.look = before.look();
            this.last = picture(before, name + "_000");
            this.strip.add(this.last, 1);
            GapParts.log("F3", name + " before the click: " + this.look);
        }

        void follow(int ticks) {
            for (int tick = 1; tick <= ticks; tick++) {
                step(this.site, 1);
                Moment now = moment();
                if (!now.look().equals(this.look)) {
                    take(now);
                }
            }
        }

        private Moment moment() {
            return this.site.context.computeOnClient(
                    client -> new Moment((int) shownReading(client).stateAge(), doorLook(client)));
        }

        /** Saves a picture that shows this moment and no other. */
        private Path picture(Moment shown, String file) {
            Path picture = this.site.still(file);
            Moment after = moment();
            require(
                    after.equals(shown),
                    "The world went on round the picture " + file + ": " + shown + ", " + after);
            return picture;
        }

        private void take(Moment moment) {
            int age = moment.age();
            Map<String, String> now = moment.look();
            StringJoiner changes = new StringJoiner(", ");
            now.forEach((part, state) -> {
                if (!state.equals(this.look.get(part))) {
                    changes.add(part + " " + state);
                    this.switches++;
                }
            });
            Path picture = picture(moment, "%s_%03d".formatted(this.name, age));
            BufferedImage before = Pictures.read(this.last);
            BufferedImage after = Pictures.read(picture);
            if (age < SHAKE_FROM || age > SHAKE_TO) {
                checkDrawn(age, now, before, after);
            }
            int pixels = Pictures.changedPixels(before, after).size();
            GapParts.log(
                    "F3",
                    "%s frame %d, age %d: %s (%d pixels changed)"
                            .formatted(this.name, this.strip.size() + 1, age, changes, pixels));
            this.order.add(age + ": " + changes);
            this.strip.add(picture, 1);
            this.look = now;
            this.last = picture;
        }

        /** Notes each part that switched while the pixels at its place stayed the same. */
        private void checkDrawn(
                int age, Map<String, String> now, BufferedImage before, BufferedImage after) {
            now.forEach((part, state) -> {
                AABB place = place(part);
                if (place == null || state.equals(this.look.get(part))) {
                    return;
                }
                PixelBox box = this.site.context.computeOnClient(client -> onScreen(client, place));
                int changed = 0;
                for (int y = box.top(); y < box.bottom(); y++) {
                    for (int x = box.left(); x < box.right(); x++) {
                        int step = Difference.distance(before.getRGB(x, y), after.getRGB(x, y));
                        changed += step > PIXEL_CHANGE ? 1 : 0;
                    }
                }
                String text =
                        "%s %s at age %d changes %d of the %d pixels at its place"
                                .formatted(part, state, age, changed, box.area());
                GapParts.log("F3", this.name + ": " + text);
                if (changed < LEAST_CHANGED_PIXELS) {
                    this.undrawn.add(text);
                }
            });
        }

        void finish(int leastSwitches) {
            this.strip.save(this.name);
            GapParts.log("F3", this.name + " order: " + this.order);
            require(
                    this.switches >= leastSwitches,
                    this.name + " switched only " + this.switches + " times: " + this.order);
            require(this.undrawn.isEmpty(), this.name + ": " + this.undrawn);
        }
    }
}
