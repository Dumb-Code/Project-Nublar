package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.LyingEgg;
import net.dumbcode.projectnublar.api.dinosaur.LyingEggOpening;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Server GameTests for the temporary shell and the hatchling's first steps. */
public final class EggOpeningGameTests {
    private static final double WALK_BLOCKS = 3;
    private static final double WALK_SPEED = 1;
    private static final double PLAYER_DISTANCE = 2;
    private static final double NEIGHBOUR_BLOCKS = 0.3;

    /** The block into which the hatchling crawls when the top of its egg points to the north. */
    private static final BlockPos EXIT = GenomeGameTests.ANIMAL_POS.north();

    /** The heading of the lying eggs, which a spawn packet keeps exactly, and their roll. */
    private static final float WEST_YAW = Direction.getYRot(Direction.WEST);

    private static final float ROLL_DEGREES = 130;

    /** How far ahead of its lying egg a Velociraptor hatchling stands, in blocks. */
    private static final double LEAST_WAY = 0.55;

    private static final double MOST_WAY = 0.95;

    private static final int ROW_BLOCKS = 4;

    /** Ticks into the opening at which another player comes. */
    private static final int LATE_TICKS = 20;

    private static final int CRAWL_TICKS = EggOpening.OPEN_TICKS / 2;

    /** Two Incubators beside each other, clear of the pad on which the eggs stand. */
    private static final BlockPos BED = new BlockPos(5, 1, 5);

    private static final BlockPos SECOND_BED = BED.east(6);

    /** The unincubated, the male and the female egg of each of the six species. */
    private static final int TAB_EGGS = 18;

    /** The most ticks after the climb until the baby's first step. */
    private static final int MOST_STEP_TICKS = 20;

    /** A morning day time, outside the Velociraptor's sleep windows. */
    private static final long MORNING_DAY_TIME = 1000L;

    private EggOpeningGameTests() {
        throw new AssertionError("No EggOpeningGameTests instances");
    }

    /** The same shell stays through the last resting tick and disappears on the next tick. */
    public static void aHatchLeavesOneShellThatGoesAfterItsTime(GameTestHelper helper) {
        Dinosaur baby = EggTestSupport.hatchEgg(helper, egg());
        EggShellEntity shell = onlyShell(helper);
        helper.assertValueEqual(shell.position(), baby.position(), "shell base");
        int count = shell.pieceCount();
        helper.assertTrue(count > 0, "empty shell");
        for (int i = 0; i < count; i++) {
            ItemStack stack = shell.pieceStack(i);
            helper.assertFalse(stack.has(DataComponentInit.DINO_DATA.get()), "genome on a piece");
            helper.assertTrue(stack == shell.pieceStack(i), "recreated a piece stack");
        }
        helper.runAfterDelay(
                EggOpening.LIFE_TICKS - 1,
                () -> helper.assertValueEqual(onlyShell(helper), shell, "resting shell"));
        helper.runAfterDelay(EggOpening.LIFE_TICKS, () -> checkExpired(helper, shell));
    }

    private static void checkExpired(GameTestHelper helper, EggShellEntity shell) {
        helper.assertTrue(shell.isRemoved(), "shell outlived its deadline");
        assertNoShell(helper);
        helper.succeed();
    }

    /** Every egg of the Eggs tab has the mark, and one of them goes the whole way with no code. */
    public static void aCreativeEggHasNoStampOnTheBedTheGroundAndInItsShell(GameTestHelper helper) {
        List<ItemStack> eggs = IncubatorFixtures.tabEggs(helper);
        helper.assertValueEqual(eggs.size(), TAB_EGGS, "eggs of the tab");
        for (ItemStack egg : eggs) {
            helper.assertTrue(EggVisual.hasPlainShell(egg), "no mark on " + egg);
        }
        ItemStack raptorEgg =
                eggs.stream()
                        .filter(egg -> egg.is(ItemInit.UNINCUBATED_EGG.get()))
                        .filter(egg -> isRaptor(DinoData.fromStack(egg)))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("No raptor egg in the tab"));
        checkStamps(helper, raptorEgg, false);
    }

    private static boolean isRaptor(DinoData genome) {
        return genome.getBaseDino() == EntityInit.VELOCIRAPTOR.get();
    }

    /** An egg with no mark keeps the code of the Egg Printer until its shell is gone. */
    public static void aPrintedEggKeepsItsStampInAllThree(GameTestHelper helper) {
        checkStamps(helper, IncubatorMachine.unincubatedEgg(EntityInit.VELOCIRAPTOR.get()), true);
    }

    /**
     * Takes an egg over the bed and the ground to its hatch; all but the hatch as a client has it.
     */
    private static void checkStamps(GameTestHelper helper, ItemStack egg, boolean stamped) {
        var incubator = IncubatorFixtures.place(helper, BED);
        int place =
                IncubatorFixtures.putEgg(
                        helper, incubator, egg, IncubatorFixtures.MID_PX, IncubatorFixtures.MID_PY);
        var bed = IncubatorFixtures.client(helper, incubator);
        helper.assertValueEqual(!bed.hasPlainShell(place), stamped, "stamp on the bed");

        ItemStack ready = IncubatorFixtures.incubate(helper, SECOND_BED, egg);
        PlacedEggEntity placed = EggTestSupport.sureEgg(EggTestSupport.useEgg(helper, ready));
        PlacedEggEntity copy =
                EntityInit.PLACED_EGG.get().create(helper.getLevel(), EntitySpawnReason.LOAD);
        var values = placed.getEntityData().getNonDefaultValues();
        helper.assertTrue(copy != null && values != null, "no egg data to sync");
        copy.getEntityData().assignValues(values);
        helper.assertValueEqual(!copy.hasPlainShell(), stamped, "stamp of the placed egg");
        helper.assertValueEqual(
                EggTestSupport.showsStamp(copy.lookStack()), stamped, "stamp on the ground");

        EggTestSupport.hatch(helper, placed);
        EggShellEntity shell = onlyShell(helper);
        for (int piece = 0; piece < shell.pieceCount(); piece++) {
            helper.assertValueEqual(
                    EggTestSupport.showsStamp(shell.pieceStack(piece)),
                    stamped,
                    "stamp of shell piece " + piece);
        }
        helper.succeed();
    }

    /** An egg that lost its roll, a hit on it and a blocked hatch produce no opening. */
    public static void aFailedOrBlockedEggLeavesNoShell(GameTestHelper helper) {
        PlacedEggEntity failed = EggTestSupport.placeWithOutcome(helper, egg(), false);
        helper.assertValueEqual(failed.completeHatchNow(), HatchResult.IGNORED, "losing egg");
        helper.assertTrue(!failed.isBroken() && failed.isAlive(), "the losing egg opened");
        assertNoShell(helper);
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(
                failed.hurtServer(level, level.damageSources().playerAttack(player), 1),
                "could not pick up the losing egg");
        assertNoShell(helper);

        PlacedEggEntity blocked = EggTestSupport.placeWithOutcome(helper, egg(), true);
        helper.setBlock(EXIT, Blocks.STONE);
        helper.assertValueEqual(blocked.completeHatchNow(), HatchResult.NO_ROOM, "blocked hatch");
        assertNoShell(helper);
        helper.setBlock(EXIT, Blocks.AIR);
        helper.assertValueEqual(blocked.completeHatchNow(), HatchResult.HATCHED, "clear hatch");
        onlyShell(helper);
        helper.succeed();
    }

    /**
     * A pending walk and an animal that stands against the baby cannot move it during the climb.
     * After the climb the baby walks: the test asks for a step at each tick, because the baby's own
     * AI can ask for another walk in its first free tick.
     *
     * <p>The test sets the clock to {@link #MORNING_DAY_TIME}: in its sleep window a baby lies down
     * as soon as it is out of the egg, and an animal that lies down takes no step.
     */
    public static void theBabyStandsStillDuringTheOpeningAndWalksAfter(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(MORNING_DAY_TIME);
        Dinosaur baby = EggTestSupport.hatchEgg(helper, egg());
        Vec3 start = baby.position();
        requestStep(baby);
        Entity neighbour = EntityTypes.COW.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        neighbour.snapTo(start.add(NEIGHBOUR_BLOCKS, 0, 0));
        helper.getLevel().addFreshEntity(neighbour);
        helper.assertTrue(
                neighbour.getBoundingBox().intersects(baby.getBoundingBox()),
                "the neighbour does not touch the baby");
        for (int tick = 1; tick < EggOpening.OPEN_TICKS; tick++) {
            helper.runAfterDelay(tick, () -> checkStanding(helper, baby, start));
        }
        // Gone before the first step, so only the baby's own walk can move it then.
        helper.runAfterDelay(EggOpening.OPEN_TICKS - 1, neighbour::discard);
        for (int tick = 0; tick <= MOST_STEP_TICKS; tick++) {
            boolean isLast = tick == MOST_STEP_TICKS;
            helper.runAfterDelay(
                    EggOpening.OPEN_TICKS + tick, () -> checkWalking(helper, baby, start, isLast));
        }
    }

    /** The frame fraction moves the baby from tick 50 to 50.5 exactly once. */
    public static void theClimbPoseOfAPartialTickIsThePoseOfItsOneClockRead(GameTestHelper helper) {
        Dinosaur baby = EggTestSupport.hatchEgg(helper, egg());
        helper.runAfterDelay(50, () -> checkClimbPose(helper, baby));
    }

    private static void checkClimbPose(GameTestHelper helper, Dinosaur baby) {
        EggOpening.BabyPose pose =
                EggOpening.baby(
                        50.5F,
                        Dinosaur.serverEggModel(baby.getType()),
                        baby.modelBounds(),
                        baby.scaleFactor());
        float turn = EggShellEntity.modelTurn(baby.yBodyRot);
        Matrix4f expected =
                new Matrix4f()
                        .rotationY(turn)
                        .translate(0, pose.up(), -pose.forward())
                        .rotateX((float) Math.toRadians(pose.tiltDegrees()))
                        .scale(pose.scale())
                        .rotateY(-turn);
        Matrix4f actual = baby.eggClimbPose(0.5F);
        helper.assertTrue(actual != null && expected.equals(actual, 1.0E-6F), "pose at tick 50.5");
        helper.succeed();
    }

    private static void requestStep(Dinosaur baby) {
        baby.getMoveControl()
                .setWantedPosition(baby.getX() + WALK_BLOCKS, baby.getY(), baby.getZ(), WALK_SPEED);
    }

    private static void checkStanding(GameTestHelper helper, Dinosaur baby, Vec3 start) {
        helper.assertTrue(baby.eggClimbPose(0) != null, "climb ended early");
        GenomeGameTests.assertNear(helper, baby.distanceToSqr(start), 0, "movement during climb");
        requestStep(baby);
    }

    /** Passes when the baby has moved, else asks for the step again; fails at the last tick. */
    private static void checkWalking(
            GameTestHelper helper, Dinosaur baby, Vec3 start, boolean isLast) {
        helper.assertTrue(baby.eggClimbPose(0) == null, "climb did not end");
        if (baby.position().subtract(start).horizontalDistanceSqr() > 0) {
            helper.succeed();
            return;
        }
        helper.assertFalse(isLast, "the baby did not take its first step");
        requestStep(baby);
    }

    /** The shell cannot enter a chunk save or take part in a hit, pick or collision. */
    public static void aShellIsNotSavedAndCannotBeHit(GameTestHelper helper) {
        Dinosaur baby = EggTestSupport.hatchEgg(helper, egg());
        EggShellEntity shell = onlyShell(helper);
        var level = helper.getLevel();
        var output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, level.registryAccess());
        helper.assertFalse(shell.save(output), "shell was saved");
        helper.assertFalse(shell.getType().canSummon(), "shell can be summoned");
        helper.assertFalse(shell.isPushable() || shell.canBeCollidedWith(baby), "solid shell");
        shell.push(1, 0, 0);
        helper.assertValueEqual(shell.getDeltaMovement(), Vec3.ZERO, "shell impulse");
        helper.assertFalse(shell.isPickable() || shell.isAttackable(), "targetable shell");
        helper.assertTrue(shell.getPickResult() == null, "shell gave a pick result");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(
                shell.hurtServer(level, level.damageSources().playerAttack(player), 1),
                "shell accepted a player hit");
        helper.assertTrue(shell.isAlive(), "hit destroyed the shell");
        helper.succeed();
    }

    /** Saving mid-climb keeps the hatchling's identity, genome and normal physical size. */
    public static void aBabySavedDuringTheOpeningLoadsAsANormalBaby(GameTestHelper helper) {
        Dinosaur baby = EggTestSupport.hatchEgg(helper, egg());
        helper.runAfterDelay(EggOpening.OPEN_TICKS / 2, () -> checkReload(helper, baby));
    }

    private static void checkReload(GameTestHelper helper, Dinosaur baby) {
        helper.assertTrue(baby.eggClimbPose(0) != null, "saved outside the opening");
        var saved = DinosaurSaveGameTests.save(helper, baby);
        baby.discard();
        Dinosaur loaded =
                HerdGameTests.loadDinosaur(
                        helper, EntityInit.VELOCIRAPTOR.get(), saved, GenomeGameTests.ANIMAL_POS);
        helper.assertValueEqual(helper.getLevel().getEntity(baby.getUUID()), loaded, "loaded baby");
        helper.assertTrue(loaded.isBaby() && loaded.isDinoBaby(), "lost baby state");
        helper.assertTrue(loaded.eggClimbPose(0) == null, "loaded baby resumed the climb");
        helper.assertValueEqual(loaded.getDinoData(), baby.getDinoData(), "genome");
        var box = baby.bodyBox();
        GenomeGameTests.assertNear(helper, loaded.bodyBox().width(), box.width(), "width");
        GenomeGameTests.assertNear(helper, loaded.bodyBox().height(), box.height(), "height");
        GenomeGameTests.assertNear(helper, loaded.getMaxHealth(), baby.getMaxHealth(), "health");
        helper.succeed();
    }

    /**
     * An east-facing player who sneaks sees the opening and hatchling face west, even after a
     * reload.
     */
    public static void thePlacedEggTheShellAndTheBabyShareOneHeading(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var floor = GenomeGameTests.ANIMAL_POS.below();
        var block = helper.absolutePos(floor);
        Vec3 base = Vec3.atBottomCenterOf(block.above());
        player.snapTo(base.add(-PLAYER_DISTANCE, 0, 0), Direction.getYRot(Direction.EAST), 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, egg());
        player.setShiftKeyDown(true);
        helper.useBlock(floor, player, new BlockHitResult(base, Direction.UP, block, false));

        var eggs = helper.getEntities(EntityInit.PLACED_EGG.get());
        helper.assertValueEqual(eggs.size(), 1, "egg placed facing the player");
        PlacedEggEntity placed = eggs.getFirst();
        float west = Direction.getYRot(Direction.WEST);
        GenomeGameTests.assertNear(helper, placed.getYRot(), west, "placed egg yaw");
        PlacedEggEntity loaded = reloadForHatch(helper, placed);
        GenomeGameTests.assertNear(helper, loaded.getYRot(), west, "saved egg yaw");
        helper.assertValueEqual(loaded.completeHatchNow(), HatchResult.HATCHED, "egg hatch");

        EggShellEntity shell = onlyShell(helper);
        GenomeGameTests.assertNear(helper, shell.getYRot(), west, "shell yaw");
        Vector3f gap = shell.piecePose(0, 0).transformDirection(new Vector3f(0, 0, -1));
        GenomeGameTests.assertNear(helper, gap.x, -1, "first gap faces west");
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        var babies = helper.getEntities(type);
        helper.assertValueEqual(babies.size(), 1, "hatchlings");
        GenomeGameTests.assertNear(helper, babies.getFirst().getYRot(), west, "baby yaw");
        helper.succeed();
    }

    /** One egg of each kind opens. A player who comes later gets the rest of the same motion. */
    public static void aShellThatIsTrackedLateShowsTheSameOpening(GameTestHelper helper) {
        List<EggShellEntity> shells = new ArrayList<>();
        shells.add(shellOf(helper, standingEgg(helper, middle(helper))));
        for (LyingEgg.Opening way : LyingEgg.Opening.values()) {
            Vec3 place = middle(helper).add(0, 0, ROW_BLOCKS * shells.size());
            shells.add(shellOf(helper, lyingEgg(helper, place, way)));
        }
        helper.runAfterDelay(
                LATE_TICKS,
                () -> {
                    for (EggShellEntity shell : shells) {
                        checkLateView(helper, shell);
                    }
                    helper.succeed();
                });
    }

    private static void checkLateView(GameTestHelper helper, EggShellEntity shell) {
        EggShellEntity view =
                EntityInit.EGG_SHELL.get().create(helper.getLevel(), EntitySpawnReason.LOAD);
        var values = shell.getEntityData().getNonDefaultValues();
        helper.assertTrue(view != null && values != null, "no shell data to sync");
        view.recreateFromPacket(
                new ClientboundAddEntityPacket(
                        shell.getId(),
                        shell.getUUID(),
                        shell.getX(),
                        shell.getY(),
                        shell.getZ(),
                        shell.getXRot(),
                        shell.getYRot(),
                        shell.getType(),
                        0,
                        shell.getDeltaMovement(),
                        shell.getYHeadRot()));
        view.getEntityData().assignValues(values);

        LyingEggOpening opening = shell.lyingOpening();
        helper.assertTrue(
                Objects.equals(view.lyingOpening(), opening),
                "the late view opens as " + view.lyingOpening() + ", not as " + opening);
        helper.assertValueEqual(view.startGameTime(), shell.startGameTime(), "start");
        helper.assertValueEqual(view.getYRot(), shell.getYRot(), "heading");
        helper.assertValueEqual(view.position(), shell.position(), "place");
        for (int piece = 0; piece < shell.pieceCount(); piece++) {
            helper.assertTrue(
                    view.piecePose(piece, 0.5F).equals(shell.piecePose(piece, 0.5F), 0),
                    "another pose of piece " + piece + " in " + opening);
        }
    }

    /** The baby crawls out along the ground, to the side to which the top of the egg points. */
    public static void aLyingEggHatchesOneBabyThroughItsEnd(GameTestHelper helper) {
        checkLyingHatch(helper, LyingEgg.Opening.THROUGH_END);
    }

    /** The baby climbs over the rim, to the same side. */
    public static void aLyingEggHatchesOneBabyOverItsRim(GameTestHelper helper) {
        checkLyingHatch(helper, LyingEgg.Opening.OVER_RIM);
    }

    private static void checkLyingHatch(GameTestHelper helper, LyingEgg.Opening way) {
        PlacedEggEntity egg = lyingEgg(helper, middle(helper), way);
        Dinosaur baby = EggTestSupport.hatch(helper, egg);
        helper.assertValueEqual(
                helper.getEntities(EntityInit.VELOCIRAPTOR.get()).size(), 1, "hatchlings");
        EggShellEntity shell = onlyShell(helper);
        helper.assertValueEqual(shell.position(), egg.position(), "place of the shell");
        helper.assertTrue(
                new LyingEggOpening(way, ROLL_DEGREES).equals(shell.lyingOpening()),
                "the shell opens as " + shell.lyingOpening());

        Vec3 exit = baby.position();
        Vec3 ahead = exit.subtract(egg.position());
        GenomeGameTests.assertNear(helper, ahead.y, 0, "height of the baby above the floor");
        GenomeGameTests.assertNear(helper, ahead.z, 0, "way of the baby to the side");
        helper.assertTrue(-ahead.x > LEAST_WAY && -ahead.x < MOST_WAY, "way of the baby " + ahead);
        GenomeGameTests.assertNear(helper, baby.getYRot(), WEST_YAW, "heading of the baby");

        // It is drawn in the shell now, and at its own place when the egg is open.
        Vector3f start = baby.eggClimbPose(0).getTranslation(new Vector3f());
        helper.assertTrue(
                Math.abs(ahead.x + start.x) < 0.2 && start.y > 0, "start of the crawl " + start);
        helper.runAfterDelay(EggOpening.OPEN_TICKS - 1, () -> checkCrawlEnd(helper, baby, exit));
    }

    private static void checkCrawlEnd(GameTestHelper helper, Dinosaur baby, Vec3 exit) {
        double moved = baby.position().distanceTo(exit);
        GenomeGameTests.assertNear(helper, moved, 0, "way of the baby itself in the crawl");
        helper.assertTrue(baby.onGround(), "the baby is in the air");
        Vector3f left = baby.eggClimbPose(0.99F).getTranslation(new Vector3f());
        GenomeGameTests.assertNear(helper, left.length(), 0, "rest of the crawl");
        helper.assertTrue(baby.eggClimbPose(1) == null, "the crawl did not end");
        helper.succeed();
    }

    /** The way hangs on the id of the egg, which is in its save. */
    public static void theWayIsTheSameAfterAReload(GameTestHelper helper) {
        for (LyingEgg.Opening way : LyingEgg.Opening.values()) {
            PlacedEggEntity egg = lyingEgg(helper, middle(helper), way);
            PlacedEggEntity loaded = reloadForHatch(helper, egg);
            EggShellEntity shell = shellOf(helper, loaded);
            helper.assertTrue(
                    new LyingEggOpening(way, ROLL_DEGREES).equals(shell.lyingOpening()),
                    "after a reload the shell opens as " + shell.lyingOpening());
            shell.discard();
        }
        helper.succeed();
    }

    /** A block ahead of the egg leaves room for the egg and not for the baby's last step. */
    public static void aBabyWithNoRoomAtItsEndPlaceWaits(GameTestHelper helper) {
        BlockPos ahead = GenomeGameTests.ANIMAL_POS.west();
        for (LyingEgg.Opening way : LyingEgg.Opening.values()) {
            PlacedEggEntity egg = lyingEgg(helper, middle(helper), way);
            helper.setBlock(ahead, Blocks.STONE);
            helper.assertTrue(helper.getLevel().noCollision(egg), "the block cuts the egg");
            helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, way + " blocked");
            helper.assertTrue(egg.isAlive(), "the blocked egg is gone");
            assertNoShell(helper);

            helper.setBlock(ahead, Blocks.AIR);
            shellOf(helper, egg).discard();
        }
        helper.succeed();
    }

    /** An egg that nothing touched opens upright round its baby. */
    public static void aStandingEggOpensAsBefore(GameTestHelper helper) {
        PlacedEggEntity egg = standingEgg(helper, middle(helper));
        Dinosaur baby = EggTestSupport.hatch(helper, egg);
        helper.assertValueEqual(baby.position(), egg.position(), "place of the baby");
        EggShellEntity shell = onlyShell(helper);
        helper.assertTrue(shell.lyingOpening() == null, "the shell lies");
        Identifier model = Dinosaur.serverEggModel(baby.getType());
        float turn = EggShellEntity.modelTurn(WEST_YAW);
        for (int piece = 0; piece < shell.pieceCount(); piece++) {
            Matrix4f expected = EggOpening.piecePose(model, piece, 0.5F, 1).rotateLocalY(turn);
            helper.assertTrue(
                    expected.equals(shell.piecePose(piece, 0.5F), 1.0E-6F), "pose of " + piece);
        }
        helper.succeed();
    }

    /** The crawl is drawn only: the baby itself stands on the ground at its end all the time. */
    public static void aSaveInMidCrawlLoadsABabyOnTheGround(GameTestHelper helper) {
        PlacedEggEntity egg = lyingEgg(helper, middle(helper), LyingEgg.Opening.OVER_RIM);
        Dinosaur baby = EggTestSupport.hatch(helper, egg);
        helper.runAfterDelay(
                CRAWL_TICKS,
                () -> {
                    helper.assertTrue(baby.eggClimbPose(0) != null, "the baby is out already");
                    var saved = DinosaurSaveGameTests.save(helper, baby);
                    baby.discard();
                    Entity loaded =
                            EntityType.loadEntityRecursive(
                                    baby.getType(),
                                    saved,
                                    helper.getLevel(),
                                    EntitySpawnReason.LOAD,
                                    entity -> entity);
                    helper.assertTrue(
                            loaded instanceof Dinosaur && helper.getLevel().addFreshEntity(loaded),
                            "could not load the baby");
                    helper.assertTrue(
                            ((Dinosaur) loaded).eggClimbPose(0) == null, "it crawls again");
                    helper.assertValueEqual(loaded.position(), baby.position(), "place");
                    helper.assertTrue(loaded.onGround(), "the loaded baby is in the air");
                    helper.assertTrue(helper.getLevel().noCollision(loaded), "it is in a block");
                    helper.succeed();
                });
    }

    private static Vec3 middle(GameTestHelper helper) {
        return Vec3.atBottomCenterOf(helper.absolutePos(GenomeGameTests.ANIMAL_POS));
    }

    /** Places an egg of this way that rolled aside, with its top to the west. */
    private static PlacedEggEntity lyingEgg(
            GameTestHelper helper, Vec3 place, LyingEgg.Opening way) {
        ItemStack stack = egg();
        UUID id = EggTestSupport.idWithOpening(helper.getLevel(), stack, way);
        PlacedEggEntity egg =
                PlacedEggEntity.place(helper.getLevel(), place, stack, id, WEST_YAW, null)
                        .orElseThrow();
        return reload(helper, egg, tag -> tag.putFloat("roll", ROLL_DEGREES));
    }

    private static PlacedEggEntity standingEgg(GameTestHelper helper, Vec3 place) {
        ItemStack stack = egg();
        UUID id = EggTestSupport.idWithOutcome(helper.getLevel(), stack, true);
        return PlacedEggEntity.place(helper.getLevel(), place, stack, id, WEST_YAW, null, true)
                .orElseThrow();
    }

    /** Hatches the egg and returns its shell, which is at its place. */
    private static EggShellEntity shellOf(GameTestHelper helper, PlacedEggEntity egg) {
        EggTestSupport.hatch(helper, egg);
        for (EggShellEntity shell : helper.getEntities(EntityInit.EGG_SHELL.get())) {
            if (shell.position().equals(egg.position())) {
                return shell;
            }
        }
        throw new IllegalStateException("No shell at " + egg.position());
    }

    private static PlacedEggEntity reloadForHatch(GameTestHelper helper, PlacedEggEntity placed) {
        // sureEgg may replace the egg. The save must hold a winner, with the player's rotation.
        return reload(helper, EggTestSupport.sureEgg(placed), _ -> {});
    }

    private static PlacedEggEntity reload(
            GameTestHelper helper, PlacedEggEntity placed, Consumer<CompoundTag> change) {
        var level = helper.getLevel();
        var output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, level.registryAccess());
        placed.saveWithoutId(output);
        placed.discard();
        CompoundTag tag = output.buildResult();
        change.accept(tag);
        PlacedEggEntity loaded = EntityInit.PLACED_EGG.get().create(level, EntitySpawnReason.LOAD);
        helper.assertTrue(loaded != null, "could not create the saved egg");
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        helper.assertTrue(level.addFreshEntity(loaded), "could not reload the placed egg");
        return loaded;
    }

    private static ItemStack egg() {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()).saveTo(stack);
        return stack;
    }

    private static EggShellEntity onlyShell(GameTestHelper helper) {
        var shells = helper.getEntities(EntityInit.EGG_SHELL.get());
        helper.assertValueEqual(shells.size(), 1, "shells after hatch");
        return shells.getFirst();
    }

    private static void assertNoShell(GameTestHelper helper) {
        helper.assertTrue(helper.getEntities(EntityInit.EGG_SHELL.get()).isEmpty(), "stray shell");
    }
}
