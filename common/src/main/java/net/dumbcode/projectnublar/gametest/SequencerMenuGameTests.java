package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.SequencingFixtures.FORTY_PERCENT;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.HARD_DRIVE_KEY;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.RULES_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SECOND_MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertDna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.configRunTicks;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.dna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.loadedFrom;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placePowered;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.progress;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.rexTube;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.sample;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.samples;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.saved;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.secondsLeft;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.storageName;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.tube;

import io.netty.buffer.Unpooled;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.container.CloneDisplaySlot;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * GameTests of what the Sequencer's menu tells its screen (F1.4 final fixes): every value reaches
 * the client as it is, also with the longest drive time of the config, and one value says that the
 * drive has all the DNA of the sample in the input slot. One more (F1.4b) checks the water and
 * matter limits that each tank upgrade gives, and the levels that the Sequencer takes up to them.
 *
 * <p>The class lives in {@code gametest} for the reason that {@link SequencingGameTests} gives.
 * {@code GameTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test
 * instances; the one of the drive time sets {@code sequencer.drive_seconds.hard_drive} to 3,600.
 */
public final class SequencerMenuGameTests {
    /** The longest drive time that the config allows, in seconds and in ticks. */
    private static final int LONGEST_SECONDS = 3_600;

    private static final int LONGEST_TICKS = 72_000;

    private static final int HALF_PER_MILLE = 500;

    /** The save key of the progress ticks of the two jobs. */
    private static final String PROGRESS_TAG = "task_progress";

    /** The DNA that a 40 % sample fills up to 100 %. */
    private static final double NINETY_PERCENT = 0.9;

    /** The water room of the Diamond Tank Upgrade, in mB. */
    private static final int DIAMOND_WATER_MB = 2_500;

    /** The matter limit of the Diamond Tank Upgrade. */
    private static final int DIAMOND_MATTER = 40;

    /** The water room of the Netherite Tank Upgrade, in mB. */
    private static final int NETHERITE_WATER_MB = 3_000;

    /** The matter limit of the Netherite Tank Upgrade. */
    private static final int NETHERITE_MATTER = 48;

    /** The water buckets put in one at a time: one more than the largest tank takes. */
    private static final int WATER_BUCKETS = 4;

    /** The ticks after which the Sequencer has taken what fits: it does so at its next tick. */
    private static final int INTAKE_TICKS = 2;

    /** A matter stack larger than any tank's matter limit. */
    private static final int FULL_STACK = 64;

    /** Three slots on Sequence and eight on Synthesis. */
    private static final int PAGE_SLOT_COUNT = 11;

    private SequencerMenuGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A run of one hour, 72,000 ticks: at its start and half way, the client gets the values that
     * the server has, with the right progress and time left.
     */
    public static void aDriveTimeOfOneHourReachesTheClient(GameTestHelper helper) {
        helper.assertValueEqual(configRunTicks(HARD_DRIVE_KEY), LONGEST_TICKS, "run time");
        SequencerBlockEntity sequencer =
                placePowered(helper, MASTER, new ItemStack(ItemInit.HARD_DRIVE.get()));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
        // The original until the load replaces it: a step after a failed one still runs.
        SequencerBlockEntity[] halfWay = {sequencer};

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertReachesClient(helper, sequencer, 0, LONGEST_SECONDS);
                            CompoundTag save = saved(helper, sequencer);
                            save.putIntArray(PROGRESS_TAG, new int[] {LONGEST_TICKS / 2, 0});
                            halfWay[0] = loadedFrom(helper, sequencer, save);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () ->
                                assertReachesClient(
                                        helper, halfWay[0], HALF_PER_MILLE, LONGEST_SECONDS / 2))
                .thenSucceed();
    }

    /** Sends each menu value through the game's own packet and checks the progress and the time. */
    private static void assertReachesClient(
            GameTestHelper helper, SequencerBlockEntity sequencer, int perMille, int seconds) {
        ContainerData data = sequencer.sequencerData();
        for (int index = 0; index < data.getCount(); index++) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            ClientboundContainerSetDataPacket.STREAM_CODEC.encode(
                    buffer, new ClientboundContainerSetDataPacket(1, index, data.get(index)));
            helper.assertValueEqual(
                    ClientboundContainerSetDataPacket.STREAM_CODEC.decode(buffer).getValue(),
                    data.get(index),
                    "menu value " + index + " on the client");
        }
        helper.assertValueEqual(progress(sequencer), perMille, "progress of the long run");
        helper.assertValueEqual(secondsLeft(sequencer), seconds, "seconds left of the long run");
    }

    /**
     * With 100 % of the Tyrannosaurus on the drive, a Tyrannosaurus tube sets the value, uses
     * nothing and makes no progress; so does an Unidentified amber tube whose hidden species is the
     * Tyrannosaurus. A Velociraptor tube, and no tube, clear it.
     */
    public static void aSampleWhoseEntryIsFullSaysSo(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        SequencerBlockEntity sequencer = placePowered(helper, MASTER, driveWith(rex, 1.0));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
        DNAData amber = dna(rex, FORTY_PERCENT);
        amber.setSource(DnaSource.AMBER);
        amber.setState(DnaState.UNIDENTIFIED);

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertFull(helper, sequencer, true, "with a tube of a full entry");
                            helper.assertValueEqual(progress(sequencer), 0, "progress");
                            helper.assertValueEqual(samples(sequencer), 1, "samples");
                            helper.assertValueEqual(sequencer.powerDraw(), 0, "draw");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT,
                                    sample(ItemInit.TEST_TUBE_ITEM.get(), amber));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertFull(helper, sequencer, true, "with an amber tube");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT,
                                    tube(EntityInit.VELOCIRAPTOR.get(), FORTY_PERCENT));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertFull(helper, sequencer, false, "with a Velociraptor tube");
                            helper.assertTrue(progress(sequencer) > 0, "the run did not start");
                            sequencer.setItem(SequencerMachine.SLOT_STORAGE, driveWith(rex, 1.0));
                            sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY);
                            assertFull(helper, sequencer, false, "with no tube");
                        })
                .thenSucceed();
    }

    /**
     * Two 40 % tubes on a drive with 90 %: the first run fills the entry, and in the same tick the
     * value says so for the tube that is left, also after a save and a load.
     */
    public static void theRunThatFillsAnEntrySaysSoForTheNextTube(GameTestHelper helper) {
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        SequencerBlockEntity sequencer =
                placePowered(helper, SECOND_MASTER, driveWith(rex, NINETY_PERCENT));
        ItemStack tube = rexTube();
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copyWithCount(2));
        assertFull(helper, sequencer, false, "before the first run");

        helper.startSequence()
                .thenWaitUntil(() ->
                        assertDna(
                                helper,
                                sequencer,
                                storageName(tube),
                                DriveData.FULL_HUNDREDTHS,
                                "after the first run"))
                .thenExecute(() -> {
                    helper.assertValueEqual(samples(sequencer), 1, "samples after the first run");
                    assertFull(helper, sequencer, true, "after the first run");
                    assertFull(
                            helper,
                            loadedFrom(helper, sequencer, saved(helper, sequencer)),
                            true,
                            "after a load");
                })
                .thenSucceed();
    }

    /**
     * A Sequencer with the Netherite Tank Upgrade takes 3,000 mB of water and 48 bone matter, sugar
     * and plant matter, and its menu shows these limits. One with the Diamond Tank Upgrade takes
     * 2,500 mB and 40. The tank slot takes both upgrades.
     */
    public static void aNetheriteTankHoldsMoreThanADiamondOne(GameTestHelper helper) {
        Item diamondTank = ItemInit.DIAMOND_TANK_UPGRADE.get();
        Item netheriteTank = ItemInit.NETHERITE_TANK_UPGRADE.get();
        SequencerBlockEntity diamond = placeWithTank(helper, MASTER, diamondTank);
        SequencerBlockEntity netherite = placeWithTank(helper, SECOND_MASTER, netheriteTank);

        GameTestSequence sequence = helper.startSequence();
        for (int bucket = 0; bucket < WATER_BUCKETS; bucket++) {
            sequence.thenExecute(
                            () -> {
                                putWaterBucket(diamond);
                                putWaterBucket(netherite);
                            })
                    .thenIdle(INTAKE_TICKS);
        }
        sequence.thenExecute(
                        () -> {
                            assertTankRoom(
                                    helper, diamond, diamondTank, DIAMOND_WATER_MB, DIAMOND_MATTER);
                            assertTankRoom(
                                    helper,
                                    netherite,
                                    netheriteTank,
                                    NETHERITE_WATER_MB,
                                    NETHERITE_MATTER);
                        })
                .thenSucceed();
    }

    private static void putWaterBucket(SequencerBlockEntity sequencer) {
        sequencer.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
    }

    /** Places a Sequencer with the tank upgrade and a full stack of each matter. */
    private static SequencerBlockEntity placeWithTank(
            GameTestHelper helper, BlockPos master, Item tank) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, master);
        ItemStack upgrade = new ItemStack(tank);
        helper.assertTrue(
                sequencer.canPlaceItem(SequencerMachine.SLOT_TANK, upgrade),
                "the tank slot refuses " + tank);
        sequencer.setItem(SequencerMachine.SLOT_TANK, upgrade);
        sequencer.setItem(
                SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL, FULL_STACK));
        sequencer.setItem(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, FULL_STACK));
        sequencer.setItem(
                SequencerMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, FULL_STACK));
        return sequencer;
    }

    /** Checks the limits that the menu shows and the levels that the Sequencer took. */
    private static void assertTankRoom(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            Item tank,
            int waterMb,
            int matter) {
        ContainerData data = sequencer.sequencerData();
        String with = " with " + tank;
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_MAX_WATER_LEVEL), waterMb, "water room" + with);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_WATER_LEVEL), waterMb, "water" + with);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_MAX_PLANT_MATTER_LEVEL),
                matter,
                "matter limit" + with);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_BONE_MATTER_LEVEL),
                matter,
                "bone matter" + with);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_SUGAR_LEVEL), matter, "sugar" + with);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL),
                matter,
                "plant matter" + with);
    }

    /** Checks that each page slot needs its machine slot to shift-click a stack out. */
    public static void eachPageSlotMapsToItsMachineSlot(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var menu = new SequencerMenu(1, inventory, sequencer);
        menu.storageSlot.set(new ItemStack(ItemInit.HARD_DRIVE.get()));
        menu.dnaInputSlot.set(rexTube());
        menu.emptyVialOutputSlot.set(new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        menu.waterInputSlot.set(new ItemStack(Items.WATER_BUCKET));
        menu.boneMatterInputSlot.set(new ItemStack(Items.BONE_MEAL, FULL_STACK));
        menu.sugarInputSlot.set(new ItemStack(Items.SUGAR, FULL_STACK));
        menu.plantMatterInputSlot.set(new ItemStack(Items.OAK_LEAVES, FULL_STACK));
        menu.embryoInputSlot.set(SequencerGameTests.birdEmbryos(1));
        menu.synthesisOutputSlot.set(rexTube());
        menu.chipSlot.set(new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
        menu.tankSlot.set(new ItemStack(ItemInit.NETHERITE_TANK_UPGRADE.get()));
        helper.assertValueEqual(menu.chipDisplaySlot.getContainerSlot(), 9, "chip slot");
        helper.assertValueEqual(menu.tankDisplaySlot.getContainerSlot(), 10, "tank slot");

        int checked = 0;
        for (Slot pageSlot : menu.slots) {
            if (!(pageSlot instanceof CloneDisplaySlot)) {
                continue;
            }
            String label = "page slot " + pageSlot.index;
            Slot machineSlot = menu.getSlot(pageSlot.getContainerSlot());
            helper.assertTrue(
                    machineSlot.index < SequencerMachine.SLOT_COUNT
                            && machineSlot.container == pageSlot.container,
                    label + " does not point to a machine slot");
            helper.assertValueEqual(
                    machineSlot.getContainerSlot(), pageSlot.getContainerSlot(), label);

            inventory.clearContent();
            ItemStack stack = pageSlot.getItem().copy();
            helper.assertTrue(!stack.isEmpty(), label + " started empty");
            menu.clicked(pageSlot.index, 0, ContainerInput.QUICK_MOVE, player);
            helper.assertTrue(
                    inventory.isEmpty() && ItemStack.matches(stack, machineSlot.getItem()),
                    label + " moved the stack directly");

            menu.clicked(machineSlot.index, 0, ContainerInput.QUICK_MOVE, player);
            helper.assertTrue(!pageSlot.hasItem(), label + " still holds an item");
            helper.assertTrue(
                    menu.inventorySlots.stream()
                            .anyMatch(slot -> ItemStack.matches(stack, slot.getItem())),
                    label + " did not send " + stack + " to the inventory");
            checked++;
        }
        helper.assertValueEqual(checked, PAGE_SLOT_COUNT, "page slots checked");
        helper.succeed();
    }

    private static ItemStack driveWith(EntityType<?> species, double fraction) {
        ItemStack drive = new ItemStack(ItemInit.SSD.get());
        DriveData.EMPTY.withSample(dna(species, fraction)).saveTo(drive);
        return drive;
    }

    private static void assertFull(
            GameTestHelper helper, SequencerBlockEntity sequencer, boolean full, String when) {
        helper.assertValueEqual(
                sequencer.sequencerData().get(SequencerBlockEntity.DATA_SAMPLE_FULL),
                full ? 1 : 0,
                "the value of a sample whose entry is full, " + when);
    }
}
