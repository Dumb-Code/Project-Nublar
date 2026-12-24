package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.FREE;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SECOND_FREE;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SPOT;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * Carry On: a sneaking right click with an empty hand lifts a block, and a right click on a free
 * floor puts it down. Each block and each of its two kinds of cells is a part of its own. GameTest
 * thread only.
 */
final class OtherModsCarryPart {
    private static final List<String> MOD = List.of("carryon");
    private static final String DATA = "tschipp.carryon.common.carry.CarryOnDataManager";

    /** Carry On lifts a block whose middle is less than 2.5 blocks from the player's feet. */
    private static final double PICK_UP_BLOCKS = 1.6;

    private static final double PUT_DOWN_BLOCKS = 2.5;
    private static final int POSE_TICKS = 5;

    /** The parts of a lost machine fall in later ticks. */
    private static final int SETTLE_TICKS = 30;

    private static final int RELOAD_TICKS = 2400;
    private static final String PACK = "nublar_relocation";
    private static final TagKey<Block> NO_RELOCATION =
            TagKey.create(
                    Registries.BLOCK,
                    Identifier.fromNamespaceAndPath("c", "relocation_not_supported"));

    private final OtherModsRig rig;

    /** What the running part took out of the player's inventory to empty the hands. */
    private Map<String, Integer> putAside = Map.of();

    OtherModsCarryPart(OtherModsRig rig) {
        this.rig = rig;
    }

    /** Lifts each block as it is, then once more with every Nublar block in the tag. */
    void play() {
        for (OtherModsThing thing : OtherModsThing.values()) {
            for (Target target : Target.values()) {
                if (target == Target.FIRST_CELL || hasMoreCells(thing)) {
                    this.rig.part(
                            MOD, thing.label() + "_" + target.label, () -> carry(thing, target));
                }
            }
        }
        this.rig.part(MOD, "tag_on", () -> setTag(true));
        for (OtherModsThing thing : OtherModsThing.values()) {
            for (Target target : Target.values()) {
                if (thing.isNublar() && (target == Target.FIRST_CELL || hasMoreCells(thing))) {
                    this.rig.part(
                            MOD,
                            "tag_" + thing.label() + "_" + target.label,
                            () -> refused(thing, target));
                }
            }
        }
        this.rig.part(MOD, "tag_off", () -> setTag(false));
    }

    private static boolean hasMoreCells(OtherModsThing thing) {
        return OtherModsThing.MACHINES.contains(thing)
                || thing == OtherModsThing.LARGE_GENERATOR
                || thing == OtherModsThing.FENCE_POST;
    }

    // As it is.

    private void carry(OtherModsThing thing, Target target) {
        this.putAside = Map.of();
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            this.rig.place(thing, SPOT, true);
            this.rig.context.waitTicks(SETTLE_TICKS);
            int cells = cells(thing, SPOT);
            Map<String, Integer> before = everywhere(thing, cells);
            String name = thing.label() + "_" + target.label;
            note("carry {} before: {} cells, items {}", name, cells, before);

            pickUp(thing, target, SPOT);
            report(thing, name + " after the click", before, cells);
            this.rig.picture("carry_" + name + "_lifted");
            if (!isCarrying()) {
                note("carry {}: the click lifted nothing", name);
                this.rig.check(thing.isNublar(), "the control was not lifted: " + thing.label());
                requireNoLoss(thing, name, before, cells);
                this.rig.check(
                        cells(thing, SPOT) == cells, name + ": the block is no longer whole");
                return;
            }
            putDown(FREE);
            report(thing, name + " after the first put-down", before, cells);
            this.rig.picture("carry_" + name + "_first");
            liftAgain(thing, FREE, name);
            if (isCarrying()) {
                putDown(SECOND_FREE);
            } else {
                // The click could place an item that the player picked up from the floor.
                note("carry {}: no second click, the player carries nothing", name);
            }
            report(thing, name + " at the end", before, cells);
            this.rig.picture("carry_" + name + "_second");
            requireNoLoss(thing, name, before, cells);
            this.rig.check(
                    cells(thing, SECOND_FREE) == cells || cells(thing, FREE) == cells,
                    name + ": no whole block stands after two put-downs");
        }
    }

    /** Lifts the block at its new place, so that the second put-down has something to do. */
    private void liftAgain(OtherModsThing thing, BlockPos place, String name) {
        if (isCarrying()) {
            note("carry {}: the player still carries it after the first put-down", name);
            return;
        }
        if (cells(thing, place) == 0) {
            note("carry {}: nothing stands at the first place and the hands are empty", name);
            return;
        }
        pickUp(thing, Target.FIRST_CELL, place);
        note("carry {}: lifted again {}", name, carried());
    }

    /** Right-clicks a cell with an empty hand while the player sneaks. */
    private void pickUp(OtherModsThing thing, Target target, BlockPos place) {
        this.putAside = OtherModsRig.sum(this.putAside, this.rig.held());
        this.rig.input.give(Map.of());
        this.rig.context.getInput().holdKey(options -> options.keyShift);
        try {
            this.rig.context.waitTicks(POSE_TICKS);
            BlockPos cell = cell(thing, target, place);
            note("carry: click on {} at {}", blockAt(cell), cell.toShortString());
            this.rig.aim(cell, PICK_UP_BLOCKS);
            this.rig.use();
            this.rig.context.waitTicks(POSE_TICKS);
        } finally {
            this.rig.context.getInput().releaseKey(options -> options.keyShift);
        }
        String screen = this.rig.screenName();
        if (!screen.isEmpty()) {
            note("the click on the {} opened {}", thing.label(), screen);
            this.rig.closeScreens();
        }
        this.rig.context.waitTicks(SETTLE_TICKS);
    }

    /** Returns the block's first cell, or the first other cell that the crosshair can meet. */
    private BlockPos cell(OtherModsThing thing, Target target, BlockPos place) {
        List<BlockPos> cells =
                this.rig.context.computeOnClient(client -> thing.cells(client.level, place));
        BlockPos first = cells.contains(place) ? place : cells.getFirst();
        if (target == Target.FIRST_CELL) {
            return first;
        }
        for (BlockPos cell : cells) {
            if (!cell.equals(first) && this.rig.canAim(cell, PICK_UP_BLOCKS)) {
                return cell;
            }
        }
        throw new IllegalStateException("No other cell of the " + thing.label() + " shows");
    }

    private String blockAt(BlockPos cell) {
        return this.rig.onServer(level ->
                BuiltInRegistries.BLOCK.getKey(level.getBlockState(cell).getBlock()).toString());
    }

    /** Right-clicks a free floor while the player carries a block. */
    private void putDown(BlockPos place) {
        BlockPos floor = place.below();
        Vec3 feet = Vec3.atBottomCenterOf(place).add(0, 0, -PUT_DOWN_BLOCKS);
        this.rig.input.useOn(feet, floor, Direction.UP);
        this.rig.context.waitTicks(SETTLE_TICKS);
        this.rig.closeScreens();
    }

    // The state.

    private int cells(OtherModsThing thing, BlockPos near) {
        return this.rig.onServer(level -> thing.cells(level, near).size());
    }

    private Map<String, Integer> standing(OtherModsThing thing, int cellsOfOne) {
        List<Map<String, Integer>> found = new ArrayList<>();
        for (BlockPos place : List.of(SPOT, FREE, SECOND_FREE)) {
            found.add(this.rig.onServer(level -> thing.items(level, place, cellsOfOne)));
        }
        return OtherModsRig.sum(found.get(0), found.get(1), found.get(2));
    }

    private Map<String, Integer> everywhere(OtherModsThing thing, int cellsOfOne) {
        return OtherModsRig.sum(standing(thing, cellsOfOne), this.rig.loose(), inventory());
    }

    /** Counts what the player has, with the items that the part put aside. */
    private Map<String, Integer> inventory() {
        return OtherModsRig.sum(this.rig.held(), this.putAside);
    }

    private void report(
            OtherModsThing thing, String moment, Map<String, Integer> before, int cells) {
        note(
                "carry {}: carries {}; cells at the old place {}, first place {}, second place {}"
                        + " (whole {}); in blocks {}, on the ground {}, in the inventory {},"
                        + " not in the world {}",
                moment,
                carried(),
                cells(thing, SPOT),
                cells(thing, FREE),
                cells(thing, SECOND_FREE),
                cells,
                standing(thing, cells),
                this.rig.loose(),
                inventory(),
                OtherModsRig.missing(before, everywhere(thing, cells)));
    }

    /**
     * An item is lost unless the player still carries the master cell, which holds the contents and
     * the parts. Another cell holds nothing.
     */
    private void requireNoLoss(
            OtherModsThing thing, String name, Map<String, Integer> before, int cells) {
        Map<String, Integer> after = everywhere(thing, cells);
        Map<String, Integer> lost = OtherModsRig.missing(before, after);
        Map<String, Integer> made = OtherModsRig.missing(after, before);
        if (isCarrying()) {
            note("carry {}: still carried at the end {}", name, carried());
            this.rig.check(false, name + ": two clicks on a free floor did not put it down");
        }
        if (carriesMaster(thing)) {
            note("carry {}: with the carried master, not lost {}", name, lost);
        } else {
            note("carry {}: LOST {}, made {}{}", name, lost, made, pieces(thing, cells));
            this.rig.check(lost.isEmpty(), name + ": lost " + lost);
        }
        this.rig.check(made.isEmpty(), name + ": items came from nothing " + made);
    }

    /** Names the places where a part of the block stands: its break can still drop an item. */
    private String pieces(OtherModsThing thing, int cellsOfOne) {
        StringBuilder text = new StringBuilder();
        for (BlockPos place : List.of(SPOT, FREE, SECOND_FREE)) {
            int cells = cells(thing, place);
            if (cells > 0 && cells < cellsOfOne) {
                text.append("; a piece stands near ")
                        .append(place.toShortString())
                        .append(": ")
                        .append(cells)
                        .append(" of ")
                        .append(cellsOfOne)
                        .append(" cells");
            }
        }
        return text.toString();
    }

    /** Returns true when the carried cell is the one that holds the contents and the parts. */
    private boolean carriesMaster(OtherModsThing thing) {
        return this.rig.onServer(level -> {
            Object data = data();
            if (!(boolean) OtherModsApi.call(data, "isCarrying")) {
                return false;
            }
            if (thing == OtherModsThing.FENCE_POST) {
                var state = (BlockState) OtherModsApi.call(data, "getBlock");
                return state.getBlock() instanceof ElectricFencePostBlock post
                        && state.getValue(post.indexProperty) == 0;
            }
            var saved = (CompoundTag) OtherModsApi.call(data, "getNbt");
            // The block entity types of the other cells end so, also those of the Large Generator.
            return !saved.getCompoundOrEmpty("tile").getStringOr("id", "_part").endsWith("_part");
        });
    }

    private Object data() {
        return OtherModsApi.callStatic(DATA, "getCarryData", this.rig.input.player());
    }

    private boolean isCarrying() {
        return this.rig.onServer(level -> (boolean) OtherModsApi.call(data(), "isCarrying"));
    }

    /** Returns the block that the player carries and whether its contents came along. */
    private String carried() {
        return this.rig.onServer(level -> {
            Object data = data();
            if (!(boolean) OtherModsApi.call(data, "isCarrying")) {
                return "nothing";
            }
            var saved = (CompoundTag) OtherModsApi.call(data, "getNbt");
            return saved.getCompoundOrEmpty("block")
                    + (saved.contains("tile")
                            ? " with contents " + saved.getCompoundOrEmpty("tile").keySet()
                            : " without contents");
        });
    }

    // With the tag.

    private void refused(OtherModsThing thing, Target target) {
        this.putAside = Map.of();
        this.rig.check(isTagged(thing), "the test pack did not tag the " + thing.label());
        this.rig.place(thing, SPOT, true);
        this.rig.context.waitTicks(SETTLE_TICKS);
        int cells = cells(thing, SPOT);
        Map<String, Integer> before = everywhere(thing, cells);
        pickUp(thing, target, SPOT);
        String name = "tagged " + thing.label() + "_" + target.label;
        report(thing, name + " after the click", before, cells);
        this.rig.check(!isCarrying(), name + ": lifted in spite of the tag: " + carried());
        this.rig.check(cells(thing, SPOT) == cells, name + ": no longer whole");
        Map<String, Integer> lost = OtherModsRig.missing(before, everywhere(thing, cells));
        this.rig.check(lost.isEmpty(), name + ": lost " + lost);
    }

    private boolean isTagged(OtherModsThing thing) {
        return this.rig.onServer(level -> thing.block().defaultBlockState().is(NO_RELOCATION));
    }

    /**
     * Puts every Nublar block in the tag that Carry On's block list names, or takes them out again,
     * with a data pack of this test world only.
     */
    private void setTag(boolean isOn) {
        String id = "file/" + PACK;
        this.rig
                .world
                .getServer()
                .runOnServer(server -> {
                    if (isOn) {
                        writePack(server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(PACK));
                    }
                    var repository = server.getPackRepository();
                    repository.reload();
                    Collection<String> packs = new ArrayList<>(repository.getSelectedIds());
                    packs.remove(id);
                    if (isOn) {
                        packs.add(id);
                    }
                    server.reloadResources(packs);
                });
        this.rig
                .world
                .getServer()
                .waitFor(
                        server ->
                                OtherModsThing.INCUBATOR
                                                .block()
                                                .defaultBlockState()
                                                .is(NO_RELOCATION)
                                        == isOn,
                        RELOAD_TICKS);
        this.rig.input.sync();
        note("the tag {} holds Nublar's blocks: {}", NO_RELOCATION.location(), isOn);
    }

    private static void writePack(Path folder) {
        var format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA);
        String version = "[" + format.major() + ", " + format.minor() + "]";
        String meta =
                "{\"pack\": {\"description\": \"Test only\", \"min_format\": "
                        + version
                        + ", \"max_format\": "
                        + version
                        + "}}";
        String blocks =
                BuiltInRegistries.BLOCK.keySet().stream()
                        .filter(id -> id.getNamespace().equals(Constants.MODID))
                        .map(id -> "\"" + id + "\"")
                        .collect(Collectors.joining(", "));
        Path tag = folder.resolve("data/c/tags/block/relocation_not_supported.json");
        try {
            Files.createDirectories(tag.getParent());
            Files.writeString(folder.resolve("pack.mcmeta"), meta);
            Files.writeString(tag, "{\"values\": [" + blocks + "]}");
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write the test pack " + folder, exception);
        }
    }

    private enum Target {
        FIRST_CELL("first_cell"),
        OTHER_CELL("other_cell");

        private final String label;

        Target(String label) {
            this.label = label;
        }
    }
}
