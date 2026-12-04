package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.assertTripped;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeRunningLab;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.List;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.GeneratorGameTests;
import net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.Lab;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * GameTests of the generator's hover box (F1.11 Task 6): the state, the network's load and the fuel
 * time, as a client shows them from the synced values, and how often the box builds its lines. A
 * test that checks what a client shows reads the lines of a second generator that loads the first
 * one's update tag, as a client does, and checks that the generator sent a block update for the
 * change, so a value that only the server holds does not pass. Every test uses the herd arena
 * template and {@code minecraft:default} with the default config. {@link PowerTestInit} registers
 * the bodies, and {@code ModGameTestProvider} writes their test instances.
 *
 * <p>A value that a test reads at its tick {@code t} is the state after the level's tick {@code t}
 * (see {@link PowerFlowGameTests}). A change that a test makes at tick {@code t} reaches the
 * network at the level's tick {@code t + 1}, and a generator syncs it at its tick {@code t + 2}.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 140 for {@code
 * thefuellinecountsthelititemandtheslot} (22 + 100 + 2 ticks); 60 for {@code
 * thehoverloadlinefollowsthenetwork} (23 + 22 ticks); 80 for {@code
 * thehoverkeychangesonceasecondatmost} (3 + 60 ticks); 20 for {@code
 * thehoverstateofanoffgeneratorisoff} (3 + 2 ticks).
 */
public final class GeneratorHoverGameTests {
    /** Ticks before a test reads its first values: the network is built and feeds. */
    private static final int SETTLE_TICKS = 3;

    /** Ticks after a change by which the network has handled it and the generator synced it. */
    private static final int JOIN_TICKS = 2;

    /** The ticks over which a steady burn must send no block update (plan, Task 6). */
    private static final int FUEL_WATCH_TICKS = 100;

    /** The ticks over which the key test watches a client's hover box: three seconds. */
    private static final int KEY_WATCH_TICKS = 3 * SharedConstants.TICKS_PER_SECOND;

    /** The burn ticks left of the lit coal in the fuel line test (plan, Task 6). */
    private static final int LIT_BURN_TICKS_LEFT = 1000;

    /** The coal in the slot in the fuel line test (plan, Task 6). */
    private static final int COAL_IN_SLOT = 2;

    /** The furnace burn time of one coal. */
    private static final int COAL_BURN_TICKS = 1600;

    /** The hover line with the state. */
    private static final int STATE_LINE = 1;

    /** The hover line with the network's load. */
    private static final int LOAD_LINE = 2;

    /** The RGB part of a colour; a component's colour keeps only it. */
    private static final int RGB_MASK = 0xFF_FFFF;

    /** The update tag key of the game time at which the burning fuel ends. */
    private static final String FUEL_END_TAG = "synced_fuel_end_game_time";

    /** The update tag key of the burn time held while nothing burns. */
    private static final String FUEL_TICKS_LEFT_TAG = "synced_fuel_ticks_left";

    /** The update tag key of the synced burning flag. */
    private static final String BURNING_TAG = "synced_burning";

    private GeneratorHoverGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * The hover load line follows the network: after 20 ticks the running starter lab's generator
     * shows "Load: 180 / 200 FE/t" (the synced numbers); one more consumer makes it show 190 within
     * the next 20 ticks, and the generator sent a block update for it. The lab's generator burns
     * with a full buffer, so nothing else makes it sync.
     */
    public static void theHoverLoadLineFollowsTheNetwork(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        int output = NublarConfig.basicOutputFePerTick();
        int[] updates = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () -> {
                            assertClientLoad(helper, lab.generator, lab.demandFePerTick(), output);
                            updates[0] = lab.generator.blockUpdatesSent();
                            placeConsumer(helper, Lab.RUN_START.above());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () -> {
                            assertSyncedSince(
                                    helper, lab.generator, updates[0], "the load changed");
                            assertClientLoad(
                                    helper,
                                    lab.generator,
                                    lab.demandFePerTick()
                                            + TestConsumerBlockEntity.DRAW_FE_PER_TICK,
                                    output);
                        })
                .thenSucceed();
    }

    /**
     * The hover state of an off generator is "Off" (the synced flag): a burning Basic Generator
     * shows "Burning"; switched off, it sends a block update and shows "Off", and its synced fuel
     * time is the burn time it holds, paused, with no end time.
     */
    public static void theHoverStateOfAnOffGeneratorIsOff(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeGenerator(helper, new BlockPos(2, FLOOR_Y, 2));
        generator.setItem(0, new ItemStack(Items.COAL));
        int[] updates = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertClientState(helper, generator, GeneratorBlockEntity.BURNING_KEY);
                            updates[0] = generator.blockUpdatesSent();
                            generator.setSwitchedOn(false);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertSyncedSince(helper, generator, updates[0], "the switch off");
                            assertClientState(helper, generator, GeneratorBlockEntity.OFF_KEY);
                            assertPausedFuel(helper, generator, "switched off");
                        })
                .thenSucceed();
    }

    /**
     * The fuel line counts the lit item and the slot (plan decision 21): a Basic Generator with a
     * full buffer, one lit coal with 1,000 burn ticks left and two coal in the slot. Its synced end
     * time is the setup's game time plus 4,200 ticks (1,000 + 2 x 1,600), and over the next 100
     * ticks it stays so and the generator sends no block update. Then a consumer that draws more
     * than the generator's output trips it, and it sends a block update with the paused time left
     * and no end time.
     */
    public static void theFuelLineCountsTheLitItemAndTheSlot(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        EnergyStorage buffer = generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        generator.setItem(0, new ItemStack(Items.COAL, COAL_IN_SLOT));
        long setupTime = helper.getLevel().getGameTime();
        lightOneCoal(helper, generator, setupTime);
        long expectedEnd = setupTime + LIT_BURN_TICKS_LEFT + (long) COAL_IN_SLOT * COAL_BURN_TICKS;
        int[] updates = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () -> {
                            assertFuelEnd(helper, generator, expectedEnd);
                            updates[0] = generator.blockUpdatesSent();
                        })
                .thenExecuteFor(
                        FUEL_WATCH_TICKS, () -> assertFuelEnd(helper, generator, expectedEnd))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            generator.blockUpdatesSent(),
                            updates[0],
                            "block updates of a generator that burns steadily");
                    placeConsumer(helper, generatorPos.east())
                            .setRatedDrawFePerTick(
                                    NublarConfig.basicOutputFePerTick()
                                            + TestConsumerBlockEntity.DRAW_FE_PER_TICK);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(
                                    helper, generator, true, "by a consumer above its output");
                            assertSyncedSince(helper, generator, updates[0], "the trip");
                            assertPausedFuel(helper, generator, "tripped");
                        })
                .thenSucceed();
    }

    /**
     * The hover box builds its lines once a second at most while the fuel counts down (fix round
     * 1): a burning Basic Generator with no load, so its buffer rises and it syncs its energy about
     * once a second. A client copy that reads each update tag the generator sends asks for its key
     * at every tick for three seconds. The copy reads at least two syncs, its key changes at least
     * twice, and two changes are never less than a second apart.
     */
    public static void theHoverKeyChangesOnceASecondAtMost(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeGenerator(helper, new BlockPos(2, FLOOR_Y, 2));
        generator.setItem(0, new ItemStack(Items.COAL, COAL_IN_SLOT));
        GeneratorBlockEntity[] client = new GeneratorBlockEntity[1];
        // The block updates seen, the last key, the syncs read during the watch.
        long[] watch = new long[3];
        LongArrayList changes = new LongArrayList();

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            client[0] =
                                    GeneratorGameTests.loadCopy(
                                            helper, generator, updateTag(helper, generator));
                            watch[0] = generator.blockUpdatesSent();
                            watch[1] = client[0].hoverLinesKey(helper.getLevel().getGameTime());
                        })
                .thenExecuteFor(
                        KEY_WATCH_TICKS,
                        () -> noteKey(helper, generator, client[0], watch, changes))
                .thenExecute(() -> {
                    helper.assertTrue(
                            watch[2] >= 2 && changes.size() >= 2,
                            "the client read "
                                    + watch[2]
                                    + " syncs and its key changed at "
                                    + changes);
                    for (int i = 1; i < changes.size(); i++) {
                        helper.assertTrue(
                                changes.getLong(i) - changes.getLong(i - 1)
                                        >= SharedConstants.TICKS_PER_SECOND,
                                "the hover key changed twice in a second, at " + changes);
                    }
                })
                .thenSucceed();
    }

    /**
     * Notes one tick of the key test: the client copy reads the generator's update tag when the
     * generator sent a block update, and a change of its key is noted at the game time.
     *
     * @param watch the block updates seen, the last key, and the syncs read so far
     */
    private static void noteKey(
            GameTestHelper helper,
            GeneratorBlockEntity generator,
            GeneratorBlockEntity client,
            long[] watch,
            LongArrayList changes) {
        if (generator.blockUpdatesSent() != watch[0]) {
            watch[0] = generator.blockUpdatesSent();
            loadInto(helper, client, updateTag(helper, generator));
            watch[2]++;
        }
        long gameTime = helper.getLevel().getGameTime();
        long key = client.hoverLinesKey(gameTime);
        if (key != watch[1]) {
            watch[1] = key;
            changes.add(gameTime);
        }
    }

    /**
     * Fails unless a client's hover box of the generator says {@code stateKey}, in the fault colour
     * for "Overload". The overload tests use it too.
     */
    static void assertClientState(
            GameTestHelper helper, GeneratorBlockEntity generator, String stateKey) {
        List<Component> lines = clientLines(helper, generator);
        Component state = lines.get(STATE_LINE);
        helper.assertTrue(
                isKey(state, stateKey), "the state line is " + state + ", not " + stateKey);
        if (GeneratorBlockEntity.OVERLOAD_KEY.equals(stateKey)) {
            TextColor colour = state.getStyle().getColor();
            helper.assertTrue(
                    colour != null
                            && colour.getValue() == (HoverInfoProvider.FAULT_COLOUR & RGB_MASK),
                    "the \"Overload\" line has the colour " + colour);
        }
    }

    /**
     * Fails unless the generator sent a block update since its count was {@code updatesBefore}: a
     * client gets a change only with one. The overload tests use it too.
     */
    static void assertSyncedSince(
            GameTestHelper helper, GeneratorBlockEntity generator, int updatesBefore, String what) {
        helper.assertTrue(
                generator.blockUpdatesSent() > updatesBefore,
                "the generator sent no block update since " + what);
    }

    /**
     * Makes the generator's slot coal lit with {@value #LIT_BURN_TICKS_LEFT} burn ticks left, as a
     * chunk load does: it saves the generator, sets the burn times in the save and loads it again.
     */
    private static void lightOneCoal(
            GameTestHelper helper, GeneratorBlockEntity generator, long gameTime) {
        CompoundTag saved = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.putInt("burn_ticks_left", LIT_BURN_TICKS_LEFT);
        saved.putInt("lit_item_burn_ticks", COAL_BURN_TICKS);
        saved.putLong("last_burn_game_time", gameTime);
        loadInto(helper, generator, saved);
    }

    /** Loads {@code tag} into {@code generator}, as a chunk load or a block entity packet does. */
    private static void loadInto(
            GameTestHelper helper, GeneratorBlockEntity generator, CompoundTag tag) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(generator.problemPath(), Constants.LOG)) {
            generator.loadWithComponents(TagValueInput.create(reporter, registries, tag));
        }
    }

    /** Fails unless the generator's update tag holds the burning flag and the fuel end time. */
    private static void assertFuelEnd(
            GameTestHelper helper, GeneratorBlockEntity generator, long expectedEnd) {
        CompoundTag tag = updateTag(helper, generator);
        helper.assertTrue(tag.getBooleanOr(BURNING_TAG, false), "no burning flag in " + tag);
        helper.assertValueEqual(
                tag.getLongOr(FUEL_END_TAG, -1L), expectedEnd, "the synced fuel end time");
    }

    /**
     * Fails unless the generator's update tag holds no burning flag, no end time, and the burn time
     * that it holds: the lit item's burn ticks left and the coal in its slot.
     */
    private static void assertPausedFuel(
            GameTestHelper helper, GeneratorBlockEntity generator, String when) {
        CompoundTag tag = updateTag(helper, generator);
        long held =
                generator.burnTicksLeft()
                        + (long) generator.getItem(0).getCount() * COAL_BURN_TICKS;
        helper.assertTrue(held > 0, "the generator holds no fuel " + when);
        helper.assertFalse(tag.getBooleanOr(BURNING_TAG, true), "a burning flag in " + tag);
        helper.assertValueEqual(
                tag.getLongOr(FUEL_END_TAG, -1L), 0L, "the synced fuel end time " + when);
        helper.assertValueEqual(
                tag.getLongOr(FUEL_TICKS_LEFT_TAG, -1L), held, "the synced fuel time " + when);
    }

    /**
     * Fails unless a client's hover box of the generator shows the load {@code demand / supply}.
     */
    private static void assertClientLoad(
            GameTestHelper helper, GeneratorBlockEntity generator, int demand, int supply) {
        Component load = clientLines(helper, generator).get(LOAD_LINE);
        helper.assertTrue(
                isKey(load, GeneratorBlockEntity.LOAD_KEY)
                        && load.getContents() instanceof TranslatableContents text
                        && text.getArgs().length == 2
                        && text.getArgs()[0].equals(demand)
                        && text.getArgs()[1].equals(supply),
                "the load line is " + load + ", not " + demand + " / " + supply);
    }

    /** Returns the hover lines of a second generator that loaded the generator's update tag. */
    private static List<Component> clientLines(
            GameTestHelper helper, GeneratorBlockEntity generator) {
        GeneratorBlockEntity client =
                GeneratorGameTests.loadCopy(helper, generator, updateTag(helper, generator));
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, helper.getLevel().getGameTime());
        return lines;
    }

    private static CompoundTag updateTag(GameTestHelper helper, GeneratorBlockEntity generator) {
        return generator.getUpdateTag(helper.getLevel().registryAccess());
    }

    private static boolean isKey(Component line, String key) {
        return line.getContents() instanceof TranslatableContents text && text.getKey().equals(key);
    }
}
