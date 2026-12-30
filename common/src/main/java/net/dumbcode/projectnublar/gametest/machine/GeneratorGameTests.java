package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorRules;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests.Pipe;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.MenuTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the Basic Generator and the Creative Generator (F1.11): the burn at furnace rate,
 * the buffer, the save and the sync, the lit state and its light, the on and off switch, the fuel
 * drop and the missing comparator signal. A test that checks what a client shows reads the lines
 * of a second generator that loads the first one's update tag, as a client does. The tests use
 * the herd arena template and {@code minecraft:default}, so machine turbo is off;
 * {@code GameTestInit} registers them, and {@code ModGameTestProvider} writes their test
 * instances.
 *
 * <p>The numbers are the spec's (F1.11 "Power numbers"): 200 FE per burning tick, and one coal
 * burns 1,600 ticks. The tests run with the default config.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 200 for
 * {@code eachgeneratorstateplaysitsownsoundevent} (10 + a stick's 100 + 10 + 2 ticks), 1200 for
 * {@code anoffgeneratorburnsnothing} (10 + 100 + 10 ticks, and the wait for the light engine,
 * which in a full suite can fall more than 100 ticks behind), 130 for
 * {@code anidlegeneratorsendsnoblockupdate} (5 + 100 ticks), 120 for
 * {@code aburninggeneratorpuffssmokeevery40ticks} and {@code anemptygeneratorpuffsnosmoke}
 * (100 ticks), 60 for
 * {@code thegeneratorburnswithafullbufferandnoload} (2 × 20 ticks) and
 * {@code aburninggeneratorislitandgiveslight13} (light spreads a few ticks after the lit
 * state), 20 for the tests that finish in their first tick, and 40 for the others (at most 20
 * ticks).
 */
public final class GeneratorGameTests {
    /** Where the generator stands; nothing next to it takes energy. */
    private static final BlockPos GENERATOR = new BlockPos(3, FLOOR_Y, 3);
    private static final BlockPos ADVANCED_CORE = new BlockPos(8, FLOOR_Y, 8);
    /** The coal in the generator's slot. */
    private static final int COAL = 4;
    /** A full stack of coal: a container with it gives a comparator signal. */
    private static final int FULL_STACK = 64;
    /** The spec's output of a burning Basic Generator. */
    private static final int OUTPUT_FE_PER_TICK = 200;
    /** The furnace burn time of one coal. */
    private static final int COAL_BURN_TICKS = 1600;
    /** The light level of a burning Basic Generator, as a lit furnace's. */
    private static final int LIT_LIGHT = 13;
    /** Ticks before a check of a burning generator. */
    private static final int BURN_TICKS = 20;
    /** Ticks that let a just-placed generator light its fuel. */
    private static final int LIGHT_UP_TICKS = 10;
    /** Ticks over which an idle or switched-off generator must not change. */
    private static final int WATCH_TICKS = 100;
    /**
     * The smoke puffs of a generator that burns through {@link #WATCH_TICKS}: one at once and one
     * each 40 ticks.
     */
    private static final int BURNING_PUFFS_IN_WATCH = 3;
    /** Ticks after a switch in which the generator's next tick has run. */
    private static final int SWITCH_TICKS = 2;
    /** Ticks in which a switched-on Creative Generator fills its buffer. */
    private static final int FILL_TICKS = 2;
    /** Energy in the buffer of the idle generator: not empty and not full. */
    private static final int IDLE_ENERGY_FE = 5000;
    /** Energy above the buffer size in a save, to check the cut on load. */
    private static final int ENERGY_ABOVE_BUFFER_FE = 1000;
    /** The save keys of the fuel and the burn times; the update tag holds none of them. */
    private static final List<String> FUEL_AND_BURN_KEYS =
            List.of("fuel", "burn_ticks_left", "lit_item_burn_ticks", "last_burn_game_time");
    /** The save key of the stored energy. */
    private static final String ENERGY_KEY = "energy";
    /** The save key of the on and off switch. */
    private static final String SWITCHED_OFF_KEY = "switched_off";
    private static final MachineDye RED_FRAME = new MachineDye(DyeColor.RED, null);
    /** The hover line with the state, "Burning" or "Idle". */
    private static final int STATE_LINE = 1;
    /** The Basic Generator's hover line with the stored energy, after the load and fuel lines. */
    private static final int ENERGY_LINE = 4;

    private GeneratorGameTests() {
    }

    /** Checks a hopper that can take the empty bucket from the same slot. */
    public static void aHopperUnderABasicGeneratorWithCoalTakesNothing(GameTestHelper helper) {
        var generator = placeBasic(helper, GENERATOR);
        var hopper = MachineFrameworkGameTests.placeHopper(
                helper, GENERATOR.below(), Direction.EAST);
        generator.setItem(0, new ItemStack(Items.BUCKET));
        takeBucket(helper, generator, hopper);
        hopper.clearContent();

        generator.setItem(0, new ItemStack(Items.COAL, COAL));
        helper.assertFalse(HopperBlockEntity.suckInItems(helper.getLevel(), hopper),
                "the hopper took coal");
        helper.assertTrue(hopper.isEmpty(), "items in the hopper");
        helper.assertValueEqual(generator.countItem(Items.COAL), COAL, "coal left");
        helper.succeed();
    }

    /** Checks the hopper immediately before and after the generator lights the lava. */
    public static void afterALavaBucketBurnedTheHopperTakesTheEmptyBucket(GameTestHelper helper) {
        var generator = placeBasic(helper, GENERATOR);
        var hopper = MachineFrameworkGameTests.placeHopper(
                helper, GENERATOR.below(), Direction.EAST);
        generator.setItem(0, new ItemStack(Items.LAVA_BUCKET));
        helper.assertFalse(HopperBlockEntity.suckInItems(helper.getLevel(), hopper),
                "the hopper took the lava");
        helper.assertTrue(hopper.isEmpty(), "items in the hopper before ignition");
        helper.assertValueEqual(generator.countItem(Items.LAVA_BUCKET), 1, "lava before ignition");

        AllowedTick.allow(generator, helper.getLevel());
        generator.tick(helper.getLevel(), generator.getBlockPos(), generator.getBlockState(),
                generator);
        helper.assertTrue(generator.burnTicksLeft() > 0, "the lava did not light");
        takeBucket(helper, generator, hopper);
        helper.succeed();
    }

    private static void takeBucket(GameTestHelper helper, GeneratorBlockEntity generator,
            HopperBlockEntity hopper) {
        helper.assertValueEqual(generator.countItem(Items.BUCKET), 1, "bucket before pull");
        helper.assertTrue(HopperBlockEntity.suckInItems(helper.getLevel(), hopper),
                "the hopper missed the empty bucket");
        helper.assertValueEqual(hopper.countItem(Items.BUCKET), 1, "bucket in the hopper");
        helper.assertTrue(generator.isEmpty(), "an item stayed in the generator");
    }

    /** Checks fuel at all faces of the Basic Generator and the Advanced Generator's core and part. */
    public static void aPipePutsCoalIntoBothGeneratorsThroughEachSideAndTakesNoneOut(
            GameTestHelper helper, Pipe pipe) {
        var basic = placeBasic(helper, GENERATOR);
        var advanced = placeAdvanced(helper);
        for (Direction side : Direction.values()) {
            checkFuel(helper, pipe, basic, GENERATOR, side);
            checkFuel(helper, pipe, advanced, ADVANCED_CORE, side);
            checkFuel(helper, pipe, advanced, ADVANCED_CORE.above(), side);
        }
        helper.succeed();
    }

    /** Checks that a pipe reaches all four slots and leaves coal in the other slots. */
    public static void fromAAdvancedGeneratorWithCoalAndAnEmptyBucketOnlyTheBucketComesOut(
            GameTestHelper helper, Pipe pipe) {
        var advanced = placeAdvanced(helper);
        for (Direction side : Direction.values()) {
            for (int bucketSlot = 0; bucketSlot < 4; bucketSlot++) {
                checkBucket(helper, pipe, advanced, ADVANCED_CORE, side, bucketSlot);
            }
        }
        helper.succeed();
    }

    /** Checks fuel and empty buckets without a face, including a lookup at a part cell. */
    public static void aPipeWithNoSideFollowsTheSameRule(GameTestHelper helper, Pipe pipe) {
        var basic = placeBasic(helper, GENERATOR);
        checkFuel(helper, pipe, basic, GENERATOR, null);
        basic.setItem(0, new ItemStack(Items.BUCKET));
        helper.assertValueEqual(pipe.move(helper.getLevel(), basic.getBlockPos(),
                new ItemStack(Items.BUCKET), ItemStack.EMPTY, true), 1, "Basic bucket");
        helper.assertTrue(basic.isEmpty(), "the Basic Generator kept the bucket");

        var advanced = placeAdvanced(helper);
        for (BlockPos cell : List.of(ADVANCED_CORE, ADVANCED_CORE.above())) {
            checkFuel(helper, pipe, advanced, cell, null);
            checkBucket(helper, pipe, advanced, cell, null, 3);
        }

        BlockPos creativePos = GENERATOR.east(2);
        helper.setBlock(creativePos, BlockInit.CREATIVE_GENERATOR.get());
        var creative = helper.getBlockEntity(creativePos, GeneratorBlockEntity.class);
        helper.assertValueEqual(pipe.move(helper.getLevel(), creative.getBlockPos(),
                ItemStack.EMPTY, new ItemStack(Items.COAL), true), 0, "Creative fuel");
        helper.assertTrue(creative.isEmpty(), "the Creative Generator took coal");
        helper.succeed();
    }

    private static AdvancedGeneratorBlockEntity placeAdvanced(GameTestHelper helper) {
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, ADVANCED_CORE);
        player.setYRot(Direction.NORTH.toYRot());
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(BlockInit.ADVANCED_GENERATOR.get()));
        var placed = MachineFrameworkGameTests.use(
                helper, player, ADVANCED_CORE.below(), Direction.UP);
        helper.assertTrue(placed.consumesAction(), "could not place the Advanced Generator");
        return helper.getBlockEntity(ADVANCED_CORE, AdvancedGeneratorBlockEntity.class);
    }

    private static void checkFuel(GameTestHelper helper, Pipe pipe, GeneratorBlockEntity generator,
            BlockPos cell, @Nullable Direction side) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(cell);
        String where = " at " + cell + " through " + side;
        var coal = new ItemStack(Items.COAL, COAL);
        helper.assertValueEqual(pipe.move(level, pos, side, ItemStack.EMPTY, coal, true),
                COAL, "coal in" + where);
        helper.assertValueEqual(generator.countItem(Items.COAL), COAL, "inserted coal" + where);
        helper.assertValueEqual(pipe.move(level, pos, side, coal, ItemStack.EMPTY, true),
                0, "coal out" + where);
        helper.assertValueEqual(generator.countItem(Items.COAL), COAL, "coal left" + where);
        generator.clearContent();
        helper.assertValueEqual(pipe.move(level, pos, side, ItemStack.EMPTY,
                new ItemStack(Items.BUCKET), true), 0, "empty bucket in" + where);
        helper.assertTrue(generator.isEmpty(), "non-fuel in the generator" + where);
    }

    private static void checkBucket(GameTestHelper helper, Pipe pipe,
            AdvancedGeneratorBlockEntity advanced, BlockPos cell, @Nullable Direction side,
            int bucketSlot) {
        for (int slot = 0; slot < 4; slot++) {
            advanced.setItem(slot, new ItemStack(slot == bucketSlot ? Items.BUCKET : Items.COAL));
        }
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(cell);
        String where = " at " + cell + " through " + side + ", bucket in slot " + bucketSlot;
        helper.assertValueEqual(pipe.move(level, pos, side, new ItemStack(Items.BUCKET),
                ItemStack.EMPTY, true), 1, "bucket out" + where);
        helper.assertTrue(advanced.getItem(bucketSlot).isEmpty(), "bucket stayed" + where);
        helper.assertValueEqual(pipe.move(level, pos, side, new ItemStack(Items.COAL, 3),
                ItemStack.EMPTY, true), 0, "coal out" + where);
        helper.assertValueEqual(advanced.countItem(Items.COAL), 3, "coal left" + where);
        advanced.clearContent();
    }

    /**
     * One coal in a Basic Generator: the generator lights it at once and burns it for the coal's
     * 1,600 furnace ticks; each burning tick adds 200 FE to the buffer. The test checks the buffer
     * and the burn time left after 20 ticks; it does not wait 1,600 ticks.
     */
    public static void oneCoalBurnsFor1600TicksAt200FePerTick(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL));

        helper.startSequence()
                .thenExecuteAfter(BURN_TICKS, () -> {
                    helper.assertTrue(generator.getItem(0).isEmpty(),
                            "the coal is still in the slot: " + generator.getItem(0));
                    helper.assertValueEqual(generator.litItemBurnTicks(), COAL_BURN_TICKS,
                            "the burn time of the lit coal");
                    int burned = COAL_BURN_TICKS - generator.burnTicksLeft();
                    helper.assertTrue(Math.abs(burned - BURN_TICKS) <= 1,
                            "the coal burned " + burned + " ticks in " + BURN_TICKS);
                    helper.assertValueEqual(generator.buffer().getEnergy(),
                            burned * OUTPUT_FE_PER_TICK,
                            "the buffer after " + burned + " burning ticks");
                })
                .thenSucceed();
    }

    /**
     * A Basic Generator with coal, a full buffer and no load still burns: the coal count falls,
     * the buffer stays full, and a client shows "Burning" and the full buffer, also 20 ticks
     * later.
     */
    public static void theGeneratorBurnsWithAFullBufferAndNoLoad(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL, COAL));
        EnergyStorage storage = generator.buffer();
        storage.setEnergy(storage.getCapacity());

        Runnable burnsFull = () -> {
            helper.assertValueEqual(generator.getItem(0).getCount(), COAL - 1,
                    "the coal left with a full buffer");
            helper.assertTrue(generator.burnTicksLeft() > 0
                            && generator.burnTicksLeft() < COAL_BURN_TICKS,
                    "the lit coal has " + generator.burnTicksLeft() + " burn ticks left");
            helper.assertValueEqual(storage.getEnergy(), storage.getCapacity(),
                    "the buffer of a generator with no load");
            assertClientLines(helper, generator, GeneratorBlockEntity.BURNING_KEY,
                    storage.getCapacity());
        };
        helper.startSequence()
                .thenExecuteAfter(BURN_TICKS, burnsFull)
                .thenExecuteAfter(BURN_TICKS, burnsFull)
                .thenSucceed();
    }

    /**
     * Any furnace fuel burns for its furnace burn time: a stick and a coal block light; a
     * cobblestone stays in the slot, burns nothing and makes nothing. The slot rules agree: the
     * generator and its menu take fuel only.
     */
    public static void anyFurnaceFuelBurnsAndOtherItemsDoNot(GameTestHelper helper) {
        BlockPos stickPos = GENERATOR;
        BlockPos coalBlockPos = GENERATOR.east(3);
        BlockPos cobblestonePos = GENERATOR.east(6);
        GeneratorBlockEntity stick = placeBasic(helper, stickPos);
        GeneratorBlockEntity coalBlock = placeBasic(helper, coalBlockPos);
        GeneratorBlockEntity cobblestone = placeBasic(helper, cobblestonePos);
        stick.setItem(0, new ItemStack(Items.STICK));
        coalBlock.setItem(0, new ItemStack(Items.COAL_BLOCK));
        cobblestone.setItem(0, new ItemStack(Items.COBBLESTONE));
        assertTakes(helper, stick, new ItemStack(Items.STICK), true);
        assertTakes(helper, stick, new ItemStack(Items.COAL_BLOCK), true);
        assertTakes(helper, stick, new ItemStack(Items.COBBLESTONE), false);

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> {
                    assertLitFuel(helper, stick, stickPos, new ItemStack(Items.STICK));
                    assertLitFuel(helper, coalBlock, coalBlockPos,
                            new ItemStack(Items.COAL_BLOCK));
                    helper.assertValueEqual(cobblestone.getItem(0).getCount(), 1,
                            "the cobblestone in the slot");
                    helper.assertValueEqual(cobblestone.burnTicksLeft(), 0,
                            "the burn ticks left with cobblestone");
                    helper.assertValueEqual(cobblestone.buffer().getEnergy(), 0,
                            "the energy made from cobblestone");
                    helper.assertTrue(!isLit(helper, cobblestonePos),
                            "a generator with cobblestone is lit");
                })
                .thenSucceed();
    }

    /**
     * A burning generator saved and loaded into a new block entity keeps its energy, its burn
     * ticks, the burn ticks of its lit item and its fuel. A saved energy above the buffer size
     * loads as a full buffer.
     */
    public static void generatorEnergyAndBurnTimeSurviveSaveAndLoad(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL, COAL));

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> {
                    RegistryAccess registries = helper.getLevel().registryAccess();
                    CompoundTag saved = generator.saveWithoutMetadata(registries);
                    GeneratorBlockEntity loaded = loadCopy(helper, generator, saved);
                    int energy = generator.buffer().getEnergy();
                    helper.assertTrue(energy > 0, "the burning generator holds no energy");
                    helper.assertValueEqual(loaded.buffer().getEnergy(), energy,
                            "the energy after a load; save " + saved);
                    helper.assertValueEqual(loaded.burnTicksLeft(), generator.burnTicksLeft(),
                            "the burn ticks left after a load; save " + saved);
                    helper.assertValueEqual(loaded.litItemBurnTicks(), COAL_BURN_TICKS,
                            "the burn ticks of the lit item after a load; save " + saved);
                    helper.assertTrue(ItemStack.matches(loaded.getItem(0), generator.getItem(0)),
                            "the fuel after a load is " + loaded.getItem(0) + ", not "
                                    + generator.getItem(0));

                    int capacity = generator.buffer().getCapacity();
                    saved.putInt(ENERGY_KEY, capacity + ENERGY_ABOVE_BUFFER_FE);
                    helper.assertValueEqual(
                            loadCopy(helper, generator, saved).buffer().getEnergy(),
                            capacity, "the energy loaded from a save above the buffer size");
                })
                .thenSucceed();
    }

    /**
     * The update tag of a burning generator carries the burning flag and the switch, and none of
     * the save keys of the fuel and the burn times.
     */
    public static void theUpdateTagHoldsNoFuelAndNoBurnTime(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL, COAL));

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> {
                    RegistryAccess registries = helper.getLevel().registryAccess();
                    CompoundTag saved = generator.saveWithoutMetadata(registries);
                    CompoundTag update = generator.getUpdateTag(registries);
                    for (String key : FUEL_AND_BURN_KEYS) {
                        helper.assertTrue(saved.contains(key),
                                "the save has no " + key + ": " + saved);
                        helper.assertTrue(!update.contains(key),
                                "the update tag holds " + key + ": " + update);
                    }
                    helper.assertTrue(update.contains(SWITCHED_OFF_KEY),
                            "the update tag has no switch: " + update);
                    assertClientState(helper, generator, GeneratorBlockEntity.BURNING_KEY);
                })
                .thenSucceed();
    }

    /**
     * A Basic Generator with coal is lit, its state gives light 13, and the block beside it has
     * block light 12.
     */
    public static void aBurningGeneratorIsLitAndGivesLight13(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL));

        helper.succeedWhen(() -> {
            helper.assertTrue(isLit(helper, GENERATOR), "the burning generator is not lit");
            helper.assertValueEqual(lightEmission(helper, GENERATOR), LIT_LIGHT,
                    "the light of the burning generator");
            helper.assertValueEqual(blockLight(helper, GENERATOR.east()), LIT_LIGHT - 1,
                    "the block light beside the burning generator");
        });
    }

    /**
     * A Basic Generator with no fuel is not lit, gives no light, and leaves the block beside it
     * dark.
     */
    public static void anEmptyGeneratorIsNotLitAndGivesNoLight(GameTestHelper helper) {
        placeBasic(helper, GENERATOR);

        helper.startSequence()
                .thenExecuteAfter(BURN_TICKS, () -> assertDark(helper, GENERATOR, "empty"))
                .thenSucceed();
    }

    /**
     * An idle generator (no fuel, a steady buffer, no load) asks for no block update over 100
     * ticks, and the values that a client shows stay the same. Its first tick sent the buffer to
     * the clients, so the counter has counted that block update before the watch starts.
     */
    public static void anIdleGeneratorSendsNoBlockUpdate(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.buffer().setEnergy(IDLE_ENERGY_FE);
        int[] updatesAtStart = new int[1];

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS / 2, () -> {
                    assertClientLines(helper, generator, MachineBlockEntity.IDLE_KEY,
                            IDLE_ENERGY_FE);
                    updatesAtStart[0] = generator.blockUpdatesSent();
                    helper.assertTrue(updatesAtStart[0] >= 1,
                            "the generator counted no block update for the sync of its buffer");
                })
                .thenExecuteAfter(WATCH_TICKS, () -> {
                    helper.assertValueEqual(generator.blockUpdatesSent(), updatesAtStart[0],
                            "the block updates of an idle generator");
                    assertClientLines(helper, generator, MachineBlockEntity.IDLE_KEY,
                            IDLE_ENERGY_FE);
                })
                .thenSucceed();
    }

    /**
     * A generator gives no comparator signal: its state has no analog output, and a comparator
     * that reads a generator full of coal outputs 0.
     */
    public static void aGeneratorGivesNoComparatorSignal(GameTestHelper helper) {
        BlockPos comparator = GENERATOR.east();
        helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState()
                .setValue(ComparatorBlock.FACING, Direction.WEST));
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL, FULL_STACK));
        generator.setChanged();

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> {
                    helper.assertTrue(!helper.getBlockState(GENERATOR).hasAnalogOutputSignal(),
                            "the generator has an analog output signal");
                    helper.assertValueEqual(helper.getBlockEntity(comparator,
                                    ComparatorBlockEntity.class).getOutputSignal(), 0,
                            "the comparator signal from a generator");
                })
                .thenSucceed();
    }

    /** A named item takes red paint back from the block and restores both on placement. */
    public static void aBasicGeneratorNamedNorthFenceKeepsItsDyeAndItsName(GameTestHelper helper) {
        var player = dyePlayer(helper, GameType.SURVIVAL);
        var name = Component.literal("North Fence");
        var named = new ItemStack(BlockInit.BASIC_GENERATOR.get());
        named.set(DataComponents.CUSTOM_NAME, name);
        var generator = placeBasicItem(helper, player, named);
        helper.assertTrue(name.equals(generator.getCustomName()), "missing name before mining");
        dyeRed(helper, generator, player);

        var drop = mineBasic(helper);
        helper.assertTrue(name.equals(drop.get(DataComponents.CUSTOM_NAME)), "name on item");
        helper.assertTrue(drop.get(DataComponentInit.BODY_DYE.get()) == DyeColor.RED,
                "red dye on item");
        var rebuilt = placeBasicItem(helper, player, drop);
        helper.assertTrue(name.equals(rebuilt.getCustomName()), "name after placement");
        helper.assertValueEqual(rebuilt.dye(), RED_FRAME, "colour after placement");
        helper.succeed();
    }

    /** A new generator and one washed after a move both give an ordinary unnamed item. */
    public static void aPlainBasicGeneratorGivesAPlainItem(GameTestHelper helper) {
        var player = dyePlayer(helper, GameType.SURVIVAL);
        var plain = new ItemStack(BlockInit.BASIC_GENERATOR.get());
        placeBasicItem(helper, player, plain.copy());
        var drop = mineBasic(helper);
        helper.assertTrue(ItemStack.matches(drop, plain), "plain generator drop");

        var generator = placeBasicItem(helper, player, drop);
        dyeRed(helper, generator, player);
        var painted = mineBasic(helper);
        var moved = placeBasicItem(helper, player, painted);
        helper.assertValueEqual(moved.dye(), RED_FRAME, "colour before washing");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WET_SPONGE));
        useDyeTool(helper, player);
        helper.assertTrue(moved.dye().isNone(), "paint after washing");
        helper.assertTrue(ItemStack.matches(mineBasic(helper), plain), "washed generator drop");
        helper.succeed();
    }

    private static GeneratorBlockEntity placeBasicItem(GameTestHelper helper, ServerPlayer player,
            ItemStack stack) {
        DyedItemGameTests.useItem(helper, player, GENERATOR.below(), stack);
        return helper.getBlockEntity(GENERATOR, GeneratorBlockEntity.class);
    }

    private static ItemStack mineBasic(GameTestHelper helper) {
        MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, GENERATOR);
        helper.assertBlockPresent(Blocks.AIR, GENERATOR);
        return DyedItemGameTests.takeDrop(helper, BlockInit.BASIC_GENERATOR.get().asItem());
    }

    /** A broken generator drops the fuel in its slot. */
    public static void aBrokenGeneratorDropsItsFuel(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL, COAL));
        helper.destroyBlock(GENERATOR);

        helper.assertItemEntityCountIs(Items.COAL, GENERATOR, 2.0D, COAL);
        helper.succeed();
    }

    /**
     * A generator switched off in the middle of a coal burns nothing for 100 ticks: its burn ticks
     * left and its fuel stay, it is not lit and gives no light, and the block beside it goes dark.
     * Switched on again, the same coal burns on.
     */
    public static void anOffGeneratorBurnsNothing(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL, 2));
        int[] atSwitchOff = new int[2];

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> {
                    helper.assertTrue(generator.burnTicksLeft() > 0, "the coal did not light");
                    generator.setSwitchedOn(false);
                    atSwitchOff[0] = generator.burnTicksLeft();
                    atSwitchOff[1] = generator.getItem(0).getCount();
                })
                .thenExecuteAfter(WATCH_TICKS, () -> {
                    helper.assertValueEqual(generator.burnTicksLeft(), atSwitchOff[0],
                            "the burn ticks left of an off generator");
                    helper.assertValueEqual(generator.getItem(0).getCount(), atSwitchOff[1],
                            "the fuel of an off generator");
                    assertNotLit(helper, GENERATOR, "switched off");
                })
                // The light engine works off the server thread. In a full suite it can put out
                // the light beside the generator more than 100 ticks after the state goes dark.
                .thenWaitUntil(() -> assertDarkBeside(helper, GENERATOR, "switched off"))
                .thenExecute(() -> generator.setSwitchedOn(true))
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> {
                    helper.assertTrue(generator.burnTicksLeft() < atSwitchOff[0],
                            "the coal did not burn on after the switch on");
                    helper.assertValueEqual(generator.litItemBurnTicks(), COAL_BURN_TICKS,
                            "the burn ticks of the lit item after the switch on");
                    helper.assertValueEqual(generator.getItem(0).getCount(), atSwitchOff[1],
                            "the fuel after the switch on");
                    helper.assertTrue(isLit(helper, GENERATOR),
                            "the generator is not lit after the switch on");
                })
                .thenSucceed();
    }

    /**
     * A sneaking player who uses a generator with empty hands switches it and opens no menu; with
     * an item in hand, the sneaking use does not reach the generator. A use without sneak opens
     * the generator's menu and switches nothing. The uses go through the game's own server path
     * ({@code ServerPlayerGameMode.useItemOn}).
     */
    public static void sneakUseSwitchesTheGeneratorAndPlainUseOpensTheScreen(
            GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);

        player.setShiftKeyDown(true);
        use(helper, player);
        helper.assertTrue(!generator.isSwitchedOn(),
                "a sneak use did not switch the generator off");
        helper.assertTrue(player.containerMenu == player.inventoryMenu,
                "a sneak use opened " + player.containerMenu);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        use(helper, player);
        helper.assertTrue(!generator.isSwitchedOn(),
                "a sneak use with an item in hand switched the generator");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        player.setShiftKeyDown(false);
        use(helper, player);
        helper.assertTrue(player.containerMenu.getType() == MenuTypeInit.GENERATOR_MENU.get(),
                "a use without sneak opened " + player.containerMenu + ", not the generator menu");
        helper.assertTrue(!generator.isSwitchedOn(), "a use without sneak switched the generator");
        helper.succeed();
    }

    /** A survival player colours the frame with one dye and opens no menu. */
    public static void aDyeColoursABasicGeneratorAndOpensNoScreen(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        dyeRed(helper, generator, player);
        helper.assertValueEqual(generator.blockUpdatesSent(), 1, "updates for the new colour");
        helper.succeed();
    }

    /** A second use of the same dye keeps the stack and sends no second update. */
    public static void theSameColourUsesNoDyeOnABasicGenerator(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        dyeRed(helper, generator, player);
        useDyeTool(helper, player);
        helper.assertValueEqual(generator.dye(), RED_FRAME, "the frame after the second use");
        assertRedDyes(helper, player, 1);
        helper.assertValueEqual(generator.blockUpdatesSent(), 1, "updates after the second use");
        helper.succeed();
    }

    /** A creative player colours the frame and keeps both dyes. */
    public static void aCreativePlayerLosesNoDyeOnABasicGenerator(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        ServerPlayer player = dyePlayer(helper, GameType.CREATIVE);
        giveRedDyes(player);
        useDyeTool(helper, player);
        helper.assertValueEqual(generator.dye(), RED_FRAME, "the creative player's colour");
        assertRedDyes(helper, player, 2);
        helper.succeed();
    }

    /** The same generator takes the builder's dye and refuses the adventure player's dye. */
    public static void anAdventurePlayerCannotDyeABasicGenerator(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        ServerPlayer builder = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        dyeRed(helper, generator, builder);
        generator.setDye(MachineDye.NONE);

        ServerPlayer player = dyePlayer(helper, GameType.ADVENTURE);
        helper.assertTrue(!player.mayBuild(), "the adventure player may build");
        giveRedDyes(player);
        useDyeTool(helper, player);
        helper.assertValueEqual(generator.dye(), MachineDye.NONE, "the refused colour");
        assertRedDyes(helper, player, 2);
        helper.succeed();
    }

    /** A reload keeps the frame colour and any other fields in the generator's compound. */
    public static void aBasicGeneratorKeepsItsColourAcrossAReload(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        dyeRed(helper, generator, MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR));
        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag saved = generator.saveWithoutMetadata(registries);
        helper.assertTrue(!saved.contains("dye_color") && !saved.contains("dye"),
                "the save has a root colour " + saved);
        CompoundTag added = saved.getCompoundOrEmpty("projectnublar");
        helper.assertValueEqual(added.getStringOr("dye_color", ""), "red", "saved frame colour");
        added.putString("future", "kept");

        // A detached copy cannot send a block update even if the load calls setDye.
        helper.setBlock(GENERATOR, Blocks.AIR);
        GeneratorBlockEntity loaded = placeBasic(helper, GENERATOR);
        loadTag(helper, loaded, saved);
        helper.assertValueEqual(loaded.dye(), RED_FRAME, "the reloaded frame");
        helper.assertValueEqual(loaded.blockUpdatesSent(), 0, "updates on load");
        loaded.setDye(MachineDye.NONE);
        CompoundTag cleared = loaded.saveWithoutMetadata(registries)
                .getCompoundOrEmpty("projectnublar");
        helper.assertValueEqual(cleared.getStringOr("future", ""), "kept", "the unknown field");
        helper.assertTrue(!cleared.contains("dye_color"), "the save kept the cleared colour");
        helper.succeed();
    }

    /** The frame loses the colour and the player keeps the wet sponge. */
    public static void aWetSpongeClearsABasicGeneratorAndStaysWet(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        dyeRed(helper, generator, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WET_SPONGE));
        useDyeTool(helper, player);
        helper.assertValueEqual(generator.dye(), MachineDye.NONE, "the frame after the sponge");
        MachineFrameworkGameTests.assertStack(helper, player.getMainHandItem(), Items.WET_SPONGE,
                1, "the player's wet sponge");
        helper.assertValueEqual(generator.blockUpdatesSent(), 2, "updates for dye and sponge");
        helper.succeed();
    }

    /** A dye opens the Creative Generator menu and stays in the player's hand. */
    public static void theCreativeGeneratorTakesNoDyeAndOpensItsScreen(GameTestHelper helper) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, GENERATOR);
        dyeRed(helper, placeBasic(helper, GENERATOR), player);
        helper.setBlock(GENERATOR, BlockInit.CREATIVE_GENERATOR.get());
        GeneratorBlockEntity creative =
                helper.getBlockEntity(GENERATOR, GeneratorBlockEntity.class);
        use(helper, player);
        helper.assertTrue(player.containerMenu != player.inventoryMenu
                        && player.containerMenu.getType() == MenuTypeInit.GENERATOR_MENU.get(),
                "the Creative Generator did not open its menu");
        helper.assertValueEqual(creative.dye(), MachineDye.NONE, "the Creative Generator's colour");
        assertRedDyes(helper, player, 1);
        helper.succeed();
    }

    /** A client reads the colour from the update tag without the saved compound. */
    public static void aBasicGeneratorsColourReachesTheClientInTheUpdateTag(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setDye(RED_FRAME);
        CompoundTag tag = generator.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(!tag.contains("projectnublar") && !tag.contains("dye_color"),
                "the update holds saved keys " + tag);
        helper.assertValueEqual(tag.read("dye", MachineDye.CODEC).orElse(MachineDye.NONE),
                RED_FRAME, "the colour in the update");
        helper.assertValueEqual(loadCopy(helper, generator, tag).dye(), RED_FRAME,
                "the colour on the client");
        helper.succeed();
    }

    /** An update without a colour clears the frame on a client that already shows red. */
    public static void aClearedBasicGeneratorColourAlsoClearsInTheUpdateTag(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        RegistryAccess registries = helper.getLevel().registryAccess();
        generator.setDye(RED_FRAME);
        GeneratorBlockEntity client =
                loadCopy(helper, generator, generator.getUpdateTag(registries));
        helper.assertValueEqual(client.dye(), RED_FRAME, "the client before the colour clears");
        generator.setDye(MachineDye.NONE);
        CompoundTag cleared = generator.getUpdateTag(registries);
        helper.assertTrue(!cleared.contains("dye"), "the update kept a dye key " + cleared);
        loadTag(helper, client, cleared);
        helper.assertValueEqual(client.dye(), MachineDye.NONE, "the client after clearing");
        helper.succeed();
    }

    /** A switched-off generator saved and loaded into a new block entity is still off. */
    public static void theSwitchSurvivesSaveAndLoad(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setSwitchedOn(false);

        CompoundTag saved = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(!loadCopy(helper, generator, saved).isSwitchedOn(),
                "a switched-off generator loads switched on; save " + saved);
        helper.succeed();
    }

    /** A save that has no switch key (an older save) loads a switched-on generator. */
    public static void aSaveWithoutTheKeyLoadsSwitchedOn(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setSwitchedOn(false);

        CompoundTag saved = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(saved.contains(SWITCHED_OFF_KEY), "the save has no switch: " + saved);
        saved.remove(SWITCHED_OFF_KEY);
        helper.assertTrue(loadCopy(helper, generator, saved).isSwitchedOn(),
                "a save without the switch key loads switched off; save " + saved);
        helper.succeed();
    }

    /**
     * A switched-off Creative Generator makes no energy: its empty buffer stays empty for 20
     * ticks. Switched on again, it is full at once.
     */
    public static void anOffCreativeGeneratorMakesNoEnergy(GameTestHelper helper) {
        helper.setBlock(GENERATOR, BlockInit.CREATIVE_GENERATOR.get());
        GeneratorBlockEntity generator = helper.getBlockEntity(GENERATOR,
                GeneratorBlockEntity.class);
        generator.setSwitchedOn(false);
        EnergyStorage storage = generator.buffer();
        storage.setEnergy(0);

        helper.startSequence()
                .thenExecuteAfter(BURN_TICKS, () -> {
                    helper.assertValueEqual(storage.getEnergy(), 0,
                            "the energy of an off Creative Generator");
                    generator.setSwitchedOn(true);
                })
                .thenExecuteAfter(FILL_TICKS, () -> helper.assertValueEqual(storage.getEnergy(),
                        storage.getCapacity(), "the energy of a switched-on Creative Generator"))
                .thenSucceed();
    }

    /**
     * A burning Basic Generator puffs smoke at its first burning tick and then every 40 ticks:
     * over 100 ticks, three puffs (ticks 1, 41 and 81).
     */
    public static void aBurningGeneratorPuffsSmokeEvery40Ticks(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.COAL));

        helper.startSequence()
                .thenExecuteAfter(WATCH_TICKS, () -> helper.assertValueEqual(
                        generator.smokePuffsSent(), BURNING_PUFFS_IN_WATCH,
                        "the smoke puffs of a burning generator in " + WATCH_TICKS + " ticks"))
                .thenSucceed();
    }

    /** A Basic Generator with no fuel puffs no smoke over 100 ticks. */
    public static void anEmptyGeneratorPuffsNoSmoke(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);

        helper.startSequence()
                .thenExecuteAfter(WATCH_TICKS, () -> helper.assertValueEqual(
                        generator.smokePuffsSent(), 0,
                        "the smoke puffs of an empty generator in " + WATCH_TICKS + " ticks"))
                .thenSucceed();
    }

    /**
     * Each state of a Basic Generator plays its own sound event (F1.11 Task 13). A stick lights:
     * the last edge event is ignite and the loop is on. The stick burns out: fuel-out, loop off.
     * Coal lights again (ignite, loop on), then the player switches the generator off: fuel-out,
     * loop off. The loop flag is the synced burning flag, checked on the server and in the update
     * tag that a client reads. The three events are registered.
     */
    public static void eachGeneratorStatePlaysItsOwnSoundEvent(GameTestHelper helper) {
        for (Identifier event : List.of(GeneratorSounds.IGNITE_ID, GeneratorSounds.RUN_ID,
                GeneratorSounds.FUEL_OUT_ID)) {
            helper.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(event),
                    "the sound event " + event + " is not registered");
        }
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.setItem(0, new ItemStack(Items.STICK));

        helper.startSequence()
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> assertSounds(helper, generator,
                        GeneratorSounds.IGNITE_ID, true))
                .thenWaitUntil(() -> assertSounds(helper, generator,
                        GeneratorSounds.FUEL_OUT_ID, false))
                .thenExecute(() -> generator.setItem(0, new ItemStack(Items.COAL)))
                .thenExecuteAfter(LIGHT_UP_TICKS, () -> {
                    assertSounds(helper, generator, GeneratorSounds.IGNITE_ID, true);
                    generator.setSwitchedOn(false);
                })
                .thenExecuteAfter(SWITCH_TICKS, () -> assertSounds(helper, generator,
                        GeneratorSounds.FUEL_OUT_ID, false))
                .thenSucceed();
    }

    /**
     * Checks the generator's last edge event and its loop flag, on the server and in a second
     * generator that loads its update tag, as a client does.
     */
    private static void assertSounds(GameTestHelper helper, GeneratorBlockEntity generator,
            Identifier lastEvent, boolean loopOn) {
        helper.assertValueEqual(GeneratorSounds.lastEdgeEvent(generator), lastEvent,
                "the last edge sound event");
        helper.assertValueEqual(GeneratorSounds.isLoopOn(generator), loopOn,
                "the loop flag on the server");
        CompoundTag tag = generator.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertValueEqual(GeneratorSounds.isLoopOn(loadCopy(helper, generator, tag)),
                loopOn, "the loop flag on a client");
    }

    private static GeneratorBlockEntity placeBasic(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, BlockInit.BASIC_GENERATOR.get());
        return helper.getBlockEntity(pos, GeneratorBlockEntity.class);
    }

    /** Loads a hand-written F1.11 tag with no added compound into a Basic Generator. */
    public static void advancedGeneratorBaseLoadsAnF111Save(GameTestHelper helper) {
        CompoundTag fuel = new CompoundTag();
        fuel.putString("id", "minecraft:coal");
        fuel.putInt("count", 3);
        CompoundTag save = new CompoundTag();
        save.putInt("version", 1);
        save.put("fuel", fuel);
        save.putInt("burn_ticks_left", 123);
        save.putInt("lit_item_burn_ticks", 1600);
        save.putInt("energy", 18_000);
        save.putLong("last_burn_game_time", 2345L);
        save.putBoolean("tripped", true);
        save.putBoolean("switched_off", false);
        // Vanilla writes the block entity's component map even when it is empty.
        save.put("components", new CompoundTag());

        GeneratorBlockEntity copy = loadCopy(helper, placeBasic(helper, GENERATOR), save);
        helper.assertTrue(ItemStack.matches(copy.getItem(0), new ItemStack(Items.COAL, 3)),
                "the F1.11 coal was lost");
        helper.assertValueEqual(copy.getContainerSize(), 1, "Basic fuel slots");
        helper.assertValueEqual(copy.burnTicksLeft(), 123, "held ticks");
        helper.assertValueEqual(copy.litItemBurnTicks(), 1600, "lit coal duration");
        helper.assertValueEqual(copy.buffer().getEnergy(), 18_000, "stored FE");
        helper.assertValueEqual(copy.lastTickGameTime(), 2345L, "burn clock");
        helper.assertTrue(copy.isTripped() && copy.isSwitchedOn(), "F1.11 flags changed");
        CompoundTag resaved = copy.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(!resaved.contains("projectnublar"), "an empty compound was saved");
        helper.assertValueEqual(resaved.keySet(), save.keySet(), "F1.11 root keys");
        for (String key : save.keySet()) {
            helper.assertValueEqual(resaved.get(key), save.get(key), "F1.11 root value " + key);
        }
        helper.succeed();
    }

    /** Saves later slots and the buffer even when an extra fuel stack fails to encode. */
    public static void advancedGeneratorBaseSavesPastAnUnencodableFuelStack(GameTestHelper helper) {
        AdvancedBase generator = new AdvancedBase(helper);
        generator.setItem(1, new ItemStack(Items.STICK));
        CompoundTag first = generator.save().getCompoundOrEmpty("projectnublar");
        helper.assertValueEqual(first.getCompoundOrEmpty("fuel_1").getStringOr("id", ""),
                "minecraft:stick", "previous fuel");

        // The item codec accepts counts from 1 through 99.
        generator.setItem(1, new ItemStack(Items.COAL, 100));
        generator.setItem(2, new ItemStack(Items.STICK, 3));
        generator.buffer().setEnergy(5000);
        CompoundTag saved = generator.save();
        CompoundTag extra = saved.getCompoundOrEmpty("projectnublar");
        helper.assertFalse("minecraft:stick".equals(
                extra.getCompoundOrEmpty("fuel_1").getStringOr("id", "")),
                "the failed slot kept its previous stack");
        helper.assertValueEqual(saved.getIntOr("energy", -1), 5000, "stored FE");
        helper.assertValueEqual(extra.getCompoundOrEmpty("fuel_2").getStringOr("id", ""),
                "minecraft:stick", "fuel after the failed slot");
        helper.assertValueEqual(extra.getCompoundOrEmpty("fuel_2").getIntOr("count", -1),
                3, "count after the failed slot");
        helper.succeed();
    }

    /** Checks ownership of the compound, the extra fuel slots and a save between two items. */
    public static void advancedGeneratorBaseKeepsUnknownCompoundKeys(GameTestHelper helper) {
        CompoundTag future = new CompoundTag();
        future.putInt("value", 42);
        CompoundTag added = new CompoundTag();
        added.put("future", future);
        CompoundTag save = new CompoundTag();
        save.put("projectnublar", added);
        AdvancedBase generator = new AdvancedBase(helper);
        helper.assertTrue(!generator.isSwitchedOn(), "a new Advanced Generator started on");
        generator.read(save);
        future.putInt("value", 7);
        helper.assertTrue(!generator.isSwitchedOn(), "missing switch key started it");
        helper.assertValueEqual(generator.getContainerSize(), 4, "Advanced Generator fuel slots");
        generator.setItem(0, new ItemStack(Items.BUCKET));
        generator.setItem(1, new ItemStack(Items.STICK));
        generator.setItem(2, new ItemStack(Items.COAL));
        generator.setItem(3, new ItemStack(Items.STICK));
        helper.assertTrue(generator.hasFuel(), "fuel after a bucket was missed");
        CompoundTag full = generator.save();
        CompoundTag extra = full.getCompoundOrEmpty("projectnublar");
        helper.assertValueEqual(extra.getCompoundOrEmpty("future").getIntOr("value", -1),
                42, "copy of an unknown key");
        helper.assertTrue(full.contains("fuel") && !full.contains("fuel_1")
                && extra.contains("fuel_1") && extra.contains("fuel_2")
                && extra.contains("fuel_3"), "wrong fuel keys " + full);

        AdvancedBase loaded = new AdvancedBase(helper);
        loaded.read(full);
        loaded.toggleSwitch();
        loaded.step();
        helper.assertValueEqual(loaded.litItemBurnTicks(), 200, "first stick duration");
        helper.assertValueEqual(loaded.burnTicksLeft(), 199, "first stick after one tick");
        helper.assertValueEqual(loaded.buffer().getEnergy(), 800, "one tick's FE");
        helper.assertValueEqual(loaded.smokePuffsSent(), 0, "vanilla smoke puffs");
        CompoundTag burning = loaded.save();
        helper.assertTrue(!burning.getCompoundOrEmpty("projectnublar").contains("fuel_1"),
                "the empty slot kept its key");
        helper.assertTrue(ItemStack.matches(loaded.getItem(3), new ItemStack(Items.STICK)),
                "the last stick was lost");

        // The stick finishes on this tick. The next save must distinguish this from idle.
        burning.putInt("burn_ticks_left", 1);
        loaded.read(burning);
        loaded.step();
        CompoundTag between = loaded.save();
        helper.assertValueEqual(loaded.burnTicksLeft(), 0, "last tick of the stick");
        helper.assertTrue(between.getCompoundOrEmpty("projectnublar")
                .getBooleanOr("burning", false), "lost the last burning tick");
        // A save that is read into a generator of the world brings no time away.
        between.putLong("last_burn_game_time", helper.getLevel().getGameTime() - 5);
        AdvancedBase resumed = new AdvancedBase(helper);
        resumed.read(between);
        resumed.step();
        helper.assertValueEqual(resumed.burnTicksLeft(), 3199, "coal after its first tick");
        helper.assertValueEqual(resumed.buffer().getEnergy(),
                between.getIntOr("energy", -1) + 800, "one tick's FE more than the save held");
        helper.assertValueEqual(resumed.save().getCompoundOrEmpty("projectnublar")
                .getCompoundOrEmpty("future").getIntOr("value", -1), 42, "unknown value");
        helper.succeed();
    }

    /** Sends only clocks to a client, including the held time after the switch goes off. */
    public static void advancedGeneratorBaseSyncsTheLitItemTimesAndNoFuelStack(GameTestHelper helper) {
        AdvancedBase generator = new AdvancedBase(helper);
        generator.setItem(0, new ItemStack(Items.COAL, 2));
        generator.setItem(1, new ItemStack(Items.STICK));
        generator.setItem(2, new ItemStack(Items.COAL));
        generator.setItem(3, new ItemStack(Items.STICK, 2));
        generator.requestSwitch(1);
        generator.requestSwitch(1);
        helper.assertValueEqual(generator.clicks, 1, "switch clicks for repeated on requests");
        generator.step();
        long now = helper.getLevel().getGameTime();
        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag update = generator.getUpdateTag(registries);
        helper.assertValueEqual(update.getIntOr("synced_lit_item_burn_ticks", -1),
                3200, "lit item duration");
        helper.assertValueEqual(update.getLongOr("synced_lit_item_end_game_time", -1),
                now + 3199, "lit item end");
        helper.assertValueEqual(update.getLongOr("synced_fuel_end_game_time", -1),
                now + 10_199, "lit coal and four slots");
        helper.assertTrue(!update.contains("synced_lit_item_ticks_left"), "sent a countdown");
        AdvancedBase client = new AdvancedBase(helper);
        client.read(update);
        helper.assertTrue(client.isSyncedBurning(), "missing burning flag");
        helper.assertValueEqual(client.syncedLitItemBurnTicks(), 3200, "client duration");
        helper.assertValueEqual(client.litItemTicksLeft(now + 9), 3190, "client countdown");
        helper.assertValueEqual(client.syncedEnergy(), 800, "client FE");

        generator.requestSwitch(0);
        generator.step();
        CompoundTag held = generator.getUpdateTag(registries);
        helper.assertTrue(!held.contains("synced_lit_item_end_game_time"), "sent a running end");
        helper.assertValueEqual(held.getIntOr("synced_lit_item_ticks_left", -1),
                3199, "held item");
        helper.assertValueEqual(held.getLongOr("synced_fuel_ticks_left", -1),
                10_199L, "all held fuel");
        client.read(held);
        helper.assertTrue(!client.isSyncedBurning(), "a paused item still burns");
        helper.assertValueEqual(client.litItemTicksLeft(now + 9), 3199, "paused client time");
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, now + 9);
        helper.assertValueEqual(lines.size(), 5, "hover lines including one state");
        helper.assertTrue(isKey(lines.get(1), GeneratorBlockEntity.OFF_KEY), "wrong switch line");
        helper.assertTrue(lines.get(3).getContents() instanceof TranslatableContents fuel
                && fuel.getKey().equals(GeneratorBlockEntity.FUEL_KEY)
                && "8:29".equals(fuel.getArgs()[0]), "the hover missed held fuel");
        for (CompoundTag tag : List.of(update, held)) {
            for (String key : List.of("projectnublar", "fuel", "fuel_1", "fuel_2", "fuel_3")) {
                helper.assertTrue(!tag.contains(key), "update exposed " + key);
            }
        }
        helper.succeed();
    }

    /** A full buffer and two sticks isolate the sync of the lit item from every other change. */
    public static void advancedGeneratorBaseSyncsWhenTheNextSameItemLights(GameTestHelper helper) {
        AdvancedBase generator = new AdvancedBase(helper);
        generator.setItem(3, new ItemStack(Items.STICK));
        generator.toggleSwitch();
        CompoundTag save = generator.save();
        save.putInt("energy", 80_000);
        save.putInt("burn_ticks_left", 2);
        save.putInt("lit_item_burn_ticks", 200);
        save.putLong("last_burn_game_time", helper.getLevel().getGameTime() - 1);
        generator.read(save);
        generator.step();
        long end = helper.getLevel().getGameTime() + 201;
        helper.assertValueEqual(generator.blockUpdatesSent(), 1, "initial sync");
        helper.startSequence()
                .thenExecuteAfter(1, () -> {
                    generator.step();
                    helper.assertValueEqual(generator.blockUpdatesSent(), 1, "steady burn");
                })
                .thenExecuteAfter(1, () -> {
                    generator.step();
                    helper.assertValueEqual(generator.blockUpdatesSent(), 2, "next stick sync");
                    CompoundTag tag = generator.getUpdateTag(helper.getLevel().registryAccess());
                    helper.assertValueEqual(tag.getLongOr("synced_fuel_end_game_time", -1),
                            end, "unchanged fuel end");
                    helper.assertValueEqual(tag.getLongOr("synced_lit_item_end_game_time", -1),
                            end, "second stick end");
                })
                .thenSucceed();
    }

    /** Checks both edge positions and the loop source before the core moves them to its centre. */
    public static void advancedGeneratorBasePlaysItsSoundsAtItsBlock(GameTestHelper helper) {
        AdvancedBase generator = new AdvancedBase(helper);
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(GENERATOR));
        for (String suffix : List.of("ignite", "run", "fuel_out")) {
            Identifier id = Constants.modLoc("block.advanced_generator." + suffix);
            helper.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(id), "missing " + id);
        }
        generator.setItem(0, new ItemStack(Items.COAL));
        generator.toggleSwitch();
        generator.step();
        helper.assertValueEqual(GeneratorSounds.lastEdgeEvent(generator),
                Constants.modLoc("block.advanced_generator.ignite"), "start event");
        helper.assertTrue(GeneratorSounds.isLoopOn(generator), "loop did not start");
        helper.assertValueEqual(GeneratorSounds.lastEdgePos(generator), centre, "start point");
        helper.assertValueEqual(GeneratorSounds.loopPos(generator), centre, "loop point");
        helper.assertValueEqual(GeneratorSounds.runEvent(generator),
                Constants.modLoc("block.advanced_generator.run"), "loop id");
        generator.toggleSwitch();
        generator.step();
        helper.assertValueEqual(GeneratorSounds.lastEdgeEvent(generator),
                Constants.modLoc("block.advanced_generator.fuel_out"), "stop event");
        helper.assertTrue(!GeneratorSounds.isLoopOn(generator), "loop did not stop");
        helper.assertValueEqual(GeneratorSounds.lastEdgePos(generator), centre, "stop point");
        helper.succeed();
    }

    /** The periodic scan finds a silent placement. A normal removal clears it next tick. */
    public static void advancedGeneratorBaseFeedsANewCableWithin20Ticks(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeBasic(helper, GENERATOR);
        generator.buffer().setEnergy(5000);
        Identifier cable = Constants.modLoc("gametest_cable");
        BlockPos neighbour = GENERATOR.east();
        BlockPos target = helper.absolutePos(neighbour);
        helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(cable), "missing GameTest cable");
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(generator.buffer().getEnergy(), 5000,
                            "energy before the cable");
                    helper.assertTrue(!generator.hasOutsideTarget(target), "air is a target");
                    // Skip the shape update so only the periodic scan can find the cable.
                    helper.getLevel().setBlock(target,
                            BuiltInRegistries.BLOCK.getValue(cable).defaultBlockState(),
                            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                })
                .thenExecuteAfter(1, () -> helper.assertTrue(!generator.hasOutsideTarget(target),
                        "a silent placement caused an early scan"))
                .thenExecuteAfter(19, () -> {
                    helper.assertTrue(generator.hasOutsideTarget(target), "missed the new cable");
                    helper.assertTrue(generator.buffer().getEnergy() < 5000,
                            "the cable got no FE");
                    helper.setBlock(neighbour, Blocks.AIR);
                })
                .thenExecuteAfter(1, () -> helper.assertTrue(!generator.hasOutsideTarget(target),
                        "the next tick kept the removed cable"))
                .thenSucceed();
    }

    /** A manually ticked base with a state without LIT. It never replaces a world block. */
    private static final class AdvancedBase extends GeneratorBlockEntity {
        private final GameTestHelper helper;
        private int enumerations;
        private int clicks;

        AdvancedBase(GameTestHelper helper) {
            super(BlockInit.GENERATOR.get(), helper.absolutePos(GENERATOR),
                    Blocks.STONE.defaultBlockState(), GeneratorRules.ADVANCED);
            this.helper = helper;
            helper.assertValueEqual(this.enumerations, 0, "constructor neighbour scans");
            setLevel(helper.getLevel());
        }

        @Override
        public boolean isValidBlockState(BlockState state) {
            return state == Blocks.STONE.defaultBlockState();
        }

        void requestSwitch(int value) {
            // F1.11 switch value 4 occupies slots 8 and 9. Only the low half is a click.
            this.dataAccess.set(8, value);
            this.dataAccess.set(9, 0);
        }

        @Override
        public void toggleSwitch() {
            this.clicks++;
            super.toggleSwitch();
        }

        @Override
        protected void forEachOutsideNeighbour(BiConsumer<BlockPos, Direction> sink) {
            this.enumerations++;
            super.forEachOutsideNeighbour(sink);
        }

        void step() {
            AllowedTick.allow(this, this.helper.getLevel());
            tick(this.helper.getLevel(), getBlockPos(), getBlockState(), this);
            this.helper.assertValueEqual(this.enumerations, 1, "first tick scans once");
        }

        CompoundTag save() {
            return saveWithoutMetadata(this.helper.getLevel().registryAccess());
        }

        void read(CompoundTag tag) {
            loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                    this.helper.getLevel().registryAccess(), tag));
        }
    }

    /** Checks that the generator and its menu's fuel slot take {@code stack} or refuse it. */
    private static void assertTakes(GameTestHelper helper, GeneratorBlockEntity generator,
            ItemStack stack, boolean takes) {
        helper.assertValueEqual(generator.canPlaceItem(0, stack), takes,
                "the generator takes " + stack);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AbstractContainerMenu menu = generator.createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu != null, "the generator opened no menu");
        helper.assertValueEqual(menu.getSlot(0).mayPlace(stack), takes,
                "the menu's fuel slot takes " + stack);
    }

    /** Checks that the generator lit {@code fuel} for its furnace burn time and makes energy. */
    // NeoForge deprecates burnDuration for its stack-aware extension, which common code cannot
    // call; for vanilla fuels both give the furnace's value.
    @SuppressWarnings("deprecation")
    private static void assertLitFuel(GameTestHelper helper, GeneratorBlockEntity generator,
            BlockPos pos, ItemStack fuel) {
        int furnaceTicks = helper.getLevel().fuelValues().burnDuration(fuel);
        helper.assertTrue(furnaceTicks > 0, fuel + " is no furnace fuel");
        helper.assertTrue(generator.getItem(0).isEmpty(),
                fuel + " is still in the slot: " + generator.getItem(0));
        helper.assertValueEqual(generator.litItemBurnTicks(), furnaceTicks,
                "the burn ticks of " + fuel);
        helper.assertTrue(generator.buffer().getEnergy() > 0,
                "the generator made no energy from " + fuel);
        helper.assertTrue(isLit(helper, pos), "a generator that burns " + fuel + " is not lit");
    }

    /** Checks that the generator at {@code pos} is not lit, gives no light and has a dark side. */
    private static void assertDark(GameTestHelper helper, BlockPos pos, String what) {
        assertNotLit(helper, pos, what);
        assertDarkBeside(helper, pos, what);
    }

    /** Checks that the generator at {@code pos} is not lit and that its state gives no light. */
    private static void assertNotLit(GameTestHelper helper, BlockPos pos, String what) {
        helper.assertTrue(!isLit(helper, pos), "the " + what + " generator is lit");
        helper.assertValueEqual(lightEmission(helper, pos), 0,
                "the light of the " + what + " generator");
    }

    /** Checks that the block east of the generator at {@code pos} has no block light. */
    private static void assertDarkBeside(GameTestHelper helper, BlockPos pos, String what) {
        helper.assertValueEqual(blockLight(helper, pos.east()), 0,
                "the block light beside the " + what + " generator");
    }

    private static boolean isLit(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(BlockStateProperties.LIT);
    }

    private static int lightEmission(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getLightEmission(helper.absolutePos(pos));
    }

    private static int blockLight(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(pos));
    }

    private static ServerPlayer dyePlayer(GameTestHelper helper, GameType mode) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(mode);
        new MachineFrameworkGameTests.RecordingPacketListener(
                helper.getLevel().getServer(), player);
        MachineFrameworkGameTests.standAt(helper, player, GENERATOR,
                MachineFrameworkGameTests.START_BLOCKS);
        return player;
    }

    private static void giveRedDyes(ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(Items.DYE.pick(DyeColor.RED), 2));
    }

    private static void assertRedDyes(GameTestHelper helper, ServerPlayer player, int count) {
        MachineFrameworkGameTests.assertStack(helper, player.getMainHandItem(),
                Items.DYE.pick(DyeColor.RED), count, "the player's red dye");
    }

    private static void dyeRed(GameTestHelper helper, GeneratorBlockEntity generator,
            ServerPlayer player) {
        giveRedDyes(player);
        useDyeTool(helper, player);
        helper.assertValueEqual(generator.dye(), RED_FRAME, "the dyed frame");
        assertRedDyes(helper, player, 1);
    }

    private static void useDyeTool(GameTestHelper helper, ServerPlayer player) {
        helper.assertValueEqual(use(helper, player), InteractionResult.SUCCESS, "the dye tool use");
        helper.assertTrue(player.containerMenu == player.inventoryMenu,
                "the dye tool opened " + player.containerMenu);
    }

    /** Uses the generator with the main hand on its north face, as the server does for a click. */
    private static InteractionResult use(GameTestHelper helper, ServerPlayer player) {
        BlockPos absolute = helper.absolutePos(GENERATOR);
        Vec3 hitPoint = Vec3.atCenterOf(absolute).relative(Direction.NORTH, 0.5D);
        return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(),
                InteractionHand.MAIN_HAND, new BlockHitResult(hitPoint, Direction.NORTH, absolute,
                        false));
    }

    /**
     * Loads {@code tag} into a new generator block entity at the same place, as a load does; with
     * an update tag, as a client loads a block entity packet. The power GameTests use it too.
     *
     * @param helper    the running test
     * @param generator the generator whose place and block state the copy takes
     * @param tag       a save or an update tag
     * @return the new block entity, in no level
     */
    public static GeneratorBlockEntity loadCopy(GameTestHelper helper,
            GeneratorBlockEntity generator, CompoundTag tag) {
        GeneratorBlockEntity copy = new GeneratorBlockEntity(generator.getBlockPos(),
                generator.getBlockState());
        loadTag(helper, copy, tag);
        return copy;
    }

    private static void loadTag(GameTestHelper helper, GeneratorBlockEntity target,
            CompoundTag tag) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(target.problemPath(), Constants.LOG)) {
            target.loadWithComponents(TagValueInput.create(reporter, registries, tag));
        }
    }

    /**
     * Loads the generator's update tag into a second generator, as a client loads a block entity
     * packet, and checks that its hover box says {@code stateKey} and shows {@code energyFe}.
     */
    private static void assertClientLines(GameTestHelper helper, GeneratorBlockEntity generator,
            String stateKey, int energyFe) {
        CompoundTag tag = generator.getUpdateTag(helper.getLevel().registryAccess());
        List<Component> lines = assertClientState(helper, generator, stateKey);
        Component energy = lines.get(ENERGY_LINE);
        helper.assertTrue(isKey(energy, GeneratorBlockEntity.ENERGY_KEY)
                && ((TranslatableContents) energy.getContents()).getArgs().length == 1
                && ((TranslatableContents) energy.getContents()).getArgs()[0]
                        .equals(energyFe),
                "the energy line is " + energy + ", not " + energyFe + " FE; tag " + tag);
    }

    /**
     * Loads the generator's update tag into a second generator, as a client loads a block entity
     * packet, and checks that its hover box says {@code stateKey} and has an energy line.
     *
     * @return the client's hover lines
     */
    private static List<Component> assertClientState(GameTestHelper helper,
            GeneratorBlockEntity generator, String stateKey) {
        CompoundTag tag = generator.getUpdateTag(helper.getLevel().registryAccess());
        GeneratorBlockEntity client = loadCopy(helper, generator, tag);
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, 0L);
        helper.assertTrue(lines.size() > ENERGY_LINE, "the hover box has the lines " + lines
                + ", with no energy line; tag " + tag);
        helper.assertTrue(isKey(lines.get(STATE_LINE), stateKey), "the state line is "
                + lines.get(STATE_LINE) + ", not " + stateKey + "; tag " + tag);
        return lines;
    }

    private static boolean isKey(Component line, String key) {
        return line.getContents() instanceof TranslatableContents text
                && text.getKey().equals(key);
    }
}
