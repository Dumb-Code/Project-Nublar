package net.dumbcode.projectnublar.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.layout.SlotRole;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/**
 * Everything the framework needs to know about one machine: its footprint, its parts, its slot
 * layout, its upgrade slots, its energy buffer, the issues it can raise, its sounds and its
 * number of tasks.
 * <p>
 * Build one only with {@link #builder(String)}. Later framework tasks add components with
 * defaults, so a direct call of the canonical constructor breaks when they do. The constructor
 * checks the same rules either way.
 * <p>
 * The footprint is {@code rows} high, {@code columns} wide and {@code depth} deep. Cell 0 is the
 * master; cell {@code (d * columns + c) * rows + r} is {@code r} rows up, {@code c} columns to the
 * counter-clockwise side of the facing and {@code d} cells to the back.
 *
 * @param name             the machine's name; its block id is {@code <name>}
 * @param rows             the footprint height in blocks
 * @param columns          the footprint width in blocks
 * @param depth            the footprint depth in blocks
 * @param parts            the parts in placing order; part 0 places the machine
 * @param glassPart        the part that carries the glass colour, or {@link #NO_GLASS_PART}
 * @param layout           the slot layout
 * @param upgrades         the upgrade slots
 * @param energyCapacityFe the energy buffer size in FE; above 0 for a machine with tasks, which
 *                         pays each working tick from its buffer (a working machine draws at
 *                         most the buffer's size per tick, so a machine with no buffer would
 *                         work for free)
 * @param raisedIssues     the issue bits that this machine can raise, one bit per
 *                         {@code MachineIssue}
 * @param sounds           the work loop sounds
 * @param taskCount        the number of tasks that the machine's block entity makes; the client
 *                         and the server size the menu's data slots from it, so both agree
 * @param tabActive        the GUI sprite of the machine's linked-machine tab while its screen is
 *                         open, 28 × 23 px
 * @param tabInactive      the GUI sprite of the machine's linked-machine tab while another
 *                         machine's screen is open, 28 × 20 px
 * @param rig              what {@code /projectnublar machine rig} does to a placed machine: it
 *                         fills the machine for a test run (T11); the server calls it on the
 *                         game thread
 * @param bestUpgrades     the items that the {@code MAX_UPGRADED} creative item puts in the
 *                         upgrade slots, one per upgrade slot in the order of {@code upgrades};
 *                         empty for none
 * @param onCreativePlace  what a creative machine item does last, after it has placed the
 *                         machine, filled its energy and (for {@code MAX_UPGRADED}) its upgrade
 *                         slots; for example it fills a tank
 */
public record MachineDefinition(String name, int rows, int columns, int depth,
        List<MachinePart> parts, int glassPart, MachineLayout layout, List<UpgradeSlot> upgrades,
        int energyCapacityFe, int raisedIssues, MachineSounds sounds, int taskCount,
        Identifier tabActive, Identifier tabInactive, Consumer<MachineBlockEntity> rig,
        List<Supplier<Item>> bestUpgrades,
        BiConsumer<MachineBlockEntity, AssembledMachineItem.Variant> onCreativePlace) {
    /** The most parts a machine can have; the master block state holds one bit per part. */
    public static final int MAX_PARTS = 5;
    /** A machine with no separately coloured glass. */
    public static final int NO_GLASS_PART = -1;
    /** The most cells a footprint can have; a part block state holds the cell index. */
    public static final int MAX_CELLS = 12;
    /** The most upgrade slots a machine can have. */
    public static final int MAX_UPGRADES = 3;

    /**
     * Copies the lists and checks the rules.
     *
     * @throws IllegalArgumentException that names the machine, when it does not have 1 to 5
     *                                  parts, part 0 needs a part, a part needs a part that is
     *                                  not before it, the glass part is the base or out of range,
     *                                  the footprint is not 1 to 12 cells, it has
     *                                  more than 3 upgrade slots, an upgrade slot is not an
     *                                  {@code ENVIRONMENT} entry of the layout or its entry has
     *                                  {@code outsideInsert} (only the menu slot holds an
     *                                  upgrade to one item, so a hopper could stack them), the
     *                                  energy buffer is below 0, the task count is below 0, the
     *                                  machine has tasks and no energy buffer, or the best
     *                                  upgrades are neither none nor one per upgrade slot
     */
    public MachineDefinition {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(layout, "layout");
        Objects.requireNonNull(sounds, "sounds");
        Objects.requireNonNull(tabActive, "tabActive");
        Objects.requireNonNull(tabInactive, "tabInactive");
        Objects.requireNonNull(rig, "rig");
        Objects.requireNonNull(onCreativePlace, "onCreativePlace");
        parts = List.copyOf(parts);
        upgrades = List.copyOf(upgrades);
        bestUpgrades = List.copyOf(bestUpgrades);
        checkFootprint(name, rows, columns, depth);
        checkParts(name, parts);
        if (glassPart != NO_GLASS_PART && (glassPart <= 0 || glassPart >= parts.size())) {
            throw new IllegalArgumentException("machine " + name + ": glass part " + glassPart
                    + " must be a part after the base or " + NO_GLASS_PART);
        }
        checkUpgrades(name, upgrades, layout);
        if (energyCapacityFe < 0) {
            throw new IllegalArgumentException(
                    "machine " + name + ": energy buffer " + energyCapacityFe + " FE is below 0");
        }
        if (taskCount < 0) {
            throw new IllegalArgumentException(
                    "machine " + name + ": " + taskCount + " tasks is below 0");
        }
        if (taskCount > 0 && energyCapacityFe == 0) {
            throw new IllegalArgumentException("machine " + name + ": " + taskCount
                    + " tasks and no energy buffer; a machine pays each working tick from its"
                    + " buffer, so give it an energyCapacityFe above 0");
        }
        if (!bestUpgrades.isEmpty() && bestUpgrades.size() != upgrades.size()) {
            throw new IllegalArgumentException("machine " + name + ": " + bestUpgrades.size()
                    + " best upgrades for " + upgrades.size() + " upgrade slots; give none or one"
                    + " per upgrade slot");
        }
    }

    /**
     * Starts a definition with a 1 × 1 × 1 footprint, no parts, an empty layout of the same name,
     * no upgrade slots, no energy buffer, no issues, no sounds, no tasks, the tab sprites
     * {@code projectnublar:machine/tab_<name>_active} and {@code _inactive}, a rig and a creative
     * place hook that do nothing, and no best upgrades.
     *
     * @param name the machine's name; it is also the block id path, so only the characters of an
     *             id path
     * @return a new builder
     */
    public static Builder builder(String name) {
        return new Builder(name);
    }

    private static void checkFootprint(String name, int rows, int columns, int depth) {
        long cells = (long) rows * columns * depth;
        if (rows < 1 || columns < 1 || depth < 1 || cells > MAX_CELLS) {
            throw new IllegalArgumentException("machine " + name + ": footprint " + rows + " x "
                    + columns + " x " + depth + "; a machine has 1 to " + MAX_CELLS + " cells");
        }
    }

    private static void checkParts(String name, List<MachinePart> parts) {
        if (parts.isEmpty() || parts.size() > MAX_PARTS) {
            throw new IllegalArgumentException("machine " + name + ": " + parts.size()
                    + " parts; a machine has 1 to " + MAX_PARTS);
        }
        for (int i = 0; i < parts.size(); i++) {
            MachinePart part = parts.get(i);
            int earlierParts = (1 << i) - 1;
            if ((part.requiresMask() & ~earlierParts) != 0) {
                throw new IllegalArgumentException("machine " + name + ": part " + i + " ("
                        + part.name() + ") needs parts "
                        + Integer.toBinaryString(part.requiresMask())
                        + "; a part needs only parts with a lower index, and part 0 needs none");
            }
        }
    }

    private static void checkUpgrades(String name, List<UpgradeSlot> upgrades,
            MachineLayout layout) {
        if (upgrades.size() > MAX_UPGRADES) {
            throw new IllegalArgumentException("machine " + name + ": " + upgrades.size()
                    + " upgrade slots; a machine has at most " + MAX_UPGRADES);
        }
        List<SlotEntry> slots = layout.slots();
        for (UpgradeSlot upgrade : upgrades) {
            int slot = upgrade.slot();
            boolean inLayout = slot >= 0 && slot < slots.size();
            if (!inLayout || slots.get(slot).role() != SlotRole.ENVIRONMENT) {
                throw new IllegalArgumentException("machine " + name + ": upgrade "
                        + upgrade.name() + " uses slot " + slot + ", which is not an "
                        + SlotRole.ENVIRONMENT + " entry of layout " + layout.name());
            }
            if (slots.get(slot).outsideInsert()) {
                throw new IllegalArgumentException("machine " + name + ": upgrade "
                        + upgrade.name() + " uses slot " + slot + ", whose entry takes items"
                        + " from outside; an upgrade slot takes them from a player only");
            }
        }
    }

    /** Returns the number of cells in the footprint: {@code rows * columns * depth}. */
    public int cellCount() {
        return this.rows * this.columns * this.depth;
    }

    /**
     * Returns the cell in the opposite column at the same height and depth.
     *
     * @throws IndexOutOfBoundsException when the cell is outside the footprint
     */
    public int mirroredCell(int cell) {
        Objects.checkIndex(cell, cellCount());
        int column = cell / this.rows % this.columns;
        return cell + (this.columns - 1 - 2 * column) * this.rows;
    }

    /**
     * Returns where a cell sits from the master, in cells, for any facing: x counts columns to
     * the counter-clockwise side of the facing, y counts rows up and z counts cells to the back.
     *
     * @param cell the cell index, from 0 (the master) to {@code cellCount() - 1}
     * @return the cell's offset; {@link Vec3i#ZERO} for cell 0
     * @throws IndexOutOfBoundsException when the cell is not in the footprint
     */
    public Vec3i cellOffset(int cell) {
        Objects.checkIndex(cell, cellCount());
        int row = cell % this.rows;
        int column = (cell / this.rows) % this.columns;
        int back = cell / (this.rows * this.columns);
        return new Vec3i(column, row, back);
    }

    /** Returns the parts mask of a finished machine: one set bit per part. */
    public int fullPartsMask() {
        return (1 << this.parts.size()) - 1;
    }

    /** Returns what each part needs, by part index, in a new array. */
    public int[] requiresMasks() {
        return this.parts.stream().mapToInt(MachinePart::requiresMask).toArray();
    }

    /** Returns the parts that take a dye ({@link MachinePart#painted}), one bit per part index. */
    public int paintedMask() {
        int mask = 0;
        for (int part = 0; part < this.parts.size(); part++) {
            if (this.parts.get(part).painted()) {
                mask |= 1 << part;
            }
        }
        return mask;
    }

    /** Builds a {@link MachineDefinition}. A builder can build more than one definition. */
    public static final class Builder {
        private final String name;
        private final List<MachinePart> parts = new ArrayList<>();
        private final List<UpgradeSlot> upgrades = new ArrayList<>();
        private int glassPart = NO_GLASS_PART;
        private int rows = 1;
        private int columns = 1;
        private int depth = 1;
        private MachineLayout layout;
        private int energyCapacityFe;
        private int raisedIssues;
        private MachineSounds sounds = MachineSounds.NONE;
        private int taskCount;
        private Identifier tabActive;
        private Identifier tabInactive;
        private Consumer<MachineBlockEntity> rig = machine -> {
        };
        private List<Supplier<Item>> bestUpgrades = List.of();
        private BiConsumer<MachineBlockEntity, AssembledMachineItem.Variant> onCreativePlace =
                (machine, variant) -> {
                };

        private Builder(String name) {
            this.name = Objects.requireNonNull(name, "name");
            this.layout = MachineLayout.builder(name).build();
            this.tabActive = Constants.modLoc("machine/tab_" + name + "_active");
            this.tabInactive = Constants.modLoc("machine/tab_" + name + "_inactive");
        }

        /**
         * Sets the footprint height.
         *
         * @param rows the height in blocks
         * @return this builder
         */
        public Builder rows(int rows) {
            this.rows = rows;
            return this;
        }

        /**
         * Sets the footprint width.
         *
         * @param columns the width in blocks
         * @return this builder
         */
        public Builder columns(int columns) {
            this.columns = columns;
            return this;
        }

        /**
         * Sets the footprint depth.
         *
         * @param depth the depth in blocks
         * @return this builder
         */
        public Builder depth(int depth) {
            this.depth = depth;
            return this;
        }

        /**
         * Adds the next part. The first part added is part 0.
         *
         * @param part the part
         * @return this builder
         */
        public Builder part(MachinePart part) {
            this.parts.add(Objects.requireNonNull(part, "part"));
            return this;
        }

        /**
         * Sets the part that carries the glass colour when the machine moves.
         *
         * @param glassPart a part index after the base, or {@link #NO_GLASS_PART} for none
         * @return this builder
         */
        public Builder glassPart(int glassPart) {
            this.glassPart = glassPart;
            return this;
        }

        /**
         * Sets the slot layout.
         *
         * @param layout the layout
         * @return this builder
         */
        public Builder layout(MachineLayout layout) {
            this.layout = Objects.requireNonNull(layout, "layout");
            return this;
        }

        /**
         * Adds an upgrade slot.
         *
         * @param upgrade the upgrade slot
         * @return this builder
         */
        public Builder upgrade(UpgradeSlot upgrade) {
            this.upgrades.add(Objects.requireNonNull(upgrade, "upgrade"));
            return this;
        }

        /**
         * Sets the energy buffer size.
         *
         * @param energyCapacityFe the size in FE
         * @return this builder
         */
        public Builder energyCapacityFe(int energyCapacityFe) {
            this.energyCapacityFe = energyCapacityFe;
            return this;
        }

        /**
         * Sets the issue bits that this machine can raise.
         *
         * @param raisedIssues one bit per {@code MachineIssue}
         * @return this builder
         */
        public Builder raisedIssues(int raisedIssues) {
            this.raisedIssues = raisedIssues;
            return this;
        }

        /**
         * Sets the work loop sounds.
         *
         * @param sounds the sounds
         * @return this builder
         */
        public Builder sounds(MachineSounds sounds) {
            this.sounds = Objects.requireNonNull(sounds, "sounds");
            return this;
        }

        /**
         * Sets the number of tasks that the machine's block entity makes
         * ({@code MachineBlockEntity.createTasks}).
         *
         * @param taskCount the number of tasks
         * @return this builder
         */
        public Builder tasks(int taskCount) {
            this.taskCount = taskCount;
            return this;
        }

        /**
         * Sets the sprites of the machine's linked-machine tab.
         *
         * @param active   the sprite while the machine's screen is open, 28 × 23 px
         * @param inactive the sprite while another machine's screen is open, 28 × 20 px
         * @return this builder
         */
        public Builder tabSprites(Identifier active, Identifier inactive) {
            this.tabActive = Objects.requireNonNull(active, "active");
            this.tabInactive = Objects.requireNonNull(inactive, "inactive");
            return this;
        }

        /**
         * Sets what {@code /projectnublar machine rig} does to a placed machine.
         *
         * @param rig fills the machine for a test run
         * @return this builder
         */
        public Builder rig(Consumer<MachineBlockEntity> rig) {
            this.rig = Objects.requireNonNull(rig, "rig");
            return this;
        }

        /**
         * Sets the items that the {@code MAX_UPGRADED} creative item puts in the upgrade slots.
         *
         * @param bestUpgrades one item per upgrade slot, in the order of the upgrade slots; each
         *                     supplier is read only when the item places a machine
         * @return this builder
         */
        public Builder bestUpgrades(List<Supplier<Item>> bestUpgrades) {
            this.bestUpgrades = List.copyOf(bestUpgrades);
            return this;
        }

        /**
         * Sets what a creative machine item does last, after it has set up the placed machine.
         *
         * @param onCreativePlace gets the master's block entity and the item's variant
         * @return this builder
         */
        public Builder onCreativePlace(
                BiConsumer<MachineBlockEntity, AssembledMachineItem.Variant> onCreativePlace) {
            this.onCreativePlace = Objects.requireNonNull(onCreativePlace, "onCreativePlace");
            return this;
        }

        /**
         * Builds the definition.
         *
         * @return the definition
         * @throws IllegalArgumentException when a rule of the record is broken
         */
        public MachineDefinition build() {
            return new MachineDefinition(this.name, this.rows, this.columns, this.depth,
                    this.parts, this.glassPart, this.layout, this.upgrades, this.energyCapacityFe,
                    this.raisedIssues, this.sounds, this.taskCount, this.tabActive,
                    this.tabInactive, this.rig, this.bestUpgrades, this.onCreativePlace);
        }
    }
}
