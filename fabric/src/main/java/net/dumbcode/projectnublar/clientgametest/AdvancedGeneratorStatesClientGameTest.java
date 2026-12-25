package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.Pictures.Pixel;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Reading;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestInstances;
import net.minecraft.gametest.framework.RetryOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * F1.11b S1. Six Advanced Generators with their rear doors and right sides to the camera, and one more
 * beside a light and a wall.
 *
 * <p>The world stands still in each picture, at a tick in which every blinking part shows.
 *
 * <ul>
 *   <li>{@code f111b_s1_running_day}, left to right in the picture: off with 25 % energy, half load
 *       and idle. The picture {@code f111b_s1_running_reloaded} is the same view after a resource
 *       reload, and the code compares the two.
 *   <li>{@code f111b_s1_displays}: the rear door at half load. Left to right the displays read
 *       stored 99, output 50 and fuel 25 or a little less, with meters that grow from the bottom.
 *   <li>{@code f114_generator_bars}: the three displays straight from the rear. Beside, over and
 *       under each meter there is only the dark panel, and nothing of the green door.
 *   <li>{@code f114_generator_status_light}: the small amber light on the door, right of the
 *       screen, whole and in the middle of the picture.
 *   <li>{@code f111b_s1_faults_day} and {@code f111b_s1_faults_night}, left to right: a Sequencer
 *       with its Creative Generator, tripped, overload and a dark generator with no power.
 *   <li>{@code f111b_s1_front_light}: a dark generator at night, a glowstone near its plain front
 *       and a stone wall at its left side.
 *   <li>{@code f111b_s1_glass_and_water}: the glow of the rear door at night, through red glass on
 *       one half and water on the other half.
 *   <li>{@code f111b_s1_button_out} and {@code f111b_s1_button_in}: the close button beside the
 *       pump, before its press and pressed inward.
 *   <li>{@code f111b_s1_outline}: the crosshair on an upper end cell, with the outline of the whole
 *       model: along the hull, the doors and the two sockets, and not along the edges of the block.
 *   <li>{@code f111b_s1_far} and {@code f111b_s1_far_removed}: 66 blocks away with a running
 *       generator and without it. The code compares the two.
 * </ul>
 *
 * <p>Each load stands at the left socket, behind the generator in the pictures. One more load is
 * under the core of the idle generator, where there is no socket: it gets no power, and that
 * generator stays idle.
 */
public final class AdvancedGeneratorStatesClientGameTest implements FabricClientGameTest {
    private static final BlockPos IDLE = new BlockPos(0, -60, 0);
    private static final BlockPos HALF = new BlockPos(5, -60, 0);
    private static final BlockPos OFF = new BlockPos(10, -60, 0);
    private static final BlockPos DARK = new BlockPos(18, -60, 0);
    private static final BlockPos RIDING = new BlockPos(23, -60, 0);
    private static final BlockPos TRIPPED = new BlockPos(28, -60, 0);
    private static final BlockPos SEQUENCER = new BlockPos(33, -60, 0);
    private static final BlockPos LIT_BY_BLOCKS = new BlockPos(0, -60, -22);

    /** From a generator that faces south to a camera behind it, on its right side. */
    private static final Vec3 REAR_RIGHT = new Vec3(-0.5, 0.45, -1);

    /** The middle of the amber light on the rear door, in model units. */
    private static final Vec3 REAR_LIGHT = new Vec3(5.5, 14.5, 26.14);

    /** The left edge of each display's opening, seen from the rear, in model units. */
    private static final double[] DISPLAY_LEFT = {-8, -2, 4};

    /** Between the dark plate of a display and its meter, in model units. */
    private static final double DISPLAY_Z = 26.4;

    /** The two greens of the door and the hull. A lit face shows a shade of them. */
    private static final Set<Integer> HULL_COLOURS = Set.of(0x4F7E6A, 0x41705C);

    private static final int QUARTER_ENERGY_FE = 20_000;
    private static final int HALF_LOAD_FE = 400;
    private static final int OVERLOAD_FE = 1000;
    private static final int LOW_FUEL_PERCENT = 25;
    private static final int LOW_FUEL_TIMEOUT_TICKS = 700;
    private static final int TRIP_SETTLE_TICKS = 40;
    private static final int RELOAD_TIMEOUT_TICKS = 600;
    private static final int BUTTON_FREEZE_AGE = 40;
    private static final int BUTTON_OUT_AGE = 52;
    private static final int BUTTON_IN_AGE = 60;
    private static final int BUTTON_CHANGED_PIXELS = 20;
    private static final double FAR_BLOCKS = 64;
    private static final double FAR_PICTURE_SHARE = 0.25;
    private static final int FAR_CHANGED_PIXELS = 500;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = site.scene.processor.window(Site.WINDOW);
                    Restore _ = site.scene.narrowView()) {
                site.scene.input.gameMode(GameType.SPECTATOR);
                build(site);
                running(site);
                faults(site);
                litByBlocks(site);
                site.thaw();
                button(site);
                outline(site);
                far(site);
            }
        }
    }

    private static void build(Site site) {
        AdvancedGeneratorFixtures idle = site.place(IDLE, Direction.SOUTH);
        AdvancedGeneratorFixtures half = site.place(HALF, Direction.SOUTH);
        AdvancedGeneratorFixtures off = site.place(OFF, Direction.SOUTH);
        site.place(DARK, Direction.SOUTH);
        AdvancedGeneratorFixtures riding = site.place(RIDING, Direction.SOUTH);
        AdvancedGeneratorFixtures tripped = site.place(TRIPPED, Direction.SOUTH);
        site.place(LIT_BY_BLOCKS, Direction.SOUTH);
        site.act(level -> MachineChainClientGameTest.placeSequencer(level, SEQUENCER));
        Fixture.waitForMachine(site.context, SEQUENCER, BlockInit.SEQUENCER.block().get());

        site.load(half, HALF_LOAD_FE);
        site.load(idle, IDLE.below(), HALF_LOAD_FE);
        site.load(riding, OVERLOAD_FE);
        site.load(tripped, OVERLOAD_FE);
        site.server(level -> {
            off.core().buffer().setEnergy(QUARTER_ENERGY_FE);
            idle.fuel(1);
            // Planks burn out soon enough to show a low fuel meter.
            half.core().setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
            half.fill();
            riding.fuel(1);
            riding.fill();
            tripped.fuel(1);
            tripped.fill();
        });
        site.start(idle, half, riding, tripped);
        site.waitAge(RIDING, Site.RUNNING_AGE);
        // The network makes the same call when no reserve is left.
        site.server(level -> tripped.core().setTripped(true));
        site.context.waitTicks(TRIP_SETTLE_TICKS);
        site.context.waitFor(
                client -> {
                    Reading reading = Site.reading(client, HALF);
                    return reading.burning()
                            && AdvancedGeneratorDisplay.fuelNumber(reading) <= LOW_FUEL_PERCENT;
                },
                LOW_FUEL_TIMEOUT_TICKS);
        site.freezeAtBlink(RIDING);
    }

    private static void running(Site site) {
        site.expect(IDLE, "Idle", 99, 0);
        site.expect(HALF, "Working", 99, 50);
        site.expect(OFF, "Off", 25, -1);
        site.server(level -> {
            TestConsumerBlockEntity atSocket =
                    Site.consumer(
                            level,
                            Site.socket(
                                    HALF, Direction.SOUTH, AdvancedGeneratorCells.PORT_LEFT_CELL));
            TestConsumerBlockEntity underCore = Site.consumer(level, IDLE.below());
            require(
                    atSocket.receivedFe() > 0 && atSocket.isPowered(),
                    "The load at the socket got " + atSocket.receivedFe() + " FE");
            require(
                    underCore.receivedFe() == 0 && !underCore.isPowered(),
                    "The load under the core got " + underCore.receivedFe() + " FE");
        });
        site.look(Site.footprints(Direction.SOUTH, IDLE, HALF, OFF), REAR_RIGHT);
        Path before = site.still("f111b_s1_running_day");

        CompletableFuture<Void> reload =
                site.context.computeOnClient(Minecraft::reloadResourcePacks);
        site.context.waitFor(client -> reload.isDone(), RELOAD_TIMEOUT_TICKS);
        reload.join();
        site.context.waitFor(client -> client.gui.overlay() == null);
        site.world.getConnection().waitForChunksRender();
        site.requireSame(before, site.still("f111b_s1_running_reloaded"));

        site.context.runOnClient(client -> {
            int fuel = AdvancedGeneratorDisplay.fuelNumber(Site.reading(client, HALF));
            require(
                    fuel > 0 && fuel <= LOW_FUEL_PERCENT,
                    "The half-load generator shows the fuel number " + fuel);
        });
        site.look(
                Site.part(HALF, Direction.SOUTH, new Vec3(-10, 11, 25), new Vec3(10, 27, 28)),
                new Vec3(0, 0.1, -1));
        site.still("f111b_s1_displays");
        bars(site);
        statusLight(site);
    }

    /** P42: no point beside or under a meter shows the green of the door behind it. */
    private static void bars(Site site) {
        site.look(
                Site.part(HALF, Direction.SOUTH, new Vec3(-8.5, 20, 26), new Vec3(8.5, 29.1, 27)),
                new Vec3(0, 0, -1));
        Path picture = site.still("f114_generator_bars");
        for (double left : DISPLAY_LEFT) {
            // The meter covers the first pixel from Y 21.05 on. The panel is four pixels wide.
            for (double x = left + 0.4; x < left + 3.7; x += 0.3) {
                double lowest = 20.95;
                double highest = x < left + 1.1 ? lowest : 24.5;
                for (double y = lowest; y <= highest; y += 0.3) {
                    var pixel =
                            site.pixelAt(
                                    picture,
                                    AdvancedGeneratorCells.toWorld(
                                            HALF, Direction.SOUTH, x, y, DISPLAY_Z));
                    require(
                            !Pictures.isShadeOf(pixel.rgb(), HULL_COLOURS),
                            "The door shows in a display at " + x + ", " + y + ": " + pixel);
                }
            }
        }
    }

    /** P41: the light is amber, with more red than green. The door that hid it is green. */
    private static void statusLight(Site site) {
        site.look(
                Site.part(
                        HALF,
                        Direction.SOUTH,
                        REAR_LIGHT.subtract(2, 2, 0.1),
                        REAR_LIGHT.add(2, 2, 0.1)),
                new Vec3(0, 0, -1));
        Path picture = site.still("f114_generator_status_light");
        var pixel =
                site.pixelAt(
                        picture,
                        AdvancedGeneratorCells.toWorld(
                                HALF,
                                Direction.SOUTH,
                                REAR_LIGHT.x,
                                REAR_LIGHT.y,
                                REAR_LIGHT.z));
        int red = pixel.rgb() >> 16;
        int green = pixel.rgb() >> 8 & 0xFF;
        require(red > green + Pictures.CHANGE, "The rear status light is hidden: " + pixel);
    }

    private static void faults(Site site) {
        site.expect(DARK, "Off", 0, -1);
        site.expectOverload(RIDING);
        site.expect(TRIPPED, "Tripped", 99, -1);
        site.context.runOnClient(client ->
                require(
                        !AdvancedGeneratorDisplay.powered(Site.reading(client, DARK)),
                        "The generator with no power is lit"));
        AABB group =
                Site.footprints(Direction.SOUTH, DARK, RIDING, TRIPPED)
                        .minmax(new AABB(SEQUENCER.east()));
        site.look(group, REAR_RIGHT);
        site.still("f111b_s1_faults_day");
        site.scene.input.command("time set midnight");
        site.look(group, REAR_RIGHT);
        site.still("f111b_s1_faults_night");

        // Nothing flows while the ticks stand still.
        site.scene.input.command("fill 5 -60 -1 5 -59 -1 minecraft:red_stained_glass");
        site.scene.input.command("fill 4 -60 -1 4 -59 -1 minecraft:water");
        site.look(new AABB(4, -60, -1, 6, -58, 0), new Vec3(0, 0.1, -1));
        site.still("f111b_s1_glass_and_water");
        site.scene.input.command("fill 4 -60 -1 5 -59 -1 minecraft:air");
    }

    private static void litByBlocks(Site site) {
        site.scene.input.command("fill 1 -60 -22 1 -58 -19 minecraft:stone_bricks");
        site.scene.input.command("setblock 0 -60 -17 minecraft:glowstone");
        site.look(
                Site.footprints(Direction.SOUTH, LIT_BY_BLOCKS)
                        .minmax(new AABB(-1, -60, -17, 2, -57, -16)),
                new Vec3(-0.7, 0.9, 1));
        site.still("f111b_s1_front_light");
        site.scene.input.command("time set noon");
    }

    private static void button(Site site) {
        AdvancedGeneratorFixtures dark = site.fixture(DARK);
        site.start(dark);
        site.waitAge(DARK, BUTTON_FREEZE_AGE);
        site.freezeAtAge(DARK, BUTTON_OUT_AGE);
        site.look(
                Site.part(DARK, Direction.SOUTH, new Vec3(15, 19, 9), new Vec3(16, 24, 14.5)),
                new Vec3(-0.5, 0.2, -1));
        Path before = site.still("f111b_s1_button_out");
        site.advance(BUTTON_IN_AGE - BUTTON_OUT_AGE);
        Path pressed = site.still("f111b_s1_button_in");
        int changed = Pictures.changedPixels(Pictures.read(before), Pictures.read(pressed)).size();
        require(changed > BUTTON_CHANGED_PIXELS, "The press changed only " + changed + " pixels");
        site.thaw();
    }

    private static void outline(Site site) {
        BlockPos end = AdvancedGeneratorCells.cellPos(DARK, Direction.SOUTH, 9);
        site.scene.input.gameMode(GameType.CREATIVE);
        site.scene.input.aim(new Vec3(13.5, -60, -0.8), end, Direction.WEST);
        site.scene.processor.capture("f111b_s1_outline");
        site.scene.input.gameMode(GameType.SPECTATOR);
    }

    private static void far(Site site) {
        Vec3 target = AdvancedGeneratorCells.footprint(HALF, Direction.SOUTH).getCenter();
        site.scene.input.stand(new Vec3(target.x, -56, -FAR_BLOCKS), target);
        site.world.getConnection().waitForChunksRender();
        site.context.runOnClient(client -> {
            double distance = client.gameRenderer.mainCamera().position().distanceTo(target);
            require(
                    distance > 64 && Site.reading(client, HALF).burning(),
                    "Expected a running generator over 64 blocks away, not at " + distance);
        });
        Path there = site.still("f111b_s1_far");
        site.act(level -> level.removeBlock(HALF, false));
        site.context.waitFor(client -> client.level.getBlockState(HALF).isAir());
        Path gone = site.still("f111b_s1_far_removed");
        Site.requireDrawn(there, gone, FAR_PICTURE_SHARE, FAR_CHANGED_PIXELS);
    }

    /**
     * The five F1.11b playtests' generators, clock and camera. GameTest thread only, but for the
     * static look-ups, which name their thread. The player is a spectator between the pictures.
     */
    static final class Site {
        static final WindowSize WINDOW = new WindowSize(1920, 1080, 2);

        /** The age at which the power-on show is over and the load has reached the client. */
        static final int RUNNING_AGE = 170;

        /** Two pictures of a world that stands still differ by at most this many pixels. */
        private static final int SAME_PICTURE_PIXELS = 200;

        /** The common period of all blinks, and an age in it at which every part shows. */
        private static final int BLINK_PERIOD_TICKS = 20;

        private static final int ALL_SHOWN_TICK = 2;
        private static final int AGE_TIMEOUT_TICKS = 300;

        final ClientGameTestContext context;
        final TestSingleplayerContext world;

        /** The floor, the camera and the pictures of the placed-egg playtests. */
        final EggScene scene;

        Site(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            this.scene = new EggScene(context, world);
            this.scene.input.command("time set noon");
        }

        /** Runs a step on the server thread. */
        void server(Consumer<ServerLevel> step) {
            this.world.getServer().runOnServer(server -> step.accept(server.overworld()));
        }

        /** Runs a step on the server with a creative player, then empties the player's hand. */
        <T> T act(Function<ServerLevel, T> step) {
            return this.scene.onServer(level -> {
                var player = this.scene.input.player();
                GameType before = player.gameMode.getGameModeForPlayer();
                player.setGameMode(GameType.CREATIVE);
                try {
                    return step.apply(level);
                } finally {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.setGameMode(before);
                }
            });
        }

        /** Places a generator with its item and waits until the client has all sixteen cells. */
        AdvancedGeneratorFixtures place(BlockPos core, Direction facing) {
            AdvancedGeneratorFixtures placed =
                    act(level ->
                            AdvancedGeneratorFixtures.place(
                                    new WorldHelper(level),
                                    this.scene.input.player(),
                                    core,
                                    facing));
            this.context.waitFor(client -> isWhole(client.level, core, facing));
            return placed;
        }

        private static boolean isWhole(BlockGetter level, BlockPos core, Direction facing) {
            if (!(level.getBlockEntity(core) instanceof AdvancedGeneratorBlockEntity)) {
                return false;
            }
            for (int cell = 0; cell < AdvancedGeneratorCells.CELLS; cell++) {
                var state = level.getBlockState(AdvancedGeneratorCells.cellPos(core, facing, cell));
                if (!state.is(BlockInit.ADVANCED_GENERATOR.get())
                        || state.getValue(AdvancedGeneratorBlock.FACING) != facing
                        || state.getValue(AdvancedGeneratorBlock.CELL) != cell) {
                    return false;
                }
            }
            return true;
        }

        /** Returns the fixture of a generator that stands. */
        AdvancedGeneratorFixtures fixture(BlockPos core) {
            return this.scene.onServer(level ->
                    new AdvancedGeneratorFixtures(
                            new WorldHelper(level), this.scene.input.player(), core(level, core)));
        }

        /** Puts a consumer at the outer face of the left socket. */
        TestConsumerBlockEntity load(AdvancedGeneratorFixtures generator, int demandFe) {
            return load(generator, leftSocket(generator), demandFe);
        }

        /**
         * Puts a copper cable at the left socket and a consumer in the floor under the cable, so
         * that the socket stays in view. The cable's loss adds 0.25 % to the load.
         */
        TestConsumerBlockEntity loadByCable(AdvancedGeneratorFixtures generator, int demandFe) {
            BlockPos cable = leftSocket(generator);
            this.scene.processor.scene.place(cable, BlockInit.POWER_CONDUIT.get());
            return load(generator, cable.below(), demandFe);
        }

        private static BlockPos leftSocket(AdvancedGeneratorFixtures generator) {
            return socket(
                    generator.core().getBlockPos(),
                    generator.core().getBlockState().getValue(AdvancedGeneratorBlock.FACING),
                    AdvancedGeneratorCells.PORT_LEFT_CELL);
        }

        /** Returns the place outside a socket cell, where a cable or a machine gets power. */
        static BlockPos socket(BlockPos core, Direction facing, int cell) {
            Direction side = AdvancedGeneratorCells.socketFace(facing, cell);
            require(side != null, "Cell " + cell + " has no socket");
            return AdvancedGeneratorCells.cellPos(core, facing, cell).relative(side);
        }

        /** Returns the consumer at a place. Server thread only. */
        static TestConsumerBlockEntity consumer(BlockGetter level, BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof TestConsumerBlockEntity consumer) {
                return consumer;
            }
            throw new IllegalStateException("Missing the load at " + pos);
        }

        /**
         * Puts a consumer with this rated draw at a place. It keeps what it gets, so it is soon
         * full: the load stays and the generators' buffers no longer change with it.
         */
        TestConsumerBlockEntity load(AdvancedGeneratorFixtures generator, BlockPos pos, int demandFe) {
            return this.scene.onServer(level -> {
                var consumer = generator.consumers(List.of(pos), demandFe).getFirst();
                consumer.setDrainFePerTick(0);
                return consumer;
            });
        }

        /** Clicks the pumps in one tick, so that the generators have the same age. */
        void start(AdvancedGeneratorFixtures... generators) {
            act(level -> {
                for (AdvancedGeneratorFixtures generator : generators) {
                    generator.pump();
                    require(
                            generator.core().breakerState() == State.STARTING,
                            "The pump did not start " + generator.core().getBlockPos());
                }
                return null;
            });
        }

        /** Waits until the client's generator has started this many ticks ago. */
        void waitAge(BlockPos core, int ageTicks) {
            this.context.waitFor(
                    client -> {
                        Reading reading = reading(client, core);
                        return (reading.state() == State.ON || reading.state() == State.STARTING)
                                && reading.stateAge() >= ageTicks;
                    },
                    AGE_TIMEOUT_TICKS);
        }

        /** Uses one item on the display end as a player does. */
        void use(AdvancedGeneratorFixtures generator, Item item) {
            act(level -> {
                var player = this.scene.input.player();
                var stack = new ItemStack(item);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                BlockPos core = generator.core().getBlockPos();
                Direction rear =
                        level.getBlockState(core)
                                .getValue(AdvancedGeneratorBlock.FACING)
                                .getOpposite();
                var hit = new BlockHitResult(PlayerInput.faceCentre(core, rear), rear, core, false);
                InteractionResult result =
                        player.gameMode.useItemOn(
                                player, level, stack, InteractionHand.MAIN_HAND, hit);
                require(result == InteractionResult.SUCCESS, item + " on " + core + ": " + result);
                return null;
            });
        }

        /** Stops the ticks, then moves the clock on until every blinking part shows. */
        void freezeAtBlink(BlockPos core) {
            this.scene.freeze();
            advance(Math.floorMod(ALL_SHOWN_TICK - age(core), BLINK_PERIOD_TICKS));
        }

        /** Stops the ticks, then moves the clock on to an age that is not yet over. */
        void freezeAtAge(BlockPos core, int ageTicks) {
            this.scene.freeze();
            int ahead = ageTicks - age(core);
            require(ahead >= 0, core + " is " + -ahead + " ticks past the age " + ageTicks);
            advance(ahead);
        }

        private int age(BlockPos core) {
            return this.context.computeOnClient(client -> (int) reading(client, core).stateAge());
        }

        /**
         * Moves the stopped world's clock on. The server's own clock moves too, because it sends
         * its time to the client every 20 ticks, also while the ticks stand still.
         */
        void advance(long ticks) {
            long now =
                    this.scene.onServer(level -> {
                        var server = level.getServer();
                        long time = level.getGameTime() + ticks;
                        server.getWorldData().overworldData().setGameTime(time);
                        server.forceGameTimeSynchronization();
                        return time;
                    });
            this.context.waitFor(client -> client.level.getGameTime() == now);
            this.context.runOnClient(client -> ClientClock.restart(client.level));
        }

        /** Lets the ticks run again. */
        void thaw() {
            this.scene.input.command("tick unfreeze");
            this.context.waitFor(client -> !client.level.tickRateManager().isFrozen());
        }

        /** Fits a box into the picture, seen from this direction. */
        void look(AABB box, Vec3 direction) {
            this.scene.look(box, direction);
        }

        /** Saves a picture with no HUD and no smoke. */
        Path still(String name) {
            this.context.runOnClient(client -> client.particleEngine.clearParticles());
            return this.scene.picture(name);
        }

        /** Requires the hover box's state word and the two numbers; -1 stands for two dashes. */
        void expect(BlockPos core, String word, int stored, int output) {
            expect(core, List.of(word), stored, output);
        }

        /**
         * Requires the overload's sentence and the two numbers of a full generator that is 200 FE
         * per tick short. Its reserve pays 396 ticks, so the sentence says 20 s. A stopped clock
         * that was moved on to a blink can say 19 s.
         */
        void expectOverload(BlockPos core) {
            expect(core, List.of("Overload: trips in 20 s", "Overload: trips in 19 s"), 99, 99);
        }

        private void expect(BlockPos core, List<String> words, int stored, int output) {
            this.context.runOnClient(client -> {
                List<String> lines = GeneratorHoverClientGameTest.hoverLines(client, core);
                Reading reading = reading(client, core);
                int shownStored = AdvancedGeneratorDisplay.storedNumber(reading);
                int shownOutput = AdvancedGeneratorDisplay.outputNumber(reading);
                require(
                        !Collections.disjoint(lines, words)
                                && shownStored == stored
                                && shownOutput == output,
                        "Expected "
                                + words
                                + ", "
                                + stored
                                + " and "
                                + output
                                + " at "
                                + core
                                + ", not "
                                + lines
                                + ", "
                                + shownStored
                                + " and "
                                + shownOutput);
            });
        }

        /**
         * Returns the pixel of a picture that shows this point of the world. The camera must still
         * be where it took the picture, and nothing may lie in front of the point.
         */
        Pixel pixelAt(Path picture, Vec3 point) {
            var image = Pictures.read(picture);
            return this.context.computeOnClient(client -> {
                var camera = client.gameRenderer.mainCamera();
                Vec3 ray = point.subtract(camera.position());
                Vector4f clip =
                        new Vector4f((float) ray.x, (float) ray.y, (float) ray.z, 1F)
                                .mul(camera.getViewRotationProjectionMatrix(new Matrix4f()));
                int x = (int) ((clip.x / clip.w + 1) / 2 * image.getWidth());
                int y = (int) ((1 - clip.y / clip.w) / 2 * image.getHeight());
                require(
                        clip.w > 0
                                && x >= 0
                                && x < image.getWidth()
                                && y >= 0
                                && y < image.getHeight(),
                        point + " is not in " + picture);
                return new Pixel(x, y, image.getRGB(x, y) & 0xFF_FF_FF);
            });
        }

        /** Requires that two pictures of the stopped world are the same. */
        void requireSame(Path before, Path after) {
            int changed =
                    Pictures.changedPixels(Pictures.read(before), Pictures.read(after)).size();
            require(
                    changed <= SAME_PICTURE_PIXELS,
                    changed + " pixels differ between " + before + " and " + after);
        }

        /** Requires that a generator's removal changed the middle part of the picture. */
        static void requireDrawn(Path there, Path gone, double share, int leastPixels) {
            var image = Pictures.read(there);
            var middle = Pictures.middle(image, share);
            long changed =
                    Pictures.changedPixels(image, Pictures.read(gone)).stream()
                            .filter(middle::contains)
                            .count();
            require(
                    changed >= leastPixels,
                    "Only " + changed + " pixels of the generator show in " + there);
        }

        /** Returns the generator at a core. Only on the thread of the level. */
        static AdvancedGeneratorBlockEntity core(BlockGetter level, BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof AdvancedGeneratorBlockEntity generator) {
                return generator;
            }
            throw new IllegalStateException("Missing the Advanced Generator at " + pos);
        }

        /** Returns what the client's renderer reads at this tick. Client thread only. */
        static Reading reading(Minecraft client, BlockPos pos) {
            Reading reading = new Reading();
            core(client.level, pos).read(reading, 0);
            return reading;
        }

        /** Returns the box around generators that have one facing. */
        static AABB footprints(Direction facing, BlockPos first, BlockPos... others) {
            AABB box = AdvancedGeneratorCells.footprint(first, facing);
            for (BlockPos other : others) {
                box = box.minmax(AdvancedGeneratorCells.footprint(other, facing));
            }
            return box;
        }

        /** Returns the world box between two corners in model units. */
        static AABB part(BlockPos core, Direction facing, Vec3 from, Vec3 to) {
            return new AABB(
                    AdvancedGeneratorCells.toWorld(core, facing, from.x, from.y, from.z),
                    AdvancedGeneratorCells.toWorld(core, facing, to.x, to.y, to.z));
        }
    }

    /** Lets the server GameTests' fixtures work at world positions, with no test arena. */
    private static final class WorldHelper extends GameTestHelper {
        WorldHelper(ServerLevel level) {
            super(
                    new GameTestInfo(
                            level.registryAccess().getOrThrow(GameTestInstances.ALWAYS_PASS),
                            Rotation.NONE,
                            level,
                            RetryOptions.noRetries()));
        }

        @Override
        public BlockPos absolutePos(BlockPos pos) {
            return pos;
        }
    }
}
