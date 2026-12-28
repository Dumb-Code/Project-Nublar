package net.dumbcode.projectnublar.block.entity;

import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_BONE_MEAL;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_EGG_OUTPUT;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE_OUTPUT;

import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.Blend;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.printer.rule.PrintFacts;
import net.dumbcode.projectnublar.printer.rule.PrintFacts.EggOutput;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.dumbcode.projectnublar.printer.rule.PrintState;
import net.dumbcode.projectnublar.printer.rule.PrinterPose;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The master of a two-cell Egg Printer. Only the server owns the ingredients and the roll. */
public final class EggPrinterBlockEntity extends MachineBlockEntity {
    private static final String GAUGE = "bone_meal";
    private static final String SHOW = "egg_show";
    private static final String SPECIES = "egg_species";
    private static final String PLATFORM = "platform";
    private static final String NEEDLE = "needle";
    private static final String LID = "lid";
    private static final int SHELL_BITS = 12;
    private static final double BURST_HEIGHT = 0.4;
    private static final double SHELL_SPREAD = 0.1;
    private static final double SHELL_SPEED = 0.05;
    private static final float BREAK_VOLUME = 0.7F;
    private static final float[] NO_ROLLS = new float[0];

    private final PrintTask task = new PrintTask(this);
    private int gauge;
    private PrintFacts checked = new PrintFacts(false, 0, 0, 1, EggOutput.EMPTY, true);
    private ItemStack runSyringe = ItemStack.EMPTY;
    private boolean outputOccupied;
    private float[] rolls = NO_ROLLS;
    private int nextRoll;

    private boolean poseReady;
    private RunClock lastClock = RunClock.STOPPED;
    private EggShow show = EggShow.NONE;
    private @Nullable EntityType<?> species;
    private Blend platform = Blend.REST;
    private Blend lastPlatform = Blend.REST;
    private @Nullable Blend platformBeforePickup;
    private Blend needle = Blend.REST;
    private Blend lid = Blend.REST;

    // GameTests count events sent by this server instance, including events with no file.
    private int startSounds;
    private int printSounds;
    private int finishedSounds;
    private int eggBreakSounds;
    private int lidOpenSounds;
    private int lidCloseSounds;
    private int powerDownSounds;

    /** Creates the master at its block position. */
    public EggPrinterBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.EGG_PRINTER.masterType().get(), pos, state, EggPrinterMachine.DEFINITION);
    }

    @Override
    protected EggPrinterMenu createMenu(int containerId, Inventory inventory) {
        return new EggPrinterMenu(containerId, inventory, this);
    }

    @Override
    protected List<MachineTask> createTasks() {
        return List.of(task);
    }

    /** Returns the server's gauge level in units of bone meal. */
    public int boneMeal() {
        return gauge;
    }

    /** Reads power at the time of the menu update, after the framework has tried to pay. */
    public PrintState printState() {
        return PrintRules.state(isDark(), task.running() && live(), checked);
    }

    @Override
    public int powerDraw() {
        if (!task.running()) {
            return 0;
        }
        return drawAt(tier(EggPrinterMachine.CHIP_UPGRADE));
    }

    /** An idle printer has power when it can pay one tick with no chip, by its own config key. */
    @Override
    protected int baseDraw() {
        return drawAt(0);
    }

    private int drawAt(int chipTier) {
        return limitedDraw(NublarConfig.printerDrawFePerTick(chipTier));
    }

    @Override
    protected void prepareInputs() {
        // A transfer can put the egg back only until this work tick begins.
        platformBeforePickup = null;
        int taken = PrintRules.intake(boneMealInSlot(), gauge);
        if (taken > 0) {
            gauge += taken;
            removeItem(SLOT_BONE_MEAL, taken);
        }
    }

    private int boneMealInSlot() {
        ItemStack stack = getItem(SLOT_BONE_MEAL);
        return stack.is(TagInit.BONE_MATTER) ? stack.getCount() : 0;
    }

    /** Accepts only an embryo syringe whose base is a registered dinosaur. */
    public static boolean takesSyringe(ItemStack stack) {
        if (!stack.is(ItemInit.SYRINGE.get())) {
            return false;
        }
        DinoData genome = stack.get(DataComponentInit.DINO_DATA.get());
        return genome != null && genome.getBaseDino() != null
                && EntityInit.dinosaurTypes().contains(genome.getBaseDino());
    }

    private boolean hasRoomForEmptySyringe() {
        ItemStack syringeOutput = getItem(SLOT_SYRINGE_OUTPUT);
        return syringeOutput.isEmpty()
                || (syringeOutput.is(ItemInit.SYRINGE.get())
                        && syringeOutput.getComponentsPatch().isEmpty()
                        && syringeOutput.getCount() < syringeOutput.getMaxStackSize());
    }

    private EggOutput output() {
        ItemStack egg = getItem(SLOT_EGG_OUTPUT);
        if (egg.isEmpty()) {
            return EggOutput.EMPTY;
        }
        return egg.is(ItemInit.UNINCUBATED_EGG.get()) ? EggOutput.EGG : EggOutput.OTHER;
    }

    // canRun also runs outside a rules check, for the finish command. Keep it read-only.
    PrintFacts facts(int cost) {
        return facts(gauge, boneMealInSlot(), cost);
    }

    private PrintFacts facts(int stored, int meal, int cost) {
        boolean syringe = takesSyringe(getItem(SLOT_SYRINGE));
        EggOutput egg = output();
        boolean room = hasRoomForEmptySyringe();
        if (checked.hasSyringe() == syringe && checked.gauge() == stored
                && checked.boneMealInSlot() == meal && checked.perEgg() == cost
                && checked.eggOutput() == egg && checked.syringeOutputHasRoom() == room) {
            return checked;
        }
        return new PrintFacts(syringe, stored, meal, cost, egg, room);
    }

    void refreshFacts(int cost) {
        checked = facts(cost);
    }

    @Override
    protected int findIssues() {
        refreshFacts(NublarConfig.printerBoneMealPerEgg());
        return PrintRules.issueBits(checked);
    }

    /** Supplies the next GameTest rolls in order. Gameplay resumes with the level's random. */
    public void queueRolls(float[] rolls) {
        this.rolls = rolls.clone();
        nextRoll = 0;
    }

    private float roll(ServerLevel server) {
        if (nextRoll == rolls.length) {
            return server.getRandom().nextFloat();
        }
        float value = rolls[nextRoll++];
        if (nextRoll == rolls.length) {
            rolls = NO_ROLLS;
            nextRoll = 0;
        }
        return value;
    }

    boolean finishPrint(int cost) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        ItemStack syringe = getItem(SLOT_SYRINGE);
        boolean failed = PrintRules.fails(roll(server), NublarConfig.printerBreakChance(),
                tier(EggPrinterMachine.SENSOR_UPGRADE) > 0);
        if (failed) {
            breakEgg(server, syringe);
            setItem(SLOT_EGG_OUTPUT, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
        } else {
            gauge -= cost;
            setItem(SLOT_EGG_OUTPUT, unincubatedEgg(syringe));
        }
        removeItem(SLOT_SYRINGE, 1);
        ItemStack returned = getItem(SLOT_SYRINGE_OUTPUT);
        if (returned.isEmpty()) {
            setItem(SLOT_SYRINGE_OUTPUT, new ItemStack(ItemInit.SYRINGE.get()));
        } else {
            returned.grow(1);
            setChanged();
        }
        return !failed;
    }

    private static ItemStack unincubatedEgg(ItemStack syringe) {
        DinoData genome = DinoData.fromStack(syringe);
        genome.setIncubationProgress(0);
        ItemStack egg = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        genome.saveTo(egg);
        HiddenColours.carry(syringe, egg);
        return egg;
    }

    /** Shows and plays the break. The roll and the Cracked Artificial Egg are not its work. */
    private void breakEgg(ServerLevel server, ItemStack syringe) {
        if (replaying()) {
            return;
        }
        var bits = PlacedEggEntity.shellBits(speciesOf(syringe));
        var side = getBlockState().getValue(MachineBlock.FACING).getCounterClockWise();
        double x = worldPosition.getX() + 0.5 + side.getStepX() * 0.5;
        double y = worldPosition.getY() + BURST_HEIGHT;
        double z = worldPosition.getZ() + 0.5 + side.getStepZ() * 0.5;
        server.sendParticles(bits, x, y, z, SHELL_BITS, SHELL_SPREAD, SHELL_SPREAD, SHELL_SPREAD,
                SHELL_SPEED);
        SoundEvent sound = SoundInit.EGG_PRINTER_EGG_BREAK.get();
        server.playSound(null, x, y, z, sound, SoundSource.BLOCKS, BREAK_VOLUME, 1.0F);
        countSound(sound);
    }

    /** Plays a state event at the master and counts it for the server GameTests. */
    @Override
    protected void playStateSound(@Nullable Supplier<SoundEvent> event) {
        if (event == null || replaying() || !(level instanceof ServerLevel)) {
            return;
        }
        super.playStateSound(event);
        countSound(event.get());
    }

    private void countSound(SoundEvent sound) {
        var id = sound.location();
        if (id.equals(EggPrinterSounds.START_ID)) {
            startSounds++;
        } else if (id.equals(EggPrinterSounds.PRINT_ID)) {
            printSounds++;
        } else if (id.equals(EggPrinterSounds.FINISHED_ID)) {
            finishedSounds++;
        } else if (id.equals(EggPrinterSounds.EGG_BREAK_ID)) {
            eggBreakSounds++;
        } else if (id.equals(EggPrinterSounds.LID_OPEN_ID)) {
            lidOpenSounds++;
        } else if (id.equals(EggPrinterSounds.LID_CLOSE_ID)) {
            lidCloseSounds++;
        } else if (id.equals(EggPrinterSounds.POWER_DOWN_ID)) {
            powerDownSounds++;
        }
    }

    /** Returns the number of start events this printer sent. */
    public int startSounds() {
        return startSounds;
    }

    /** Returns the server's print event count. Only the client should play the loop. */
    public int printSounds() {
        return printSounds;
    }

    /** Returns the number of finished events this printer sent. */
    public int finishedSounds() {
        return finishedSounds;
    }

    /** Returns the number of egg break events this printer sent. */
    public int eggBreakSounds() {
        return eggBreakSounds;
    }

    /** Returns the number of lid opening events this printer sent. */
    public int lidOpenSounds() {
        return lidOpenSounds;
    }

    /** Returns the number of lid closing events this printer sent. */
    public int lidCloseSounds() {
        return lidCloseSounds;
    }

    /** Returns the number of power-down events this printer sent. */
    public int powerDownSounds() {
        return powerDownSounds;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ItemStack input = getItem(SLOT_SYRINGE);
        boolean changed = input.isEmpty() != runSyringe.isEmpty()
                || (!input.isEmpty() && !ItemStack.isSameItemSameComponents(input, runSyringe));
        boolean occupied = !getItem(SLOT_EGG_OUTPUT).isEmpty();
        boolean pickup = outputOccupied && !occupied;
        outputOccupied = occupied;
        if (pickup) {
            platformBeforePickup = platform;
        } else if (occupied && platformBeforePickup != null) {
            // A blocked hopper restores the egg in the same transfer.
            platform = platformBeforePickup;
            platformBeforePickup = null;
        }
        if (changed) {
            runSyringe = input.copy();
        }
        if (pickup || changed) {
            // Consuming the last syringe happens after the output fills, at zero progress.
            if (pickup || task.progressTicks() > 0 || (!occupied && lastClock.running())) {
                resetPlatform(ruleTime(), occupied || readyAfterIntake());
            }
            task.restartPrint();
        }
    }

    @Override
    protected void slotsReplaced() {
        runSyringe = getItem(SLOT_SYRINGE).copy();
        outputOccupied = !getItem(SLOT_EGG_OUTPUT).isEmpty();
    }

    /** The gauge. */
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
    }

    // A hopper can take the egg before the next work tick refills the gauge.
    private boolean readyAfterIntake() {
        int meal = boneMealInSlot();
        int taken = PrintRules.intake(meal, gauge);
        return PrintRules.canRun(facts(gauge + taken, meal - taken,
                NublarConfig.printerBoneMealPerEgg()));
    }

    private void resetPlatform(long now, boolean active) {
        platform = platform.restarted(active, now, drop(now));
    }

    private float drop(long now) {
        float cut = scaledCutPx(show, species, lastClock, now);
        return PrinterPose.dropPx(platform, show, lastClock, cut, now, 0);
    }

    private static float scaledCutPx(EggShow egg, @Nullable EntityType<?> type,
            RunClock clock, long now) {
        if (egg != EggShow.PRINTING) {
            return 0;
        }
        float height = EggModels.heightPx(Dinosaur.serverEggModel(type));
        return PrinterPose.printCutPx(clock, height, now, 0)
                * PrinterPose.eggScale(height, PlacedEggEntity.serverEggScale(type));
    }

    /** Returns the server's model height before the printer scales the egg. */
    public float eggHeightPx() {
        return EggModels.heightPx(Dinosaur.serverEggModel(species));
    }

    /** Returns the platform's synced display kind. */
    public EggShow eggShow() {
        return show;
    }

    /** Returns the base species for a printed egg, or null for a ghost or no egg. */
    public @Nullable EntityType<?> eggSpecies() {
        return species;
    }

    /** Returns the drop transition in model pixels. */
    public Blend platformBlend() {
        return platform;
    }

    /** Returns the transition of the needle's travel. */
    public Blend needleBlend() {
        return needle;
    }

    /** Returns the transition of the lid angle. */
    public Blend lidBlend() {
        return lid;
    }

    private boolean live() {
        // A rejected finish has no output, but running() stays set until the next rules check.
        return getItem(SLOT_EGG_OUTPUT).isEmpty()
                && (task.progressTicks() > 0 || task.running() && PrintRules.canRun(checked));
    }

    /** Only the plain shell with clear glass can use the idle block model. */
    @Override
    protected boolean hasStaticModel() {
        return dye().isNone();
    }

    /** Keeps the renderer through power changes and while a powered print holds progress. */
    @Override
    protected boolean hasScreens() {
        return true;
    }

    @Override
    protected boolean holdsPose() {
        if (isDark()) {
            return show == EggShow.READY || task.progressTicks() > 0;
        }
        return outputOccupied || (live() && !lastClock.running());
    }

    @Override
    protected boolean poseMoves(long now) {
        return platform.moving(now) || needle.moving(now) || lid.moving(now);
    }

    @Override
    protected void beforeEdges(long now) {
        if (checked.perEgg() != NublarConfig.printerBoneMealPerEgg()) {
            // A config reload changed the cost: a run that cannot pay it pauses with its progress.
            markRulesDirty();
        }
        if (!replaying()) {
            // This is look, which the first live tick after a replay settles.
            movePose(now);
        }
    }

    @Override
    protected void poseInWait(long now) {
        movePose(now);
    }

    private void movePose(long now) {
        RunClock clock = clock(EggPrinterMachine.PRINT_TASK);
        boolean printing = live();
        EggShow next = display(printing);
        EntityType<?> type = switch (next) {
            case READY -> speciesOf(getItem(SLOT_EGG_OUTPUT));
            case PRINTING -> speciesOf(getItem(SLOT_SYRINGE));
            case NONE, GHOST -> null;
        };
        boolean down = printing || outputOccupied;
        boolean open = screenOpen() || next == EggShow.READY;
        if (!poseReady) {
            // A newly placed printer can already have inputs on its first work tick.
            if (printing && clock.ticksAtEdge() == (clock.running() ? 1 : 0)) {
                platform = Blend.REST.flipped(true, now, 0);
                needle = Blend.REST.flipped(true, now, 0);
            } else {
                float cut = scaledCutPx(next, type, clock, now);
                platform = Blend.settled(down, PrinterPose.platformTargetPx(down, next, cut));
                needle = Blend.settled(printing, printing ? 1 : 0);
            }
            lid = Blend.settled(open, open ? PrinterPose.LID_OPEN_DEGREES : 0);
            poseReady = true;
            markSyncDue();
        } else if (!platform.equals(lastPlatform) || platform.active() != down
                || needle.active() != printing || lid.active() != open || show != next
                || species != type) {
            if (show == EggShow.PRINTING && outputOccupied) {
                // The task has reset its clock. Start from the last layer of the old species.
                float height = eggHeightPx();
                float full = height
                        * PrinterPose.eggScale(height, PlacedEggEntity.serverEggScale(species));
                platform = platform.restarted(true, now,
                        PrinterPose.platformTargetPx(true, EggShow.PRINTING, full));
            } else if (platform.active() != down) {
                platform = platform.flipped(down, now, drop(now));
            }
            needle = needle.flipped(printing, now, needle.value(needle.active() ? 1 : 0, now, 0));
            if (lid.active() != open) {
                float angle = lid.value(lid.active() ? PrinterPose.LID_OPEN_DEGREES : 0, now, 0);
                lid = lid.flipped(open, now, angle);
                playStateSound(open ? SoundInit.EGG_PRINTER_LID_OPEN
                        : SoundInit.EGG_PRINTER_LID_CLOSE);
            }
            markSyncDue();
        }
        lastPlatform = platform;
        lastClock = clock;
        show = next;
        species = type;
    }

    @Override
    protected void afterReplay(ServerLevel level) {
        poseReady = false;
    }

    private EggShow display(boolean printing) {
        if (!isAssembled()) {
            return EggShow.NONE;
        }
        return switch (output()) {
            case EMPTY -> printing ? EggShow.PRINTING : EggShow.GHOST;
            case EGG -> EggShow.READY;
            case OTHER -> EggShow.NONE;
        };
    }

    private static @Nullable EntityType<?> speciesOf(ItemStack stack) {
        DinoData genome = stack.get(DataComponentInit.DINO_DATA.get());
        return genome == null ? null : genome.getBaseDino();
    }

    @Override
    protected boolean takesDye() {
        return true;
    }

    @Override
    protected MachineDye.Zone dyeZone(Vec3 local) {
        return EggPrinterMachine.isGlass(local) ? MachineDye.Zone.GLASS : MachineDye.Zone.BODY;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server && gauge > 0) {
            Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(),
                    new ItemStack(Items.BONE_MEAL, gauge));
            gauge = 0;
        }
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        added().putInt(GAUGE, gauge);
        dye().save(added());
    }

    @Override
    protected void loadMachine(ValueInput input) {
        gauge = Math.clamp(added().getIntOr(GAUGE, 0), 0, PrintRules.GAUGE_UNITS);
        setDye(MachineDye.load(added()));
        runSyringe = getItem(SLOT_SYRINGE).copy();
        outputOccupied = !getItem(SLOT_EGG_OUTPUT).isEmpty();
        platformBeforePickup = null;
        poseReady = false;
        rolls = NO_ROLLS;
        nextRoll = 0;
    }

    @Override
    protected void writeSync(ValueOutput output) {
        super.writeSync(output);
        output.putInt(SHOW, show.id());
        output.storeNullable(SPECIES, BuiltInRegistries.ENTITY_TYPE.byNameCodec(), species);
        output.store(PLATFORM, Blend.CODEC, platform);
        output.store(NEEDLE, Blend.CODEC, needle);
        output.store(LID, Blend.CODEC, lid);
    }

    @Override
    protected void readSync(ValueInput input) {
        super.readSync(input);
        show = EggShow.byId(input.getIntOr(SHOW, 0));
        species = input.read(SPECIES, BuiltInRegistries.ENTITY_TYPE.byNameCodec()).orElse(null);
        platform = input.read(PLATFORM, Blend.CODEC).orElse(Blend.REST);
        needle = input.read(NEEDLE, Blend.CODEC).orElse(Blend.REST);
        lid = input.read(LID, Blend.CODEC).orElse(Blend.REST);
    }
}
