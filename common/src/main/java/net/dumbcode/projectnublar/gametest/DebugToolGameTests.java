package net.dumbcode.projectnublar.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.DinoStatus;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecord.Result;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecords;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RoutePins;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.item.DebugStick;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.ActivityInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.world.FenceReports;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the Debug Stick (F2.1, F2.2), of the activities of the ladder that it names (F2.3),
 * of {@code /projectnublar debug spawn}, {@code watch}, {@code preset} (F2.1) and {@code route}
 * (F2.2), and of the {@code /data merge} line of the playtest checklist (F1.15). Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case. The
 * preset tests replace the species records in one tick and put them back, so each has an
 * environment of its own; the test with growth off needs {@code growth.enabled} at false for its
 * batch. The room tests need an open sky.
 *
 * <p>The tests of the path and the pins have an environment each, because they watch that no chunk
 * loads or fill the pins of the level.
 */
public final class DebugToolGameTests {
    private static final BlockPos MIDDLE = GrowthGameTests.MIDDLE;
    private static final BlockPos BESIDE = MIDDLE.east(6);

    /** Ticks in which a new animal has run its first tick and a growth pass. */
    private static final int SETTLE_TICKS = 12;

    private static final double SEARCH_BLOCKS = 10;
    private static final double SIZE_TOLERANCE = 1.0E-3;

    /** The heights of an average adult Dilophosaurus: 3.01 blocks times 1.1 and 1.0. */
    private static final double FEMALE_DILOPHOSAURUS = 3.311;

    private static final double MALE_DILOPHOSAURUS = 3.01;
    private static final double HEIGHT_TOLERANCE = 0.005;

    private static final int PLAYER_DISTANCE_BLOCKS = 2;
    private static final String VARIANT = "blue";

    /**
     * The start of the commands' translation keys. This package may not depend on the commands'
     * package, because that would close a new cycle (ArchitectureTest).
     */
    private static final String KEYS = "commands.projectnublar.debug.";

    /** Higher than an animal steps or jumps. */
    private static final int WALL_HEIGHT = 3;

    /** The line of the playtest checklist that makes the nearest Velociraptor hungry. */
    private static final String HUNGRY_LINE =
            "data merge entity @e[type=projectnublar:velociraptor,limit=1,sort=nearest]"
                    + " {hunger_bar:10f}";

    private static final String HUNGER_BAR_KEY = "hunger_bar";
    private static final long DAY_TICKS = 24_000;

    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** One block with walls round it. */
    private static final BlockPos WALLED_PLACE = new BlockPos(18, FLOOR_Y, 18);

    /** The searches of one tick in the environment of the test about the path budget. */
    private static final int PLACES = 4;

    /** The first and the last fence row of the pen: 9 by 9 floor cells lie inside. */
    private static final int PEN_FIRST = 7;

    private static final int PEN_LAST = 17;

    private DebugToolGameTests() {
        throw new AssertionError("No DebugToolGameTests instances");
    }

    // The Debug Stick.

    /**
     * The holder gets the status line and the info lines; a player on the same server nothing. Its
     * hunger bar is full, whatever the test writes into the bytes, and so is its band.
     */
    public static void theStickShowsNeedAndActivityToItsHolderOnly(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        setStatus(animal, UrgentNeed.HUNGER.id(), DinoActivity.FEED.id());
        ServerPlayer holder = player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
        ServerPlayer other = player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
        PlayerList online = helper.getLevel().getServer().getPlayerList();
        try {
            placeOnline(online, holder);
            placeOnline(online, other);
            // Fresh listeners: the first ones got the packets of the two log-ins.
            new KeepingListener(holder);
            new KeepingListener(other);

            useStick(holder, animal);
            helper.assertValueEqual(
                    messages(holder, true),
                    List.of(status("activity.feed", "need.hunger", "band.satisfied")),
                    "the lines above the holder's hotbar");
            List<Component> lines = messages(holder, false);
            helper.assertTrue(
                    !lines.isEmpty() && lines.getFirst().getString().contains("#" + animal.getId()),
                    "the holder's chat lines are " + lines);
            helper.assertValueEqual(sent(other), List.of(), "what the other player got");

            setStatus(animal, UrgentNeed.NONE.id(), (byte) 200);
            useStick(holder, animal);
            helper.assertValueEqual(
                    messages(holder, true).getLast(),
                    Component.translatable(
                            DebugStick.STATUS_KEY,
                            Component.translatable("debug.projectnublar.unknown", 200),
                            Component.translatable("debug.projectnublar.need.none")),
                    "the line for an activity byte of 200");
        } finally {
            leave(online, holder);
            leave(online, other);
        }
        helper.succeed();
    }

    /** In survival the stick tells an operator of level 2 all, and a player of level 0 nothing. */
    public static void aSurvivalPlayerWithNoPermissionGetsNothing(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        ServerPlayer survivor = player(helper, GameType.SURVIVAL, PermissionSet.NO_PERMISSIONS);
        ServerPlayer operator =
                player(helper, GameType.SURVIVAL, LevelBasedPermissionSet.GAMEMASTER);

        useStick(survivor, animal);
        useStick(operator, animal);

        helper.assertValueEqual(sent(survivor), List.of(), "what the survival player got");
        helper.assertValueEqual(messages(operator, true).size(), 1, "the operator's status lines");
        helper.assertTrue(
                !messages(operator, false).isEmpty(), "the operator got no info lines in chat");
        helper.succeed();
    }

    /**
     * The need with the lowest bar wins over another set flag, and the activity is the rung that
     * the brain runs: the tired animal rests, and no need of it is urgent. The animal's own server
     * ticks put both in the synced bytes that the stick shows.
     */
    public static void aThirstyRestingAnimalShowsThirstAndRest(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), 1);
        helper.assertValueEqual(DinoStatus.needOf(animal), UrgentNeed.NONE, "the first need");
        helper.assertValueEqual(animal.activity(), DinoActivity.IDLE, "the first activity");
        BabyGameTests.stopStrolls(animal);
        animal.setNoAi(false);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> LadderGameTests.setStamina(animal, 10))
                .thenWaitUntil(() -> helper.assertTrue(animal.isResting(), "it does not rest"))
                .thenExecute(() -> {
                    makeThirsty(animal);
                    // More than it has of water, so its rest is not the need that it shows.
                    LadderGameTests.setStamina(animal, 50);
                })
                // Its next tick puts the need in the byte.
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(
                                    DinoStatus.needOf(animal), UrgentNeed.THIRST, "the need");
                            helper.assertValueEqual(
                                    animal.activity(), DinoActivity.REST, "the activity");
                            ServerPlayer holder =
                                    player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
                            useStick(holder, animal);
                            helper.assertValueEqual(
                                    messages(holder, true),
                                    List.of(status("activity.rest", "need.thirst", "band.wants")),
                                    "the lines above the hotbar");
                        })
                .thenSucceed();
    }

    /**
     * Each of the ten activities of the ladder belongs to one constant, which gives it back. The
     * names of the five own ones carry the mod's namespace, so the "hunt" of another mod has no
     * constant, and a vanilla activity that is not on the ladder has none.
     */
    public static void eachLadderActivityHasExactlyOneConstantAndReadsBack(GameTestHelper helper) {
        Map<DinoActivity, Activity> ladder = new EnumMap<>(DinoActivity.class);
        ladder.put(DinoActivity.CORE, Activity.CORE);
        ladder.put(DinoActivity.AVOID, Activity.AVOID);
        ladder.put(DinoActivity.FIGHT, Activity.FIGHT);
        ladder.put(DinoActivity.HUNT, ActivityInit.HUNT.get());
        ladder.put(DinoActivity.FEED, ActivityInit.FEED.get());
        ladder.put(DinoActivity.REST, Activity.REST);
        ladder.put(DinoActivity.HERD_TRAVEL, ActivityInit.HERD_TRAVEL.get());
        ladder.put(DinoActivity.BREED, ActivityInit.BREED.get());
        ladder.put(DinoActivity.SOCIAL, ActivityInit.SOCIAL.get());
        ladder.put(DinoActivity.IDLE, Activity.IDLE);
        helper.assertValueEqual(ladder.size(), DinoActivity.values().length, "the activities");

        ladder.forEach((constant, activity) -> {
            helper.assertTrue(
                    DinoActivity.of(activity) == constant,
                    activity + " reads as " + DinoActivity.of(activity) + ", not " + constant);
            helper.assertValueEqual(constant.activity(), activity, "the activity of " + constant);
        });
        helper.assertValueEqual(
                ladder.values().stream().map(Activity::getName).toList(),
                List.of(
                        "core",
                        "avoid",
                        "fight",
                        "projectnublar:hunt",
                        "projectnublar:feed",
                        "rest",
                        "projectnublar:herd_travel",
                        "projectnublar:breed",
                        "projectnublar:social",
                        "idle"),
                "the names of the activities");
        for (Activity strange : List.of(new Activity("hunt"), Activity.PANIC)) {
            helper.assertTrue(
                    DinoActivity.of(strange) == null,
                    strange + " reads as " + DinoActivity.of(strange));
        }
        helper.succeed();
    }

    /** It is hungry too, and less than it is thirsty. */
    private static void makeThirsty(Dinosaur animal) {
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
        DinoNeedsUtils.setCurrentHunger(animal, 0.6F * DinoNeedsUtils.getMaxHunger(animal));
        DinoNeedsUtils.setCurrentThirst(animal, 0.3F * DinoNeedsUtils.getMaxThirst(animal));
    }

    private static void setStatus(Dinosaur animal, byte need, byte activity) {
        animal.getEntityData().set(Dinosaur.URGENT_NEED, need);
        animal.getEntityData().set(Dinosaur.ACTIVITY, activity);
    }

    private static Component status(String activity, String need, String band) {
        return Component.translatable(
                "debug.projectnublar.status",
                Component.translatable("debug.projectnublar." + activity),
                Component.translatable(
                        "debug.projectnublar.status.need",
                        Component.translatable("debug.projectnublar." + need),
                        Component.translatable("debug.projectnublar." + band)));
    }

    static void useStick(ServerPlayer player, Dinosaur animal) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.DEV_STICK.get()));
        player.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    private static void assertIsPast(GameTestHelper helper, Dinosaur animal, int x) {
        double now = LandPathGameTests.relative(helper, animal).x;
        helper.assertTrue(now > x, "the animal is at " + now + " and not past " + x);
    }

    /** The way goes to the wall, 2 blocks before the place that was asked for. */
    public static void thePathLineShowsTheRealEndBesideTheAskedTarget(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        BlockPos start = WALLED_PLACE.west(8);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), start, 1);
        ServerPlayer holder = player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            LandPathGameTests.findPath(helper, animal, WALLED_PLACE);
                            helper.assertValueEqual(
                                    infoLine(helper, holder, animal, "path"),
                                    List.of(
                                            0,
                                            7,
                                            false,
                                            false,
                                            textOf(helper, WALLED_PLACE.west(2)),
                                            textOf(helper, WALLED_PLACE),
                                            "2.0"),
                                    "the numbers of the path line");
                        })
                .thenSucceed();
    }

    /**
     * An arrival over a slant way and one up a step cut no corner. Then the body stands beside a
     * place, past it, and goes on: a cut corner. Last a path makes a detour of 3 blocks on open
     * ground, and the straight way leaves its corner out. A walk that ends before the corner cuts
     * none. The next one passes it, and from then on the line shows it for 200 ticks.
     */
    public static void aCutCornerIsShownFor200Ticks(GameTestHelper helper) {
        BlockPos first = new BlockPos(6, FLOOR_Y, 6);
        for (BlockPos pos : BlockPos.betweenClosed(11, FLOOR_Y, 8, 13, FLOOR_Y, 10)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        BlockPos passed = new BlockPos(5, FLOOR_Y, 16);
        helper.setBlock(passed.east(2), Blocks.STONE);
        BlockPos from = new BlockPos(5, FLOOR_Y, 20);
        BlockPos corner = from.offset(3, 0, -3);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), first, 1);
        ServerPlayer holder = player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
        SearchControl walk = SearchControl.of(animal);
        ChunkLoadWatch.guard(helper);
        long[] cutAt = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> LandPathGameTests.findPath(helper, animal, first.offset(3, 0, 3)))
                .thenWaitUntil(() -> assertStands(helper, animal))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            infoLine(helper, holder, animal, "no_cut_corner"),
                            List.of(),
                            "the line after a slant way");
                    LandPathGameTests.findPath(helper, animal, new BlockPos(13, FLOOR_Y + 1, 9));
                })
                .thenWaitUntil(() -> assertStands(helper, animal))
                // On its curve to the step it can go past a place of the path.
                .thenWaitUntil(() -> helper.assertTrue(walk.lastCutCorner() == null, "too early"))
                .thenExecute(() -> {
                    infoLine(helper, holder, animal, "no_cut_corner");
                    Vec3 beside = Vec3.atBottomCenterOf(helper.absolutePos(passed));
                    animal.snapTo(beside.add(0.3, 0, 0.5), Direction.EAST.toYRot(), 0);
                    walkOn(helper, animal, passed.north(), passed, passed.offset(2, 1, 0));
                })
                .thenWaitUntil(() -> assertCut(helper, walk))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            infoLine(helper, holder, animal, "cut_corner"),
                            List.of(textOf(helper, passed), 0),
                            "the place that the body went past");
                })
                .thenWaitUntil(() -> helper.assertTrue(walk.lastCutCorner() == null, "too early"))
                .thenExecute(() -> {
                    placeEastward(helper, animal, from);
                    walkOn(helper, animal, from, corner, from.east(8));
                })
                .thenWaitUntil(() -> assertIsPast(helper, animal, 6))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            animal.getNavigation().getPath().getNextNodeIndex(),
                            1,
                            "the corner that it has not passed");
                    infoLine(helper, holder, animal, "no_cut_corner");
                    animal.getNavigation().stop();
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            infoLine(helper, holder, animal, "no_cut_corner");
                            placeEastward(helper, animal, from);
                            walkOn(helper, animal, from, corner, from.east(8));
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                helper.absolutePos(corner).equals(walk.lastCutCorner()),
                                "the last corner is at " + walk.lastCutCorner()))
                .thenExecute(() -> cutAt[0] = helper.getTick())
                .thenExecuteAfter(
                        150,
                        () ->
                                helper.assertValueEqual(
                                        infoLine(helper, holder, animal, "cut_corner"),
                                        List.of(textOf(helper, corner), 150),
                                        "the corner of the detour"))
                .thenWaitUntil(() -> helper.assertTrue(walk.lastCutCorner() == null, "too early"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            helper.getTick() - cutAt[0], 201L, "the first tick without the line");
                    infoLine(helper, holder, animal, "no_cut_corner");
                    animal.discard();
                })
                .thenSucceed();
    }

    private static void placeEastward(GameTestHelper helper, Dinosaur animal, BlockPos place) {
        Vec3 middle = Vec3.atBottomCenterOf(helper.absolutePos(place));
        animal.snapTo(middle, Direction.EAST.toYRot(), 0);
    }

    /** Sends an animal along the places of a path that no search made. */
    private static void walkOn(GameTestHelper helper, Dinosaur animal, BlockPos... places) {
        List<Node> nodes = new ArrayList<>();
        for (BlockPos place : places) {
            BlockPos at = helper.absolutePos(place);
            nodes.add(new Node(at.getX(), at.getY(), at.getZ()));
        }
        BlockPos end = nodes.getLast().asBlockPos();
        animal.getNavigation().stop();
        animal.getNavigation().moveTo(new Path(nodes, end, true), 1);
    }

    private static void assertStands(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(animal.getNavigation().isDone(), "the animal still walks");
    }

    private static void assertCut(GameTestHelper helper, SearchControl walk) {
        helper.assertTrue(walk.lastCutCorner() != null, "no corner is cut");
    }

    /**
     * The cells are 9 by 9, and the line is 50 ticks old. A report of a fence makes the measure out
     * of date in the next tick. Then the test sets the two other ends of a measure.
     */
    public static void theRoomLineReadsEnclosedWithItsFloorCells(GameTestHelper helper) {
        buildPen(helper);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), MIDDLE, 1);
        ServerPlayer holder = player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                RoomRecords.recordFor(animal) != null, "the pen is not measured"))
                .thenExecuteAfter(
                        50,
                        () -> {
                            assertRoom(helper, holder, animal, "room", "enclosed", 1);
                            FenceReports.report(
                                    helper.getLevel(),
                                    helper.absolutePos(new BlockPos(PEN_FIRST, FLOOR_Y, 12)));
                        })
                .thenExecuteAfter(
                        1, () -> assertRoom(helper, holder, animal, "room.stale", "enclosed", 2))
                .thenExecute(() -> {
                    RoomRecords.setForTest(animal, Result.OPEN);
                    assertRoom(helper, holder, animal, "room", "cap_reached", 3);
                    RoomRecords.setForTest(animal, Result.UNKNOWN);
                    assertRoom(helper, holder, animal, "room", "unavailable", 4);
                    animal.discard();
                })
                .thenSucceed();
    }

    private static void buildPen(GameTestHelper helper) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        PEN_FIRST, FLOOR_Y, PEN_FIRST, PEN_LAST, FLOOR_Y, PEN_LAST)) {
            if (isOnEdge(pos.getX()) || isOnEdge(pos.getZ())) {
                helper.setBlock(pos, Blocks.OAK_FENCE);
            }
        }
    }

    private static boolean isOnEdge(int at) {
        return at == PEN_FIRST || at == PEN_LAST;
    }

    /** The test sees the measure in the tick of its end or in the next one. */
    private static void assertRoom(
            GameTestHelper helper,
            ServerPlayer holder,
            Dinosaur animal,
            String key,
            String end,
            int version) {
        List<Object> line = infoLine(helper, holder, animal, key);
        helper.assertValueEqual(
                line.subList(0, 4),
                List.of(
                        Component.translatable("debug.projectnublar.room." + end),
                        "81",
                        "81",
                        version),
                "how the measure ended, its floor, its cells and its version");
        helper.assertTrue(
                List.of("50", "51", "52").contains(line.get(4)),
                "the age of the measure is " + line.get(4));
    }

    /** The first click asks for one measure of the ground, and the next nineteen ask for none. */
    public static void beforeTheFirstFillTwentyClicksQueueOneFill(GameTestHelper helper) {
        buildPen(helper);
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 1);
        helper.assertValueEqual(
                RoomRecords.queuedMeasures(animal), 0, "the measures before the first click");
        ServerPlayer holder = player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
        for (int click = 0; click < 20; click++) {
            helper.assertValueEqual(
                    infoLine(helper, holder, animal, "room.none"), List.of(), "the line");
            helper.assertValueEqual(
                    RoomRecords.queuedMeasures(animal), 1, "the measures after click " + click);
        }
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                RoomRecords.peek(animal) != null, "the pen is not measured"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            infoLine(helper, holder, animal, "room").get(3),
                            1,
                            "the version of the ground");
                    helper.assertValueEqual(
                            RoomRecords.queuedMeasures(animal), 0, "the measures after that click");
                    animal.discard();
                })
                .thenSucceed();
    }

    /** Uses the stick and returns the arguments of its one info line with a key. */
    private static List<Object> infoLine(
            GameTestHelper helper, ServerPlayer holder, Dinosaur animal, String key) {
        sent(holder).clear();
        useStick(holder, animal);
        for (Component line : messages(holder, false)) {
            if (line.getContents() instanceof TranslatableContents text
                    && text.getKey().equals("debug.projectnublar." + key)) {
                return List.of(text.getArgs());
            }
        }
        throw helper.assertionException(
                Component.literal("no line " + key + " in " + messages(holder, false)));
    }

    private static String textOf(GameTestHelper helper, BlockPos place) {
        return helper.absolutePos(place).toShortString();
    }

    /** Builds a wall on the 8 blocks round a place. */
    private static void wallIn(GameTestHelper helper, BlockPos middle) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        middle.offset(-1, 0, -1), middle.offset(1, WALL_HEIGHT - 1, 1))) {
            if (pos.getX() != middle.getX() || pos.getZ() != middle.getZ()) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
    }

    // debug route.

    /**
     * All asks run in one tick, while the animal is on its way to another place. A stone pillar on
     * the 7th place of the straight route changes it there or before.
     */
    public static void theRouteCommandComparesTwoAsksAndChangesNoPath(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        BlockPos start = new BlockPos(4, FLOOR_Y, 12);
        BlockPos goal = start.east(12);
        BlockPos ownGoal = new BlockPos(8, FLOOR_Y, 4);
        RouteScene scene = RouteScene.make(helper, start);
        Dinosaur animal = scene.animal();
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path walk = LandPathGameTests.findPath(helper, animal, ownGoal);
                            int next = walk.getNextNodeIndex();

                            scene.assertAnswers(
                                    pin(helper, goal), "pin", "reaches", "exit.reached");
                            helper.assertValueEqual(
                                    List.of(scene.answer("reaches").getArgs()),
                                    List.of(13, textOf(helper, goal)),
                                    "the nodes and the end of the route");
                            scene.assertAnswers("again", "reaches", "exit.reached", "same");
                            assertDiffersLater(scene, start);
                            scene.assertAnswers(
                                    pin(helper, goal), "pin", "reaches", "exit.reached");

                            for (int y = 0; y < WALL_HEIGHT; y++) {
                                helper.setBlock(start.offset(6, y, 0), Blocks.STONE);
                            }
                            scene.assertAnswers("again", "reaches", "exit.reached", "differs");
                            int differsAt = (int) scene.answer("differs").getArgs()[0];
                            helper.assertTrue(
                                    differsAt >= 2 && differsAt <= 7,
                                    "the route differs from node " + differsAt);

                            helper.assertTrue(
                                    animal.getNavigation().getPath() == walk
                                            && walk.getNextNodeIndex() == next
                                            && !walk.isDone(),
                                    "the animal has another path");
                            helper.assertTrue(
                                    helper.absolutePos(ownGoal)
                                            .equals(animal.getNavigation().getTargetPos()),
                                    "its next plan goes elsewhere");
                            helper.assertValueEqual(
                                    SearchControl.of(animal).lastResult(),
                                    SearchResult.PATH,
                                    "how its own request ended");
                            helper.assertValueEqual(
                                    searchesOf(animal), 1L, "the counted searches of the animal");

                            // A walk in the tick of a route with no way: its search still runs.
                            scene.assertAnswers(pin(helper, WALLED_PLACE), "pin", "ends", "exit.*");
                            LandPathGameTests.findPath(helper, animal, ownGoal);

                            scene.assertRefusals();
                            scene.assertAnswers(
                                    pin(helper, ownGoal), "pin", "reaches", "exit.reached");
                        })
                .thenWaitUntil(() -> assertStands(helper, animal))
                .thenExecuteAfter(
                        1,
                        () -> {
                            // It came to the pin on its own way.
                            scene.lookAtAnimal();
                            scene.assertAnswers("again", "no_pin");
                            scene.assertAnswers(
                                    pin(helper, goal), "pin", "reaches", "exit.reached");
                            scene.assertAnswers("clear", "clear");
                            scene.assertAnswers("clear", "no_pin");
                            scene.assertAnswers(
                                    pin(helper, goal), "pin", "reaches", "exit.reached");
                            animal.discard();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    RoutePins.placeOf(animal) == null, "the pin of a gone animal");
                        })
                .thenSucceed();
    }

    /** A look decides, as the answer without an animal says: the watched animal does not count. */
    public static void theRouteCommandTakesTheAnimalInSightAndNotTheWatchedOne(
            GameTestHelper helper) {
        BlockPos start = new BlockPos(4, FLOOR_Y, 12);
        RouteScene scene = RouteScene.make(helper, start);
        Dinosaur watched =
                GrowthGameTests.spawn(
                        helper, EntityInit.VELOCIRAPTOR.get(), start.offset(16, 0, 8), 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            run(helper, scene.source(), "watch " + watched.getUUID());
                            scene.assertAnswers(
                                    pin(helper, start.east(12)), "pin", "reaches", "exit.reached");
                            helper.assertTrue(
                                    RoutePins.placeOf(watched) == null,
                                    "the watched one has a pin");
                            helper.assertTrue(
                                    RoutePins.placeOf(scene.animal()) != null, "it has no pin");
                            scene.assertRefusals();
                            run(helper, scene.source(), "watch clear");
                            scene.animal().discard();
                            watched.discard();
                        })
                .thenSucceed();
    }

    /** The land of the pin is not loaded any more. The last route stays for the next ask. */
    public static void anAskForAPinOnLandThatIsNotLoadedKeepsTheLastRoute(GameTestHelper helper) {
        BlockPos start = new BlockPos(4, FLOOR_Y, 12);
        RouteScene scene = RouteScene.make(helper, start);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Node node = new Node(0, 0, 0);
                            RouteReport last =
                                    RouteReport.of(
                                            new Path(List.of(node), BlockPos.ZERO, true), 1, 1);
                            RoutePins.pin(
                                    scene.animal(), helper.absolutePos(start).offset(10_000, 0, 0));
                            RoutePins.keep(scene.animal(), last);

                            scene.run(scene.source(), "again");

                            helper.assertTrue(
                                    scene.output()
                                            .messages
                                            .toString()
                                            .contains("argument.pos.unloaded"),
                                    "the answer is " + scene.output().messages);
                            helper.assertTrue(
                                    RoutePins.keep(scene.animal(), last) == last,
                                    "the last route is gone");
                            scene.animal().discard();
                        })
                .thenSucceed();
    }

    /** Both searches are short. The one that comes to deep water may look at more places. */
    public static void theRouteCommandNamesTheLimitOfASearchThatSwims(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, 8, 14, 1, 22, 4);
        BlockPos start = new BlockPos(5, FLOOR_Y, 12);
        RouteScene scene = RouteScene.make(helper, start);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            int onLand = limitOfAsk(scene, start.north(3));
                            int inWater = limitOfAsk(scene, new BlockPos(9, FLOOR_Y - 1, 12));
                            helper.assertTrue(
                                    inWater > onLand,
                                    "the limit is " + inWater + " with water and " + onLand);
                            lake.end(scene.animal());
                        })
                .thenSucceed();
    }

    /** Asks for a route and returns the most places at which its search may look. */
    private static int limitOfAsk(RouteScene scene, BlockPos goal) {
        scene.assertAnswers(pin(scene.helper(), goal), "pin", "*", "exit.*");
        return (int) scene.contentsOf(scene.output().messages.getLast()).getArgs()[1];
    }

    /** The two routes have the first 24 places in common, and 29 and 30 places. */
    private static void assertDiffersLater(RouteScene scene, BlockPos start) {
        GameTestHelper helper = scene.helper();
        scene.assertAnswers(pin(helper, start.east(28)), "pin", "reaches", "exit.reached");
        List<Node> before = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            BlockPos place = helper.absolutePos(start.offset(i, 0, i < 25 ? 0 : 1));
            before.add(new Node(place.getX(), place.getY(), place.getZ()));
        }
        Path other = new Path(before, before.getLast().asBlockPos(), true);
        RoutePins.keep(scene.animal(), RouteReport.of(other, 1, 1));
        scene.assertAnswers("again", "reaches", "exit.reached", "differs_later");
        helper.assertValueEqual(
                List.of(scene.answer("differs_later").getArgs()),
                List.of(24, 29, 30),
                "the numbers of the answer");
    }

    /**
     * The middle of a wide body stands up to 3 blocks beside the place to which it was sent when it
     * comes from the east or the south.
     */
    public static void aWideAnimalThatComesFromTheEastOrTheSouthDropsItsPin(GameTestHelper helper) {
        BlockPos west = new BlockPos(4, FLOOR_Y, 4);
        BlockPos north = new BlockPos(18, FLOOR_Y, 9);
        Dinosaur fromEast =
                LandPathGameTests.walker(helper, EntityInit.TRICERATOPS.get(), west.east(8), 1);
        Dinosaur fromSouth =
                LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), north.south(9), 1);
        fromEast.snapTo(fromEast.position(), Direction.WEST.toYRot(), 0);
        fromSouth.snapTo(fromSouth.position(), Direction.NORTH.toYRot(), 0);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            RoutePins.pin(fromEast, helper.absolutePos(west));
                            RoutePins.pin(fromSouth, helper.absolutePos(north));
                            LandPathGameTests.findPath(helper, fromEast, west);
                            LandPathGameTests.findPath(helper, fromSouth, north);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    RoutePins.placeOf(fromEast) != null, "a pin went at once");
                            helper.assertTrue(
                                    RoutePins.placeOf(fromSouth) != null, "a pin went at once");
                        })
                .thenWaitUntil(() -> {
                    assertStands(helper, fromEast);
                    assertStands(helper, fromSouth);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    RoutePins.placeOf(fromEast) == null, "the Triceratops");
                            helper.assertTrue(
                                    RoutePins.placeOf(fromSouth) == null, "the Brachiosaurus");
                            fromEast.discard();
                            fromSouth.discard();
                        })
                .thenSucceed();
    }

    private static String pin(GameTestHelper helper, BlockPos place) {
        BlockPos at = helper.absolutePos(place);
        return "pin " + at.getX() + " " + at.getY() + " " + at.getZ();
    }

    private static long searchesOf(Dinosaur animal) {
        return SearchCount.searches().stream()
                .filter(search -> search.animal().equals(animal.getUUID()))
                .count();
    }

    /** A new pin of the same animal takes no second place, and it is the newest one then. */
    public static void aSeventeenthPinDropsTheOldest(GameTestHelper helper) {
        BlockPos place = helper.absolutePos(new BlockPos(22, FLOOR_Y, 22));
        List<Dinosaur> animals = new ArrayList<>();
        for (int i = 0; i < 17; i++) {
            BlockPos at = new BlockPos(2 + 3 * (i % 6), FLOOR_Y, 2 + 3 * (i / 6));
            animals.add(GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), at, 1));
        }
        animals.subList(0, 16).forEach(animal -> RoutePins.pin(animal, place));
        RoutePins.pin(animals.getFirst(), place.north());
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertPins(helper, animals.subList(0, 16), -1);
                            RoutePins.pin(animals.getLast(), place);
                            assertPins(helper, animals, 1);
                        })
                .thenSucceed();
    }

    /** Checks that each animal has a pin but the one with a number. */
    private static void assertPins(GameTestHelper helper, List<Dinosaur> animals, int without) {
        for (int i = 0; i < animals.size(); i++) {
            helper.assertValueEqual(
                    RoutePins.placeOf(animals.get(i)) == null,
                    i == without,
                    "animal " + i + " has no pin");
        }
    }

    /**
     * Four searches run in a tick here. When four other animals had theirs, the command gets none.
     * It stands in no line, so in the next tick four others get theirs again. An ask that runs
     * takes one of the places.
     */
    public static void withAFullBudgetTheCommandSaysSoAndQueuesNothing(GameTestHelper helper) {
        BlockPos start = new BlockPos(4, FLOOR_Y, 12);
        BlockPos goal = start.east(12);
        RouteScene scene = RouteScene.make(helper, start);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertValueEqual(admitted(helper, PLACES), PLACES, "the others");
                            scene.assertAnswers(pin(helper, goal), "pin", "budget");
                            scene.assertAnswers("again", "budget");
                        })
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertValueEqual(
                                        admitted(helper, PLACES), PLACES, "the others after it"))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(admitted(helper, 3), 3, "three others");
                            scene.assertAnswers("again", "reaches", "exit.reached");
                            scene.assertAnswers("again", "budget");
                            scene.animal().discard();
                        })
                .thenSucceed();
    }

    /**
     * The time of a frozen game stands still, so the places that others took never come back. The
     * test holds the time only inside of one tick, so nothing else is frozen.
     */
    public static void theRouteCommandWorksWhileTheGameIsFrozen(GameTestHelper helper) {
        BlockPos start = new BlockPos(4, FLOOR_Y, 12);
        RouteScene scene = RouteScene.make(helper, start);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertValueEqual(admitted(helper, PLACES), PLACES, "the others");
                            setFrozen(helper, true);
                            try {
                                scene.assertAnswers(
                                        pin(helper, start.east(12)),
                                        "pin",
                                        "reaches",
                                        "exit.reached");
                                for (int i = 0; i <= PLACES; i++) {
                                    scene.assertAnswers("again", "reaches", "exit.reached", "same");
                                }
                            } finally {
                                setFrozen(helper, false);
                            }
                            scene.assertAnswers("again", "budget");
                            scene.animal().discard();
                        })
                .thenSucceed();
    }

    private static void setFrozen(GameTestHelper helper, boolean isFrozen) {
        TickRateManager ticks = helper.getLevel().tickRateManager();
        ticks.setFrozen(isFrozen);
        // The game takes it over at the start of the next tick.
        ticks.tick();
    }

    /** Asks for so many searches, each for an animal of its own, and returns how many may run. */
    private static int admitted(GameTestHelper helper, int askers) {
        SearchAdmission gate = SearchAdmission.of(helper.getLevel(), PLACES);
        int admitted = 0;
        for (int i = 0; i < askers; i++) {
            UUID stranger = UUID.randomUUID();
            admitted += gate.admit(stranger, helper.getLevel().getGameTime()) ? 1 : 0;
            gate.withdraw(stranger);
        }
        return admitted;
    }

    // debug spawn.

    /**
     * One adult of each gender with the tag's gene and nothing rolled; the inventory stays. A
     * piebald animal has the patches that its skin needs, the same ones for each command.
     */
    public static void spawnMakesOneAdultWithTheGenesOfTheTag(GameTestHelper helper) {
        ServerPlayer operator = MachineFrameworkGameTests.makeMenuPlayer(helper, MIDDLE);
        CommandSourceStack source = source(helper, MIDDLE).withEntity(operator);

        Dinosaur male = spawn(helper, source, "velociraptor male genome {genes:{speed:10}}");
        checkKnownAdult(helper, male);
        helper.assertTrue(male.isMale(), "the male is a female");
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            checkKnownAdult(helper, male);
                            male.discard();
                            Dinosaur female =
                                    spawn(
                                            helper,
                                            source,
                                            "velociraptor female genome {genes:{speed:10}}");
                            checkKnownAdult(helper, female);
                            helper.assertValueEqual(
                                    female.getDinoGender(), 1.0, "the female's gender gene");
                            helper.assertTrue(
                                    operator.getInventory().isEmpty(),
                                    "the command gave the operator an item");
                            female.discard();
                            checkPiebaldAdults(helper, source);
                        })
                .thenSucceed();
    }

    private static void checkPiebaldAdults(GameTestHelper helper, CommandSourceStack source) {
        String command =
                "velociraptor female genome"
                        + " {pigment:{cells:{first:\"piebald\",second:\"piebald\"}}}";
        Dinosaur piebald = spawn(helper, source, command);
        CloneVariation known = piebald.getDinoData().variation();
        PigmentLook.HalfLook look = known.pigmentLook().main();
        helper.assertTrue(
                look.piebald().isPresent()
                        && look.piebald().orElseThrow().seeds() > 0
                        && look.piebald().orElseThrow().coverage() > 0,
                "a piebald animal with no patches: " + look);
        helper.assertTrue(look.strength() > 0, "a piebald animal with no strength");
        piebald.discard();

        Dinosaur second = spawn(helper, source, command);
        helper.assertValueEqual(
                second.getDinoData().variation(), known, "the values of a second animal");
        second.discard();
    }

    private static void checkKnownAdult(GameTestHelper helper, Dinosaur animal) {
        helper.assertValueEqual(
                animal.getType(), EntityInit.VELOCIRAPTOR.get(), "the animal's species");
        helper.assertValueEqual(animal.getGrowthFraction(), 1.0, "the growth fraction");
        helper.assertValueEqual(
                animal.getDinoData().getAdvancedGenes().get(GeneInit.SPEED.get()),
                10.0,
                "the speed gene");
        // Each adult can get vitiligo in a growth pass. The command itself rolls nothing.
        helper.assertValueEqual(
                VitiligoGameTests.withoutVitiligo(animal.getDinoData().variation()),
                CloneVariation.EMPTY,
                "the rolled values");
        helper.assertValueEqual(animal.riskBehaviour(), RiskBehaviour.NONE, "the risk behaviour");
        GrowthGameTests.assertNear(
                helper, animal.bodyBox().height(), 2.1, SIZE_TOLERANCE, "the box height");
    }

    /** With {@code growth.enabled} off the animal is an adult too, and stays one. */
    public static void spawnWithGrowthOffIsStillAnAdult(GameTestHelper helper) {
        helper.assertTrue(!NublarConfig.species().growthEnabled(), "growth is on in this batch");
        Dinosaur animal = spawn(helper, source(helper, MIDDLE), "velociraptor");
        helper.assertValueEqual(animal.getGrowthFraction(), 1.0, "the growth fraction");
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    animal.getGrowthFraction(), 1.0, "the later fraction");
                            helper.assertTrue(animal.isAdult(), "the animal is not adult");
                        })
                .thenSucceed();
    }

    /** Level 0, then each fault of a tag: an error that names the field, and no animal. */
    public static void eachBadTagGivesNoEntityAndNamesItsField(GameTestHelper helper) {
        CommandSourceStack source = source(helper, MIDDLE);
        refusal(helper, source.withPermission(PermissionSet.NO_PERMISSIONS), "velociraptor");
        // Not even a tag: the game's own error.
        refusal(helper, source, "velociraptor genome {genes:");

        for (BadTag bad : badTags()) {
            Component message = refusal(helper, source, "velociraptor genome " + bad.tag());
            helper.assertTrue(
                    message.getContents() instanceof TranslatableContents text
                            && text.getKey().equals(KEYS + "spawn." + bad.key())
                            && text.getArgs()[0].equals(bad.field()),
                    "the answer to " + bad + " is " + message);
        }
        helper.assertValueEqual(animalsAt(helper, MIDDLE), List.of(), "the animals");
        helper.succeed();
    }

    private static List<BadTag> badTags() {
        String genes =
                IntStream.range(0, 65)
                        .mapToObj(i -> "g" + i + ":1")
                        .collect(Collectors.joining(","));
        String donors =
                IntStream.range(0, 17)
                        .mapToObj(i -> "e" + i + ":{type:\"minecraft:cow\",percentage:1}")
                        .collect(Collectors.joining(","));
        return List.of(
                new BadTag("{genes:{speed:fast}}", "unreadable", "genes"),
                new BadTag(
                        "{genes:{speed:10,no_such_gene:1}}", "unknown_gene", "genes.no_such_gene"),
                new BadTag("{genes:{speed:31}}", "out_of_range", "genes.speed"),
                new BadTag("{genes:{speed:-31}}", "out_of_range", "genes.speed"),
                new BadTag("{baseDino:\"projectnublar:triceratops\"}", "other_species", "baseDino"),
                new BadTag("{incubationProgress:0.5}", "incubating", "incubationProgress"),
                new BadTag("{incubationTimeLeft:20}", "incubating", "incubationTimeLeft"),
                new BadTag("{genes:{" + genes + "}}", "too_many", "genes"),
                new BadTag(
                        "{entityPercentages:{" + donors + "}}", "too_many", "entityPercentages"));
    }

    /**
     * A pigment condition under the gene of another one, under a gene that does not exist or under
     * no gene gives an error that names the right gene, and no animal.
     */
    public static void aPigmentConditionUnderTheWrongGeneIsRefused(GameTestHelper helper) {
        assertWrongGene(helper, "cells:{first:\"melanistic\"}", "melanistic", "dark");
        assertWrongGene(helper, "dark:{first:\"albino\",second:\"piebald\"}", "piebald", "cells");
        assertWrongGene(helper, "skin:{first:\"xanthic\"}", "xanthic", "yellow");
        assertWrongGene(helper, "first:\"melanistic\",second:\"melanistic\"", "melanistic", "dark");
        helper.succeed();
    }

    private static void assertWrongGene(
            GameTestHelper helper, String pigment, String condition, String gene) {
        Component message =
                refusal(
                        helper,
                        source(helper, MIDDLE),
                        "velociraptor male genome {pigment:{" + pigment + "}}");
        helper.assertValueEqual(
                message,
                Component.translatable(KEYS + "spawn.wrong_pigment_gene", condition, gene),
                "the answer to " + pigment);
        helper.assertValueEqual(animalsAt(helper, MIDDLE), List.of(), "the animals");
    }

    /** Two copies of a condition under its own gene show, and a normal copy fits each gene. */
    public static void aPigmentConditionUnderItsOwnGeneSpawns(GameTestHelper helper) {
        assertShown(
                helper,
                "dark:{first:\"albino\",second:\"albino\"}",
                List.of(PigmentCondition.ALBINO));
        assertShown(
                helper,
                "dark:{first:\"melanistic\",second:\"melanistic\"}",
                List.of(PigmentCondition.MELANISTIC));
        assertShown(
                helper,
                "cells:{first:\"leucistic\",second:\"leucistic\"}",
                List.of(PigmentCondition.LEUCISTIC));
        assertShown(helper, "cells:{first:\"piebald\",second:\"normal\"}", List.of());
        helper.succeed();
    }

    private static void assertShown(
            GameTestHelper helper, String pigment, List<PigmentCondition> shown) {
        Dinosaur animal =
                spawn(
                        helper,
                        source(helper, MIDDLE),
                        "velociraptor male genome {pigment:{" + pigment + "}}");
        helper.assertValueEqual(
                animal.getDinoData().pigment().shown(), shown, "the conditions of " + pigment);
        animal.discard();
    }

    /** The roof is far above the box by which it walks (2.57 x 6.47), but not above its neck. */
    public static void spawnUnderALowRoofGivesAnErrorAndNoEntity(GameTestHelper helper) {
        GrowthGameTests.placeRoof(helper, MIDDLE.above(10), Blocks.STONE.defaultBlockState());

        Component message = refusal(helper, source(helper, MIDDLE), "brachiosaurus");

        helper.assertValueEqual(
                message,
                Component.translatable(KEYS + "spawn.no_room", "13.50", "2.57"),
                "the answer under a roof 10 blocks up");
        helper.assertValueEqual(animalsAt(helper, MIDDLE), List.of(), "the animals");
        // The roof is above the arena, which vanilla does not clear.
        GrowthGameTests.placeRoof(helper, MIDDLE.above(10), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /** The same animal, an average adult of 13.5 blocks, fits under a roof 14 blocks up. */
    public static void spawnUnderARoofOfFourteenBlocksStands(GameTestHelper helper) {
        GrowthGameTests.placeRoof(helper, MIDDLE.above(14), Blocks.STONE.defaultBlockState());

        Dinosaur animal = spawn(helper, source(helper, MIDDLE), "brachiosaurus");

        GrowthGameTests.assertNear(
                helper, animal.bodyBox().height(), 13.5, SIZE_TOLERANCE, "the box height");
        GrowthGameTests.placeRoof(helper, MIDDLE.above(14), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /**
     * The room test uses the size of the genome: 6 blocks. The model of a female ends at 6.03, and
     * that of a male at 6. The command rolls the sex when it names none, so each has its turn.
     */
    public static void aTyrannosaurusWithASizeGeneOfPlus20NeedsItsRealHeight(
            GameTestHelper helper) {
        assertNeedsRoom(helper, "tyrannosaurus_rex female genome {genes:{size:20}}", "6.03");
        assertNeedsRoom(helper, "tyrannosaurus_rex male genome {genes:{size:20}}", "6.00");
        helper.succeed();
    }

    /** An animal 6 blocks high needs this height under a low roof, and stands under 7 blocks. */
    private static void assertNeedsRoom(GameTestHelper helper, String command, String height) {
        GrowthGameTests.placeRoof(
                helper,
                MIDDLE.above(5),
                Blocks.SMOOTH_STONE_SLAB
                        .defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.TOP));
        Component message = refusal(helper, source(helper, MIDDLE), command);
        helper.assertTrue(
                message.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(KEYS + "spawn.no_room")
                        && text.getArgs()[0].equals(height),
                command + ": the answer under a roof 5.5 blocks up is " + message);
        helper.assertValueEqual(animalsAt(helper, MIDDLE), List.of(), "the animals");

        GrowthGameTests.placeRoof(helper, MIDDLE.above(5), Blocks.AIR.defaultBlockState());
        GrowthGameTests.placeRoof(helper, MIDDLE.above(7), Blocks.STONE.defaultBlockState());
        Dinosaur animal = spawn(helper, source(helper, MIDDLE), command);
        GrowthGameTests.assertNear(
                helper, animal.bodyBox().height(), 6, SIZE_TOLERANCE, "the box height");
        GrowthGameTests.placeRoof(helper, MIDDLE.above(7), Blocks.AIR.defaultBlockState());
        animal.discard();
    }

    /** The gender size weights of the species file, with no roll: 3.311 and 3.01 blocks. */
    public static void aSpawnedFemaleDilophosaurusIsTenPercentTaller(GameTestHelper helper) {
        assertDilophosaurusHeight(helper, "female", FEMALE_DILOPHOSAURUS);
        assertDilophosaurusHeight(helper, "male", MALE_DILOPHOSAURUS);
        helper.succeed();
    }

    private static void assertDilophosaurusHeight(
            GameTestHelper helper, String gender, double height) {
        Dinosaur animal = spawn(helper, source(helper, MIDDLE), "dilophosaurus " + gender);
        assertHeight(helper, animal, height, "the height of a " + gender);
        GrowthGameTests.assertNear(
                helper,
                animal.bodyBox().height(),
                height,
                HEIGHT_TOLERANCE,
                "the box height of a " + gender);
        animal.discard();
    }

    /**
     * Of each other species both sexes have the same height: that of an average clone. The UUID of
     * a Parasaurolophus picks its crest, and the largest crest makes the animal larger.
     */
    public static void theOtherSpeciesAreEqual(GameTestHelper helper) {
        for (EntityType<?> type : EntityInit.dinosaurTypes()) {
            if (type == EntityInit.DILOPHOSAURUS.get()) {
                continue;
            }
            String species = EntityType.getKey(type).getPath();
            SpeciesData.Growth growth = SpeciesRegistry.get(type).growth();
            double height =
                    growth.baseHeightBlocks()
                            * growth.genderSizeWeights()
                                    .map(SpeciesData.GenderSizeWeights::male)
                                    .orElse(1.0);
            for (Gender gender : Gender.values()) {
                String arguments = species + " " + gender.getSerializedName();
                Dinosaur animal = spawn(helper, source(helper, MIDDLE), arguments);
                DinoData shown = CrestLook.withShownCrest(animal.getDinoData(), animal.getUUID());
                double expected = height * CrestLook.sizeWeight(shown);
                assertHeight(helper, animal, expected, "the height of " + arguments);
                animal.discard();
            }
        }
        helper.succeed();
    }

    /** The size factor of the sex counts once: 3.311 blocks, and not 3.64. */
    public static void theSizeStaysAfterAReloadAndAfterGrowth(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.DILOPHOSAURUS.get();
        DinoData genome =
                CloneRoll.averageOfSex(
                        SpeciesRegistry.get(type), DefaultBase.cleanGenome(type), Gender.FEMALE);
        Dinosaur young =
                GrowthGameTests.place(
                        helper, GrowthGameTests.create(helper, type), MIDDLE, genome, 0.5);
        helper.assertTrue(
                BodyMass.heightBlocks(young) < MALE_DILOPHOSAURUS, "the young has an adult's size");

        young.setGrowthFraction(1);
        assertHeight(helper, young, FEMALE_DILOPHOSAURUS, "the height after the growth");

        CompoundTag saved = GrowthGameTests.save(helper, young);
        young.discard();
        Dinosaur loaded = GrowthGameTests.load(helper, type, saved);
        helper.startSequence()
                .thenExecuteAfter(
                        3 * GrowthCurve.PASS_TICKS,
                        () -> {
                            assertHeight(
                                    helper,
                                    loaded,
                                    FEMALE_DILOPHOSAURUS,
                                    "the height three passes after the load");
                            loaded.setGrowthFraction(1);
                            assertHeight(
                                    helper,
                                    loaded,
                                    FEMALE_DILOPHOSAURUS,
                                    "the height after one more pass");
                        })
                .thenSucceed();
    }

    /** A place 3.2 blocks high, from 0.3 above the floor to a roof at 3.5. */
    public static void theRoomTestUsesTheRealSize(GameTestHelper helper) {
        GrowthGameTests.placeRoof(helper, MIDDLE.above(3), GrowthGameTests.topSlab());
        CommandSourceStack floor = source(helper, MIDDLE);
        CommandSourceStack source = floor.withPosition(floor.getPosition().add(0, 0.3, 0));

        Component message = refusal(helper, source, "dilophosaurus female");
        helper.assertTrue(
                message.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(KEYS + "spawn.no_room"),
                "the answer to a female is " + message);
        helper.assertValueEqual(animalsAt(helper, MIDDLE), List.of(), "the animals");

        spawn(helper, source, "dilophosaurus male").discard();
        GrowthGameTests.placeRoof(helper, MIDDLE.above(3), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    private static void assertHeight(
            GameTestHelper helper, Dinosaur animal, double height, String what) {
        GrowthGameTests.assertNear(
                helper, BodyMass.heightBlocks(animal), height, HEIGHT_TOLERANCE, what);
    }

    /** Runs {@code debug spawn} in the middle of the arena and returns the animal that it made. */
    static Dinosaur debugSpawn(GameTestHelper helper, String arguments) {
        return spawn(helper, source(helper, MIDDLE), arguments);
    }

    /** Runs {@code debug spawn} and returns the one animal that it made. */
    private static Dinosaur spawn(
            GameTestHelper helper, CommandSourceStack source, String arguments) {
        run(helper, source, "spawn " + arguments);
        List<Dinosaur> animals = animalsAt(helper, MIDDLE);
        helper.assertValueEqual(animals.size(), 1, "the animals of debug spawn " + arguments);
        return animals.getFirst();
    }

    /** Runs {@code debug spawn}, which must be refused, and returns the error. */
    private static Component refusal(
            GameTestHelper helper, CommandSourceStack source, String arguments) {
        try {
            execute(source, "spawn " + arguments);
        } catch (CommandSyntaxException e) {
            return (Component) e.getRawMessage();
        }
        throw helper.assertionException(
                Component.literal("debug spawn was not refused: " + arguments));
    }

    private static List<Dinosaur> animalsAt(GameTestHelper helper, BlockPos pos) {
        AABB area = new AABB(helper.absolutePos(pos)).inflate(SEARCH_BLOCKS);
        return helper.getLevel().getEntitiesOfClass(Dinosaur.class, area);
    }

    // The checklist's line for a hungry animal.

    /**
     * {@code /data merge} loads the whole animal again, from its own save with the bar of the line
     * in it. That save names the maximum of 27, so the bar is 10 of 27 points and not 10 %. One
     * tick later a fed one is hungry, and its other saved values are as before. The animal has no
     * hunger or thirst tick left today, so nothing but the line changes a bar.
     */
    public static void theDataMergeLineMakesAnAnimalHungry(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("day_count", (int) (helper.getLevel().getOverworldClockTime() / DAY_TICKS));
        DinosaurSaveGameTests.putTimes(tag, "hunger_times", List.of());
        DinosaurSaveGameTests.putTimes(tag, "thirst_times", List.of());
        Dinosaur animal =
                WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(), tag, MIDDLE);
        animal.setNoAi(true);
        CompoundTag[] before = new CompoundTag[1];
        float[] health = new float[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertFalse(DinoNeedsUtils.isHungry(animal), "it is hungry");
                            before[0] = savedButHunger(animal);
                            health[0] = animal.getHealth();
                            runLine(helper, source(helper, MIDDLE), HUNGRY_LINE);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    DinoNeedsUtils.getCurrentHunger(animal), 10F, "the hunger bar");
                            helper.assertValueEqual(
                                    DinoNeedsUtils.getMaxHunger(animal), 27F, "the hunger maximum");
                            helper.assertTrue(DinoNeedsUtils.isHungry(animal), "it is not hungry");
                            helper.assertValueEqual(
                                    savedButHunger(animal), before[0], "the other saved values");
                            helper.assertValueEqual(animal.getHealth(), health[0], "the health");
                        })
                .thenSucceed();
    }

    private static CompoundTag savedButHunger(Dinosaur animal) {
        CompoundTag saved = RoundTripCases.ownData(animal);
        saved.remove(HUNGER_BAR_KEY);
        return saved;
    }

    // debug watch and debug preset.

    /** The operator looks at a Triceratops and gets the lines of the watched Velociraptor. */
    public static void presetReadsTheWatchedAnimalFirst(GameTestHelper helper) {
        withPresetScene(
                helper,
                scene -> {
                    run(helper, scene.source(), "watch " + scene.beside().getUUID());
                    assertPresetLines(helper, scene, scene.beside(), "10");
                });
    }

    /** With no watch, and after {@code watch clear}, the animal in sight counts. */
    public static void andTheAnimalInSightWithNoWatch(GameTestHelper helper) {
        withPresetScene(
                helper,
                scene -> {
                    assertPresetLines(helper, scene, scene.inSight(), "20");
                    run(helper, scene.source(), "watch " + scene.beside().getUUID());
                    run(helper, scene.source(), "watch clear");
                    assertPresetLines(helper, scene, scene.inSight(), "20");
                });
    }

    /**
     * Each end of a watch: the clear, a new login, another dimension, and a removed animal. A
     * {@code watch clear} works only while there is a watch.
     */
    public static void watchClearAndTheRemovalOfTheAnimalEndTheWatch(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        ServerPlayer operator = MachineFrameworkGameTests.makeMenuPlayer(helper, MIDDLE);
        CommandSourceStack source = source(helper, MIDDLE).withEntity(operator);
        ServerPlayer other = MachineFrameworkGameTests.makeMenuPlayer(helper, MIDDLE);
        String watch = "watch " + animal.getUUID();

        run(helper, source, watch);
        assertNoWatch(helper, source.withEntity(other), "of another operator");
        run(helper, source, "watch clear");
        assertNoWatch(helper, source, "after watch clear");

        run(helper, source, watch);
        ServerLevel level = helper.getLevel();
        ServerPlayer again =
                new ServerPlayer(
                        level.getServer(),
                        level,
                        operator.getGameProfile(),
                        ClientInformation.createDefault());
        assertNoWatch(helper, source.withEntity(again), "after a new login");

        run(helper, source, watch);
        operator.setServerLevel(level.getServer().getLevel(Level.NETHER));
        assertNoWatch(helper, source, "in the Nether");
        operator.setServerLevel(level);

        run(helper, source, watch);
        animal.discard();
        assertNoWatch(helper, source, "after the removal of the animal");
        helper.succeed();
    }

    private static void assertNoWatch(
            GameTestHelper helper, CommandSourceStack source, String when) {
        try {
            helper.assertValueEqual(
                    execute(source, "watch clear"), 0, "the result of watch clear " + when);
        } catch (CommandSyntaxException e) {
            throw helper.assertionException(
                    Component.literal("watch clear was refused: " + e.getMessage()));
        }
    }

    /** The entity under the crosshair is often a part of the body, and not the animal. */
    public static void watchTakesAPartOfTheBodyForItsAnimal(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), MIDDLE, 1);
        ServerPlayer operator = MachineFrameworkGameTests.makeMenuPlayer(helper, MIDDLE);
        CommandSourceStack source = source(helper, MIDDLE).withEntity(operator);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertFalse(partsOf(helper, animal).isEmpty(), "it has no part"))
                .thenExecute(() -> {
                    run(helper, source, "watch " + partsOf(helper, animal).getFirst().getUUID());
                    // This one works only while there is a watch.
                    run(helper, source, "watch clear");
                })
                .thenSucceed();
    }

    private static List<DinosaurPart> partsOf(GameTestHelper helper, Dinosaur animal) {
        return helper.getLevel()
                .getEntitiesOfClass(
                        DinosaurPart.class,
                        animal.getBoundingBox().inflate(1),
                        part -> part.getParent() == animal);
    }

    /** Runs a test with a named variant for two species, and puts the records back. */
    private static void withPresetScene(GameTestHelper helper, PresetCheck check) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        Map<EntityType<?>, SpeciesData> records = new HashMap<>(loaded);
        records.computeIfPresent(
                EntityInit.VELOCIRAPTOR.get(), (type, record) -> withVariant(record, 10));
        records.computeIfPresent(
                EntityInit.TRICERATOPS.get(), (type, record) -> withVariant(record, 20));
        try {
            SpeciesRegistry.replace(records);
            check.run(makeScene(helper));
        } finally {
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    private static PresetScene makeScene(GameTestHelper helper) {
        Dinosaur inSight = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), MIDDLE, 1);
        Dinosaur beside = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), BESIDE, 1);
        ServerPlayer operator = MachineFrameworkGameTests.makeMenuPlayer(helper, MIDDLE);
        operator.snapTo(inSight.position().add(0, 0, -PLAYER_DISTANCE_BLOCKS));
        operator.lookAt(EntityAnchorArgument.Anchor.EYES, inSight.getBoundingBox().getCenter());
        Output output = new Output();
        CommandSourceStack source = source(helper, MIDDLE).withEntity(operator).withSource(output);
        return new PresetScene(inSight, beside, source, output);
    }

    /** Checks the header and the one gene line of {@code preset} for an animal. */
    private static void assertPresetLines(
            GameTestHelper helper, PresetScene scene, Dinosaur animal, String percent) {
        scene.output().messages.clear();
        run(helper, scene.source(), "preset " + VARIANT);
        List<Component> lines = scene.output().messages;
        helper.assertValueEqual(lines.size(), 2, "the lines of preset");
        helper.assertValueEqual(
                lines.getFirst(),
                Component.translatable(
                        KEYS + "preset.header", animal.getType().getDescription(), VARIANT, "30"),
                "the header of preset");
        helper.assertTrue(
                lines.getLast().getContents() instanceof TranslatableContents text
                        && text.getKey().equals(KEYS + "preset.gene")
                        && List.of(text.getArgs())
                                .subList(1, 4)
                                .equals(List.of("0", percent, percent)),
                "the gene line of preset is " + lines.getLast());
    }

    private static SpeciesData withVariant(SpeciesData record, double aggression) {
        SpeciesData.Look look = record.look();
        NamedVariant variant =
                new NamedVariant(
                        VARIANT,
                        VariantLayer.OWN_SET,
                        Map.of(GeneInit.AGGRESSION.get(), aggression));
        return new SpeciesData(
                record.entityType(),
                record.clade(),
                record.stats(),
                record.group(),
                record.breeding(),
                record.growth(),
                record.behaviour(),
                record.diet(),
                record.fossil(),
                record.movement(),
                new SpeciesData.Look(
                        look.eggModel(),
                        look.eggTint(),
                        look.variants(),
                        look.palettes(),
                        look.colourRange(),
                        look.colourFamilies(),
                        look.colourLinks(),
                        List.of(variant)),
                record.carriedOver(),
                record.body(),
                record.mouth(),
                record.bodyProfile());
    }

    // Commands and players.

    /** A source of level 2 with no player, which stands at a place of the test. */
    private static CommandSourceStack source(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel()
                .getServer()
                .createCommandSourceStack()
                .withLevel(helper.getLevel())
                .withPosition(helper.absoluteVec(Vec3.atBottomCenterOf(pos)))
                .withPermission(LevelBasedPermissionSet.GAMEMASTER)
                .withSource(new Output());
    }

    /** Runs a {@code debug} command that must not fail. */
    private static void run(GameTestHelper helper, CommandSourceStack source, String command) {
        runLine(helper, source, "projectnublar debug " + command);
    }

    /** Runs a whole command line that must not fail. */
    private static void runLine(GameTestHelper helper, CommandSourceStack source, String line) {
        try {
            helper.assertTrue(executeLine(source, line) > 0, line + " failed");
        } catch (CommandSyntaxException e) {
            throw helper.assertionException(
                    Component.literal(line + " was refused: " + e.getMessage()));
        }
    }

    private static int execute(CommandSourceStack source, String command)
            throws CommandSyntaxException {
        return executeLine(source, "projectnublar debug " + command);
    }

    private static int executeLine(CommandSourceStack source, String line)
            throws CommandSyntaxException {
        return source.getServer().getCommands().getDispatcher().execute(line, source);
    }

    /** A server player with a game mode, permissions and a connection that keeps its packets. */
    static ServerPlayer player(GameTestHelper helper, GameType mode, PermissionSet permissions) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player =
                new ServerPlayer(
                        level.getServer(),
                        level,
                        new GameProfile(UUID.randomUUID(), "debug-stick-player"),
                        ClientInformation.createDefault()) {
                    @Override
                    public GameType gameMode() {
                        return mode;
                    }

                    @Override
                    public PermissionSet permissions() {
                        return permissions;
                    }
                };
        // The listener's constructor sets itself as the player's connection.
        new KeepingListener(player);
        return player;
    }

    /**
     * Logs a player in, so that a broadcast would reach it. On Fabric only: NeoForge asks for a
     * channel set-up of its own before a mock player can join, and its list of players is fixed.
     */
    static void placeOnline(PlayerList online, ServerPlayer player) {
        if (!"Fabric".equals(Services.PLATFORM.getPlatformName())) {
            return;
        }
        online.placeNewPlayer(
                KeepingListener.embeddedConnection(),
                player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
    }

    static void leave(PlayerList online, ServerPlayer player) {
        if (online.getPlayers().contains(player)) {
            online.remove(player);
        }
    }

    private static List<Packet<?>> sent(ServerPlayer player) {
        return ((KeepingListener) player.connection).sent;
    }

    /** The messages that a player got: above the hotbar, or in chat. */
    static List<Component> messages(ServerPlayer player, boolean overlay) {
        List<Component> messages = new ArrayList<>();
        for (Packet<?> packet : sent(player)) {
            if (packet instanceof ClientboundSystemChatPacket chat && chat.overlay() == overlay) {
                messages.add(chat.content());
            }
        }
        return messages;
    }

    /** A genome tag with a fault, the end of its error's key and the field that the error names. */
    private record BadTag(String tag, String key, String field) {}

    /** The animal that the operator looks at, another animal beside it, and the operator. */
    private record PresetScene(
            Dinosaur inSight, Dinosaur beside, CommandSourceStack source, Output output) {}

    /**
     * An animal and an operator who looks at it from 8 blocks away, farther than a player reaches.
     */
    private record RouteScene(
            GameTestHelper helper,
            Dinosaur animal,
            ServerPlayer operator,
            CommandSourceStack source,
            Output output) {
        private static final int LOOK_BLOCKS = 8;

        static RouteScene make(GameTestHelper helper, BlockPos start) {
            Dinosaur animal =
                    LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), start, 1);
            ServerPlayer operator = MachineFrameworkGameTests.makeMenuPlayer(helper, start);
            Output output = new Output();
            CommandSourceStack source =
                    DebugToolGameTests.source(helper, start)
                            .withEntity(operator)
                            .withSource(output);
            RouteScene scene = new RouteScene(helper, animal, operator, source, output);
            scene.lookAtAnimal();
            return scene;
        }

        void lookAtAnimal() {
            this.operator.snapTo(this.animal.position().add(0, 0, LOOK_BLOCKS));
            this.operator.lookAt(
                    EntityAnchorArgument.Anchor.EYES, this.animal.getBoundingBox().getCenter());
        }

        /**
         * Runs a route command and checks the keys of its answers, a failure included. A key that
         * ends with a star stands for each one that begins so.
         */
        void assertAnswers(String command, String... keys) {
            this.run(this.source, command);
            List<Component> answers = this.output.messages;
            boolean isAsExpected = answers.size() == keys.length;
            for (int i = 0; i < keys.length && isAsExpected; i++) {
                String expected = KEYS + "route." + keys[i];
                String key = this.contentsOf(answers.get(i)).getKey();
                isAsExpected =
                        expected.endsWith("*")
                                ? key.startsWith(expected.substring(0, expected.length() - 1))
                                : key.equals(expected);
            }
            this.helper.assertTrue(isAsExpected, "route " + command + " answers " + answers);
        }

        /** Returns the answer of the last command that has a key. */
        TranslatableContents answer(String key) {
            for (Component answer : this.output.messages) {
                if (this.contentsOf(answer).getKey().equals(KEYS + "route." + key)) {
                    return this.contentsOf(answer);
                }
            }
            throw this.helper.assertionException(Component.literal("no answer " + key));
        }

        /** Level 0, a place with no loaded land, and a look away from the animal. */
        void assertRefusals() {
            this.run(this.source.withPermission(PermissionSet.NO_PERMISSIONS), "again");
            this.helper.assertFalse(
                    this.output.messages.toString().contains(KEYS), "level 0 gets an answer");
            this.run(this.source, "pin ~10000 ~ ~");
            this.helper.assertTrue(
                    this.output.messages.toString().contains("argument.pos.unloaded"),
                    "a pin on land that is not loaded: " + this.output.messages);
            this.operator.lookAt(
                    EntityAnchorArgument.Anchor.EYES,
                    this.operator.getEyePosition().add(0, 0, LOOK_BLOCKS));
            this.assertAnswers("again", "no_animal");
            this.lookAtAnimal();
        }

        private void run(CommandSourceStack asker, String command) {
            this.output.messages.clear();
            try {
                execute(asker, "route " + command);
            } catch (CommandSyntaxException e) {
                this.output.messages.add(
                        Component.literal("").append((Component) e.getRawMessage()));
            }
        }

        /** The contents of an answer; the game puts a failure into an empty text. */
        private TranslatableContents contentsOf(Component answer) {
            Component text =
                    answer.getSiblings().isEmpty() ? answer : answer.getSiblings().getFirst();
            if (text.getContents() instanceof TranslatableContents contents) {
                return contents;
            }
            throw this.helper.assertionException(
                    Component.literal("no translated text: " + answer));
        }
    }

    /** The checks of a preset test. */
    @FunctionalInterface
    private interface PresetCheck {
        void run(PresetScene scene);
    }

    /** Keeps the packets to its player instead of sending them. */
    static final class KeepingListener extends ServerGamePacketListenerImpl {
        private final List<Packet<?>> sent = new ArrayList<>();

        KeepingListener(ServerPlayer player) {
            super(
                    player.level().getServer(),
                    embeddedConnection(),
                    player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        private static Connection embeddedConnection() {
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            // The channel's activation hands itself to the connection.
            new EmbeddedChannel(connection);
            return connection;
        }

        @Override
        public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
            sent.add(packet);
        }
    }

    /** Keeps the messages of the commands. */
    private static final class Output implements CommandSource {
        private final List<Component> messages = new ArrayList<>();

        @Override
        public void sendSystemMessage(Component message) {
            messages.add(message);
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
