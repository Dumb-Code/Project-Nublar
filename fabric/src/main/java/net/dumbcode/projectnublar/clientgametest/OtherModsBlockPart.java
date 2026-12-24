package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.ANSWER_TICKS;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SPOT;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.OtherModsRig.Panel;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Veinminer on ores and on Nublar's blocks, and the terminal of Tom's Storage. GameTest thread. */
final class OtherModsBlockPart {
    private static final List<String> VEINS = List.of("veinminer");
    private static final List<String> STORAGE = List.of("toms_storage");

    /** An L of five blocks, one or two high, with its first block nearest to the player. */
    private static final List<BlockPos> VEIN =
            List.of(
                    SPOT,
                    SPOT.south(),
                    SPOT.south().above(),
                    SPOT.south().east(),
                    SPOT.south().east().above());

    private static final double MINE_BLOCKS = 2.5;

    /** Longer than the pause of 20 ticks between two veins. */
    private static final int VEIN_TICKS = 60;

    private static final int CABLES = 5;
    private static final int LIST_TICKS = 200;
    private static final int MAX_TAKES = 12;
    private static final int INVENTORY_FROM = 9;
    private static final String TERMINAL = "toms_storage:storage_terminal";
    private static final int HALF_SLOT = 8;

    private final OtherModsRig rig;

    OtherModsBlockPart(OtherModsRig rig) {
        this.rig = rig;
    }

    void play() {
        this.rig.part(VEINS, "coal", () -> vein(Blocks.COAL_ORE, true));
        this.rig.part(VEINS, "fossil_ore", () -> vein(ore("stone_velociraptor_fossil"), false));
        this.rig.part(VEINS, "amber_ore", () -> vein(ore("stone_amber_ore"), false));
        for (OtherModsThing thing :
                List.of(
                        OtherModsThing.INCUBATOR,
                        OtherModsThing.EGG_PRINTER,
                        OtherModsThing.FENCE_POST)) {
            this.rig.part(VEINS, thing.label(), () -> oneOfTwo(thing));
        }
        this.rig.part(VEINS, "cable", this::cable);
        for (OtherModsThing thing :
                List.of(
                        OtherModsThing.CHEST,
                        OtherModsThing.INCUBATOR,
                        OtherModsThing.SEQUENCER,
                        OtherModsThing.EGG_PRINTER,
                        OtherModsThing.PROCESSOR,
                        OtherModsThing.FEEDER)) {
            this.rig.part(STORAGE, thing.label(), () -> terminal(thing));
        }
    }

    // Veinminer.

    private static Block ore(String name) {
        Block block = BuiltInRegistries.BLOCK.getValue(Constants.modLoc(name));
        if (block == Blocks.AIR) {
            throw new IllegalStateException("No block " + name);
        }
        return block;
    }

    private void vein(Block ore, boolean isControl) {
        this.rig.runOnServer(level ->
                VEIN.forEach(pos -> level.setBlockAndUpdate(pos, ore.defaultBlockState())));
        takePickaxe();
        this.rig.context.waitFor(client -> client.level.getBlockState(SPOT).is(ore));
        this.rig.mine(SPOT, MINE_BLOCKS);
        this.rig.context.waitTicks(VEIN_TICKS);
        long left = count(VEIN, ore);
        note(
                "veinminer: one of {} {} broken by hand, {} left, dropped {}",
                VEIN.size(),
                BuiltInRegistries.BLOCK.getKey(ore),
                left,
                OtherModsRig.sum(this.rig.loose(), this.rig.held()));
        if (isControl) {
            this.rig.check(left == 0, "the vein of vanilla coal did not go as one: " + left);
        } else {
            note(
                    "veinminer: a vein of {} {}",
                    BuiltInRegistries.BLOCK.getKey(ore),
                    left == 0 ? "goes as one" : "does not go as one");
        }
    }

    private long count(List<BlockPos> places, Block block) {
        return this.rig.onServer(
                level -> places.stream().filter(pos -> level.getBlockState(pos).is(block)).count());
    }

    private void takePickaxe() {
        this.rig.input.give(Map.of(0, new ItemStack(Items.NETHERITE_PICKAXE)));
        this.rig.input.select(0);
    }

    /** Breaks one of two blocks that touch, and requires the other one whole. */
    private void oneOfTwo(OtherModsThing thing) {
        this.rig.place(thing, SPOT, false);
        List<BlockPos> first = this.rig.onServer(level -> thing.cells(level, SPOT));
        int cells = first.size();
        int west = first.stream().mapToInt(BlockPos::getX).min().orElseThrow();
        int east = first.stream().mapToInt(BlockPos::getX).max().orElseThrow();
        BlockPos second = SPOT.east(east - west + 1);
        this.rig.place(thing, second, false);
        takePickaxe();
        this.rig.mine(SPOT, MINE_BLOCKS);
        this.rig.context.waitTicks(VEIN_TICKS);
        int left = this.rig.onServer(level -> thing.cells(level, SPOT).size());
        note(
                "veinminer: one of two {} broken, {} of {} cells left, dropped {}",
                thing.label(),
                left,
                2 * cells,
                OtherModsRig.sum(this.rig.loose(), this.rig.held()));
        this.rig.check(
                left == cells,
                "the break of one " + thing.label() + " left " + left + " cells, not " + cells);
    }

    private void cable() {
        List<BlockPos> line = new ArrayList<>();
        for (int i = 0; i < CABLES; i++) {
            line.add(SPOT.east(i));
        }
        Block cable = BlockInit.POWER_CONDUIT.get();
        this.rig.scene.scene.line(SPOT, CABLES);
        takePickaxe();
        BlockPos middle = line.get(CABLES / 2);
        this.rig.context.waitFor(client -> client.level.getBlockState(middle).is(cable));
        this.rig.mine(middle, MINE_BLOCKS);
        this.rig.context.waitTicks(VEIN_TICKS);
        long left = count(line, cable);
        note("veinminer: one of {} cables broken, {} left", CABLES, left);
        this.rig.check(left == CABLES - 1, "the break of one cable left " + left);
    }

    // Tom's Storage.

    /**
     * Puts a terminal on the front of the block, reads its list and takes every entry out with the
     * mouse.
     */
    private void terminal(OtherModsThing thing) {
        this.rig.place(thing, SPOT, true);
        if (thing == OtherModsThing.SEQUENCER || thing == OtherModsThing.PROCESSOR) {
            // Their tanks take a bucket in the first ticks.
            this.rig.context.waitTicks(VEIN_TICKS);
        }
        Map<Integer, String> before = slots();
        Map<Integer, String> given = given();
        BlockPos terminal = SPOT.north();
        this.rig.input.command(
                "setblock "
                        + terminal.getX()
                        + " "
                        + terminal.getY()
                        + " "
                        + terminal.getZ()
                        + " "
                        + TERMINAL
                        + "[facing=south]");
        this.rig.context.waitFor(client -> !client.level.getBlockState(terminal).isAir());
        this.rig.context.waitTicks(ANSWER_TICKS);
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            this.rig.aim(terminal, MINE_BLOCKS);
            this.rig.use();
            this.rig.context.waitFor(
                    client -> OtherModsRig.isScreen(client, "StorageTerminalScreen"), LIST_TICKS);
            if (!given.isEmpty()) {
                // The terminal sends no list at all when it has no item to show.
                this.rig.context.waitFor(
                        client ->
                                (boolean)
                                        OtherModsApi.read(
                                                client.player.containerMenu, "itemsLoaded"),
                        LIST_TICKS);
            }
            this.rig.context.waitTicks(2 * ANSWER_TICKS);
            Map<String, Integer> listed = listed();
            note(
                    "toms_storage beside the {}: slots {}, the slot rules give {}, the list has {}",
                    thing.label(),
                    before,
                    given,
                    listed);
            this.rig.picture("toms_" + thing.label());
            requireList(thing, given, listed);
            takeAll();
            this.rig.closeScreens();
        }
        requireRules(thing, before, given, listedItems(before));
    }

    private void requireList(
            OtherModsThing thing, Map<Integer, String> given, Map<String, Integer> listed) {
        Map<String, Integer> allowed = listedItems(given);
        this.rig.check(thing.isNublar() || !listed.isEmpty(), "the control lists nothing: a chest");
        listed.forEach((id, count) ->
                this.rig.check(
                        allowed.getOrDefault(id, 0) >= count,
                        "the list beside the "
                                + thing.label()
                                + " shows "
                                + count
                                + " "
                                + id
                                + " and the slot rules give "
                                + allowed.getOrDefault(id, 0)));
    }

    /** Requires that each slot that the rules keep has its stack, and that no item is gone. */
    private void requireRules(
            OtherModsThing thing,
            Map<Integer, String> before,
            Map<Integer, String> given,
            Map<String, Integer> all) {
        Map<Integer, String> after = slots();
        Map<String, Integer> taken = OtherModsRig.sum(this.rig.held(), this.rig.loose());
        note("toms_storage took {} out of the {}; slots now {}", taken, thing.label(), after);
        before.forEach((slot, stack) -> {
            if (!given.containsKey(slot)) {
                this.rig.check(
                        stack.equals(after.get(slot)),
                        "slot "
                                + slot
                                + " of the "
                                + thing.label()
                                + " had "
                                + stack
                                + " and has "
                                + after.get(slot));
            }
        });
        this.rig.check(
                given.keySet().stream().noneMatch(after::containsKey),
                "the terminal left a stack that the slot rules give: " + after);
        this.rig.check(
                all.equals(OtherModsRig.sum(listedItems(after), taken)),
                "the items were " + all + " and are " + after + " and " + taken);
    }

    /** Reads the filled slots of the block as {@code count id}. */
    private Map<Integer, String> slots() {
        return this.rig.onServer(level -> {
            Map<Integer, String> found = new TreeMap<>();
            Container container = (Container) level.getBlockEntity(SPOT);
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (!stack.isEmpty()) {
                    found.put(slot, stack.getCount() + " " + OtherModsThing.id(stack));
                }
            }
            return found;
        });
    }

    /** Returns the filled slots that the block itself lets a pipe at its north face empty. */
    private Map<Integer, String> given() {
        Map<Integer, String> found = slots();
        List<Integer> kept =
                this.rig.onServer(level -> {
                    List<Integer> closed = new ArrayList<>();
                    if (level.getBlockEntity(SPOT) instanceof WorldlyContainer sided) {
                        for (int slot : found.keySet()) {
                            ItemStack stack = sided.getItem(slot);
                            if (!sided.canTakeItemThroughFace(slot, stack, Direction.NORTH)) {
                                closed.add(slot);
                            }
                        }
                    }
                    return closed;
                });
        kept.forEach(found::remove);
        return found;
    }

    private static Map<String, Integer> listedItems(Map<Integer, String> slots) {
        Map<String, Integer> found = new TreeMap<>();
        for (String stack : slots.values()) {
            String[] parts = stack.split(" ");
            found.merge(parts[1], Integer.parseInt(parts[0]), Integer::sum);
        }
        return found;
    }

    /** Returns the entries of the terminal's grid. */
    private Map<String, Integer> listed() {
        return this.rig.context.computeOnClient(client -> {
            Map<String, Integer> found = new TreeMap<>();
            Object menu = client.player.containerMenu;
            for (Object entry : (List<?>) OtherModsApi.read(menu, "itemListClientSorted")) {
                ItemStack stack = (ItemStack) OtherModsApi.call(entry, "getStack");
                long count = (long) OtherModsApi.call(entry, "getQuantity");
                found.merge(OtherModsThing.id(stack), Math.toIntExact(count), Integer::sum);
            }
            return found;
        });
    }

    /** Clicks the entries one after the other and puts what comes in the inventory. */
    private void takeAll() {
        int entry = 0;
        for (int take = 0; take < MAX_TAKES && entry < entries(); take++) {
            Panel panel = this.rig.panel();
            int index = entry;
            GuiPoint slot =
                    this.rig.context.computeOnClient(client -> {
                        var grid =
                                (List<?>)
                                        OtherModsApi.read(
                                                client.player.containerMenu, "storageSlotList");
                        Object place = grid.get(index);
                        return new GuiPoint(
                                panel.left()
                                        + (int) OtherModsApi.read(place, "xDisplayPosition")
                                        + HALF_SLOT,
                                panel.top()
                                        + (int) OtherModsApi.read(place, "yDisplayPosition")
                                        + HALF_SLOT);
                    });
            this.rig.click(slot);
            boolean isTaken =
                    this.rig.onServer(
                            level -> !this.rig.input.player().containerMenu.getCarried().isEmpty());
            if (isTaken) {
                this.rig.input.clickSlot(
                        this.rig.input.inventorySlot(INVENTORY_FROM + take),
                        GLFW_MOUSE_BUTTON_LEFT);
                this.rig.context.waitTicks(ANSWER_TICKS);
            } else {
                note("toms_storage: a click on entry {} took nothing", index);
                entry++;
            }
        }
    }

    private int entries() {
        return this.rig.context.computeOnClient(client ->
                ((List<?>) OtherModsApi.read(client.player.containerMenu, "itemListClientSorted"))
                        .size());
    }
}
