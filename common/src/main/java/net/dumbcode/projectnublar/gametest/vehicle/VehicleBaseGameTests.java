package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.vehicle.TruckEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleHooks;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The GameTests of the vehicle types: sections, save, seats, harm and the rig itself (F4.3). */
public final class VehicleBaseGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    /** The truck's place: its tail is 10 blocks to the north of it. */
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);

    /** Chunks west of the test to the two unload tests; others use 640 to 832, and 1024. */
    private static final int FAR_CHUNKS_WEST = 896;

    private static final int FARTHER_CHUNKS_WEST = 960;

    private static final double EXACT = 1.0E-6;

    private VehicleBaseGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- Sections ----

    /** {@code /summon} gives a finished vehicle, and its first tick gives it its sections. */
    public static void aSummonedJeepHasEightSectionsAndATruckFourteenEachIndexOnce(
            GameTestHelper helper) {
        command(helper, new BlockPos(5, 1, 12), "summon projectnublar:jeep");
        command(helper, new BlockPos(17, 1, 14), "summon projectnublar:truck");
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            VehicleEntity jeep = theOnly(helper, VehicleInit.JEEP.get());
                            VehicleEntity truck = theOnly(helper, VehicleInit.TRUCK.get());
                            assertEveryPart(helper, jeep);
                            assertEveryPart(helper, truck);
                            assertSectionsOnce(helper, jeep, 8);
                            assertSectionsOnce(helper, truck, 14);
                        })
                // The check after a second makes no second set.
                .thenExecuteAfter(
                        25,
                        () -> {
                            assertSectionsOnce(helper, theOnly(helper, VehicleInit.JEEP.get()), 8);
                            assertSectionsOnce(
                                    helper, theOnly(helper, VehicleInit.TRUCK.get()), 14);
                        })
                .thenSucceed();
    }

    public static void theSectionsGoWhenTheVehicleIsRemoved(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        List<VehicleSectionEntity> sections = sectionsOf(jeep);
        helper.assertValueEqual(sections.size(), 8, "sections of the Jeep");
        jeep.discard();
        for (VehicleSectionEntity section : sections) {
            helper.assertTrue(section.isRemoved(), "section " + section.index() + " stayed");
        }
        helper.succeed();
    }

    /** A real unload: the front of the truck is in one chunk and its tail in the next one. */
    public static void aTruckAcrossTwoChunksLosesAndGetsBackItsSectionsThroughAnUnloadAndAReload(
            GameTestHelper helper) {
        unloadAndReload(new FarVehicle(helper, VehicleKind.TRUCK, FAR_CHUNKS_WEST), List.of());
    }

    /** The chunk under the tail stays loaded, so only the truck itself can take the tail away. */
    public static void theTailGoesTooWhenOnlyTheChunkOfTheVehicleUnloads(GameTestHelper helper) {
        FarVehicle far = new FarVehicle(helper, VehicleKind.TRUCK, FARTHER_CHUNKS_WEST);
        // A forced chunk keeps the two chunks around it loaded. The third one is the truck's.
        ChunkPos behindTheTail = new ChunkPos(far.front.x(), far.front.z() - 3);
        unloadAndReload(far, List.of(behindTheTail));
    }

    /**
     * Builds the truck, unloads its two chunks and loads them again.
     *
     * @param far the truck and its chunks
     * @param stays chunks that stay forced for the whole test
     */
    private static void unloadAndReload(FarVehicle far, List<ChunkPos> stays) {
        GameTestHelper helper = far.helper;
        List<VehicleSectionEntity> sections = new ArrayList<>();
        far.force(stays, true);
        far.force(far.chunks, true);
        helper.startSequence()
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() -> {
                            assertTicking(helper, far.chunks);
                            assertTicking(helper, stays);
                        }))
                .thenExecute(far::build)
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertSectionsOnce(helper, far.vehicle(), 14);
                            sections.addAll(sectionsOf(far.vehicle()));
                            assertStandInEach(helper, sections, far.chunks);
                            far.force(far.chunks, false);
                        })
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() -> {
                            helper.assertTrue(
                                    far.vehicle().isRemoved(), "the truck is still loaded");
                            helper.assertTrue(
                                    sections.stream().allMatch(Entity::isRemoved),
                                    "a section stayed without its truck");
                        }))
                .thenExecute(() -> {
                    helper.assertTrue(
                            stays.isEmpty() || helper.getLevel().areEntitiesLoaded(far.rear.pack()),
                            "the chunk of the tail went too, so this test shows nothing");
                    far.force(far.chunks, true);
                })
                .thenWaitUntil(() ->
                        VehicleTestRig.patiently(() -> {
                            assertTicking(helper, far.chunks);
                            helper.assertTrue(far.isBack(), "the truck did not come back");
                        }))
                .thenExecute(() -> {
                    try {
                        assertSectionsOnce(helper, far.vehicle(), 14);
                    } finally {
                        far.clear();
                        far.force(stays, false);
                    }
                })
                .thenSucceed();
    }

    /** No packet moves a section on a client, so the one that adds it must have the right place. */
    public static void aPlayerWhoComesAfterADriveGetsEachSectionAtItsPlaceNow(
            GameTestHelper helper) {
        VehicleEntity jeep =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(12, 1, 6), 0.0F);
        Vec3 first = jeep.position();
        VehicleTestRig.Connected[] player = new VehicleTestRig.Connected[1];
        helper.startSequence()
                .thenExecuteFor(
                        12,
                        () -> {
                            jeep.setPos(jeep.getX(), jeep.getY(), jeep.getZ() + 0.5);
                            jeep.placeSections();
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            double way = jeep.getZ() - first.z;
                            helper.assertTrue(way > 5.0, "the Jeep is only " + way + " away");
                            player[0] =
                                    VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
                        })
                .thenWaitUntil(() ->
                        sectionsOf(jeep)
                                .forEach(section -> assertAdded(helper, player[0], section)))
                .thenExecute(() -> {
                    List<VehicleSectionEntity> sections = sectionsOf(jeep);
                    helper.assertValueEqual(sections.size(), 8, "sections of the Jeep");
                    sections.forEach(section -> assertAddedAtItsPlace(helper, player[0], section));
                })
                .thenSucceed();
    }

    /** A teleported vehicle can come to a chunk that does not tick: nothing moves them later. */
    public static void aTeleportTakesTheSectionsAlongInTheSameTick(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        List<VehicleSectionEntity> sections = sectionsOf(jeep);
        helper.assertValueEqual(sections.size(), 8, "sections of the Jeep");
        try {
            jeep.teleportTo(jeep.getX() + 2000.0, jeep.getY(), jeep.getZ());
            for (VehicleSectionEntity section : sections) {
                double away = section.position().distanceTo(jeep.position());
                helper.assertTrue(
                        away < 3.5, "section " + section.index() + " is " + away + " blocks away");
            }
        } finally {
            jeep.discard();
        }
        helper.succeed();
    }

    /** With no cab the two front slices are 1.9 blocks high, with it 3.81; all stand 0.4 up. */
    public static void aHalfBuiltTruckKeepsItsSectionsToo(GameTestHelper helper) {
        VehicleEntity truck = VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        takeApart(truck);
        truck.addPart(truck.spec().wheelBit(2));
        helper.startSequence()
                .thenExecuteAfter(
                        25,
                        () -> {
                            assertSectionsOnce(helper, truck, 14);
                            assertTop(helper, truck, 0, 1.9);
                            assertTop(helper, truck, 13, 1.94);
                            truck.addPart(truck.spec().cabBit());
                        })
                .thenExecuteAfter(2, () -> assertTop(helper, truck, 0, 3.81))
                .thenSucceed();
    }

    // ---- Save ----

    public static void aVehicleKeepsPartsPartOrderVariationAndDyeThroughASave(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        takeApart(jeep);
        jeep.addPart(4);
        jeep.addPart(1);
        jeep.addPart(3);
        jeep.setVariation(2);
        MachineDye dye = new MachineDye(DyeColor.RED, DyeColor.WHITE);
        jeep.setDye(dye);

        VehicleEntity loaded = load(helper, VehicleInit.JEEP.get(), save(helper, jeep));

        // The body is bit 0, the wheels are the bits 4, 1 and 3.
        helper.assertValueEqual(loaded.parts(), 0b11011, "parts");
        helper.assertValueEqual(loaded.variation(), 2, "variation");
        helper.assertValueEqual(loaded.dye(), dye, "dye");
        for (int expected : new int[] {3, 1, 4, VehicleSpec.BODY}) {
            helper.assertValueEqual(loaded.lastPart(), expected, "the part that went on last");
            loaded.removeLastPart();
        }
        helper.assertValueEqual(loaded.parts(), 1, "parts after all came off");
        helper.succeed();
    }

    /** A damaged or edited save never stops the load of its chunk and never gives a wrong value. */
    public static void aVehicleWithABrokenSaveLoadsWithStartValues(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Parts", -2);
        ListTag order = new ListTag();
        for (byte bit : new byte[] {9, 3, 3, -1}) {
            order.add(ByteTag.valueOf(bit));
        }
        tag.put("PartOrder", order);
        tag.putByte("Variation", (byte) 99);
        tag.putByte("OpenVariation", (byte) -7);
        tag.putString(MachineDye.BODY_KEY, "no_such_colour");
        tag.putInt(MachineDye.GLASS_KEY, 3);
        CompoundTag seats = new CompoundTag();
        seats.putInt("no uuid", 0);
        seats.putInt(UUID.randomUUID().toString(), 99);
        tag.put("Seats", seats);
        tag.putString("DotOwner", "nobody");
        tag.putString("Disc", "no disc");
        tag.putString("Items", "no goods");

        VehicleEntity truck = load(helper, VehicleInit.TRUCK.get(), tag);

        // All 12 parts are on. The order names 9 and 3; the others count as put on after them. But
        // 9, the seats, needs 7, the cab: it goes on right after the cab, so it comes off before.
        helper.assertValueEqual(truck.parts(), 0xFFF, "parts");
        for (int expected : new int[] {11, 10, 8, 9, 7, 6, 5, 4, 2, 1, 3, VehicleSpec.BODY}) {
            helper.assertValueEqual(truck.lastPart(), expected, "the part that went on last");
            truck.removeLastPart();
        }
        helper.assertValueEqual(truck.variation(), 1, "variation");
        helper.assertTrue(truck.dye().isNone(), "a dye came out of a broken name");
        helper.assertTrue(truck.disc().isEmpty(), "a disc came out of a broken item");
        helper.assertTrue(((TruckEntity) truck).isEmpty(), "goods came out of a broken list");
        helper.succeed();
    }

    /** A vehicle with one rider stays in the park: no save of that player holds it. */
    public static void aVehicleNeverLeavesWithItsOnlyRider(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        helper.assertTrue(jeep.shouldBeSaved(), "the chunk does not save the Jeep");
        helper.assertFalse(
                save(helper, driver.player()).contains("RootVehicle"),
                "the save of the driver holds the Jeep");
        helper.succeed();
    }

    // ---- Riders ----

    /** Vanilla puts riders back after a trip to another dimension with no word about a seat. */
    public static void aRiderWithNoSeatGetsHisSavedSeatElseTheFirstFreeOne(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(2, rider);
        VehicleEntity copy = load(helper, VehicleInit.JEEP.get(), save(helper, jeep));

        rider.startRiding(copy, true, false);
        driver.startRiding(copy, true, false);
        helper.assertValueEqual(copy.seatOf(rider), 2, "the saved seat of the rider");
        helper.assertValueEqual(copy.seatOf(driver), 0, "the saved seat of the driver");
        helper.assertValueEqual(jeep.seatOf(rider), -1, "the old seat of the rider");
        helper.assertTrue(jeep.getControllingPassenger() == null, "the old Jeep has a driver");

        rider.stopRiding();
        helper.assertValueEqual(copy.seatOf(rider), -1, "the seat after he got out");
        rider.startRiding(copy, true, false);
        helper.assertValueEqual(copy.seatOf(rider), 1, "the first free seat");
        helper.succeed();
    }

    public static void aCowDoesNotBoardAndDoesNotShoveAVehicle(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Vec3 before = jeep.position();
        Cow cow =
                helper.spawnWithNoFreeWill(
                        EntityTypes.COW, Vec3.atBottomCenterOf(MIDDLE).add(0.3, 0.0, 0.3));
        helper.assertFalse(cow.startRiding(jeep), "the cow got in");
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            Vec3 way = jeep.position().subtract(before);
                            helper.assertTrue(
                                    way.horizontalDistance() < EXACT, "the cow moved it by " + way);
                            helper.assertTrue(jeep.getPassengers().isEmpty(), "somebody got in");
                            // A shove goes into the motion, which moves no vehicle by itself.
                            helper.assertFalse(jeep.isPushable(), "a crowd can shove the Jeep");
                            helper.assertValueEqual(
                                    jeep.getDeltaMovement().length(),
                                    0.0,
                                    "the motion of the Jeep");
                        })
                .thenSucceed();
    }

    // ---- Harm ----

    public static void aTruckKilledByCommandDropsEachStackOnce(GameTestHelper helper) {
        TruckEntity truck =
                (TruckEntity) VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        truck.setItem(0, new ItemStack(Items.STONE, 64));
        truck.setItem(13, new ItemStack(Items.DIAMOND_SWORD));
        truck.setItem(26, new ItemStack(Items.ENDER_PEARL, 16));
        command(helper, TRUCK_PLACE, "kill " + truck.getUUID());
        helper.assertTrue(truck.isRemoved(), "the truck lives");
        helper.assertValueEqual(dropped(helper, Items.STONE), 64, "stone");
        helper.assertValueEqual(dropped(helper, Items.DIAMOND_SWORD), 1, "swords");
        helper.assertValueEqual(dropped(helper, Items.ENDER_PEARL), 16, "pearls");
        helper.succeed();
    }

    public static void fireCactusAndAnArrowDoNotHarmAVehicle(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), Blocks.NETHERRACK);
        helper.setBlock(MIDDLE, Blocks.FIRE);
        ServerLevel level = helper.getLevel();
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Arrow arrow = arrow(level, jeep.position());
        List<DamageSource> sources =
                List.of(
                        level.damageSources().inFire(),
                        level.damageSources().cactus(),
                        level.damageSources().arrow(arrow, null));
        for (DamageSource source : sources) {
            helper.assertFalse(
                    jeep.hurtServer(level, source, 100.0F), source.getMsgId() + " hurt the Jeep");
            for (VehicleSectionEntity section : sectionsOf(jeep)) {
                helper.assertFalse(
                        section.hurtServer(level, source, 100.0F),
                        source.getMsgId() + " hurt section " + section.index());
            }
        }
        helper.startSequence()
                .thenExecuteAfter(
                        30,
                        () -> {
                            helper.assertFalse(jeep.isRemoved(), "the fire destroyed the Jeep");
                            helper.assertFalse(jeep.isOnFire(), "the Jeep burns");
                            assertEveryPart(helper, jeep);
                        })
                .thenSucceed();
    }

    /** The arrow flies across the seats, 1.2 blocks up, through the main box and two sections. */
    public static void anArrowFliesThroughAVehicleAndItsSections(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        Arrow arrow = arrow(helper.getLevel(), jeep.position().add(-4.0, 1.2, 0.0));
        arrow.setNoGravity(true);
        arrow.shoot(1.0, 0.0, 0.0, 1.0F, 0.0F);
        helper.getLevel().addFreshEntity(arrow);
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertFalse(arrow.isRemoved(), "the arrow stopped in the Jeep");
                            double beyond = arrow.getX() - jeep.getX();
                            helper.assertTrue(
                                    beyond > 3.0, "the arrow is at " + beyond + " from the Jeep");
                        })
                .thenSucceed();
    }

    /** The truck looks to the south: its tail is to the north, and its deck is open above. */
    public static void aBlockCannotBePlacedInsideTheCabOrTheTailButAboveTheOpenDeck(
            GameTestHelper helper) {
        VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F);
        helper.assertFalse(placeStone(helper, TRUCK_PLACE.above()), "a block went into the cab");
        BlockPos tail = TRUCK_PLACE.north(9);
        helper.assertFalse(placeStone(helper, tail.above()), "a block went into the tail");
        helper.assertTrue(placeStone(helper, tail.above(2)), "no block went above the deck");
        helper.succeed();
    }

    // ---- The rig and the hooks ----

    public static void aWarmedHandlingCacheFollowsTheSlowEnvironmentAndIsBackAfterIt(
            GameTestHelper helper) {
        double jeepBefore = VehicleKind.JEEP.handling().engine().topSpeed();
        double truckBefore = VehicleKind.TRUCK.handling().engine().topSpeed();
        SlowVehiclesEnvironment slow = new SlowVehiclesEnvironment();
        SlowVehiclesEnvironment.TopSpeeds saved = slow.setup(helper.getLevel());
        double jeepSlow = VehicleKind.JEEP.handling().engine().topSpeed();
        double truckSlow = VehicleKind.TRUCK.handling().engine().topSpeed();
        // Before any check: a failed one must not leave the values to the other tests.
        slow.teardown(helper.getLevel(), saved);

        helper.assertValueEqual(jeepSlow, 12.0, "the slow top speed of the Jeep");
        helper.assertValueEqual(truckSlow, 10.0, "the slow top speed of the truck");
        helper.assertValueEqual(
                VehicleKind.JEEP.handling().engine().topSpeed(), jeepBefore, "the Jeep after it");
        helper.assertValueEqual(
                VehicleKind.TRUCK.handling().engine().topSpeed(),
                truckBefore,
                "the truck after it");
        helper.succeed();
    }

    /**
     * Both vehicles drive with kept values. A reload of the config file reaches both of them, and
     * nothing here drops what they keep. All of it happens in one tick, so no other test sees it.
     */
    public static void aReloadOfTheConfigReachesTheKeptValuesOfBothVehicles(GameTestHelper helper) {
        ModConfigSpec.ConfigValue<Double> jeep = SlowVehiclesEnvironment.topSpeed(VehicleKind.JEEP);
        ModConfigSpec.ConfigValue<Double> truck =
                SlowVehiclesEnvironment.topSpeed(VehicleKind.TRUCK);
        double jeepBefore = jeep.get();
        double truckBefore = truck.get();
        helper.assertValueEqual(topSpeed(VehicleKind.JEEP), jeepBefore, "the Jeep at the start");
        helper.assertValueEqual(topSpeed(VehicleKind.TRUCK), truckBefore, "the truck at the start");
        double jeepKept;
        double truckKept;
        double jeepAfter;
        double truckAfter;
        try {
            jeep.set(13.0);
            truck.set(9.0);
            jeepKept = topSpeed(VehicleKind.JEEP);
            truckKept = topSpeed(VehicleKind.TRUCK);
            RuleReloads.changed();
            jeepAfter = topSpeed(VehicleKind.JEEP);
            truckAfter = topSpeed(VehicleKind.TRUCK);
        } finally {
            jeep.set(jeepBefore);
            truck.set(truckBefore);
            RuleReloads.changed();
        }

        helper.assertValueEqual(jeepKept, jeepBefore, "the Jeep before the reload");
        helper.assertValueEqual(truckKept, truckBefore, "the truck before the reload");
        helper.assertValueEqual(jeepAfter, 13.0, "the Jeep after the reload");
        helper.assertValueEqual(truckAfter, 9.0, "the truck after the reload");
        helper.assertValueEqual(topSpeed(VehicleKind.JEEP), jeepBefore, "the Jeep at the end");
        helper.assertValueEqual(topSpeed(VehicleKind.TRUCK), truckBefore, "the truck at the end");
        helper.succeed();
    }

    private static double topSpeed(VehicleKind kind) {
        return kind.handling().engine().topSpeed();
    }

    public static void theRigsConnectedDriverGetsAMoveAccepted(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            driver.move(start.x, start.y, start.z + 0.3, 0.0F, 0.0F, true);
                            assertAt(helper, jeep, start.add(0.0, 0.0, 0.3));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            driver.move(start.x, start.y, start.z + 0.6, 0.0F, 0.0F, true);
                            assertAt(helper, jeep, start.add(0.0, 0.0, 0.6));
                        })
                .thenSucceed();
    }

    /**
     * The server drops the moves of a passenger with no answer. A test that drove like this would
     * find no fault in anything, so the rig itself must fail.
     */
    public static void theRigFailsWhenTheServerDropsEveryMove(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected passenger =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        jeep.setRider(1, passenger.player());
        helper.assertValueEqual(
                passenger.honestTicks(CarInput.GAS, 9), Vec3.ZERO, "the way in nine ticks");
        try {
            passenger.honestTicks(CarInput.GAS, 1);
        } catch (IllegalStateException expected) {
            helper.succeed();
            return;
        }
        helper.fail("ten ticks of gas with no move and no answer count as a drive");
    }

    /** The guard sets a client's car from place to place, and it still acts on the blocks there. */
    public static void aConnectedDriverPressesThePlateThatHeDrivesOver(GameTestHelper helper) {
        BlockPos plate = MIDDLE.south();
        helper.setBlock(plate, Blocks.OAK_PRESSURE_PLATE);
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        double[] way = new double[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () ->
                                helper.assertBlockProperty(
                                        plate, BlockStateProperties.POWERED, false))
                .thenExecuteFor(
                        5,
                        () -> {
                            way[0] += 0.2;
                            driver.move(start.x, start.y, start.z + way[0], 0.0F, 0.0F, true);
                        })
                .thenWaitUntil(
                        () -> helper.assertBlockProperty(plate, BlockStateProperties.POWERED, true))
                .thenSucceed();
    }

    /** His client gets the Jeep and every section once, and no section by a packet after that. */
    public static void aPlayerNearAVehicleGetsItWithItsSections(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected player =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertAdded(helper, player, jeep);
                    sectionsOf(jeep).forEach(part -> assertAdded(helper, player, part));
                })
                .thenExecuteAfter(5, () -> player.sent().clear())
                .thenExecuteFor(
                        10,
                        () -> {
                            jeep.setPos(jeep.getX(), jeep.getY(), jeep.getZ() + 0.1);
                            jeep.placeSections();
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(
                                    player.sent().stream().anyMatch(moves(helper, jeep)),
                                    "no packet moved the Jeep");
                            for (VehicleSectionEntity part : sectionsOf(jeep)) {
                                helper.assertFalse(
                                        player.sent().stream().anyMatch(moves(helper, part)),
                                        "a packet moved section " + part.index());
                            }
                        })
                .thenSucceed();
    }

    public static void anActionOfASpectatorOrOfAPlayerOutsideDoesNothing(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        int id = jeep.getId();
        VehicleTestRig.Connected passenger =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(4, 1, 4));
        VehicleTestRig.Connected outside =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(6, 1, 4));
        VehicleTestRig.Connected spectator =
                VehicleTestRig.connectedPlayer(helper, new BlockPos(8, 1, 4));
        jeep.setRider(1, passenger.player());
        spectator.player().setGameMode(GameType.SPECTATOR);
        spectator.player().startRiding(jeep, true, false);
        helper.assertTrue(spectator.player().getVehicle() == jeep, "the spectator does not ride");

        // Seat, lights and roof belong to each rider; the winch and the horn to the driver.
        boolean[] ofAPassenger = {true, true, true, false, false, false};
        for (byte action = 0; action < ofAPassenger.length; action++) {
            helper.assertValueEqual(
                    VehicleHooks.mayAct(passenger.player(), id, action),
                    ofAPassenger[action],
                    "action " + action + " of the passenger");
            helper.assertFalse(
                    VehicleHooks.mayAct(outside.player(), id, action),
                    "action " + action + " of the player outside");
            helper.assertFalse(
                    VehicleHooks.mayAct(spectator.player(), id, action),
                    "action " + action + " of the spectator");
        }
        helper.assertFalse(
                VehicleHooks.mayAct(passenger.player(), id, 6), "an action that does not exist");
        helper.assertFalse(
                VehicleHooks.mayAct(passenger.player(), id + 1, VehicleActionPayload.SEAT),
                "an action on another vehicle");

        int spectatorSeat = jeep.seatOf(spectator.player());
        new VehicleActionPayload(id, VehicleActionPayload.SEAT).handle(outside.player());
        new VehicleActionPayload(id, VehicleActionPayload.SEAT).handle(spectator.player());
        helper.assertValueEqual(jeep.seatOf(outside.player()), -1, "the seat of nobody");
        helper.assertValueEqual(
                jeep.seatOf(spectator.player()), spectatorSeat, "the seat of the spectator");
        helper.assertValueEqual(jeep.seatOf(passenger.player()), 1, "the seat of the passenger");
        helper.succeed();
    }

    // ---- Helpers ----

    /**
     * Runs a command at a place. The place is no text in the command: a test stands more than ten
     * million blocks out, where Java writes a coordinate as 1.4E7, and no command reads that.
     */
    private static void command(GameTestHelper helper, BlockPos relative, String command) {
        ServerLevel level = helper.getLevel();
        level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        level.getServer()
                                .createCommandSourceStack()
                                .withLevel(level)
                                .withPosition(helper.absoluteVec(Vec3.atBottomCenterOf(relative)))
                                .withSuppressedOutput(),
                        command);
    }

    private static <T extends Entity> T theOnly(GameTestHelper helper, EntityType<T> type) {
        List<? extends T> found =
                helper.getLevel().getEntities(type, helper.getBounds(), Entity::isAlive);
        helper.assertValueEqual(found.size(), 1, "vehicles of the type " + type);
        return found.getFirst();
    }

    private static List<VehicleSectionEntity> sectionsOf(VehicleEntity vehicle) {
        return vehicle.level()
                .getEntitiesOfClass(
                        VehicleSectionEntity.class,
                        vehicle.getBoundingBox().inflate(16.0),
                        section -> section.parent() == vehicle);
    }

    /** Checks that nothing is missing, also no door: a vehicle with no door is complete too. */
    static void assertEveryPart(GameTestHelper helper, VehicleEntity vehicle) {
        helper.assertValueEqual(
                vehicle.parts(), vehicle.spec().allParts(), "parts of the " + vehicle.kind());
    }

    private static void assertSectionsOnce(
            GameTestHelper helper, VehicleEntity vehicle, int expected) {
        List<VehicleSectionEntity> sections = sectionsOf(vehicle);
        helper.assertValueEqual(sections.size(), expected, "sections of " + vehicle.kind());
        for (int index = 0; index < expected; index++) {
            int wanted = index;
            helper.assertValueEqual(
                    sections.stream().filter(section -> section.index() == wanted).count(),
                    1L,
                    "sections with the index " + index);
        }
    }

    /** Checks how high a section reaches above the ground on which its vehicle stands. */
    private static void assertTop(
            GameTestHelper helper, VehicleEntity vehicle, int index, double expected) {
        for (VehicleSectionEntity section : sectionsOf(vehicle)) {
            if (section.index() == index) {
                double top = section.getBoundingBox().maxY - vehicle.getY();
                helper.assertTrue(
                        Math.abs(top - expected) < 1.0E-3,
                        "the top of section " + index + " is " + top + ", not " + expected);
                return;
            }
        }
        helper.fail("no section " + index);
    }

    private static void takeApart(VehicleEntity vehicle) {
        while (vehicle.lastPart() != VehicleSpec.BODY) {
            vehicle.removeLastPart();
        }
    }

    private static CompoundTag save(GameTestHelper helper, Entity entity) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
    }

    /** Makes a vehicle of a save; it does not go into the level. */
    private static VehicleEntity load(
            GameTestHelper helper, EntityType<? extends VehicleEntity> type, CompoundTag tag) {
        ServerLevel level = helper.getLevel();
        VehicleEntity vehicle = type.create(level, EntitySpawnReason.LOAD);
        vehicle.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        return vehicle;
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper
                .getLevel()
                .getEntitiesOfClass(
                        ItemEntity.class, helper.getBounds(), entity -> entity.getItem().is(item))
                .stream()
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    private static Arrow arrow(ServerLevel level, Vec3 at) {
        return new Arrow(level, at.x, at.y, at.z, new ItemStack(Items.ARROW), null);
    }

    /** Uses a stone on a place as a player does, and returns whether the block stands there. */
    private static boolean placeStone(GameTestHelper helper, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        ItemStack stone = new ItemStack(Items.STONE);
        ((BlockItem) Items.STONE)
                .place(
                        new BlockPlaceContext(
                                helper.makeMockPlayer(GameType.CREATIVE),
                                InteractionHand.MAIN_HAND,
                                stone,
                                hit));
        return helper.getLevel().getBlockState(pos).is(Blocks.STONE);
    }

    private static void assertAt(GameTestHelper helper, VehicleEntity vehicle, Vec3 expected) {
        helper.assertTrue(
                vehicle.position().closerThan(expected, EXACT),
                "the vehicle is at " + vehicle.position() + ", not at " + expected);
    }

    private static void assertAdded(
            GameTestHelper helper, VehicleTestRig.Connected player, Entity entity) {
        long packets =
                player.sent().stream()
                        .filter(packet ->
                                packet instanceof ClientboundAddEntityPacket add
                                        && add.getId() == entity.getId())
                        .count();
        helper.assertValueEqual(packets, 1L, "packets that add " + entity);
    }

    private static void assertAddedAtItsPlace(
            GameTestHelper helper, VehicleTestRig.Connected player, Entity entity) {
        for (Packet<?> packet : player.sent()) {
            if (packet instanceof ClientboundAddEntityPacket add && add.getId() == entity.getId()) {
                helper.assertValueEqual(
                        new Vec3(add.getX(), add.getY(), add.getZ()),
                        entity.position(),
                        "the place in the packet that adds " + entity);
            }
        }
    }

    /** Whether a packet gives the client a new place of an entity. */
    private static Predicate<Packet<?>> moves(GameTestHelper helper, Entity entity) {
        return packet ->
                packet instanceof ClientboundMoveEntityPacket move
                                && move.getEntity(helper.getLevel()) == entity
                        || packet instanceof ClientboundEntityPositionSyncPacket sync
                                && sync.id() == entity.getId();
    }

    static void assertTicking(GameTestHelper helper, List<ChunkPos> chunks) {
        for (ChunkPos chunk : chunks) {
            helper.assertTrue(
                    helper.getLevel().isPositionTickingWithEntitiesLoaded(chunk.pack()),
                    "the chunk " + chunk + " does not tick yet");
        }
    }

    private static void assertStandInEach(
            GameTestHelper helper, List<VehicleSectionEntity> sections, List<ChunkPos> chunks) {
        for (ChunkPos chunk : chunks) {
            helper.assertTrue(
                    sections.stream().anyMatch(s -> s.chunkPosition().equals(chunk)),
                    "no section stands in the chunk " + chunk);
        }
    }

    /**
     * A vehicle far from every test. A Jeep stands in one chunk; a truck has its tail in the next
     * chunk to the north.
     */
    static final class FarVehicle {
        private final GameTestHelper helper;
        private final VehicleKind kind;
        private final ChunkPos front;
        private final ChunkPos rear;
        final List<ChunkPos> chunks;
        private final BlockPos place;
        private UUID id;
        private VehicleEntity latest;

        FarVehicle(GameTestHelper helper, VehicleKind kind, int chunksWest) {
            this.helper = helper;
            this.kind = kind;
            BlockPos origin = helper.absolutePos(MIDDLE);
            front = new ChunkPos((origin.getX() >> 4) - chunksWest, origin.getZ() >> 4);
            rear = new ChunkPos(front.x(), front.z() - 1);
            chunks = List.of(front, rear);
            place = new BlockPos(front.getBlockX(8), origin.getY(), front.getBlockZ(4));
        }

        void force(List<ChunkPos> which, boolean loaded) {
            which.forEach(chunk -> helper.getLevel().setChunkForced(chunk.x(), chunk.z(), loaded));
        }

        void build() {
            layFloor(Blocks.STONE);
            latest = VehicleTestRig.builtAt(helper, kind, Vec3.atBottomCenterOf(place), 0.0F);
            id = latest.getUUID();
        }

        /** Returns the vehicle that was built, or the one that came back. */
        VehicleEntity vehicle() {
            return latest;
        }

        /** Returns whether the vehicle is loaded again and has ticked. */
        boolean isBack() {
            if (helper.getLevel().getEntity(id) instanceof VehicleEntity back
                    && back.tickCount > 1) {
                latest = back;
                return true;
            }
            return false;
        }

        void clear() {
            latest.discard();
            layFloor(Blocks.AIR);
            force(chunks, false);
        }

        private void layFloor(Block block) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(place.offset(-3, -1, -11), place.offset(3, -1, 3))) {
                helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
            }
        }
    }
}
