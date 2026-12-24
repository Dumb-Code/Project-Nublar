package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;
import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.FULL_ENERGY_FE;
import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.TIMEOUT;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.machine;
import static net.dumbcode.projectnublar.clientgametest.IncubatorCompatRig.SCREEN_WINDOW;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The steps of {@link IncubatorCompatClientGameTest} in the Incubator's screen: a survival player
 * opens it with a right click in the world and does everything else with the mouse. GameTest thread
 * only.
 */
final class IncubatorCompatMouse {
    private static final int LEAVES = 64;
    private static final int FIRST_FILL_TICKS = 16;

    /** Longer than the rest of the fill, which takes one leaf in a tick. */
    private static final int LAST_FILL_TICKS = LEAVES;

    /** The first inventory slot over the hotbar. */
    private static final int STORAGE = 9;

    /** The first of three empty inventory slots in a row. */
    private static final int SWEEP_SLOT = 19;

    private static final int SWEEP_SLOTS = 3;
    private static final int SWEEP_EGGS = 8;
    private static final int WHEEL_LEAVES = 16;
    private static final int SECOND_X = 100;

    /** The clicks of the L: near the top left, the top right and the bottom right of the bed. */
    private static final List<GuiPoint> L_SHAPE =
            List.of(new GuiPoint(30, 42), new GuiPoint(126, 42), new GuiPoint(126, 80));

    /** The camera of the approved nest pictures: over the tray, under the lifted lid. */
    private static final double NEST_VIEW_HEIGHT = 2.10;

    private static final int NEST_VIEW_FOV = 98;
    private static final float SPOT_TOLERANCE_PX = 1.0E-3F;

    /** The ticks of an incubation behind the egg in the pictures of its text. */
    private static final int HOVER_RUN_TICKS = 200;

    /** The least pixels that the text of an egg covers; its box has more than 40,000. */
    private static final int MIN_HOVER_PIXELS = 5000;

    private static final int AGREE_TICKS = 60;

    private final IncubatorCompatRig rig;
    private final EggPrinterScene scene;
    private final ClientGameTestContext context;
    private final PlayerInput input;

    IncubatorCompatMouse(IncubatorCompatRig rig) {
        this.rig = rig;
        this.scene = rig.scene;
        this.context = rig.context;
        this.input = rig.input;
    }

    // Step 4: the leaves.

    /**
     * Puts 64 leaves in and stops the world, so that the pictures show the same tick in each run.
     */
    void leaves() {
        try (Restore _ = scene.processor.window(SCREEN_WINDOW);
                Restore _ = scene.processor.reducedMotion()) {
            rig.survival();
            input.give(Map.of(STORAGE, new ItemStack(Items.OAK_LEAVES, LEAVES)));
            open();
            try (Restore _ = scene.frames.freeze()) {
                input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
                input.clickSlot(SLOT_PLANT_MATTER, GLFW_MOUSE_BUTTON_LEFT);
                input.parkMouse();
                require(fill("fill_start") == 0, "The gauge filled in a stopped world");
                scene.frames.step(FIRST_FILL_TICKS);
                int part = fill("fill_part");
                require(part > 0 && part < LEAVES, "The gauge has " + part + " after 16 ticks");
                scene.frames.step(LAST_FILL_TICKS);
                require(fill("fill_end") == LEAVES, "The gauge did not take all leaves");
            }
            input.closeScreen();
            open();
            require(fill("fill_reopened") == LEAVES, "The gauge lost leaves in a new screen");
            input.closeScreen();
        }
    }

    /** Requires all leaves in the slot and the gauge on both sides; returns the gauge. */
    private int fill(String picture) {
        int gauge = gauge();
        MenuState state = settled(picture);
        int shown =
                context.computeOnClient(client -> clientMenu(client.player.containerMenu))
                        .plantMatter();
        Constants.LOG.info(
                "[F18] C4 {} gauge {} (client {}), leaves in slots {}",
                picture,
                gauge,
                shown,
                state.leaves());
        require(
                shown == gauge && gauge + state.leaves() == LEAVES && state.carried() == 0,
                picture + ": gauge " + gauge + ", on the client " + shown + ", " + state);
        rig.window(picture);
        return gauge;
    }

    // Step 5: the eggs.

    /** Moves eggs with the mouse, then tries the gestures to which inventory mods add actions. */
    void eggs() {
        IncubatorBuildAndTurnClientGameTest.show(scene, Bed.LEAVES);
        // The ring of the status chip turns on real time.
        try (Restore _ = scene.processor.window(SCREEN_WINDOW);
                Restore _ = scene.processor.reducedMotion()) {
            rig.survival();
            open();
            oneEgg();
            hover();
            lShape();
            rig.survival();
            open();
            sweeps();
            wheels();
            input.closeScreen();
        }
    }

    private void oneEgg() {
        stage(List.of(egg(1)), 0);
        input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
        agree("take the egg from the inventory", 0, 1);
        clickBed(MID_PX, MID_PY);
        agree("place the egg", 1, 0);
        requireSpot(0, MID_PX, MID_PY);
        input.parkMouse();
        context.waitTicks(2);
        rig.window("egg_placed");

        input.pointAtSlot(0);
        context.waitTick();
        context.getInput().holdMouse(GLFW_MOUSE_BUTTON_LEFT);
        try {
            point(SECOND_X, MID_PY);
            context.waitTicks(2);
            rig.window("egg_drag");
        } finally {
            context.getInput().releaseMouse(GLFW_MOUSE_BUTTON_LEFT);
        }
        agree("drag the egg", 1, 0);
        requireSpot(0, SECOND_X, MID_PY);

        input.clickSlot(0, GLFW_MOUSE_BUTTON_LEFT);
        agree("pick the egg up", 0, 1);
        point(MID_PX, MID_PY);
        context.waitTicks(2);
        rig.window("egg_on_cursor");
        clickBed(MID_PX, MID_PY);
        agree("place the egg again", 1, 0);
        requireSpot(0, MID_PX, MID_PY);
    }

    /** Pictures the egg's text at one tick of its incubation, and the same screen without it. */
    private void hover() {
        // The clock of the egg starts a tick after the egg lies on the bed.
        context.waitFor(client -> machine(client).clock(0).running(), TIMEOUT);
        try (Restore _ = scene.frames.freeze()) {
            long shown =
                    HOVER_RUN_TICKS
                            + context.computeOnClient(
                                    client -> ScreenFrames.runTime(machine(client).clock(0), 0));
            input.parkMouse();
            context.waitTicks(2);
            BufferedImage plain = Pictures.read(rig.windowAt("egg_no_hover", shown));
            input.pointAtSlot(0);
            context.waitTicks(2);
            BufferedImage text = Pictures.read(rig.windowAt("egg_hover", shown));
            int changed = Pictures.changedPixels(plain, text).size();
            Constants.LOG.info("[F18] C5 the text of the egg changes {} pixels", changed);
            require(changed >= MIN_HOVER_PIXELS, "No text at the egg: " + changed + " pixels");
        }
        input.parkMouse();
    }

    /** Three corners of a rectangle: each flip and each turn of it gives another picture. */
    private void lShape() {
        stage(List.of(egg(L_SHAPE.size())), 0);
        input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
        for (int place = 0; place < L_SHAPE.size(); place++) {
            GuiPoint click = L_SHAPE.get(place);
            clickBed(click.x(), click.y());
            agree("place egg " + place + " of the L", place + 1, L_SHAPE.size() - place - 1);
            requireSpot(place, click.x(), click.y());
        }
        settleLeans();
        input.parkMouse();
        context.waitTicks(2);
        Path screen = rig.window("l_shape_screen");
        GuiPoint corner = corner();
        // The spectator's eyes go into the gap under the lid; the hidden menu holds the lid up.
        input.gameMode(GameType.SPECTATOR);
        try (Restore _ = scene.hideOpenScreen()) {
            rig.awaitLid(true);
            rig.clearChat();
            Path nest =
                    IncubatorBuildAndTurnClientGameTest.above(
                            scene, rig.name("l_shape_nest"), NEST_VIEW_HEIGHT, NEST_VIEW_FOV);
            int scale = SCREEN_WINDOW.scale();
            BufferedImage bed =
                    Pictures.read(screen)
                            .getSubimage(
                                    (corner.x() + PANE_X) * scale,
                                    (corner.y() + PANE_Y) * scale,
                                    IncubatorRules.PANE_WIDTH * scale,
                                    IncubatorRules.PANE_HEIGHT * scale);
            PictureSheet.beside(screen, rig.name("l_shape"), bed, Pictures.read(nest));
        }
    }

    /**
     * Gives each egg of the L the first lean of the game's own scan at the place of its click. A
     * click leans it at random, so the nest would look different in each run.
     */
    private void settleLeans() {
        rig.change(machine -> {
            EggSpot[] others = new EggSpot[EGG_PLACES];
            for (int place = 0; place < L_SHAPE.size(); place++) {
                EggSpot clicked = machine.eggSpot(place);
                EggSpot fixed =
                        ArmClearance.firstFit(
                                clicked.x(), clicked.z(), clicked.shape(), others, place);
                require(fixed != null, "No fixed lean at " + clicked);
                others[place] = fixed;
            }
            for (int place = 0; place < L_SHAPE.size(); place++) {
                IncubatorCompatRig.setSpot(machine, place, others[place]);
            }
        });
        agree("fix the leans of the L", L_SHAPE.size(), 0);
        for (int place = 0; place < L_SHAPE.size(); place++) {
            requireSpot(place, L_SHAPE.get(place).x(), L_SHAPE.get(place).y());
        }
    }

    /** Drags a stack of eggs over the bed and over three empty slots with each button. */
    private void sweeps() {
        List<GuiPoint> bed = new ArrayList<>();
        GuiPoint corner = corner();
        // The last point lies on the egg that is there already.
        for (int px : List.of(140, SECOND_X, MID_PX)) {
            bed.add(new GuiPoint(corner.x() + PANE_X + px, corner.y() + PANE_Y + MID_PY));
        }
        List<GuiPoint> slots = new ArrayList<>();
        for (int i = 0; i < SWEEP_SLOTS; i++) {
            int slot = input.inventorySlot(SWEEP_SLOT + i);
            slots.add(context.computeOnClient(client -> PlayerInput.slotCentre(client, slot)));
        }
        sweep("left_bed", GLFW_MOUSE_BUTTON_LEFT, bed);
        sweep("right_bed", GLFW_MOUSE_BUTTON_RIGHT, bed);
        sweep("left_slots", GLFW_MOUSE_BUTTON_LEFT, slots);
        sweep("right_slots", GLFW_MOUSE_BUTTON_RIGHT, slots);
    }

    private void sweep(String name, int button, List<GuiPoint> path) {
        stage(List.of(egg(1), egg(SWEEP_EGGS)), 1);
        input.clickSlot(input.inventorySlot(STORAGE), GLFW_MOUSE_BUTTON_LEFT);
        MenuState before = agree("take the stack for " + name, 1, SWEEP_EGGS);
        pointAt(path.getFirst());
        context.waitTick();
        context.getInput().holdMouse(button);
        try {
            for (GuiPoint next : path.subList(1, path.size())) {
                context.waitTicks(2);
                pointAt(next);
            }
            context.waitTicks(2);
        } finally {
            context.getInput().releaseMouse(button);
        }
        MenuState after = settled(name);
        Constants.LOG.info("[F18] C5 drag {} moved {}", name, before.changesTo(after));
        requireKept("Drag " + name, before, after);
        input.parkMouse();
        context.waitTicks(2);
        rig.window("sweep_" + name);
    }

    private void wheels() {
        wheel("plant_slot", SLOT_PLANT_MATTER);
        wheel("egg", 0);
        wheel("inventory", input.inventorySlot(STORAGE));
    }

    /** Turns the wheel one notch up and one notch down over a slot. */
    private void wheel(String name, int menuSlot) {
        ItemStack leaves = new ItemStack(Items.OAK_LEAVES, WHEEL_LEAVES);
        rig.onServer(level -> {
            var inventory = input.player().getInventory();
            input.player().containerMenu.setCarried(ItemStack.EMPTY);
            inventory.clearContent();
            inventory.setItem(STORAGE, leaves.copy());
            var incubator = IncubatorCompatRig.machine(level, MASTER);
            // A full gauge leaves the slot alone, and the next unit goes in half a minute.
            Bed.SINGLE.load(incubator, MachineDye.NONE, FULL_ENERGY_FE, 0, 0);
            incubator.setItem(SLOT_PLANT_MATTER, leaves.copy());
            return null;
        });
        agree("set the wheel stage for " + name, 1, 0);
        input.pointAtSlot(menuSlot);
        context.waitTicks(2);
        for (int notches : new int[] {1, -1}) {
            MenuState before = settled(name);
            int gauge = gauge();
            context.getInput().scroll(notches);
            MenuState after = settled(name);
            String wheel = "wheel " + (notches > 0 ? "up" : "down") + " over " + name;
            Constants.LOG.info("[F18] C5 {} moved {}", wheel, before.changesTo(after));
            requireKept(wheel, before, after);
            int leavesBefore = before.leaves() + gauge;
            int leavesAfter = after.leaves() + gauge();
            require(
                    leavesBefore == leavesAfter,
                    wheel + " changed the leaves from " + leavesBefore + " to " + leavesAfter);
        }
        rig.window("wheel_" + name);
    }

    /** Requires each egg on the bed, on the cursor or in the inventory, and none on the ground. */
    private void requireKept(String action, MenuState before, MenuState after) {
        require(
                before.eggs() == after.eggs(),
                action + " changed the eggs from " + before + " to " + after);
        Map<String, Integer> loose = rig.loose();
        require(loose.isEmpty(), action + " threw " + loose + " on the ground");
    }

    // Step 6: the shift-clicks.

    /** Shift-clicks leaves, a bulb and a container into the stopped machine and out again. */
    void shiftClicks() {
        List<Transfer> transfers =
                List.of(
                        new Transfer(
                                STORAGE,
                                SLOT_PLANT_MATTER,
                                new ItemStack(Items.OAK_LEAVES, WHEEL_LEAVES)),
                        new Transfer(
                                STORAGE + 1, SLOT_BULB, new ItemStack(ItemInit.WARM_BULB.get())),
                        new Transfer(
                                STORAGE + 2,
                                SLOT_CONTAINER,
                                new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get())));
        try (Restore _ = scene.processor.window(SCREEN_WINDOW);
                Restore _ = scene.processor.reducedMotion()) {
            rig.survival();
            input.give(
                    Map.of(
                            STORAGE,
                            transfers.get(0).stack(),
                            STORAGE + 1,
                            transfers.get(1).stack(),
                            STORAGE + 2,
                            transfers.get(2).stack()));
            open();
            // The gauge would take the leaves out of their slot.
            try (Restore _ = scene.frames.freeze()) {
                Map<String, Integer> before = rig.stock();
                for (Transfer transfer : transfers) {
                    input.shiftClickSlot(input.inventorySlot(transfer.from()));
                    transferred(transfer, transfer.stack().getCount());
                }
                input.parkMouse();
                context.waitTicks(2);
                rig.window("shift_in");
                for (Transfer transfer : transfers) {
                    input.shiftClickSlot(transfer.to());
                    transferred(transfer, 0);
                }
                input.parkMouse();
                context.waitTicks(2);
                rig.window("shift_out");
                Map<String, Integer> after = rig.stock();
                require(before.equals(after), "Shift-clicks changed " + before + " to " + after);
            }
            input.closeScreen();
        }
    }

    /** Requires this many of the items in the machine's slot and the rest in the inventory. */
    private void transferred(Transfer transfer, int inMachine) {
        String item = IncubatorCompatRig.itemId(transfer.stack());
        MenuState state = settled("shift-click " + item);
        ItemStack held =
                rig.onServer(level ->
                        IncubatorCompatRig.machine(level, MASTER).getItem(transfer.to()).copy());
        int kept = input.count(stack -> stack.is(transfer.stack().getItem()));
        Constants.LOG.info("[F18] C6 {} in the machine {}, inventory {}", item, held, kept);
        require(
                held.getCount() == inMachine
                        && (inMachine == 0 || ItemStack.matches(held, transfer.stack()))
                        && kept == transfer.stack().getCount() - inMachine,
                "Shift-click of " + item + " left " + state);
    }

    // The mouse and the menu.

    /** Opens the screen with a right click on the pedestal from three blocks away. */
    private void open() {
        Vec3 target = PlayerInput.faceCentre(MASTER.west(), Direction.NORTH);
        input.useAt(
                IncubatorCompatRig.feetBefore(target),
                target,
                hit -> hit.getBlockPos().equals(MASTER.west()));
        context.waitForScreen(IncubatorScreen.class);
        input.parkMouse();
        // The capacity is above 0 once the menu has its first readings.
        context.waitFor(
                client ->
                        client.player.containerMenu instanceof IncubatorMenu menu
                                && menu.plantCapacity() > 0,
                TIMEOUT);
        // The lid moves behind the screen, and a picture must not catch it on its way.
        rig.awaitLid(true);
        context.waitTicks(2);
    }

    /**
     * Empties the open menu, puts the first stacks on the middle of the bed and the others in the
     * inventory from {@link #STORAGE} on, and waits for the client.
     *
     * @param onBed how many of the stacks go on the bed: 0 or 1
     */
    private void stage(List<ItemStack> stacks, int onBed) {
        rig.onServer(level -> {
            var player = input.player();
            var incubator = IncubatorCompatRig.machine(level, MASTER);
            incubator.clearContent();
            player.getInventory().clearContent();
            player.containerMenu.setCarried(ItemStack.EMPTY);
            if (onBed > 0) {
                player.containerMenu.setCarried(stacks.getFirst().copy());
                require(incubator.placeEgg(player, MID_PX, MID_PY), "No room for the first egg");
            }
            for (int i = onBed; i < stacks.size(); i++) {
                player.getInventory().setItem(STORAGE + i - onBed, stacks.get(i).copy());
            }
            return null;
        });
        agree("set the stage", onBed, 0);
    }

    private static ItemStack egg(int count) {
        return IncubatorMachine.unincubatedEgg(EntityInit.GALLIMIMUS.get()).copyWithCount(count);
    }

    private GuiPoint corner() {
        return context.computeOnClient(
                client -> PlayerInput.corner((IncubatorScreen) client.gui.screen()));
    }

    private void pointAt(GuiPoint place) {
        input.pointAtGui(place.x(), place.y());
    }

    /** Moves the mouse to a place of the bed pane. No tick passes. */
    private void point(int px, int py) {
        GuiPoint corner = corner();
        input.pointAtGui(corner.x() + PANE_X + px, corner.y() + PANE_Y + py);
    }

    private void clickBed(int px, int py) {
        point(px, py);
        context.waitTick();
        context.getInput().pressMouse(GLFW_MOUSE_BUTTON_LEFT);
        input.sync();
    }

    private int gauge() {
        return rig.onServer(level -> IncubatorCompatRig.machine(level, MASTER).plantMatter());
    }

    private static IncubatorMenu clientMenu(AbstractContainerMenu menu) {
        require(menu instanceof IncubatorMenu, "The open menu is " + menu);
        return (IncubatorMenu) menu;
    }

    /** Requires the same menu on both sides with these eggs, and no egg anywhere else. */
    private MenuState agree(String action, int onBed, int carried) {
        MenuState state = settled(action);
        Constants.LOG.info(
                "[F18] C5 {}: {} on the bed, {} on the cursor, {} in all",
                action,
                state.onBed(),
                state.carried(),
                state.eggs());
        require(
                state.onBed() == onBed && state.carried() == carried,
                action + ": wanted " + onBed + " on the bed and " + carried + " carried: " + state);
        return state;
    }

    /** Waits until the client's menu and egg spots are the server's, and returns them. */
    private MenuState settled(String action) {
        input.sync();
        MenuState server = null;
        MenuState client = null;
        for (int tick = 0; tick < AGREE_TICKS; tick++) {
            server = rig.onServer(level -> MenuState.of(input.player().containerMenu));
            client = context.computeOnClient(game -> MenuState.of(game.player.containerMenu));
            if (server.equals(client)) {
                return server;
            }
            context.waitTick();
        }
        throw new IllegalStateException(
                action + ": the client has " + client + ", the server " + server);
    }

    /** Requires the egg of a place at the clicked point of the pane, on both sides. */
    private void requireSpot(int place, int px, int py) {
        EggSpot server =
                rig.onServer(level -> IncubatorCompatRig.machine(level, MASTER).eggSpot(place));
        EggSpot client = context.computeOnClient(game -> machine(game).eggSpot(place));
        float x = IncubatorRules.nestX(px);
        float z = IncubatorRules.nestZ(py);
        Constants.LOG.info(
                "[F18] C5 egg {} clicked at pane {},{} = nest {},{}: server {}, client {}",
                place,
                px,
                py,
                x,
                z,
                server,
                client);
        for (EggSpot spot : Arrays.asList(server, client)) {
            require(
                    spot != null
                            && Math.abs(spot.x() - x) < SPOT_TOLERANCE_PX
                            && Math.abs(spot.z() - z) < SPOT_TOLERANCE_PX,
                    "Egg " + place + " is at " + spot + ", not at " + x + "," + z);
        }
    }

    /**
     * A stack that goes into the machine and out again.
     *
     * @param from its inventory slot
     * @param to its slot in the machine
     * @param stack the whole stack
     */
    private record Transfer(int from, int to, ItemStack stack) {}

    /**
     * What one side's open Incubator menu holds.
     *
     * @param stacks each slot of the menu, then the cursor, as an item id and a count
     * @param spots the spot of each egg place; null for an empty place
     * @param onBed the eggs on the bed
     * @param carried the items on the cursor
     * @param eggs the eggs in all slots and on the cursor
     * @param leaves the oak leaves in all slots and on the cursor
     */
    private record MenuState(
            List<String> stacks,
            List<EggSpot> spots,
            int onBed,
            int carried,
            int eggs,
            int leaves) {
        /** Reads a menu on its own thread. */
        static MenuState of(AbstractContainerMenu open) {
            IncubatorMenu menu = clientMenu(open);
            List<ItemStack> all = new ArrayList<>();
            menu.slots.forEach(slot -> all.add(slot.getItem()));
            all.add(menu.getCarried());
            List<EggSpot> spots = new ArrayList<>();
            for (int place = 0; place < EGG_PLACES; place++) {
                spots.add(menu.incubator().eggSpot(place));
            }
            ToIntFunction<ItemStack> eggs =
                    stack -> stack.is(ItemInit.UNINCUBATED_EGG.get()) ? stack.getCount() : 0;
            return new MenuState(
                    all.stream().map(MenuState::text).toList(),
                    // List.copyOf refuses the null of an empty place.
                    Collections.unmodifiableList(spots),
                    all.subList(0, EGG_PLACES).stream().mapToInt(eggs).sum(),
                    menu.getCarried().getCount(),
                    all.stream().mapToInt(eggs).sum(),
                    all.stream()
                            .mapToInt(stack -> stack.is(Items.OAK_LEAVES) ? stack.getCount() : 0)
                            .sum());
        }

        private static String text(ItemStack stack) {
            return stack.isEmpty()
                    ? "-"
                    : IncubatorCompatRig.itemId(stack) + " x" + stack.getCount();
        }

        /** Names each slot that changed, as the menu's index with its old and its new stack. */
        String changesTo(MenuState after) {
            List<String> changes = new ArrayList<>();
            for (int i = 0; i < stacks.size(); i++) {
                if (!stacks.get(i).equals(after.stacks.get(i))) {
                    String place = i == stacks.size() - 1 ? "cursor" : "slot " + i;
                    changes.add(place + ": " + stacks.get(i) + " -> " + after.stacks.get(i));
                }
            }
            if (!spots.equals(after.spots)) {
                changes.add("egg spots: " + spots + " -> " + after.spots);
            }
            return changes.isEmpty() ? "nothing" : String.join("; ", changes);
        }
    }
}
