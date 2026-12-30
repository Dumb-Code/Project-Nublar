package net.dumbcode.projectnublar.gametest.gene;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.vehicle.VehicleTestRig;
import net.dumbcode.projectnublar.machine.command.DebugPoseCommand;
import net.dumbcode.projectnublar.network.s2c.ClipPreviewPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of {@code /projectnublar debug pose} (F1.15): what it refuses, what it sends and to
 * whom, and that the server's animal stays as it is. What the client does with the payload is in
 * {@code ClipPreviewTest}. Run a test with {@code /test run projectnublar:<name>}, where the name
 * is the method name in lower case.
 */
public final class DebugPoseGameTests {
    private static final BlockPos ANIMAL = new BlockPos(12, 1, 12);
    private static final BlockPos OPERATOR = ANIMAL.offset(0, 0, -8);
    private static final BlockPos OTHER = ANIMAL.offset(8, 0, 0);

    /** The roar of the Tyrannosaurus lasts 12.06 seconds. */
    private static final int ROAR_TICKS = 242;

    /** The clip with a space in its name. */
    private static final String SPACED_CLIP = "Neck Attack2";

    /** A clip that is one pose, with no length in the file. */
    private static final String POSE_CLIP = "turn_left";

    private static final int LISTED_NAMES = 10;

    private DebugPoseGameTests() {
        throw new AssertionError("No DebugPoseGameTests instances");
    }

    /** The answer names the model, the clip and ten of the names that there are. */
    public static void aClipThatTheModelLacksIsRefused(GameTestHelper helper) {
        Scene scene = Scene.watching(helper, EntityInit.TYRANNOSAURUS_REX.get());
        Set<String> names = DinoAnimationLengths.clipNames(scene.animal().drawnModel());
        for (String command : new String[] {"no_such_clip", "no_such_clip 20"}) {
            Object[] answer = scene.refusal(command, DebugPoseCommand.UNKNOWN_KEY);
            helper.assertValueEqual(
                    List.of(answer).subList(0, 2),
                    List.of(scene.animal().drawnModel().getPath(), "no_such_clip"),
                    "the model and the clip in the answer");
            List<String> listed = List.of(answer[2].toString().split(", "));
            helper.assertValueEqual(listed.size(), LISTED_NAMES + 1, "the parts of " + listed);
            helper.assertValueEqual(listed.getLast(), "...", "the sign for more names");
            helper.assertTrue(
                    names.containsAll(listed.subList(0, LISTED_NAMES)), "no clips: " + listed);
        }
        // A clip of another species is none of this one.
        scene.refusal('"' + SPACED_CLIP + '"', DebugPoseCommand.UNKNOWN_KEY);
        helper.assertValueEqual(scene.sent(), List.of(), "the payloads");
        helper.succeed();
    }

    /** Before a watch and after it no command sends anything, and level 0 has no such command. */
    public static void withNoWatchThereIsNoPreview(GameTestHelper helper) {
        Scene scene = Scene.make(helper, EntityInit.TYRANNOSAURUS_REX.get(), "");
        scene.assertNoWatch();
        scene.run("watch " + scene.animal().getUUID());
        scene.run("watch clear");
        scene.assertNoWatch();

        scene.run("watch " + scene.animal().getUUID());
        CommandSourceStack level0 = scene.source().withPermission(PermissionSet.NO_PERMISSIONS);
        try {
            dispatcher(helper).execute("projectnublar debug pose roar", level0);
            throw helper.assertionException(Component.literal("level 0 ran debug pose"));
        } catch (CommandSyntaxException _) {
            // The source cannot use the command, so the dispatcher does not know it.
        }
        helper.assertValueEqual(scene.sent(), List.of(), "the payloads");
        helper.succeed();
    }

    /** The limits are 1 and 600. A number beside them has an answer of its own. */
    public static void moreThanSixHundredTicksAreRefused(GameTestHelper helper) {
        Scene scene = Scene.watching(helper, EntityInit.TYRANNOSAURUS_REX.get());
        for (int ticks : new int[] {601, 0, -1, Integer.MAX_VALUE}) {
            helper.assertValueEqual(
                    List.of(scene.refusal("roar " + ticks, DebugPoseCommand.TICKS_KEY)),
                    List.of(ticks, 600),
                    "the ticks and the limit in the answer");
        }
        helper.assertValueEqual(scene.sent(), List.of(), "the payloads");

        scene.run("pose roar 1");
        scene.run("pose roar 600");
        int id = scene.animal().getId();
        helper.assertValueEqual(
                scene.sent(),
                List.of(
                        new ClipPreviewPayload(id, "roar", 1),
                        new ClipPreviewPayload(id, "roar", 600)),
                "the payloads at the limits");
        helper.succeed();
    }

    /** The turn of a Velociraptor is one pose. Its attack has a length, so it needs no ticks. */
    public static void aClipWithNoLengthNeedsTheTicks(GameTestHelper helper) {
        Scene scene = Scene.watching(helper, EntityInit.VELOCIRAPTOR.get());
        double seconds = DinoAnimationLengths.clipSeconds(scene.animal().drawnModel(), POSE_CLIP);
        helper.assertTrue(Double.isNaN(seconds), POSE_CLIP + " lasts " + seconds + " seconds");
        helper.assertValueEqual(
                List.of(scene.refusal(POSE_CLIP, DebugPoseCommand.NO_LENGTH_KEY)),
                List.of(POSE_CLIP),
                "the clip in the answer");
        helper.assertValueEqual(scene.sent(), List.of(), "the payloads");

        scene.run("pose " + POSE_CLIP + " 40");
        helper.assertValueEqual(
                scene.sent(),
                List.of(new ClipPreviewPayload(scene.animal().getId(), POSE_CLIP, 40)),
                "the payloads with the ticks");
        scene.run("pose attack1");
        helper.assertTrue(scene.sent().getLast().ticks() > 0, "the attack has no ticks");
        helper.succeed();
    }

    /**
     * A Brachiosaurus of the Sorna set draws a model of its own, whose file has fewer clips than
     * the one of its species. A name with a space comes in quotes.
     */
    public static void theSuggestionsAreTheClipNamesOfTheDrawnModel(GameTestHelper helper) {
        Scene scene = Scene.make(helper, EntityInit.BRACHIOSAURUS.get(), "sorna");
        helper.assertValueEqual(scene.suggestions(""), Set.of("stop"), "with no watch");
        scene.run("watch " + scene.animal().getUUID());
        helper.assertValueEqual(
                scene.animal().drawnModel(),
                Constants.modLoc("brachiosaurus_sorna"),
                "the drawn model");

        String quoted = '"' + SPACED_CLIP + '"';
        Set<String> expected =
                new TreeSet<>(DinoAnimationLengths.clipNames(scene.animal().drawnModel()));
        helper.assertTrue(expected.remove(SPACED_CLIP), "no clip " + SPACED_CLIP);
        expected.add(quoted);
        expected.add("stop");
        helper.assertValueEqual(scene.suggestions(""), expected, "the suggestions");
        helper.assertTrue(
                DinoAnimationLengths.clipNames(scene.animal().modelOfSpecies()).contains("swim")
                        && !expected.contains("swim"),
                "the two models have the same clips");
        helper.assertValueEqual(scene.suggestions("\"Ne"), Set.of(quoted), "after a quote");
        helper.succeed();
    }

    /** A greedy argument would take the ticks into the name. */
    public static void aQuotedNameWithASpaceIsFoundAndTheTicksAreRead(GameTestHelper helper) {
        Scene scene = Scene.make(helper, EntityInit.BRACHIOSAURUS.get(), "sorna");
        scene.run("watch " + scene.animal().getUUID());
        scene.run("pose \"" + SPACED_CLIP + "\" 30");
        helper.assertValueEqual(
                scene.sent(),
                List.of(new ClipPreviewPayload(scene.animal().getId(), SPACED_CLIP, 30)),
                "the payloads");
        helper.succeed();
    }

    /** The save data, the path and its next place are equal before and after each command. */
    public static void aPreviewChangesNothingOnTheServer(GameTestHelper helper) {
        Scene scene = Scene.watching(helper, EntityInit.TYRANNOSAURUS_REX.get());
        Dinosaur animal = scene.animal();
        BlockPos start = animal.blockPosition();
        BlockPos end = start.east(2);
        Path path = new Path(List.of(nodeAt(start), nodeAt(start.east()), nodeAt(end)), end, true);
        animal.getNavigation().moveTo(path, 1);
        helper.assertTrue(animal.getNavigation().getPath() == path, "the animal has no path");
        int next = path.getNextNodeIndex();
        CompoundTag before = saveOf(helper, animal);

        for (String command : new String[] {"pose roar", "pose roar 20", "pose stop"}) {
            scene.run(command);
            helper.assertValueEqual(saveOf(helper, animal), before, "the save after " + command);
            helper.assertTrue(
                    animal.getNavigation().getPath() == path && path.getNextNodeIndex() == next,
                    "the path changed after " + command);
        }
        helper.assertValueEqual(scene.sent().size(), 3, "the payloads");
        helper.succeed();
    }

    /** Both players see the animal, so a broadcast would reach the other one too. */
    public static void onlyTheOperatorGetsThePayload(GameTestHelper helper) {
        Dinosaur animal = spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), "");
        VehicleTestRig.Connected operator = VehicleTestRig.connectedPlayer(helper, OPERATOR);
        VehicleTestRig.Connected other = VehicleTestRig.connectedPlayer(helper, OTHER);
        Scene scene = new Scene(helper, animal, operator.player());
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(knows(operator, animal), "the operator sees no animal");
                    helper.assertTrue(knows(other, animal), "the other player sees no animal");
                })
                .thenExecute(() -> {
                    scene.run("watch " + animal.getUUID());
                    scene.run("pose roar");
                    scene.run("pose stop");
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(
                                    operator.sentPayloads(ClipPreviewPayload.class),
                                    List.of(
                                            new ClipPreviewPayload(
                                                    animal.getId(), "roar", ROAR_TICKS),
                                            ClipPreviewPayload.stop(animal.getId())),
                                    "what the operator got");
                            helper.assertValueEqual(
                                    other.sentPayloads(ClipPreviewPayload.class),
                                    List.of(),
                                    "what the other player got");
                        })
                .thenSucceed();
    }

    private static boolean knows(VehicleTestRig.Connected player, Dinosaur animal) {
        return player.sent().stream()
                .anyMatch(packet ->
                        packet instanceof ClientboundAddEntityPacket add
                                && add.getId() == animal.getId());
    }

    private static Node nodeAt(BlockPos pos) {
        return new Node(pos.getX(), pos.getY(), pos.getZ());
    }

    private static CompoundTag saveOf(GameTestHelper helper, Dinosaur animal) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        animal.saveWithoutId(output);
        return output.buildResult();
    }

    /**
     * Puts an adult with no AI into the arena.
     *
     * @param set the skin set of the animal, or empty for the one of its species
     */
    private static Dinosaur spawn(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, String set) {
        Dinosaur animal = type.create(helper.getLevel(), EntitySpawnReason.EVENT);
        if (animal == null) {
            throw helper.assertionException(Component.literal("no animal of " + type));
        }
        DinoData genome = DefaultBase.cleanGenome(type);
        if (!set.isEmpty()) {
            Phenotype look = new Phenotype(Optional.of(set), Optional.empty(), Optional.empty());
            genome =
                    genome.withLookChoices(
                            new LookChoices(look, Optional.empty(), Optional.empty(), List.of()));
        }
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(ANIMAL));
        animal.snapTo(at.x, at.y, at.z, 0F, 0F);
        animal.setNoAi(true);
        animal.prepareSpawn(genome, 1);
        helper.getLevel().addFreshEntity(animal);
        return animal;
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher(GameTestHelper helper) {
        return helper.getLevel().getServer().getCommands().getDispatcher();
    }

    /** An animal and an operator, who runs the {@code debug} commands. */
    private record Scene(GameTestHelper helper, Dinosaur animal, ServerPlayer operator) {
        static Scene make(GameTestHelper helper, EntityType<? extends Dinosaur> type, String set) {
            return new Scene(
                    helper,
                    spawn(helper, type, set),
                    MachineFrameworkGameTests.makeMenuPlayer(helper, OPERATOR));
        }

        /** A scene in which the operator watches the animal. */
        static Scene watching(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
            Scene scene = make(helper, type, "");
            scene.run("watch " + scene.animal.getUUID());
            return scene;
        }

        CommandSourceStack source() {
            return this.helper
                    .getLevel()
                    .getServer()
                    .createCommandSourceStack()
                    .withEntity(this.operator)
                    .withLevel(this.helper.getLevel())
                    .withPermission(LevelBasedPermissionSet.GAMEMASTER)
                    .withSuppressedOutput();
        }

        /** Runs a {@code debug} command that must not fail. */
        void run(String command) {
            try {
                int result =
                        dispatcher(this.helper).execute("projectnublar debug " + command, source());
                this.helper.assertValueEqual(result, 1, "the result of debug " + command);
            } catch (CommandSyntaxException e) {
                throw this.helper.assertionException(
                        Component.literal("debug " + command + " was refused: " + e.getMessage()));
            }
        }

        /**
         * Runs {@code debug pose} with these words, which must be refused.
         *
         * @param key the translation key of the refusal
         * @return the arguments of its text
         */
        Object[] refusal(String words, String key) {
            try {
                dispatcher(this.helper).execute("projectnublar debug pose " + words, source());
            } catch (CommandSyntaxException e) {
                if (e.getRawMessage() instanceof Component text
                        && text.getContents() instanceof TranslatableContents contents) {
                    this.helper.assertValueEqual(
                            contents.getKey(), key, "the refusal of pose " + words);
                    return contents.getArgs();
                }
                throw this.helper.assertionException(
                        Component.literal("pose " + words + " answers " + e.getRawMessage()));
            }
            throw this.helper.assertionException(
                    Component.literal("pose " + words + " was not refused"));
        }

        void assertNoWatch() {
            for (String words : new String[] {"roar", "roar 20", "stop"}) {
                refusal(words, DebugPoseCommand.NO_WATCH_KEY);
            }
        }

        /** Returns what the game offers behind {@code debug pose} and these letters. */
        Set<String> suggestions(String letters) {
            CommandDispatcher<CommandSourceStack> commands = dispatcher(this.helper);
            Set<String> texts = new TreeSet<>();
            for (Suggestion suggestion :
                    commands.getCompletionSuggestions(
                                    commands.parse("projectnublar debug pose " + letters, source()))
                            .join()
                            .getList()) {
                texts.add(suggestion.getText());
            }
            return texts;
        }

        /** Returns the previews that the server sent to the operator, the oldest first. */
        List<ClipPreviewPayload> sent() {
            var connection =
                    (MachineFrameworkGameTests.RecordingPacketListener) this.operator.connection;
            List<ClipPreviewPayload> previews = new ArrayList<>();
            for (Packet<?> packet : connection.sent()) {
                if (packet instanceof ClientboundCustomPayloadPacket custom
                        && custom.payload() instanceof ClipPreviewPayload preview) {
                    previews.add(preview);
                }
            }
            return previews;
        }
    }
}
