package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;
import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.BASE_TICKS;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.ORIGIN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.WINDOW;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.await;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.machine;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.open;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.studio;
import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.frame;
import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.texts;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * F1.8 checklist lines D3, D4, D5 and D6: what the arm and the eggs do when a player takes, puts
 * back or moves an egg in the middle of a turn, and the faces of the turning arm from close by.
 *
 * <p>What a correct picture shows:
 *
 * <ul>
 *   <li>{@code f18_d3_before}: the lid is up and the claw holds the front egg of three.
 *   <li>{@code f18_d3_after5}: that egg is gone, no egg is in the claw, and the claw is on its way
 *       up from the empty place.
 *   <li>{@code f18_d3_rest}: two eggs, and the arm stands folded beside the bed.
 *   <li>{@code f18_d3_sheet}: these three, left to right.
 *   <li>{@code f18_d4_inventory}: the egg in the player's inventory with the line "Incubation
 *       progress: 40%" in its hover text.
 *   <li>{@code f18_d4_back}: the egg on the bed again, with 40 % in its hover text.
 *   <li>{@code f18_d4_later}: the same egg with 41 %.
 *   <li>{@code f18_d4_bulb_warm}, {@code f18_d4_bulb_hot}, {@code f18_d4_bulb_none}: the bulb slot
 *       with a warm bulb, a hot bulb and no bulb, and 41 % in the hover text each time.
 *   <li>{@code f18_d5_chain_before}, {@code f18_d5_chain_after}: two ticks in a row from close by,
 *       before and after another egg was moved. Say if the front egg jumps from its lean to its
 *       place of rest. {@code f18_d5_still_before} and {@code f18_d5_still_after} are the same two
 *       ticks with no move: the egg leans by nearly the same angle in both.
 *   <li>{@code f18_d5_sheet}: the two ticks around the move, and under them the two with no move.
 *   <li>{@code f18_d6_arm_24} to {@code f18_d6_arm_37}: 14 ticks in a row of the arm that turns
 *       toward the bed. Say if a face changes its shade in steps. {@code f18_d6_sheet_arm} has all.
 *   <li>{@code f18_d6_elbow_0} to {@code f18_d6_elbow_7}: the elbow in one frozen tick, with the
 *       camera a little further to the side in each. Say if parts of the shaft come and go. {@code
 *       f18_d6_sheet_elbow} has all.
 * </ul>
 *
 * <p>Each line starts from a bed of its own. The scene goes on after a fault in one of them and
 * fails once at the end with all of them.
 */
public final class IncubatorArmEdgesClientGameTest implements FabricClientGameTest {
    private static final Pattern PROGRESS = Pattern.compile("Incubation progress: (\\d+)%");
    private static final int FRONT = 0;
    private static final int OTHER = 1;
    private static final int PERCENT = 40;
    private static final int TICKS_PER_PERCENT = BASE_TICKS / 100;
    private static final int STORAGE = 9;
    private static final int WARM_AT = 10;
    private static final int HOT_AT = 11;
    private static final int SYNC_LIMIT_TICKS = 40;

    /** The most ticks of a frozen world until the client shows a change of the machine. */
    private static final int SHOW_TICKS = 5;

    private static final double SPOT_SLACK_PX = 0.01;

    /** In the middle of the half turn: the claw has closed on the egg at tick 95. */
    private static final int HELD_TICK = 120;

    private static final int AFTER_TICKS = 5;

    /** Longer than vanilla's double click of 250 ms. */
    private static final int NO_DOUBLE_CLICK_TICKS = 8;

    // The view of the machine with its lid up, inside the reach of the menu.
    private static final Vec3 VIEW = ORIGIN.add(-2.6, 1.3, -4.1);
    private static final Vec3 VIEW_TARGET = ORIGIN.add(-0.1, 1.5, 0.3);
    private static final int VIEW_FOV = 36;

    // The front egg from close by.
    private static final Vec3 NEAR_EGG = ORIGIN.add(-0.34, 0, -1.15);
    private static final Vec3 EGG_TARGET = ORIGIN.add(-0.34, 1.36, 0.09);
    private static final int NEAR_FOV = 30;

    /** With both intervals at one second an egg rocks all the time, one swing in 20 ticks. */
    private static final int SWING_TICKS = 20;

    /** The ticks after the grip in which an egg gets free again. */
    private static final int EASE_TICKS = 10;

    private static final int FIRST_MOVE_TICK = 5;
    private static final int LAST_MOVE_TICK = 9;
    private static final int BEFORE_MOVE_TICKS = 5;
    private static final int AFTER_MOVE_TICKS = 15;

    /** A smaller lean could not show a snap. The peak is 4 degrees by default. */
    private static final double LEAST_LEAN_DEGREES = 1;

    /** A step this many times the largest one with no move is called a snap in the log. */
    private static final double SNAP_FACTOR = 2;

    // A free place on the bed for the egg that moves, in model pixels.
    private static final float MOVED_X = 18.5F;
    private static final float MOVED_Z = 4;

    private static final Vec3 ARM_FEET = ORIGIN.add(0.35, 0.28, -2);
    private static final Vec3 ARM_TARGET = ORIGIN.add(0.3, 1.72, 0.3);
    private static final int ARM_FOV = 40;
    private static final int FIRST_ARM_TICK = 24;
    private static final int LAST_ARM_TICK = 37;
    private static final int ARM_CROP = 640;

    private static final int ELBOW_TICK = 30;
    private static final int ELBOW_FRAMES = 8;
    private static final double ELBOW_STEP = 0.003;
    private static final Vec3 ELBOW_EYE = new Vec3(-0.5, 0.2, -0.8);
    private static final int ELBOW_CROP = 480;
    private static final int ELBOW_PROBE = 160;
    private static final int LID_TICKS = 25;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        Findings findings = new Findings("D3 to D6");
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = studio(context, world);
            try (Restore _ = scene.studio(WINDOW)) {
                scene.placeSource();
                scene.input.gameMode(GameType.CREATIVE);
                View machineView = new View(VIEW, VIEW_TARGET, VIEW_FOV);
                findings.collect("D3", () -> atScreen(scene, machineView, () -> takeOut(scene)));
                findings.collect(
                        "D4 put back",
                        () -> atScreen(scene, machineView, () -> putBack(scene, findings)));
                findings.collect(
                        "D4 bulbs",
                        () -> atScreen(scene, machineView, () -> swapBulbs(scene, findings)));
                findings.collect("D5", () -> moveAnother(scene, findings));
                scene.input.gameMode(GameType.SPECTATOR);
                findings.collect("D6", () -> turningArm(scene, findings));
            }
            findings.report();
        }
    }

    private record View(Vec3 feet, Vec3 target, int fovDegrees) {}

    /** Runs a part at the open screen in a frozen world, and closes the screen after it. */
    private static void atScreen(EggPrinterScene scene, View view, Runnable part) {
        try (Restore _ = scene.frames.closeUp(view.feet(), view.target(), view.fovDegrees())) {
            open(scene);
            try (Restore _ = scene.frames.freeze()) {
                emptyHands(scene);
                part.run();
            } finally {
                if (scene.context.computeOnClient(client -> client.gui.screen() != null)) {
                    scene.processor.close();
                }
            }
        }
    }

    // The state.

    private static <T> T onServer(
            EggPrinterScene scene, Function<IncubatorBlockEntity, T> reading) {
        return scene.world
                .getServer()
                .computeOnServer(server ->
                        reading.apply((IncubatorBlockEntity) scene.frames.machine(server)));
    }

    private static int progress(EggPrinterScene scene) {
        return onServer(scene, machine -> IncubatorFixtures.progress(machine, FRONT));
    }

    /**
     * Loads three eggs into the frozen world and runs the first tick of the front egg's turn.
     *
     * @param progress the ticks that each egg has behind it
     * @param chain whether the other egg falls due during that turn
     */
    private static ArmEvent startTurn(EggPrinterScene scene, int progress, boolean chain) {
        load(scene, progress, chain ? List.of(FRONT, OTHER) : List.of(FRONT));
        scene.frames.stepUntil(
                machine -> ((IncubatorBlockEntity) machine).armEvent().kind() == ArmEvent.Kind.TURN,
                5,
                "The turn");
        ArmEvent turn = syncedEvent(scene);
        require(turn.place() == FRONT && turn.chainStep() == 1, "Unexpected first turn " + turn);
        await(scene, client -> Bed.THREE.matches(client) && client.clock(FRONT).running());
        return turn;
    }

    /**
     * Loads three eggs and no bulb.
     *
     * @param due the places whose eggs fall due, one tick after the other, in this order
     */
    private static void load(EggPrinterScene scene, int progress, List<Integer> due) {
        scene.world
                .getServer()
                .runOnServer(server -> {
                    var machine = (IncubatorBlockEntity) scene.frames.machine(server);
                    int interval = NublarConfig.incubationArmTurnIntervalTicks();
                    machine.setItem(SLOT_BULB, ItemStack.EMPTY);
                    Bed.THREE.load(
                            machine, MachineDye.NONE, EggPrinterScene.FULL_ENERGY_FE, progress, 0);
                    IncubatorBench.edit(
                            machine,
                            save -> {
                                var eggs =
                                        save.getCompoundOrEmpty(Constants.MODID)
                                                .getListOrEmpty("eggs");
                                for (int i = 0; i < due.size(); i++) {
                                    // The one that waited longest is the first.
                                    eggs.getCompoundOrEmpty(due.get(i))
                                            .putInt("turn_wait", interval - 1 - i);
                                }
                            });
                });
    }

    /** Takes what a part before left on the mouse pointer and in the inventory. */
    private static void emptyHands(EggPrinterScene scene) {
        scene.world
                .getServer()
                .runOnServer(
                        server -> scene.input.player().containerMenu.setCarried(ItemStack.EMPTY));
        scene.input.give(Map.of());
        scene.context.waitFor(
                client -> client.player.containerMenu.getCarried().isEmpty(), SYNC_LIMIT_TICKS);
    }

    /**
     * Runs the frozen world tick by tick until the client's machine shows a change. A slot change
     * goes out with the update two ticks later, a move of the arm with the one of its own tick.
     *
     * @return the ticks that it took
     * @throws IllegalStateException when the client does not show it after {@value #SHOW_TICKS}
     */
    private static int stepUntilShown(
            EggPrinterScene scene, String what, Predicate<IncubatorBlockEntity> shown) {
        for (int tick = 1; tick <= SHOW_TICKS; tick++) {
            step(scene, 1);
            if (scene.context.computeOnClient(client -> shown.test(machine(client)))) {
                Constants.LOG.info("[F18] {}: the client shows it after {} ticks", what, tick);
                return tick;
            }
        }
        throw new IllegalStateException(
                what
                        + ": the client does not show it after "
                        + SHOW_TICKS
                        + " ticks; the server has "
                        + onServer(scene, IncubatorArmEdgesClientGameTest::describe)
                        + ", "
                        + progress(scene)
                        + " ticks done; the client has "
                        + scene.context.computeOnClient(client -> describe(machine(client))));
    }

    private static String describe(IncubatorBlockEntity machine) {
        return "the egg "
                + machine.eggKind(FRONT)
                + " at "
                + machine.eggSpot(FRONT)
                + ", its clock "
                + machine.clock(FRONT)
                + ", lamp tier "
                + machine.lampTier()
                + ", the arm "
                + machine.armEvent().kind();
    }

    /** Returns the server's move of the arm after the client has it too. */
    private static ArmEvent syncedEvent(EggPrinterScene scene) {
        ArmEvent event = onServer(scene, IncubatorBlockEntity::armEvent);
        scene.context.waitFor(client -> machine(client).armEvent().equals(event), SYNC_LIMIT_TICKS);
        return event;
    }

    private static void step(EggPrinterScene scene, int ticks) {
        scene.frames.step(ticks);
        scene.frames.restoreClock();
    }

    private static void stepTo(EggPrinterScene scene, long gameTime) {
        int ticks = Math.toIntExact(gameTime - scene.frames.gameTime());
        require(ticks >= 0, "The world is " + -ticks + " ticks past the wanted tick");
        if (ticks > 0) {
            step(scene, ticks);
        }
    }

    /** Saves the world without the open screen, whose menu stays open and keeps the lid up. */
    private static Path behindScreen(EggPrinterScene scene, String name) {
        Screen open = scene.context.computeOnClient(client -> client.gui.screen());
        scene.context.runOnClient(client -> client.gui.setScreen(null));
        try {
            return scene.picture(name);
        } finally {
            scene.context.runOnClient(client -> client.gui.setScreen(open));
            scene.input.parkMouse();
            scene.context.waitTick();
        }
    }

    // D3.

    private static void takeOut(EggPrinterScene scene) {
        ArmEvent turn = startTurn(scene, PERCENT * TICKS_PER_PERCENT, false);
        stepTo(scene, turn.startGameTime() + HELD_TICK);
        require(syncedEvent(scene).equals(turn), "The turn ended before tick " + HELD_TICK);
        scene.context.runOnClient(client ->
                require(
                        eggDraws(client, Species.VELOCIRAPTOR),
                        "The egg that the claw holds is not drawn"));
        Path before = behindScreen(scene, "f18_d3_before");

        scene.input.clickSlot(FRONT, GLFW_MOUSE_BUTTON_LEFT);
        scene.input.parkMouse();
        long taken = scene.frames.gameTime();
        ArmEvent back = onServer(scene, IncubatorBlockEntity::armEvent);
        Constants.LOG.info(
                "[F18] D3 egg taken at game time {}, tick {} of its turn; the arm has {} from {}",
                taken,
                taken - turn.startGameTime(),
                back.kind(),
                back.startGameTime());
        require(
                back.kind() == ArmEvent.Kind.RETURN
                        && back.startGameTime() >= taken
                        && back.startGameTime() <= taken + 1,
                "The arm did not go back when its egg was taken at " + taken + ": " + back);

        step(scene, 1);
        require(syncedEvent(scene).equals(back), "The return did not go on");
        scene.context.runOnClient(client -> requireGone(client, "One tick after"));
        step(scene, AFTER_TICKS - 1);
        Path after = behindScreen(scene, "f18_d3_after5");
        scene.context.runOnClient(client -> requireGone(client, "Five ticks after"));

        stepTo(scene, back.startGameTime() + ArmTimeline.RETURN_TICKS + 2);
        ArmEvent rest = onServer(scene, IncubatorBlockEntity::armEvent);
        require(rest.kind() == ArmEvent.Kind.REST, "The arm is not at rest: " + rest);
        Path end = behindScreen(scene, "f18_d3_rest");
        scene.context.runOnClient(client -> requireGone(client, "At rest"));
        PictureSheet.beside(
                before,
                "f18_d3_sheet",
                Pictures.read(before),
                Pictures.read(after),
                Pictures.read(end));
    }

    private static boolean eggDraws(Minecraft client, Species species) {
        return Pictures.submittedItemSprites(client, MASTER).contains(species.sprite("shell"));
    }

    private static void requireGone(Minecraft client, String when) {
        require(
                machine(client).eggKind(FRONT) == EggKind.NONE
                        && machine(client).eggSpot(FRONT) == null
                        && !eggDraws(client, Species.VELOCIRAPTOR)
                        && eggDraws(client, Species.GALLIMIMUS)
                        && eggDraws(client, Species.TRICERATOPS),
                when
                        + " the nest draws "
                        + Pictures.submittedItemSprites(client, MASTER)
                        + " in place of the two other eggs");
    }

    // D4.

    private static void putBack(EggPrinterScene scene, Findings findings) {
        ArmEvent turn = startTurn(scene, PERCENT * TICKS_PER_PERCENT, false);
        stepTo(scene, turn.startGameTime() + HELD_TICK);
        PlayerInput input = scene.input;
        input.clickSlot(FRONT, GLFW_MOUSE_BUTTON_LEFT);
        input.parkMouse();
        step(scene, ArmTimeline.RETURN_TICKS + 2);

        int slot = input.inventorySlot(STORAGE);
        input.clickSlot(slot, GLFW_MOUSE_BUTTON_LEFT);
        scene.context.waitTicks(NO_DOUBLE_CLICK_TICKS);
        checkPercent(scene, findings, "in the inventory", PERCENT);
        scene.processor.capture("f18_d4_inventory");

        input.clickSlot(slot, GLFW_MOUSE_BUTTON_LEFT);
        EggSpot spot = Bed.THREE.spot(FRONT);
        pointAtBed(scene, spot.x(), spot.z());
        scene.context.getInput().pressMouse(GLFW_MOUSE_BUTTON_LEFT);
        input.sync();
        input.parkMouse();
        requirePlaced(scene, spot);
        int start = progress(scene);
        int shown =
                stepUntilShown(
                        scene,
                        "D4 the egg that was put back",
                        client ->
                                client.eggKind(FRONT) == EggKind.INCUBATING
                                        && client.eggSpot(FRONT) != null
                                        && client.clock(FRONT).running());
        hoverEgg(scene);
        checkPercent(scene, findings, "back on the bed", PERCENT);
        scene.processor.capture("f18_d4_back");

        step(scene, TICKS_PER_PERCENT + 1);
        int later = progress(scene);
        Constants.LOG.info("[F18] D4 progress {} ticks at the return, {} later", start, later);
        // The first tick of the egg can start its run before it pays.
        findings.check(
                start == PERCENT * TICKS_PER_PERCENT
                        && later >= start + TICKS_PER_PERCENT
                        && later <= start + TICKS_PER_PERCENT + 1 + shown,
                "D4: the egg went on from " + start + " to " + later);
        hoverEgg(scene);
        checkPercent(scene, findings, TICKS_PER_PERCENT + " ticks later", PERCENT + 1);
        scene.processor.capture("f18_d4_later");
    }

    /** Requires on the server that the click put the egg from the pointer on the bed. */
    private static void requirePlaced(EggPrinterScene scene, EggSpot wanted) {
        int px = IncubatorRules.paneX(wanted.x());
        int py = IncubatorRules.paneY(wanted.z());
        float x = IncubatorRules.nestX(px);
        float z = IncubatorRules.nestZ(py);
        ItemStack cursor =
                scene.world
                        .getServer()
                        .computeOnServer(
                                server -> scene.input.player().containerMenu.getCarried().copy());
        EggSpot spot = onServer(scene, machine -> machine.eggSpot(FRONT));
        if (cursor.isEmpty()
                && spot != null
                && Math.abs(spot.x() - x) < SPOT_SLACK_PX
                && Math.abs(spot.z() - z) < SPOT_SLACK_PX) {
            return;
        }
        scene.processor.capture("f18_d4_back");
        EggSpot second = onServer(scene, machine -> machine.eggSpot(1));
        EggSpot third = onServer(scene, machine -> machine.eggSpot(2));
        boolean fits =
                second != null
                        && third != null
                        && ArmClearance.spotFits(
                                x, z, wanted.shape(), new EggSpot[] {second, third}, 2);
        throw new IllegalStateException(
                "The click at "
                        + px
                        + ", "
                        + py
                        + " of the pane did not put the egg on the bed: the pointer holds "
                        + cursor
                        + ", the server has "
                        + onServer(scene, IncubatorArmEdgesClientGameTest::describe)
                        + ", and the fit rule says "
                        + fits
                        + " beside "
                        + second
                        + " and "
                        + third);
    }

    private static void swapBulbs(EggPrinterScene scene, Findings findings) {
        load(scene, (PERCENT + 1) * TICKS_PER_PERCENT, List.of());
        stepUntilShown(
                scene,
                "D4 the bed for the bulbs",
                client ->
                        Bed.THREE.matches(client)
                                && client.lampTier() == 0
                                && client.clock(FRONT).running());
        PlayerInput input = scene.input;
        input.put(
                Map.of(
                        WARM_AT, new ItemStack(ItemInit.WARM_BULB.get()),
                        HOT_AT, new ItemStack(ItemInit.HOT_BULB.get())));
        int warm = input.inventorySlot(WARM_AT);
        int hot = input.inventorySlot(HOT_AT);

        input.clickSlot(warm, GLFW_MOUSE_BUTTON_LEFT);
        input.clickSlot(SLOT_BULB, GLFW_MOUSE_BUTTON_LEFT);
        checkBulb(scene, findings, "warm", 1);

        input.clickSlot(hot, GLFW_MOUSE_BUTTON_LEFT);
        input.clickSlot(SLOT_BULB, GLFW_MOUSE_BUTTON_LEFT);
        input.clickSlot(warm, GLFW_MOUSE_BUTTON_LEFT);
        checkBulb(scene, findings, "hot", 3);

        input.clickSlot(SLOT_BULB, GLFW_MOUSE_BUTTON_LEFT);
        input.clickSlot(hot, GLFW_MOUSE_BUTTON_LEFT);
        checkBulb(scene, findings, "none", 0);
    }

    private static int runTicks(EggPrinterScene scene) {
        return scene.context.computeOnClient(client -> machine(client).clock(FRONT).runTimeTicks());
    }

    private static void checkBulb(EggPrinterScene scene, Findings findings, String name, int tier) {
        int runBefore = runTicks(scene);
        Predicate<IncubatorBlockEntity> swapped =
                client ->
                        client.lampTier() == tier
                                && client.clock(FRONT).runTimeTicks() != runBefore;
        findings.collect(
                "D4 bulb " + name, () -> stepUntilShown(scene, "D4 the bulb " + name, swapped));
        hoverEgg(scene);
        int run = runTicks(scene);
        int done = progress(scene);
        Constants.LOG.info(
                "[F18] D4 bulb {}: {} of {} ticks, {} %",
                name, done, run, String.format(Locale.ROOT, "%.3f", 100.0 * done / run));
        checkPercent(scene, findings, "with the bulb " + name, PERCENT + 1);
        scene.processor.capture("f18_d4_bulb_" + name);
    }

    private static void hoverEgg(EggPrinterScene scene) {
        // The slot of a new egg moves to its place in the next frame.
        scene.context.waitTicks(2);
        scene.input.pointAtSlot(FRONT);
        scene.context.waitTicks(2);
    }

    private static void checkPercent(
            EggPrinterScene scene, Findings findings, String where, int percent) {
        scene.context.runOnClient(client -> {
            List<String> lines = texts(frame(client));
            List<Integer> found = new ArrayList<>();
            for (String line : lines) {
                Matcher matcher = PROGRESS.matcher(line);
                if (matcher.matches()) {
                    found.add(Integer.parseInt(matcher.group(1)));
                }
            }
            Constants.LOG.info("[F18] D4 the egg {} shows {} %", where, found);
            findings.check(
                    found.equals(List.of(percent)),
                    "D4: the egg "
                            + where
                            + " shows "
                            + found
                            + " %, not "
                            + percent
                            + ": "
                            + lines);
        });
    }

    /** Moves the mouse to the pane place of a point of the nest, in model pixels. */
    private static void pointAtBed(EggPrinterScene scene, float x, float z) {
        GuiPoint corner = IncubatorBench.corner(scene.input);
        scene.input.pointAtGui(
                corner.x() + PANE_X + IncubatorRules.paneX(x),
                corner.y() + PANE_Y + IncubatorRules.paneY(z));
    }

    // D5.

    private enum Run {
        STILL(true, false),
        CHAIN(true, true),
        RETURN(false, true);

        /** Whether the next turn, not the way back, follows the turn of the front egg. */
        private final boolean chain;

        private final boolean move;

        Run(boolean chain, boolean move) {
            this.chain = chain;
            this.move = move;
        }

        private String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The drawn turn and the drawn lean of an egg in degrees. */
    private record Lean(float spin, float wobble) {}

    /**
     * What one run of D5 gave.
     *
     * @param move the tick of the move, counted from the tick in which the claw let go
     * @param leans one reading for each tick from there on
     * @param pictures the tick of the move and the next one, or empty
     */
    private record Leans(int move, List<Lean> leans, List<Path> pictures) {
        double largestStep() {
            double largest = 0;
            for (int tick = move - BEFORE_MOVE_TICKS + 1; tick <= move + AFTER_MOVE_TICKS; tick++) {
                double step = leans.get(tick).wobble() - leans.get(tick - 1).wobble();
                largest = Math.max(largest, Math.abs(step));
            }
            return largest;
        }

        double largestSpinStep() {
            double largest = 0;
            for (int tick = 1; tick < leans.size(); tick++) {
                double step = leans.get(tick).spin() - leans.get(tick - 1).spin();
                largest = Math.max(largest, Math.abs(step));
            }
            return largest;
        }

        private List<Float> wobbles() {
            return leans.stream().map(Lean::wobble).toList();
        }
    }

    private static void moveAnother(EggPrinterScene scene, Findings findings) {
        Map<Run, Leans> done = new EnumMap<>(Run.class);
        View egg = new View(NEAR_EGG, EGG_TARGET, NEAR_FOV);
        try (Restore _ = alwaysRocking(scene)) {
            for (Run run : Run.values()) {
                Runnable part = () -> done.put(run, leans(scene, run, findings));
                findings.collect("D5 " + run.id(), () -> atScreen(scene, egg, part));
            }
        }
        List<Path> pictures = new ArrayList<>();
        for (Run run : List.of(Run.CHAIN, Run.STILL)) {
            if (done.containsKey(run)) {
                pictures.addAll(done.get(run).pictures());
            }
        }
        if (!pictures.isEmpty()) {
            IncubatorBench.grid(
                    pictures.getFirst(),
                    "f18_d5_sheet",
                    2,
                    pictures.stream().map(Pictures::read).toList());
        }
        Leans still = done.get(Run.STILL);
        if (still == null) {
            // Its failure is a finding already, and there is nothing to compare with.
            return;
        }
        findings.check(
                Math.abs(still.leans().get(still.move()).wobble()) >= LEAST_LEAN_DEGREES,
                "D5: the egg does not rock after its turn: " + still);
        for (Run run : List.of(Run.CHAIN, Run.RETURN)) {
            if (done.containsKey(run)) {
                report(run, done.get(run), still);
                findings.check(
                        done.get(run).move() == still.move(),
                        "D5 " + run.id() + ": the swing differs from the one with no move");
            }
        }
    }

    private static void report(Run run, Leans moved, Leans still) {
        int move = moved.move();
        double step = moved.largestStep();
        double stillStep = still.largestStep();
        Constants.LOG.info(
                "[F18] D5 {}: another egg moved {} ticks after the claw let go; the lean went from"
                        + " {} to {} degrees in the next tick, largest step {} degrees, with no move"
                        + " {} degrees: {}",
                run.id(),
                move,
                moved.leans().get(move).wobble(),
                moved.leans().get(move + 1).wobble(),
                step,
                stillStep,
                step > SNAP_FACTOR * stillStep ? "the egg SNAPS" : "no snap");
        Constants.LOG.info(
                "[F18] D5 {}: largest step of the spin {} degrees, leans {}, with no move {}",
                run.id(),
                moved.largestSpinStep(),
                moved.wobbles(),
                still.wobbles());
    }

    /** Sets both limits of the pause between two swings to the least second until the restore. */
    private static Restore alwaysRocking(EggPrinterScene scene) {
        ModConfigSpec.IntValue least =
                NublarConfig.SERVER_SPEC.getValues().get("incubation.egg_wobble_interval_min");
        ModConfigSpec.IntValue most =
                NublarConfig.SERVER_SPEC.getValues().get("incubation.egg_wobble_interval_max");
        var server = scene.world.getServer();
        int leastBefore = server.computeOnServer(s -> least.get());
        int mostBefore = server.computeOnServer(s -> most.get());
        server.runOnServer(s -> {
            least.set(1);
            most.set(1);
        });
        return () ->
                server.runOnServer(s -> {
                    least.set(leastBefore);
                    most.set(mostBefore);
                });
    }

    /** Returns the tick in which the front egg leans most while the claw is still near it. */
    private static int moveTick(long letGo) {
        int best = FIRST_MOVE_TICK;
        double most = 0;
        for (int tick = FIRST_MOVE_TICK; tick <= LAST_MOVE_TICK; tick++) {
            // A frozen frame shows the end of its tick.
            double swing = Math.sin(Math.TAU * (letGo + tick + 1) / SWING_TICKS);
            double lean = Math.abs(swing) * Math.min(1, (tick + 1.0) / EASE_TICKS);
            if (lean > most) {
                most = lean;
                best = tick;
            }
        }
        return best;
    }

    /** Runs a turn of the front egg and reads its lean in each tick after the claw let go. */
    private static Leans leans(EggPrinterScene scene, Run run, Findings findings) {
        // The swings follow the game time, so each run starts at the same tick of a swing.
        stepTo(scene, Math.ceilDiv(scene.frames.gameTime(), SWING_TICKS) * SWING_TICKS);
        ArmEvent turn = startTurn(scene, 0, run.chain);
        long letGo = turn.startGameTime() + ArmTimeline.FIRST_TURN_TICKS;
        stepTo(scene, letGo);
        ArmEvent next = syncedEvent(scene);
        require(
                next.startGameTime() == letGo
                        && (run.chain
                                ? next.kind() == ArmEvent.Kind.TURN && next.place() == OTHER
                                : next.kind() == ArmEvent.Kind.RETURN && next.place() == FRONT),
                "Unexpected move after the turn: " + next);
        int move = moveTick(letGo);
        List<Lean> leans = new ArrayList<>();
        List<Path> pictures = new ArrayList<>();
        for (int tick = 0; tick <= move + AFTER_MOVE_TICKS; tick++) {
            syncedEvent(scene);
            leans.add(scene.frames.frame(scene.frames.gameTime(), (_, view) -> drawn(view)));
            if (run.chain && (tick == move || tick == move + 1)) {
                String moment = tick == move ? "_before" : "_after";
                pictures.add(behindScreen(scene, "f18_d5_" + run.id() + moment));
            }
            if (run.move && tick == move) {
                drag(scene, next, run, findings);
            }
            step(scene, 1);
        }
        return new Leans(move, List.copyOf(leans), List.copyOf(pictures));
    }

    /** Drags the other egg to a free place with the mouse. */
    private static void drag(EggPrinterScene scene, ArmEvent before, Run run, Findings findings) {
        EggSpot old = onServer(scene, machine -> machine.eggSpot(OTHER));
        scene.input.pointAtSlot(OTHER);
        scene.context.waitTick();
        scene.context.getInput().holdMouse(GLFW_MOUSE_BUTTON_LEFT);
        try {
            pointAtBed(scene, MOVED_X, MOVED_Z);
            scene.context.waitTick();
        } finally {
            scene.context.getInput().releaseMouse(GLFW_MOUSE_BUTTON_LEFT);
        }
        scene.input.sync();
        scene.input.parkMouse();
        EggSpot now = onServer(scene, machine -> machine.eggSpot(OTHER));
        ArmEvent after = onServer(scene, IncubatorBlockEntity::armEvent);
        Constants.LOG.info(
                "[F18] D5 {}: at the move the arm went from {} of place {} to {} of place {}",
                run.id(),
                before.kind(),
                before.place(),
                after.kind(),
                after.place());
        findings.check(
                now != null && !now.equals(old),
                "D5 " + run.id() + ": the mouse did not move the other egg from " + old);
        findings.check(
                run.chain ? after.kind() == ArmEvent.Kind.RETURN : after.equals(before),
                "D5 " + run.id() + ": unexpected move of the arm after the drag: " + after);
    }

    /** Reads what the renderer took for the front egg of this frame. */
    private static Lean drawn(ScreenState view) {
        Object egg = ((Object[]) read(read(view, "nest"), "eggs"))[FRONT];
        return new Lean((float) read(egg, "spin"), (float) read(egg, "wobble"));
    }

    private static Object read(Object owner, String name) {
        try {
            Field field = owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot read " + name + " of " + owner, exception);
        }
    }

    // D6.

    private static void turningArm(EggPrinterScene scene, Findings findings) {
        try (Restore _ = scene.frames.freeze()) {
            scene.frames.step(LID_TICKS);
            ArmEvent turn = startTurn(scene, 0, false);
            findings.collect("D6 arm", () -> shades(scene, turn, findings));
            findings.collect("D6 elbow", () -> elbow(scene, turn));
        }
    }

    /** Photographs the arm in successive ticks of its turn toward the bed. */
    private static void shades(EggPrinterScene scene, ArmEvent turn, Findings findings) {
        List<Path> pictures = new ArrayList<>();
        List<BufferedImage> crops = new ArrayList<>();
        List<Double> upperArm = new ArrayList<>();
        List<Double> forearm = new ArrayList<>();
        try (Restore _ = scene.frames.closeUp(ARM_FEET, ARM_TARGET, ARM_FOV)) {
            for (int tick = FIRST_ARM_TICK; tick <= LAST_ARM_TICK; tick++) {
                long time = turn.startGameTime() + tick;
                pictures.add(scene.pictureAt("f18_d6_arm_" + tick, time));
                BufferedImage image = Pictures.read(pictures.getLast());
                Joints joints = Joints.at(turn, time);
                upperArm.add(limb(scene, image, joints.shoulder(), joints.elbow()));
                forearm.add(limb(scene, image, joints.elbow(), joints.wrist()));
                crops.add(around(scene, image, ARM_TARGET, ARM_CROP));
            }
        }
        IncubatorBench.grid(pictures.getFirst(), "f18_d6_sheet_arm", 5, crops);
        reportBrightness("upper arm", upperArm);
        reportBrightness("forearm", forearm);
        findings.check(
                forearm.stream().distinct().count() > 1,
                "D6: the pictures of the turning arm are all the same: " + forearm);
    }

    /** Photographs the elbow in one frozen tick while the camera goes a little to the side. */
    private static void elbow(EggPrinterScene scene, ArmEvent turn) {
        long time = turn.startGameTime() + ELBOW_TICK;
        Vec3 elbow = Joints.at(turn, time).elbow();
        double eyes =
                scene.context.computeOnClient(client -> (double) client.player.getEyeHeight());
        List<Path> pictures = new ArrayList<>();
        List<BufferedImage> crops = new ArrayList<>();
        List<Double> brightness = new ArrayList<>();
        for (int i = 0; i < ELBOW_FRAMES; i++) {
            Vec3 aside = new Vec3(ELBOW_STEP * i, 0, 0);
            Vec3 feet = elbow.add(ELBOW_EYE).add(aside).subtract(0, eyes, 0);
            try (Restore _ = scene.frames.closeUp(feet, elbow.add(aside), NEAR_FOV)) {
                pictures.add(scene.pictureAt("f18_d6_elbow_" + i, time));
                BufferedImage image = Pictures.read(pictures.getLast());
                crops.add(around(scene, image, elbow, ELBOW_CROP));
                brightness.add(mean(around(scene, image, elbow, ELBOW_PROBE)));
            }
        }
        IncubatorBench.grid(pictures.getFirst(), "f18_d6_sheet_elbow", 4, crops);
        reportBrightness("elbow", brightness);
    }

    private static void reportBrightness(String part, List<Double> brightness) {
        List<String> changes = new ArrayList<>();
        double largest = 0;
        for (int i = 1; i < brightness.size(); i++) {
            double change = brightness.get(i) - brightness.get(i - 1);
            changes.add(String.format(Locale.ROOT, "%+.2f", change));
            largest = Math.max(largest, Math.abs(change));
        }
        Constants.LOG.info(
                "[F18] D6 {}: mean brightness {} of 255 at first, then {}; largest change {}",
                part,
                String.format(Locale.ROOT, "%.2f", brightness.getFirst()),
                changes,
                String.format(Locale.ROOT, "%.2f", largest));
    }

    /**
     * Returns the mean brightness of the faces of one limb: a strip around the line between its two
     * joints, half as wide as the limb, without its ends.
     */
    private static double limb(EggPrinterScene scene, BufferedImage image, Vec3 from, Vec3 to) {
        PixelBox start = scene.boxOf(new AABB(from, from));
        PixelBox end = scene.boxOf(new AABB(to, to));
        double alongX = end.left() - start.left();
        double alongY = end.top() - start.top();
        double total = 0;
        int count = 0;
        for (int percent = 30; percent <= 80; percent++) {
            for (int side = -7; side <= 7; side++) {
                double share = percent / 100.0;
                double aside = side / 100.0;
                int x = (int) (start.left() + alongX * share - alongY * aside);
                int y = (int) (start.top() + alongY * share + alongX * aside);
                total += IncubatorBench.brightness(image.getRGB(x, y));
                count++;
            }
        }
        return total / count;
    }

    private static double mean(BufferedImage image) {
        double total = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                total += IncubatorBench.brightness(image.getRGB(x, y));
            }
        }
        return total / (image.getWidth() * image.getHeight());
    }

    /** Cuts a square around a point of the world, moved so that it lies in the picture. */
    private static BufferedImage around(
            EggPrinterScene scene, BufferedImage image, Vec3 point, int side) {
        PixelBox middle = scene.boxOf(new AABB(point, point));
        int left = Math.clamp(middle.left() - side / 2, 0, image.getWidth() - side);
        int top = Math.clamp(middle.top() - side / 2, 0, image.getHeight() - side);
        return image.getSubimage(left, top, side, side);
    }

    /** The joints of the arm in the world, for the Incubator that faces north. */
    private record Joints(Vec3 shoulder, Vec3 elbow, Vec3 wrist) {
        static Joints at(ArmEvent event, long gameTime) {
            ArmFrame pose = new ArmFrame();
            ArmTimeline.pose(event, gameTime, 0, pose);
            float[] points = new float[12];
            ArmSolver.points(pose, points);
            return new Joints(world(points, 0), world(points, 3), world(points, 6));
        }

        /** A model pixel (x, y, z) is at ((8 - x) / 16, y / 16, (z + 8) / 16) of a block. */
        private static Vec3 world(float[] points, int at) {
            return ORIGIN.add(
                    (8 - points[at]) / 16, points[at + 1] / 16, (points[at + 2] + 8) / 16);
        }
    }
}
