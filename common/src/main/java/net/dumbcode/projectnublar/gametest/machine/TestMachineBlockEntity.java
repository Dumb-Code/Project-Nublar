package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.blay09.mods.balm.platform.fluid.DefaultFluidTank;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineLookupCache;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The master block entity of the test machine. Its one task makes one stone of one cobblestone in
 * {@link #BASE_RUN_TIME_TICKS} ticks, or 150, 100 and 50 ticks with a chip of tier 1, 2 and 3. It
 * raises {@code NO_INPUT} and {@code OUTPUT_FULL}. It also has a water tank of
 * {@link #TANK_CAPACITY_MB} that nothing in the machine uses (a fixture for the fluid path). These
 * are fixture values, not game balance.
 * <p>
 * The recipe lookup ({@code COBBLESTONE} gives {@code STONE}) goes through a
 * {@link MachineLookupCache}. Unlike a machine package, which shares one static cache among all
 * its machines, each test machine keeps its own, so that a GameTest counts the lookups of its own
 * machine only ({@link #lookupCalls}) while other tests run beside it.
 * <p>
 * Its network id ({@link #networkId}) is a fixture for the linked-machine tabs: a GameTest sets
 * it and a test lookup links the test machines with the same id. It is not saved.
 * <p>
 * It counts its fault smoke puffs and its state sounds by kind, so that a GameTest checks when
 * they play ({@link #puffs}, {@link #startSounds}, {@link #finishedSounds},
 * {@link #powerDownSounds}). The counters count on the server only.
 */
public final class TestMachineBlockEntity extends MachineBlockEntity {
    /** The tank size in mB, a fixture value. */
    public static final int TANK_CAPACITY_MB = 1_000;
    /** The ticks of one run with no chip, a fixture value. */
    public static final int BASE_RUN_TIME_TICKS = 200;
    /** The save key of the tank. */
    private static final String TANK_TAG = "tank";
    /** The language key of the task's name. */
    private static final String TASK_NAME_KEY = "task.projectnublar.gametest_machine.stone";
    /** The run time with a tier 2 chip, a fixture value. */
    public static final int TIER_2_RUN_TIME_TICKS = 100;
    /** The run time with a tier 1 chip. */
    private static final int TIER_1_RUN_TIME_TICKS = 150;
    /** The run time with a chip of tier 3 or higher. */
    private static final int TIER_3_RUN_TIME_TICKS = 50;

    private final DefaultFluidTank tank = new WaterTank();
    private final MachineLookupCache<Item> recipes = new MachineLookupCache<>();
    /** The recipe lookup, made once so that a rules check allocates nothing. */
    private final Function<Item, Item> recipeLookup = this::findRecipe;
    private int lookupCalls;
    private int upgradeChanges;
    private int puffs;
    private int startSounds;
    private int finishedSounds;
    private int powerDownSounds;
    private int networkId;

    /**
     * Makes the block entity; the test machine's block entity type calls this.
     *
     * @param pos   the master cell
     * @param state the master's block state
     */
    public TestMachineBlockEntity(BlockPos pos, BlockState state) {
        super(TestMachineInit.MACHINE.masterType().get(), pos, state, TestMachine.DEFINITION);
    }

    @Override
    protected MachineMenu createMenu(int containerId, Inventory inventory) {
        return new TestMachineMenu(containerId, inventory, this);
    }

    /** Returns the one task: one cobblestone becomes one stone. */
    @Override
    protected List<MachineTask> createTasks() {
        return List.of(new StoneTask());
    }

    /**
     * Returns {@code NO_INPUT} when slot 0 holds no item with a recipe, else {@code OUTPUT_FULL}
     * when slot 1 has no room for one stone; else no issue.
     */
    @Override
    protected int findIssues() {
        Item result = result();
        if (result == null) {
            return 1 << MachineIssue.NO_INPUT.bit();
        }
        return hasRoomFor(result) ? 0 : 1 << MachineIssue.OUTPUT_FULL.bit();
    }

    /**
     * Returns how many times this machine's recipe lookup ran, not counting the answers of its
     * cache. A GameTest reads it.
     */
    public int lookupCalls() {
        return this.lookupCalls;
    }

    /**
     * Returns the chip tier that the machine shows: the synced {@code tier} of its chip slot. The
     * test machine has no art, so this value stands for its look (Task 9's acceptance line).
     */
    public int shownChipTier() {
        return tier(TestMachine.CHIP_UPGRADE);
    }

    /** Returns the network id that a GameTest set; 0 until one sets it. */
    public int networkId() {
        return this.networkId;
    }

    /**
     * Sets the network id. A GameTest's lookup links the test machines with the same id.
     *
     * @param networkId the id
     */
    public void setNetworkId(int networkId) {
        this.networkId = networkId;
    }

    /** Returns how many times the upgrade hook ran on this block entity. A GameTest reads it. */
    public int upgradeChanges() {
        return this.upgradeChanges;
    }

    /** Counts the call; the test machine has no look to change. */
    @Override
    protected void onUpgradeChanged(int upgradeSlot, int oldTier, int newTier) {
        this.upgradeChanges++;
    }

    /** Returns how many fault smoke puffs this machine sent. A GameTest reads it. */
    public int puffs() {
        return this.puffs;
    }

    /** Returns how many times this machine played its start sound. A GameTest reads it. */
    public int startSounds() {
        return this.startSounds;
    }

    /** Returns how many times this machine played its finished sound. A GameTest reads it. */
    public int finishedSounds() {
        return this.finishedSounds;
    }

    /** Returns how many times this machine played its power-down sound. A GameTest reads it. */
    public int powerDownSounds() {
        return this.powerDownSounds;
    }

    /** Sends the puff, then counts it. */
    @Override
    protected void puffSmoke(ServerLevel level) {
        super.puffSmoke(level);
        this.puffs++;
    }

    /** Plays the sound, then counts it by its kind in {@link TestMachine#SOUNDS}. */
    @Override
    protected void playStateSound(@Nullable Supplier<SoundEvent> event) {
        super.playStateSound(event);
        if (event == TestMachine.SOUNDS.start()) {
            this.startSounds++;
        } else if (event == TestMachine.SOUNDS.finished()) {
            this.finishedSounds++;
        } else if (event == TestMachine.SOUNDS.powerDown()) {
            this.powerDownSounds++;
        }
    }

    /** Returns the result of the item in slot 0, or null when the slot is empty or has none. */
    private @Nullable Item result() {
        ItemStack input = getItem(TestMachine.SLOT_INPUT);
        return input.isEmpty() ? null : this.recipes.get(input.getItem(), this.recipeLookup);
    }

    /** The recipe lookup: cobblestone gives stone, any other item nothing. Counts its calls. */
    private @Nullable Item findRecipe(Item input) {
        this.lookupCalls++;
        return input == Items.COBBLESTONE ? Items.STONE : null;
    }

    /** Returns true when slot 1 can take one more of the result. */
    private boolean hasRoomFor(Item result) {
        ItemStack output = getItem(TestMachine.SLOT_OUTPUT);
        return output.isEmpty()
                || (output.is(result) && output.getCount() < output.getMaxStackSize());
    }

    /** One cobblestone in slot 0 becomes one stone in slot 1. */
    private final class StoneTask extends MachineTask {
        StoneTask() {
            super(TASK_NAME_KEY);
        }

        @Override
        protected int baseRunTimeTicks() {
            return BASE_RUN_TIME_TICKS;
        }

        @Override
        protected int runTimeTicks() {
            return switch (tier(TestMachine.CHIP_UPGRADE)) {
                case 0 -> BASE_RUN_TIME_TICKS;
                case 1 -> TIER_1_RUN_TIME_TICKS;
                case 2 -> TIER_2_RUN_TIME_TICKS;
                default -> TIER_3_RUN_TIME_TICKS;
            };
        }

        @Override
        protected boolean canRun() {
            Item result = result();
            return result != null && hasRoomFor(result);
        }

        /** Takes one cobblestone and adds one stone; does nothing when the rules no longer hold. */
        @Override
        protected void finish() {
            Item result = result();
            if (result == null || !hasRoomFor(result)) {
                return;
            }
            removeItem(TestMachine.SLOT_INPUT, 1);
            ItemStack output = getItem(TestMachine.SLOT_OUTPUT);
            if (output.isEmpty()) {
                setItem(TestMachine.SLOT_OUTPUT, new ItemStack(result));
            } else {
                output.grow(1);
                setChanged();
            }
        }
    }

    /** Returns the water tank. */
    @Override
    protected FluidTank machineTank() {
        return this.tank;
    }

    /** Writes the tank. */
    @Override
    protected void saveMachine(ValueOutput output) {
        this.tank.serialize(output.child(TANK_TAG));
    }

    /** Reads the tank; a save with no tank has an empty one. */
    @Override
    protected void loadMachine(ValueInput input) {
        this.tank.deserialize(input.childOrEmpty(TANK_TAG));
    }

    /** A one-slot tank that takes only water; a change marks the block entity changed. */
    private final class WaterTank extends DefaultFluidTank {
        WaterTank() {
            super(TANK_CAPACITY_MB);
        }

        @Override
        public boolean canFill(int slot, Fluid fluid) {
            return fluid.isSame(Fluids.WATER) && super.canFill(slot, fluid);
        }

        @Override
        public void setChanged() {
            TestMachineBlockEntity.this.setChanged();
        }
    }
}
