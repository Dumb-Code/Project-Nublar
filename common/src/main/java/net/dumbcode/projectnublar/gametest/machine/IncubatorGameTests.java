package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.DUE;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertQuarterSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertRests;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.assertWait;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.laid;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.now;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.reach;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorArmGameTests.withEggs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.QUARTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.RIGHT_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.SECOND;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertGone;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertKind;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.build;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.cell;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.click;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.client;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.contentPackets;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.count;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.creative;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.drag;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.drops;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.editSave;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.eggs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.energy;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBed;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.finish;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.genome;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.halfTurnsInPlace;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.masterOf;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.nineSpot;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.open;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.plantMatter;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.progress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.putEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.ready;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.reload;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.rexEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setCount;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setGenome;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.spectator;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.takeIn;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.tick;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.usePart;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.RETURN;
import static net.dumbcode.projectnublar.incubator.rule.ArmEvent.Kind.TURN;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.block.entity.IncubatorSounds;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.MachineBlockEntity.TaskRow;
import net.dumbcode.projectnublar.network.c2s.MoveIncubatorEggPacket;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

/**
 * The Incubator's assembly, the eggs that a player puts on its bed and moves there, its sounds, and
 * a copy into another world. {@link IncubatorRunGameTests}, {@link IncubatorSupplyGameTests} and
 * {@link IncubatorScreenGameTests} hold its run, its supplies and what shows.
 */
public final class IncubatorGameTests {
    private static final int PARTS = 5;
    private static final EggSpot[] NO_EGGS = new EggSpot[0];

    /** A pane x whose egg would cut the one in the middle, 13.77 px in the model. */
    private static final int NEAR_PX = 60;

    /**
     * The pane y of two eggs at {@link IncubatorFixtures#MID_PX}, one behind the other. However the
     * two lean, a third egg fits at {@link IncubatorFixtures#RIGHT_PX} between them.
     */
    private static final int BACK_PY = 35;

    private static final int FRONT_PY = 85;

    /** The count of an egg that dies in its next stalled tick, which is the 6,000th. */
    private static final int LAST_STALLED_TICK = 5999;

    /** No random gives a roll below 0. It fails also a genome with no risk. */
    private static final float FAILING_ROLL = -1;

    private IncubatorGameTests() {
        throw new AssertionError("No instances");
    }

    // The assembly.

    /** Each part after the base stays in the hand until the part before it stands. */
    public static void theIncubatorPartsGoOnOnlyInTheirOrder(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, MASTER);
        for (int part = 1; part < PARTS; part++) {
            player.setItemInHand(
                    InteractionHand.MAIN_HAND,
                    new ItemStack(BlockInit.INCUBATOR.partItems().get(part).get()));
            use(helper, player, MASTER.below(), Direction.UP);
            assertGone(helper, MASTER);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "part with no base");
        }
        for (int part = 0; part < PARTS; part++) {
            usePart(helper, player, MASTER, part);
            var incubator = helper.getBlockEntity(MASTER, IncubatorBlockEntity.class);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "part " + part + " in the hand");
            int placed = (1 << (part + 1)) - 1;
            helper.assertValueEqual(incubator.partsMask(), placed, "parts");
            helper.assertValueEqual(incubator.isAssembled(), part == PARTS - 1, "assembled");
            for (int later = part + 2; later < PARTS; later++) {
                usePart(helper, player, MASTER, later);
                helper.assertValueEqual(
                        player.getMainHandItem().getCount(), 1, "early part " + later);
                helper.assertValueEqual(incubator.partsMask(), placed, "parts after " + later);
            }
        }
        helper.succeed();
    }

    /** Four of the five parts give a machine that has no screen and takes no plant matter. */
    public static void anUnfinishedIncubatorOpensNoScreenAndTakesNothingFromAHopper(
            GameTestHelper helper) {
        var full = place(helper, SECOND);
        var visitor = makeMenuPlayer(helper, SECOND);
        for (int cell = 0; cell < 4; cell++) {
            open(helper, visitor, cell(SECOND, cell));
            visitor.closeContainer();
        }
        var unfinished = build(helper, MASTER, PARTS - 1);
        var player = makeMenuPlayer(helper, MASTER);
        use(helper, player, MASTER, Direction.NORTH);
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "a screen with no arm");
        var first = MachineFrameworkGameTests.placeHopper(helper, MASTER.above(2), Direction.DOWN);
        var other = MachineFrameworkGameTests.placeHopper(helper, SECOND.above(2), Direction.DOWN);
        first.setItem(0, new ItemStack(Items.OAK_LEAVES));
        other.setItem(0, new ItemStack(Items.OAK_LEAVES));
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            assertStack(
                                    helper, first.getItem(0), Items.OAK_LEAVES, 1, "the hopper");
                            helper.assertTrue(
                                    unfinished.isEmpty() && unfinished.plantMatter() == 0,
                                    "the unfinished Incubator took a leaf");
                            helper.assertTrue(
                                    other.isEmpty() && full.plantMatter() == 1,
                                    "the finished Incubator took no leaf");
                        })
                .thenSucceed();
    }

    /** Both creative items place every part and fill the buffer. */
    public static void theCreativePairPlacesAFullIncubator(GameTestHelper helper) {
        var plain = place(helper, MASTER);
        var best = creative(helper, SECOND, BlockInit.INCUBATOR.maxUpgradedItem().get(), 0);
        for (var incubator : List.of(plain, best)) {
            helper.assertTrue(incubator.isAssembled(), "missing parts");
            energy(helper, incubator, 1000);
        }
        helper.assertTrue(plain.isEmpty(), "the plain Incubator has an upgrade");
        assertStack(helper, best.getItem(SLOT_BULB), ItemInit.HOT_BULB.get(), 1, "the bulb slot");
        assertStack(
                helper,
                best.getItem(SLOT_CONTAINER),
                ItemInit.LARGE_CONTAINER_UPGRADE.get(),
                1,
                "the container slot");
        helper.succeed();
    }

    /** Breaks another cell of each of four full Incubators and counts the loose items twice. */
    public static void
            aSurvivalBreakOfAnyCellDropsTheIncubatorsEggsSlotsUpgradesAndAllFivePartsOnce(
                    GameTestHelper helper) {
        List<BlockPos> masters =
                List.of(MASTER, MASTER.east(10), MASTER.south(10), MASTER.east(10).south(10));
        for (int i = 0; i < 4; i++) {
            BlockPos master = masters.get(i);
            var incubator = place(helper, master);
            for (int egg = 0; egg < 3; egg++) {
                incubator.setItem(egg, rexEgg());
            }
            plantMatter(incubator, 20);
            incubator.setItem(SLOT_BULB, new ItemStack(ItemInit.WARM_BULB.get()));
            incubator.setItem(
                    SLOT_CONTAINER, new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()));
            MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, cell(master, i));
            assertGone(helper, master);
            assertAllDropped(helper, master);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        4,
                        () -> {
                            for (BlockPos master : masters) {
                                assertAllDropped(helper, master);
                            }
                        })
                .thenSucceed();
    }

    private static void assertAllDropped(GameTestHelper helper, BlockPos master) {
        Map<Item, Integer> expected = new HashMap<>();
        expected.put(ItemInit.UNINCUBATED_EGG.get(), 3);
        expected.put(Items.OAK_LEAVES, 20);
        expected.put(ItemInit.WARM_BULB.get(), 1);
        expected.put(ItemInit.SMALL_CONTAINER_UPGRADE.get(), 1);
        for (var part : BlockInit.INCUBATOR.partItems()) {
            expected.put(part.get(), 1);
        }
        helper.assertValueEqual(drops(helper, master), expected, "drops at " + master);
    }

    /** Two Incubators side by side: the break of one takes no cell and no item of the other. */
    public static void breakingOneIncubatorLeavesItsNeighbourWhole(GameTestHelper helper) {
        BlockPos besideIt = MASTER.east(2);
        place(helper, MASTER);
        var neighbour = place(helper, besideIt);
        neighbour.setItem(0, rexEgg());
        MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, MASTER);
        assertGone(helper, MASTER);
        helper.startSequence()
                .thenExecuteAfter(
                        4,
                        () -> {
                            for (int cell = 0; cell < 4; cell++) {
                                helper.assertFalse(
                                        helper.getBlockState(cell(besideIt, cell)).isAir(),
                                        "cell " + cell + " of the neighbour is gone");
                            }
                            helper.assertTrue(
                                    neighbour.isAssembled() && !neighbour.isRemoved(),
                                    "the neighbour is not whole");
                            assertKind(helper, neighbour, 0, EggKind.INCUBATING);
                        })
                .thenSucceed();
    }

    // The eggs on the bed.

    /** The egg stands at the nest point of the click, in a direction that the arm can reach. */
    public static void anIncubatorEggGoesToTheSpotOfTheClick(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(rexEgg().copyWithCount(3));
        click(player, menu, MID_PX, MID_PY);

        IncubatorFixtures.assertEgg(helper, incubator.getItem(0), 1, 0, "place 0");
        assertStack(helper, menu.getCarried(), ItemInit.UNINCUBATED_EGG.get(), 2, "the cursor");
        assertKind(helper, incubator, 0, EggKind.INCUBATING);
        helper.assertValueEqual(
                incubator.eggSpecies(0), EntityInit.TYRANNOSAURUS_REX.get(), "species");
        assertQuarterSpin(helper, incubator, 0);
        EggSpot spot = incubator.eggSpot(0);
        helper.assertTrue(spot != null, "the egg has no spot");
        // 7.5 + 50 / 141 x 17, and the middle of the depth.
        assertSpot(helper, spot, 13.528_4F);
        helper.assertValueEqual(spot.shape(), EggShapes.TYRANNOSAURUS, "the egg's model");
        helper.assertTrue(ArmClearance.fits(spot, NO_EGGS, 0), "no room for the arm: " + spot);
        helper.succeed();
    }

    private static void assertSpot(GameTestHelper helper, EggSpot spot, float x) {
        helper.assertTrue(
                Math.abs(spot.x() - x) < 0.001F && Math.abs(spot.z()) < 0.001F,
                "the spot is " + spot + ", not at x " + x + " and z 0");
    }

    /** Nine eggs of five models are the most; so are nine eggs that leave room on the bed. */
    public static void aTenthEggIsRefusedByTheIncubator(GameTestHelper helper) {
        var mixed = place(helper, MASTER);
        fillBed(helper, mixed);
        mixed.removeItem(4, 1);
        int px = IncubatorRules.paneX(nineSpot(4).x());
        int py = IncubatorRules.paneY(nineSpot(4).z());
        helper.assertValueEqual(putEgg(helper, mixed, rexEgg(), px, py), 4, "the free place");
        assertNoTenth(helper, mixed, px, py);

        // Eggs that no click put on the bed take no room, so only their number refuses the tenth.
        var counted = place(helper, SECOND);
        for (int place = 0; place < 9; place++) {
            counted.setItem(place, rexEgg());
        }
        assertNoTenth(helper, counted, MID_PX, MID_PY);
        counted.removeItem(8, 1);
        helper.assertValueEqual(
                putEgg(helper, counted, rexEgg(), MID_PX, MID_PY), 8, "the ninth place");
        helper.succeed();
    }

    private static void assertNoTenth(
            GameTestHelper helper, IncubatorBlockEntity incubator, int px, int py) {
        var player = makeMenuPlayer(helper, masterOf(helper, incubator));
        var menu = open(helper, player, incubator);
        menu.setCarried(rexEgg());
        click(player, menu, px, py);
        helper.assertValueEqual(menu.getCarried().getCount(), 1, "the tenth egg on the cursor");
        helper.assertValueEqual(eggs(incubator), 9, "eggs on the bed");
    }

    /** The raised leaves are no obstacle: an egg goes where they stand. */
    public static void anEggInTheLeavesIsPlaced(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        takeIn(helper, incubator, 1);
        helper.assertTrue(incubator.bedded(), "no leaves in the nest");
        // The nest point (16.06, 5.10), in the ring of the leaf strips.
        putEgg(helper, incubator, rexEgg(), 79, 42);
        helper.succeed();
    }

    /** An egg 0.24 px beside another one is refused, and one 5 px beside it is not. */
    public static void anEggThatCutsAnotherIsRefused(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(rexEgg());
        click(player, menu, NEAR_PX, MID_PY);
        assertRefused(helper, incubator, menu, 1);
        click(player, menu, RIGHT_PX, MID_PY);
        helper.assertTrue(menu.getCarried().isEmpty(), "no room 5 px beside the egg");
        helper.assertValueEqual(eggs(incubator), 2, "eggs on the bed");
        helper.succeed();
    }

    /** Checks that one egg is still on the cursor and that the bed has as many as before. */
    private static void assertRefused(
            GameTestHelper helper, IncubatorBlockEntity incubator, IncubatorMenu menu, int eggs) {
        assertStack(helper, menu.getCarried(), ItemInit.UNINCUBATED_EGG.get(), 1, "the cursor");
        helper.assertValueEqual(eggs(incubator), eggs, "eggs on the bed");
    }

    /** The last rows of the pane that take an egg are py 30 and py 90. */
    public static void aPlaceUnderTheSlotsOrTheChipIsRefused(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        int[] inside = {30, 90};
        int[] outside = {29, 91};
        for (int i = 0; i < 2; i++) {
            menu.setCarried(rexEgg());
            click(player, menu, MID_PX, outside[i]);
            assertRefused(helper, incubator, menu, 0);
            click(player, menu, MID_PX, inside[i]);
            helper.assertTrue(menu.getCarried().isEmpty(), "py " + inside[i] + " is refused");
            incubator.removeItem(0, 1);
        }
        helper.succeed();
    }

    /** A refusal changes nothing on the server and sends the client all its slots again. */
    public static void aRefusedEggLeavesTheCursorTheBedAndTheGaugeAsTheyWere(
            GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        tick(helper, incubator);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(rexEgg().copyWithCount(2));
        ItemStack cursor = menu.getCarried().copy();
        ItemStack onBed = incubator.getItem(0).copy();
        EggSpot spot = incubator.eggSpot(0);
        int sent = contentPackets(player);

        click(player, menu, NEAR_PX, MID_PY);

        helper.assertTrue(ItemStack.matches(menu.getCarried(), cursor), "the cursor changed");
        helper.assertTrue(ItemStack.matches(incubator.getItem(0), onBed), "the egg changed");
        helper.assertValueEqual(incubator.eggSpot(0), spot, "the spot");
        helper.assertValueEqual(eggs(incubator), 1, "eggs on the bed");
        helper.assertValueEqual(incubator.plantMatter(), 64, "the gauge");
        assertProgress(helper, incubator, 0, 1);
        helper.assertValueEqual(contentPackets(player), sent + 1, "the packets with every slot");

        click(player, menu, RIGHT_PX, MID_PY);
        helper.assertValueEqual(menu.getCarried().getCount(), 1, "the cursor after a good click");
        helper.succeed();
    }

    /** The id of a screen that the player has closed since. */
    public static void aPacketWithAnotherMenuIdPlacesNothing(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var old = open(helper, player, MASTER);
        player.closeContainer();
        var menu = open(helper, player, MASTER);
        helper.assertTrue(old.containerId != menu.containerId, "both screens have one id");
        menu.setCarried(rexEgg());
        click(player, old, MID_PX, MID_PY);
        assertRefused(helper, incubator, menu, 0);
        click(player, menu, MID_PX, MID_PY);
        helper.assertValueEqual(eggs(incubator), 1, "eggs after the click in the open screen");
        helper.succeed();
    }

    /** A spectator can open the screen but changes nothing. */
    public static void aSpectatorPlacesNothing(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        incubator.removeItem(0, 1);
        ServerPlayer watcher = spectator(helper, MASTER);
        var menu = open(helper, watcher, MASTER);
        menu.setCarried(rexEgg());
        click(watcher, menu, MID_PX, MID_PY);
        assertRefused(helper, incubator, menu, 0);
        helper.succeed();
    }

    /** The screen is still open, but the player stands 12 blocks away. */
    public static void aPlayerOutOfReachPlacesNothing(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(rexEgg());
        MachineFrameworkGameTests.standAt(helper, player, MASTER, 12);
        click(player, menu, MID_PX, MID_PY);
        assertRefused(helper, incubator, menu, 0);
        MachineFrameworkGameTests.standAt(helper, player, MASTER, 2);
        click(player, menu, MID_PX, MID_PY);
        helper.assertValueEqual(eggs(incubator), 1, "eggs after the click in reach");
        helper.succeed();
    }

    /** The second of two equal clicks finds the spot taken. */
    public static void theSamePacketTwicePlacesOneEgg(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        menu.setCarried(rexEgg().copyWithCount(2));
        click(player, menu, MID_PX, MID_PY);
        click(player, menu, MID_PX, MID_PY);
        assertRefused(helper, incubator, menu, 1);
        assertStack(helper, incubator.getItem(0), ItemInit.UNINCUBATED_EGG.get(), 1, "place 0");
        helper.assertTrue(incubator.getItem(1).isEmpty(), "a second place has an egg");
        helper.succeed();
    }

    /** Eggs that could never hatch stay on the cursor. */
    public static void anEggWithNoGenomeOrAnUnknownSpeciesIsNotPlaced(GameTestHelper helper) {
        ItemStack blank = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        ItemStack cow = rexEgg();
        CompoundTag genome = genome(helper, cow);
        genome.putString("baseDino", "minecraft:cow");
        setGenome(cow, genome);
        assertNotPlaced(helper, List.of(blank, cow));
    }

    /** Only a printed egg that is not incubated yet goes on the bed. */
    public static void aStackThatIsNoUnincubatedEggIsNotPlaced(GameTestHelper helper) {
        ItemStack incubated = new ItemStack(ItemInit.INCUBATED_EGG.get());
        setGenome(incubated, genome(helper, rexEgg()));
        assertNotPlaced(
                helper,
                List.of(
                        incubated,
                        new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()),
                        new ItemStack(Items.OAK_LEAVES),
                        new ItemStack(Items.EGG)));
    }

    /** The unincubated egg of each species in the Eggs tab lies on the bed with its mark. */
    public static void anEggFromTheTabGoesOnTheBed(GameTestHelper helper) {
        var level = helper.getLevel();
        var tab = CreativeTabInit.EGG_TAB.get();
        tab.buildContents(
                new CreativeModeTab.ItemDisplayParameters(
                        level.enabledFeatures(), false, level.registryAccess()));
        var incubator = place(helper, MASTER);
        int placed = 0;
        for (ItemStack egg : List.copyOf(tab.getDisplayItems())) {
            if (!egg.is(ItemInit.UNINCUBATED_EGG.get())) {
                continue;
            }
            putEgg(helper, incubator, egg, MID_PX, MID_PY);
            ItemStack onBed = incubator.getItem(0);
            helper.assertTrue(ItemStack.matches(onBed, egg), egg + " became " + onBed);
            helper.assertTrue(
                    onBed.getOrDefault(DataComponentInit.SURE_HATCH.get(), false),
                    "no mark on " + onBed);
            incubator.removeItem(0, 1);
            placed++;
        }
        helper.assertValueEqual(placed, 6, "unincubated eggs of the tab");
        helper.succeed();
    }

    private static void assertNotPlaced(GameTestHelper helper, List<ItemStack> stacks) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        for (ItemStack stack : stacks) {
            menu.setCarried(stack.copy());
            click(player, menu, MID_PX, MID_PY);
            helper.assertTrue(
                    ItemStack.matches(menu.getCarried(), stack), "the cursor lost " + stack);
            helper.assertTrue(incubator.isEmpty(), "the bed took " + stack);
        }
        menu.setCarried(rexEgg());
        click(player, menu, MID_PX, MID_PY);
        helper.assertValueEqual(eggs(incubator), 1, "a printed egg at the same place");
        helper.succeed();
    }

    /** The old save looked an egg up by its stack, so the second of two equal eggs was lost. */
    public static void twoEqualEggsAreBothSavedAndLoaded(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        putEgg(helper, incubator, rexEgg(), RIGHT_PX, MID_PY);
        helper.assertTrue(
                ItemStack.matches(incubator.getItem(0), incubator.getItem(1)), "unequal eggs");
        EggSpot first = incubator.eggSpot(0);
        EggSpot second = incubator.eggSpot(1);
        var copy = reload(helper, incubator);
        helper.assertValueEqual(eggs(copy), 2, "eggs after the reload");
        for (int place = 0; place < 2; place++) {
            IncubatorFixtures.assertEgg(helper, copy.getItem(place), 1, 0, "place " + place);
        }
        helper.assertValueEqual(copy.eggSpot(0), first, "the first spot");
        helper.assertValueEqual(copy.eggSpot(1), second, "the second spot");
        helper.succeed();
    }

    /** The hoppers do work: the upper one passes a leaf, and one under a barrel pulls an egg. */
    public static void aHopperTakesNoEggFromTheIncubatorAndPutsNoneOn(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        var above = MachineFrameworkGameTests.placeHopper(helper, MASTER.above(2), Direction.DOWN);
        above.setItem(0, rexEgg());
        above.setItem(1, new ItemStack(Items.OAK_LEAVES));
        var below = MachineFrameworkGameTests.placeHopper(helper, MASTER.below(), Direction.EAST);
        BlockPos control = SECOND;
        helper.setBlock(control, Blocks.BARREL);
        helper.getBlockEntity(control, BarrelBlockEntity.class).setItem(0, rexEgg());
        var underBarrel =
                MachineFrameworkGameTests.placeHopper(helper, control.below(), Direction.EAST);
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertTrue(above.getItem(1).isEmpty(), "the leaf did not go in");
                            helper.assertValueEqual(above.getItem(0).getCount(), 1, "upper hopper");
                            helper.assertValueEqual(eggs(incubator), 1, "eggs on the bed");
                            helper.assertTrue(below.isEmpty(), "the lower hopper took an egg");
                            helper.assertFalse(underBarrel.isEmpty(), "a hopper takes no egg");
                        })
                .thenSucceed();
    }

    /** One of two dead eggs is taken: the sync that says so goes out within 2 ticks. */
    public static void aRemovedEggIsGoneFromTheUpdateTag(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        for (int place = 0; place < 2; place++) {
            incubator.setItem(place, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
        }
        int[] sent = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertKind(helper, client(helper, incubator), 1, EggKind.DEAD);
                            sent[0] = incubator.syncsSent();
                            incubator.removeItem(1, 1);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(incubator.syncsSent(), sent[0] + 1, "syncs");
                            var copy = client(helper, incubator);
                            assertKind(helper, copy, 0, EggKind.DEAD);
                            assertKind(helper, copy, 1, EggKind.NONE);
                        })
                .thenSucceed();
    }

    // The eggs that move.

    /** A drag changes the spot of an egg and nothing else of it. */
    public static void aMovedIncubatorEggKeepsItsPlaceItsProgressItsStallAndItsTurnWait(
            GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        setProgress(helper, incubator, 0, QUARTER);
        setCount(helper, incubator, 0, "stall", 100);
        setCount(helper, incubator, 0, "turn_wait", 200);
        ItemStack egg = incubator.getItem(0).copy();
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);

        drag(player, menu, 0, RIGHT_PX, MID_PY);

        // 7.5 + 92 / 141 x 17.
        assertSpot(helper, incubator.eggSpot(0), 18.592_2F);
        helper.assertTrue(ItemStack.matches(incubator.getItem(0), egg), "the egg changed");
        helper.assertValueEqual(eggs(incubator), 1, "eggs on the bed");
        assertProgress(helper, incubator, 0, QUARTER);
        helper.assertValueEqual(count(helper, incubator, 0, "stall"), 100, "stalled ticks");
        helper.assertValueEqual(count(helper, incubator, 0, "turn_wait"), 200, "turn wait");
        helper.succeed();
    }

    /** An egg that is dropped on another egg stays where it was. */
    public static void aMoveOntoASpotThatDoesNotFitChangesNothing(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        putEgg(helper, incubator, rexEgg(), RIGHT_PX, MID_PY);
        setProgress(helper, incubator, 1, QUARTER);
        setCount(helper, incubator, 1, "stall", 100);
        setCount(helper, incubator, 1, "turn_wait", 200);
        EggSpot before = incubator.eggSpot(1);
        ItemStack egg = incubator.getItem(1).copy();
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        int sent = contentPackets(player);
        drag(player, menu, 1, NEAR_PX, MID_PY);
        helper.assertValueEqual(incubator.eggSpot(1), before, "the spot after a bad drag");
        helper.assertTrue(ItemStack.matches(incubator.getItem(1), egg), "the egg changed");
        assertProgress(helper, incubator, 1, QUARTER);
        helper.assertValueEqual(count(helper, incubator, 1, "stall"), 100, "stalled ticks");
        helper.assertValueEqual(count(helper, incubator, 1, "turn_wait"), 200, "turn wait");
        helper.assertValueEqual(contentPackets(player), sent + 1, "the packets with every slot");
        // The same drag fits once the other egg is gone.
        incubator.removeItem(0, 1);
        drag(player, menu, 1, NEAR_PX, MID_PY);
        assertSpot(helper, incubator.eggSpot(1), 13.769_5F);
        helper.succeed();
    }

    /** An egg can move by one pane pixel: it does not cut itself. */
    public static void aMoveMayUseTheRoomOfItsOwnOldSpot(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        var player = makeMenuPlayer(helper, MASTER);
        drag(player, open(helper, player, MASTER), 0, MID_PX + 1, MID_PY);
        assertSpot(helper, incubator.eggSpot(0), 13.648_9F);
        helper.succeed();
    }

    /** Only an egg that still incubates moves. */
    public static void aMoveOfAnEmptyOrAReadyPlaceIsRefused(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        drag(player, menu, 0, RIGHT_PX, MID_PY);
        assertSpot(helper, incubator.eggSpot(0), 18.592_2F);

        drag(player, menu, 1, MID_PX, MID_PY);
        helper.assertValueEqual(eggs(incubator), 1, "eggs after the drag of an empty place");
        helper.assertTrue(incubator.eggSpot(1) == null, "an empty place got a spot");

        finish(helper, incubator, 1);
        assertKind(helper, incubator, 0, EggKind.READY);
        EggSpot spot = incubator.eggSpot(0);
        drag(player, menu, 0, MID_PX, MID_PY);
        helper.assertValueEqual(incubator.eggSpot(0), spot, "the spot of the ready egg");
        helper.assertTrue(
                incubator.getItem(SLOT_PLANT_MATTER).isEmpty(), "plant matter left in its slot");
        helper.succeed();
    }

    /**
     * The floating panel has a row for each egg, on the client too, and none for an empty place.
     */
    public static void theIncubatorAnswersByWhatLiesInThePlace(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        assertRows(helper, incubator);
        plantMatter(incubator, 2);
        putEgg(helper, incubator, rexEgg(), MID_PX, BACK_PY);
        putEgg(helper, incubator, rexEgg(), MID_PX, FRONT_PY);
        assertRows(helper, incubator, TaskRow.BAR, TaskRow.BAR);

        incubator.queueRolls(new float[] {1, FAILING_ROLL});
        finish(helper, incubator, 2);
        putEgg(helper, incubator, rexEgg(), RIGHT_PX, MID_PY);
        assertRows(helper, incubator, TaskRow.DONE, TaskRow.FAILED, TaskRow.BAR);

        incubator.removeItem(0, 1);
        assertRows(helper, incubator, TaskRow.HIDDEN, TaskRow.FAILED, TaskRow.BAR);
        helper.succeed();
    }

    /** Checks the first rows of the machine and of its client copy; the others are hidden. */
    private static void assertRows(
            GameTestHelper helper, IncubatorBlockEntity incubator, TaskRow... rows) {
        for (var side : List.of(incubator, client(helper, incubator))) {
            for (int place = 0; place < IncubatorRules.EGG_PLACES; place++) {
                TaskRow row = place < rows.length ? rows[place] : TaskRow.HIDDEN;
                helper.assertValueEqual(side.taskRow(place), row, "the row of place " + place);
            }
        }
    }

    /**
     * One player drags the egg of place 0. Before that packet comes, another player takes the egg
     * and puts a new one down with the same click, which gets place 0 again.
     */
    public static void aLateDragDoesNotMoveTheEggOfAnotherPlayer(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        putEgg(helper, incubator);
        var dragger = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, dragger, MASTER);
        int dragged = client(helper, incubator).eggNumber(0);

        var other = makeMenuPlayer(helper, MASTER);
        var otherMenu = open(helper, other, MASTER);
        otherMenu.clicked(0, 0, ContainerInput.PICKUP, other);
        assertKind(helper, incubator, 0, EggKind.NONE);
        otherMenu.setCarried(rexEgg());
        click(other, otherMenu, MID_PX, MID_PY);
        assertKind(helper, incubator, 0, EggKind.INCUBATING);

        EggSpot spot = incubator.eggSpot(0);
        int sent = contentPackets(dragger);
        new MoveIncubatorEggPacket(menu.containerId, 0, dragged, RIGHT_PX, MID_PY).handle(dragger);
        helper.assertValueEqual(incubator.eggSpot(0), spot, "the spot of the other player's egg");
        helper.assertValueEqual(contentPackets(dragger), sent + 1, "the packets with every slot");

        // A drag of the egg that lies there now goes on as before.
        drag(dragger, menu, 0, RIGHT_PX, MID_PY);
        assertSpot(helper, incubator.eggSpot(0), 18.592_2F);
        helper.succeed();
    }

    /** A new percent, a move and the end of the run refuse no drag of the same egg. */
    public static void anIncubatorEggKeepsItsNumberUntilAnotherEggComes(GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        setProgress(helper, incubator, 0, QUARTER);
        int number = incubator.eggNumber(0);
        ItemStack before = incubator.getItem(0).copy();
        tick(helper, incubator);
        helper.assertFalse(ItemStack.matches(incubator.getItem(0), before), "no new percent");
        helper.assertValueEqual(incubator.eggNumber(0), number, "the number after a percent");
        var player = makeMenuPlayer(helper, MASTER);
        drag(player, open(helper, player, MASTER), 0, RIGHT_PX, MID_PY);
        helper.assertValueEqual(incubator.eggNumber(0), number, "the number after a move");
        finish(helper, incubator, 1);
        assertKind(helper, incubator, 0, EggKind.READY);
        helper.assertValueEqual(incubator.eggNumber(0), number, "the number of the ready egg");
        incubator.setItem(0, rexEgg());
        helper.assertTrue(incubator.eggNumber(0) != number, "the next egg has the old number");
        helper.succeed();
    }

    // The sounds.

    /** Checks how often each sound event played on this Incubator; one not named never played. */
    private static void assertHeard(
            GameTestHelper helper,
            IncubatorBlockEntity incubator,
            Map<String, Integer> expected,
            String when) {
        Map<String, Integer> heard = new HashMap<>();
        heard.put("start", incubator.startSounds());
        heard.put("hum", incubator.humSounds());
        heard.put("egg_placed", incubator.eggPlacedSounds());
        heard.put("egg_done", incubator.eggDoneSounds());
        heard.put("egg_dies", incubator.eggDiesSounds());
        heard.put("arm_swing", incubator.armSounds(IncubatorSounds.ARM_SWING_ID));
        heard.put("arm_reach", incubator.armSounds(IncubatorSounds.ARM_REACH_ID));
        heard.put("arm_grip", incubator.armSounds(IncubatorSounds.ARM_GRIP_ID));
        heard.put("arm_turn", incubator.armSounds(IncubatorSounds.ARM_TURN_ID));
        heard.put("lid_open", incubator.lidOpenSounds());
        heard.put("lid_close", incubator.lidCloseSounds());
        heard.put("power_down", incubator.powerDownSounds());
        heard.values().removeIf(count -> count == 0);
        helper.assertValueEqual(heard, expected, "the sounds " + when);
    }

    /**
     * Checks the sounds since the last check: these, each as often as it is named, and no other.
     *
     * @param heard the count of each sound up to the last check; the new ones are added
     */
    private static void assertNew(
            GameTestHelper helper,
            IncubatorBlockEntity incubator,
            Map<String, Integer> heard,
            String when,
            String... events) {
        for (String event : events) {
            heard.merge(event, 1, Integer::sum);
        }
        assertHeard(helper, incubator, heard, when);
    }

    /**
     * A viewer comes and goes, an egg stalls to its death, one egg is moved and gets ready, the
     * next one fails, and the buffer is empty. A sound that plays again on a steady tick shows at
     * the next check.
     */
    public static void eachIncubatorStatePlaysItsOwnSoundEvent(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        Map<String, Integer> heard = new HashMap<>();
        var loop = incubator.definition().sounds().loop();
        helper.assertTrue(loop != null, "no hum");
        helper.assertValueEqual(loop.get().location(), IncubatorSounds.HUM_ID, "the loop");
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertNew(helper, incubator, heard, "at rest");
                            open(helper, player, MASTER);
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertNew(helper, incubator, heard, "with a viewer", "lid_open");
                            player.closeContainer();
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertNew(helper, incubator, heard, "after the viewer", "lid_close");
                            putEgg(helper, incubator);
                            assertNew(helper, incubator, heard, "of an egg", "egg_placed");
                            setCount(helper, incubator, 0, "stall", LAST_STALLED_TICK);
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertKind(helper, incubator, 0, EggKind.DEAD);
                            assertNew(helper, incubator, heard, "after the stall", "egg_dies");
                            incubator.removeItem(0, 1);
                            plantMatter(incubator, 64);
                            putEgg(helper, incubator);
                            assertNew(helper, incubator, heard, "of an egg", "egg_placed");
                            drag(player, open(helper, player, MASTER), 0, RIGHT_PX, MID_PY);
                            player.closeContainer();
                            assertSpot(helper, incubator.eggSpot(0), 18.592_2F);
                            assertNew(helper, incubator, heard, "of a moved egg");
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            assertNew(helper, incubator, heard, "in the run", "start");
                            incubator.queueRolls(new float[] {1, FAILING_ROLL});
                            finish(helper, incubator, 1);
                            assertKind(helper, incubator, 0, EggKind.READY);
                            assertNew(helper, incubator, heard, "of a good end", "egg_done");
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            // Its random direction can leave no room for the next egg.
                            incubator.removeItem(0, 1);
                            putEgg(helper, incubator);
                            assertNew(helper, incubator, heard, "of an egg", "egg_placed");
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertNew(helper, incubator, heard, "in the second run", "start");
                            finish(helper, incubator, 1);
                            assertKind(helper, incubator, 0, EggKind.DEAD);
                            assertNew(helper, incubator, heard, "of a failed end", "egg_dies");
                        })
                .thenExecuteAfter(5, () -> incubator.getEnergyStorage().setEnergy(0))
                .thenExecuteAfter(
                        20,
                        () ->
                                assertNew(
                                        helper,
                                        incubator,
                                        heard,
                                        "with an empty buffer",
                                        "power_down"))
                .thenSucceed();
    }

    /** The phases of two turns and the return are heard once each, and the lid's two ways too. */
    public static void eachMoveOfTheIncubatorArmIsHeardOnce(GameTestHelper helper) {
        var incubator = withEggs(helper, MASTER, DUE - 20, DUE - 21);
        Map<String, Integer> heard = new HashMap<>();
        helper.startSequence()
                .thenExecuteAfter(
                        10, () -> assertNew(helper, incubator, heard, "before a turn", "start"))
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 1, 100))
                .thenExecute(() ->
                        assertNew(
                                helper,
                                incubator,
                                heard,
                                "in the first turn",
                                "lid_open",
                                "arm_swing",
                                "arm_reach",
                                "arm_grip",
                                "arm_turn"))
                .thenWaitUntil(() -> reach(helper, incubator, TURN, 2, 90))
                .thenExecute(() ->
                        assertNew(
                                helper,
                                incubator,
                                heard,
                                "up to the second turn of an egg",
                                "arm_grip",
                                "arm_reach",
                                "arm_grip",
                                "arm_turn"))
                .thenWaitUntil(() -> reach(helper, incubator, RETURN, 2, 45))
                .thenExecute(() ->
                        assertNew(
                                helper,
                                incubator,
                                heard,
                                "up to the way back",
                                "arm_grip",
                                "arm_reach",
                                "arm_swing"))
                .thenWaitUntil(() -> assertRests(helper, incubator))
                .thenExecuteAfter(
                        20,
                        () -> assertNew(helper, incubator, heard, "after the return", "lid_close"))
                .thenSucceed();
    }

    /**
     * One lid is up for a turn. The other was up for a screen that nobody looks at any more. The
     * loaded arm plays only the phases that it still begins.
     */
    public static void aReloadedIncubatorWithAnOpenLidPlaysNoLidSound(GameTestHelper helper) {
        var turning = new IncubatorBlockEntity[] {withEggs(helper, MASTER, DUE)};
        var watched = new IncubatorBlockEntity[] {withEggs(helper, SECOND, 0)};
        open(helper, makeMenuPlayer(helper, SECOND), SECOND);
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, turning[0], TURN, 1, 60))
                .thenExecute(() -> {
                    helper.assertTrue(turning[0].lid().up(), "the lid is down in a turn");
                    helper.assertTrue(watched[0].lid().up(), "the lid is down for a viewer");
                    turning[0] = reload(helper, turning[0]);
                    watched[0] = reload(helper, watched[0]);
                })
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertTrue(turning[0].lid().up(), "the lid fell in the turn");
                            helper.assertFalse(watched[0].lid().up(), "the lid stayed up");
                            assertHeard(helper, turning[0], Map.of(), "of the loaded turn");
                            assertHeard(helper, watched[0], Map.of(), "of the loaded open lid");
                        })
                .thenWaitUntil(() -> assertRests(helper, turning[0]))
                .thenExecute(() ->
                        assertHeard(
                                helper,
                                turning[0],
                                Map.of(
                                        "arm_grip", 2,
                                        "arm_turn", 1,
                                        "arm_reach", 1,
                                        "arm_swing", 1,
                                        "lid_close", 1),
                                "after the return"))
                .thenSucceed();
    }

    /** The heater runs on over a load, so nobody hears it start. */
    public static void aReloadedIncubationPlaysNoStartSound(GameTestHelper helper) {
        var incubator = new IncubatorBlockEntity[] {ready(helper, MASTER)};
        int[] progress = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertHeard(
                                    helper,
                                    incubator[0],
                                    Map.of("egg_placed", 1, "start", 1),
                                    "before the load");
                            progress[0] = progress(incubator[0], 0);
                            incubator[0] = reload(helper, incubator[0]);
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            assertProgress(helper, incubator[0], 0, progress[0] + 10);
                            assertHeard(helper, incubator[0], Map.of(), "after the load");
                        })
                .thenSucceed();
    }

    // The arm of a copied Incubator.

    /**
     * A structure file can bring an Incubator from a world with a later game time, so its turn
     * starts only in the future. The arm rests then, and with power the turn starts again. The
     * swing of that turn is heard, and the lid is not: the first check after a load plays no lid
     * sound.
     */
    public static void aTurnFromAWorldWithALaterGameTimeStartsAgain(GameTestHelper helper) {
        var powered = withEggs(helper, MASTER, DUE);
        var dark = laid(helper, place(helper, SECOND), DUE);
        setSpin(helper, dark, 0, 180);
        halfTurnsInPlace(powered, 2);
        int[] wait = new int[1];
        Map<String, Integer> heard = new HashMap<>();
        Map<String, Integer> heardInTheDark = new HashMap<>();
        helper.startSequence()
                .thenWaitUntil(() -> reach(helper, dark, TURN, 1, 40))
                .thenExecute(() -> {
                    assertNew(helper, powered, heard, "before", "start", "arm_swing");
                    assertNew(helper, dark, heardInTheDark, "before", "start", "arm_swing");
                    wait[0] = count(helper, dark, 0, "turn_wait");
                    dark.getEnergyStorage().setEnergy(0);
                    startInTheFuture(helper, dark);
                    startInTheFuture(helper, powered);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertRests(helper, dark);
                            helper.assertFalse(dark.lid().up(), "the lid is up over a resting arm");
                            assertSpin(helper, dark, 0, 180);
                            assertWait(helper, dark, 0, wait[0]);
                            reach(helper, powered, TURN, 1, 0);
                            helper.assertValueEqual(
                                    powered.armEvent().startGameTime(), now(helper), "the start");
                            assertSpin(helper, powered, 0, 0);
                            helper.assertTrue(powered.lid().up(), "the lid is down in a turn");
                            assertNew(helper, powered, heard, "at the start of the new turn");
                            assertNew(helper, dark, heardInTheDark, "of the resting arm");
                        })
                .thenWaitUntil(() -> reach(helper, powered, TURN, 1, 40))
                .thenExecute(
                        () -> assertNew(helper, powered, heard, "of the new turn", "arm_swing"))
                .thenWaitUntil(() -> reach(helper, powered, RETURN, 1, 0))
                .thenExecute(() -> {
                    assertSpin(helper, powered, 0, 180);
                    assertWait(helper, powered, 0, 0);
                    assertRests(helper, dark);
                })
                .thenSucceed();
    }

    /** Loads the Incubator with a move of its arm that starts 1,000 ticks from now. */
    private static void startInTheFuture(GameTestHelper helper, IncubatorBlockEntity incubator) {
        editSave(
                helper,
                incubator,
                save ->
                        save.getCompoundOrEmpty("projectnublar")
                                .getCompoundOrEmpty("arm")
                                .putLong("start_game_time", now(helper) + 1000));
        reach(helper, incubator, TURN, 1, -1000);
    }
}
