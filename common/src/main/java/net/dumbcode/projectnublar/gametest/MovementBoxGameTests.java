package net.dumbcode.projectnublar.gametest;

import java.util.Comparator;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the two boxes of a dinosaur (F2.2). By its movement box, the torso and the legs, it
 * meets blocks. Its body box, with the neck and the head, takes hits and clicks, and all that
 * stands for its size counts it: its room to grow, its distances in a herd and the boats that it
 * fits in. Run a test with {@code /test run projectnublar:<name>}, where the name is the method
 * name in lower case.
 *
 * <p>The arena is 24 x 24 blocks with walls 4 high, under an open sky, because a Brachiosaurus is
 * higher than vanilla's barrier roof.
 */
public final class MovementBoxGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final BlockPos MIDDLE = GrowthGameTests.MIDDLE;

    /** The rows of blocks between the two side walls of the arena. */
    private static final int FIRST_ROW = 1;

    private static final int LAST_ROW = 22;

    /** The first column of a wall or a bank. The walks go to higher x. */
    private static final int BANK_X = LandPathGameTests.BANK_X;

    /** The wall with the gap: 6 blocks are free in the gap, and 2 lie over them. */
    private static final int WALL_BLOCKS = 8;

    private static final int GAP_BLOCKS = 6;

    /** The two sides of a fence in its block, and its height for a body. */
    private static final double FENCE_FIRST = 0.375;

    private static final double FENCE_LAST = 0.625;
    private static final double FENCE_HEIGHT = 1.5;

    /** An adult Brachiosaurus has 4 parts, each a quarter of its 12.43 blocks high. */
    private static final int BRACHIOSAURUS_PARTS = 4;

    private static final double BRACHIOSAURUS_PART_HEIGHT = 3.1075;

    /** A border between two sections of the world lies this far above the feet, in blocks. */
    private static final int BELOW_BORDER = 6;

    /** A fast arrow, in blocks per tick: it meets the body in its first tick, with no margin. */
    private static final float ARROW_SPEED = 3F;

    private static final int ARROW_TICKS = 5;

    /** Vanilla's {@code maxValue} of a look, larger than the way to a body here. */
    private static final double LOOK_REACH = 16;

    /** Ticks for a held animal to take each growth pass that has room. */
    private static final int HELD_TICKS = 260;

    /** Three quarters of the 47 days of a Triceratops, in 200 steps. */
    private static final int GROWTH_STEPS = 200;

    private static final long GROWTH_STEP_TICKS = 4_230;

    /** Ticks for a swimmer to reach its waterline, and for a boat to lie still. */
    private static final int FLOAT_TICKS = 40;

    /** A Gallimimus swims 0.025 blocks per tick, and it has some 3 blocks to go. */
    private static final int SWIM_TICKS = 220;

    /** The ticks in which a calf goes the last blocks to a parent that stands. */
    private static final int ARRIVE_TICKS = 100;

    /** Ticks for one growth pass, which finds the place beside the wall. */
    private static final int BESIDE_WALL_TICKS = 20;

    /** Ticks in which a boat takes an animal that it touches. */
    private static final int BOARD_TICKS = 5;

    /** The yaw of an animal that looks to higher x. */
    private static final float AHEAD = -90F;

    private static final double TOLERANCE = GrowthGameTests.TOLERANCE;

    private MovementBoxGameTests() {
        throw new AssertionError("No MovementBoxGameTests instances");
    }

    // The boxes.

    /** The table of the package, for each species with the size mode on and off. */
    public static void eachAdultHasTheBoxAndEyeHeightOfTheTableInBothSizeModes(
            GameTestHelper helper) {
        // The type, the width, the height, the eyes, the body width, the body height, the step.
        List<Adult> adults =
                List.of(
                        new Adult(
                                EntityInit.TYRANNOSAURUS_REX.get(), 1.56, 3.81, 3.4, 1.56, 4.0, 1),
                        new Adult(EntityInit.VELOCIRAPTOR.get(), 0.67, 1.53, 1.785, 0.67, 2.1, 1),
                        new Adult(
                                EntityInit.DILOPHOSAURUS.get(), 0.94, 2.43, 2.5585, 0.94, 3.01, 1),
                        new Adult(EntityInit.GALLIMIMUS.get(), 0.8, 2.39, 2.21, 1.2, 2.6, 1),
                        new Adult(EntityInit.TRICERATOPS.get(), 1.45, 2.81, 2.55, 1.45, 3.0, 1),
                        new Adult(
                                EntityInit.PARASAUROLOPHUS.get(), 1.63, 3.77, 3.6125, 1.63, 4.25, 1),
                        new Adult(
                                EntityInit.BRACHIOSAURUS.get(),
                                2.37,
                                5.96,
                                10.5655,
                                2.37,
                                12.43,
                                2.5));
        for (Adult adult : adults) {
            for (boolean isScaleModeOn : new boolean[] {true, false}) {
                adult.check(helper, isScaleModeOn);
            }
        }
        helper.succeed();
    }

    /**
     * The sizes of an adult of one species, in blocks.
     *
     * @param type the species
     * @param width the width of the box that meets blocks
     * @param height the height of that box
     * @param eyes the height of the eyes
     * @param bodyWidth the width of the body box
     * @param bodyHeight the height of the body box, where the name tag is too
     * @param step the highest step
     */
    private record Adult(
            EntityType<? extends Dinosaur> type,
            double width,
            double height,
            double eyes,
            double bodyWidth,
            double bodyHeight,
            double step) {
        void check(GameTestHelper helper, boolean isScaleModeOn) {
            Dinosaur animal =
                    GrowthGameTests.spawnWithScaleMode(helper, this.type, 1, isScaleModeOn);
            String who = " of " + this.type + ", size mode " + isScaleModeOn;
            assertNear(helper, animal.getBbWidth(), this.width, "the width" + who);
            assertNear(helper, animal.getBbHeight(), this.height, "the height" + who);
            assertNear(helper, animal.getEyeHeight(), this.eyes, "the eyes" + who);
            assertNear(helper, animal.bodyBox().width(), this.bodyWidth, "the body width" + who);
            assertNear(helper, animal.bodyBox().height(), this.bodyHeight, "the body height" + who);
            Vec3 tag = animal.getAttachments().get(EntityAttachment.NAME_TAG, 0, 0F);
            assertNear(helper, tag.y, this.bodyHeight, "the name tag" + who);
            assertNear(helper, animal.maxUpStep(), this.step, "the step" + who);
            animal.discard();
        }
    }

    // Walks.

    /** Its neck is in the blocks over the gap, and the wall has no other way through. */
    public static void anAdultBrachiosaurusWalksThroughAGapThreeWideAndSixHigh(
            GameTestHelper helper) {
        WalkVerdict verdict = WalkVerdict.of(helper, placeWall(helper, 11, 13));
        Dinosaur animal = brachiosaurusAtStart(helper);
        verdict.watch(animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                helper.assertTrue(
                                        findWayBehindTheWall(helper, animal).canReach(),
                                        "no way through the gap"))
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, animal).x;
                    helper.assertTrue(x > BANK_X + 3, "it came only to x " + x);
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            verdict.ticksChecked() > LandPathGameTests.STAND_TICKS,
                            "nobody looked at the walk");
                    clearWall(helper);
                })
                .thenSucceed();
    }

    /** The same wall with a gap that is narrower than its 2.37 blocks, and then one block wider. */
    public static void andFindsNoPathThroughAGapTwoWide(GameTestHelper helper) {
        placeWall(helper, 12, 13);
        Dinosaur animal = brachiosaurusAtStart(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                helper.assertFalse(
                                        findWayBehindTheWall(helper, animal).canReach(),
                                        "there is a way through the narrow gap"))
                .thenExecuteAfter(
                        LandPathGameTests.NO_WAY_TICKS,
                        () -> {
                            double front = LandPathGameTests.relative(helper, animal).x + 2.37 / 2;
                            helper.assertTrue(
                                    front <= BANK_X + TOLERANCE, "its front is at x " + front);
                            for (int up = 0; up < GAP_BLOCKS; up++) {
                                helper.setBlock(new BlockPos(BANK_X, FLOOR_Y + up, 11), Blocks.AIR);
                            }
                            helper.assertTrue(
                                    findWayBehindTheWall(helper, animal).canReach(),
                                    "no way through the wider gap");
                            clearWall(helper);
                        })
                .thenSucceed();
    }

    public static void anAdultBrachiosaurusClimbsATwoBlockBank(GameTestHelper helper) {
        for (int x = BANK_X; x <= LAST_ROW; x++) {
            for (int up = 0; up < 2; up++) {
                LandPathGameTests.fillLine(
                        helper, x, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
            }
        }
        AABB bank = new AABB(BANK_X, FLOOR_Y, FIRST_ROW, LAST_ROW + 1, FLOOR_Y + 2, LAST_ROW + 1);
        WalkVerdict verdict = WalkVerdict.of(helper, List.of(bank));
        Dinosaur animal = brachiosaurusAtStart(helper);
        verdict.watch(animal);
        ChunkLoadWatch.guard(helper);
        BlockPos goal = new BlockPos(BANK_X + 5, FLOOR_Y + 2, LandPathGameTests.MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path path = LandPathGameTests.findPath(helper, animal, goal);
                            helper.assertTrue(path.canReach(), "no way up the bank");
                        })
                .thenWaitUntil(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, animal);
                    helper.assertTrue(
                            place.x > BANK_X + 3 && Math.abs(place.y - FLOOR_Y - 2) < TOLERANCE,
                            "it is at " + place);
                })
                .thenSucceed();
    }

    private static Dinosaur brachiosaurusAtStart(GameTestHelper helper) {
        return LandPathGameTests.walker(
                helper, EntityInit.BRACHIOSAURUS.get(), LandPathGameTests.START, 1);
    }

    private static Path findWayBehindTheWall(GameTestHelper helper, Dinosaur animal) {
        BlockPos goal = new BlockPos(BANK_X + 6, FLOOR_Y, LandPathGameTests.MIDDLE_ROW);
        return LandPathGameTests.findPath(helper, animal, goal);
    }

    /**
     * Sets a wall across the whole arena with one gap in it.
     *
     * @return the boxes of the wall, relative to the test
     */
    private static List<AABB> placeWall(GameTestHelper helper, int firstRow, int lastRow) {
        // The upper rows are above the arena, which vanilla does not clear.
        helper.runBeforeTestEnd(() -> clearWall(helper));
        for (int up = 0; up < WALL_BLOCKS; up++) {
            for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                boolean isInGap = up < GAP_BLOCKS && z >= firstRow && z <= lastRow;
                if (!isInGap) {
                    helper.setBlock(new BlockPos(BANK_X, FLOOR_Y + up, z), Blocks.STONE);
                }
            }
        }
        int lintel = FLOOR_Y + GAP_BLOCKS;
        int top = FLOOR_Y + WALL_BLOCKS;
        return List.of(
                new AABB(BANK_X, FLOOR_Y, FIRST_ROW, BANK_X + 1, top, firstRow),
                new AABB(BANK_X, FLOOR_Y, lastRow + 1, BANK_X + 1, top, LAST_ROW + 1),
                new AABB(BANK_X, lintel, firstRow, BANK_X + 1, top, lastRow + 1));
    }

    private static void clearWall(GameTestHelper helper) {
        for (int up = 0; up < WALL_BLOCKS; up++) {
            LandPathGameTests.fillLine(
                    helper, BANK_X, FLOOR_Y + up, Blocks.AIR.defaultBlockState());
        }
    }

    // Hits and clicks.

    /**
     * One arrow at the middle of each part. The two upper parts are above the box by which the
     * animal walks. A border between two sections of the world lies inside the animal: vanilla
     * looks for the entities at a place only 4 blocks below it. The arrow of light shows that its
     * effect comes through too.
     */
    public static void anArrowAtEachPartOfABrachiosaurusHurtsIt(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        int lowest = helper.absolutePos(MIDDLE).getY() + BELOW_BORDER;
        int section = SectionPos.blockToSectionCoord(lowest + SectionPos.SECTION_MAX_INDEX);
        int border = SectionPos.sectionToBlockCoord(section);
        animal.setPos(animal.getX(), border - BELOW_BORDER, animal.getZ());
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                GrowthGameTests.SETTLE_TICKS,
                                () -> assertAdultBrachiosaurusParts(helper, animal));
        float[] health = new float[1];
        for (int part = 0; part < BRACHIOSAURUS_PARTS; part++) {
            double up = (part + 0.5) * BRACHIOSAURUS_PART_HEIGHT;
            String what = "an arrow " + up + " blocks over its feet";
            sequence.thenExecute(
                            () -> {
                                animal.invulnerableTime = 0;
                                animal.removeEffect(MobEffects.GLOWING);
                                health[0] = animal.getHealth();
                                shootEast(helper, animal.position().add(-2.2, up, 0));
                            })
                    .thenExecuteAfter(
                            ARROW_TICKS,
                            () -> {
                                helper.assertTrue(
                                        animal.getHealth() < health[0], what + " does not hurt it");
                                helper.assertTrue(
                                        animal.hasEffect(MobEffects.GLOWING),
                                        what + " does not light it up");
                            });
        }
        sequence.thenSucceed();
    }

    /**
     * The arrow passes 0.5 blocks beside the middle: the box by which the animal walks ends at 0.4
     * and its body at 0.6. One at 0.65 does nothing.
     */
    public static void anArrowAtTheSideOfAGallimimusOutsideItsMovementBoxHurtsIt(
            GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), 1);
        double side = 0.5;
        helper.assertTrue(
                animal.getBbWidth() / 2 < side, "the arrow meets the box by which it walks");
        float full = animal.getHealth();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> shootEast(helper, animal.position().add(-1.6, 1.3, 0.65)))
                .thenExecuteAfter(
                        ARROW_TICKS,
                        () -> {
                            helper.assertTrue(
                                    animal.getHealth() == full,
                                    "an arrow beside its body hurts it");
                            shootEast(helper, animal.position().add(-1.6, 1.3, side));
                        })
                .thenExecuteAfter(
                        ARROW_TICKS,
                        () ->
                                helper.assertTrue(
                                        animal.getHealth() < full,
                                        "an arrow at the side of its body does not hurt it"))
                .thenSucceed();
    }

    /** The player looks at the head and uses a name tag there. */
    public static void aUseAtTheHeadPartReachesTheAnimal(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Daisy"));
        player.setItemInHand(InteractionHand.MAIN_HAND, tag);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            EntityHitResult hit = lookAtHead(helper, player, animal);
                            Entity part = hit.getEntity();
                            Vec3 place = hit.getLocation().subtract(part.position());
                            InteractionResult result =
                                    player.interactOn(part, InteractionHand.MAIN_HAND, place);
                            helper.assertTrue(result.consumesAction(), "the use gave " + result);
                            Component name = animal.getCustomName();
                            helper.assertTrue(
                                    name != null && name.getString().equals("Daisy"),
                                    "the name of the animal is " + name);
                        })
                .thenSucceed();
    }

    /** The hit is the player's own hit at the animal, so its weapon and its critical hit count. */
    public static void aHitAtTheHeadPartIsAHitAtTheAnimal(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        float full = animal.getHealth();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            player.attack(lookAtHead(helper, player, animal).getEntity());
                            helper.assertTrue(animal.getHealth() < full, "it is not hurt");
                            helper.assertTrue(
                                    player.getLastHurtMob() == animal,
                                    "the player hit " + player.getLastHurtMob());
                        })
                .thenSucceed();
    }

    /** Looks along a line through the head of an adult Brachiosaurus, 12 blocks over its feet. */
    private static EntityHitResult lookAtHead(
            GameTestHelper helper, Player player, Dinosaur animal) {
        Vec3 from = animal.position().add(-3, 12, 0);
        Vec3 to = animal.position().add(3, 12, 0);
        EntityHitResult hit =
                ProjectileUtil.getEntityHitResult(
                        player,
                        from,
                        to,
                        new AABB(from, to).inflate(1),
                        EntitySelector.CAN_BE_PICKED,
                        LOOK_REACH);
        helper.assertTrue(
                hit != null
                        && hit.getEntity() instanceof DinosaurPart part
                        && part.getParent() == animal,
                "the look at its head meets " + hit);
        return hit;
    }

    private static void shootEast(GameTestHelper helper, Vec3 from) {
        ServerLevel level = helper.getLevel();
        SpectralArrow arrow =
                new SpectralArrow(
                        level, from.x, from.y, from.z, new ItemStack(Items.SPECTRAL_ARROW), null);
        arrow.shoot(1, 0, 0, ARROW_SPEED, 0F);
        level.addFreshEntity(arrow);
    }

    // The parts.

    /** Half grown it is 6.795 blocks high, so 2 parts fill it; an adult has 4. */
    public static void aHalfGrownBrachiosaurusHasPartsOfItsOwnSizeAndAfterGrowthOfTheNewSize(
            GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 0.5);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            assertParts(helper, animal, 2, 1.2956, 3.3975);
                            animal.setGrowthFraction(1);
                        })
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> assertAdultBrachiosaurusParts(helper, animal))
                .thenSucceed();
    }

    public static void afterSaveAndLoadTheAnimalHasItsPartsOnceAndNoPartIsInTheSave(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Dinosaur animal = GrowthGameTests.spawn(helper, type, 1);
        Dinosaur[] loaded = new Dinosaur[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            assertAdultBrachiosaurusParts(helper, animal);
                            List<DinosaurPart> parts = partsOf(helper, animal);
                            for (DinosaurPart part : parts) {
                                helper.assertFalse(isSaved(helper, part), "a part is saved");
                            }
                            CompoundTag saved = GrowthGameTests.save(helper, animal);
                            String id = EntityType.getKey(parts.getFirst().getType()).toString();
                            helper.assertFalse(
                                    saved.toString().contains(id), "a part is in " + saved);

                            animal.discard();
                            for (DinosaurPart part : parts) {
                                helper.assertTrue(part.isRemoved(), "a part stays behind");
                            }
                            loaded[0] = GrowthGameTests.load(helper, type, saved);
                        })
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            assertAdultBrachiosaurusParts(helper, loaded[0]);
                            helper.assertValueEqual(
                                    partsNear(helper, loaded[0]).size(),
                                    BRACHIOSAURUS_PARTS,
                                    "all parts at its place");
                        })
                .thenSucceed();
    }

    /** Vanilla removes an animal whose chunk unloads in another way than one that dies. */
    public static void anAnimalWhoseChunkUnloadsTakesItsPartsWithIt(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            List<DinosaurPart> parts = partsOf(helper, animal);
                            helper.assertValueEqual(
                                    parts.size(), BRACHIOSAURUS_PARTS, "the number of its parts");
                            animal.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                            for (DinosaurPart part : parts) {
                                helper.assertTrue(part.isRemoved(), "a part stays behind");
                            }
                        })
                .thenSucceed();
    }

    private static boolean isSaved(GameTestHelper helper, Entity entity) {
        return entity.save(
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess()));
    }

    private static void assertAdultBrachiosaurusParts(GameTestHelper helper, Dinosaur animal) {
        assertParts(helper, animal, BRACHIOSAURUS_PARTS, 2.37, BRACHIOSAURUS_PART_HEIGHT);
    }

    /** Whether so many parts of this size stand one on the other, the first one at the feet. */
    private static void assertParts(
            GameTestHelper helper, Dinosaur animal, int count, double width, double height) {
        List<DinosaurPart> parts = partsOf(helper, animal);
        helper.assertValueEqual(parts.size(), count, "the number of its parts");
        for (int i = 0; i < count; i++) {
            DinosaurPart part = parts.get(i);
            assertNear(helper, part.getBbWidth(), width, "the width of part " + i);
            assertNear(helper, part.getBbHeight(), height, "the height of part " + i);
            assertNear(helper, part.getY() - animal.getY(), i * height, "the foot of part " + i);
        }
    }

    /** The parts of an animal, the lowest one first. */
    private static List<DinosaurPart> partsOf(GameTestHelper helper, Dinosaur animal) {
        return partsNear(helper, animal).stream()
                .filter(part -> part.getParent() == animal)
                .sorted(Comparator.comparingDouble(DinosaurPart::getY))
                .toList();
    }

    private static List<DinosaurPart> partsNear(GameTestHelper helper, Dinosaur animal) {
        AABB place = animal.bodyBoxInWorld().inflate(2);
        return helper.getLevel().getEntitiesOfClass(DinosaurPart.class, place);
    }

    // Suffocation.

    /** The stone is round its eyes, 10.57 blocks over the ground: only its neck is there. */
    public static void aBrachiosaurusWithItsHeadInARoofTakesNoSuffocationDamage(
            GameTestHelper helper) {
        BlockPos roof = MIDDLE.above(10);
        GrowthGameTests.placeRoof(helper, roof, Blocks.STONE.defaultBlockState());
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        60,
                        () -> {
                            GrowthGameTests.assertUnhurt(helper, animal, 300);
                            clearRoof(helper, roof);
                        })
                .thenSucceed();
    }

    /** Its eyes are at 2.21 blocks, inside the box by which it walks. */
    public static void aGallimimusWithItsEyesInStoneStillDoes(GameTestHelper helper) {
        BlockPos roof = MIDDLE.above(2);
        GrowthGameTests.placeRoof(helper, roof, Blocks.STONE.defaultBlockState());
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), 1);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    DamageSource last = animal.getLastDamageSource();
                    helper.assertTrue(
                            last != null && last.is(DamageTypes.IN_WALL),
                            "its last hit is " + last);
                })
                .thenExecute(() -> clearRoof(helper, roof))
                .thenSucceed();
    }

    // The room to grow.

    /**
     * The infant stands 0.02 blocks from the fence and gets a little older in each tick. It steps
     * aside as it gets wider, up to its adult size, and is never in the fence.
     */
    public static void aGrowingTriceratopsBesideAFenceNeverOverlapsIt(GameTestHelper helper) {
        int fenceX = 8;
        BlockState fence =
                Blocks.OAK_FENCE
                        .defaultBlockState()
                        .setValue(FenceBlock.NORTH, true)
                        .setValue(FenceBlock.SOUTH, true);
        LandPathGameTests.fillLine(helper, fenceX, FLOOR_Y, fence);
        AABB solid =
                new AABB(
                        fenceX + FENCE_FIRST,
                        FLOOR_Y,
                        FIRST_ROW,
                        fenceX + FENCE_LAST,
                        FLOOR_Y + FENCE_HEIGHT,
                        LAST_ROW + 1);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), 0.25);
        // The infant is 0.464 blocks wide.
        double x = fenceX + FENCE_LAST + 0.02 + 0.464 / 2;
        animal.setPos(helper.absoluteVec(new Vec3(x, FLOOR_Y, 12.5)));
        WalkVerdict verdict = WalkVerdict.of(helper, List.of(solid));
        verdict.watch(animal);
        helper.startSequence()
                .thenExecuteFor(GROWTH_STEPS, () -> animal.shiftBirthStamp(GROWTH_STEP_TICKS))
                .thenWaitUntil(() -> assertNear(helper, animal.getBbWidth(), 1.45, "the width"))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    verdict.ticksChecked() > GROWTH_STEPS,
                                    "nobody looked at the growth");
                            helper.assertTrue(
                                    GrowthGameTests.isBodyFree(helper, animal),
                                    "the body is in the fence");
                        })
                .thenSucceed();
    }

    /**
     * The young animal touches a wall with the box by which it walks, so its body box is 0.06
     * blocks in the wall. It steps aside and is full-grown at once.
     */
    public static void aGallimimusThatTouchesAWallStepsAsideAndGrows(GameTestHelper helper) {
        int wallX = 8;
        for (int up = 0; up < 4; up++) {
            LandPathGameTests.fillLine(
                    helper, wallX, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
        }
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), 0.25);
        // At 0.32 of the adult size it walks by a box of 0.256 blocks.
        assertNear(helper, animal.getBbWidth(), 0.256, "the width of the young animal");
        double x = wallX + 1 + 0.256 / 2 + 0.001;
        animal.setPos(helper.absoluteVec(new Vec3(x, FLOOR_Y, 12.5)));
        animal.setGrowthFraction(1);
        helper.startSequence()
                .thenExecuteAfter(
                        BESIDE_WALL_TICKS,
                        () -> {
                            assertNear(helper, animal.getBbWidth(), 0.8, "the width");
                            helper.assertTrue(
                                    GrowthGameTests.isBodyFree(helper, animal),
                                    "the body is in the wall");
                            double side = LandPathGameTests.relative(helper, animal).x - wallX - 1;
                            GrowthGameTests.assertNear(
                                    helper, side, 0.6, 0.01, "the way from the wall");
                        })
                .thenSucceed();
    }

    /**
     * The roof is 2.5 blocks up. The adult would walk under it by its box of 2.39 blocks, but its
     * drawn head is at 3.3. It takes passes of 0.066 blocks and stops at 2.442.
     */
    public static void
            aGallimimusUnderARoofBetweenItsBoxTopAndItsHeadStopsGrowingBeforeItsHeadTouches(
                    GameTestHelper helper) {
        growsTo(
                helper,
                EntityInit.GALLIMIMUS.get(),
                0.25,
                MIDDLE.above(2),
                GrowthGameTests.topSlab(),
                2.442);
    }

    /**
     * The roof is 10 blocks up, and the adult is 12.43 high, 5.96 of them in the box by which it
     * walks. From 6.795 blocks it takes passes of 0.2486 and stops at 9.778.
     */
    public static void
            aHalfGrownBrachiosaurusUnderARoofStopsGrowingAtTheSizeWhoseBodyBoxFitsUnderIt(
                    GameTestHelper helper) {
        growsTo(
                helper,
                EntityInit.BRACHIOSAURUS.get(),
                0.5,
                MIDDLE.above(10),
                Blocks.STONE.defaultBlockState(),
                9.778);
    }

    /** An animal gets the age of an adult under a roof, and holds a height that fits under it. */
    private static void growsTo(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double fraction,
            BlockPos roof,
            BlockState state,
            double heldHeight) {
        GrowthGameTests.placeRoof(helper, roof, state);
        Dinosaur animal = GrowthGameTests.spawn(helper, type, fraction);
        animal.setGrowthFraction(1);
        helper.startSequence()
                .thenExecuteAfter(
                        HELD_TICKS,
                        () -> {
                            GrowthGameTests.assertNear(
                                    helper,
                                    BodyMass.heightBlocks(animal),
                                    heldHeight,
                                    0.01,
                                    "the held height");
                            helper.assertTrue(
                                    GrowthGameTests.isBodyFree(helper, animal),
                                    "the body is in the roof");
                            clearRoof(helper, roof);
                        })
                .thenSucceed();
    }

    private static void clearRoof(GameTestHelper helper, BlockPos roof) {
        GrowthGameTests.placeRoof(helper, roof, Blocks.AIR.defaultBlockState());
    }

    // The distances between animals.

    /**
     * The distances of a Gallimimus count the 0.8 blocks by which it walks: the graze spacing, the
     * least gap between two trunks, the room beside it that makes a place tight, and the distance
     * at which a calf stops.
     *
     * <p>The passage is 5 blocks wide. One animal has 3.0 blocks of room to one side and one has
     * 2.5; the limit is 2.6. The two stand one behind the other, 8 blocks apart and half a block
     * out of line: 6.387 blocks from trunk to trunk.
     */
    public static void aGallimimusHerdHasTheDistancesOfItsMovementBox(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        for (int up = 0; up < 4; up++) {
            for (int x = 2; x <= 21; x++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 1), Blocks.STONE);
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 7), Blocks.STONE);
            }
        }
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur open = LandPathGameTests.walker(helper, type, MIDDLE, 1);
        faceEast(helper, open, new Vec3(6.5, FLOOR_Y, 3.25));
        Dinosaur tight = LandPathGameTests.walker(helper, type, MIDDLE, 1);
        faceEast(helper, tight, new Vec3(14.5, FLOOR_Y, 3.75));
        assertNear(helper, HerdSpacing.grazeSpacingOf(open), 3.8, "the graze spacing");
        assertNear(
                helper, HerdSpacing.spareGapOf(open, tight), 5.387, "the gap above the least one");

        // At 0.7 of its growth: with the widths of the two bodies it would stop at 4 blocks.
        Dinosaur parent = BabyGameTests.parentAt(helper, type, BabyGameTests.at(17.5, 16.5));
        Dinosaur calf = BabyGameTests.calfOf(helper, parent, 0.7, BabyGameTests.at(10.5, 16.5));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            for (Dinosaur animal : List.of(open, tight)) {
                                new JoinGroup<Dinosaur>()
                                        .tryStart(
                                                helper.getLevel(),
                                                animal,
                                                helper.getLevel().getGameTime());
                            }
                        })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertTrue(
                                    GroupManager.groupOf(open) != null
                                            && GroupManager.groupOf(open)
                                                    == GroupManager.groupOf(tight),
                                    "the two are no herd");
                            helper.assertFalse(
                                    isOnTightGround(open), "3.0 blocks of room is tight");
                            helper.assertTrue(isOnTightGround(tight), "2.5 blocks of room is open");
                            // The two have begun to turn to each other, as animals of a new herd.
                            faceEast(helper, open, new Vec3(6.5, FLOOR_Y, 3.25));
                            faceEast(helper, tight, new Vec3(14.5, FLOOR_Y, 3.75));
                            double spare = HerdSpacing.spareGapOf(open, tight);
                            // The trunks may still have the heading of that turn in this tick.
                            helper.assertTrue(
                                    Math.abs(spare - 5.887) < 0.05,
                                    "the gap above the least one in tight ground is " + spare);
                            // The first one goes to a place of the other kind, so it did look.
                            faceEast(helper, open, new Vec3(9.5, FLOOR_Y, 3.75));
                        })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> helper.assertTrue(isOnTightGround(open), "it did not look again"))
                .thenWaitUntil(() -> {
                    double away = calf.distanceTo(parent);
                    helper.assertTrue(away <= 4, "the calf is " + away + " blocks away");
                })
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            double away = calf.distanceTo(parent);
                            helper.assertTrue(
                                    away >= 2.5 && away <= 4,
                                    "the calf stopped " + away + " blocks from its parent");
                        })
                .thenSucceed();
    }

    private static boolean isOnTightGround(Dinosaur animal) {
        return ((HerdMoveControl) animal.getMoveControl()).tightGround();
    }

    /** Puts an animal at a place of the test, so that its sides lie across the passage. */
    private static void faceEast(GameTestHelper helper, Dinosaur animal, Vec3 at) {
        Vec3 place = helper.absoluteVec(at);
        animal.snapTo(place.x, place.y, place.z, AHEAD, 0F);
        animal.setYBodyRot(AHEAD);
        animal.setYHeadRot(AHEAD);
    }

    // Boats.

    /**
     * A boat takes what is narrower than its 1.375 blocks. It would judge the large animal by the
     * 0.96 blocks by which it walks, but its body is 1.44 wide.
     */
    public static void aBoatOnLandTakesNoGallimimusWithAWiderBody(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        BlockPos otherPlace = MIDDLE.offset(0, 0, 6);
        Dinosaur large =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, type),
                        MIDDLE,
                        GrowthGameTests.withSizeRoll(type, 1.2),
                        1);
        Dinosaur normal = GrowthGameTests.spawn(helper, type, otherPlace, 1);
        assertNear(helper, large.getBbWidth(), 0.96, "the width by which the large one walks");
        Entity first = helper.spawn(EntityTypes.OAK_BOAT, MIDDLE);
        Entity second = helper.spawn(EntityTypes.OAK_BOAT, otherPlace);
        helper.startSequence()
                .thenExecuteAfter(
                        BOARD_TICKS,
                        () -> {
                            helper.assertTrue(
                                    normal.getVehicle() == second,
                                    "the boat does not take the smaller one");
                            helper.assertFalse(large.isPassenger(), "the large one is in a boat");
                            first.discard();
                            second.discard();
                        })
                .thenSucceed();
    }

    /**
     * A boat is 1.375 blocks wide. The body of the large animal is 1.44 wide, so it goes through
     * the boat, though the box by which it moves is only 0.96 wide. The body of the other one is
     * 1.2 wide. Two pigs fill each boat, so it takes nobody aboard and does not move.
     */
    public static void aSwimmingGallimimusOfSizeOnePointTwoGoesThroughABoatAndOneOfSizeOneDoesNot(
            GameTestHelper helper) {
        WaterGameTests.Pond pond = WaterGameTests.Pond.pit(helper, 3, 20, 6, 17, 4);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur large =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, type),
                        MIDDLE,
                        GrowthGameTests.withSizeRoll(type, 1.2),
                        1);
        Dinosaur normal = GrowthGameTests.spawn(helper, type, 1);
        assertNear(helper, large.bodyBox().width(), 1.44, "the width of the large body");
        assertNear(helper, large.getBbWidth(), 0.96, "the width by which it moves");
        // Each floats with 0.64 of its height under water: of 3.96 and of 3.3 blocks.
        AbstractBoat first = swimsBeforeABoat(helper, pond, large, 2.534, 9);
        AbstractBoat second = swimsBeforeABoat(helper, pond, normal, 2.112, 14);
        Entity[] pigs = {
            WaterGameTests.seatPig(helper, first),
            WaterGameTests.seatPig(helper, first),
            WaterGameTests.seatPig(helper, second),
            WaterGameTests.seatPig(helper, second)
        };
        Vec3[] start = new Vec3[1];
        // The boat pushes the smaller one back each time that it comes near.
        double[] nearest = {Double.POSITIVE_INFINITY};
        helper.startSequence()
                .thenExecuteAfter(FLOAT_TICKS, () -> start[0] = first.position())
                .thenExecuteFor(
                        SWIM_TICKS,
                        () -> {
                            WaterGameTests.goAhead(large, 1);
                            WaterGameTests.goAhead(normal, 1);
                            helper.assertFalse(
                                    normal.getBoundingBox().intersects(second.getBoundingBox()),
                                    "the smaller one is in the boat");
                            double gap =
                                    second.getBoundingBox().minX - normal.getBoundingBox().maxX;
                            nearest[0] = Math.min(nearest[0], gap);
                        })
                .thenExecute(() -> {
                    double past = large.getX() - first.getX();
                    helper.assertTrue(past > 1.41, "the large one is " + past + " past the boat");
                    double drift = first.position().subtract(start[0]).horizontalDistance();
                    helper.assertTrue(drift < 0.01, "the boat moved " + drift);
                    helper.assertTrue(
                            nearest[0] > -1.0E-4 && nearest[0] < 0.2,
                            "the smaller one came to " + nearest[0] + " of its boat");
                    pond.end(pigs);
                    pond.end(large, normal, first, second);
                })
                .thenSucceed();
    }

    /** Puts a swimmer on its waterline and a boat on its way. */
    private static AbstractBoat swimsBeforeABoat(
            GameTestHelper helper,
            WaterGameTests.Pond pond,
            Dinosaur animal,
            double waterline,
            double z) {
        animal.setNoAi(false);
        animal.removeFreeWill();
        WaterGameTests.face(helper, animal, 5, pond.surface() - waterline, z);
        return WaterGameTests.boatAhead(helper, EntityTypes.OAK_BOAT, animal, pond.surface());
    }

    // Checks.

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        GrowthGameTests.assertNear(helper, actual, expected, TOLERANCE, what);
    }
}
