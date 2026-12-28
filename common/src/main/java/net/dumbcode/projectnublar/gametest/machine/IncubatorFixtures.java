package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.network.c2s.MoveIncubatorEggPacket;
import net.dumbcode.projectnublar.network.c2s.PlaceIncubatorEggPacket;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Placement, eggs, saves and paid work ticks shared by the Incubator's tests on both loaders. */
public final class IncubatorFixtures {
    static final BlockPos MASTER = new BlockPos(5, 1, 5);

    /** A second Incubator with room for a generator between the two. */
    static final BlockPos SECOND = MASTER.east(6);

    /** The pane x of a click on the middle of the bed, 13.53 px in the model. */
    public static final int MID_PX = 58;

    /** The pane y of a click on the middle of the bed, 0 px in the model. */
    public static final int MID_PY = 60;

    /** A pane x whose egg stands clear of the one in the middle, 18.59 px in the model. */
    public static final int RIGHT_PX = 100;

    /** The run times of the base lamp and of the hot bulb, in ticks. */
    static final int BASE_RUN = 36_000;

    static final int HOT_RUN = 18_000;

    /** A quarter of an incubation with the base lamp. */
    static final int QUARTER = 9000;

    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final String ADDED = "projectnublar";
    private static final String EGGS = "eggs";
    private static final String PROGRESS = "task_progress";
    private static final String SHARE = "incubationProgress";
    private static final String TICKS_LEFT = "incubationTimeLeft";
    private static final int FULL_BUFFER = 1000;
    private static final double DROP_RADIUS = 3;

    private static final int[] nineShapes = {
        EggShapes.ROUND,
        EggShapes.TALL_3,
        EggShapes.NORMAL,
        EggShapes.VELOCIRAPTOR,
        EggShapes.TYRANNOSAURUS,
        EggShapes.ROUND,
        EggShapes.TALL_3,
        EggShapes.NORMAL,
        EggShapes.VELOCIRAPTOR
    };

    /** The model x and z, the pitch and the yaw offset of each egg of the mixed nine. */
    private static final float[][] nineSpots = {
        {8.5F, -6.5F, 80, 0},
        {8.5F, 0, 80, 0},
        {8.5F, 6.5F, 80, 0},
        {13.5F, -6.5F, 80, 60},
        {13.5F, 0, 80, 0},
        {13.5F, 6.5F, 80, -45},
        {18.5F, -6.5F, 70, 45},
        {18.5F, 0, 80, 0},
        {18.5F, 6.5F, 70, -45}
    };

    private IncubatorFixtures() {
        throw new AssertionError("No instances");
    }

    // The machine.

    /** Places the assembled item, facing north, with its full charge and no upgrades. */
    public static IncubatorBlockEntity place(GameTestHelper helper, BlockPos master) {
        return creative(helper, master, BlockInit.INCUBATOR.assembledItem().get(), 0);
    }

    static IncubatorBlockEntity creative(
            GameTestHelper helper, BlockPos master, Item item, float yaw) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setYRot(yaw);
        player.setItemInHand(HAND, new ItemStack(item));
        use(helper, player, master.below(), Direction.UP);
        return helper.getBlockEntity(master, IncubatorBlockEntity.class);
    }

    /** Places the four cells in a server world, facing north, with an empty buffer. */
    public static IncubatorBlockEntity place(ServerLevel level, BlockPos master) {
        var registration = BlockInit.INCUBATOR;
        var state =
                registration
                        .block()
                        .get()
                        .defaultBlockState()
                        .setValue(MachineBlock.FACING, Direction.NORTH)
                        .setValue(MachineBlock.PARTS, registration.definition().fullPartsMask());
        level.setBlockAndUpdate(master, state);
        for (int cell = 1; cell < registration.definition().cellCount(); cell++) {
            placePartCell(level, master, cell);
        }
        return (IncubatorBlockEntity) level.getBlockEntity(master);
    }

    /** Places the far cell of a north-facing Incubator alone, for a master that comes later. */
    public static void placeFarCell(ServerLevel level, BlockPos master) {
        for (int cell = 1; cell < BlockInit.INCUBATOR.definition().cellCount(); cell++) {
            if (cell(master, cell).equals(farCell(master))) {
                placePartCell(level, master, cell);
            }
        }
    }

    private static void placePartCell(ServerLevel level, BlockPos master, int cell) {
        level.setBlockAndUpdate(
                cell(master, cell),
                BlockInit.INCUBATOR
                        .partBlock()
                        .get()
                        .defaultBlockState()
                        .setValue(MachinePartBlock.FACING, Direction.NORTH)
                        .setValue(MachinePartBlock.CELL, cell));
    }

    /** Returns the Incubator's master block. */
    public static Block block() {
        return BlockInit.INCUBATOR.block().get();
    }

    /** Returns the position of a cell of a north-facing Incubator; cell 0 is the master. */
    public static BlockPos cell(BlockPos master, int cell) {
        var offset = BlockInit.INCUBATOR.definition().cellOffset(cell);
        return master.offset(-offset.getX(), offset.getY(), offset.getZ());
    }

    /** Returns the cell that lies farthest from the master: the upper one of the other column. */
    public static BlockPos farCell(BlockPos master) {
        return master.above().west();
    }

    /** Uses one part item as a player who builds, and leaves what is left in the hand. */
    static void usePart(GameTestHelper helper, Player player, BlockPos master, int part) {
        player.setYRot(0);
        player.setItemInHand(HAND, new ItemStack(BlockInit.INCUBATOR.partItems().get(part).get()));
        use(helper, player, part == 0 ? master.below() : master, Direction.UP);
    }

    /** Builds the first parts in their order. */
    static IncubatorBlockEntity build(GameTestHelper helper, BlockPos master, int parts) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int part = 0; part < parts; part++) {
            usePart(helper, player, master, part);
        }
        var incubator = helper.getBlockEntity(master, IncubatorBlockEntity.class);
        helper.assertValueEqual(incubator.partsMask(), (1 << parts) - 1, "parts");
        return incubator;
    }

    /** Places an Incubator whose charge never ends. */
    static IncubatorBlockEntity powered(GameTestHelper helper, BlockPos master) {
        var incubator = place(helper, master);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, master);
        return incubator;
    }

    // The eggs.

    /** Returns one printed Tyrannosaurus egg with a clean genome. */
    public static ItemStack rexEgg() {
        return IncubatorMachine.unincubatedEgg(EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** Returns a Tyrannosaurus egg that has a share of its incubation behind it. */
    public static ItemStack rexEgg(GameTestHelper helper, double share) {
        ItemStack egg = rexEgg();
        CompoundTag genome = genome(helper, egg);
        genome.putDouble(SHARE, share);
        setGenome(egg, genome);
        return egg;
    }

    /** Returns a copy of each egg with a genome in the Eggs tab, as a creative player takes it. */
    public static List<ItemStack> tabEggs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CreativeModeTab tab = CreativeTabInit.EGG_TAB.get();
        tab.buildContents(
                new CreativeModeTab.ItemDisplayParameters(
                        level.enabledFeatures(), false, level.registryAccess()));
        return tab.getDisplayItems().stream()
                .filter(stack -> stack.has(DataComponentInit.DINO_DATA.get()))
                .map(ItemStack::copy)
                .toList();
    }

    // The component's codec gives the test an independent copy of every saved genome field.
    static CompoundTag genome(GameTestHelper helper, ItemStack stack) {
        TypedDataComponent<?> component = stack.getTyped(DataComponentInit.DINO_DATA.get());
        helper.assertTrue(component != null, "no genome on " + stack);
        return component.encodeValue(NbtOps.INSTANCE).getOrThrow().asCompound().orElseThrow();
    }

    /** Returns the genome with no progress of an incubation. */
    static CompoundTag genomeAlone(GameTestHelper helper, ItemStack stack) {
        CompoundTag genome = genome(helper, stack);
        genome.remove(SHARE);
        genome.remove(TICKS_LEFT);
        return genome;
    }

    static void setGenome(ItemStack stack, CompoundTag genome) {
        load(stack, DataComponentInit.DINO_DATA.get(), genome);
    }

    private static <T> void load(ItemStack stack, DataComponentType<T> type, CompoundTag tag) {
        stack.set(type, type.codecOrThrow().parse(NbtOps.INSTANCE, tag).getOrThrow());
    }

    /** Returns the share of its incubation that the egg item holds, from 0 to 1. */
    public static double share(GameTestHelper helper, ItemStack egg) {
        return genome(helper, egg).getDoubleOr(SHARE, -1);
    }

    /** Checks the item, the count and the percent of an egg item. */
    static void assertEgg(
            GameTestHelper helper, ItemStack stack, int count, double share, String where) {
        MachineFrameworkGameTests.assertStack(
                helper, stack, ItemInit.UNINCUBATED_EGG.get(), count, where);
        helper.assertValueEqual(share(helper, stack), share, "the share of the egg in " + where);
    }

    /** Checks the ticks that the egg item says are left. */
    static void assertTicksLeft(GameTestHelper helper, ItemStack egg, int ticks) {
        helper.assertValueEqual(
                genome(helper, egg).getIntOr(TICKS_LEFT, -1), ticks, "the ticks left of the egg");
    }

    /**
     * Puts one egg on the bed as a player does: with the egg on the cursor and the packet of a
     * click in the pane.
     *
     * @param px the pane x of the marker's centre
     * @param py the pane y of the marker's centre
     * @return the egg place that took it
     */
    public static int putEgg(
            GameTestHelper helper, IncubatorBlockEntity incubator, ItemStack egg, int px, int py) {
        int place = 0;
        while (place < EGG_PLACES - 1 && !incubator.getItem(place).isEmpty()) {
            place++;
        }
        helper.assertTrue(offerEgg(helper, incubator, egg, px, py), "the bed did not take " + egg);
        assertKind(helper, incubator, place, EggKind.INCUBATING);
        return place;
    }

    /** Clicks in the pane with one egg on the cursor and returns whether the bed took the egg. */
    public static boolean offerEgg(
            GameTestHelper helper, IncubatorBlockEntity incubator, ItemStack egg, int px, int py) {
        var player = makeMenuPlayer(helper, masterOf(helper, incubator));
        var menu = open(helper, player, incubator);
        menu.setCarried(egg.copyWithCount(1));
        click(player, menu, px, py);
        boolean taken = menu.getCarried().isEmpty();
        player.closeContainer();
        return taken;
    }

    /** Puts one Tyrannosaurus egg in the middle of the bed. */
    public static void putEgg(GameTestHelper helper, IncubatorBlockEntity incubator) {
        putEgg(helper, incubator, rexEgg(), MID_PX, MID_PY);
    }

    /** Returns the number of places that show an egg. */
    static int eggs(IncubatorBlockEntity incubator) {
        int count = 0;
        for (int place = 0; place < EGG_PLACES; place++) {
            if (incubator.eggKind(place) != EggKind.NONE) {
                count++;
            }
        }
        return count;
    }

    /** Fills the bed with the nine eggs of five models that the fit rule was measured with. */
    public static void fillBed(GameTestHelper helper, IncubatorBlockEntity incubator) {
        fillBed(helper, incubator, EGG_PLACES);
    }

    /** Puts the first eggs of the full bed on it. */
    static void fillBed(GameTestHelper helper, IncubatorBlockEntity incubator, int count) {
        List<EntityType<?>> species =
                List.of(
                        EntityInit.BRACHIOSAURUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.TYRANNOSAURUS_REX.get());
        for (int place = 0; place < count; place++) {
            incubator.setItem(
                    place, IncubatorMachine.unincubatedEgg(species.get(nineShapes[place])));
        }
        setSpots(helper, incubator, count);
        helper.assertValueEqual(eggs(incubator), count, "the eggs of the filled bed");
    }

    /** Lays what the first places hold at the spots of the full bed. */
    static void setSpots(GameTestHelper helper, IncubatorBlockEntity incubator, int count) {
        editSave(
                helper,
                incubator,
                save -> {
                    for (int place = 0; place < count; place++) {
                        egg(helper, save, place).store("spot", EggSpot.CODEC, nineSpot(place));
                    }
                });
    }

    /** Returns the spot of an egg of {@link #fillBed}. */
    static EggSpot nineSpot(int place) {
        float[] spot = nineSpots[place];
        return EggSpot.of(spot[0], spot[1], spot[2], spot[3], nineShapes[place]);
    }

    /** Checks what a place shows. */
    static void assertKind(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place, EggKind kind) {
        helper.assertValueEqual(incubator.eggKind(place), kind, "egg place " + place);
    }

    // The slots and the upgrades.

    static void plantMatter(IncubatorBlockEntity incubator, int count) {
        incubator.setItem(SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, count));
    }

    /** Puts leaves in the slot and runs the ticks in which all that fit go into the gauge. */
    public static void takeIn(GameTestHelper helper, IncubatorBlockEntity incubator, int count) {
        plantMatter(incubator, count);
        for (int i = 0; i < count; i++) {
            tick(helper, incubator);
        }
    }

    static void bulb(IncubatorBlockEntity incubator, ItemStack bulb) {
        incubator.setItem(SLOT_BULB, bulb.copy());
    }

    /** Puts in the bulb that incubates an egg in 200 ticks. */
    public static void devBulb(IncubatorBlockEntity incubator) {
        bulb(incubator, new ItemStack(ItemInit.DEV_BULB.get()));
    }

    static void container(IncubatorBlockEntity incubator, ItemStack container) {
        incubator.setItem(SLOT_CONTAINER, container.copy());
    }

    /** Returns no bulb and the three survival bulbs, by tier. */
    static List<ItemStack> bulbs() {
        return List.of(
                ItemStack.EMPTY,
                new ItemStack(ItemInit.WARM_BULB.get()),
                new ItemStack(ItemInit.WARMER_BULB.get()),
                new ItemStack(ItemInit.HOT_BULB.get()));
    }

    /** Returns no container and the two containers, by tier. */
    static List<ItemStack> containers() {
        return List.of(
                ItemStack.EMPTY,
                new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()),
                new ItemStack(ItemInit.LARGE_CONTAINER_UPGRADE.get()));
    }

    /** Places an Incubator with one egg, 64 plant matter and a full buffer. */
    static IncubatorBlockEntity ready(GameTestHelper helper, BlockPos master) {
        var incubator = place(helper, master);
        prepare(helper, incubator);
        return incubator;
    }

    /** Gives a placed Incubator one egg, 64 plant matter and a full buffer. */
    public static void prepare(GameTestHelper helper, IncubatorBlockEntity incubator) {
        fillBuffer(incubator);
        takeIn(helper, incubator, 64);
        putEgg(helper, incubator);
    }

    public static void fillBuffer(IncubatorBlockEntity incubator) {
        incubator.getEnergyStorage().setEnergy(FULL_BUFFER);
    }

    static void energy(GameTestHelper helper, IncubatorBlockEntity incubator, int amount) {
        helper.assertValueEqual(incubator.getEnergyStorage().getEnergy(), amount, "buffer FE");
    }

    // The ticks.

    /**
     * Runs one tick of work. The plant matter use, the percent and the stall count once in each
     * game tick, so a test of more than one of them waits for the world's own ticks.
     */
    static void tick(GameTestHelper helper, IncubatorBlockEntity incubator) {
        AllowedTick.allow(incubator, helper.getLevel());
        MachineBlockEntity.serverTick(
                helper.getLevel(), incubator.getBlockPos(), incubator.getBlockState(), incubator);
    }

    /** Runs ticks with a buffer that is empty at each of them. */
    static void ticksWithNoPower(GameTestHelper helper, IncubatorBlockEntity incubator, int ticks) {
        incubator.getEnergyStorage().setEnergy(0);
        for (int i = 0; i < ticks; i++) {
            tick(helper, incubator);
        }
    }

    /** Returns the paid ticks of the egg of a place. */
    public static int progress(IncubatorBlockEntity incubator, int place) {
        return incubator.tasks().get(place).progressTicks();
    }

    /** Fails until the egg of a place has this many paid ticks behind it. */
    static void assertProgress(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place, int ticks) {
        helper.assertValueEqual(progress(incubator, place), ticks, "paid ticks of place " + place);
    }

    /** Ends every incubation on the bed in two ticks of work, with the rules of an end. */
    public static void finish(GameTestHelper helper, IncubatorBlockEntity incubator, int running) {
        fillBuffer(incubator);
        tick(helper, incubator);
        helper.assertValueEqual(incubator.finishRunsNow(), running, "running incubations");
        fillBuffer(incubator);
        tick(helper, incubator);
    }

    /**
     * Incubates an egg at once in a new Incubator, on a roll at which no genome fails, and takes it
     * off the bed.
     */
    public static ItemStack incubate(GameTestHelper helper, BlockPos master, ItemStack egg) {
        var incubator = place(helper, master);
        plantMatter(incubator, 1);
        incubator.queueRolls(new float[] {1});
        int place = putEgg(helper, incubator, egg, MID_PX, MID_PY);
        finish(helper, incubator, 1);
        return incubator.removeItem(place, 1);
    }

    static boolean raised(IncubatorBlockEntity incubator, MachineIssue issue) {
        return (incubator.issueMask() & 1 << issue.bit()) != 0;
    }

    // The save.

    /** Loads the Incubator's save into it again after a change. */
    public static void editSave(
            GameTestHelper helper, IncubatorBlockEntity incubator, Consumer<CompoundTag> change) {
        var registries = helper.getLevel().registryAccess();
        CompoundTag save = incubator.saveWithFullMetadata(registries);
        change.accept(save);
        incubator.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
    }

    /** Sets a number of the Incubator's own block of the save. */
    static void setNumber(
            GameTestHelper helper, IncubatorBlockEntity incubator, String key, int value) {
        editSave(helper, incubator, save -> save.getCompoundOrEmpty(ADDED).putInt(key, value));
    }

    /** Returns a number of the Incubator's own block of the save, or -1. */
    static int number(GameTestHelper helper, IncubatorBlockEntity incubator, String key) {
        return save(helper, incubator).getCompoundOrEmpty(ADDED).getIntOr(key, -1);
    }

    /** Sets the plant matter use so that the next unit goes after this many paid ticks. */
    static void setTicksToUnit(GameTestHelper helper, IncubatorBlockEntity incubator, int ticks) {
        setNumber(helper, incubator, "drain_milli", 1_200_000 - 2000 * ticks);
    }

    /** Sets a count of one egg: {@code stall} or {@code turn_wait}. */
    static void setCount(
            GameTestHelper helper,
            IncubatorBlockEntity incubator,
            int place,
            String key,
            int value) {
        editSave(helper, incubator, save -> egg(helper, save, place).putInt(key, value));
    }

    /** Returns a count of one egg: {@code stall} or {@code turn_wait}. */
    public static int count(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place, String key) {
        return egg(helper, save(helper, incubator), place).getIntOr(key, -1);
    }

    /** Sets the wait for a turn of the eggs in the places 0, 1 and so on, in ticks. */
    public static void setTurnWaits(
            GameTestHelper helper, IncubatorBlockEntity incubator, int... waitTicks) {
        editSave(
                helper,
                incubator,
                save -> {
                    for (int place = 0; place < waitTicks.length; place++) {
                        egg(helper, save, place).putInt("turn_wait", waitTicks[place]);
                    }
                });
    }

    /**
     * Sets the ticks between two turns of an egg, which every Incubator reads. So such a test has a
     * batch of its own, and no other test may get the value. The test sets it after its set-up.
     * Until the reset it only waits and notes what it sees, and it checks its notes after the
     * reset, so no check can fail while the value is set. A wait that never ends runs into the time
     * limit, and just before that the reset comes from here.
     *
     * @return the reset, which puts the value back that was there before
     */
    static Runnable setTurnInterval(GameTestHelper helper, int ticks) {
        ModConfigSpec.IntValue interval =
                NublarConfig.SERVER_SPEC.getValues().get("incubation.arm_turn_interval_ticks");
        int before = interval.getAsInt();
        Runnable reset = () -> interval.set(before);
        interval.set(ticks);
        helper.runBeforeTestEnd(reset);
        return reset;
    }

    /**
     * Changes numbers of the server file as an edit of the file does, runs the checks and puts the
     * old values back, all in this tick. Each change wakes every machine, so such a test has a
     * batch of its own: others count the checks of a machine that sleeps.
     *
     * @param values the new values by their path in the file
     */
    static void withServerValues(Map<String, ? extends Number> values, Runnable checks) {
        List<Runnable> resets = new ArrayList<>();
        try {
            for (var change : values.entrySet()) {
                Object entry = NublarConfig.SERVER_SPEC.getValues().get(change.getKey());
                if (entry instanceof ModConfigSpec.DoubleValue value) {
                    double before = value.getAsDouble();
                    resets.add(() -> value.set(before));
                    value.set(change.getValue().doubleValue());
                } else if (entry instanceof ModConfigSpec.IntValue value) {
                    int before = value.getAsInt();
                    resets.add(() -> value.set(before));
                    value.set(change.getValue().intValue());
                } else {
                    throw new IllegalArgumentException("No number at " + change.getKey());
                }
            }
            RuleReloads.changed();
            checks.run();
        } finally {
            resets.forEach(Runnable::run);
            RuleReloads.changed();
        }
    }

    /** Sets the turn of one egg about its long axis, in degrees. */
    static void setSpin(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place, float degrees) {
        editSave(helper, incubator, save -> egg(helper, save, place).putFloat("spin", degrees));
    }

    /**
     * Returns the draws of one turn of the arm that finds no new direction: the claw has no room at
     * the flattest pitch, which each try asks for.
     *
     * @param quarterTurns the quarter turns about the egg's long axis, 1 to 3
     */
    public static float[] drawsInPlace(int quarterTurns) {
        float[] draws = new float[2 * ArmClearance.RANDOM_TRIES + 1];
        draws[draws.length - 1] = drawOf(quarterTurns);
        return draws;
    }

    /** Returns the draw that gives an egg this many quarter turns, 1 to 3. */
    public static float drawOf(int quarterTurns) {
        return (quarterTurns - 0.5F) / 3;
    }

    /** Lets the arm turn the next eggs in place, each by half a turn about its long axis. */
    public static void halfTurnsInPlace(IncubatorBlockEntity incubator, int turns) {
        float[] one = drawsInPlace(2);
        float[] all = new float[turns * one.length];
        for (int turn = 0; turn < turns; turn++) {
            System.arraycopy(one, 0, all, turn * one.length, one.length);
        }
        incubator.queueArmRolls(all);
    }

    /** Sets the paid ticks of the egg of a place. */
    static void setProgress(
            GameTestHelper helper, IncubatorBlockEntity incubator, int place, int ticks) {
        editSave(helper, incubator, save -> writeProgress(save, place, ticks));
        assertProgress(helper, incubator, place, ticks);
    }

    /** Writes the paid ticks of one place into a save. */
    static void writeProgress(CompoundTag save, int place, int ticks) {
        int[] progress = save.getIntArray(PROGRESS).orElseThrow().clone();
        progress[place] = ticks;
        save.putIntArray(PROGRESS, progress);
    }

    private static CompoundTag save(GameTestHelper helper, IncubatorBlockEntity incubator) {
        return incubator.saveWithFullMetadata(helper.getLevel().registryAccess());
    }

    private static CompoundTag egg(GameTestHelper helper, CompoundTag save, int place) {
        ListTag eggs = save.getCompoundOrEmpty(ADDED).getListOrEmpty(EGGS);
        for (int i = 0; i < eggs.size(); i++) {
            CompoundTag egg = eggs.getCompoundOrEmpty(i);
            if (egg.getIntOr("slot", -1) == place) {
                return egg;
            }
        }
        throw helper.assertionException(
                Component.literal("no saved egg at place " + place + ": " + eggs));
    }

    /** Puts a second block entity, loaded from the save, in the place of the first one. */
    static IncubatorBlockEntity reload(GameTestHelper helper, IncubatorBlockEntity incubator) {
        var copy =
                (IncubatorBlockEntity)
                        BlockEntity.loadStatic(
                                incubator.getBlockPos(),
                                incubator.getBlockState(),
                                save(helper, incubator),
                                helper.getLevel().registryAccess());
        helper.assertTrue(copy != null && copy != incubator, "the Incubator did not reload");
        helper.getLevel().setBlockEntity(copy);
        return copy;
    }

    /** Loads the update tag into a second block entity and checks every field that a client has. */
    public static IncubatorBlockEntity client(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        var copy = new IncubatorBlockEntity(incubator.getBlockPos(), incubator.getBlockState());
        List<Function<MachineBlockEntity, Object>> readers = new ArrayList<>();
        readers.add(MachineBlockEntity::isActive);
        readers.add(MachineBlockEntity::isPowered);
        readers.add(MachineBlockEntity::isDark);
        readers.add(MachineBlockEntity::issueMask);
        readers.add(MachineBlockEntity::screenOpen);
        readers.add(MachineBlockEntity::dye);
        readers.add(machine -> machine.tier(0));
        readers.add(machine -> machine.tier(1));
        readers.add(machine -> ((IncubatorBlockEntity) machine).bedded());
        readers.add(machine -> ((IncubatorBlockEntity) machine).armEvent());
        readers.add(machine -> ((IncubatorBlockEntity) machine).lid());
        readers.add(machine -> ((IncubatorBlockEntity) machine).poseHeldAt());
        readers.add(machine -> ((IncubatorBlockEntity) machine).settlements());
        for (int i = 0; i < EGG_PLACES; i++) {
            int place = i;
            readers.add(machine -> machine.clock(place));
            readers.add(machine -> ((IncubatorBlockEntity) machine).eggKind(place));
            readers.add(machine -> ((IncubatorBlockEntity) machine).eggSpot(place));
            readers.add(machine -> ((IncubatorBlockEntity) machine).eggSpin(place));
            readers.add(machine -> ((IncubatorBlockEntity) machine).eggSpecies(place));
            readers.add(machine -> ((IncubatorBlockEntity) machine).hasPlainShell(place));
            // A client gets no number for a place with no egg.
            readers.add(machine ->
                    ((IncubatorBlockEntity) machine).eggKind(place) == EggKind.NONE
                            ? 0
                            : ((IncubatorBlockEntity) machine).eggNumber(place));
        }
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(helper, incubator, copy, readers);
        return copy;
    }

    // The screen.

    /** Opens the screen at the master with an empty hand. */
    static IncubatorMenu open(
            GameTestHelper helper, ServerPlayer player, IncubatorBlockEntity incubator) {
        return open(helper, player, masterOf(helper, incubator));
    }

    /**
     * Returns the Incubator's master cell in the test's own positions. The game's {@code
     * relativePos} is no inverse of {@code absolutePos}: in a test that is not turned it gives the
     * position on the other side of the test's origin.
     */
    static BlockPos masterOf(GameTestHelper helper, IncubatorBlockEntity incubator) {
        return incubator.getBlockPos().subtract(helper.absolutePos(BlockPos.ZERO));
    }

    static IncubatorMenu open(GameTestHelper helper, ServerPlayer player, BlockPos cell) {
        use(helper, player, cell, Direction.NORTH);
        helper.assertTrue(player.containerMenu instanceof IncubatorMenu, "no Incubator screen");
        return (IncubatorMenu) player.containerMenu;
    }

    /** Sends the packet of a click in the pane. */
    static void click(ServerPlayer player, IncubatorMenu menu, int px, int py) {
        new PlaceIncubatorEggPacket(menu.containerId, px, py).handle(player);
    }

    /** Sends the packet of a drag of the egg that lies there now to another spot. */
    static void drag(ServerPlayer player, IncubatorMenu menu, int place, int px, int py) {
        int eggNumber = menu.incubator().eggNumber(place);
        new MoveIncubatorEggPacket(menu.containerId, place, eggNumber, px, py).handle(player);
    }

    /** Returns how many times the player's client got every slot and the cursor again. */
    static int contentPackets(ServerPlayer player) {
        int count = 0;
        for (var packet : connection(player).sent()) {
            if (packet instanceof ClientboundContainerSetContentPacket) {
                count++;
            }
        }
        return count;
    }

    /** Gives a client menu every reading that the server menu sent. */
    static void sendReadings(ServerPlayer player, IncubatorMenu menu, IncubatorMenu copy) {
        menu.broadcastChanges();
        for (var packet : connection(player).sent()) {
            if (packet instanceof ClientboundContainerSetDataPacket data
                    && data.getContainerId() == menu.containerId) {
                copy.setData(data.getId(), data.getValue());
            }
        }
    }

    private static MachineFrameworkGameTests.RecordingPacketListener connection(
            ServerPlayer player) {
        return (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
    }

    /** Makes a player who watches as a spectator, 2 blocks from the cell. */
    static ServerPlayer spectator(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SPECTATOR);
        new MachineFrameworkGameTests.RecordingPacketListener(
                helper.getLevel().getServer(), player);
        MachineFrameworkGameTests.standAt(
                helper, player, near, MachineFrameworkGameTests.START_BLOCKS);
        return player;
    }

    // The world.

    /**
     * Looks at a point of the Incubator as a player does, with the outline shape, and returns the
     * hit.
     *
     * @param point the point on the surface, in the blocks of a north-facing master
     * @param outward the side of the surface, for a north-facing master
     */
    static BlockHitResult ray(
            GameTestHelper helper,
            IncubatorBlockEntity incubator,
            ServerPlayer player,
            Vec3 point,
            Direction outward) {
        var master = incubator.getBlockPos();
        boolean north = incubator.getBlockState().getValue(MachineBlock.FACING) == Direction.NORTH;
        Vec3 turned = north ? point : new Vec3(1 - point.z, point.y, point.x);
        Direction side =
                north || outward.getAxis() == Direction.Axis.Y ? outward : outward.getClockWise();
        Vec3 face = turned.add(master.getX(), master.getY(), master.getZ());
        var hit =
                helper.getLevel()
                        .clip(
                                new ClipContext(
                                        face.relative(side, 1.5),
                                        face.relative(side, -0.3),
                                        ClipContext.Block.OUTLINE,
                                        ClipContext.Fluid.NONE,
                                        player));
        helper.assertValueEqual(hit.getType(), HitResult.Type.BLOCK, "the ray to " + point);
        helper.assertTrue(
                hit.getLocation().distanceTo(face) < 0.001,
                "the ray to " + face + " hit " + hit.getLocation());
        return hit;
    }

    /** Counts the item entities near a cell by their item. */
    static Map<Item, Integer> drops(GameTestHelper helper, BlockPos master) {
        Map<Item, Integer> found = new HashMap<>();
        for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, master, DROP_RADIUS)) {
            ItemStack stack = entity.getItem();
            found.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        return found;
    }

    /** Returns the one dropped egg near a cell. */
    static ItemStack droppedEgg(GameTestHelper helper, BlockPos near) {
        for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, near, DROP_RADIUS)) {
            if (entity.getItem().is(ItemInit.UNINCUBATED_EGG.get())) {
                return entity.getItem();
            }
        }
        throw helper.assertionException(Component.literal("no dropped egg near " + near));
    }

    /** Checks that the four cells of a broken Incubator are air. */
    static void assertGone(GameTestHelper helper, BlockPos master) {
        for (int cell = 0; cell < 4; cell++) {
            helper.assertTrue(
                    helper.getBlockState(cell(master, cell)).isAir(), "cell " + cell + " left");
        }
    }
}
