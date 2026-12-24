package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MAX_X;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MAX_Y;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MIN_X;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MIN_Y;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_1;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_F;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;
import static org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL;
import static org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.mixin.client.gametest.input.KeyboardHandlerAccessor;
import net.fabricmc.fabric.mixin.client.gametest.input.MouseHandlerAccessor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * F1.8 X1, X2 and X3. A survival player with the Incubator screen open does {@value #ACTIONS}
 * random but legal actions, three times from a new machine, each time with another fixed seed:
 * clicks, shift-clicks, double clicks, number keys, the drop keys, the offhand key, drags over the
 * bed, the slots and the inventory, clicks outside the panel, and closing and opening the screen.
 * The arm turns each egg every {@value #TURN_TICKS} ticks here, so eggs also go away during their
 * turn. In the third seed the player also puts a dev bulb in, at the first action and again every
 * 50 actions, so eggs become incubated or cracked during the clicks.
 *
 * <p>Code checks after each action. X1: each kind of item in the inventory, on the cursor, in the
 * machine and on the ground has the count of the start; one leaf counts as one plant matter, and
 * the use of plant matter is off. X2: the menus of the client and the server hold the same stacks,
 * and both show the same eggs at the same spots. X3: no two eggs overlap by {@link ArmClearance}, a
 * place holds one egg, and each egg that incubates has a spot. A failure names the seed, the number
 * of the action and the last ten actions, and the other seeds still run. The seed fixes the choices
 * and the level's random at the start; the lean of an egg can still differ from run to run.
 *
 * <ul>
 *   <li>{@code f18_x1_seed<n>_start}: the Incubator screen with an empty bed and a full, mixed
 *       inventory below it.
 *   <li>{@code f18_x1_seed<n>_middle}, {@code f18_x1_seed<n>_end}: the same screen after half of
 *       the actions and after all of them: eggs, leaves and slots in any mix, no egg over another
 *       egg, no egg outside the bed, no pink or black square. A stack can be on the pointer.
 *   <li>{@code f18_x1_seed<n>_failure}: only when a check failed: the moment of the failure.
 * </ul>
 */
public final class IncubatorFuzzClientGameTest implements FabricClientGameTest {
    private static final int ACTIONS = 400;
    private static final int TURN_TICKS = 200;
    private static final List<Integer> SEEDS = List.of(1812, 2026, 41_507);

    /** The seed whose player also has a dev bulb. */
    private static final int DEV_BULB_SEED = 41_507;

    /** Small, because each action draws a few frames without a graphics card. */
    private static final WindowSize WINDOW = new WindowSize(860, 720, 2);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        SceneParts parts = new SceneParts("IncubatorFuzz");
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            IncubatorPlay play = new IncubatorPlay(context, world);
            play.calmWorld();
            play.input.gameMode(GameType.SURVIVAL);
            play.scene.power(IncubatorPlay.MASTER);
            try (Restore _ = play.scene.window(WINDOW);
                    Restore _ =
                            play.serverValues(
                                    Map.of(
                                            IncubatorPlay.PLANT_USE,
                                            0,
                                            IncubatorPlay.TURN_INTERVAL,
                                            TURN_TICKS))) {
                for (int seed : SEEDS) {
                    parts.run("X1-X3 seed " + seed, () -> new Run(play, seed).play());
                }
                play.closeAnyScreen();
            }
        }
        parts.finish();
    }

    /** What the player can do, with how often it comes up. */
    private enum Action {
        LEFT_CLICK(14),
        RIGHT_CLICK(12),
        SHIFT_CLICK(10),
        DOUBLE_CLICK(6),
        NUMBER_KEY(10),
        OFFHAND_KEY(5),
        DROP_KEY(3),
        DROP_STACK_KEY(1),
        TAKE_EGGS(6),
        PLACE_EGG(18),
        DRAG_EGG(8),
        DRAG_STACK(6),
        SUPPLY(4),
        CLICK_OUTSIDE(2),
        REOPEN(3);

        private static final List<Action> ALL = List.of(values());

        private final int weight;

        Action(int weight) {
            this.weight = weight;
        }

        static Action pick(RandomSource random) {
            int at = random.nextInt(ALL.stream().mapToInt(action -> action.weight).sum());
            for (Action action : ALL) {
                at -= action.weight;
                if (at < 0) {
                    return action;
                }
            }
            throw new AssertionError("The weights do not add up");
        }
    }

    /** One seed from a new machine and a new inventory to its last action. */
    private static final class Run {
        private static final int NO_SLOT = -1;
        private static final int INVENTORY_SLOTS = 36;
        private static final int HOTBAR_SLOTS = 9;
        private static final int REMEMBERED = 10;
        private static final int BULB_EVERY_ACTIONS = 50;

        /** A full gauge takes 200 ticks, in each of which the slot of the leaves changes. */
        private static final int AGREE_TICKS = 300;

        private static final int WALK_REACH_Z = 1;
        private static final int OUTSIDE_X = -60;
        private static final int OUTSIDE_Y = 120;
        private static final int LEAST_EGGS_AT_ONCE = 3;

        private final IncubatorPlay play;
        private final int seed;
        private final RandomSource random;
        private final Deque<String> last = new ArrayDeque<>(REMEMBERED);
        private int lastClicked = NO_SLOT;
        private int mostEggs;
        private int mostPlantMatter;
        private int mostOnGround;
        private int reopened;
        private boolean bulbDue;

        Run(IncubatorPlay play, int seed) {
            this.play = play;
            this.seed = seed;
            random = RandomSource.create(seed);
        }

        void play() {
            Constants.LOG.info("[F18] X1 seed {} starts, {} actions", seed, ACTIONS);
            reset();
            Census start = census();
            int action = 0;
            try {
                play.input.parkMouse();
                play.context.waitTick();
                picture("start");
                for (action = 1; action <= ACTIONS; action++) {
                    act(action);
                    check(start);
                    if (action == ACTIONS / 2) {
                        picture("middle");
                    }
                }
                picture("end");
            } catch (RuntimeException | AssertionError failure) {
                // Fabric's waits throw AssertionError. The caller goes on with the next seed.
                failurePicture(failure);
                throw new IllegalStateException(
                        "Seed "
                                + seed
                                + ", action "
                                + action
                                + ": "
                                + failure.getMessage()
                                + "\n  the last actions:\n  "
                                + String.join("\n  ", last),
                        failure);
            }
            Census end = census();
            Constants.LOG.info(
                    "[F18] X1 seed {} ended: most eggs {}, most plant matter {}, most items on the"
                            + " ground {}, reopened {}, start {}, end {}",
                    seed,
                    mostEggs,
                    mostPlantMatter,
                    mostOnGround,
                    reopened,
                    start,
                    end);
            require(
                    mostEggs >= LEAST_EGGS_AT_ONCE && mostPlantMatter > 0 && reopened > 0,
                    "The clicks of seed " + seed + " never worked the Incubator");
            require(
                    seed != DEV_BULB_SEED || end.finished() > start.finished(),
                    "No egg of seed " + seed + " changed its kind, so X1 did not test that");
        }

        private void picture(String name) {
            play.scene.capture("f18_x1_seed" + seed + "_" + name);
        }

        /** Saves the moment of a failure. A failure of the picture must not hide the real one. */
        private void failurePicture(Throwable failure) {
            try {
                picture("failure");
            } catch (RuntimeException | AssertionError second) {
                failure.addSuppressed(second);
            }
        }

        private void reset() {
            for (int button : List.of(GLFW_MOUSE_BUTTON_LEFT, GLFW_MOUSE_BUTTON_RIGHT)) {
                play.context.getInput().releaseMouse(button);
            }
            play.closeAnyScreen();
            play.renewMachine();
            play.world
                    .getServer()
                    .runOnServer(server -> server.overworld().getRandom().setSeed(seed));
            // Before the inventory, whose bulbs would go in with the use of the machine.
            play.input.give(Map.of());
            play.openByHand();
            play.input.put(startStacks());
            play.input.sync();
        }

        /** Deals the stacks onto random inventory slots. */
        private Map<Integer, ItemStack> startStacks() {
            List<ItemStack> stacks = new ArrayList<>();
            stacks.add(egg(Species.TYRANNOSAURUS, 16));
            stacks.add(egg(Species.GALLIMIMUS, 5));
            stacks.add(egg(Species.BRACHIOSAURUS, 3));
            stacks.add(egg(Species.TRICERATOPS, 1));
            stacks.add(egg(Species.TRICERATOPS, 1));
            stacks.add(egg(Species.VELOCIRAPTOR, 2));
            stacks.add(egg(Species.DILOPHOSAURUS, 1));
            stacks.add(new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
            stacks.add(new ItemStack(Items.OAK_LEAVES, 64));
            stacks.add(new ItemStack(Items.BIRCH_LEAVES, 40));
            stacks.add(new ItemStack(Items.OAK_LEAVES, 7));
            stacks.add(new ItemStack(ItemInit.WARM_BULB.get()));
            stacks.add(new ItemStack(ItemInit.WARMER_BULB.get()));
            stacks.add(new ItemStack(ItemInit.HOT_BULB.get()));
            if (seed == DEV_BULB_SEED) {
                stacks.add(new ItemStack(ItemInit.DEV_BULB.get()));
            }
            stacks.add(new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()));
            stacks.add(new ItemStack(ItemInit.LARGE_CONTAINER_UPGRADE.get()));
            stacks.add(new ItemStack(Items.COBBLESTONE, 32));
            Map<Integer, ItemStack> dealt = new TreeMap<>();
            for (ItemStack stack : stacks) {
                int slot = random.nextInt(INVENTORY_SLOTS);
                while (dealt.containsKey(slot)) {
                    slot = (slot + 1) % INVENTORY_SLOTS;
                }
                dealt.put(slot, stack);
            }
            return dealt;
        }

        private static ItemStack egg(Species species, int count) {
            return IncubatorMachine.unincubatedEgg(species.type()).copyWithCount(count);
        }

        // The actions.

        private void act(int number) {
            if (seed == DEV_BULB_SEED) {
                bulbDue |= number % BULB_EVERY_ACTIONS == 1;
                if (bulbDue && putDevBulbIn(number)) {
                    return;
                }
            }
            Action action = Action.pick(random);
            boolean holdsEgg = carries(stack -> stack.is(ItemInit.UNINCUBATED_EGG.get()));
            if (action == Action.PLACE_EGG && !holdsEgg) {
                action = Action.TAKE_EGGS;
            }
            if (action == Action.TAKE_EGGS && !carries(ItemStack::isEmpty)) {
                action = holdsEgg ? Action.PLACE_EGG : Action.LEFT_CLICK;
            }
            note(number + " " + action + ", cursor " + carried());
            switch (action) {
                case LEFT_CLICK -> click(target(), GLFW_MOUSE_BUTTON_LEFT, 0);
                case RIGHT_CLICK -> click(target(), GLFW_MOUSE_BUTTON_RIGHT, 0);
                case SHIFT_CLICK -> click(target(), GLFW_MOUSE_BUTTON_LEFT, GLFW_MOD_SHIFT);
                case DOUBLE_CLICK -> doubleClick();
                case NUMBER_KEY -> key(GLFW_KEY_1 + random.nextInt(HOTBAR_SLOTS), 0);
                case OFFHAND_KEY -> key(GLFW_KEY_F, 0);
                case DROP_KEY -> key(GLFW_KEY_Q, 0);
                case DROP_STACK_KEY -> key(GLFW_KEY_Q, GLFW_MOD_CONTROL);
                case TAKE_EGGS ->
                        click(
                                slotWith(stack -> stack.is(ItemInit.UNINCUBATED_EGG.get())),
                                random.nextBoolean()
                                        ? GLFW_MOUSE_BUTTON_LEFT
                                        : GLFW_MOUSE_BUTTON_RIGHT,
                                0);
                case PLACE_EGG -> placeEgg();
                case DRAG_EGG -> dragEgg();
                case DRAG_STACK -> dragStack();
                case SUPPLY ->
                        click(slotWith(Run::isSupply), GLFW_MOUSE_BUTTON_LEFT, GLFW_MOD_SHIFT);
                case CLICK_OUTSIDE -> clickOutside();
                case REOPEN -> reopen();
            }
        }

        /**
         * Puts the dev bulb into its slot with the mouse, in exchange for the bulb that is there.
         * The random soon takes it out again, and an egg needs 200 ticks with it.
         *
         * @return false when the player cannot do it now, so that a later action does it
         */
        private boolean putDevBulbIn(int number) {
            int slot =
                    play.context.computeOnClient(client -> {
                        var menu = IncubatorPlay.menu(client);
                        for (int at = SLOT_BULB; at < menu.slots.size(); at++) {
                            if (menu.getSlot(at).getItem().is(ItemInit.DEV_BULB.get())) {
                                return at;
                            }
                        }
                        return NO_SLOT;
                    });
            if (slot == SLOT_BULB) {
                bulbDue = false;
                return false;
            }
            if (slot == NO_SLOT || slot == lastClicked || !carries(ItemStack::isEmpty)) {
                return false;
            }
            bulbDue = false;
            note(number + " put the dev bulb in");
            click(slot, GLFW_MOUSE_BUTTON_LEFT, 0);
            click(SLOT_BULB, GLFW_MOUSE_BUTTON_LEFT, 0);
            if (!carries(ItemStack::isEmpty)) {
                click(slot, GLFW_MOUSE_BUTTON_LEFT, 0);
            }
            return true;
        }

        private void note(String what) {
            if (last.size() == REMEMBERED) {
                last.removeFirst();
            }
            last.addLast(what);
        }

        /** Adds what the random chose to the last action. */
        private void detail(String what) {
            last.addLast(last.removeLast() + ", " + what);
        }

        private boolean carries(Predicate<ItemStack> check) {
            return play.context.computeOnClient(
                    client -> check.test(client.player.containerMenu.getCarried()));
        }

        private String carried() {
            return play.context.computeOnClient(
                    client -> client.player.containerMenu.getCarried().toString());
        }

        private static boolean isSupply(ItemStack stack) {
            return stack.is(TagInit.PLANT_MATTER)
                    || stack.is(ItemInit.WARM_BULB.get())
                    || stack.is(ItemInit.HOT_BULB.get())
                    || stack.is(ItemInit.DEV_BULB.get())
                    || stack.is(ItemInit.SMALL_CONTAINER_UPGRADE.get())
                    || stack.is(ItemInit.LARGE_CONTAINER_UPGRADE.get());
        }

        /**
         * Picks a slot that shows: an egg on the bed, one of the other machine slots or one of the
         * inventory. It never picks the slot of the last click: two quick clicks on one slot are a
         * double click, and then the result would depend on the speed of this machine.
         */
        private int target() {
            int kind = random.nextInt(10);
            List<Integer> eggs = eggSlots();
            int slot;
            if (kind < 3 && !eggs.isEmpty()) {
                slot = eggs.get(random.nextInt(eggs.size()));
            } else if (kind < 5) {
                slot = SLOT_PLANT_MATTER + random.nextInt(SLOT_CONTAINER - SLOT_PLANT_MATTER + 1);
            } else {
                slot = SLOT_CONTAINER + 1 + random.nextInt(INVENTORY_SLOTS);
            }
            if (slot != lastClicked) {
                return slot;
            }
            return slot == SLOT_CONTAINER + INVENTORY_SLOTS ? SLOT_CONTAINER + 1 : nextSlot(slot);
        }

        private static int nextSlot(int slot) {
            return Math.max(SLOT_PLANT_MATTER, slot + 1);
        }

        private List<Integer> eggSlots() {
            return play.context.computeOnClient(client -> {
                List<Integer> found = new ArrayList<>();
                for (int place = 0; place < EGG_PLACES; place++) {
                    if (IncubatorPlay.menu(client).getSlot(place).isActive()) {
                        found.add(place);
                    }
                }
                return List.copyOf(found);
            });
        }

        /** Picks an inventory slot whose stack passes the check, or any target if none does. */
        private int slotWith(Predicate<ItemStack> check) {
            List<Integer> found =
                    play.context.computeOnClient(client -> {
                        List<Integer> slots = new ArrayList<>();
                        var menu = IncubatorPlay.menu(client);
                        for (int slot = SLOT_CONTAINER + 1; slot < menu.slots.size(); slot++) {
                            if (slot != lastClicked && check.test(menu.getSlot(slot).getItem())) {
                                slots.add(slot);
                            }
                        }
                        return List.copyOf(slots);
                    });
            return found.isEmpty() ? target() : found.get(random.nextInt(found.size()));
        }

        private void click(int slot, int button, int modifiers) {
            detail("slot " + slot + ", button " + button + ", modifiers " + modifiers);
            lastClicked = slot;
            play.input.pointAtSlot(slot);
            // The screen finds the hovered slot when it draws.
            play.context.waitTick();
            mouse(button, modifiers, GLFW_PRESS);
            mouse(button, modifiers, GLFW_RELEASE);
        }

        private void doubleClick() {
            click(target(), GLFW_MOUSE_BUTTON_LEFT, 0);
            mouse(GLFW_MOUSE_BUTTON_LEFT, 0, GLFW_PRESS);
            mouse(GLFW_MOUSE_BUTTON_LEFT, 0, GLFW_RELEASE);
        }

        private void key(int key, int modifiers) {
            int slot = target();
            detail("key " + key + " over slot " + slot + ", modifiers " + modifiers);
            play.input.pointAtSlot(slot);
            play.context.waitTick();
            play.context.runOnClient(client -> {
                var keyboard = (KeyboardHandlerAccessor) client.keyboardHandler;
                long window = client.getWindow().handle();
                KeyEvent event = new KeyEvent(key, 0, modifiers);
                keyboard.invokeKeyPress(window, GLFW_PRESS, event);
                keyboard.invokeKeyPress(window, GLFW_RELEASE, event);
            });
        }

        /**
         * Sends one edge of a button through the game's mouse handler. Fabric's own input always
         * sends no modifiers, and vanilla reads Shift from the event.
         */
        private void mouse(int button, int modifiers, int edge) {
            play.context.runOnClient(client ->
                    ((MouseHandlerAccessor) client.mouseHandler)
                            .invokeOnButton(
                                    client.getWindow().handle(),
                                    new MouseButtonInfo(button, modifiers),
                                    edge));
        }

        private int randomPx() {
            return PANE_MIN_X + random.nextInt(PANE_MAX_X - PANE_MIN_X + 1);
        }

        private int randomPy() {
            return PANE_MIN_Y + random.nextInt(PANE_MAX_Y - PANE_MIN_Y + 1);
        }

        private void placeEgg() {
            int px = randomPx();
            int py = randomPy();
            int button = random.nextInt(4) == 0 ? GLFW_MOUSE_BUTTON_RIGHT : GLFW_MOUSE_BUTTON_LEFT;
            detail("bed " + px + "," + py + ", button " + button);
            lastClicked = NO_SLOT;
            play.pointAtBed(px, py);
            play.context.waitTick();
            mouse(button, 0, GLFW_PRESS);
            mouse(button, 0, GLFW_RELEASE);
        }

        /** Drags an egg of the bed to a random place, sometimes off the bed. */
        private void dragEgg() {
            List<Integer> eggs = eggSlots();
            if (eggs.isEmpty()) {
                click(target(), GLFW_MOUSE_BUTTON_LEFT, 0);
                return;
            }
            int slot = eggs.get(random.nextInt(eggs.size()));
            boolean away = random.nextInt(5) == 0;
            int px = randomPx();
            int py = randomPy();
            int end = SLOT_CONTAINER + 1 + random.nextInt(INVENTORY_SLOTS);
            detail("egg " + slot + (away ? " to slot " + end : " to bed " + px + "," + py));
            lastClicked = slot;
            play.input.pointAtSlot(slot);
            play.context.waitTick();
            mouse(GLFW_MOUSE_BUTTON_LEFT, 0, GLFW_PRESS);
            try {
                if (away) {
                    play.input.pointAtSlot(end);
                } else {
                    play.pointAtBed(px, py);
                }
                play.context.waitTicks(random.nextInt(3));
            } finally {
                mouse(GLFW_MOUSE_BUTTON_LEFT, 0, GLFW_RELEASE);
            }
        }

        /** Holds a button and goes over some slots, as a player spreads a stack. */
        private void dragStack() {
            int button = random.nextBoolean() ? GLFW_MOUSE_BUTTON_LEFT : GLFW_MOUSE_BUTTON_RIGHT;
            int first = target();
            detail("button " + button + " from slot " + first);
            lastClicked = first;
            play.input.pointAtSlot(first);
            play.context.waitTick();
            mouse(button, 0, GLFW_PRESS);
            try {
                int more = 1 + random.nextInt(4);
                for (int i = 0; i < more; i++) {
                    int slot = SLOT_PLANT_MATTER + random.nextInt(INVENTORY_SLOTS);
                    detail("over " + slot);
                    play.input.pointAtSlot(slot);
                    play.context.waitTick();
                }
            } finally {
                mouse(button, 0, GLFW_RELEASE);
            }
        }

        /** Throws the held stack, or one of it, on the ground. */
        private void clickOutside() {
            int button = random.nextBoolean() ? GLFW_MOUSE_BUTTON_LEFT : GLFW_MOUSE_BUTTON_RIGHT;
            detail("button " + button);
            lastClicked = NO_SLOT;
            var pane = play.pane();
            play.input.pointAtGui(pane.x() + OUTSIDE_X, pane.y() + OUTSIDE_Y);
            play.context.waitTick();
            mouse(button, 0, GLFW_PRESS);
            mouse(button, 0, GLFW_RELEASE);
        }

        /** Closes the screen, walks over an item that lies in front, and opens the screen again. */
        private void reopen() {
            int key = random.nextBoolean() ? GLFW_KEY_ESCAPE : GLFW_KEY_E;
            detail("close key " + key);
            play.context.getInput().pressKey(key);
            play.context.waitFor(client -> client.gui.screen() == null);
            play.input.sync();
            var item =
                    play.world.getServer().computeOnServer(server -> reachable(server.overworld()));
            if (item != null) {
                detail("walk to " + item);
                play.input.stand(item, item.add(0, 1, 1));
                play.context.waitTicks(2);
            }
            play.openByHand();
            lastClicked = NO_SLOT;
            reopened++;
        }

        private static @Nullable Vec3 reachable(ServerLevel level) {
            for (ItemEntity item : IncubatorPlay.ground(level)) {
                var at = item.position();
                if (item.onGround()
                        && at.y < IncubatorPlay.MASTER.getY() + 0.5
                        && at.z < IncubatorPlay.MASTER.getZ() - WALK_REACH_Z) {
                    return at;
                }
            }
            return null;
        }

        // The checks.

        private void check(Census start) {
            play.world.getConnection().waitForServerboundPackets();
            play.world
                    .getServer()
                    .runOnServer(server -> {
                        checkBed(IncubatorPlay.machine(server));
                        // A dropped item is gone after 6,000 ticks, which a slow seed can reach.
                        IncubatorPlay.ground(server.overworld())
                                .forEach(ItemEntity::setUnlimitedLifetime);
                        mostOnGround =
                                Math.max(
                                        mostOnGround,
                                        IncubatorPlay.ground(server.overworld()).stream()
                                                .mapToInt(item -> item.getItem().getCount())
                                                .sum());
                    });
            Census now = census();
            mostPlantMatter = Math.max(mostPlantMatter, now.gauge());
            List<String> changes = now.changesFrom(start);
            require(
                    changes.isEmpty(),
                    "X1 lost or copied items: " + changes + "; start " + start + ", now " + now);
            agree();
        }

        /** X3, on the server thread. */
        private void checkBed(IncubatorBlockEntity machine) {
            int eggs = 0;
            for (int place = 0; place < EGG_PLACES; place++) {
                ItemStack stack = machine.getItem(place);
                if (stack.isEmpty()) {
                    require(
                            machine.eggSpot(place) == null,
                            "X3 a spot with no egg at place " + place);
                    continue;
                }
                eggs++;
                EggSpot spot = machine.eggSpot(place);
                require(
                        stack.getCount() == 1
                                && machine.eggKind(place) != EggKind.NONE
                                && spot != null,
                        "X3 place " + place + " holds " + stack + " at the spot " + spot);
                EggSpot[] others = IncubatorPlay.spots(machine, place);
                require(
                        ArmClearance.eggFits(spot, others, others.length),
                        "X3 the egg of place "
                                + place
                                + " overlaps: "
                                + IncubatorPlay.bed(machine));
            }
            mostEggs = Math.max(mostEggs, eggs);
        }

        /** X2. Waits until both sides agree in one and the same moment. */
        private void agree() {
            String difference = "";
            for (int tick = 0; tick < AGREE_TICKS; tick++) {
                View server =
                        play.world
                                .getServer()
                                .computeOnServer(s ->
                                        View.of(play.input.player(), IncubatorPlay.machine(s)));
                difference =
                        play.context.computeOnClient(client -> {
                            require(
                                    client.gui.screen() != null,
                                    "X2 the Incubator's screen closed by itself");
                            return View.of(client.player, IncubatorPlay.machine(client.level))
                                    .differenceFrom(server);
                        });
                if (difference.isEmpty()) {
                    return;
                }
                play.context.waitTick();
            }
            throw new IllegalStateException(
                    "X2 client and server still differ after "
                            + AGREE_TICKS
                            + " ticks: "
                            + difference);
        }

        private Census census() {
            return play.world
                    .getServer()
                    .computeOnServer(server ->
                            Census.of(play.input.player(), IncubatorPlay.machine(server)));
        }
    }

    /**
     * What one side shows of the menu and of the bed.
     *
     * @param stacks copies of the menu's stacks, the one on the cursor last
     * @param bed the egg places as {@link IncubatorPlay#bed} gives them
     */
    private record View(List<ItemStack> stacks, List<String> bed) {
        static View of(Player player, IncubatorBlockEntity machine) {
            AbstractContainerMenu menu = player.containerMenu;
            List<ItemStack> stacks = new ArrayList<>(menu.slots.size() + 1);
            menu.slots.forEach(slot -> stacks.add(slot.getItem().copy()));
            stacks.add(menu.getCarried().copy());
            return new View(List.copyOf(stacks), IncubatorPlay.bed(machine));
        }

        /** Returns the first difference in words, or an empty text. */
        String differenceFrom(View server) {
            if (stacks.size() != server.stacks.size()) {
                return "another menu: " + stacks.size() + " and " + server.stacks.size();
            }
            for (int slot = 0; slot < stacks.size(); slot++) {
                if (!ItemStack.matches(stacks.get(slot), server.stacks.get(slot))) {
                    return (slot == stacks.size() - 1 ? "cursor" : "slot " + slot)
                            + ": client "
                            + stacks.get(slot)
                            + ", server "
                            + server.stacks.get(slot);
                }
            }
            return bed.equals(server.bed) ? "" : "bed: client " + bed + ", server " + server.bed;
        }
    }

    /**
     * Every item of the player, the machine and the ground at one server tick.
     *
     * @param others the count of each item that never changes its kind
     * @param leaves the count of each plant item that is still an item
     * @param gauge the plant matter in the machine
     * @param fresh the count of unincubated eggs by species
     * @param ready the count of incubated eggs by species
     * @param cracked the count of cracked eggs, which have no species
     */
    private record Census(
            Map<String, Integer> others,
            Map<String, Integer> leaves,
            int gauge,
            Map<String, Integer> fresh,
            Map<String, Integer> ready,
            int cracked) {
        /** Server thread only. */
        static Census of(ServerPlayer player, IncubatorBlockEntity machine) {
            List<ItemStack> all = new ArrayList<>();
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                all.add(inventory.getItem(slot));
            }
            all.add(player.containerMenu.getCarried());
            for (int slot = 0; slot < machine.getContainerSize(); slot++) {
                all.add(machine.getItem(slot));
            }
            IncubatorPlay.ground(player.level()).forEach(item -> all.add(item.getItem()));

            Map<String, Integer> others = new TreeMap<>();
            Map<String, Integer> leaves = new TreeMap<>();
            Map<String, Integer> fresh = new TreeMap<>();
            Map<String, Integer> ready = new TreeMap<>();
            int cracked = 0;
            for (ItemStack stack : all) {
                String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                if (stack.is(TagInit.PLANT_MATTER)) {
                    leaves.merge(item, stack.getCount(), Integer::sum);
                } else if (stack.is(ItemInit.UNINCUBATED_EGG.get())) {
                    fresh.merge(species(stack), stack.getCount(), Integer::sum);
                } else if (stack.is(ItemInit.INCUBATED_EGG.get())) {
                    ready.merge(species(stack), stack.getCount(), Integer::sum);
                } else if (stack.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get())) {
                    cracked += stack.getCount();
                } else if (!stack.isEmpty()) {
                    others.merge(item, stack.getCount(), Integer::sum);
                }
            }
            return new Census(others, leaves, machine.plantMatter(), fresh, ready, cracked);
        }

        private static String species(ItemStack egg) {
            return BuiltInRegistries.ENTITY_TYPE
                    .getKey(DinoData.fromStack(egg).getBaseDino())
                    .getPath();
        }

        private static int sum(Map<String, Integer> counts) {
            return counts.values().stream().mapToInt(Integer::intValue).sum();
        }

        /** Returns the count of the eggs whose incubation has ended. */
        int finished() {
            return sum(ready) + cracked;
        }

        /** Returns each count that no rule of the Incubator explains. */
        List<String> changesFrom(Census start) {
            List<String> found = new ArrayList<>();
            if (!others.equals(start.others)) {
                found.add("items " + start.others + " to " + others);
            }
            int plants = sum(leaves) + gauge;
            int plantsBefore = sum(start.leaves) + start.gauge;
            if (plants != plantsBefore) {
                found.add("leaves and plant matter " + plantsBefore + " to " + plants);
            }
            leaves.forEach((leaf, count) -> {
                if (count > start.leaves.getOrDefault(leaf, 0)) {
                    found.add("more " + leaf);
                }
            });
            int eggs = sum(fresh) + sum(ready) + cracked;
            int eggsBefore = sum(start.fresh) + sum(start.ready) + start.cracked;
            if (eggs != eggsBefore || cracked < start.cracked) {
                found.add("eggs " + eggsBefore + " to " + eggs);
            }
            for (String species : start.fresh.keySet()) {
                int now = fresh.getOrDefault(species, 0) + ready.getOrDefault(species, 0);
                int before = start.fresh.get(species) + start.ready.getOrDefault(species, 0);
                // Each egg that cracked is gone from one species.
                if (now > before || now < before - (cracked - start.cracked)) {
                    found.add("eggs of " + species + " " + before + " to " + now);
                }
            }
            return found;
        }
    }
}
