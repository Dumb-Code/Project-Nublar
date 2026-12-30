package net.dumbcode.projectnublar.block.entity;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_FIRST_EGG;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmGeometry;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorFacts;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.incubator.rule.LidLift;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The master of a four-cell Incubator. Only the server owns the eggs, the plant matter and the
 * rolls. A client knows what each egg place shows, the move of the arm and the lift of the lid from
 * the last sync, and works out each pose from the game time.
 *
 * <p>An egg carries its progress in whole percent. {@link #writePercent} is the only code that
 * writes it, while the egg lies on the bed, so every way to take an egg gives it with its percent.
 */
public final class IncubatorBlockEntity extends MachineBlockEntity {
    /** The count of {@link #intakeCount} at which it starts again at 0. */
    static final int INTAKE_COUNT_WRAP = 30_000;

    private static final String GAUGE = "plant_matter";
    private static final String OLD_DRAIN = "drain";
    private static final String DRAIN_MILLI = "drain_milli";
    private static final String RUN_TICKS = "run_ticks";
    private static final String EGGS = "eggs";
    private static final String SLOT = "slot";
    private static final String KIND = "kind";
    private static final String SPOT = "spot";
    private static final String SPECIES = "species";
    private static final String PLAIN = "plain";
    private static final String SPIN = "spin";
    private static final String NUMBER = "number";
    private static final String TURN_WAIT = "turn_wait";
    private static final String STALL = "stall";
    private static final String BEDDED = "bedded";
    private static final String ARM = "arm";
    private static final String LID = "lid";
    private static final String LID_UP = "lid_up";
    private static final String POSE_HELD_AT = "pose_held_at";

    private static final int MILLI = 1000;

    /** Each paid tick adds the rate per minute in thousandths. */
    private static final int DRAIN_PER_UNIT = 1200 * MILLI;

    /** At 1200 units per minute and speed 10 a final partial payment can owe under ten units. */
    private static final int MAX_DRAIN = 10 * DRAIN_PER_UNIT - 1;

    private static final int NO_PLACE = -1;
    private static final int NO_SHAPE = -1;
    private static final long NEVER = Long.MIN_VALUE;
    private static final double FULL_PERCENT = 100;
    private static final float[] NO_ROLLS = new float[0];

    private final IncubateTask[] incubations = new IncubateTask[EGG_PLACES];
    private final BedEgg[] bed = new BedEgg[EGG_PLACES];

    /** The stack of each egg place at its last check, so that a slot change shows what changed. */
    private final ItemStack[] known = new ItemStack[EGG_PLACES];

    /** Room for the eggs that a new spot must not cut; {@link #collectOthers} fills it. */
    private final EggSpot[] others = new EggSpot[ArmClearance.MOST_EGGS];

    private final IncubatorArm arm = new IncubatorArm(this, bed);
    private LidLift lid = LidLift.DOWN;

    /** False until the first check after a load or a replay, which shows the lid with no motion. */
    private boolean lidReady;

    /** The synced {@link #poseHeldAt}; client only. */
    private long syncedPoseHeldAt = NO_CLOCK;

    private int gauge;
    private boolean bedded;
    private int drain;

    /** The last duration used for the time left on the eggs, or 0 before the first check. */
    private int runTicks;

    private IncubatorFacts facts = new IncubatorFacts(0, 0, 0, false, 0, 0);
    private int intakeCount;

    /** Whether the slot has already supplied plant matter this tick. */
    private boolean tookPlantMatter;

    private int intakeItem;

    /** A bit for each place whose egg incubates in this tick. */
    private int advancedPlaces;

    private long lastRulesGameTime = NEVER;
    private boolean eggStalls;
    private float[] rolls = NO_ROLLS;
    private int nextRoll;

    /** How often each sound event played on the server; never saved. */
    private final Object2IntOpenHashMap<Identifier> playedSounds = new Object2IntOpenHashMap<>();

    /** Creates the master at its block position. */
    public IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.INCUBATOR.masterType().get(), pos, state, IncubatorMachine.DEFINITION);
        for (int place = 0; place < EGG_PLACES; place++) {
            incubations[place] = new IncubateTask(this, place);
            bed[place] = new BedEgg();
            known[place] = ItemStack.EMPTY;
        }
    }

    @Override
    protected IncubatorMenu createMenu(int containerId, Inventory inventory) {
        return new IncubatorMenu(containerId, inventory, this);
    }

    @Override
    protected List<MachineTask> createTasks() {
        return List.of(incubations);
    }

    /** Returns the units of plant matter in the gauge. The server and the menu know it. */
    public int plantMatter() {
        return gauge;
    }

    /** Returns the units that the gauge takes with the container that is in. */
    public int plantCapacity() {
        return NublarConfig.incubationPlantMatter(tier(IncubatorMachine.CONTAINER_UPGRADE));
    }

    /**
     * Returns the count of units that the gauge took in since the chunk loaded. It starts again at
     * 0 after 29,999.
     */
    int intakeCount() {
        return intakeCount;
    }

    /** Returns the raw registry id of the last item that the gauge took. */
    int intakeItem() {
        return intakeItem;
    }

    /** Returns whether plant matter is in the gauge, so that the leaves of the nest show. */
    public boolean bedded() {
        return bedded;
    }

    /** Returns the tier of the bulb, 0 for the base lamp to 3 for the hot bulb. */
    public int lampTier() {
        return tier(IncubatorMachine.BULB_UPGRADE);
    }

    /** Returns what an egg place shows. */
    public EggKind eggKind(int place) {
        return bed[place].kind;
    }

    /** Returns a row only for a place with an egg. */
    @Override
    public TaskRow taskRow(int task) {
        return switch (eggKind(task)) {
            case NONE -> TaskRow.HIDDEN;
            case INCUBATING -> TaskRow.BAR;
            case READY -> TaskRow.DONE;
            case DEAD -> TaskRow.FAILED;
        };
    }

    /** Returns where the egg of a place lies, or null for an empty place. */
    public @Nullable EggSpot eggSpot(int place) {
        return bed[place].spot;
    }

    /** Returns the egg's stored turn about its long axis: 0, 90, 180 or 270 degrees. */
    public float eggSpin(int place) {
        return bed[place].spin;
    }

    /**
     * Returns the number by which a drag knows the egg of a place again. It changes when another
     * stack comes to the place, not with the egg's percent, its spot or what becomes of it.
     */
    public int eggNumber(int place) {
        return bed[place].number;
    }

    /** Returns the base species of the egg of a place, or null for an empty place. */
    public @Nullable EntityType<?> eggSpecies(int place) {
        return bed[place].species;
    }

    /** Returns whether the shell of the egg of a place has no printer stamp. */
    public boolean hasPlainShell(int place) {
        return bed[place].plain;
    }

    /** Returns the move of the arm: with the game time it gives the pose of the arm. */
    public ArmEvent armEvent() {
        return arm.event();
    }

    /** Returns the lift of the lid: with the game time it gives the height of the lid. */
    public LidLift lid() {
        return lid;
    }

    /**
     * Returns the game time at which the arm and the lid stand while the Incubator waits for its
     * line, or {@link #NO_CLOCK} while it ticks.
     */
    public long poseHeldAt() {
        return level instanceof ServerLevel ? heldAt() : syncedPoseHeldAt;
    }

    /**
     * Returns the game time for the pose of the arm and of an egg that the arm holds. Every reader
     * of {@link #armEvent} on a client takes its time from here.
     *
     * @param gameTime the game time of the level
     */
    public long poseTime(long gameTime) {
        long heldAt = poseHeldAt();
        return heldAt == NO_CLOCK ? gameTime : heldAt;
    }

    /**
     * Returns the game time for the height of the {@link #lid}: that of the arm, but the level's
     * own for a move that a screen began in the wait.
     *
     * @param gameTime the game time of the level
     */
    public long lidTime(long gameTime) {
        long armTime = poseTime(gameTime);
        return lid.flipGameTime() > armTime ? gameTime : armTime;
    }

    /** Returns what the screen's status chip shows, by the power of this moment. Server only. */
    public IncubatorState state() {
        return IncubatorRules.state(isDark(), facts);
    }

    @Override
    public int powerDraw() {
        return isIdle() ? 0 : drawAt(lampTier());
    }

    /** An idle Incubator has power when it can pay one tick with the base lamp. */
    @Override
    protected int baseDraw() {
        return drawAt(0);
    }

    private int drawAt(int lampTier) {
        return limitedDraw(NublarConfig.incubatorDrawFePerTick(lampTier));
    }

    // The plant matter.

    @Override
    protected void prepareInputs() {
        refreshEggTimes();
        takePlantMatter();
    }

    private boolean plantMatterFits() {
        ItemStack stack = getItem(SLOT_PLANT_MATTER);
        return stack.is(TagInit.PLANT_MATTER)
                && IncubatorRules.intake(stack.getCount(), gauge, plantCapacity()) > 0;
    }

    /**
     * Pays any shortfall from the last tick before putting one item into the gauge. An empty
     * bed cannot advance another egg until that payment is complete.
     */
    private void takePlantMatter() {
        if (tookPlantMatter || !plantMatterFits()) {
            return;
        }
        int owed = drain / DRAIN_PER_UNIT;
        int taken = takeFromSlot(owed + 1);
        drain -= Math.min(owed, taken) * DRAIN_PER_UNIT;
        if (taken > owed) {
            setGauge(gauge + 1);
        }
    }

    private int takeFromSlot(int requested) {
        ItemStack stack = getItem(SLOT_PLANT_MATTER);
        if (!stack.is(TagInit.PLANT_MATTER)) {
            return 0;
        }
        int taken = Math.min(requested, stack.getCount());
        tookPlantMatter = true;
        if (!replaying()) {
            // An open screen shows each count as an item that goes in now.
            intakeCount = (intakeCount + taken) % INTAKE_COUNT_WRAP;
            intakeItem = BuiltInRegistries.ITEM.getId(stack.getItem());
        }
        removeItem(SLOT_PLANT_MATTER, taken);
        return taken;
    }

    private void setGauge(int units) {
        gauge = units;
        if (bedded != units > 0) {
            bedded = units > 0;
            // Without plant matter every egg stalls, and the leaves of the nest go.
            markRulesDirty();
            markSyncDirty();
        }
    }

    /** The gauge. The part of a unit that is used stays with the bed, so it is no amount. */
    @Override
    protected int awayAmountCount() {
        return 1;
    }

    @Override
    protected int awayAmount(int index) {
        return gauge;
    }

    @Override
    protected void setAwayAmount(int index, int amount) {
        gauge = amount;
        bedded = amount > 0;
    }

    /** An egg that comes in the wait lies on the bed all the time; its task has no past. */
    @Override
    protected boolean isJobSeat(int slot) {
        return slot >= SLOT_FIRST_EGG && slot < SLOT_FIRST_EGG + EGG_PLACES;
    }

    /** Counts one tick of use. One egg and nine eggs use the same. */
    private void drainPlantMatter() {
        int rate = NublarConfig.incubationPlantMatterPerMinute();
        drain += (int) Math.round(rate * workSpeed() * MILLI);
        if (drain >= DRAIN_PER_UNIT) {
            int due = drain / DRAIN_PER_UNIT;
            int paid = Math.min(gauge, due);
            setGauge(gauge - paid);
            // A fast run can use more than the one item that normally enters the gauge.
            if (paid < due) {
                paid += takeFromSlot(due - paid);
            }
            drain -= paid * DRAIN_PER_UNIT;
            takePlantMatter();
        }
    }

    // The eggs that come and go.

    /**
     * Marks the block entity changed as the framework does. On the server it then looks for an egg
     * place that got another stack: every slot change ends here.
     */
    @Override
    public void setChanged() {
        super.setChanged();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        for (int place = 0; place < EGG_PLACES; place++) {
            // The count too: one egg incubates, and a stack of eggs does not.
            if (!ItemStack.matches(eggStack(place), known[place])) {
                stackChanged(place);
            }
        }
    }

    /**
     * Takes a stack out as a normal removal does. Vanilla's own way tells nobody, so an equal egg
     * that comes before the next tick would get the turn of the one that is gone.
     */
    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, getItem(slot).getCount());
    }

    /** Empties every slot as normal removals do ({@link #removeItemNoUpdate}). */
    @Override
    public void clearContent() {
        super.clearContent();
        setChanged();
    }

    private ItemStack eggStack(int place) {
        return getItem(SLOT_FIRST_EGG + place);
    }

    private void stackChanged(int place) {
        // First: the arm lets go of the egg that was there, not of the one that comes.
        arm.placeChanged(place, motionTime());
        // Update the other eggs before this place knows its new egg.
        refreshEggTimes();
        readStack(place);
        if (bed[place].kind == EggKind.INCUBATING) {
            IncubateTask task = incubations[place];
            int time = task.currentRunTimeTicks();
            task.setProgress(IncubatorRules.startTicks(shareOf(eggStack(place)), time));
        } else {
            incubations[place].clearProgress();
        }
        markSyncDirty();
    }

    /** Starts the data of a place again from its stack alone. */
    private void readStack(int place) {
        ItemStack stack = eggStack(place);
        BedEgg egg = bed[place];
        egg.clear();
        egg.number++;
        egg.kind = kindOf(stack);
        egg.species = speciesOf(stack);
        egg.plain = EggVisual.hasPlainShell(stack);
        known[place] = stack.copy();
    }

    /**
     * Returns what a place with this stack shows. A stack of more than one, which only a command or
     * another mod can put there, shows nothing: it is no egg of the bed, so no rule touches it, and
     * it waits in its slot.
     */
    private static EggKind kindOf(ItemStack stack) {
        if (stack.getCount() != 1) {
            return EggKind.NONE;
        }
        if (stack.is(ItemInit.UNINCUBATED_EGG.get())) {
            return EggKind.INCUBATING;
        }
        if (stack.is(ItemInit.INCUBATED_EGG.get())) {
            return EggKind.READY;
        }
        return stack.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()) ? EggKind.DEAD : EggKind.NONE;
    }

    private static @Nullable EntityType<?> speciesOf(ItemStack stack) {
        DinoData genome = stack.get(DataComponentInit.DINO_DATA.get());
        return genome == null ? null : genome.getBaseDino();
    }

    /** Returns the share of its incubation that an egg has behind it, below 0 for "not set". */
    private static double shareOf(ItemStack stack) {
        DinoData genome = stack.get(DataComponentInit.DINO_DATA.get());
        return genome == null ? 0 : genome.getIncubationProgress();
    }

    // The bed.

    /**
     * Puts one egg from the player's cursor on the bed, at the place of a click. The caller has
     * checked the player and the menu.
     *
     * @param px the pane x of the marker's centre
     * @param py the pane y of the marker's centre
     * @return false when the egg stays on the cursor: it is no egg that can incubate, the bed is
     *     full or the egg does not fit there; nothing changed then
     */
    public boolean placeEgg(ServerPlayer player, int px, int py) {
        ItemStack cursor = player.containerMenu.getCarried();
        int shape = shapeOf(cursor);
        int place = firstEmptyPlace();
        if (shape == NO_SHAPE || place == NO_PLACE || !IncubatorRules.inPane(px, py)) {
            return false;
        }
        EggSpot spot = findSpot(player.level().getRandom(), px, py, shape, NO_PLACE);
        if (spot == null) {
            return false;
        }
        putEgg(place, cursor.split(1), spot);
        playStateSound(SoundInit.INCUBATOR_EGG_PLACED);
        return true;
    }

    /**
     * Moves an egg that incubates to another spot. It keeps its place, its progress, its stall
     * count and its wait for a turn. The caller has checked the player, the menu and the number of
     * the egg ({@link #eggNumber}).
     *
     * @param place the egg place
     * @param px the pane x of the marker's new centre
     * @param py the pane y of the marker's new centre
     * @return false when the egg stays where it is; nothing changed then
     */
    public boolean moveEgg(ServerPlayer player, int place, int px, int py) {
        if (place < 0
                || place >= EGG_PLACES
                || bed[place].kind != EggKind.INCUBATING
                || !IncubatorRules.inPane(px, py)) {
            return false;
        }
        int shape = shapeOf(eggStack(place));
        if (shape == NO_SHAPE) {
            return false;
        }
        EggSpot spot = findSpot(player.level().getRandom(), px, py, shape, place);
        if (spot == null) {
            return false;
        }
        arm.eggMoved(place, motionTime());
        bed[place].spot = spot;
        bed[place].drawSpin(player.level().getRandom());
        markSyncDirty();
        player.level().blockEntityChanged(worldPosition);
        return true;
    }

    /**
     * Puts an egg on the bed with the first direction of the scan, for the machine rig. An egg that
     * does not fit is left out.
     */
    void placeFirstFit(ItemStack stack, float x, float z) {
        int shape = shapeOf(stack);
        int place = firstEmptyPlace();
        if (shape == NO_SHAPE || place == NO_PLACE) {
            return;
        }
        int count = collectOthers(NO_PLACE);
        EggSpot spot = ArmClearance.firstFit(x, z, shape, others, count);
        if (spot != null) {
            putEgg(place, stack, spot);
        }
    }

    private void putEgg(int place, ItemStack stack, EggSpot spot) {
        // The slot change starts the task and clears the place, so the spot comes after it.
        setItem(SLOT_FIRST_EGG + place, stack);
        bed[place].spot = spot;
        bed[place].drawSpin(Objects.requireNonNull(level, "level").getRandom());
        markSyncDirty();
    }

    /**
     * Returns the index of the egg's model, or -1 for a stack that cannot incubate here: no printed
     * egg, no valid genome, a species with no record or an egg model that the arm does not know.
     */
    private static int shapeOf(ItemStack stack) {
        if (!stack.is(ItemInit.UNINCUBATED_EGG.get()) || EggHatch.validGenome(stack).isEmpty()) {
            return NO_SHAPE;
        }
        EntityType<?> species = speciesOf(stack);
        // The model lookup alone gives a species with no record the normal model.
        return Dinosaur.hasSpeciesRecord(species)
                ? EggShapes.byModelPath(Dinosaur.serverEggModel(species).getPath())
                : NO_SHAPE;
    }

    private int firstEmptyPlace() {
        for (int place = 0; place < EGG_PLACES; place++) {
            if (eggStack(place).isEmpty()) {
                return place;
            }
        }
        return NO_PLACE;
    }

    /**
     * Chooses the direction of an egg at a place of the pane.
     *
     * @param movedPlace the place of the egg that moves, whose old spot is free, or -1
     * @return the spot, or null when no direction of the fixed scan fits: the screen asks the same
     *     scan, so it shows red for exactly these spots
     */
    private @Nullable EggSpot findSpot(
            RandomSource random, int px, int py, int shape, int movedPlace) {
        float x = IncubatorRules.nestX(px);
        float z = IncubatorRules.nestZ(py);
        int count = collectOthers(movedPlace);
        EggSpot scanned = ArmClearance.firstFit(x, z, shape, others, count);
        if (scanned == null) {
            return null;
        }
        for (int i = 0; i < ArmClearance.RANDOM_TRIES; i++) {
            float pitch =
                    Mth.randomBetween(random, ArmGeometry.PITCH_MIN, ArmGeometry.PITCH_MAX);
            float yawOffset =
                    Mth.randomBetween(
                            random, -ArmGeometry.YAW_OFFSET_MAX, ArmGeometry.YAW_OFFSET_MAX);
            EggSpot spot = EggSpot.of(x, z, pitch, yawOffset, shape);
            if (ArmClearance.fits(spot, others, count)) {
                return spot;
            }
        }
        return scanned;
    }

    /**
     * Writes the spots of the bed into {@link #others} with no gap and returns their count. An egg
     * that the arm swings to a new direction counts at each spot on its way.
     */
    private int collectOthers(int skippedPlace) {
        int count = BedEgg.writeSpots(bed, skippedPlace, others);
        ArmEvent move = arm.event();
        return move.place() == skippedPlace ? count : move.addWay(others, count);
    }

    // The run.

    boolean canIncubate(int place) {
        return gauge > 0 && kindOf(eggStack(place)) == EggKind.INCUBATING;
    }

    /**
     * Returns whether an egg that can incubate lies in a place, by the stack of this moment. Other
     * code can empty the stack itself and tell nobody, as vanilla does when it drops the contents of
     * a container: such a change is handled here, so nothing becomes of an egg that is gone.
     */
    private boolean holdsEgg(int place) {
        if (bed[place].kind == EggKind.INCUBATING
                && kindOf(eggStack(place)) != EggKind.INCUBATING) {
            setChanged();
        }
        return bed[place].kind == EggKind.INCUBATING;
    }

    /** Updates the time left on the eggs when the duration changes. */
    private void refreshEggTimes() {
        int newRunTicks = incubations[0].currentRunTimeTicks();
        if (newRunTicks == runTicks) {
            return;
        }
        if (runTicks > 0) {
            for (int place = 0; place < EGG_PLACES; place++) {
                renewTicksLeft(place);
            }
        }
        runTicks = newRunTicks;
    }

    /**
     * Writes the time left of a changed run into the egg of a place. An egg that never got a time
     * still holds none, and a stack that the place does not know yet is no egg of this run.
     */
    private void renewTicksLeft(int place) {
        ItemStack stack = eggStack(place);
        if (bed[place].kind != EggKind.INCUBATING || !ItemStack.matches(stack, known[place])) {
            return;
        }
        DinoData genome = DinoData.fromStack(stack);
        if (genome.eggValues().timeLeftTicks() >= 0) {
            writeTicksLeft(place, genome);
        }
    }

    @Override
    protected void taskAdvanced(int taskIndex) {
        if (advancedPlaces == 0) {
            // The duration can change between two rules checks.
            refreshEggTimes();
        }
        advancedPlaces |= 1 << taskIndex;
    }

    /** Supplies the next GameTest rolls in order. Then the level's random decides again. */
    public void queueRolls(float[] rolls) {
        this.rolls = rolls.clone();
        nextRoll = 0;
    }

    /** Supplies the next draws of the arm for a GameTest. Then the level's random decides again. */
    public void queueArmRolls(float[] rolls) {
        arm.queueRolls(rolls);
    }

    /** Gives the next eggs half a turn in place, for a GameTest. Then the arm draws again. */
    public void turnInPlaceForTests(int turns) {
        arm.turnInPlace(turns);
    }

    private float roll(ServerLevel server) {
        return nextRoll < rolls.length ? rolls[nextRoll++] : server.getRandom().nextFloat();
    }

    /**
     * Ends the incubation of a place: the egg is ready, or it dies by the risk of its genome. An
     * egg that is sure to hatch takes its roll too, so the next egg gets the same roll as ever, but
     * no roll kills it.
     *
     * @return true when the egg is ready
     */
    boolean finishEgg(int place) {
        if (!(level instanceof ServerLevel server) || !holdsEgg(place)) {
            return false;
        }
        ItemStack egg = eggStack(place);
        DinoData genome = DinoData.fromStack(egg);
        boolean fails = IncubatorRules.fails(roll(server), genome.eggValues().failureChance());
        if (fails && !EggHatch.isSure(egg)) {
            killEgg(place, ruleTime());
            return false;
        }
        ItemStack ready = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.setIncubationProgress(-1);
        genome.setIncubationTimeLeft(-1);
        genome.saveTo(ready);
        HiddenColours.carry(egg, ready);
        ready.copyFrom(DataComponentInit.SURE_HATCH.get(), egg);
        ready.copyFrom(DataComponentInit.PLAIN_SHELL.get(), egg);
        replaceEgg(place, ready, ruleTime());
        return true;
    }

    private void killEgg(int place, long gameTime) {
        replaceEgg(place, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()), gameTime);
        playStateSound(SoundInit.INCUBATOR_EGG_DIES);
    }

    /** Puts what became of an egg in its place. The spot, the species and the stamp stay. */
    private void replaceEgg(int place, ItemStack stack, long gameTime) {
        arm.eggEnded(place, gameTime);
        BedEgg egg = bed[place];
        egg.kind = kindOf(stack);
        egg.turnWait = 0;
        egg.stall = 0;
        incubations[place].clearProgress();
        // Known before the slot change, which would clear the place.
        known[place] = stack.copy();
        setItem(SLOT_FIRST_EGG + place, stack);
        markSyncDirty();
    }

    @Override
    protected void beforeEdges(long gameTime) {
        runBed(gameTime);
        tookPlantMatter = false;
        if (plantMatterFits()) {
            // The next tick takes the next item.
            markRulesDirty();
        }
    }

    /** Runs what counts once per game tick: the use, the eggs that wait, the arm and the lid. */
    private void runBed(long gameTime) {
        int advanced = advancedPlaces;
        advancedPlaces = 0;
        if (gameTime == lastRulesGameTime || !isAssembled()) {
            return;
        }
        lastRulesGameTime = gameTime;
        if (advanced != 0) {
            drainPlantMatter();
        }
        eggStalls = false;
        boolean died = false;
        for (int place = 0; place < EGG_PLACES; place++) {
            // Not isActive(): it is a tick late and stays on through the unpaid ticks of grace.
            if ((advanced & 1 << place) != 0) {
                eggAdvanced(place);
            } else if (holdsEgg(place) && !(replaying() && taskHasNoPast(place))) {
                died |= eggStalled(place, gameTime);
            }
        }
        if (level != null && (advanced != 0 || eggStalls || died)) {
            // No slot changed, so nothing else marks the counts for saving.
            level.blockEntityChanged(worldPosition);
        }
        moveArmAndLid(gameTime, advanced);
    }

    private void eggAdvanced(int place) {
        BedEgg egg = bed[place];
        egg.stall = 0;
        // The last tick of a run has made the egg ready or dead already.
        if (holdsEgg(place)) {
            egg.turnWait++;
            writePercent(place);
        }
    }

    private void moveArmAndLid(long gameTime, int advanced) {
        boolean firstCheck = !lidReady;
        // Before the arm moves on: a turn that starts now still waits for the lid.
        settleLid(gameTime);
        arm.tick(gameTime, advanced);
        LidLift next = lid.flipped(wantsLid(gameTime), gameTime);
        if (next.up() != lid.up() && !firstCheck) {
            playLidSound(next.up());
        }
        setLid(next);
    }

    /** Shows the lid with no motion at the first check after a load or a replay. */
    private void settleLid(long gameTime) {
        if (!lidReady) {
            lidReady = true;
            arm.endFutureMove(gameTime);
            setLid(LidLift.settled(wantsLid(gameTime)));
        }
    }

    /**
     * The arm stands and wants the lid as it did, so only the screen moves the lid. It starts from
     * where the lid stands and moves in the time of the level.
     */
    @Override
    protected void poseInWait(long gameTime) {
        long armTime = poseTime(gameTime);
        settleLid(armTime);
        boolean up = wantsLid(armTime);
        if (up != lid.up()) {
            playLidSound(up);
            setLid(new LidLift(up, gameTime, lid.ticks(lidTime(gameTime), 0)));
        }
    }

    private void playLidSound(boolean up) {
        playStateSound(up ? SoundInit.INCUBATOR_LID_OPEN : SoundInit.INCUBATOR_LID_CLOSE);
    }

    private boolean wantsLid(long gameTime) {
        return screenOpen() || ArmTimeline.wantsLid(arm.event(), gameTime);
    }

    private void setLid(LidLift next) {
        if (!next.equals(lid)) {
            lid = next;
            poseChanged();
        }
    }

    /** The arm and a lid that stood in its move go on where they stood. */
    @Override
    protected void awayClockJumped(long from, long ticks) {
        arm.delay(ticks);
        if (lid.flipGameTime() <= from && lid.moving(from)) {
            setLid(lid.delayed(ticks));
        }
    }

    /** The next check shows the lid as it is now, with no motion and no sound. */
    @Override
    protected void afterReplay(ServerLevel level) {
        lidReady = false;
    }

    /** Sends a new move of the arm or of the lid with this tick's update, and has it saved. */
    void poseChanged() {
        markSyncDue();
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    /** Counts a tick in which an egg does not incubate and returns whether the egg died. */
    private boolean eggStalled(int place, long gameTime) {
        BedEgg egg = bed[place];
        egg.stall++;
        if (IncubatorRules.dies(egg.stall, NublarConfig.incubationStallDeathMinutes())) {
            killEgg(place, gameTime);
            return true;
        }
        eggStalls = true;
        return false;
    }

    /** Writes each new whole percent of the incubation into the egg on the bed. */
    private void writePercent(int place) {
        ItemStack stack = eggStack(place);
        IncubateTask task = incubations[place];
        int percent =
                IncubatorRules.percent(task.progressTicks(), task.currentRunTimeTicks());
        if (percent <= Math.round(shareOf(stack) * FULL_PERCENT)) {
            return;
        }
        DinoData genome = DinoData.fromStack(stack);
        genome.setIncubationProgress(percent / FULL_PERCENT);
        writeTicksLeft(place, genome);
        setChanged();
    }

    /** Saves the genome with the time left of the run into the egg on the bed. */
    private void writeTicksLeft(int place, DinoData genome) {
        IncubateTask task = incubations[place];
        genome.setIncubationTimeLeft(task.currentRunTimeTicks() - task.progressTicks());
        ItemStack stack = eggStack(place);
        genome.saveTo(stack);
        // Still the same egg: the next slot change must not start its task again.
        known[place] = stack.copy();
    }

    /** An egg that stalls is counted and an arm that moves is ended also when no task runs. */
    @Override
    protected boolean needsTick(long gameTime) {
        return eggStalls || !arm.atRest();
    }

    @Override
    protected int findIssues() {
        int unincubated = 0;
        int incubated = 0;
        int dead = 0;
        boolean taskRuns = false;
        for (int place = 0; place < EGG_PLACES; place++) {
            taskRuns |= incubations[place].running();
            switch (bed[place].kind) {
                case INCUBATING -> unincubated++;
                case READY -> incubated++;
                case DEAD -> dead++;
                case NONE -> {}
            }
        }
        int plantInSlot = getItem(SLOT_PLANT_MATTER).getCount();
        facts = new IncubatorFacts(unincubated, incubated, dead, taskRuns, gauge, plantInSlot);
        return IncubatorRules.issueBits(facts);
    }

    // The sounds.

    /** Plays a state event at the master and counts it for the server GameTests. */
    @Override
    protected void playStateSound(@Nullable Supplier<SoundEvent> event) {
        if (replaying()) {
            return;
        }
        super.playStateSound(event);
        if (event != null && level instanceof ServerLevel) {
            playedSounds.addTo(event.get().location(), 1);
        }
    }

    /** Returns the number of start events that this Incubator played. */
    public int startSounds() {
        return playedSounds.getInt(IncubatorSounds.START_ID);
    }

    /** Returns the server's hum event count. Only the client should play the loop. */
    public int humSounds() {
        return playedSounds.getInt(IncubatorSounds.HUM_ID);
    }

    /** Returns the number of placed egg events that this Incubator played. */
    public int eggPlacedSounds() {
        return playedSounds.getInt(IncubatorSounds.EGG_PLACED_ID);
    }

    /** Returns the number of ready egg events that this Incubator played. */
    public int eggDoneSounds() {
        return playedSounds.getInt(IncubatorSounds.EGG_DONE_ID);
    }

    /** Returns the number of dead egg events that this Incubator played. */
    public int eggDiesSounds() {
        return playedSounds.getInt(IncubatorSounds.EGG_DIES_ID);
    }

    /**
     * Returns how often this Incubator played one of the four events of its arm.
     *
     * @param event the id of the event in {@link IncubatorSounds}
     */
    public int armSounds(Identifier event) {
        return playedSounds.getInt(event);
    }

    /** Returns the number of lid opening events that this Incubator played. */
    public int lidOpenSounds() {
        return playedSounds.getInt(IncubatorSounds.LID_OPEN_ID);
    }

    /** Returns the number of lid closing events that this Incubator played. */
    public int lidCloseSounds() {
        return playedSounds.getInt(IncubatorSounds.LID_CLOSE_ID);
    }

    /** Returns the number of power-down events that this Incubator played. */
    public int powerDownSounds() {
        return playedSounds.getInt(IncubatorSounds.POWER_DOWN_ID);
    }

    // The look.

    /** The power-down sound plays on each fall of the power flag. */
    @Override
    protected boolean hasScreens() {
        return true;
    }

    /** The renderer always draws the Incubator: the model does not fit one block model. */
    @Override
    protected boolean hasStaticModel() {
        return false;
    }

    /** The lamp lights the world while the finished machine has power, also with no egg. */
    @Override
    protected BlockState adjustLook(BlockState look) {
        int light =
                isAssembled() && isPowered() ? NublarConfig.incubationLightLevel(lampTier()) : 0;
        return look.setValue(IncubatorBlock.LIGHT, light);
    }

    @Override
    protected boolean takesDye() {
        return true;
    }

    @Override
    protected MachineDye.Zone dyeZone(Vec3 local) {
        return IncubatorMachine.isGlass(local) ? MachineDye.Zone.GLASS : MachineDye.Zone.BODY;
    }

    // The save and the sync.

    @Override
    protected void saveMachine(ValueOutput output) {
        SaveVersion.write(output);
        CompoundTag added = added();
        added.putInt(GAUGE, gauge);
        added.remove(OLD_DRAIN);
        added.putInt(DRAIN_MILLI, drain);
        added.putInt(RUN_TICKS, runTicks);
        ListTag eggs = new ListTag();
        for (int place = 0; place < EGG_PLACES; place++) {
            if (bed[place].kind != EggKind.NONE) {
                eggs.add(saveEgg(place));
            }
        }
        added.put(EGGS, eggs);
        added.store(ARM, ArmEvent.CODEC, arm.event());
        added.putBoolean(LID_UP, lid.up());
        dye().save(added);
    }

    private CompoundTag saveEgg(int place) {
        BedEgg egg = bed[place];
        CompoundTag tag = new CompoundTag();
        tag.putInt(SLOT, SLOT_FIRST_EGG + place);
        tag.storeNullable(SPOT, EggSpot.CODEC, egg.spot);
        tag.storeNullable(SPECIES, BuiltInRegistries.ENTITY_TYPE.byNameCodec(), egg.species);
        if (egg.plain && egg.kind == EggKind.DEAD) {
            // The Cracked Artificial Egg in the slot does not say it.
            tag.putBoolean(PLAIN, true);
        }
        tag.putFloat(SPIN, egg.spin);
        tag.putInt(TURN_WAIT, egg.turnWait);
        tag.putInt(STALL, egg.stall);
        return tag;
    }

    @Override
    protected void loadMachine(ValueInput input) {
        CompoundTag added = added();
        gauge = Math.max(0, added.getIntOr(GAUGE, 0));
        bedded = gauge > 0;
        int oldDrain = Math.clamp(added.getIntOr(OLD_DRAIN, 0), 0, DRAIN_PER_UNIT / MILLI - 1);
        drain = Math.clamp(added.getIntOr(DRAIN_MILLI, oldDrain * MILLI), 0, MAX_DRAIN);
        runTicks = Math.max(0, added.getIntOr(RUN_TICKS, 0));
        setDye(MachineDye.load(added));
        for (int place = 0; place < EGG_PLACES; place++) {
            readStack(place);
        }
        ListTag eggs = added.getListOrEmpty(EGGS);
        for (int i = 0; i < eggs.size(); i++) {
            loadEgg(eggs.getCompoundOrEmpty(i));
        }
        arm.load(added.read(ARM, ArmEvent.CODEC).orElse(ArmEvent.AT_REST));
        lid = LidLift.settled(added.getBooleanOr(LID_UP, false));
        lidReady = false;
        advancedPlaces = 0;
        lastRulesGameTime = NEVER;
        eggStalls = false;
        rolls = NO_ROLLS;
        nextRoll = 0;
    }

    private void loadEgg(CompoundTag tag) {
        int place = tag.getIntOr(SLOT, NO_PLACE) - SLOT_FIRST_EGG;
        if (place < 0 || place >= EGG_PLACES || bed[place].kind == EggKind.NONE) {
            return;
        }
        BedEgg egg = bed[place];
        egg.spot = tag.read(SPOT, EggSpot.CODEC).orElse(null);
        egg.species =
                tag.read(SPECIES, BuiltInRegistries.ENTITY_TYPE.byNameCodec()).orElse(egg.species);
        egg.plain |= tag.getBooleanOr(PLAIN, false);
        egg.spin = tag.getFloatOr(SPIN, 0);
        egg.turnWait = Math.max(0, tag.getIntOr(TURN_WAIT, 0));
        egg.stall = Math.max(0, tag.getIntOr(STALL, 0));
    }

    /** Sends what shows of each egg: no stack and no genome, which every player near could read. */
    @Override
    protected void writeSync(ValueOutput output) {
        super.writeSync(output);
        output.putBoolean(BEDDED, bedded);
        output.store(ARM, ArmEvent.CODEC, arm.event());
        output.store(LID, LidLift.CODEC, lid);
        if (heldAt() != NO_CLOCK) {
            output.putLong(POSE_HELD_AT, heldAt());
        }
        ValueOutput.ValueOutputList eggs = output.childrenList(EGGS);
        for (int place = 0; place < EGG_PLACES; place++) {
            BedEgg egg = bed[place];
            if (egg.kind != EggKind.NONE) {
                ValueOutput child = eggs.addChild();
                child.putInt(SLOT, SLOT_FIRST_EGG + place);
                child.putInt(KIND, egg.kind.id());
                child.storeNullable(SPOT, EggSpot.CODEC, egg.spot);
                child.storeNullable(
                        SPECIES, BuiltInRegistries.ENTITY_TYPE.byNameCodec(), egg.species);
                child.putBoolean(PLAIN, egg.plain);
                child.putFloat(SPIN, egg.spin);
                child.putInt(NUMBER, egg.number);
            }
        }
    }

    @Override
    protected void readSync(ValueInput input) {
        super.readSync(input);
        bedded = input.getBooleanOr(BEDDED, false);
        arm.load(input.read(ARM, ArmEvent.CODEC).orElse(ArmEvent.AT_REST));
        lid = input.read(LID, LidLift.CODEC).orElse(LidLift.DOWN);
        syncedPoseHeldAt = input.getLongOr(POSE_HELD_AT, NO_CLOCK);
        for (BedEgg egg : bed) {
            egg.clear();
        }
        for (ValueInput child : input.childrenListOrEmpty(EGGS)) {
            int place = child.getIntOr(SLOT, NO_PLACE) - SLOT_FIRST_EGG;
            if (place >= 0 && place < EGG_PLACES) {
                BedEgg egg = bed[place];
                egg.kind = EggKind.byId(child.getIntOr(KIND, 0));
                egg.spot = child.read(SPOT, EggSpot.CODEC).orElse(null);
                egg.species =
                        child.read(SPECIES, BuiltInRegistries.ENTITY_TYPE.byNameCodec())
                                .orElse(null);
                egg.plain = child.getBooleanOr(PLAIN, false);
                egg.spin = child.getFloatOr(SPIN, 0);
                egg.number = child.getIntOr(NUMBER, 0);
            }
        }
    }
}
