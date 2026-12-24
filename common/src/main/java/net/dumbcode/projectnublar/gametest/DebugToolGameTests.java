package net.dumbcode.projectnublar.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.DinoStatus;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.item.DebugStick;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the Debug Stick and of {@code /projectnublar debug spawn}, {@code watch} and {@code
 * preset} (F2.1). Run a test with {@code /test run projectnublar:<name>}, where the name is the
 * method name in lower case. The preset tests replace the species records in one tick and put them
 * back, so each has an environment of its own; the test with growth off needs {@code
 * growth.enabled} at false for its batch. The room tests need an open sky.
 */
public final class DebugToolGameTests {
    private static final BlockPos MIDDLE = GrowthGameTests.MIDDLE;
    private static final BlockPos BESIDE = MIDDLE.east(6);

    /** Ticks in which a new animal has run its first tick and a growth pass. */
    private static final int SETTLE_TICKS = 12;

    private static final double SEARCH_BLOCKS = 10;
    private static final double SIZE_TOLERANCE = 1.0E-3;
    private static final int PLAYER_DISTANCE_BLOCKS = 2;
    private static final String VARIANT = "blue";

    /**
     * The start of the commands' translation keys. This package may not depend on the commands'
     * package, because that would close a new cycle (ArchitectureTest).
     */
    private static final String KEYS = "commands.projectnublar.debug.";

    private DebugToolGameTests() {
        throw new AssertionError("No DebugToolGameTests instances");
    }

    // The Debug Stick.

    /** The holder gets the status line and the info lines; a player on the same server nothing. */
    public static void theStickShowsNeedAndActivityToItsHolderOnly(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        setStatus(animal, UrgentNeed.HUNGER.id(), DinoActivity.HERD_TRAVEL.id());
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
                    List.of(status("need.hunger", "activity.herd_travel")),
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
                            Component.translatable("debug.projectnublar.need.none"),
                            Component.translatable("debug.projectnublar.unknown", 200)),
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
     * The need with the lowest bar wins over another set flag, and rest wins over the herd's
     * travel. The animal's own server ticks put both in the synced bytes that the stick shows.
     */
    public static void aThirstyRestingAnimalShowsThirstAndRest(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), 1);
        helper.assertValueEqual(DinoStatus.needOf(animal), UrgentNeed.NONE, "the first need");
        helper.assertValueEqual(
                DinoStatus.activityOf(animal), DinoActivity.IDLE, "the first activity");
        animal.setNoAi(false);
        helper.succeedWhen(() -> {
            makeThirstyAndResting(animal);
            helper.assertValueEqual(DinoStatus.needOf(animal), UrgentNeed.THIRST, "the need");
            helper.assertValueEqual(
                    DinoStatus.activityOf(animal), DinoActivity.REST, "the activity");
            ServerPlayer holder = player(helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
            useStick(holder, animal);
            helper.assertValueEqual(
                    messages(holder, true),
                    List.of(status("need.thirst", "activity.rest")),
                    "the lines above the hotbar");
        });
    }

    private static void makeThirstyAndResting(Dinosaur animal) {
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
        DinoNeedsUtils.setCurrentHunger(animal, 0.6F * DinoNeedsUtils.getMaxHunger(animal));
        DinoNeedsUtils.setCurrentThirst(animal, 0.3F * DinoNeedsUtils.getMaxThirst(animal));
        animal.getEntityData().set(Dinosaur.IS_RESTING_STATE, true);
        animal.getEntityData().set(Dinosaur.HERD_TRAVELS, true);
    }

    private static void setStatus(Dinosaur animal, byte need, byte activity) {
        animal.getEntityData().set(Dinosaur.URGENT_NEED, need);
        animal.getEntityData().set(Dinosaur.ACTIVITY, activity);
    }

    private static Component status(String need, String activity) {
        return Component.translatable(
                "debug.projectnublar.status",
                Component.translatable("debug.projectnublar." + need),
                Component.translatable("debug.projectnublar." + activity));
    }

    private static void useStick(ServerPlayer player, Dinosaur animal) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.DEV_STICK.get()));
        player.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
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
                helper, animal.getBbHeight(), 2.1, SIZE_TOLERANCE, "the box height");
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

    /** The roof is far above the box of the entity type (2 x 3), but not above the real neck. */
    public static void spawnUnderALowRoofGivesAnErrorAndNoEntity(GameTestHelper helper) {
        GrowthGameTests.placeRoof(helper, MIDDLE.above(10), Blocks.STONE.defaultBlockState());

        Component message = refusal(helper, source(helper, MIDDLE), "brachiosaurus");

        helper.assertValueEqual(
                message,
                Component.translatable(KEYS + "spawn.no_room", "12.43", "2.37"),
                "the answer under a roof 10 blocks up");
        helper.assertValueEqual(animalsAt(helper, MIDDLE), List.of(), "the animals");
        // The roof is above the arena, which vanilla does not clear.
        GrowthGameTests.placeRoof(helper, MIDDLE.above(10), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /** The same animal fits under a roof 13 blocks up. */
    public static void spawnUnderARoofOfThirteenBlocksStands(GameTestHelper helper) {
        GrowthGameTests.placeRoof(helper, MIDDLE.above(13), Blocks.STONE.defaultBlockState());

        Dinosaur animal = spawn(helper, source(helper, MIDDLE), "brachiosaurus");

        GrowthGameTests.assertNear(
                helper, animal.getBbHeight(), 12.43, SIZE_TOLERANCE, "the box height");
        GrowthGameTests.placeRoof(helper, MIDDLE.above(13), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /**
     * The room test uses the size of the genome: 4.8 blocks. The model of a female ends at 4.83,
     * and that of a male at 4.8. The command rolls the sex when it names none, so each has its
     * turn.
     */
    public static void aTyrannosaurusWithASizeGeneOfPlus20NeedsItsRealHeight(
            GameTestHelper helper) {
        assertNeedsRoom(helper, "tyrannosaurus_rex female genome {genes:{size:20}}", "4.83");
        assertNeedsRoom(helper, "tyrannosaurus_rex male genome {genes:{size:20}}", "4.80");
        helper.succeed();
    }

    /** An animal 4.8 blocks high needs this height under a low roof, and stands under 5 blocks. */
    private static void assertNeedsRoom(GameTestHelper helper, String command, String height) {
        GrowthGameTests.placeRoof(
                helper,
                MIDDLE.above(4),
                Blocks.SMOOTH_STONE_SLAB
                        .defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.TOP));
        Component message = refusal(helper, source(helper, MIDDLE), command);
        helper.assertTrue(
                message.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(KEYS + "spawn.no_room")
                        && text.getArgs()[0].equals(height),
                command + ": the answer under a roof 4.5 blocks up is " + message);
        helper.assertValueEqual(animalsAt(helper, MIDDLE), List.of(), "the animals");

        GrowthGameTests.placeRoof(helper, MIDDLE.above(4), Blocks.AIR.defaultBlockState());
        GrowthGameTests.placeRoof(helper, MIDDLE.above(5), Blocks.STONE.defaultBlockState());
        Dinosaur animal = spawn(helper, source(helper, MIDDLE), command);
        GrowthGameTests.assertNear(
                helper, animal.getBbHeight(), 4.8, SIZE_TOLERANCE, "the box height");
        GrowthGameTests.placeRoof(helper, MIDDLE.above(5), Blocks.AIR.defaultBlockState());
        animal.discard();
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
        try {
            helper.assertTrue(execute(source, command) > 0, "debug " + command + " failed");
        } catch (CommandSyntaxException e) {
            throw helper.assertionException(
                    Component.literal("debug " + command + " was refused: " + e.getMessage()));
        }
    }

    private static int execute(CommandSourceStack source, String command)
            throws CommandSyntaxException {
        return source.getServer()
                .getCommands()
                .getDispatcher()
                .execute("projectnublar debug " + command, source);
    }

    /** A server player with a game mode, permissions and a connection that keeps its packets. */
    private static ServerPlayer player(
            GameTestHelper helper, GameType mode, PermissionSet permissions) {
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
    private static void placeOnline(PlayerList online, ServerPlayer player) {
        if (!"Fabric".equals(Services.PLATFORM.getPlatformName())) {
            return;
        }
        online.placeNewPlayer(
                KeepingListener.embeddedConnection(),
                player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
    }

    private static void leave(PlayerList online, ServerPlayer player) {
        if (online.getPlayers().contains(player)) {
            online.remove(player);
        }
    }

    private static List<Packet<?>> sent(ServerPlayer player) {
        return ((KeepingListener) player.connection).sent;
    }

    /** The messages that a player got: above the hotbar, or in chat. */
    private static List<Component> messages(ServerPlayer player, boolean overlay) {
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

    /** The checks of a preset test. */
    @FunctionalInterface
    private interface PresetCheck {
        void run(PresetScene scene);
    }

    /** Keeps the packets to its player instead of sending them. */
    private static final class KeepingListener extends ServerGamePacketListenerImpl {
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
