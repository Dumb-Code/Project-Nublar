package net.dumbcode.projectnublar.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual.EggLook;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.HatchTrace;
import net.dumbcode.projectnublar.api.dinosaur.HatchTraceSink;
import net.dumbcode.projectnublar.api.dinosaur.LyingEgg;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.Outcome;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.ParticleInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Server GameTests for an incubated egg from the player's hand to the hatch ledger. */
public final class PlacedEggGameTests {
    private static final BlockPos PAD = GenomeGameTests.ANIMAL_POS;

    /** Where the hatchling of an egg on {@link #PAD} crawls to: its top points to the north. */
    private static final BlockPos EXIT = PAD.north();

    private static final long HATCH_TICKS = 1_200L;
    private static final int RETRY_TICKS = 100;

    /** An age in the last third of the wait, where a winner has the most cracks. */
    private static final int LAST_STAGE_TICKS = 850;

    private static final int REPLACED_EGGS = 50;

    /** Ticks in which an egg comes to rest after its placing or one push. */
    private static final int SETTLE_TICKS = 10;

    private static final double RAPTOR_EGG_LENGTH = 10.1 / 16;
    private static final double RAPTOR_EGG_THICKNESS = 5.0 / 16;
    private static final double REX_EGG_LENGTH = 12.6 / 16;

    private PlacedEggGameTests() {
        throw new AssertionError("No PlacedEggGameTests instances");
    }

    /**
     * A high shell that stands needs a second block of air. A copy gets its box from the species
     * update.
     */
    public static void theHitBoxIsSetBeforeTheCheckOfThePlaceAndAfterASync(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        var loaded = SpeciesRegistry.records();
        var rex = EntityInit.TYRANNOSAURUS_REX.get();
        try {
            SpeciesRegistry.replace(
                    SpeciesRecordSwap.withRecord(loaded, rex, largeEgg(loaded.get(rex))));
            ItemStack stack = eggOf(DefaultBase.cleanGenome(rex));
            PlacedEggEntity placed = EggTestSupport.standEgg(helper, stack);
            helper.assertValueEqual(stack.getCount(), 0, "egg left after placement");
            GenomeGameTests.assertNear(helper, placed.getBbHeight(), 1.575, "placed height");

            PlacedEggEntity copy =
                    EntityInit.PLACED_EGG
                            .get()
                            .create(helper.getLevel(), EntitySpawnReason.SPAWN_ITEM_USE);
            helper.assertTrue(copy != null, "could not create a copy");
            GenomeGameTests.assertNear(helper, copy.getBbHeight(), 0.8, "initial height");
            var values = placed.getEntityData().getNonDefaultValues();
            helper.assertTrue(values != null, "no egg data to sync");
            copy.getEntityData().assignValues(values);
            GenomeGameTests.assertNear(
                    helper, copy.getBoundingBox().getYsize(), 1.575, "synced height");

            ItemStack retry = placed.getEgg();
            placed.discard();
            helper.setBlock(PAD.above(), Blocks.STONE_BRICKS);
            // The larger round egg still fits under this ceiling.
            ItemStack round = eggOf(DefaultBase.cleanGenome(EntityInit.BRACHIOSAURUS.get()));
            PlacedEggEntity shortEgg = EggTestSupport.standEgg(helper, round);
            helper.assertValueEqual(round.getCount(), 0, "round egg left in hand");
            GenomeGameTests.assertNear(helper, shortEgg.eggScale(), 1.5, "round shell scale");
            GenomeGameTests.assertNear(helper, shortEgg.getBbHeight(), 0.8, "round egg height");
            GenomeGameTests.assertNear(helper, shortEgg.getBbWidth(), 0.5, "round egg width");
            shortEgg.discard();

            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.MAIN_HAND, retry);
            BlockPos floor = helper.absolutePos(PAD.below());
            retry.useOn(
                    new UseOnContext(
                            player,
                            InteractionHand.MAIN_HAND,
                            new BlockHitResult(position(helper), Direction.UP, floor, false)));
            helper.assertValueEqual(retry.getCount(), 1, "blocked placement used the egg");
            helper.assertTrue(eggs(helper).isEmpty(), "placed an egg through the ceiling");
        } finally {
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    private static SpeciesData largeEgg(SpeciesData data) {
        SpeciesData.Look look = data.look();
        var large =
                new SpeciesData.Look(
                        look.eggModel(),
                        look.eggTint(),
                        look.variants(),
                        look.palettes(),
                        look.colourRange(),
                        look.colourFamilies(),
                        look.colourLinks(),
                        look.namedVariants(),
                        2F);
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
                data.group(),
                data.breeding(),
                data.growth(),
                data.behaviour(),
                data.diet(),
                data.fossil(),
                data.movement(),
                large,
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }

    /** Only an upward main-hand use places one independent, single-count egg. */
    public static void usingAnEggOnATopFacePlacesOneEggAndTakesOneItem(GameTestHelper helper) {
        ItemStack stack = editedEgg();
        stack.setCount(2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos floor = helper.absolutePos(PAD.below());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(
                new UseOnContext(
                        player,
                        InteractionHand.MAIN_HAND,
                        new BlockHitResult(position(helper), Direction.NORTH, floor, false)));
        player.setItemInHand(InteractionHand.OFF_HAND, stack);
        stack.useOn(
                new UseOnContext(
                        player,
                        InteractionHand.OFF_HAND,
                        new BlockHitResult(position(helper), Direction.UP, floor, false)));
        helper.assertValueEqual(stack.getCount(), 2, "count after side and off-hand uses");
        helper.assertTrue(eggs(helper).isEmpty(), "side or off-hand use placed an egg");

        PlacedEggEntity placed = EggTestSupport.useEgg(helper, stack);
        helper.assertValueEqual(stack.getCount(), 1, "eggs left in hand");
        helper.assertValueEqual(eggs(helper).size(), 1, "placed eggs");
        helper.assertValueEqual(placed.position(), position(helper), "egg position");
        helper.assertTrue(placed.isPickable(), "cannot target the egg");
        ItemStack copy = placed.getEgg();
        helper.assertTrue(ItemStack.matches(copy, stack), "egg lost its stack");
        var component = DataComponentInit.DINO_DATA.get();
        helper.assertTrue(copy.get(component) != stack.get(component), "shared the held genome");
        copy.get(component).setBasePercentage(1);
        stack.get(component).setBasePercentage(2);
        helper.assertTrue(
                ItemStack.matches(placed.getPickResult(), editedEgg()),
                "a caller could change the placed genome");
        helper.succeed();
    }

    /** A bare item cannot be placed or consumed. */
    public static void anEggWithNoGenomeIsNotPlacedAndStaysInTheHand(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(
                PAD.below(),
                player,
                new BlockHitResult(
                        position(helper), Direction.UP, helper.absolutePos(PAD.below()), false));
        helper.assertTrue(eggs(helper).isEmpty(), "placed a bare egg");
        helper.assertTrue(
                player.getMainHandItem() == stack && stack.getCount() == 1, "consumed a bare egg");
        helper.succeed();
    }

    /** The fence post extends into the space where a top-face use would put the egg. */
    public static void anEggOnAFenceIsNotPlacedAndStaysInTheHand(GameTestHelper helper) {
        helper.setBlock(PAD, Blocks.OAK_FENCE);
        BlockPos fence = helper.absolutePos(PAD);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = editedEgg();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult top =
                new BlockHitResult(
                        Vec3.atBottomCenterOf(fence.above()), Direction.UP, fence, false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
        helper.assertTrue(eggs(helper).isEmpty(), "placed an egg inside the fence");
        helper.assertTrue(
                ItemStack.matches(player.getMainHandItem(), editedEgg()),
                "fence placement consumed or changed the egg");
        helper.succeed();
    }

    /** The default one-minute wait starts on the placing tick. */
    public static void theHatchTimeIsThePlacingTimePlusTwelveHundredTicks(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        PlacedEggEntity egg = EggTestSupport.useEgg(helper, editedEgg());
        helper.assertValueEqual(egg.getStartGameTime(), now, "start");
        helper.assertValueEqual(egg.getHatchGameTime(), now + HATCH_TICKS, "hatch time");
        helper.succeed();
    }

    /** The ordinary level tick hatches a wild edited baby exactly at the deadline. */
    public static void aPlacedEggHatchesByItselfAtItsHatchTickAndNotTheTickBefore(
            GameTestHelper helper) {
        long due = helper.getLevel().getGameTime() + 2;
        PlacedEggEntity egg = dueAt(helper, sureEgg(helper), due);
        helper.runAfterDelay(
                1,
                () -> {
                    helper.assertValueEqual(
                            helper.getLevel().getGameTime(), due - 1, "penultimate tick");
                    assertWaiting(helper, egg);
                });
        helper.runAfterDelay(
                2,
                () -> {
                    helper.assertValueEqual(helper.getLevel().getGameTime(), due, "hatch tick");
                    Dinosaur baby = onlyBaby(helper, egg);
                    checkEditedBaby(helper, baby);
                    helper.assertTrue(
                            !baby.isTame() && baby.getOwnerReference() == null, "owned baby");
                    GenomeGameTests.assertNear(
                            helper, DinoNeedsUtils.getCurrentHunger(baby), 27, "hunger");
                    GenomeGameTests.assertNear(
                            helper, DinoNeedsUtils.getCurrentThirst(baby), 23, "thirst");
                    helper.assertTrue(DinoNeedsUtils.isStaminaFull(baby), "stamina below maximum");
                    helper.succeed();
                });
    }

    /** A fixed successful id produces exactly the expected baby at the feet of a standing egg. */
    public static void aPinnedEggGivesOneBabyWithItsPinnedUuidAndNoEgg(GameTestHelper helper) {
        UUID id = new UUID(0L, 1L);
        PlacedEggEntity egg = standAt(helper, editedEgg(), position(helper), 0, id);
        helper.assertValueEqual(egg.getUUID(), id, "given egg id");
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "pinned hatch");
        Dinosaur baby = onlyBaby(helper, egg);
        helper.assertValueEqual(
                baby.getUUID(),
                UUID.fromString("d9e44f0e-fb79-31f3-8162-373ffbc277c0"),
                "pinned baby id");
        helper.assertValueEqual(baby.position(), position(helper), "baby position");
        helper.succeed();
    }

    /** The command path can finish an egg as soon as it stands. */
    public static void completeHatchNowHatchesBeforeTheHatchTime(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        helper.assertTrue(egg.getHatchGameTime() > helper.getLevel().getGameTime(), "already due");
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "early hatch");
        onlyBaby(helper, egg);
        helper.succeed();
    }

    /** A terminal transition stays terminal even when its baby has left the world. */
    public static void aSecondCallAfterAHatchAFailureABreakOrARemovedBabyIsIgnored(
            GameTestHelper helper) {
        PlacedEggEntity hatched = sureEgg(helper);
        helper.assertValueEqual(hatched.completeHatchNow(), HatchResult.HATCHED, "first hatch");
        assertIgnored(helper, hatched);
        onlyBaby(helper, hatched).discard();
        assertIgnored(helper, hatched);

        PlacedEggEntity failed = EggTestSupport.placeWithOutcome(helper, editedEgg(), false);
        assertIgnored(helper, failed);
        failed.discard();
        PlacedEggEntity pickedUp = sureEgg(helper);
        hit(helper, pickedUp, GameType.SURVIVAL);
        assertIgnored(helper, pickedUp);
        helper.assertTrue(raptors(helper).isEmpty(), "a second call made another baby");
        helper.assertValueEqual(helper.getEntities(EntityTypes.ITEM).size(), 1, "drops");
        helper.succeed();
    }

    /** Removing a block leaves the same overdue egg until the hundredth tick. */
    public static void aBlockedEggStaysAndHatchesOneHundredTicksAfterTheSpaceClearsNotAtNinetyNine(
            GameTestHelper helper) {
        PlacedEggEntity egg = dueAt(helper, sureEgg(helper), helper.getLevel().getGameTime());
        helper.setBlock(EXIT, Blocks.STONE);
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, "blocked hatch");
        assertWaiting(helper, egg);
        helper.setBlock(EXIT, Blocks.AIR);
        waitForRetry(helper, egg);
    }

    /** The action bar reaches the edge of the eight-block sphere and stops there. */
    public static void theNoRoomLineReachesAPlayerAtSevenBlocksAndNotAtNine(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        helper.setBlock(EXIT, Blocks.STONE);
        ServerPlayer near = MachineFrameworkGameTests.makeMenuPlayer(helper, PAD);
        ServerPlayer edge = MachineFrameworkGameTests.makeMenuPlayer(helper, PAD);
        ServerPlayer far = MachineFrameworkGameTests.makeMenuPlayer(helper, PAD);
        near.snapTo(egg.position().add(7, 0, 0));
        edge.snapTo(egg.position().add(0, 8, 0));
        far.snapTo(egg.position().add(6, 6, 3));
        // The recording players need only be visible to the level's recipient lookup.
        List<ServerPlayer> listeners = List.of(near, edge, far);
        List<ServerPlayer> players = helper.getLevel().players();
        players.addAll(listeners);
        try {
            helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, "blocked hatch");
            assertNoRoomLines(helper, near, 1);
            assertNoRoomLines(helper, edge, 1);
            assertNoRoomLines(helper, far, 0);
        } finally {
            players.removeAll(listeners);
        }
        helper.succeed();
    }

    /** A blocked egg sends one line per attempt, including the automatic retry. */
    public static void aBlockedEggSendsTheLineAtEachTryAndNoneAfterTheHatch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlacedEggEntity egg = dueAt(helper, sureEgg(helper), level.getGameTime());
        helper.setBlock(EXIT, Blocks.STONE);
        ServerPlayer listener = MachineFrameworkGameTests.makeMenuPlayer(helper, PAD);
        level.players().add(listener);
        try {
            helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, "blocked hatch");
            assertNoRoomLines(helper, listener, 1);
        } finally {
            level.players().remove(listener);
        }
        // Schedule both checks up front. Minecraft iterates the schedule while running them.
        helper.runAfterDelay(RETRY_TICKS, () -> checkBlockedRetry(helper, egg, listener));
        helper.runAfterDelay(2 * RETRY_TICKS + 1, () -> checkAfterHatch(helper, egg, listener));
        level.players().add(listener);
    }

    private static void checkBlockedRetry(
            GameTestHelper helper, PlacedEggEntity egg, ServerPlayer listener) {
        // Remove the mock before assertions so even a failed check leaves the level clean.
        helper.getLevel().players().remove(listener);
        assertWaiting(helper, egg);
        assertNoRoomLines(helper, listener, 2);
        helper.setBlock(EXIT, Blocks.AIR);
        helper.getLevel().players().add(listener);
    }

    private static void checkAfterHatch(
            GameTestHelper helper, PlacedEggEntity egg, ServerPlayer listener) {
        try {
            onlyBaby(helper, egg);
            assertIgnored(helper, egg);
            assertNoRoomLines(helper, listener, 2);
        } finally {
            helper.getLevel().players().remove(listener);
        }
        helper.succeed();
    }

    private static void assertNoRoomLines(
            GameTestHelper helper, ServerPlayer player, int expected) {
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        Component line = Component.translatable("message.projectnublar.egg.no_room");
        int count = 0;
        for (var packet : connection.sent()) {
            if (packet instanceof ClientboundSystemChatPacket chat && chat.content().equals(line)) {
                helper.assertTrue(chat.overlay(), "no-room line went to chat");
                count++;
            }
        }
        helper.assertValueEqual(count, expected, "no-room lines at " + player.position());
    }

    /** Only a successful add and removal can publish the actual baby's genome. */
    public static void aHatchEmitsOneTraceAndAFailedOrBlockedEggNone(GameTestHelper helper) {
        CountingSink sink = new CountingSink(helper);
        PlacedEggEntity old = load(helper, oldSave(helper, editedEgg(), false));
        PlacedEggEntity failed = withSink(helper, old, sink);
        helper.assertValueEqual(failed.completeHatchNow(), HatchResult.FAILED, "failed egg");
        assertIgnored(helper, failed);
        helper.assertTrue(sink.traces.isEmpty(), "failure emitted a trace");
        failed.discard();

        PlacedEggEntity egg = withSink(helper, sureEgg(helper), sink);
        helper.setBlock(EXIT, Blocks.STONE);
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, "blocked egg");
        helper.assertTrue(sink.traces.isEmpty(), "blocked egg emitted a trace");
        helper.setBlock(EXIT, Blocks.AIR);
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "successful retry");
        assertIgnored(helper, egg);
        Dinosaur baby = onlyBaby(helper, egg);
        helper.assertValueEqual(sink.traces.size(), 1, "traces after a hatch and repeat");
        HatchTrace trace = sink.traces.getFirst();
        helper.assertValueEqual(trace.eggId(), egg.getUUID(), "trace egg");
        helper.assertValueEqual(trace.babyId(), baby.getUUID(), "trace baby");
        helper.assertValueEqual(
                trace.species(), EntityType.getKey(baby.getType()), "trace species");
        helper.assertValueEqual(trace.animal(), baby.getDinoData(), "trace genome");
        helper.succeed();
    }

    private static PlacedEggEntity withSink(
            GameTestHelper helper, PlacedEggEntity original, HatchTraceSink sink) {
        ServerLevel level = helper.getLevel();
        CompoundTag tag = save(helper, original);
        original.discard();
        PlacedEggEntity egg =
                new PlacedEggEntity(EntityInit.PLACED_EGG.get(), level, Constants.LOG, sink);
        egg.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        helper.assertTrue(level.addFreshEntity(egg), "could not add egg with a counting sink");
        return egg;
    }

    private static final class CountingSink implements HatchTraceSink {
        private final GameTestHelper helper;
        private final List<HatchTrace> traces = new ArrayList<>();

        CountingSink(GameTestHelper helper) {
            this.helper = helper;
        }

        @Override
        public boolean enabled() {
            return true;
        }

        @Override
        public void accept(HatchTrace trace) {
            ServerLevel level = helper.getLevel();
            helper.assertTrue(level.getEntity(trace.eggId()) == null, "trace before egg removal");
            helper.assertTrue(
                    level.getEntity(trace.babyId()) instanceof Dinosaur, "trace before baby add");
            traces.add(trace);
        }
    }

    /**
     * A Brachiosaurus hatchling is 0.99 blocks high (8 % of 12.43), 0.91 to 1.07 with its rolled
     * size. A closed trapdoor at the top of the block of a standing egg leaves 0.81: room for the
     * egg (0.8) and not for the young. Under a roof of 1.5 blocks it hatches.
     */
    public static void aBrachiosaurusEggNeedsItsRealHatchlingBox(GameTestHelper helper) {
        ItemStack stack = eggOf(DefaultBase.cleanGenome(EntityInit.BRACHIOSAURUS.get()));
        UUID winner = EggTestSupport.idWithOutcome(helper.getLevel(), stack, true);
        PlacedEggEntity egg = standAt(helper, stack, position(helper), 0, winner);
        helper.setBlock(
                PAD,
                Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        helper.assertTrue(helper.getLevel().noCollision(egg), "roof touched the egg");
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, "low roof");
        helper.assertTrue(
                !egg.isRemoved() && helper.getEntities(EntityInit.BRACHIOSAURUS.get()).isEmpty(),
                "low roof lost the egg or let a baby through");
        helper.setBlock(PAD, Blocks.AIR);
        helper.setBlock(
                PAD.above(),
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "baby-sized space");
        Dinosaur baby = helper.getEntities(EntityInit.BRACHIOSAURUS.get()).getFirst();
        float height = baby.bodyBox().height();
        helper.assertTrue(height > 0.91F && height < 1.08F, "wrong hatchling height " + height);
        helper.assertValueEqual(
                baby.getEntityData().get(Dinosaur.SCALE_MODE),
                NublarConfig.useScaleAttribute(),
                "scale mode before first tick");

        var shells = helper.getEntities(EntityInit.EGG_SHELL.get());
        helper.assertValueEqual(shells.size(), 1, "Brachiosaurus shells");
        EggShellEntity shell = shells.getFirst();
        Vector3f expectedScale = new Vector3f(1.5F);
        for (int piece = 0; piece < 7; piece++) {
            Vector3f scale = shell.piecePose(piece, 0).getScale(new Vector3f());
            helper.assertTrue(
                    scale.distance(expectedScale) < 1.0E-6F,
                    "expected scale 1.5 on piece " + piece + ", got " + scale);
        }
        var pose =
                EggOpening.baby(0, EggModels.ROUND, 1.5F, baby.modelBounds(), baby.scaleFactor());
        assertFirstClimbPose(helper, baby, pose);
        helper.succeed();
    }

    /** A male Tyrannosaurus starts the climb with room for its longer tail. */
    public static void aMaleRexClimbsOutUsingTheMaleBounds(GameTestHelper helper) {
        DinoData genome =
                DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get())
                        .withGenderChoice(GenderChoice.MALE, true);
        Dinosaur baby = EggTestSupport.hatchEgg(helper, eggOf(genome));
        helper.assertTrue(baby.isMale(), "expected a male Tyrannosaurus");
        EntityDimensions male = EntityDimensions.scalable(13.44F, 4.15F);
        var pose = EggOpening.baby(0, EggModels.TYRANNOSAURUS, 1F, male, baby.scaleFactor());
        assertFirstClimbPose(helper, baby, pose);
        helper.succeed();
    }

    private static void assertFirstClimbPose(
            GameTestHelper helper, Dinosaur baby, EggOpening.BabyPose pose) {
        // At hatch there is no tilt or forward travel, so the two body turns cancel.
        Matrix4f expected = new Matrix4f().translation(0, pose.up(), 0).scale(pose.scale());
        Matrix4f actual = baby.eggClimbPose(0);
        helper.assertTrue(
                actual != null && expected.equals(actual, 1.0E-6F),
                "first climb pose for " + baby + " expected " + expected + " got " + actual);
    }

    /** A real duplicate UUID refuses the add. The retry must reuse the whole roll. */
    public static void aRefusedAddKeepsTheEggAndTheRetryGivesTheSameAnimal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlacedEggEntity egg = dueAt(helper, sureEgg(helper), level.getGameTime());
        Entity blocker = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.EVENT);
        helper.assertTrue(blocker != null, "could not make UUID blocker");
        blocker.setUUID(EggHatch.babyId(egg.getUUID()));
        blocker.snapTo(position(helper).add(3, 0, 0));
        helper.assertTrue(level.addFreshEntity(blocker), "could not reserve baby UUID");
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.NO_ROOM, "refused add");
        assertWaiting(helper, egg);
        blocker.discard();
        waitForRetry(helper, egg);
    }

    /** A push across a chunk edge keeps one identity and moves the hatch position. */
    public static void aPushedEggAtAChunkBorderGivesOneBaby(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        var original = egg.chunkPosition();
        int left = original.getMinBlockX();
        int right = original.getMaxBlockX() + 1;
        int edge = egg.getX() - left < right - egg.getX() ? left : right;
        egg.snapTo(edge - 0.05, egg.getY(), egg.getZ());
        var before = egg.chunkPosition();
        egg.push(0.2, 0, 0);
        egg.tick();
        helper.assertTrue(!before.equals(egg.chunkPosition()), "egg did not cross the border");
        Vec3 destination = egg.position();
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "border hatch");
        assertIgnored(helper, egg);
        Vec3 way = onlyBaby(helper, egg).position().subtract(destination);
        GenomeGameTests.assertNear(helper, way.x, 0, "way of the baby to the side");
        helper.assertTrue(way.z < 0 && way.z > -1 && way.y == 0, "way of the baby " + way);
        helper.succeed();
    }

    /**
     * The finish command can reach an egg of an old save before its first tick. The egg rolls then:
     * a loser counts once, also with no space for a baby, and lies still from there on.
     */
    public static void aFailingEggTurnsBrokenCountsOnTheLedgerAndGivesNoBaby(
            GameTestHelper helper) {
        UUID drive = UUID.randomUUID();
        PlacedEggEntity egg = load(helper, oldSave(helper, trackedEgg(drive), false));
        helper.setBlock(EXIT, Blocks.STONE);
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.FAILED, "failed hatch");
        assertLiesStill(helper, egg);
        assertIgnored(helper, egg);
        checkLedger(helper, drive, 0, 1);
        helper.succeed();
    }

    /**
     * A losing egg keeps its whole shell past the 1,200 ticks after which a winner hatches, and it
     * never rocks and never cracks.
     */
    public static void aLosingEggLiesStillForGood(GameTestHelper helper) {
        PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, editedEgg(), false);
        helper.onEachTick(() ->
                GenomeGameTests.assertNear(
                        helper, egg.rockDegrees(0.5F), 0, "rock of a losing egg"));
        helper.runAfterDelay(LAST_STAGE_TICKS, () -> assertLiesStill(helper, egg));
        helper.runAfterDelay(
                HATCH_TICKS + RETRY_TICKS,
                () -> {
                    assertLiesStill(helper, egg);
                    helper.succeed();
                });
    }

    /** The roll belongs to the placing, by an item too, and the client gets its result. */
    public static void aLosingEggIsDecidedInTheTickOfItsPlacing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlacedEggEntity egg =
                placeAt(
                        helper,
                        editedEgg(),
                        EggTestSupport.idWithOutcome(level, editedEgg(), false));
        helper.assertValueEqual(egg.tickCount, 0, "ticks of the egg");
        helper.assertValueEqual(egg.outcome(), Outcome.NEVER, "outcome before the first tick");

        PlacedEggEntity copy =
                EntityInit.PLACED_EGG.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        helper.assertTrue(copy != null, "could not create a copy");
        helper.assertValueEqual(copy.outcome(), Outcome.UNDECIDED, "outcome of an empty egg");
        var values = egg.getEntityData().getNonDefaultValues();
        helper.assertTrue(values != null, "no egg data to sync");
        copy.getEntityData().assignValues(values);
        helper.assertValueEqual(copy.outcome(), Outcome.NEVER, "synced outcome");

        egg.discard();
        PlacedEggEntity used = EggTestSupport.useEgg(helper, editedEgg());
        helper.assertTrue(used.outcome() != Outcome.UNDECIDED, "an item placed an undecided egg");
        helper.succeed();
    }

    /** A winner taps as soon as it is placed. A loser makes no sound at all. */
    public static void aLosingEggMakesNoSoundAtItsPlacing(GameTestHelper helper) {
        // Sounds go to the server's player list, which NeoForge makes read-only.
        if ("Fabric".equals(Services.PLATFORM.getPlatformName())) {
            helper.assertValueEqual(soundsOfPlacing(helper, true), 1L, "taps of a winner");
            helper.assertValueEqual(soundsOfPlacing(helper, false), 0L, "sounds of a loser");
        }
        helper.succeed();
    }

    /** Counts the sounds that a player beside the egg gets while it is placed. */
    private static long soundsOfPlacing(GameTestHelper helper, boolean hatches) {
        ServerPlayer listener = MachineFrameworkGameTests.makeMenuPlayer(helper, PAD);
        var online = helper.getLevel().getServer().getPlayerList().getPlayers();
        online.add(listener);
        try {
            EggTestSupport.placeWithOutcome(helper, editedEgg(), hatches).discard();
        } finally {
            online.remove(listener);
        }
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) listener.connection;
        return connection.sent().stream().filter(ClientboundSoundPacket.class::isInstance).count();
    }

    /** The whole shell of a losing egg gives what a broken one gave, in either game mode. */
    public static void aHitOnALosingEggGivesOneCrackedEgg(GameTestHelper helper) {
        for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
            PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, editedEgg(), false);
            hit(helper, egg, mode);
            assertOneCrackedEgg(helper).discard();
        }
        helper.succeed();
    }

    /** A Cracked Artificial Egg holds no data. The recipe for bone meal takes one of a stack. */
    public static void aCrackedEggStacksToSixtyFour(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get(), 64);
        helper.assertValueEqual(stack.getMaxStackSize(), 64, "cracked eggs in one stack");

        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, PAD);
        InventoryMenu menu = player.inventoryMenu;
        menu.getSlot(InventoryMenu.CRAFT_SLOT_START).set(stack);
        menu.clicked(InventoryMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(
                ItemStack.matches(menu.getCarried(), new ItemStack(Items.BONE_MEAL, 3)),
                "the recipe gives " + menu.getCarried());
        helper.assertValueEqual(
                menu.getSlot(InventoryMenu.CRAFT_SLOT_START).getItem().getCount(),
                63,
                "cracked eggs left");
        helper.succeed();
    }

    /** The count belongs to the placing: no reload, no tick and no hit adds another one. */
    public static void aLosingEggCountsOnceOnItsDrive(GameTestHelper helper) {
        UUID drive = UUID.randomUUID();
        PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, trackedEgg(drive), false);
        egg.tick();
        PlacedEggEntity loaded = reload(helper, egg, save(helper, egg));
        helper.assertValueEqual(loaded.outcome(), Outcome.NEVER, "loaded outcome");
        loaded.tick();
        assertIgnored(helper, loaded);
        hit(helper, loaded, GameType.SURVIVAL);
        checkLedger(helper, drive, 0, 1);
        helper.succeed();
    }

    /** Its count belongs to the placing. What destroys it adds no other one and leaves no item. */
    public static void aDestroyedLosingEggGivesNoDropAndNoSecondCount(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur attacker = helper.spawn(EntityInit.VELOCIRAPTOR.get(), PAD.east(4));
        for (DamageSource source :
                List.of(
                        level.damageSources().explosion(null, null),
                        level.damageSources().mobAttack(attacker))) {
            UUID drive = UUID.randomUUID();
            PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, trackedEgg(drive), false);
            helper.assertTrue(egg.hurtServer(level, source, 1), "the egg ignored " + source);
            helper.assertTrue(egg.isRemoved(), "the egg survived " + source);
            helper.assertTrue(
                    helper.getEntities(EntityTypes.ITEM).isEmpty(), source + " left an item");
            checkLedger(helper, drive, 0, 1);
        }
        helper.succeed();
    }

    /** The mark on the drop decides, not the id: fifty ids that fail with no mark hatch with it. */
    public static void aWinnerThatIsPickedUpIsSureToHatch(GameTestHelper helper) {
        PlacedEggEntity winner = sureEgg(helper);
        hit(helper, winner, GameType.SURVIVAL);
        ItemStack drop = onlyDrop(helper).getItem();
        helper.assertTrue(ItemStack.matches(drop, sure(editedEgg())), "no mark on " + drop);

        double rate =
                EggHatch.rate(SpeciesRegistry.get(EntityInit.VELOCIRAPTOR.get()), EggOrigin.LAB);
        int placed = 0;
        for (int n = 0; placed < REPLACED_EGGS; n++) {
            UUID id = UUID.nameUUIDFromBytes(("again-" + n).getBytes(StandardCharsets.UTF_8));
            if (EggHatch.hatches(id, rate)) {
                continue;
            }
            PlacedEggEntity again = placeAt(helper, drop, id);
            helper.assertValueEqual(again.outcome(), Outcome.WILL_HATCH, "outcome of " + id);
            again.discard();
            placed++;
        }
        helper.succeed();
    }

    /** An egg with the mark of the Eggs tab becomes a whole animal by an id that fails. */
    public static void aCreativeEggWithAFailingIdHatches(GameTestHelper helper) {
        ItemStack stack = sure(editedEgg());
        UUID id = EggTestSupport.idWithOutcome(helper.getLevel(), stack, false);
        PlacedEggEntity egg = placeAt(helper, stack, id);
        helper.assertValueEqual(egg.outcome(), Outcome.WILL_HATCH, "outcome");
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "sure hatch");
        Dinosaur baby = onlyBaby(helper, egg);
        checkEditedBaby(helper, baby);
        helper.assertTrue(!baby.getDinoData().variation().isEmpty(), "the clone was not rolled");
        helper.succeed();
    }

    /** The old game counted this shell when it broke. */
    public static void anOldBrokenEggLoadsBrokenAndIsNotCountedAgain(GameTestHelper helper) {
        UUID drive = UUID.randomUUID();
        PlacedEggEntity broken = oldBroken(helper, trackedEgg(drive));
        helper.assertTrue(broken.isBroken(), "lost the broken shell");
        helper.assertValueEqual(broken.outcome(), Outcome.NEVER, "outcome of a broken shell");
        broken.tick();
        assertIgnored(helper, broken);
        helper.assertTrue(broken.isBroken() && !broken.isRemoved(), "the shell changed in a tick");
        checkLedger(helper, drive, 0, 0);
        helper.succeed();
    }

    /** Its first tick gives it the result that its hatch would have had. */
    public static void anOldEggWithNoOutcomeDecidesAtItsFirstTick(GameTestHelper helper) {
        UUID drive = UUID.randomUUID();
        PlacedEggEntity winner = load(helper, oldSave(helper, trackedEgg(drive), true));
        helper.assertValueEqual(winner.outcome(), Outcome.UNDECIDED, "loaded outcome");
        winner.tick();
        helper.assertValueEqual(winner.outcome(), Outcome.WILL_HATCH, "outcome of a winning id");
        winner.discard();

        PlacedEggEntity loser = load(helper, oldSave(helper, trackedEgg(drive), false));
        helper.assertValueEqual(loser.outcome(), Outcome.UNDECIDED, "loaded outcome");
        loser.tick();
        assertLiesStill(helper, loser);
        loser.tick();
        checkLedger(helper, drive, 0, 1);
        helper.succeed();
    }

    /** With no record there is no rate. The egg then waits, and a hit gives it back unchanged. */
    public static void anEggWithNoSpeciesRecordWaitsAndThenDecides(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        var loaded = SpeciesRegistry.records();
        UUID drive = UUID.randomUUID();
        ItemStack stack = trackedEgg(drive);
        UUID id = EggTestSupport.idWithOutcome(helper.getLevel(), stack, false);
        PlacedEggEntity egg;
        try {
            var others = new HashMap<>(loaded);
            others.remove(EntityInit.VELOCIRAPTOR.get());
            SpeciesRegistry.replace(others);

            hit(helper, placeAt(helper, stack, id), GameType.SURVIVAL);
            ItemEntity drop = onlyDrop(helper);
            helper.assertTrue(
                    ItemStack.matches(drop.getItem(), stack), "the undecided egg changed");
            drop.discard();

            egg = placeAt(helper, stack, id);
            egg.tick();
            helper.assertValueEqual(egg.outcome(), Outcome.UNDECIDED, "outcome with no record");
            assertIgnored(helper, egg);
            assertWaiting(helper, egg);
        } finally {
            SpeciesRegistry.replace(loaded);
        }
        egg.tick();
        assertLiesStill(helper, egg);
        checkLedger(helper, drive, 0, 1);
        helper.succeed();
    }

    /** The roll at the placing takes nothing from the draws that make the clone. */
    public static void aWinnerHatchesTheSameBabyAsBefore(GameTestHelper helper) {
        UUID id = new UUID(0L, 1L);
        var expected =
                EggHatch.roll(
                        DinoData.fromStack(editedEgg()),
                        SpeciesRegistry.get(EntityInit.VELOCIRAPTOR.get()),
                        id,
                        EggOrigin.LAB);
        helper.assertTrue(expected.hatched(), "the pinned id fails");
        PlacedEggEntity egg = placeAt(helper, editedEgg(), id);
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "pinned hatch");
        Dinosaur baby = onlyBaby(helper, egg);
        helper.assertValueEqual(baby.getUUID(), expected.babyId(), "baby id");
        helper.assertValueEqual(baby.getDinoData(), expected.rolled(), "genome of the baby");
        helper.succeed();
    }

    /** The broken flag prevents a hatch even if the saved UUID rolls success. */
    public static void aBrokenEggNeverHatches(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        CompoundTag tag = save(helper, egg);
        tag.putBoolean("broken", true);
        tag.putLong("hatch_game_time", helper.getLevel().getGameTime());
        PlacedEggEntity broken = reload(helper, egg, tag);
        broken.tick();
        assertIgnored(helper, broken);
        helper.assertTrue(broken.isBroken() && !broken.isRemoved(), "lost broken shell");
        helper.assertTrue(raptors(helper).isEmpty(), "broken egg hatched");
        GenomeGameTests.assertNear(helper, broken.rockDegrees(0.5F), 0, "broken egg rocking");
        helper.succeed();
    }

    /** Time spent unloaded counts toward the deadline, even if the start key is absent. */
    public static void aSavedEggLoadedPastItsHatchTimeHatchesOnItsFirstTick(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        CompoundTag tag = save(helper, egg);
        long due = helper.getLevel().getGameTime() - 1;
        tag.putLong("hatch_game_time", due);
        tag.remove("start_game_time");
        PlacedEggEntity loaded = reload(helper, egg, tag);
        helper.assertValueEqual(loaded.getStartGameTime(), due - HATCH_TICKS, "inferred start");
        assertWaiting(helper, loaded);
        loaded.tick();
        checkEditedBaby(helper, onlyBaby(helper, loaded));
        helper.succeed();
    }

    /** Every save key survives a round trip, with the original egg of an old broken shell. */
    public static void theEggKeepsItsStackTimesAndBrokenFlagAcrossSaveAndLoad(
            GameTestHelper helper) {
        PlacedEggEntity egg = oldBroken(helper, editedEgg());
        CompoundTag tag = save(helper, egg);
        helper.assertValueEqual(tag.getIntOr("version", -1), SaveVersion.CURRENT, "save version");
        helper.assertTrue(
                tag.contains("egg") && tag.getBooleanOr("broken", false),
                "missing egg or broken flag");
        helper.assertValueEqual(tag.getStringOr("outcome", ""), "never", "saved outcome");
        helper.assertValueEqual(
                tag.getLongOr("start_game_time", -1), egg.getStartGameTime(), "saved start");
        helper.assertValueEqual(
                tag.getLongOr("hatch_game_time", -1), egg.getHatchGameTime(), "saved deadline");
        PlacedEggEntity loaded = reload(helper, egg, tag);
        helper.assertTrue(loaded.isBroken(), "lost the broken flag");
        helper.assertValueEqual(loaded.outcome(), Outcome.NEVER, "loaded outcome");
        helper.assertTrue(ItemStack.matches(loaded.getEgg(), editedEgg()), "lost the egg genome");
        helper.assertValueEqual(loaded.getSpeciesId(), egg.getSpeciesId(), "restored species");
        helper.assertValueEqual(loaded.getStartGameTime(), egg.getStartGameTime(), "start");
        helper.assertValueEqual(loaded.getHatchGameTime(), egg.getHatchGameTime(), "deadline");
        assertIgnored(helper, loaded);
        helper.succeed();
    }

    /** Missing the deadline resets both times and never causes an immediate hatch. */
    public static void anEggSavedWithoutItsHatchTimeWaitsAFullHatchTime(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        CompoundTag tag = save(helper, egg);
        tag.remove("hatch_game_time");
        long now = helper.getLevel().getGameTime();
        tag.putLong("start_game_time", now - HATCH_TICKS);
        PlacedEggEntity loaded = reload(helper, egg, tag);
        helper.assertValueEqual(loaded.getStartGameTime(), now, "new start");
        helper.assertValueEqual(loaded.getHatchGameTime(), now + HATCH_TICKS, "new deadline");
        loaded.tick();
        assertWaiting(helper, loaded);
        helper.succeed();
    }

    /** A non-dinosaur base remains recoverable as one item. A missing stack stays inert. */
    public static void anEggSavedWithABadGenomeIsInertAndGivesItsStackBack(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        ItemStack invalid = eggOf(DefaultBase.cleanGenome(EntityTypes.PIG));
        invalid.setCount(2);
        TagValueOutput out = output(helper);
        egg.saveWithoutId(out);
        out.store("egg", ItemStack.CODEC, invalid);
        out.putLong("hatch_game_time", helper.getLevel().getGameTime());
        CompoundTag tag = out.buildResult();
        // With no roll in the save, so that the stack comes back with no mark of a winner.
        tag.remove("outcome");
        PlacedEggEntity inert = reload(helper, egg, tag);
        inert.tick();
        assertIgnored(helper, inert);
        assertWaiting(helper, inert);
        hit(helper, inert, GameType.SURVIVAL);
        helper.assertTrue(
                ItemStack.matches(onlyDrop(helper).getItem(), invalid.copyWithCount(1)),
                "bad genome was lost or duplicated");

        tag.remove("egg");
        PlacedEggEntity empty = reload(helper, inert, tag);
        empty.tick();
        assertIgnored(helper, empty);
        helper.assertTrue(empty.getEgg().isEmpty() && !empty.isRemoved(), "missing stack hatched");
        helper.succeed();
    }

    /** A player can clear an egg whose saved stack is missing without creating a drop. */
    public static void aDirectPlayerHitRemovesAnEggWithNoStack(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        CompoundTag tag = save(helper, egg);
        tag.remove("egg");
        PlacedEggEntity empty = reload(helper, egg, tag);
        helper.assertTrue(empty.getEgg().isEmpty() && empty.isAlive(), "expected a live empty egg");
        hit(helper, empty, GameType.SURVIVAL);
        helper.assertTrue(eggs(helper).isEmpty(), "empty egg survived the hit");
        helper.assertTrue(
                helper.getEntities(EntityTypes.ITEM).isEmpty(), "empty egg dropped an item");
        helper.succeed();
    }

    /** A direct player hit gives back a winner, now sure to hatch, in either game mode. */
    public static void aDirectPlayerHitGivesTheEggBackInSurvivalAndCreative(GameTestHelper helper) {
        for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
            PlacedEggEntity egg = sureEgg(helper);
            ServerLevel level = helper.getLevel();
            helper.assertTrue(
                    !egg.hurtServer(level, level.damageSources().fall(), 1),
                    "fall damage broke the egg");
            Player player = helper.makeMockPlayer(mode);
            Arrow arrow = new Arrow(EntityTypes.ARROW, level);
            helper.assertTrue(
                    !egg.hurtServer(level, level.damageSources().arrow(arrow, player), 1),
                    "a player's arrow damaged the egg in " + mode);
            hit(helper, egg, mode);
            ItemEntity drop = onlyDrop(helper);
            helper.assertTrue(
                    ItemStack.matches(drop.getItem(), sure(editedEgg())), "lost edit in " + mode);
            drop.discard();
        }
        helper.succeed();
    }

    /** A picked-up egg that is placed again keeps its edits, with a new clock and a new id. */
    public static void aBrokenAndReplacedEggHatchesTheEditedAnimal(GameTestHelper helper) {
        PlacedEggEntity egg = dueAt(helper, sureEgg(helper), helper.getLevel().getGameTime());
        hit(helper, egg, GameType.SURVIVAL);
        ItemEntity drop = onlyDrop(helper);
        ItemStack recovered = drop.getItem().copy();
        drop.discard();
        PlacedEggEntity second = EggTestSupport.useEgg(helper, recovered);
        helper.assertTrue(!second.getUUID().equals(egg.getUUID()), "reused the first egg id");
        helper.assertValueEqual(
                second.getHatchGameTime(), egg.getHatchGameTime() + HATCH_TICKS, "new hatch time");
        helper.assertValueEqual(second.completeHatchNow(), HatchResult.HATCHED, "second hatch");
        checkEditedBaby(helper, onlyBaby(helper, second));
        helper.succeed();
    }

    /** A creature destroys an intact egg without a drop or a failed-egg count. */
    public static void aCreatureAttackDestroysTheEggWithNoDropAndNoLedgerEntry(
            GameTestHelper helper) {
        UUID drive = UUID.randomUUID();
        PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, trackedEgg(drive), true);
        Dinosaur attacker = helper.spawn(EntityInit.VELOCIRAPTOR.get(), PAD);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(
                egg.hurtServer(level, level.damageSources().mobAttack(attacker), 1),
                "ignored creature attack");
        assertDestroyed(helper, egg, drive);
        helper.succeed();
    }

    /** An explosion wins over direct player attribution. */
    public static void aPlayersExplosionDestroysTheEggWithNoDrop(GameTestHelper helper) {
        UUID drive = UUID.randomUUID();
        PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, trackedEgg(drive), true);
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(
                egg.hurtServer(level, level.damageSources().explosion(player, player), 1),
                "ignored explosion");
        assertDestroyed(helper, egg, drive);
        helper.succeed();
    }

    /** The explosion sends the Gallimimus shell and its colour to a nearby player. */
    public static void aBrokenPlacedEggSendsBitsWithTheTintOfItsSpecies(GameTestHelper helper) {
        checkShellBits(helper, EntityInit.GALLIMIMUS.get(), "normal", 0xE0E4EC);
        helper.succeed();
    }

    /** The two eggs use the same sprite but send different colours. */
    public static void twoSpeciesWithOneEggModelSendTwoTints(GameTestHelper helper) {
        checkShellBits(helper, EntityInit.VELOCIRAPTOR.get(), "velociraptor", 0xEAD9C9);
        checkShellBits(helper, EntityInit.DILOPHOSAURUS.get(), "velociraptor", 0xD8E8DC);
        helper.succeed();
    }

    private static void checkShellBits(
            GameTestHelper helper, EntityType<?> species, String model, int tint) {
        var egg = EggTestSupport.useEgg(helper, eggOf(DefaultBase.cleanGenome(species)));
        ServerLevel level = helper.getLevel();
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, PAD);
        level.players().add(player);
        try {
            helper.assertTrue(
                    egg.hurtServer(level, level.damageSources().explosion(null, null), 1)
                            && egg.isRemoved(),
                    "explosion did not break " + species);
        } finally {
            level.players().remove(player);
        }
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        int bursts = 0;
        for (var packet : connection.sent()) {
            if (packet instanceof ClientboundLevelParticlesPacket burst
                    && burst.getParticle() instanceof ItemParticleOption bits
                    && egg.blockPosition()
                            .closerToCenterThan(
                                    new Vec3(burst.getX(), burst.getY(), burst.getZ()), 1.5)) {
                bursts++;
                helper.assertTrue(bits.getType() == ParticleInit.EGG_SHELL_BIT.get(), "bit type");
                var stack = bits.getItem();
                helper.assertValueEqual(
                        stack.get(DataComponents.ITEM_MODEL),
                        Constants.modLoc("egg/" + model + "_shell"),
                        "shell model");
                var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
                helper.assertTrue(
                        data != null && data.colors().equals(List.of(tint)),
                        "shell tint for " + species + " in " + data);
            }
        }
        helper.assertValueEqual(bursts, 1, "shell bursts for " + species);
    }

    /** Only a player can clear the broken shell of an old save, for one cracked artificial egg. */
    public static void aPlayerHitOnABrokenEggGivesOneCrackedArtificialEgg(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlacedEggEntity broken = oldBroken(helper, editedEgg());
        Dinosaur attacker = helper.spawn(EntityInit.VELOCIRAPTOR.get(), PAD);
        helper.assertTrue(
                !broken.hurtServer(level, level.damageSources().mobAttack(attacker), 1),
                "creature broke the shell");
        helper.assertTrue(
                !broken.hurtServer(level, level.damageSources().explosion(null, null), 1),
                "explosion broke the shell");
        hit(helper, broken, GameType.CREATIVE);
        assertOneCrackedEgg(helper);
        helper.succeed();
    }

    /** The ordinary living-entity collision pass transfers motion to a placed egg. */
    public static void aWalkingDinosaurPushesAPlacedEgg(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        Vec3 start = egg.position();
        Dinosaur walker = helper.spawn(EntityInit.VELOCIRAPTOR.get(), PAD.west());
        walker.setNoAi(true);
        walker.snapTo(start.add(-0.8, 0, 0));
        helper.assertTrue(
                !walker.getBoundingBox().intersects(egg.getBoundingBox()),
                "walker started inside the egg");
        // NoAI suppresses steering and automatic travel. Take one real step into contact.
        walker.setDeltaMovement(0.45, 0, 0);
        walker.travel(Vec3.ZERO);
        helper.assertTrue(
                walker.getBoundingBox().intersects(egg.getBoundingBox()),
                "the step missed the egg");
        helper.runAfterDelay(
                5,
                () -> {
                    helper.assertTrue(walker.getX() > start.x() - 0.8, "dinosaur never walked");
                    helper.assertTrue(
                            egg.isAlive() && egg.getX() > start.x() + 0.01,
                            "the dinosaur did not push the egg forward");
                    helper.succeed();
                });
    }

    /** Only the first successful add credits its source drive. */
    public static void aHatchAddsOneToTheDrivesLedger(GameTestHelper helper) {
        UUID drive = UUID.randomUUID();
        PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, trackedEgg(drive), true);
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "drive hatch");
        onlyBaby(helper, egg);
        assertIgnored(helper, egg);
        checkLedger(helper, drive, 1, 0);
        helper.succeed();
    }

    /** Separate clones keep identical edits and roll different stat factors. */
    public static void twoEggsOfOneGenomeHatchAnimalsWithDifferentStatsAndEqualGenes(
            GameTestHelper helper) {
        ItemStack eggs = editedEgg();
        eggs.setCount(2);
        Dinosaur first = EggTestSupport.hatchEgg(helper, eggs);
        Dinosaur second = EggTestSupport.hatchEgg(helper, eggs);
        checkEditedBaby(helper, first);
        checkEditedBaby(helper, second);
        DinoData a = first.getDinoData();
        DinoData b = second.getDinoData();
        helper.assertValueEqual(a.getAdvancedGenes(), b.getAdvancedGenes(), "clone edits");
        var firstRolls = a.variation().statFactors();
        var secondRolls = b.variation().statFactors();
        helper.assertTrue(
                !firstRolls.isEmpty() && !secondRolls.isEmpty() && !firstRolls.equals(secondRolls),
                "missing or identical stat rolls");
        helper.assertValueEqual(raptors(helper).size(), 2, "live clones");
        helper.succeed();
    }

    /** Neither Sequencer base check accepts the placed entity, even with a mod id. */
    public static void placedEggIsNoBaseSpecies(GameTestHelper helper) {
        EntityType<?> type = EntityInit.PLACED_EGG.get();
        helper.assertTrue(!DefaultBase.isDinosaur(type), "default base accepted the egg");
        helper.assertValueEqual(
                BaseSpecies.of(type, SpeciesRegistry::get),
                BaseSpecies.NOT_A_DINOSAUR,
                "server edit check");
        helper.assertValueEqual(
                BaseSpecies.of(type, Dinosaur.speciesProjection(type)),
                BaseSpecies.NOT_A_DINOSAUR,
                "client edit check");
        helper.assertTrue(
                DefaultBase.isDinosaur(EntityInit.VELOCIRAPTOR.get()), "rejected a dinosaur");
        helper.succeed();
    }

    /** A projection change replaces the cached model, without sending the genome. */
    public static void theLookStackIsAnIncubatedEggWithItsModelAndData(GameTestHelper helper) {
        var previous = List.copyOf(SpeciesRegistry.projections().values());
        PlacedEggEntity egg = EggTestSupport.placeWithOutcome(helper, editedEgg(), false);
        try {
            SpeciesRegistry.clearProjections();
            ItemStack fallback = egg.lookStack();
            checkLook(helper, fallback, new EggLook(EggModels.NORMAL, 0xFFFFFF, true, 0, false));
            EntityType<?> type = EntityInit.VELOCIRAPTOR.get();
            SpeciesData species = SpeciesRegistry.get(type);
            int tint = species.look().eggTint();
            var projection =
                    new SpeciesProjection(
                            EntityType.getKey(type),
                            (float) species.growth().baseHeightBlocks(),
                            species.fossil().period(),
                            List.of(),
                            species.look().eggModel(),
                            tint,
                            species.breeding().labHatchSuccess(),
                            species.growth().growthDays(),
                            (float) species.movement().turnRateDegPerTick(),
                            (float) species.movement().hatchlingTurnRateDegPerTick(),
                            (float) species.bodyProfile().adultMassKg());
            SpeciesRegistry.acceptProjections(List.of(projection));
            ItemStack stack = egg.lookStack();
            checkLook(helper, stack, new EggLook(EggModels.VELOCIRAPTOR, tint, true, 0, false));
            helper.assertTrue(stack != fallback && egg.lookStack() == stack, "look cache");
            CompoundTag old = save(helper, egg);
            old.putBoolean("broken", true);
            checkLook(
                    helper,
                    reload(helper, egg, old).lookStack(),
                    new EggLook(EggModels.VELOCIRAPTOR, tint, true, 0, true));
        } finally {
            SpeciesRegistry.acceptProjections(previous);
        }
        helper.succeed();
    }

    /**
     * A creative egg stays plain through a save. A save from before the mark names no plain egg.
     */
    public static void anOldPlacedEggKeepsItsStamp(GameTestHelper helper) {
        ItemStack stack = sure(editedEgg());
        stack.set(DataComponentInit.PLAIN_SHELL.get(), true);
        PlacedEggEntity placed = EggTestSupport.placeWithOutcome(helper, stack, true);
        CompoundTag tag = save(helper, placed);
        PlacedEggEntity plain = reload(helper, placed, tag);
        helper.assertTrue(plain.hasPlainShell(), "a load printed a code on a creative egg");
        helper.assertFalse(EggTestSupport.showsStamp(plain.lookStack()), "code on a plain egg");

        CompoundTag components = tag.getCompoundOrEmpty("egg").getCompoundOrEmpty("components");
        helper.assertTrue(
                components.remove("projectnublar:plain_shell") != null,
                "no mark in the save: " + components);
        PlacedEggEntity old = reload(helper, plain, tag);
        helper.assertFalse(old.hasPlainShell(), "an old egg lost its code");
        helper.assertTrue(EggTestSupport.showsStamp(old.lookStack()), "no code on an old egg");
        helper.succeed();
    }

    // How an egg stands and lies (F1.15 E5).

    /** The egg lies from its first tick on, in the box of a lying shell. */
    public static void aNormalClickGivesAnEggThatLies(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        PlacedEggEntity egg = EggTestSupport.useEgg(helper, editedEgg());
        helper.assertTrue(egg.isLying(), "the egg stands");
        helper.assertValueEqual(egg.tipGameTime(), now, "start of the tip");
        assertBox(helper, egg, RAPTOR_EGG_LENGTH, RAPTOR_EGG_THICKNESS);
        Vec3 place = egg.position();
        helper.runAfterDelay(
                LyingEgg.TIP_TICKS,
                () -> {
                    helper.assertTrue(egg.isLying(), "the egg stood up");
                    helper.assertValueEqual(egg.position(), place, "place of the egg");
                    helper.succeed();
                });
    }

    /** Nothing touches it, so it stands half a hatch time later as it was placed. */
    public static void aSneakClickGivesAnEggThatStands(GameTestHelper helper) {
        PlacedEggEntity egg = EggTestSupport.standEgg(helper, editedEgg());
        Vec3 place = egg.position();
        helper.runAfterDelay(
                HATCH_TICKS / 2,
                () -> {
                    assertStands(helper, egg);
                    helper.assertValueEqual(egg.position(), place, "place of the egg");
                    helper.succeed();
                });
    }

    /** The top of a slab and of a path is lower than a full block. An egg that fell would tip. */
    public static void aStandingEggStartsOnTheTopOfASlabAndAPath(GameTestHelper helper) {
        GameTestSequence sequence = helper.startSequence();
        standOn(helper, sequence, Blocks.SMOOTH_STONE_SLAB, -0.5);
        standOn(helper, sequence, Blocks.DIRT_PATH, -1.0 / 16);
        sequence.thenSucceed();
    }

    private static void standOn(
            GameTestHelper helper, GameTestSequence sequence, Block floor, double height) {
        PlacedEggEntity[] egg = new PlacedEggEntity[1];
        sequence.thenExecute(
                        () -> {
                            helper.setBlock(PAD.below(), floor);
                            egg[0] = EggTestSupport.standEgg(helper, editedEgg());
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertStands(helper, egg[0]);
                            assertHeight(helper, egg[0], height);
                            egg[0].discard();
                        });
    }

    /** The top falls away from the animal, and the shell does not turn about its own axis first. */
    public static void aStandingEggTipsWhenAnAnimalTouchesIt(GameTestHelper helper) {
        PlacedEggEntity egg = standAt(helper, editedEgg(), position(helper), 30);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), PAD, 1);
        animal.setNoAi(true);
        animal.snapTo(egg.position().add(-0.5, 0, 0));
        helper.assertTrue(
                animal.getBoundingBox().intersects(egg.getBoundingBox()), "they do not touch");
        helper.runAfterDelay(
                2,
                () -> {
                    helper.assertTrue(egg.isLying(), "the egg still stands");
                    float east = Direction.getYRot(Direction.EAST);
                    GenomeGameTests.assertNear(helper, egg.getYRot(), east, "yaw of the top");
                    // The front looked to the yaw 30. It is a quarter turn left of the top now.
                    float roll = save(helper, egg).getFloatOr("roll", 0);
                    GenomeGameTests.assertNear(
                            helper, Mth.wrapDegrees(roll), 150, "turn of the shell");
                    assertBox(helper, egg, RAPTOR_EGG_LENGTH, RAPTOR_EGG_THICKNESS);
                    helper.succeed();
                });
    }

    /** It tips in the air and lies where it lands. */
    public static void aStandingEggTipsWhenItFalls(GameTestHelper helper) {
        Vec3 floor = position(helper);
        PlacedEggEntity egg = standAt(helper, editedEgg(), floor.add(0, 2, 0), 0);
        helper.runAfterDelay(2, () -> helper.assertTrue(egg.isLying(), "it falls upright"));
        helper.runAfterDelay(
                2 * SETTLE_TICKS,
                () -> {
                    helper.assertTrue(egg.isLying() && egg.onGround(), "it does not lie on it");
                    GenomeGameTests.assertNear(
                            helper, egg.position().distanceTo(floor), 0, "way from its place");
                    helper.succeed();
                });
    }

    /** 0.79 blocks of shell do not fit between the pots. With one of them gone they do. */
    public static void aStandingEggInANarrowGapStaysStanding(GameTestHelper helper) {
        Vec3 gap = narrowGap(helper);
        PlacedEggEntity egg = standAt(helper, rexEgg(), gap, 0);
        helper.runAfterDelay(
                SETTLE_TICKS,
                () -> {
                    egg.push(cowBeside(helper, egg, new Vec3(0, 0, -1)));
                    assertStands(helper, egg);
                    helper.assertTrue(egg.getDeltaMovement().z > 0, "the push is lost");
                });
        helper.runAfterDelay(
                2 * SETTLE_TICKS,
                () -> {
                    assertStands(helper, egg);
                    assertCutsNothing(helper, egg);
                    helper.assertTrue(egg.getZ() > gap.z, "the push did not move the egg");
                    helper.setBlock(PAD, Blocks.AIR);
                    egg.push(cowBeside(helper, egg, new Vec3(0, 0, -1)));
                    helper.assertTrue(egg.isLying(), "the egg did not try again");
                    assertCutsNothing(helper, egg);
                    helper.succeed();
                });
    }

    /** Vanilla makes room for a grown box only after the first tick. */
    public static void anEggThatIsPushedInItsFirstTickTipsOnlyIntoAFreePlace(
            GameTestHelper helper) {
        PlacedEggEntity stuck = standAt(helper, rexEgg(), narrowGap(helper), 0);
        stuck.push(cowBeside(helper, stuck, new Vec3(0, 0, -1)));
        helper.assertValueEqual(stuck.tickCount, 0, "ticks of the egg in the gap");
        assertStands(helper, stuck);
        assertCutsNothing(helper, stuck);
        stuck.discard();
        helper.setBlock(PAD, Blocks.AIR);
        helper.setBlock(PAD.east(), Blocks.AIR);

        helper.setBlock(PAD.west(), Blocks.STONE);
        Vec3 wall = position(helper).add(-0.5, 0, 0);
        PlacedEggEntity egg = standAt(helper, rexEgg(), wall.add(0.3, 0, 0), 0);
        egg.push(cowBeside(helper, egg, new Vec3(0, 0, -1)));
        helper.assertValueEqual(egg.tickCount, 0, "ticks of the egg at the wall");
        helper.assertTrue(egg.isLying(), "the egg did not tip beside the wall");
        assertCutsNothing(helper, egg);
        GenomeGameTests.assertNear(helper, egg.getY(), wall.y, "height of the egg");
        GenomeGameTests.assertNear(
                helper, egg.getX() - wall.x, REX_EGG_LENGTH / 2, "way from the wall");
        helper.succeed();
    }

    /**
     * The place is too narrow for a lying Tyrannosaurus egg, and wide enough for a standing one.
     */
    public static void anEggIsNotPlacedWhereItCannotLie(GameTestHelper helper) {
        Vec3 gap = narrowGap(helper);
        helper.assertTrue(
                PlacedEggEntity.place(helper.getLevel(), gap, rexEgg()).isEmpty(),
                "a lying egg between the pots");
        helper.assertTrue(eggs(helper).isEmpty(), "a refused egg is in the world");
        assertStands(helper, standAt(helper, rexEgg(), gap, 0));
        helper.succeed();
    }

    /** An egg that rolled aside is the same after a load. */
    public static void saveAndLoadKeepLyingTipTimeYawAndRoll(GameTestHelper helper) {
        PlacedEggEntity egg =
                PlacedEggEntity.place(
                                helper.getLevel(),
                                position(helper),
                                editedEgg(),
                                UUID.randomUUID(),
                                37,
                                null)
                        .orElseThrow();
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS, () -> egg.push(cowBeside(helper, egg, new Vec3(-1, 0, 0))))
                .thenExecuteAfter(SETTLE_TICKS, () -> checkReloadedLyingEgg(helper, egg))
                .thenSucceed();
    }

    private static void checkReloadedLyingEgg(GameTestHelper helper, PlacedEggEntity egg) {
        CompoundTag tag = save(helper, egg);
        float roll = tag.getFloatOr("roll", 0);
        // It went east with its top at the yaw 37: that turns it back about its axis.
        helper.assertTrue(roll < -10, "the egg rolled " + roll);
        PlacedEggEntity loaded = reload(helper, egg, tag);
        helper.assertTrue(loaded.isLying(), "the loaded egg stands");
        helper.assertValueEqual(loaded.tipGameTime(), egg.tipGameTime(), "tip time");
        GenomeGameTests.assertNear(helper, loaded.getYRot(), 37, "yaw");
        helper.assertValueEqual(save(helper, loaded).getFloatOr("roll", 0), roll, "roll");
        assertBox(helper, loaded, RAPTOR_EGG_LENGTH, RAPTOR_EGG_THICKNESS);
    }

    /** The save of an egg from before it could lie has none of the three keys. */
    public static void anOldPlacedEggLoadsStanding(GameTestHelper helper) {
        PlacedEggEntity placed = sureEgg(helper);
        CompoundTag tag = save(helper, placed);
        for (String key : List.of("lying", "tip_game_time", "roll")) {
            helper.assertTrue(tag.contains(key), "no " + key + " in " + tag);
            tag.remove(key);
        }
        PlacedEggEntity old = reload(helper, placed, tag);
        helper.runAfterDelay(
                SETTLE_TICKS,
                () -> {
                    assertStands(helper, old);
                    helper.succeed();
                });
    }

    /** A creep below the resting speed shows the ticks in which the egg moves. */
    public static void anEggAtRestMovesOnlyInEachFourthTick(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        helper.runAfterDelay(
                SETTLE_TICKS,
                () -> {
                    helper.assertTrue(egg.onGround(), "the egg is not on the ground");
                    int moves = 0;
                    for (int tick = 0; tick < 12; tick++) {
                        double before = egg.getX();
                        egg.setDeltaMovement(0.003, 0, 0);
                        egg.tickCount++;
                        egg.tick();
                        if (egg.getX() != before) {
                            moves++;
                        }
                    }
                    helper.assertValueEqual(moves, 3, "moves of an egg at rest in 12 ticks");
                    helper.succeed();
                });
    }

    /** One egg has its middle 0.1 blocks beyond the edge of a block, the other 0.1 before it. */
    public static void aLyingEggFallsOffAnEdge(GameTestHelper helper) {
        BlockPos other = PAD.south(3);
        helper.setBlock(PAD, Blocks.STONE);
        helper.setBlock(other, Blocks.STONE);
        Vec3 top = position(helper).add(0.5, 1, 0);
        PlacedEggEntity falls =
                PlacedEggEntity.place(helper.getLevel(), top.add(0.1, 0, 0), editedEgg())
                        .orElseThrow();
        PlacedEggEntity stays =
                PlacedEggEntity.place(helper.getLevel(), top.add(-0.1, 0, 3), editedEgg())
                        .orElseThrow();
        Vec3 stayed = stays.position();
        helper.succeedWhen(() -> {
            assertHeight(helper, falls, 0);
            helper.assertTrue(falls.getX() > top.x, "the egg fell to the wrong side");
            helper.assertValueEqual(stays.position(), stayed, "place of the egg on the block");
        });
    }

    /**
     * A slab beside a full block and the lower step of stairs do not hold an egg on the upper
     * floor. One that lies across the gap between two chests stays there.
     */
    public static void aLyingEggFallsOffAStepOfHalfABlock(GameTestHelper helper) {
        helper.setBlock(PAD, Blocks.STONE);
        helper.setBlock(PAD.east(), Blocks.STONE_SLAB);
        helper.setBlock(
                PAD.south(3),
                Blocks.STONE_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.WEST));
        helper.setBlock(PAD.north(3), Blocks.CHEST);
        helper.setBlock(PAD.north(3).east(), Blocks.CHEST);
        Vec3 floor = position(helper);
        PlacedEggEntity besideSlab = layAt(helper, floor.add(0.55, 1, 0));
        PlacedEggEntity onStairs = layAt(helper, floor.add(0.05, 1, 3));
        PlacedEggEntity acrossGap = layAt(helper, floor.add(0.53, 14.0 / 16, -3));
        Vec3 stayed = acrossGap.position();
        helper.succeedWhen(() -> {
            assertHeight(helper, besideSlab, 0.5);
            assertHeight(helper, onStairs, 0.5);
            helper.assertValueEqual(acrossGap.position(), stayed, "place of the egg on the chests");
        });
    }

    private static PlacedEggEntity layAt(GameTestHelper helper, Vec3 place) {
        return PlacedEggEntity.place(helper.getLevel(), place, editedEgg()).orElseThrow();
    }

    /** After its tip a lying egg gives one animal with the edits of its genome. */
    public static void aLyingEggStillHatchesOneBaby(GameTestHelper helper) {
        PlacedEggEntity egg = sureEgg(helper);
        helper.assertTrue(egg.isLying(), "the egg stands");
        helper.runAfterDelay(
                LyingEgg.TIP_TICKS,
                () -> {
                    helper.assertValueEqual(egg.completeHatchNow(), HatchResult.HATCHED, "hatch");
                    checkEditedBaby(helper, onlyBaby(helper, egg));
                    helper.succeed();
                });
    }

    /**
     * Puts a flower pot into {@link #PAD} and into the block east of it. Returns the middle of the
     * 0.625 blocks between them, on the floor.
     */
    private static Vec3 narrowGap(GameTestHelper helper) {
        helper.setBlock(PAD, Blocks.FLOWER_POT);
        helper.setBlock(PAD.east(), Blocks.FLOWER_POT);
        return position(helper).add(0.5, 0, 0);
    }

    private static PlacedEggEntity standAt(
            GameTestHelper helper, ItemStack stack, Vec3 place, float yaw) {
        return standAt(helper, stack, place, yaw, UUID.randomUUID());
    }

    private static PlacedEggEntity standAt(
            GameTestHelper helper, ItemStack stack, Vec3 place, float yaw, UUID id) {
        return PlacedEggEntity.place(helper.getLevel(), place, stack, id, yaw, null, true)
                .orElseThrow();
    }

    /** A cow that is only there to push the egg once: it is not in the world. */
    private static Entity cowBeside(GameTestHelper helper, PlacedEggEntity egg, Vec3 side) {
        Entity cow = EntityTypes.COW.create(helper.getLevel(), EntitySpawnReason.EVENT);
        helper.assertTrue(cow != null, "could not create a cow");
        cow.snapTo(egg.position().add(side));
        return cow;
    }

    private static ItemStack rexEgg() {
        return eggOf(DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get()));
    }

    private static void assertStands(GameTestHelper helper, PlacedEggEntity egg) {
        helper.assertFalse(egg.isLying(), "the egg lies");
        helper.assertValueEqual(egg.tipGameTime(), 0L, "tip time of a standing egg");
        assertBox(helper, egg, 0.5, 0.8);
    }

    private static void assertBox(
            GameTestHelper helper, PlacedEggEntity egg, double width, double height) {
        AABB box = egg.getBoundingBox();
        GenomeGameTests.assertNear(helper, box.getXsize(), width, "width of the egg's box");
        GenomeGameTests.assertNear(helper, box.getYsize(), height, "height of the egg's box");
    }

    private static void assertCutsNothing(GameTestHelper helper, PlacedEggEntity egg) {
        // Two boxes that touch can overlap by a rounding error.
        helper.assertTrue(
                helper.getLevel().noCollision(egg, egg.getBoundingBox().deflate(1.0E-6)),
                "the box of the egg cuts a block at " + helper.relativeVec(egg.position()));
    }

    /** Requires the egg on the ground, this far above the floor of the arena. */
    private static void assertHeight(GameTestHelper helper, PlacedEggEntity egg, double height) {
        helper.assertTrue(egg.onGround(), "the egg is in the air");
        GenomeGameTests.assertNear(
                helper, egg.getY() - position(helper).y, height, "height of the egg");
    }

    private static Vec3 position(GameTestHelper helper) {
        return Vec3.atBottomCenterOf(helper.absolutePos(PAD));
    }

    private static ItemStack editedEgg() {
        DinoData genome = DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get());
        GenomeGameTests.editSpeed(genome);
        return eggOf(genome);
    }

    private static ItemStack trackedEgg(UUID drive) {
        return eggOf(DinoData.fromStack(editedEgg()).withSourceDrive(drive));
    }

    private static ItemStack eggOf(DinoData genome) {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(stack);
        return stack;
    }

    /** Marks the stack as the Eggs tab and a picked-up winner do, and returns it. */
    private static ItemStack sure(ItemStack stack) {
        stack.set(DataComponentInit.SURE_HATCH.get(), true);
        return stack;
    }

    private static PlacedEggEntity sureEgg(GameTestHelper helper) {
        return EggTestSupport.placeWithOutcome(helper, editedEgg(), true);
    }

    private static PlacedEggEntity placeAt(GameTestHelper helper, ItemStack stack, UUID id) {
        return PlacedEggEntity.place(helper.getLevel(), position(helper), stack, id).orElseThrow();
    }

    /** The save of an egg from before the roll moved to the placing: it holds no outcome. */
    private static CompoundTag oldSave(GameTestHelper helper, ItemStack stack, boolean hatches) {
        PlacedEggEntity placed = EggTestSupport.placeWithOutcome(helper, stack, true);
        CompoundTag tag = save(helper, placed);
        placed.discard();
        tag.remove("outcome");
        UUID id = EggTestSupport.idWithOutcome(helper.getLevel(), stack, hatches);
        tag.store("UUID", UUIDUtil.CODEC, id);
        return tag;
    }

    /** A shell that broke at its hatch in an old save. */
    private static PlacedEggEntity oldBroken(GameTestHelper helper, ItemStack stack) {
        CompoundTag tag = oldSave(helper, stack, false);
        tag.putBoolean("broken", true);
        return load(helper, tag);
    }

    private static List<PlacedEggEntity> eggs(GameTestHelper helper) {
        return helper.getEntities(EntityInit.PLACED_EGG.get());
    }

    private static List<Dinosaur> raptors(GameTestHelper helper) {
        return List.copyOf(helper.getEntities(EntityInit.VELOCIRAPTOR.get()));
    }

    private static Dinosaur onlyBaby(GameTestHelper helper, PlacedEggEntity egg) {
        helper.assertTrue(egg.isRemoved() && eggs(helper).isEmpty(), "egg left after hatch");
        var babies = raptors(helper);
        helper.assertValueEqual(babies.size(), 1, "hatched Velociraptors");
        Dinosaur baby = babies.getFirst();
        helper.assertValueEqual(baby.getUUID(), EggHatch.babyId(egg.getUUID()), "baby UUID");
        return baby;
    }

    private static void checkEditedBaby(GameTestHelper helper, Dinosaur baby) {
        helper.assertTrue(baby.isBaby() && baby.isDinoBaby(), "not a baby");
        helper.assertValueEqual(baby.getGrowthStage(), 1, "growth stage");
        GenomeGameTests.assertNear(
                helper,
                baby.getDinoData().getGeneValue(GeneInit.SPEED.get()),
                GenomeGameTests.SPEED_EDIT,
                "speed edit");
    }

    private static void assertIgnored(GameTestHelper helper, PlacedEggEntity egg) {
        helper.assertValueEqual(egg.completeHatchNow(), HatchResult.IGNORED, "repeat hatch");
    }

    private static void assertWaiting(GameTestHelper helper, PlacedEggEntity egg) {
        helper.assertValueEqual(eggs(helper), List.of(egg), "waiting egg");
        helper.assertTrue(!egg.isBroken() && raptors(helper).isEmpty(), "resolved too early");
    }

    /** The one egg in the arena lost its roll: a whole shell with no crack and no rock. */
    private static void assertLiesStill(GameTestHelper helper, PlacedEggEntity egg) {
        assertWaiting(helper, egg);
        helper.assertValueEqual(egg.outcome(), Outcome.NEVER, "outcome of a losing egg");
        var look = egg.lookStack().get(DataComponents.CUSTOM_MODEL_DATA);
        helper.assertTrue(
                look != null && look.floats().equals(List.of(0F)), "cracks on the egg: " + look);
        GenomeGameTests.assertNear(helper, egg.rockDegrees(0.5F), 0, "rock of a losing egg");
    }

    private static void waitForRetry(GameTestHelper helper, PlacedEggEntity egg) {
        SpeciesData species = SpeciesRegistry.get(EntityInit.VELOCIRAPTOR.get());
        DinoData expected =
                EggHatch.roll(
                                DinoData.fromStack(egg.getEgg()),
                                species,
                                egg.getUUID(),
                                EggOrigin.LAB)
                        .rolled();
        helper.runAfterDelay(RETRY_TICKS - 1, () -> assertWaiting(helper, egg));
        helper.runAfterDelay(
                RETRY_TICKS,
                () -> {
                    Dinosaur baby = onlyBaby(helper, egg);
                    helper.assertValueEqual(baby.getDinoData(), expected, "same roll on retry");
                    helper.succeed();
                });
    }

    private static TagValueOutput output(GameTestHelper helper) {
        return TagValueOutput.createWithContext(
                ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
    }

    private static CompoundTag save(GameTestHelper helper, PlacedEggEntity egg) {
        TagValueOutput out = output(helper);
        egg.saveWithoutId(out);
        return out.buildResult();
    }

    private static PlacedEggEntity dueAt(GameTestHelper helper, PlacedEggEntity egg, long due) {
        CompoundTag tag = save(helper, egg);
        tag.putLong("start_game_time", due - HATCH_TICKS);
        tag.putLong("hatch_game_time", due);
        return reload(helper, egg, tag);
    }

    private static PlacedEggEntity reload(
            GameTestHelper helper, PlacedEggEntity original, CompoundTag tag) {
        original.discard();
        PlacedEggEntity loaded = load(helper, tag);
        helper.assertValueEqual(loaded.getUUID(), original.getUUID(), "reloaded UUID");
        return loaded;
    }

    private static PlacedEggEntity load(GameTestHelper helper, CompoundTag tag) {
        ServerLevel level = helper.getLevel();
        Entity loaded =
                EntityType.loadEntityRecursive(
                        EntityInit.PLACED_EGG.get(),
                        tag,
                        level,
                        EntitySpawnReason.LOAD,
                        entity -> entity);
        helper.assertTrue(loaded instanceof PlacedEggEntity, "could not load " + tag);
        helper.assertTrue(level.addFreshEntity(loaded), "could not re-add egg");
        return (PlacedEggEntity) loaded;
    }

    private static void checkLedger(GameTestHelper helper, UUID id, int hatched, int failed) {
        DriveData drive = HatchLedger.of(helper.getLevel()).collect(DriveData.EMPTY.withId(id));
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        helper.assertValueEqual(drive.hatched(raptor), hatched, "hatches");
        helper.assertValueEqual(drive.failed(raptor), failed, "failed eggs");
    }

    private static void hit(GameTestHelper helper, PlacedEggEntity egg, GameType mode) {
        ServerLevel level = helper.getLevel();
        var source = level.damageSources().playerAttack(helper.makeMockPlayer(mode));
        helper.assertTrue(egg.hurtServer(level, source, 1) && egg.isRemoved(), "hit in " + mode);
        helper.assertTrue(!egg.hurtServer(level, source, 1), "removed egg accepted a hit");
    }

    private static ItemEntity onlyDrop(GameTestHelper helper) {
        var drops = helper.getEntities(EntityTypes.ITEM);
        helper.assertValueEqual(drops.size(), 1, "item entities");
        return drops.getFirst();
    }

    private static ItemEntity assertOneCrackedEgg(GameTestHelper helper) {
        ItemEntity entity = onlyDrop(helper);
        ItemStack drop = entity.getItem();
        helper.assertTrue(
                drop.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()) && drop.getCount() == 1,
                "wrong shell drop " + drop);
        return entity;
    }

    private static void assertDestroyed(GameTestHelper helper, PlacedEggEntity egg, UUID drive) {
        helper.assertTrue(egg.isRemoved(), "egg survived");
        assertIgnored(helper, egg);
        helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "egg dropped an item");
        checkLedger(helper, drive, 0, 0);
    }

    private static void checkLook(GameTestHelper helper, ItemStack stack, EggLook expected) {
        helper.assertTrue(stack.is(ItemInit.INCUBATED_EGG.get()), "wrong look item");
        helper.assertTrue(stack.get(DataComponentInit.DINO_DATA.get()) == null, "leaked genome");
        helper.assertValueEqual(
                stack.get(DataComponents.ITEM_MODEL), EggVisual.itemModel(expected), "egg model");
        helper.assertValueEqual(
                stack.get(DataComponents.CUSTOM_MODEL_DATA),
                EggVisual.modelData(expected),
                "egg model data");
    }
}
