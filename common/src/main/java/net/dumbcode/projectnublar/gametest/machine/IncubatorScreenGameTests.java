package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures.tool;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.BASE_RUN;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.RIGHT_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.SECOND;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertKind;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.assertProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.bulb;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.bulbs;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.client;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.container;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.containers;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.creative;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.finish;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.genome;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.open;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.place;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.plantMatter;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.powered;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.prepare;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.putEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.ray;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.ready;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.reload;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.rexEgg;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.sendReadings;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setGenome;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setNumber;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setProgress;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.setSpin;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.tick;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.ticksWithNoPower;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.assertStack;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.standAt;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import java.util.List;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.IncubatorState;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The Incubator's upgrades and dyes, what its clients know and what its menu says. */
public final class IncubatorScreenGameTests {
    private static final Item RED = Items.DYE.pick(DyeColor.RED);
    private static final Item BLUE = Items.DYE.pick(DyeColor.BLUE);
    private static final MachineDye BOTH = new MachineDye(DyeColor.RED, DyeColor.BLUE);

    /** A point on the outline of a north-facing Incubator, and the side that it lies on. */
    private record Surface(Vec3 point, Direction side) {}

    private static final Surface LOWER_DOME =
            new Surface(new Vec3(-0.5, 1.4, -0.125), Direction.NORTH);
    private static final Surface UPPER_DOME =
            new Surface(new Vec3(-0.5, 1.7, -0.0625), Direction.NORTH);
    private static final Surface CAP = new Surface(new Vec3(-0.5, 1.9375, 0.5), Direction.UP);
    private static final Surface PEDESTAL =
            new Surface(new Vec3(-0.5, 0.5, 0.0625), Direction.NORTH);
    private static final Surface TOWER = new Surface(new Vec3(0.6, 0.7, 0.3125), Direction.NORTH);

    private IncubatorScreenGameTests() {
        throw new AssertionError("No instances");
    }

    // The upgrades.

    /** A use on any cell and a click in the screen put in the same upgrades. */
    public static void aBulbAndAContainerGoIntoTheIncubatorByHandAndBySlot(GameTestHelper helper) {
        var byHand = place(helper, MASTER);
        var bySlot = place(helper, SECOND);
        var player = makeMenuPlayer(helper, MASTER);
        var owner = makeMenuPlayer(helper, SECOND);
        var menu = open(helper, owner, SECOND);
        for (int slot : List.of(SLOT_BULB, SLOT_CONTAINER)) {
            Item item =
                    slot == SLOT_BULB
                            ? ItemInit.WARMER_BULB.get()
                            : ItemInit.LARGE_CONTAINER_UPGRADE.get();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            use(helper, player, MASTER.above().west(), Direction.NORTH);
            menu.setCarried(new ItemStack(item));
            menu.clicked(slot, 0, ContainerInput.PICKUP, owner);
            helper.assertTrue(
                    player.getMainHandItem().isEmpty() && menu.getCarried().isEmpty(),
                    "the upgrade is not used up");
            assertStack(helper, byHand.getItem(slot), item, 1, "slot " + slot + " by hand");
            assertStack(helper, bySlot.getItem(slot), item, 1, "slot " + slot + " by a click");
        }
        helper.assertValueEqual(byHand.lampTier(), 2, "the lamp");
        helper.assertValueEqual(byHand.plantCapacity(), 200, "the limit of the gauge");
        helper.succeed();
    }

    /** Saves both upgrades and gives their tiers back. */
    public static void theIncubatorsBulbAndContainerSurviveAReload(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        bulb(incubator, bulbs().get(1));
        container(incubator, containers().get(1));
        var copy = reload(helper, incubator);
        assertStack(helper, copy.getItem(SLOT_BULB), ItemInit.WARM_BULB.get(), 1, "the bulb");
        assertStack(
                helper,
                copy.getItem(SLOT_CONTAINER),
                ItemInit.SMALL_CONTAINER_UPGRADE.get(),
                1,
                "the container");
        helper.assertValueEqual(copy.lampTier(), 1, "the lamp");
        helper.assertValueEqual(copy.plantCapacity(), 150, "the limit of the gauge");
        helper.succeed();
    }

    /** What is over the new limit stays in the gauge, and nothing more goes in. */
    public static void aSmallerContainerTakesNoPlantMatterAway(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        container(incubator, containers().get(2));
        for (int refill = 0; refill < 4; refill++) {
            plantMatter(incubator, 64);
            tick(helper, incubator);
        }
        helper.assertValueEqual(incubator.plantMatter(), 200, "the full gauge");
        container(incubator, containers().get(1));
        plantMatter(incubator, 10);
        tick(helper, incubator);
        helper.assertValueEqual(incubator.plantMatter(), 200, "the gauge over its limit");
        helper.assertValueEqual(
                incubator.getItem(SLOT_PLANT_MATTER).getCount(), 10, "leaves in the slot");
        helper.succeed();
    }

    // The dyes.

    /** Real rays at both steps of the dome, for two facings. */
    public static void aDyeOnTheIncubatorsDomeColoursOnlyTheGlass(GameTestHelper helper) {
        dyeSurfaces(helper, List.of(LOWER_DOME, UPPER_DOME), new MachineDye(null, DyeColor.RED));
    }

    /** Real rays at the lamp cap, the pedestal and the tower, for two facings. */
    public static void aDyeOnThePedestalColoursOnlyTheBody(GameTestHelper helper) {
        dyeSurfaces(helper, List.of(PEDESTAL, CAP, TOWER), new MachineDye(DyeColor.RED, null));
    }

    private static void dyeSurfaces(
            GameTestHelper helper, List<Surface> surfaces, MachineDye expected) {
        var north = place(helper, MASTER);
        var east = creative(helper, SECOND, BlockInit.INCUBATOR.assembledItem().get(), 90);
        assertFacing(helper, north, Direction.NORTH);
        assertFacing(helper, east, Direction.EAST);
        for (var incubator : List.of(north, east)) {
            var player = makeMenuPlayer(helper, incubator == north ? MASTER : SECOND);
            for (Surface surface : surfaces) {
                var hit = ray(helper, incubator, player, surface.point(), surface.side());
                tool(helper, player, hit, RED, 2, 1);
                helper.assertValueEqual(
                        incubator.dye(), expected, "the colours after a dye at " + surface);
                tool(helper, player, hit, Items.WET_SPONGE, 1, 1);
                helper.assertValueEqual(incubator.dye(), MachineDye.NONE, "the clean Incubator");
            }
        }
        helper.succeed();
    }

    private static void assertFacing(
            GameTestHelper helper, IncubatorBlockEntity incubator, Direction facing) {
        helper.assertValueEqual(
                incubator.getBlockState().getValue(MachineBlock.FACING), facing, "facing");
    }

    /** Colours the pedestal red and the dome blue. */
    private static ServerPlayer dyeBoth(GameTestHelper helper, IncubatorBlockEntity incubator) {
        var player = makeMenuPlayer(helper, MASTER);
        dye(helper, incubator, player, PEDESTAL, RED);
        dye(helper, incubator, player, LOWER_DOME, BLUE);
        helper.assertValueEqual(incubator.dye(), BOTH, "both colours");
        return player;
    }

    private static void dye(
            GameTestHelper helper,
            IncubatorBlockEntity incubator,
            ServerPlayer player,
            Surface surface,
            Item dye) {
        tool(
                helper,
                player,
                ray(helper, incubator, player, surface.point(), surface.side()),
                dye,
                2,
                1);
    }

    /** A save keeps the body and the glass apart. */
    public static void bothIncubatorColoursSurviveAReload(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        dyeBoth(helper, incubator);
        helper.assertValueEqual(reload(helper, incubator).dye(), BOTH, "the loaded colours");
        helper.succeed();
    }

    /** A sponge on the dome leaves the red pedestal. */
    public static void aWetSpongeClearsTheIncubatorsGlassAndLeavesTheBody(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = dyeBoth(helper, incubator);
        var dome = ray(helper, incubator, player, LOWER_DOME.point(), LOWER_DOME.side());
        tool(helper, player, dome, Items.WET_SPONGE, 1, 1);
        helper.assertValueEqual(
                incubator.dye(), new MachineDye(DyeColor.RED, null), "the colours that are left");
        helper.succeed();
    }

    /** Also the second click with the same dye does not open the screen. */
    public static void aDyeNeverOpensTheIncubatorScreen(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var player = makeMenuPlayer(helper, MASTER);
        open(helper, player, MASTER);
        player.closeContainer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RED, 2));
        use(helper, player, MASTER, Direction.NORTH);
        use(helper, player, MASTER, Direction.NORTH);
        assertStack(helper, player.getMainHandItem(), RED, 1, "the hand");
        helper.assertTrue(
                player.containerMenu == player.inventoryMenu && !incubator.screenOpen(),
                "the dye opened the screen");
        helper.succeed();
    }

    // What a client knows.

    /** Every field with a value of its own, read back from the update tag. */
    public static void theIncubatorsUpdateTagRoundTripKeepsEveryRenderedField(
            GameTestHelper helper) {
        var incubator = ready(helper, MASTER);
        bulb(incubator, bulbs().get(3));
        container(incubator, containers().get(2));
        putEgg(helper, incubator, rexEgg(), RIGHT_PX, MID_PY);
        ItemStack hatchable = new ItemStack(ItemInit.INCUBATED_EGG.get());
        setGenome(hatchable, genome(helper, rexEgg()));
        incubator.setItem(2, hatchable);
        incubator.setItem(3, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
        dyeBoth(helper, incubator);
        setSpin(helper, incubator, 0, 180);
        tick(helper, incubator);

        var copy = client(helper, incubator);

        List<EggKind> kinds =
                List.of(
                        EggKind.INCUBATING,
                        EggKind.INCUBATING,
                        EggKind.READY,
                        EggKind.DEAD,
                        EggKind.NONE);
        for (int place = 0; place < kinds.size(); place++) {
            assertKind(helper, copy, place, kinds.get(place));
        }
        helper.assertValueEqual(copy.eggSpin(0), 180F, "the spin");
        helper.assertTrue(copy.eggSpot(0) != null && copy.eggSpot(1) != null, "a spot is lost");
        helper.assertValueEqual(
                copy.eggSpecies(0), EntityInit.TYRANNOSAURUS_REX.get(), "the species");
        helper.assertValueEqual(copy.lampTier(), 3, "the lamp");
        helper.assertValueEqual(copy.tier(1), 2, "the container");
        helper.assertValueEqual(copy.dye(), BOTH, "the colours");
        helper.assertTrue(copy.bedded() && copy.isActive() && copy.isPowered(), "a flag is lost");
        helper.assertTrue(copy.clock(0).running() && copy.clock(1).running(), "a clock stands");
        helper.assertTrue(copy.isEmpty(), "a stack went to the client");
        helper.succeed();
    }

    /** The lamp of each bulb, from no bulb to the hot one, reaches the client. */
    public static void theIncubatorsLampTierIsSyncedWithItsBulb(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        for (int tier = 0; tier < 4; tier++) {
            bulb(incubator, bulbs().get(tier));
            tick(helper, incubator);
            helper.assertValueEqual(client(helper, incubator).lampTier(), tier, "the lamp");
        }
        helper.succeed();
    }

    /** A stalled Incubator goes dark, with one puff at the loss and two more in 20 ticks. */
    public static void anIncubatorWithNoPowerIsDarkAndPuffsSmoke(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, MASTER);
        var players = helper.getLevel().players();
        var incubator = ready(helper, MASTER);
        tick(helper, incubator);
        helper.assertTrue(incubator.isPowered() && !incubator.isDark(), "dark with power");
        players.add(player);
        try {
            ticksWithNoPower(helper, incubator, 20);
        } finally {
            players.remove(player);
        }
        helper.assertTrue(client(helper, incubator).isDark(), "the client's Incubator is lit");
        helper.assertValueEqual(puffs(player, incubator), 1, "puffs at the power loss");

        // The player leaves the list again before a check that can fail.
        int[] counts = new int[2];
        helper.startSequence()
                .thenExecuteAfter(19, () -> counts[0] = puffs(player, incubator))
                .thenExecuteAfter(1, () -> counts[1] = puffs(player, incubator))
                .thenExecute(() -> players.remove(player))
                .thenExecute(() -> {
                    helper.assertValueEqual(counts[0], 2, "puffs after 19 ticks");
                    helper.assertValueEqual(counts[1], 3, "puffs after 20 ticks");
                    helper.assertTrue(incubator.isDark(), "lit after the last puff");
                })
                .thenSucceed();
        players.add(player);
    }

    /** Counts the puffs over the middle of a north-facing Incubator, not those of other tests. */
    private static int puffs(ServerPlayer player, IncubatorBlockEntity incubator) {
        var master = incubator.getBlockPos();
        Vec3 middle = new Vec3(master.getX(), 0, master.getZ() + 0.5);
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        int count = 0;
        for (var packet : connection.sent()) {
            if (packet instanceof ClientboundLevelParticlesPacket puff
                    && puff.getParticle() == ParticleTypes.LARGE_SMOKE
                    && middle.closerThan(new Vec3(puff.getX(), 0, puff.getZ()), 0.1)) {
                count++;
            }
        }
        return count;
    }

    /** An Incubator with nothing to do is silent. */
    public static void anIdleIncubatorSendsNoSync(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        int[] sent = new int[1];
        helper.startSequence()
                .thenExecuteAfter(20, () -> sent[0] = incubator.syncsSent())
                .thenExecuteAfter(
                        100,
                        () ->
                                helper.assertValueEqual(
                                        incubator.syncsSent(), sent[0], "idle updates"))
                .thenSucceed();
    }

    /** The clock of the client goes on by itself, also when the egg gets a new percent. */
    public static void anIncubatingIncubatorSendsNoSyncBetweenItsEdges(GameTestHelper helper) {
        var incubator = powered(helper, MASTER);
        prepare(helper, incubator);
        // 10 % of the run comes at 3,600 ticks.
        setProgress(helper, incubator, 0, 3500);
        int[] sent = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            assertProgress(helper, incubator, 0, 3540);
                            sent[0] = incubator.syncsSent();
                        })
                .thenExecuteAfter(
                        200,
                        () -> {
                            assertProgress(helper, incubator, 0, 3740);
                            assertEgg(helper, incubator.getItem(0), 1, 0.1, "place 0");
                            helper.assertValueEqual(
                                    incubator.syncsSent(), sent[0], "updates in the run");
                        })
                .thenSucceed();
    }

    // The menu.

    /** Walks through the state table on one Incubator. */
    public static void eachStateOfTheTableShowsOnARealIncubator(GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        var menu = open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.EMPTY);
        plantMatter(incubator, 1);
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.ADD_EGG);
        putEgg(helper, incubator);
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.INCUBATING);
        ticksWithNoPower(helper, incubator, 20);
        assertState(helper, menu, IncubatorState.NO_POWER);
        setNumber(helper, incubator, "plant_matter", 0);
        fillBuffer(incubator);
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.NO_PLANT_MATTER);
        plantMatter(incubator, 1);
        finish(helper, incubator, 1);
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.DONE);
        incubator.setItem(1, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.EGG_DIED);
        helper.succeed();
    }

    private static void assertState(
            GameTestHelper helper, IncubatorMenu menu, IncubatorState expected) {
        helper.assertValueEqual(menu.incubator().state(), expected, "the state of the Incubator");
        helper.assertValueEqual(menu.state(), expected, "the state in the menu");
    }

    /** The game closes the screen at the player's first tick after a break or a walk away. */
    public static void theIncubatorScreenClosesWhenTheIncubatorIsBrokenOrFarAway(
            GameTestHelper helper) {
        place(helper, MASTER);
        place(helper, SECOND);
        var player = makeMenuPlayer(helper, MASTER);
        open(helper, player, MASTER.above());
        MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, MASTER);
        player.tick();
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "the broken one is open");
        standAt(helper, player, SECOND, 2);
        open(helper, player, SECOND);
        player.tick();
        helper.assertTrue(player.containerMenu instanceof IncubatorMenu, "the near one is closed");
        standAt(helper, player, SECOND, 10);
        player.tick();
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "the far one is open");
        helper.succeed();
    }

    /** A client menu gets the six readings from the packets of the server menu. */
    public static void theIncubatorMenuSendsTheGaugeTheLimitTheStateAndTheIntake(
            GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        container(incubator, containers().get(1));
        plantMatter(incubator, 64);
        var player = makeMenuPlayer(helper, MASTER);
        var menu = open(helper, player, MASTER);
        var copy =
                new IncubatorMenu(
                        menu.containerId,
                        helper.makeMockPlayer(GameType.SURVIVAL).getInventory(),
                        incubator.getBlockPos());
        tick(helper, incubator);
        sendReadings(player, menu, copy);
        helper.assertValueEqual(copy.plantMatter(), 64, "the gauge");
        helper.assertValueEqual(copy.plantCapacity(), 150, "the limit");
        helper.assertValueEqual(copy.state(), IncubatorState.ADD_EGG, "the state");
        helper.assertValueEqual(copy.intakeCount(), 64, "the units taken in");
        helper.assertValueEqual(copy.intakeItem(), Items.OAK_LEAVES, "the item that went in");

        putEgg(helper, incubator);
        setProgress(helper, incubator, 0, BASE_RUN / 2);
        tick(helper, incubator);
        sendReadings(player, menu, copy);
        helper.assertValueEqual(copy.state(), IncubatorState.INCUBATING, "the state with an egg");
        helper.succeed();
    }

    /** The chip shows first what the player can still help. */
    public static void aDeadEggBesideAWaitingEggShowsNoPlantMatterFirstAndEggDiedAfterTheRefill(
            GameTestHelper helper) {
        var incubator = place(helper, MASTER);
        incubator.setItem(0, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
        incubator.setItem(1, rexEgg());
        var menu = open(helper, makeMenuPlayer(helper, MASTER), MASTER);
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.NO_PLANT_MATTER);
        plantMatter(incubator, 10);
        tick(helper, incubator);
        assertState(helper, menu, IncubatorState.EGG_DIED);
        assertProgress(helper, incubator, 1, 1);
        helper.succeed();
    }
}
