package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.ANSWER_TICKS;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SPOT;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.OtherModsRig.Panel;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.fabricmc.fabric.mixin.client.gametest.input.MouseHandlerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * Mouse Tweaks and Inventory Profiles Next on a vanilla chest and on each Nublar machine's screen,
 * and the tooltips there beside the mods that draw them. GameTest thread only.
 */
final class OtherModsInventoryPart {
    private static final String IPN_SCREENS =
            "org.anti_ad.mc.ipnext.gui.inject.ContainerScreenEventHandler";

    /** The mods of the group that change or add to a tooltip. */
    private static final List<String> TOOLTIP_MODS =
            List.of(
                    "highlighter",
                    "iceberg",
                    "appleskin",
                    "shulkerboxtooltip",
                    "jei",
                    "roughlyenoughitems",
                    "inventoryprofilesnext",
                    "jade");

    /** The first inventory slot over the hotbar; the stacks of a part lie from here on. */
    private static final int STORAGE = 9;

    private static final int SLOT_PIXELS = 16;

    /** The tabs of the Sequencer's screen in the order of its own index. */
    private static final List<String> TABS = List.of("Sequence", "Edit", "Synthesis");

    private static final int SYNTHESIS_TAB = 2;

    /** Two half stacks of one item with others between: a sort makes one stack of them. */
    private static final Map<Integer, ItemStack> SCATTERED =
            Map.of(
                    STORAGE + 1, new ItemStack(Items.COBBLESTONE, 10),
                    STORAGE + 4, new ItemStack(Items.DIRT, 5),
                    STORAGE + 8, new ItemStack(Items.COBBLESTONE, 12),
                    STORAGE + 15, new ItemStack(Items.SAND, 7));

    private static final List<Integer> DRAG_PATH = List.of(STORAGE, STORAGE + 1, STORAGE + 2);

    /** An item for each machine that one of its slots takes. */
    private static final Map<OtherModsThing, Item> ACCEPTED =
            Map.of(
                    OtherModsThing.INCUBATOR, Items.OAK_LEAVES,
                    OtherModsThing.SEQUENCER, Items.SUGAR,
                    OtherModsThing.EGG_PRINTER, Items.BONE_MEAL,
                    OtherModsThing.PROCESSOR, Items.WATER_BUCKET);

    private final OtherModsRig rig;

    OtherModsInventoryPart(OtherModsRig rig) {
        this.rig = rig;
    }

    /** Plays the parts of both mods, the vanilla chest first. */
    void play() {
        List<String> tweaks = List.of("mousetweaks");
        this.rig.part(tweaks, "chest", () -> inWindow(this::tweaksOnChest));
        for (OtherModsThing thing : OtherModsThing.MACHINES) {
            this.rig.part(tweaks, thing.label(), () -> inWindow(() -> tweaksOn(thing)));
        }
        List<String> profiles = List.of("inventoryprofilesnext");
        this.rig.part(profiles, "chest_sort", () -> inWindow(this::sortChest));
        this.rig.part(
                profiles,
                "chest_buttons",
                () -> inWindow(() -> buttons(OtherModsThing.CHEST, "chest", true)));
        for (OtherModsThing thing : OtherModsThing.MACHINES) {
            this.rig.part(
                    profiles,
                    thing.label() + "_buttons",
                    () -> inWindow(() -> buttons(thing, thing.label(), true)));
            this.rig.part(
                    profiles, thing.label() + "_sort_key", () -> inWindow(() -> sortKey(thing)));
        }
        // The same with the pop-up closed: the page has the buttons but no inventory slot.
        String page = "sequencer_page";
        this.rig.part(
                profiles,
                page + "_buttons",
                () -> inWindow(() -> buttons(OtherModsThing.SEQUENCER, page, false)));
        this.rig.part(
                TOOLTIP_MODS, "tooltips_chest", () -> inWindow(() -> tips(OtherModsThing.CHEST)));
        for (OtherModsThing thing : OtherModsThing.MACHINES) {
            this.rig.part(
                    TOOLTIP_MODS, "tooltips_" + thing.label(), () -> inWindow(() -> tips(thing)));
        }
    }

    /** Runs a check in the window of the pictures, with every moving part of a screen still. */
    private void inWindow(Runnable check) {
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW);
                Restore _ = this.rig.scene.reducedMotion()) {
            check.run();
        }
    }

    // The state before and after a gesture.

    private State state(OtherModsThing thing) {
        this.rig.input.sync();
        return this.rig.onServer(level -> {
            Map<String, Integer> all = new TreeMap<>();
            Map<Integer, String> slots = new TreeMap<>();
            Container container = container(level);
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                OtherModsThing.add(all, stack);
                if (!stack.isEmpty()) {
                    slots.put(slot, describe(stack));
                }
            }
            Map<Integer, String> inventory = new TreeMap<>();
            var player = this.rig.input.player();
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                OtherModsThing.add(all, stack);
                if (!stack.isEmpty()) {
                    inventory.put(slot, describe(stack));
                }
            }
            ItemStack carried = player.containerMenu.getCarried();
            OtherModsThing.add(all, carried);
            List<String> eggs =
                    thing == OtherModsThing.INCUBATOR
                            ? eggs((IncubatorBlockEntity) container)
                            : List.of();
            return new State(all, slots, inventory, describe(carried), eggs);
        });
    }

    private static Container container(ServerLevel level) {
        require(
                level.getBlockEntity(SPOT) instanceof Container,
                "No container at " + SPOT + ": " + level.getBlockState(SPOT));
        return (Container) level.getBlockEntity(SPOT);
    }

    private static String describe(ItemStack stack) {
        return stack.isEmpty() ? "" : stack.getCount() + " " + OtherModsThing.id(stack);
    }

    /** Returns the species, the place on the bed and the progress of each egg. */
    private static List<String> eggs(IncubatorBlockEntity incubator) {
        CompoundTag save = incubator.saveWithFullMetadata(incubator.getLevel().registryAccess());
        int[] progress = save.getIntArray("task_progress").orElse(new int[0]);
        List<String> eggs = new ArrayList<>();
        for (int place = 0; place < IncubatorRules.EGG_PLACES; place++) {
            if (!incubator.getItem(place).isEmpty()) {
                eggs.add(
                        place
                                + ": "
                                + incubator.getItem(place).getCount()
                                + " "
                                + incubator.eggSpecies(place)
                                + " "
                                + incubator.eggSpot(place)
                                + " tick "
                                + (place < progress.length ? progress[place] : -1));
            }
        }
        return List.copyOf(eggs);
    }

    /** Logs what an action moved, and keeps each item that it made or lost as a problem. */
    private void compare(String action, State before, State after) {
        note("{} moved {}", action, before.changesTo(after));
        this.rig.check(
                before.all().equals(after.all()),
                action + " changed the items from " + before.all() + " to " + after.all());
        Map<String, Integer> loose = this.rig.loose();
        this.rig.check(loose.isEmpty(), action + " threw " + loose + " on the ground");
        this.rig.check(
                before.eggs().equals(after.eggs()),
                action + " changed the eggs from " + before.eggs() + " to " + after.eggs());
    }

    private void compareWithSameMachine(String action, State before, State after) {
        compare(action, before, after);
        this.rig.check(
                before.machine().equals(after.machine()),
                action
                        + " changed the machine from "
                        + before.machine()
                        + " to "
                        + after.machine());
    }

    // Mouse Tweaks.

    private void tweaksOnChest() {
        this.rig.place(OtherModsThing.CHEST, SPOT, false);
        this.rig.input.give(junk());
        this.rig.open(OtherModsThing.CHEST, SPOT);
        State start = state(OtherModsThing.CHEST);
        wheel(STORAGE, -1);
        State pushed = state(OtherModsThing.CHEST);
        compare("wheel down on a stack beside a chest", start, pushed);
        // Inventory Profiles Next acts on the wheel too, and the two can cancel each other out.
        boolean isAlone = !OtherModsRig.isLoaded("inventoryprofilesnext");
        this.rig.check(
                !isAlone || !pushed.machine().isEmpty(), "the wheel moved nothing into the chest");
        wheel(STORAGE, 1);
        State pulled = state(OtherModsThing.CHEST);
        compare("wheel up on a stack beside a chest", pushed, pulled);
        this.rig.check(
                !isAlone || pulled.machine().isEmpty(), "the wheel moved nothing out of the chest");
        shiftDrag();
        State dragged = state(OtherModsThing.CHEST);
        compare("shift drag over three stacks beside a chest", pulled, dragged);
        this.rig.check(
                dragged.machine().size() == DRAG_PATH.size(),
                "the shift drag did not move all three stacks: " + dragged.machine());
        this.rig.picture("tweaks_chest");
    }

    private void tweaksOn(OtherModsThing thing) {
        this.rig.place(thing, SPOT, true);
        Map<Integer, ItemStack> stacks = new TreeMap<>(junk());
        Item accepted = ACCEPTED.get(thing);
        stacks.put(STORAGE + 5, new ItemStack(accepted, accepted == Items.WATER_BUCKET ? 1 : 6));
        this.rig.input.give(stacks);
        openInventoryPart(thing);
        try (Restore _ = this.rig.scene.frozenTicks()) {
            gesture(thing, "wheel down on cobblestone", () -> wheel(STORAGE, -1));
            gesture(thing, "wheel up on cobblestone", () -> wheel(STORAGE, 1));
            gesture(thing, "shift drag over three stacks", this::shiftDrag);
            gesture(thing, "right drag of a stack over free slots", this::rightDrag);
            this.rig.picture("tweaks_" + thing.label());

            State before = state(thing);
            wheel(STORAGE + 5, -1);
            State after = state(thing);
            compare("wheel down on an input of the " + thing.label(), before, after);
            this.rig.check(
                    isLegal(before, after),
                    "the wheel put an item in a wrong slot: " + after.machine());
            if (thing == OtherModsThing.INCUBATOR) {
                eggWheel();
            }
        }
    }

    /** A gesture on items that no slot of the machine takes. */
    private void gesture(OtherModsThing thing, String name, Runnable body) {
        State before = state(thing);
        body.run();
        compareWithSameMachine(name + " beside the " + thing.label(), before, state(thing));
    }

    /** An egg may move to the inventory, as any item under the wheel does, but not get lost. */
    private void eggWheel() {
        for (int notches : new int[] {1, -1}) {
            State before = state(OtherModsThing.INCUBATOR);
            this.rig.input.pointAtSlot(0);
            this.rig.context.waitTicks(2);
            this.rig.context.getInput().scroll(notches);
            this.rig.context.waitTicks(ANSWER_TICKS);
            State after = state(OtherModsThing.INCUBATOR);
            String action = "wheel " + notches + " on an egg";
            note(
                    "{} moved {}; eggs before {}, after {}",
                    action,
                    before.changesTo(after),
                    before.eggs(),
                    after.eggs());
            this.rig.check(
                    before.all().equals(after.all()),
                    action + " changed the items from " + before.all() + " to " + after.all());
        }
    }

    /** Returns true when each slot that changed may hold its new item. */
    private boolean isLegal(State before, State after) {
        return this.rig.onServer(level -> {
            Container container = container(level);
            for (int slot : after.machine().keySet()) {
                if (!after.machine().get(slot).equals(before.machine().get(slot))
                        && !container.canPlaceItem(slot, container.getItem(slot))) {
                    return false;
                }
            }
            return true;
        });
    }

    private static Map<Integer, ItemStack> junk() {
        return Map.of(
                STORAGE,
                new ItemStack(Items.COBBLESTONE, 10),
                STORAGE + 1,
                new ItemStack(Items.DIRT, 5),
                STORAGE + 2,
                new ItemStack(Items.SAND, 7));
    }

    /** Turns the wheel over an inventory slot. */
    private void wheel(int inventorySlot, int notches) {
        this.rig.input.pointAtSlot(this.rig.input.inventorySlot(inventorySlot));
        this.rig.context.waitTicks(2);
        this.rig.context.getInput().scroll(notches);
        this.rig.context.waitTicks(ANSWER_TICKS);
    }

    /** Presses the left button with Shift on the first stack and drags it over the next ones. */
    private void shiftDrag() {
        this.rig.input.pointAtSlot(this.rig.input.inventorySlot(DRAG_PATH.getFirst()));
        this.rig.context.waitTicks(2);
        this.rig.context.getInput().holdShift();
        try {
            shiftButton(GLFW.GLFW_PRESS);
            for (int slot : DRAG_PATH.subList(1, DRAG_PATH.size())) {
                this.rig.input.pointAtSlot(this.rig.input.inventorySlot(slot));
                this.rig.context.waitTicks(2);
            }
            shiftButton(GLFW.GLFW_RELEASE);
        } finally {
            this.rig.context.getInput().releaseShift();
        }
        this.rig.context.waitTicks(ANSWER_TICKS);
    }

    /** Sends a mouse edge with Shift: the event that Fabric's input sends has no modifiers. */
    private void shiftButton(int action) {
        this.rig.context.runOnClient(client ->
                ((MouseHandlerAccessor) client.mouseHandler)
                        .invokeOnButton(
                                client.getWindow().handle(),
                                new MouseButtonInfo(GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_MOD_SHIFT),
                                action));
    }

    /** Takes the first stack, drags it with the right button over free slots and puts it back. */
    private void rightDrag() {
        int first = this.rig.input.inventorySlot(DRAG_PATH.getFirst());
        this.rig.input.clickSlot(first, GLFW_MOUSE_BUTTON_LEFT);
        this.rig.input.pointAtSlot(this.rig.input.inventorySlot(STORAGE + 18));
        this.rig.context.waitTicks(2);
        this.rig.context.getInput().holdMouse(GLFW_MOUSE_BUTTON_RIGHT);
        try {
            for (int next = 19; next < 21; next++) {
                this.rig.input.pointAtSlot(this.rig.input.inventorySlot(STORAGE + next));
                this.rig.context.waitTicks(2);
            }
        } finally {
            this.rig.context.getInput().releaseMouse(GLFW_MOUSE_BUTTON_RIGHT);
        }
        this.rig.input.clickSlot(first, GLFW_MOUSE_BUTTON_LEFT);
    }

    // Inventory Profiles Next.

    private void sortChest() {
        this.rig.place(OtherModsThing.CHEST, SPOT, true);
        this.rig.input.give(SCATTERED);
        this.rig.open(OtherModsThing.CHEST, SPOT);
        State before = state(OtherModsThing.CHEST);
        // An empty slot: over an item the same key opens a recipe in JEI.
        this.rig.input.pointAtSlot(0);
        pressSort();
        State after = state(OtherModsThing.CHEST);
        compare("sort key over a chest", before, after);
        this.rig.check(
                after.machine().containsValue("22 minecraft:cobblestone"),
                "the sort made no one stack of the cobblestone: " + after.machine());
        this.rig.picture("sort_chest");
    }

    private void pressSort() {
        this.rig.context.waitTicks(2);
        this.rig.context.getInput().pressKey(GLFW.GLFW_KEY_R);
        this.rig.context.waitTicks(ANSWER_TICKS);
        if (!isContainerOpen()) {
            note("the sort key left the screen for {}", this.rig.screenName());
            this.rig.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            this.rig.context.waitTicks(2);
        }
    }

    private boolean isContainerOpen() {
        return this.rig.context.computeOnClient(
                client -> client.gui.screen() instanceof AbstractContainerScreen<?>);
    }

    /** Presses the sort key over a free inventory slot and over each kind of machine slot. */
    private void sortKey(OtherModsThing thing) {
        stage(thing);
        try (Restore _ = this.rig.scene.frozenTicks()) {
            State before = state(thing);
            this.rig.input.pointAtSlot(this.rig.input.inventorySlot(STORAGE + 20));
            pressSort();
            State sorted = state(thing);
            compareWithSameMachine(
                    "sort key over the inventory of the " + thing.label(), before, sorted);
            Panel panel = this.rig.panel();
            // The top frame: on the screen, but on no slot.
            this.rig.input.pointAtGui(panel.left() + panel.width() / 2, panel.top() + 4);
            pressSort();
            State held = state(thing);
            String action = "sort key over the frame of the " + thing.label();
            compareWithSameMachine(action, sorted, held);
            this.rig.picture("sort_" + thing.label());
            followCarried(action, thing, sorted, held);
        }
    }

    private void stage(OtherModsThing thing) {
        stage(thing, true);
    }

    private void stage(OtherModsThing thing, boolean hasInventory) {
        this.rig.closeScreens();
        this.rig.place(thing, SPOT, true);
        this.rig.input.give(SCATTERED);
        if (hasInventory) {
            openInventoryPart(thing);
        } else {
            this.rig.open(thing, SPOT);
        }
    }

    /** Closes the screen when an action left a stack at the mouse, and logs where that stack is. */
    private void followCarried(String action, OtherModsThing thing, State before, State held) {
        if (held.carried().isEmpty()) {
            return;
        }
        this.rig.closeScreens();
        State closed = state(thing);
        Map<String, Integer> loose = this.rig.loose();
        note("the close after {} moved {}", action, held.changesTo(closed));
        String place = "nowhere";
        if (!loose.isEmpty()) {
            place = "on the floor";
        } else if (!held.machine().equals(before.machine())
                && closed.machine().equals(before.machine())) {
            place = "back in the machine";
        } else if (!closed.inventory().equals(held.inventory())) {
            place = "in the inventory";
        }
        this.rig.finding(
                action + " leaves " + held.carried() + " at the mouse; after the close: " + place);
        Map<String, Integer> all = new TreeMap<>(closed.all());
        loose.forEach((item, count) -> all.merge(item, count, Integer::sum));
        this.rig.check(
                before.all().equals(all),
                "the close after " + action + " changed " + before.all() + " to " + all);
        // The next button must not find this drop.
        this.rig.runOnServer(
                level -> level.getEntities(EntityTypes.ITEM, _ -> true).forEach(Entity::discard));
    }

    /** Opens the screen, and for the Sequencer the pop-up that has the inventory. */
    private void openInventoryPart(OtherModsThing thing) {
        this.rig.open(thing, SPOT);
        if (thing == OtherModsThing.SEQUENCER) {
            // The screen opens on the Sequence tab, and the sugar is on the Synthesis tab.
            var player = new SequencerPlayer(this.rig.input);
            player.click(freeTabPoint());
            this.rig.context.waitFor(client ->
                    SequencerPlayer.screen(client).getMenu().sugarInputDisplaySlot.isActive());
            player.openPopup(menu -> menu.sugarInputDisplaySlot);
            this.rig.context.waitTicks(ANSWER_TICKS);
        }
    }

    /** Returns a place on the Synthesis tab that no button of the other mod covers. */
    private GuiPoint freeTabPoint() {
        Panel tab = synthesisTab();
        List<Panel> buttons =
                OtherModsRig.isLoaded("inventoryprofilesnext") ? buttonPlaces() : List.of();
        int y = tab.top() + tab.height() / 2;
        for (int x = tab.left() + 1; x < tab.left() + tab.width() - 1; x++) {
            Panel around = new Panel(x - 1, y - 1, 3, 3);
            if (buttons.stream().noneMatch(around::meets)) {
                return new GuiPoint(x, y);
            }
        }
        throw new IllegalStateException("Buttons cover the whole Synthesis tab: " + buttons);
    }

    /** Returns the click box of the Synthesis tab. */
    private Panel synthesisTab() {
        return this.rig.context.computeOnClient(client -> {
            var tabs =
                    (AbstractWidget[])
                            OtherModsApi.read(SequencerPlayer.screen(client), "tabButtons");
            AbstractWidget tab = tabs[SYNTHESIS_TAB];
            return new Panel(tab.getX(), tab.getY(), tab.getWidth(), tab.getHeight());
        });
    }

    /**
     * Clicks each button of the mod, each time on a new machine with the same items.
     *
     * @param label the name in the log and in the picture names
     * @param hasInventory false for the Sequencer's page without its pop-up
     */
    private void buttons(OtherModsThing thing, String label, boolean hasInventory) {
        stage(thing, hasInventory);
        List<Panel> buttons = buttonPlaces();
        note("{} buttons of IPN on the {}: {}", buttons.size(), label, buttons);
        this.rig.check(
                thing != OtherModsThing.CHEST || !buttons.isEmpty(),
                "the control has no button: a chest");
        checkPlaces(thing, buttons);
        this.rig.picture("buttons_" + label);
        for (int i = 0; i < buttons.size(); i++) {
            stage(thing, hasInventory);
            List<Panel> places = buttonPlaces();
            if (i >= places.size()) {
                this.rig.check(false, "button " + i + " is not there on a new screen");
                break;
            }
            Panel place = places.get(i);
            try (Restore _ = this.rig.scene.frozenTicks()) {
                State before = state(thing);
                String action =
                        "button "
                                + i
                                + " at "
                                + place.left()
                                + ","
                                + place.top()
                                + " on the "
                                + label;
                if (hasInventory) {
                    this.rig.click(place.middle());
                } else {
                    clickOnPage(action, place);
                }
                if (!isContainerOpen()) {
                    note("{} opened {}", action, this.rig.screenName());
                }
                State after = state(thing);
                compare(action, before, after);
                this.rig.picture("button_" + label + "_" + i);
                followCarried(action, thing, before, after);
            }
        }
    }

    /** Clicks a button, on the Synthesis tab when it lies there, and logs what the tab does. */
    private void clickOnPage(String action, Panel button) {
        Panel tab = synthesisTab();
        boolean isOnTab = button.meets(tab);
        GuiPoint point = isOnTab ? button.shared(tab).middle() : button.middle();
        String before = openTab();
        this.rig.click(point);
        String after = openTab();
        note(
                "{}: a click at {},{}, {} the Synthesis tab {}, left the tab {} for {}",
                action,
                point.x(),
                point.y(),
                isOnTab ? "on" : "beside",
                tab,
                before,
                after);
        if (isOnTab && !after.equals(TABS.get(SYNTHESIS_TAB))) {
            this.rig.finding(action + " takes the click on the Synthesis tab under it");
        }
    }

    /** Returns the tab that the Sequencer shows, or the screen that took its place. */
    private String openTab() {
        return this.rig.context.computeOnClient(client ->
                client.gui.screen() instanceof SequencerScreen screen
                        ? TABS.get((int) OtherModsApi.read(screen, "currentTab"))
                        : String.valueOf(client.gui.screen()));
    }

    private List<Panel> buttonPlaces() {
        return this.rig.context.computeOnClient(client -> {
            Object screens = OtherModsApi.readStatic(IPN_SCREENS, "INSTANCE");
            List<Panel> places = new ArrayList<>();
            for (Object bounds : (Set<?>) OtherModsApi.call(screens, "getWidgetPoints")) {
                places.add(
                        new Panel(
                                (int) OtherModsApi.call(bounds, "getX"),
                                (int) OtherModsApi.call(bounds, "getY"),
                                (int) OtherModsApi.call(bounds, "getWidth"),
                                (int) OtherModsApi.call(bounds, "getHeight")));
            }
            return places;
        });
    }

    /** Requires that no button lies on an active slot of the screen. */
    private void checkPlaces(OtherModsThing thing, List<Panel> buttons) {
        List<String> covered =
                this.rig.context.computeOnClient(client -> {
                    var screen = (AbstractContainerScreen<?>) client.gui.screen();
                    GuiPoint corner = PlayerInput.corner(screen);
                    List<String> found = new ArrayList<>();
                    for (Slot slot : screen.getMenu().slots) {
                        Panel place =
                                new Panel(
                                        corner.x() + slot.x,
                                        corner.y() + slot.y,
                                        SLOT_PIXELS,
                                        SLOT_PIXELS);
                        if (slot.isActive() && buttons.stream().anyMatch(place::meets)) {
                            found.add("slot " + slot.index);
                        }
                    }
                    return found;
                });
        this.rig.check(covered.isEmpty(), "buttons lie on the " + thing.label() + "'s " + covered);
    }

    // The tooltips.

    /**
     * Points at each filled slot and requires that the game draws the text that the screen itself
     * gives for it: Nublar's own text for an upgrade slot, or the lines of the item.
     */
    private void tips(OtherModsThing thing) {
        stage(thing);
        requireTips(thing, "inventory");
        if (thing == OtherModsThing.SEQUENCER) {
            new SequencerPlayer(this.rig.input).closePopup();
            this.rig.context.waitTicks(ANSWER_TICKS);
            requireTips(thing, "page");
        }
    }

    private void requireTips(OtherModsThing thing, String where) {
        List<Integer> filled =
                this.rig.context.computeOnClient(client ->
                        client.player.containerMenu.slots.stream()
                                .filter(slot -> slot.isActive() && slot.hasItem())
                                .map(slot -> slot.index)
                                .toList());
        this.rig.check(!filled.isEmpty(), "no filled slot shows on the " + thing.label());
        boolean isPictured = false;
        for (int slot : filled) {
            this.rig.input.pointAtSlot(slot);
            this.rig.context.waitTicks(3);
            Tip tip = this.rig.context.computeOnClient(client -> tip(client, slot));
            List<String> lost = tip.lost();
            if (!lost.isEmpty()) {
                this.rig.check(
                        false,
                        "the text of slot "
                                + slot
                                + " on the "
                                + thing.label()
                                + " lacks "
                                + lost
                                + "; drawn is "
                                + tip.drawn());
            }
            if (!isPictured || !lost.isEmpty()) {
                isPictured = true;
                this.rig.picture("tip_" + thing.label() + "_" + where + "_" + slot);
            }
        }
        note("{} texts read on the {} {}", filled.size(), thing.label(), where);
    }

    private static Tip tip(Minecraft client, int index) {
        var screen = (AbstractContainerScreen<?>) client.gui.screen();
        GuiPoint mouse = PlayerInput.slotCentre(client, index);
        List<String> plain = lines(client, screen, 2, 2);
        List<String> drawn = new ArrayList<>(lines(client, screen, mouse.x(), mouse.y()));
        plain.forEach(drawn::remove);
        Object own =
                screen instanceof MachineScreen<?>
                        ? OtherModsApi.call(screen, "contentTooltip", mouse.x(), mouse.y())
                        : null;
        List<Component> expected = new ArrayList<>();
        if (own instanceof Component text) {
            expected.add(text);
        } else {
            ItemStack stack = screen.getMenu().getSlot(index).getItem();
            for (Object line :
                    (List<?>) OtherModsApi.call(screen, "getTooltipFromContainerItem", stack)) {
                expected.add((Component) line);
            }
        }
        return new Tip(expected.stream().map(Component::getString).toList(), drawn);
    }

    private static List<String> lines(
            Minecraft client, AbstractContainerScreen<?> screen, int mouseX, int mouseY) {
        return GuiProbe.text(GuiProbe.screen(client, screen, mouseX, mouseY)).stream()
                .map(GuiProbe.DrawnText::value)
                .toList();
    }

    /** The lines that a screen gives for a slot, and the lines that the game drew for it. */
    private record Tip(List<String> expected, List<String> drawn) {
        /** Returns the lines that the game did not draw, also not in two rows. */
        List<String> lost() {
            String all = String.join("", this.drawn).replaceAll("\\s", "");
            return this.expected.stream()
                    .filter(line -> !all.contains(line.replaceAll("\\s", "")))
                    .toList();
        }
    }

    /**
     * The items on both sides of an open screen.
     *
     * @param all every item by its id
     * @param machine the filled slots of the block
     * @param inventory the filled slots of the player
     * @param carried the stack at the mouse
     * @param eggs the eggs on the bed of an Incubator
     */
    private record State(
            Map<String, Integer> all,
            Map<Integer, String> machine,
            Map<Integer, String> inventory,
            String carried,
            List<String> eggs) {
        /** Returns each slot with another stack than before. */
        String changesTo(State after) {
            List<String> changes = new ArrayList<>();
            addChanges("block slot ", this.machine, after.machine, changes::add);
            addChanges("inventory slot ", this.inventory, after.inventory, changes::add);
            if (!this.carried.equals(after.carried)) {
                changes.add("mouse \"" + this.carried + "\" to \"" + after.carried + "\"");
            }
            return changes.isEmpty() ? "nothing" : String.join(", ", changes);
        }

        private static void addChanges(
                String name,
                Map<Integer, String> before,
                Map<Integer, String> after,
                Consumer<String> changes) {
            Set<Integer> slots = new TreeSet<>(before.keySet());
            slots.addAll(after.keySet());
            for (int slot : slots) {
                String first = before.getOrDefault(slot, "");
                String second = after.getOrDefault(slot, "");
                if (!first.equals(second)) {
                    changes.accept(name + slot + " \"" + first + "\" to \"" + second + "\"");
                }
            }
        }
    }
}
