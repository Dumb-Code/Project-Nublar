package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.block.FencePower;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl.StuckRung;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.dumbcode.projectnublar.gametest.JumpGameTests.Jumps;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the one jump rule with the jump gene (F2.2, D575): which electric fence an animal
 * clears, with power and without. Run a test with {@code /test run projectnublar:<name>}, where the
 * name is the method name in lower case.
 *
 * <p>The fence goes from one side of the arena to the other, so there is no way round it. Its top
 * is 2.77 blocks above the ground, and 1.77 above a bank of one block before it. The animals have
 * no behaviours and go only where the test sends them.
 */
public final class JumpRuleGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int MIDDLE = LandPathGameTests.MIDDLE_ROW;

    /** The column of the fence. */
    private static final int LINE_X = LandPathGameTests.BANK_X;

    /** The column of the goals, behind the fence. */
    private static final int BEHIND_X = LINE_X + 6;

    /** So far from the fence that its power goes on or off before the animal is there. */
    private static final int FAR_X = 2;

    /** How long such an animal walks before the test switches the power. */
    private static final int WALK_TICKS = 5;

    /** The rows of three animals side by side. No post stands in them. */
    private static final List<Integer> ROWS = List.of(MIDDLE - 7, MIDDLE, MIDDLE + 7);

    private static final BlockPos MIDDLE_POST = new BlockPos(LINE_X, FLOOR_Y, 15);
    private static final List<BlockPos> POSTS =
            List.of(
                    new BlockPos(LINE_X, FLOOR_Y, 1),
                    MIDDLE_POST,
                    new BlockPos(LINE_X, FLOOR_Y, 22));

    /** Under the fence, where the generator is no step to jump from. */
    private static final BlockPos GENERATOR = MIDDLE_POST.below();

    private static final int LOW_FENCE_ROWS = 3;

    /** The pen of a High Security fence, 8 blocks high. */
    private static final int PEN_FIRST = 8;

    private static final int PEN_LAST = 15;
    private static final int HIGH_FENCE_ROWS = 8;

    /** The jump edit at the end of its slider, in percent. */
    private static final double RAISED_PERCENT = 30;

    /** How high an adult jumps with that edit: 1.25 × (1 + 5 × 0.3) blocks. */
    private static final double RAISED_RISE = 3.125;

    private static final double HIGHEST_RISE = 4;
    private static final double TOLERANCE = 0.02;

    /** The stuck steps get so long after the one jump to take the other animal over the fence. */
    private static final int STUCK_TICKS = 300;

    private JumpRuleGameTests() {
        throw new AssertionError("No JumpRuleGameTests instances");
    }

    // With no raised gene.

    /** From the bank, with each need full. The power is off, goes on, stays on, and goes off. */
    public static void aCalmOneJumpsAFenceInItsRise(GameTestHelper helper) {
        placeLowFence(helper);
        setBank(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : ordinaryJumpers()) {
            crosses(helper, sequence, type, false, false);
            crosses(helper, sequence, type, false, true);
            crosses(helper, sequence, type, true, true);
            crosses(helper, sequence, type, true, false);
        }
        sequence.thenSucceed();
    }

    /**
     * One animal walks over the fence, with one jump and with no shock.
     *
     * @param isOnAtStart whether the fence has power when the animal plans its way
     * @param isOnAtJump whether it has power when the animal jumps
     */
    private static void crosses(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            boolean isOnAtStart,
            boolean isOnAtJump) {
        Jumper[] jumper = new Jumper[1];
        sequence.thenExecute(
                        () -> {
                            setPower(helper, isOnAtStart);
                            BlockPos start = new BlockPos(FAR_X, FLOOR_Y + 1, MIDDLE);
                            jumper[0] = new Jumper(helper, type, start, 1, cleanGenome(type, 0));
                            JumpGameTests.failWhenHurt(helper, jumper[0].animal);
                        })
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(() -> assertPower(helper, isOnAtStart))
                .thenExecute(() -> jumper[0].assertWay())
                .thenIdle(WALK_TICKS)
                .thenExecute(() -> setPower(helper, isOnAtJump))
                .thenWaitUntil(() -> jumper[0].jumps.assertJumping())
                .thenExecute(() -> assertPower(helper, isOnAtJump))
                .thenWaitUntil(() -> jumper[0].assertArrived())
                .thenExecute(() -> {
                    jumper[0].jumps.assertCount(1);
                    jumper[0].animal.discard();
                });
    }

    /** From the ground, first with no power and then with it. */
    public static void aThreeBlockFenceHoldsIt(GameTestHelper helper) {
        placeLowFence(helper);
        List<Jumper> animals = placeInRows(helper, ordinaryJumpers(), 0);
        GameTestSequence sequence = helper.startSequence().thenIdle(LandPathGameTests.STAND_TICKS);
        for (boolean isPowered : new boolean[] {false, true}) {
            sequence.thenExecute(() -> setPower(helper, isPowered))
                    .thenWaitUntil(() -> assertPower(helper, isPowered))
                    .thenExecute(() -> animals.forEach(Jumper::assertNoWay))
                    .thenExecuteFor(
                            LandPathGameTests.NO_WAY_TICKS,
                            () -> animals.forEach(Jumper::assertHeld));
        }
        sequence.thenExecute(() -> animals.forEach(Jumper::assertIsAtFence)).thenSucceed();
    }

    // With a raised gene.

    public static void withThePlusThirtyGeneItClearsThePoweredThreeBlockFence(
            GameTestHelper helper) {
        placeLowFence(helper);
        setPower(helper, true);
        List<Jumper> animals = placeInRows(helper, geneJumpers(), RAISED_PERCENT);
        animals.forEach(jumper -> JumpGameTests.failWhenHurt(helper, jumper.animal));
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(() -> assertPower(helper, true))
                .thenExecute(() -> animals.forEach(Jumper::assertWay))
                .thenWaitUntil(() -> animals.forEach(Jumper::assertArrived))
                .thenExecute(() -> {
                    assertPower(helper, true);
                    animals.forEach(jumper -> jumper.jumps.assertCount(1));
                })
                .thenSucceed();
    }

    /**
     * The hatch rolls each gene up or down by at most 8 %. A Dilophosaurus with no raised gene and
     * the highest roll does not jump. One with the raised gene and the lowest roll clears the
     * fence.
     */
    public static void theRollOfTheHatchChangesNoJump(GameTestHelper helper) {
        placeLowFence(helper);
        EntityType<? extends Dinosaur> type = EntityInit.DILOPHOSAURUS.get();
        Jumper plain =
                new Jumper(helper, type, startIn(ROWS.getFirst()), 1, rolledGenome(type, 0, 1.08));
        DinoData lowRoll = rolledGenome(type, RAISED_PERCENT, 0.92);
        Jumper raised = new Jumper(helper, type, startIn(ROWS.getLast()), 1, lowRoll);
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecute(() -> {
                    assertJumpRoll(helper, plain, 1.08);
                    assertJumpRoll(helper, raised, 1.3 * 0.92);
                    plain.assertRise(0);
                    raised.assertRise(RAISED_RISE);
                    plain.assertNoWay();
                    raised.assertWay();
                })
                .thenWaitUntil(raised::assertArrived)
                .thenExecute(() -> {
                    raised.jumps.assertCount(1);
                    plain.assertHeld();
                })
                .thenSucceed();
    }

    /** The control: the animal has the roll of its genome. */
    private static void assertJumpRoll(GameTestHelper helper, Jumper jumper, double factor) {
        double has = jumper.animal.geneFactors().factor(GeneInit.JUMP.get());
        helper.assertTrue(Math.abs(has - factor) < TOLERANCE, "its jump factor is " + has);
    }

    /**
     * At 0.7 of the adult size the gene gives 2.19 blocks. That clears the fence from the bank and
     * not from the ground. With no raised gene the animal clears it from neither: 1.4 blocks, and
     * none for the Dilophosaurus.
     */
    public static void aYoungWithTheGeneJumpsItsShare(GameTestHelper helper) {
        placeLowFence(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : geneJumpers()) {
            youngLooks(helper, sequence, type, FLOOR_Y, RAISED_PERCENT);
        }
        sequence.thenExecute(() -> setBank(helper));
        for (EntityType<? extends Dinosaur> type : geneJumpers()) {
            youngLooks(helper, sequence, type, FLOOR_Y + 1, 0);
            youngJumps(helper, sequence, type);
        }
        sequence.thenSucceed();
    }

    /** A young animal finds no way over the fence. */
    private static void youngLooks(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            int feetY,
            double jumpPercent) {
        Jumper[] young = new Jumper[1];
        sequence.thenExecute(() -> young[0] = young(helper, type, feetY, jumpPercent))
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecute(() -> {
                    young[0].assertNoWay();
                    young[0].animal.discard();
                });
    }

    /** A young animal with the raised gene jumps over the fence from the bank. */
    private static void youngJumps(
            GameTestHelper helper, GameTestSequence sequence, EntityType<? extends Dinosaur> type) {
        Jumper[] young = new Jumper[1];
        sequence.thenExecute(() -> young[0] = young(helper, type, FLOOR_Y + 1, RAISED_PERCENT))
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecute(() -> {
                    young[0].assertRise(0.7 * RAISED_RISE);
                    young[0].assertWay();
                })
                .thenWaitUntil(() -> young[0].assertArrived())
                .thenExecute(() -> {
                    young[0].jumps.assertCount(1);
                    young[0].animal.discard();
                });
    }

    private static Jumper young(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            int feetY,
            double jumpPercent) {
        BlockPos start = LandPathGameTests.START.atY(feetY);
        DinoData genome = cleanGenome(type, jumpPercent);
        return new Jumper(helper, type, start, JumpGameTests.SEVEN_TENTHS, genome);
    }

    /**
     * A frog donor at the most share and the full edit give 4 blocks, the most that an animal
     * jumps. The fence has no power, so an animal could also stand on it.
     */
    public static void theHighestGeneDoesNotClearEightBlocks(GameTestHelper helper) {
        List<BlockPos> posts =
                List.of(
                        new BlockPos(PEN_FIRST, FLOOR_Y, PEN_FIRST),
                        new BlockPos(PEN_LAST, FLOOR_Y, PEN_FIRST),
                        new BlockPos(PEN_LAST, FLOOR_Y, PEN_LAST),
                        new BlockPos(PEN_FIRST, FLOOR_Y, PEN_LAST),
                        new BlockPos(PEN_FIRST, FLOOR_Y, PEN_FIRST));
        Block post = BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get();
        JumpGameTests.placeFence(helper, post, posts);
        BlockPos start = new BlockPos(PEN_FIRST + 3, FLOOR_Y, MIDDLE);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : geneJumpers()) {
            Jumper[] jumper = new Jumper[1];
            sequence.thenExecute(
                            () -> {
                                DinoData genome = cleanGenome(type, RAISED_PERCENT);
                                GenomeGameTests.addDonor(genome, EntityTypes.FROG);
                                jumper[0] = new Jumper(helper, type, start, 1, genome);
                            })
                    .thenIdle(LandPathGameTests.STAND_TICKS)
                    .thenExecute(() -> {
                        assertWires(helper, PEN_LAST, MIDDLE, HIGH_FENCE_ROWS);
                        jumper[0].assertRise(HIGHEST_RISE);
                        jumper[0].assertNoWay();
                    })
                    .thenExecuteFor(LandPathGameTests.NO_WAY_TICKS, () -> jumper[0].assertInPen())
                    .thenExecute(() -> jumper[0].animal.discard());
        }
        // The fence is higher than the arena, and nothing clears the blocks above that.
        sequence.thenExecute(() -> posts.forEach(pos -> helper.setBlock(pos, Blocks.AIR)))
                .thenSucceed();
    }

    /**
     * Two Velociraptors walk over the bank to stand on the fence. The first one jumps onto it. The
     * power goes on while the second one walks, and that one stays on the bank.
     */
    public static void powerThatGoesOnDuringTheWalkStopsAJumpOntoTheFence(GameTestHelper helper) {
        placeLowFence(helper);
        setBank(helper);
        BlockPos onFence = new BlockPos(LINE_X, FLOOR_Y + LOW_FENCE_ROWS, MIDDLE);
        BlockPos start = new BlockPos(FAR_X, FLOOR_Y + 1, MIDDLE);
        Jumper[] jumper = new Jumper[1];
        Runnable setsOff =
                () -> {
                    assertPower(helper, false);
                    JumpGameTests.assertWay(helper, jumper[0].animal, onFence);
                };
        helper.startSequence()
                .thenExecute(() -> jumper[0] = velociraptor(helper, start))
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, setsOff)
                .thenWaitUntil(() -> {
                    Vec3 place = JumpGameTests.place(helper, jumper[0].animal);
                    helper.assertTrue(
                            jumper[0].animal.onGround() && place.y > FLOOR_Y + LOW_FENCE_ROWS - 0.5,
                            "it is not on the fence, but at " + place);
                })
                .thenExecute(() -> {
                    jumper[0].jumps.assertCount(1);
                    jumper[0].animal.discard();
                    jumper[0] = velociraptor(helper, start);
                })
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, setsOff)
                .thenExecuteAfter(WALK_TICKS, () -> setPower(helper, true))
                .thenExecuteFor(LandPathGameTests.NO_WAY_TICKS, () -> jumper[0].assertHeld())
                .thenExecute(() -> {
                    assertPower(helper, true);
                    jumper[0].assertIsAtFence();
                    JumpGameTests.assertNoWay(helper, jumper[0].animal, onFence);
                })
                .thenSucceed();
    }

    /** A wall 4 blocks high comes right behind the fence, after the animals planned their jump. */
    public static void aBlockedLandingGivesNoJump(GameTestHelper helper) {
        givesNoJump(helper, LINE_X + 1, LINE_X + 4, 0, 3);
    }

    /**
     * A roof comes over the ground before the fence, 3 blocks up: the animals have room to stand
     * under it, and none to rise over the fence.
     */
    public static void aLowRoofGivesNoJump(GameTestHelper helper) {
        givesNoJump(helper, 1, LINE_X - 1, 3, 3);
    }

    /**
     * Three animals with the raised gene set off to jump the fence, and stone comes into their way.
     *
     * @param firstX the first column of the stone
     * @param lastX its last column
     * @param firstUp its lowest layer, in blocks above the ground
     * @param lastUp its highest layer
     */
    private static void givesNoJump(
            GameTestHelper helper, int firstX, int lastX, int firstUp, int lastUp) {
        placeLowFence(helper);
        setPower(helper, true);
        List<Jumper> animals = placeInRows(helper, geneJumpers(), RAISED_PERCENT);
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(() -> assertPower(helper, true))
                .thenExecute(() -> {
                    animals.forEach(Jumper::assertWay);
                    for (int up = firstUp; up <= lastUp; up++) {
                        JumpGameTests.fill(
                                helper,
                                firstX,
                                lastX,
                                FLOOR_Y + up,
                                Blocks.STONE.defaultBlockState());
                    }
                })
                .thenExecuteFor(
                        LandPathGameTests.NO_WAY_TICKS, () -> animals.forEach(Jumper::assertHeld))
                .thenExecute(() -> {
                    animals.forEach(Jumper::assertNoWay);
                    animals.forEach(Jumper::assertIsAtFence);
                })
                .thenSucceed();
    }

    // Hunger, and the stuck steps.

    /** Two Velociraptors, one with the raised gene, first with full needs and then with none. */
    public static void hungerChangesNoJumpLimit(GameTestHelper helper) {
        placeLowFence(helper);
        Jumper plain = velociraptor(helper, ROWS.getFirst(), 0);
        Jumper raised = velociraptor(helper, ROWS.getLast(), RAISED_PERCENT);
        Runnable look =
                () -> {
                    plain.assertRise(JumpRules.ORDINARY_RISE_BLOCKS);
                    raised.assertRise(RAISED_RISE);
                    plain.assertNoWay();
                    raised.assertWay();
                };
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, look)
                .thenExecuteAfter(
                        1,
                        () -> {
                            emptyNeeds(plain.animal);
                            emptyNeeds(raised.animal);
                            look.run();
                        })
                .thenSucceed();
    }

    /**
     * Two Velociraptors want to go over the fence, but nothing plans their way, so they are stuck.
     * The first stuck step gives the one with the raised gene a path, and it makes the jump that
     * the search found. The other one has no way, and no step takes it over the fence.
     */
    public static void theSearchTheTakeOffAndTheStuckStepsAgree(GameTestHelper helper) {
        placeLowFence(helper);
        setPower(helper, true);
        Jumper plain = velociraptor(helper, ROWS.getFirst(), 0);
        Jumper raised = velociraptor(helper, ROWS.getLast(), RAISED_PERCENT);
        DinoMoveControl control = (DinoMoveControl) raised.animal.getMoveControl();
        Set<StuckRung> rungs = EnumSet.noneOf(StuckRung.class);
        helper.onEachTick(() -> rungs.add(control.stuckRung()));
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(() -> assertPower(helper, true))
                .thenExecute(() -> {
                    plain.assertNoWay();
                    raised.assertWay();
                    plain.wantsToGo();
                    raised.wantsToGo();
                })
                .thenWaitUntil(raised::assertArrived)
                .thenExecute(() -> {
                    raised.jumps.assertCount(1);
                    helper.assertValueEqual(
                            rungs,
                            EnumSet.of(StuckRung.NONE, StuckRung.NEW_PATH),
                            "the stuck steps of the one that jumped");
                })
                .thenExecuteFor(STUCK_TICKS, plain::assertHeld)
                .thenSucceed();
    }

    // The fence.

    /** Sets a Low Security fence with no power from one side wall of the arena to the other. */
    static void placeLowFence(GameTestHelper helper) {
        JumpGameTests.placeFence(helper, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(), POSTS);
    }

    /** Raises the ground before the fence by one block. */
    private static void setBank(GameTestHelper helper) {
        JumpGameTests.fill(helper, 1, LINE_X - 1, FLOOR_Y, Blocks.STONE.defaultBlockState());
    }

    /** Power goes on in a few ticks, and off in the next one. */
    private static void setPower(GameTestHelper helper, boolean isOn) {
        helper.setBlock(GENERATOR, isOn ? BlockInit.CREATIVE_GENERATOR.get() : Blocks.GRASS_BLOCK);
        if (!isOn) {
            for (BlockPos post : POSTS) {
                helper.getBlockEntity(post, BlockEntityElectricFencePole.class)
                        .getEnergyStorage()
                        .setEnergy(0);
            }
        }
    }

    /** The fence is whole where the animals jump, and each wire there has power or has none. */
    private static void assertPower(GameTestHelper helper, boolean isOn) {
        for (int row : ROWS) {
            assertWires(helper, LINE_X, row, LOW_FENCE_ROWS);
            for (int up = 0; up < LOW_FENCE_ROWS; up++) {
                BlockPos wire = helper.absolutePos(new BlockPos(LINE_X, FLOOR_Y + up, row));
                helper.assertValueEqual(
                        FencePower.isPowered(helper.getLevel(), wire), isOn, "power at " + wire);
            }
        }
    }

    private static void assertWires(GameTestHelper helper, int x, int z, int rows) {
        for (int up = 0; up < rows; up++) {
            helper.assertBlockPresent(
                    BlockInit.ELECTRIC_FENCE.get(), new BlockPos(x, FLOOR_Y + up, z));
        }
    }

    // The animals.

    private static List<EntityType<? extends Dinosaur>> ordinaryJumpers() {
        return List.of(EntityInit.VELOCIRAPTOR.get(), EntityInit.GALLIMIMUS.get());
    }

    /** The species that jump higher with a raised jump gene. */
    private static List<EntityType<? extends Dinosaur>> geneJumpers() {
        return List.of(
                EntityInit.VELOCIRAPTOR.get(),
                EntityInit.GALLIMIMUS.get(),
                EntityInit.DILOPHOSAURUS.get());
    }

    /** Leaves nothing in each of the four need bars. */
    static void emptyNeeds(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, 0);
        DinoNeedsUtils.setCurrentThirst(animal, 0);
        DinoNeedsUtils.setCurrentSocial(animal, 0);
        DinoNeedsUtils.setCurrentStamina(animal, 0);
    }

    private static DinoData cleanGenome(EntityType<? extends Dinosaur> type, double jumpPercent) {
        DinoData genome = DefaultBase.cleanGenome(type);
        genome.setGeneValue(GeneInit.JUMP.get(), jumpPercent);
        return genome;
    }

    /**
     * A genome as a hatch leaves it, with one rolled factor that the test chooses.
     *
     * @param roll the factor of the jump gene, 0.92 to 1.08
     */
    private static DinoData rolledGenome(
            EntityType<? extends Dinosaur> type, double jumpPercent, double roll) {
        CloneVariation none = CloneVariation.EMPTY;
        return cleanGenome(type, jumpPercent)
                .withVariation(
                        new CloneVariation(
                                Map.of(GeneInit.JUMP.get(), roll),
                                none.sizeFactor(),
                                none.gender(),
                                none.riskBehaviour(),
                                none.randomGenePercents(),
                                none.layerColours()));
    }

    /** An adult with no raised gene at a place. */
    private static Jumper velociraptor(GameTestHelper helper, BlockPos start) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        return new Jumper(helper, type, start, 1, cleanGenome(type, 0));
    }

    private static Jumper velociraptor(GameTestHelper helper, int row, double jumpPercent) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        return new Jumper(helper, type, startIn(row), 1, cleanGenome(type, jumpPercent));
    }

    /** Puts one adult of each species on the ground, side by side. */
    private static List<Jumper> placeInRows(
            GameTestHelper helper, List<EntityType<? extends Dinosaur>> types, double jumpPercent) {
        List<Jumper> animals = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : types) {
            BlockPos start = startIn(ROWS.get(animals.size()));
            animals.add(new Jumper(helper, type, start, 1, cleanGenome(type, jumpPercent)));
        }
        return animals;
    }

    private static BlockPos startIn(int row) {
        return LandPathGameTests.START.south(row - MIDDLE);
    }

    /** An animal before the fence, and its goal in the same row behind it. */
    private static final class Jumper {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final Jumps jumps;
        private final BlockPos goal;

        Jumper(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                BlockPos start,
                double growth,
                DinoData genome) {
            this.helper = helper;
            this.goal = new BlockPos(BEHIND_X, FLOOR_Y, start.getZ());
            Dinosaur created = GrowthGameTests.create(helper, type);
            this.animal = GrowthGameTests.place(helper, created, start, genome, growth);
            this.animal.setNoAi(false);
            this.animal.removeFreeWill();
            this.jumps = new Jumps(helper, this.animal);
        }

        /** Its search finds a way, and it sets off. */
        void assertWay() {
            JumpGameTests.assertWay(this.helper, this.animal, this.goal);
        }

        /** Its search finds no way, and it walks as far as it can. */
        void assertNoWay() {
            JumpGameTests.assertNoWay(this.helper, this.animal, this.goal);
        }

        /** Ends its walk, but not its wish. It has no behaviour that plans a way. */
        void wantsToGo() {
            this.animal.getNavigation().stop();
            WalkTarget target = new WalkTarget(this.helper.absolutePos(this.goal), 1, 0);
            BrainUtil.setMemory(this.animal, MemoryModuleType.WALK_TARGET, target);
        }

        void assertRise(double blocks) {
            double rise = JumpRules.riseBlocks(this.animal);
            this.helper.assertTrue(
                    Math.abs(rise - blocks) < TOLERANCE,
                    this.animal + " jumps " + rise + " blocks, expected " + blocks);
        }

        void assertArrived() {
            JumpGameTests.assertAt(this.helper, this.animal, this.goal);
        }

        /** It lives, has made no jump, and is still before the fence. */
        void assertHeld() {
            this.assertNoJump();
            double x = JumpGameTests.place(this.helper, this.animal).x;
            this.helper.assertTrue(x < LINE_X + 0.5, this.animal + " is at x " + x);
        }

        void assertIsAtFence() {
            double x = JumpGameTests.place(this.helper, this.animal).x;
            this.helper.assertTrue(x > LINE_X - 3, this.animal + " came only to x " + x);
        }

        void assertInPen() {
            this.assertNoJump();
            Vec3 place = JumpGameTests.place(this.helper, this.animal);
            this.helper.assertTrue(
                    place.x > PEN_FIRST + 0.5
                            && place.x < PEN_LAST + 0.5
                            && place.z > PEN_FIRST + 0.5
                            && place.z < PEN_LAST + 0.5,
                    this.animal + " is at " + place);
        }

        private void assertNoJump() {
            this.helper.assertTrue(this.animal.isAlive(), this.animal + " died");
            this.jumps.assertCount(0);
        }
    }
}
