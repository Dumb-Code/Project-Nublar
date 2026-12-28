package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of a click on a vehicle as it is drawn (PT43, PT48): on a slope, where the body
 * hangs down below its level boxes, and on the lower half of a wheel, which has no box.
 *
 * <p>Each click goes the way of a real one: {@link VehicleTestGuest#pick} finds what is under the
 * crosshair with the search of the client, the server's test of the reach follows, and then what
 * the packet handler calls. Every player reaches entities as far as in survival, 3 blocks.
 *
 * <p>The slope fills the arena and climbs to the east. A place on a vehicle is forward, left and up
 * from its place, in the frame of its body.
 */
public final class VehicleAimGameTests {
    /** The nose looks to the west, so it is the low end. */
    private static final float NOSE_DOWN = 90.0F;

    /**
     * The nose down, the nose up, and across with the driver's door to the hill or to the valley.
     */
    private static final float[] WAYS = {NOSE_DOWN, -90.0F, 0.0F, 180.0F};

    /** By how many half blocks a slope climbs in two blocks: 1 in 4, 1 in 2 and 1 in 1. */
    private static final int[] SLOPES = {1, 2, 4};

    private static final int ONE_IN_TWO = 2;
    private static final int ONE_IN_ONE = 4;
    private static final int FLAT = 0;

    /** The arena without its walls, in blocks, and the middle of it. */
    private static final int SIZE = 22;

    private static final double MIDDLE = 11.5;

    private static final int SOFT_TOP = 2;
    private static final int OPEN = 3;

    /** After so many ticks a new vehicle stands still on its slope. */
    private static final int SETTLE_TICKS = 2;

    /** In so many looks, one per tick, a wheel would go a part of its way up. */
    private static final int LOOKS = 3;

    /** How much farther than the player's reach the server lets a click go, as in the game. */
    private static final double SERVER_SLACK = 3.0;

    /**
     * The drawn door panel on the driver's side of the Jeep, from low and rear to high and front.
     */
    private static final double[] DOOR_FORWARD = {-0.8, -0.3, 0.2};

    private static final double[] DOOR_UP = {1.0, 1.25, 1.5};

    private static final Vec3 JEEP_DOOR = new Vec3(-0.3, 1.05, 1.25);

    /** On the left side of the nose, and a little too far behind it. */
    private static final Vec3 BUMPER_SIDE = new Vec3(2.6, 1.05, 1.1);

    private static final Vec3 BEHIND_THE_BUMPER = new Vec3(2.0, 1.05, 1.1);
    private static final Vec3 TRUCK_DOOR = new Vec3(0.5, 1.55, 1.95);

    private VehicleAimGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- On a slope ----

    /**
     * With its nose down 1 in 2 or steeper the whole drawn door is below every section: alone the
     * game finds nothing, the block behind, or at most the small box at the seats. With the
     * corrected aim he gets in at each of nine places. The log keeps what the game alone finds.
     */
    public static void aClickOnTheDrawnDoorOfAJeepOnASlope(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        VehicleEntity[] jeep = new VehicleEntity[1];
        for (int slope : SLOPES) {
            sequence.thenExecute(() -> jeep[0] = park(helper, VehicleKind.JEEP, NOSE_DOWN, slope))
                    .thenExecuteAfter(
                            SETTLE_TICKS,
                            () -> {
                                clickNinePlacesOfTheDoor(helper, jeep[0], slope);
                                jeep[0].discard();
                            });
        }
        sequence.thenExecute(() -> ramp(helper, FLAT)).thenSucceed();
    }

    private static void clickNinePlacesOfTheDoor(
            GameTestHelper helper, VehicleEntity jeep, int slope) {
        StringBuilder record = new StringBuilder();
        for (double up : DOOR_UP) {
            for (double forward : DOOR_FORWARD) {
                Vec3 place = new Vec3(forward, JEEP_DOOR.y, up);
                String where = "at " + place + " on a slope of " + slope;
                Player player = beside(helper, jeep, place);
                HitResult alone = VehicleTestGuest.pickOfTheGame(player);
                boolean isSection =
                        alone instanceof EntityHitResult hit
                                && hit.getEntity() instanceof VehicleSectionEntity;
                record.append(isSection ? " section " : " no section, " + alone.getType() + ' ')
                        .append(alone.getLocation().distanceTo(player.getEyePosition()));
                helper.assertFalse(
                        isSection && slope >= ONE_IN_TWO,
                        "the game finds a section without help " + where);

                helper.assertTrue(use(helper, player), "the click did nothing " + where);
                helper.assertValueEqual(jeep.seatOf(player), 0, "his seat after a click " + where);
                player.stopRiding();
            }
        }
        Constants.LOG.info(
                "The drawn door of a Jeep nose down, {} half blocks in two blocks, for the game"
                        + " alone:{}",
                slope,
                record);
    }

    /**
     * The hook of the winch is at the front of the drawn body (F1.15 V5a). With the nose up 1 in 1
     * that front stands only about 1 block ahead of the place of the Jeep, so the way along the
     * ground does not tell where the bumper is.
     */
    public static void onASlopeTheDrawnBumperGivesTheHook(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (int slope : SLOPES) {
            for (float yaw : new float[] {NOSE_DOWN, -NOSE_DOWN}) {
                VehicleEntity[] jeep = new VehicleEntity[1];
                sequence.thenExecute(() -> jeep[0] = park(helper, VehicleKind.JEEP, yaw, slope))
                        .thenExecuteAfter(
                                SETTLE_TICKS,
                                () -> {
                                    String where = " with yaw " + yaw + " on a slope of " + slope;
                                    Player player = beside(helper, jeep[0], BUMPER_SIDE);
                                    helper.assertTrue(use(helper, player), "no click" + where);
                                    helper.assertValueEqual(
                                            jeep[0].winchHolderId(),
                                            player.getId(),
                                            "who has the hook" + where);
                                    Player other = beside(helper, jeep[0], BEHIND_THE_BUMPER);
                                    helper.assertTrue(use(helper, other), "no click" + where);
                                    helper.assertValueEqual(
                                            jeep[0].seatOf(other), 0, "his seat" + where);
                                    jeep[0].discard();
                                });
            }
        }
        sequence.thenExecute(() -> ramp(helper, FLAT)).thenSucceed();
    }

    /**
     * The truck with its nose down 1 in 1 is left out. The level box of its cab is 10 blocks over
     * the ground there, and the server takes no click on a box farther away than 6. No client can
     * change that, so the aim goes on past the drawn door. It is the same for about half of the
     * looks at a truck on 1 in 1, for a few at a Jeep on 1 in 1, and on 1 in 2 for the low end of a
     * truck: the tail from behind with the nose up, the nose from in front with the nose down.
     */
    public static void withTheCorrectedAimThePlayerSitsBehindTheWheel(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        for (int slope : SLOPES) {
            for (float yaw : WAYS) {
                clickTheDoor(helper, sequence, VehicleKind.JEEP, OPEN, yaw, slope);
                clickTheDoor(helper, sequence, VehicleKind.JEEP, SOFT_TOP, yaw, slope);
                if (yaw != NOSE_DOWN || slope <= ONE_IN_TWO) {
                    clickTheDoor(helper, sequence, VehicleKind.TRUCK, 1, yaw, slope);
                }
            }
        }
        sequence.thenExecute(() -> ramp(helper, FLAT)).thenSucceed();
    }

    private static void clickTheDoor(
            GameTestHelper helper,
            GameTestSequence sequence,
            VehicleKind kind,
            int variation,
            float yaw,
            int slope) {
        VehicleEntity[] car = new VehicleEntity[1];
        sequence.thenExecute(
                        () -> {
                            car[0] = park(helper, kind, yaw, slope);
                            car[0].setVariation(variation);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            String what =
                                    kind + " " + variation + " with yaw " + yaw + " on " + slope;
                            Vec3 door = kind == VehicleKind.JEEP ? JEEP_DOOR : TRUCK_DOOR;
                            Player player = beside(helper, car[0], door);
                            helper.assertTrue(
                                    use(helper, player), "the click did nothing: " + what);
                            helper.assertValueEqual(car[0].seatOf(player), 0, "seat: " + what);
                            car[0].discard();
                        });
    }

    /**
     * He sees the door of the truck before him, but the server would drop his click. The target
     * stays the one that the game has found: a click there may still eat, shoot or place a block.
     */
    public static void aSectionThatTheServerDoesNotReachIsNoTarget(GameTestHelper helper) {
        VehicleEntity truck = park(helper, VehicleKind.TRUCK, NOSE_DOWN, ONE_IN_ONE);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Player player = beside(helper, truck, TRUCK_DOOR);
                            Vec3 eye = player.getEyePosition();
                            double toTheDoor = eye.distanceTo(drawn(truck, TRUCK_DOOR));
                            HitResult old = VehicleTestGuest.pickOfTheGame(player);
                            helper.assertTrue(
                                    toTheDoor < player.entityInteractionRange()
                                            && toTheDoor < eye.distanceTo(old.getLocation())
                                            && !(old instanceof EntityHitResult),
                                    "the drawn door is not the first thing in his reach");

                            HitResult found = VehicleTestGuest.pick(player);
                            helper.assertTrue(
                                    found.getType() == old.getType()
                                            && found.getLocation().equals(old.getLocation()),
                                    "he aims at " + found + " and not at " + old);
                            ramp(helper, FLAT);
                        })
                .thenSucceed();
    }

    public static void aBlockBeforeTheDoorWins(GameTestHelper helper) {
        VehicleEntity jeep = park(helper, VehicleKind.JEEP, NOSE_DOWN, ONE_IN_TWO);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Player player = beside(helper, jeep, JEEP_DOOR);
                            BlockPos between = BlockPos.containing(halfway(player, jeep));
                            helper.getLevel()
                                    .setBlockAndUpdate(between, Blocks.STONE.defaultBlockState());
                            HitResult hit = VehicleTestGuest.pick(player);
                            helper.assertTrue(
                                    hit instanceof BlockHitResult onBlock
                                            && onBlock.getType() == HitResult.Type.BLOCK
                                            && onBlock.getBlockPos().equals(between),
                                    "he aims at " + hit);
                            ramp(helper, FLAT);
                        })
                .thenSucceed();
    }

    public static void aCowBeforeTheDoorWins(GameTestHelper helper) {
        VehicleEntity jeep = park(helper, VehicleKind.JEEP, NOSE_DOWN, ONE_IN_TWO);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Player player = beside(helper, jeep, JEEP_DOOR);
                            Mob cow =
                                    helper.spawnWithNoFreeWill(
                                            EntityTypes.COW, new Vec3(2.0, 1.0, 2.0));
                            Vec3 middle = halfway(player, jeep);
                            cow.setPos(middle.subtract(0.0, cow.getBbHeight() / 2.0, 0.0));
                            helper.assertTrue(
                                    VehicleTestGuest.pick(player) instanceof EntityHitResult hit
                                            && hit.getEntity() == cow,
                                    "he does not aim at the cow");
                            cow.discard();
                            assertAimsAt(helper, player, jeep);
                            ramp(helper, FLAT);
                        })
                .thenSucceed();
    }

    /** The click goes to the block. When the block is gone, the same look gets him in. */
    public static void theSameClickThroughABlockDoesNothing(GameTestHelper helper) {
        VehicleEntity jeep = park(helper, VehicleKind.JEEP, NOSE_DOWN, ONE_IN_TWO);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Player player = beside(helper, jeep, JEEP_DOOR);
                            BlockPos between = BlockPos.containing(halfway(player, jeep));
                            helper.getLevel()
                                    .setBlockAndUpdate(between, Blocks.STONE.defaultBlockState());
                            helper.assertFalse(use(helper, player), "he clicks through a block");
                            helper.assertValueEqual(jeep.seatOf(player), -1, "his seat");

                            helper.getLevel()
                                    .setBlockAndUpdate(between, Blocks.AIR.defaultBlockState());
                            helper.assertTrue(use(helper, player), "the click did nothing");
                            helper.assertValueEqual(jeep.seatOf(player), 0, "his seat");
                            ramp(helper, FLAT);
                        })
                .thenSucceed();
    }

    /** Only a changed client sends such a place. */
    public static void aPlaceOneBlockBesideTheShapeIsRefused(GameTestHelper helper) {
        VehicleEntity jeep = park(helper, VehicleKind.JEEP, NOSE_DOWN, ONE_IN_TWO);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Player player = beside(helper, jeep, JEEP_DOOR);
                            EntityHitResult hit = assertAimsAt(helper, player, jeep);
                            Entity section = hit.getEntity();
                            Vec3 place = hit.getLocation().subtract(section.position());
                            Vec3 out = drawn(jeep, JEEP_DOOR.add(0.0, 1.0, 0.0));
                            Vec3 farther = place.add(out).subtract(drawn(jeep, JEEP_DOOR));
                            player.interactOn(section, InteractionHand.MAIN_HAND, farther);
                            helper.assertValueEqual(
                                    jeep.seatOf(player),
                                    -1,
                                    "his seat after a click at " + farther);
                            player.interactOn(section, InteractionHand.MAIN_HAND, place);
                            helper.assertValueEqual(
                                    jeep.seatOf(player), 0, "his seat after a click at " + place);
                            ramp(helper, FLAT);
                        })
                .thenSucceed();
    }

    /**
     * The ground rises under the nose of a parked Jeep while a player looks at it in each tick. The
     * next read finds the wheels all the way up, as if nobody had looked. The picture reads the
     * ground once in 20 ticks, so a wheel that it finds halfway stays there for a second.
     */
    public static void aLookDoesNotMoveTheWheelsOfAParkedVehicle(GameTestHelper helper) {
        VehicleEntity jeep = park(helper, VehicleKind.JEEP, NOSE_DOWN, FLAT);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            Player player = besideWheel(helper, jeep, 0);
                            for (int x = 1; x < MIDDLE; x++) {
                                for (int z = 1; z <= SIZE; z++) {
                                    helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE_SLAB);
                                }
                            }
                            for (int tick = 0; tick < LOOKS; tick++) {
                                jeep.tickCount++;
                                VehicleTestGuest.pick(player);
                            }
                            double afterTheLooks = pitch(jeep);
                            // After a tick with no read the wheels go to their ground at once.
                            jeep.tickCount += 2;
                            double settled = pitch(jeep);
                            helper.assertTrue(settled > 1.0, "its nose is not up: " + settled);
                            helper.assertValueEqual(afterTheLooks, settled, "its pitch");
                            ramp(helper, FLAT);
                        })
                .thenSucceed();
    }

    private static double pitch(VehicleEntity vehicle) {
        GroundPose pose = new GroundPose(vehicle.spec().wheelCount());
        VehicleTerrain.groundPose(vehicle, pose);
        return pose.pitchDegrees();
    }

    // ---- On a wheel ----

    /**
     * On level ground, 0.2 block above it. The last wheel of the truck is 8 blocks behind the place
     * of the truck, so this also shows that the search goes as far as the vehicle does.
     */
    public static void theWrenchOnTheLowerHalfOfEachWheelTakesTheLastPartOff(
            GameTestHelper helper) {
        for (VehicleKind kind : VehicleKind.values()) {
            for (int wheel = 0; wheel < kind.spec().wheelCount(); wheel++) {
                VehicleEntity car = onLevelGround(helper, kind);
                Player player = besideWheel(helper, car, wheel);
                hold(player, new ItemStack(VehicleInit.WRENCH.get()));
                player.setShiftKeyDown(true);
                String what = "wheel " + wheel + " of " + kind;
                helper.assertFalse(
                        VehicleTestGuest.pickOfTheGame(player) instanceof EntityHitResult,
                        "the game finds the vehicle without help at " + what);
                helper.assertTrue(use(helper, player), "the click did nothing at " + what);
                int left = car.spec().allParts() & ~(1 << car.spec().doorBit(false));
                helper.assertValueEqual(car.parts(), left, "the parts after a click at " + what);
                car.discard();
            }
        }
        helper.succeed();
    }

    /** Of the Jeep, whose wheels have a colour of their own. */
    public static void aDyeOnTheLowerHalfOfAWheelColoursTheVehicle(GameTestHelper helper) {
        VehicleEntity jeep = onLevelGround(helper, VehicleKind.JEEP);
        Player player = besideWheel(helper, jeep, 0);
        hold(player, new ItemStack(Items.DYE.pick(DyeColor.RED)));
        helper.assertTrue(use(helper, player), "the click did nothing");
        int expected = VehiclePaint.with(0, VehiclePaint.Zone.WHEELS, DyeColor.RED);
        helper.assertValueEqual(jeep.paint(), expected, "the colours");
        helper.succeed();
    }

    public static void anEmptyHandOnTheLowerHalfOfAWheelGetsIn(GameTestHelper helper) {
        for (VehicleKind kind : VehicleKind.values()) {
            VehicleEntity car = onLevelGround(helper, kind);
            Player player = besideWheel(helper, car, kind.spec().wheelCount() - 1);
            helper.assertTrue(use(helper, player), "the click did nothing on " + kind);
            helper.assertValueEqual(car.seatOf(player), 0, "his seat in " + kind);
            car.discard();
        }
        helper.succeed();
    }

    // ---- The player ----

    /**
     * Stands a player on the slope beside a place on the left side of a body, and turns his eyes to
     * it: 1.6 blocks away, or half as far where the valley side leaves him too low to reach it.
     */
    private static Player beside(GameTestHelper helper, VehicleEntity car, Vec3 place) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 target = drawn(car, place);
        for (double away : new double[] {1.6, 0.8}) {
            Vec3 ground = drawn(car, place.add(0.0, away, 0.0));
            player.setPos(ground.x, groundAt(helper, ground, player), ground.z);
            if (player.getEyePosition().closerThan(target, player.entityInteractionRange())) {
                break;
            }
        }
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
        return player;
    }

    /** Stands a player beside a wheel, with his eyes on its outer face near the ground. */
    private static Player besideWheel(GameTestHelper helper, VehicleEntity car, int wheel) {
        VehicleSpec spec = car.spec();
        double forward = spec.wheelForward()[wheel];
        double side = Math.signum(spec.wheelLeft()[wheel]);
        double outside = Math.abs(spec.wheelLeft()[wheel]) + spec.tyreWidth() / 2.0;
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(drawn(car, new Vec3(forward, side * (outside + 1.6), 0.0)));
        player.lookAt(
                EntityAnchorArgument.Anchor.EYES,
                drawn(car, new Vec3(forward, side * outside, 0.2)));
        return player;
    }

    /** Returns the place between his eye and the door, clear of both. */
    private static Vec3 halfway(Player player, VehicleEntity jeep) {
        return player.getEyePosition().lerp(drawn(jeep, JEEP_DOOR), 0.5);
    }

    private static void hold(Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private static EntityHitResult assertAimsAt(
            GameTestHelper helper, Player player, VehicleEntity car) {
        HitResult found = VehicleTestGuest.pick(player);
        if (found instanceof EntityHitResult hit
                && hit.getEntity() instanceof VehicleSectionEntity section
                && section.parent() == car) {
            return hit;
        }
        throw helper.assertionException("vehicle: he does not aim at a section, but at " + found);
    }

    /**
     * Clicks with the main hand on what is under his crosshair, as the client and the server do.
     * The client sends every click on a section ({@code AimPick.isInReach}).
     *
     * @return whether an entity took the click
     */
    private static boolean use(GameTestHelper helper, Player player) {
        if (!(VehicleTestGuest.pick(player) instanceof EntityHitResult hit)) {
            return false;
        }
        Entity clicked = hit.getEntity();
        helper.assertTrue(
                player.isWithinEntityInteractionRange(clicked.getBoundingBox(), SERVER_SLACK),
                "the server finds the clicked section too far away: " + clicked);
        Vec3 place = hit.getLocation().subtract(clicked.position());
        return player.interactOn(clicked, InteractionHand.MAIN_HAND, place).consumesAction();
    }

    // ---- The vehicle and its ground ----

    /** Returns where the game draws a place of a body, forward, left and up in its own frame. */
    private static Vec3 drawn(VehicleEntity car, Vec3 place) {
        GroundPose pose = new GroundPose(car.spec().wheelCount());
        VehicleTerrain.groundPose(car, pose);
        double pitch = Math.toRadians(pose.pitchDegrees());
        double roll = Math.toRadians(pose.rollDegrees());
        double aside = place.y * Math.cos(roll) + place.z * Math.sin(roll);
        double above = place.z * Math.cos(roll) - place.y * Math.sin(roll);
        double ahead = place.x - pose.pivotForward();
        double forward = pose.pivotForward() + ahead * Math.cos(pitch) - above * Math.sin(pitch);
        double up = pose.chassisHeight() + ahead * Math.sin(pitch) + above * Math.cos(pitch);
        float yaw = car.getYRot();
        return car.position()
                .add(
                        VehicleSpec.offsetX(forward, aside, yaw),
                        up,
                        VehicleSpec.offsetZ(forward, aside, yaw));
    }

    private static VehicleEntity onLevelGround(GameTestHelper helper, VehicleKind kind) {
        return VehicleTestRig.built(
                helper,
                kind,
                kind == VehicleKind.JEEP
                        ? VehicleBuildGameTests.MIDDLE
                        : VehicleBuildGameTests.TRUCK_PLACE,
                0.0F);
    }

    /** Makes a slope and puts a finished vehicle on its middle, on the highest block under it. */
    private static VehicleEntity park(
            GameTestHelper helper, VehicleKind kind, float yaw, int slope) {
        ramp(helper, slope);
        VehicleSpec spec = kind.spec();
        double middle = (spec.nose() + spec.tail()) / 2.0;
        boolean isAcross = yaw != NOSE_DOWN && yaw != -NOSE_DOWN;
        double half = (isAcross ? spec.bodyWidth() : spec.length()) / 2.0;
        Vec3 place =
                new Vec3(
                        MIDDLE - VehicleSpec.offsetX(middle, 0.0, yaw),
                        top((int) (MIDDLE + half), slope),
                        MIDDLE - VehicleSpec.offsetZ(middle, 0.0, yaw));
        return VehicleTestRig.builtAt(helper, kind, helper.absoluteVec(place), yaw);
    }

    /**
     * Fills the arena with a slope, or empties it. The steepest one is higher than the arena, so
     * each test ends with {@link #FLAT}: nobody else would take those blocks away.
     */
    private static void ramp(GameTestHelper helper, int slope) {
        double highest = top(SIZE, SLOPES[SLOPES.length - 1]);
        for (int x = 1; x <= SIZE; x++) {
            double top = top(x, slope);
            int whole = (int) top;
            for (int y = 1; y <= highest; y++) {
                Block block =
                        y < whole
                                ? Blocks.STONE
                                : y == whole && top > whole ? Blocks.STONE_SLAB : Blocks.AIR;
                for (int z = 1; z <= SIZE; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!helper.getBlockState(pos).is(block)) {
                        helper.setBlock(pos, block);
                    }
                }
            }
        }
    }

    /** Returns the height of the slope in a row of blocks; the floor of the arena is at 1. */
    private static double top(int x, int slope) {
        return 1.0 + (x - 1) * slope / 2 / 2.0;
    }

    /** Returns the height of the ground under or over a place, both in the level. */
    private static double groundAt(GameTestHelper helper, Vec3 place, Player player) {
        Vec3 high = new Vec3(place.x, helper.absoluteVec(Vec3.ZERO).y + 2 * SIZE, place.z);
        ClipContext down =
                new ClipContext(
                        high,
                        high.subtract(0.0, 2 * SIZE, 0.0),
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        player);
        return helper.getLevel().clip(down).getLocation().y;
    }
}
