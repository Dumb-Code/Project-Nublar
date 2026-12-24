package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorPlay.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * F1.8 X4, X5 and X6. One honest run. A player places the finished Incubator and a Creative
 * Generator beside it, opens the screen, and with the mouse adds leaves, a hot bulb and nine eggs
 * of all six species. The whole incubation of {@value #RUN_TICKS} ticks then runs in the level's
 * own ticks, and the player adds more leaves when few are left. No state is set by the test.
 *
 * <p>The client GameTest harness ties each server tick to a client tick of 50 ms, so {@code tick
 * sprint} and {@code tick rate} make nothing faster here and the run would take 15 minutes. The
 * test calls {@code ServerLevel.tick} itself, {@value #BATCH_TICKS} times in a row: the same code
 * with the same game time, only with no wait. The world is frozen between two batches, so the test
 * sees every tick of the run.
 *
 * <p>X4: each egg stays at its spot and becomes an incubated or a Cracked Artificial Egg, {@value
 * #RUN_TICKS} ticks after it went in. The tolerance is the few ticks between the readings of the
 * clock before and after the click of that egg, because the packet of the click lands in one of
 * them, and {@value #EDGE_TICKS} more for the tick in which the egg starts and the one that ends
 * it. X5: the arm turns each egg as often as the interval of the config fits into the run, with the
 * turn itself added, both with no queue and with the longest queue of nine eggs. X6: the plant
 * matter used is the use per minute of the config over the ticks in which an egg incubated.
 *
 * <ul>
 *   <li>{@code f18_x4_screen_start}: the screen with nine eggs on the bed, a hot bulb in the left
 *       upgrade slot, the green chip "Incubating" and 16 or 15 plant matter.
 *   <li>{@code f18_x4_nest_start}: the closed Incubator from above: nine eggs in leaves under the
 *       glass dome, the arm at rest beside it.
 *   <li>{@code f18_x4_screen_third}, {@code f18_x4_nest_third}: after 6,300 ticks: the same nine
 *       eggs at the same places, some of them turned; in the world the arm can be at work and the
 *       dome up.
 *   <li>{@code f18_x4_screen_two_thirds}, {@code f18_x4_nest_two_thirds}: after 12,000 ticks: the
 *       same nine eggs at the same places.
 *   <li>{@code f18_x4_screen_end}: nine incubated or cracked eggs at the same places, and the chip
 *       "Egg ready", or "Egg died" when one is cracked.
 *   <li>{@code f18_x4_nest_end}: the same nine eggs in the nest, the dome shut and the arm at rest.
 * </ul>
 */
public final class IncubatorWholeRunClientGameTest implements FabricClientGameTest {
    private static final int RUN_TICKS = 18_000;
    private static final int BATCH_TICKS = 100;
    private static final int EDGE_TICKS = 2;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        SceneParts parts = new SceneParts("IncubatorWholeRun");
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            IncubatorPlay play = new IncubatorPlay(context, world);
            try (Restore _ = play.scene.window(Run.WINDOW)) {
                Run run = new Run(play);
                run.prepare();
                run.finish();
                parts.run("X4", run::checkEggs);
                parts.run("X5", run::checkArm);
                parts.run("X6", run::checkPlantMatter);
            }
        }
        parts.finish();
    }

    /** The run and all that the test saw of it. The arrays have one entry for each egg place. */
    private static final class Run {
        static final WindowSize WINDOW = new WindowSize(1290, 1080, 3);

        private static final int FIRST_EGG_SLOT = 18;
        private static final int LEAVES_SLOT = 9;
        private static final int MORE_LEAVES_SLOT = 10;
        private static final int BULB_SLOT = 11;
        private static final int LEAVES = 16;
        private static final int LOW_GAUGE = 2;

        /** In the first chain of turns, which starts 6,000 ticks after the first egg. */
        private static final int THIRD_TICKS = 6300;

        private static final int TWO_THIRDS_TICKS = 12_000;
        private static final int TICKS_PER_MINUTE = 1200;

        /** Room for the turn that can run at the end, the return of the arm and the lid. */
        private static final int REST_TICKS = 400;

        private static final int MOST_TICKS = RUN_TICKS + 2 * TICKS_PER_MINUTE;
        private static final long NOT_YET = -1;

        private final IncubatorPlay play;

        /** The clock just before the click of each egg. */
        private final long[] beforeClick = new long[EGG_PLACES];

        /** The clock once both sides show each egg on the bed. */
        private final long[] afterClick = new long[EGG_PLACES];

        private final long[] doneAt = new long[EGG_PLACES];
        private final EggSpot[] spots = new EggSpot[EGG_PLACES];
        private final int[] turnsStarted = new int[EGG_PLACES];
        private final int[] turnsDone = new int[EGG_PLACES];
        private final float[] spins = new float[EGG_PLACES];
        private final StringBuilder faults = new StringBuilder();
        private ArmEvent arm = ArmEvent.AT_REST;
        private long startedAt;
        private long workedTicks;
        private int leavesGiven;

        Run(IncubatorPlay play) {
            this.play = play;
            Arrays.fill(doneAt, NOT_YET);
        }

        /** Does all that the player does before the run, with the mouse. */
        void prepare() {
            play.calmWorld();
            PlayerInput input = play.input;
            input.gameMode(GameType.CREATIVE);
            input.give(
                    Map.of(
                            0,
                            new ItemStack(BlockInit.INCUBATOR.assembledItem().get()),
                            1,
                            new ItemStack(BlockInit.CREATIVE_GENERATOR.get())));
            input.select(0);
            input.useOn(IncubatorPlay.standBefore(MASTER), MASTER.below(), Direction.UP);
            Fixture.waitForMachine(play.context, MASTER, IncubatorFixtures.block());
            BlockPos source = MASTER.east();
            input.select(1);
            input.useOn(IncubatorPlay.standBefore(source), source.below(), Direction.UP);
            Fixture.waitForMachine(play.context, source, BlockInit.CREATIVE_GENERATOR.get());
            input.gameMode(GameType.SURVIVAL);

            Map<Integer, ItemStack> stacks = new HashMap<>();
            stacks.put(LEAVES_SLOT, new ItemStack(Items.OAK_LEAVES, LEAVES));
            stacks.put(MORE_LEAVES_SLOT, new ItemStack(Items.OAK_LEAVES, 2 * LEAVES));
            stacks.put(BULB_SLOT, new ItemStack(ItemInit.HOT_BULB.get()));
            for (int egg = 0; egg < EGG_PLACES; egg++) {
                stacks.put(
                        FIRST_EGG_SLOT + egg,
                        IncubatorMachine.unincubatedEgg(
                                IncubatorPlay.NINE_SPECIES.get(egg).type()));
            }
            input.give(stacks);
            play.openByHand();
            move(LEAVES_SLOT, SLOT_PLANT_MATTER);
            leavesGiven = LEAVES;
            move(BULB_SLOT, SLOT_BULB);
            play.context.waitFor(client -> IncubatorPlay.menu(client).plantMatter() == LEAVES);
            for (int egg = 0; egg < EGG_PLACES; egg++) {
                GuiPoint wish = IncubatorPlay.NINE.get(egg);
                long before = gameTime();
                int place = play.placeEgg(FIRST_EGG_SLOT + egg, wish.x(), wish.y());
                beforeClick[place] = before;
                afterClick[place] = gameTime();
            }
        }

        /** Moves a stack of the inventory into a slot of the machine with two clicks. */
        private void move(int inventoryIndex, int machineSlot) {
            play.input.clickSlot(play.input.inventorySlot(inventoryIndex), GLFW_MOUSE_BUTTON_LEFT);
            play.input.clickSlot(machineSlot, GLFW_MOUSE_BUTTON_LEFT);
            play.context.runOnClient(client ->
                    require(
                            client.player.containerMenu.getCarried().isEmpty(),
                            "Slot " + machineSlot + " left a stack on the cursor"));
            play.input.parkMouse();
        }

        private long gameTime() {
            return play.world
                    .getServer()
                    .computeOnServer(server -> server.overworld().getGameTime());
        }

        /** Runs the incubation to its end and saves the pictures on the way. */
        void finish() {
            play.input.parkMouse();
            play.context.waitTicks(2);
            play.scene.capture("f18_x4_screen_start");
            play.closeAnyScreen();
            // A frozen world would hold the lid where the open screen has it.
            awaitClosedLid();
            try (Restore _ = play.scene.frozenTicks()) {
                startedAt = gameTime();
                play.world.getServer().runOnServer(this::remember);
                nest("start");
                runTo(THIRD_TICKS);
                picture("third");
                runTo(TWO_THIRDS_TICKS);
                picture("two_thirds");
                runTo(MOST_TICKS);
                batch(REST_TICKS);
            }
            play.context.waitTicks(2);
            play.openByHand();
            play.input.parkMouse();
            play.context.waitTicks(2);
            play.scene.capture("f18_x4_screen_end");
            play.closeAnyScreen();
            awaitClosedLid();
            nest("end");
        }

        private void awaitClosedLid() {
            play.context.waitFor(client -> {
                var machine = IncubatorPlay.machine(client.level);
                return !machine.lid().up() && !machine.lid().moving(client.level.getGameTime());
            });
        }

        /** Takes the state of the nine eggs as the start of what the test watches. */
        private void remember(MinecraftServer server) {
            var machine = IncubatorPlay.machine(server);
            require(
                    machine.clock(0).runTimeTicks() == RUN_TICKS,
                    "With the hot bulb a run takes " + machine.clock(0).runTimeTicks());
            for (int place = 0; place < EGG_PLACES; place++) {
                require(
                        machine.eggKind(place) == EggKind.INCUBATING
                                && machine.eggSpot(place) != null,
                        "The run starts with no egg at place " + place);
                spots[place] = machine.eggSpot(place);
                spins[place] = machine.eggSpin(place);
                workedTicks = Math.max(workedTicks, IncubatorFixtures.progress(machine, place));
            }
            require(machine.isPowered(), "The Creative Generator does not feed the Incubator");
            Constants.LOG.info(
                    "[F18] X4 the run starts at {} with {}",
                    server.overworld().getGameTime(),
                    IncubatorPlay.bed(machine));
        }

        /** Runs batches up to a time since the start, or until no egg incubates any more. */
        private void runTo(int ticks) {
            while (gameTime() - startedAt < ticks && !allDone()) {
                batch(BATCH_TICKS);
                int gauge =
                        play.world
                                .getServer()
                                .computeOnServer(
                                        server -> IncubatorPlay.machine(server).plantMatter());
                if (gauge <= LOW_GAUGE && leavesGiven == LEAVES) {
                    refill();
                }
            }
        }

        private boolean allDone() {
            return Arrays.stream(doneAt).noneMatch(time -> time == NOT_YET);
        }

        /** The frozen machine takes the leaves from the slot in the next batch. */
        private void refill() {
            play.openByHand();
            move(MORE_LEAVES_SLOT, SLOT_PLANT_MATTER);
            leavesGiven += 2 * LEAVES;
            play.closeAnyScreen();
            Constants.LOG.info("[F18] X6 leaves added at {}", gameTime() - startedAt);
        }

        private void batch(int ticks) {
            play.world
                    .getServer()
                    .runOnServer(server -> {
                        var level = server.overworld();
                        var rate = server.tickRateManager();
                        rate.setFrozen(false);
                        // The manager tells the level about it only in its own tick.
                        rate.tick();
                        for (int tick = 0; tick < ticks; tick++) {
                            level.tick(() -> true);
                            watch(IncubatorPlay.machine(server), level.getGameTime());
                        }
                        rate.setFrozen(true);
                        rate.tick();
                        server.forceGameTimeSynchronization();
                    });
            play.world.getConnection().waitForClientboundPackets();
        }

        /** Notes what changed in this tick. Server thread only. */
        private void watch(IncubatorBlockEntity machine, long gameTime) {
            ArmEvent now = machine.armEvent();
            if (now.kind() == ArmEvent.Kind.TURN && !now.equals(arm)) {
                turnsStarted[now.place()]++;
            }
            arm = now;
            boolean works = false;
            for (int place = 0; place < EGG_PLACES; place++) {
                EggKind kind = machine.eggKind(place);
                // The tick in which an egg ends is its last tick of work.
                works |= doneAt[place] == NOT_YET;
                if (!spots[place].equals(machine.eggSpot(place))) {
                    fault(gameTime, "place " + place + " moved to " + machine.eggSpot(place));
                    spots[place] = machine.eggSpot(place);
                }
                if (machine.eggSpin(place) != spins[place]) {
                    spins[place] = machine.eggSpin(place);
                    turnsDone[place]++;
                }
                if (kind == EggKind.NONE) {
                    fault(gameTime, "the egg of place " + place + " vanished");
                }
                if (kind != EggKind.INCUBATING && doneAt[place] == NOT_YET) {
                    doneAt[place] = gameTime;
                }
            }
            if (works) {
                workedTicks++;
                if (machine.isDark() || machine.plantMatter() == 0) {
                    fault(gameTime, "the machine stood still");
                }
            }
        }

        private void fault(long gameTime, String what) {
            // Enough to explain a fault. One that stays would fill the log.
            if (faults.length() < 1000) {
                faults.append(gameTime - startedAt).append(": ").append(what).append("; ");
            }
        }

        private void picture(String name) {
            play.openByHand();
            play.input.parkMouse();
            play.context.waitTicks(2);
            play.scene.capture("f18_x4_screen_" + name);
            play.closeAnyScreen();
            nest(name);
        }

        private void nest(String name) {
            play.worldPicture(
                    "f18_x4_nest_" + name,
                    IncubatorBuildAndTurnClientGameTest.OPEN,
                    new Vec3(-0.2, 0.9, -1));
        }

        // The checks.

        void checkEggs() {
            StringBuilder wrong = new StringBuilder(faults);
            int ready = 0;
            for (int place = 0; place < EGG_PLACES; place++) {
                int slot = place;
                ItemStack stack =
                        play.world
                                .getServer()
                                .computeOnServer(server ->
                                        IncubatorPlay.machine(server).getItem(slot).copy());
                long least = doneAt[place] - afterClick[place];
                long most = doneAt[place] - beforeClick[place];
                Constants.LOG.info(
                        "[F18] X4 place {}: {} after {} to {} ticks", place, stack, least, most);
                ready += stack.is(ItemInit.INCUBATED_EGG.get()) ? 1 : 0;
                if (stack.getCount() != 1
                        || !stack.is(ItemInit.INCUBATED_EGG.get())
                                && !stack.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get())) {
                    wrong.append("place ").append(place).append(" holds ").append(stack);
                }
                if (doneAt[place] == NOT_YET
                        || least > RUN_TICKS + EDGE_TICKS
                        || most < RUN_TICKS - EDGE_TICKS) {
                    wrong.append("; place ")
                            .append(place)
                            .append(" took ")
                            .append(least)
                            .append(" to ")
                            .append(most);
                }
            }
            Constants.LOG.info("[F18] X4 {} of {} eggs are ready", ready, EGG_PLACES);
            require(wrong.isEmpty(), "The nine eggs of the run: " + wrong);
            require(ready > 0, "All nine eggs with clean genomes cracked");
        }

        void checkArm() {
            int interval = NublarConfig.incubationArmTurnIntervalTicks();
            // An egg waits again from the end of its turn.
            int shortest = interval + ArmTimeline.CHAIN_TURN_TICKS;
            int queue =
                    ArmTimeline.SEARCH_AFTER_RETURN_TICKS
                            + ArmTimeline.FIRST_TURN_TICKS
                            + (EGG_PLACES - 1) * ArmTimeline.CHAIN_TURN_TICKS;
            int most = RUN_TICKS / shortest;
            int least = RUN_TICKS / (interval + queue);
            Constants.LOG.info(
                    "[F18] X5 turns started {}, done {}, expected {} to {} for each egg",
                    Arrays.toString(turnsStarted),
                    Arrays.toString(turnsDone),
                    least,
                    most);
            for (int place = 0; place < EGG_PLACES; place++) {
                require(
                        turnsDone[place] >= least
                                && turnsDone[place] <= most
                                && turnsStarted[place] == turnsDone[place],
                        "Place "
                                + place
                                + ": "
                                + turnsStarted[place]
                                + " turns started and "
                                + turnsDone[place]
                                + " done, not "
                                + least
                                + " to "
                                + most);
            }
            play.world
                    .getServer()
                    .runOnServer(server -> {
                        var machine = IncubatorPlay.machine(server);
                        require(
                                machine.armEvent().kind() == ArmEvent.Kind.REST
                                        && !machine.lid().up()
                                        && !machine.lid().moving(server.overworld().getGameTime()),
                                "After the run the arm does "
                                        + machine.armEvent()
                                        + " and the lid "
                                        + machine.lid());
                    });
        }

        void checkPlantMatter() {
            int left =
                    play.world
                            .getServer()
                            .computeOnServer(server -> {
                                var machine = IncubatorPlay.machine(server);
                                return machine.plantMatter()
                                        + machine.getItem(SLOT_PLANT_MATTER).getCount();
                            });
            int used = leavesGiven - left;
            int perMinute = NublarConfig.incubationPlantMatterPerMinute();
            long least = (workedTicks - EDGE_TICKS) * perMinute / TICKS_PER_MINUTE;
            long most = (workedTicks + EDGE_TICKS) * perMinute / TICKS_PER_MINUTE;
            Constants.LOG.info(
                    "[F18] X6 used {} of {} plant matter in {} ticks of work, expected {} to {}",
                    used,
                    leavesGiven,
                    workedTicks,
                    least,
                    most);
            require(
                    used >= least && used <= most && used > 0,
                    "The run used " + used + " plant matter, not " + least + " to " + most);
        }
    }
}
