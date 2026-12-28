package net.dumbcode.projectnublar.machine.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.network.s2c.ClipPreviewPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /projectnublar debug pose <clip> [ticks]} and {@code debug pose stop} (F1.15): plays one
 * clip on the animal that the operator watches ({@link DebugWatches}), on the operator's screen
 * only. With no ticks the clip plays for its own length, at most {@value
 * ClipPreviewPayload#MAX_PREVIEW_TICKS} ticks.
 *
 * <p>The clips are those in the animation file of the model that the animal draws now. A name with
 * a space or a slash stands in quotes. The server changes nothing and keeps nothing: the animal
 * goes on with what it does.
 */
public final class DebugPoseCommand {
    private static final String KEYS = "commands.projectnublar.debug.pose.";

    /** The failure with no watched animal, also of {@code stop}. */
    public static final String NO_WATCH_KEY = KEYS + "no_watch";

    /**
     * The failure for a clip that the model does not have; its arguments are the model's name, the
     * clip and some of the names that the model has.
     */
    public static final String UNKNOWN_KEY = KEYS + "unknown";

    /** The failure for ticks out of the limits; its arguments are the ticks and the most. */
    public static final String TICKS_KEY = KEYS + "ticks";

    /** The failure with no ticks for a clip that has no length; its argument is the clip. */
    public static final String NO_LENGTH_KEY = KEYS + "no_length";

    /** How many names the failure for an unknown clip lists at most. */
    private static final int LISTED_NAMES = 10;

    private static final String CLIP_ARGUMENT = "clip";
    private static final String TICKS_ARGUMENT = "ticks";

    private static final SimpleCommandExceptionType NO_WATCH =
            new SimpleCommandExceptionType(Component.translatable(NO_WATCH_KEY));
    private static final Dynamic3CommandExceptionType UNKNOWN =
            new Dynamic3CommandExceptionType((model, clip, names) ->
                    Component.translatable(UNKNOWN_KEY, model, clip, names));
    private static final Dynamic2CommandExceptionType BAD_TICKS =
            new Dynamic2CommandExceptionType(
                    (ticks, most) -> Component.translatable(TICKS_KEY, ticks, most));
    private static final DynamicCommandExceptionType NO_LENGTH =
            new DynamicCommandExceptionType(clip -> Component.translatable(NO_LENGTH_KEY, clip));

    private DebugPoseCommand() {
        throw new AssertionError("No DebugPoseCommand instances");
    }

    /** Returns the {@code pose} node, a child of {@link PresetCommand#node}. */
    static LiteralArgumentBuilder<CommandSourceStack> node() {
        // The ticks have no limits here: the command has its own answer for a number out of them.
        return Commands.literal("pose")
                .then(Commands.literal("stop").executes(DebugPoseCommand::stop))
                .then(
                        Commands.argument(CLIP_ARGUMENT, StringArgumentType.string())
                                .suggests(DebugPoseCommand::suggestClips)
                                .executes(DebugPoseCommand::playWhole)
                                .then(
                                        Commands.argument(
                                                        TICKS_ARGUMENT,
                                                        IntegerArgumentType.integer())
                                                .executes(DebugPoseCommand::playForTicks)));
    }

    private static int playWhole(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer operator = context.getSource().getPlayerOrException();
        Dinosaur animal = watchedBy(operator);
        String clip = clipOf(context, animal);
        double seconds = DinoAnimationLengths.clipSeconds(animal.drawnModel(), clip);
        int ticks = AnimationChoice.ticks(seconds);
        if (ticks == AnimationChoice.LENGTH_UNKNOWN) {
            throw NO_LENGTH.create(clip);
        }
        return send(
                operator,
                new ClipPreviewPayload(
                        animal.getId(),
                        clip,
                        Math.min(ticks, ClipPreviewPayload.MAX_PREVIEW_TICKS)));
    }

    private static int playForTicks(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer operator = context.getSource().getPlayerOrException();
        Dinosaur animal = watchedBy(operator);
        String clip = clipOf(context, animal);
        int ticks = IntegerArgumentType.getInteger(context, TICKS_ARGUMENT);
        if (ticks < 1 || ticks > ClipPreviewPayload.MAX_PREVIEW_TICKS) {
            throw BAD_TICKS.create(ticks, ClipPreviewPayload.MAX_PREVIEW_TICKS);
        }
        return send(operator, new ClipPreviewPayload(animal.getId(), clip, ticks));
    }

    private static int stop(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer operator = context.getSource().getPlayerOrException();
        return send(operator, ClipPreviewPayload.stop(watchedBy(operator).getId()));
    }

    private static int send(ServerPlayer operator, ClipPreviewPayload payload) {
        Services.NETWORK.sendToPlayer(operator, payload);
        return Command.SINGLE_SUCCESS;
    }

    private static Dinosaur watchedBy(ServerPlayer operator) throws CommandSyntaxException {
        Dinosaur animal = DebugWatches.watched(operator);
        if (animal == null) {
            throw NO_WATCH.create();
        }
        return animal;
    }

    /** Returns the clip that the operator names, which the model of the animal has. */
    private static String clipOf(CommandContext<CommandSourceStack> context, Dinosaur animal)
            throws CommandSyntaxException {
        String clip = StringArgumentType.getString(context, CLIP_ARGUMENT);
        Identifier model = animal.drawnModel();
        Set<String> names = DinoAnimationLengths.clipNames(model);
        if (!names.contains(clip)) {
            throw UNKNOWN.create(model.getPath(), clip, listOf(names));
        }
        return clip;
    }

    /** Returns the first names of a file as an operator types them, with a sign for more. */
    private static String listOf(Set<String> names) {
        List<String> first =
                names.stream()
                        .sorted()
                        .limit(LISTED_NAMES)
                        .map(StringArgumentType::escapeIfRequired)
                        .toList();
        String list = String.join(", ", first);
        return names.size() > LISTED_NAMES ? list + ", ..." : list;
    }

    /** Suggests the clips of the watched animal, in quotes where the command needs them. */
    private static CompletableFuture<Suggestions> suggestClips(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        ServerPlayer operator = context.getSource().getPlayer();
        Dinosaur animal = operator == null ? null : DebugWatches.watched(operator);
        if (animal == null) {
            return builder.buildFuture();
        }
        return SharedSuggestionProvider.suggest(
                DinoAnimationLengths.clipNames(animal.drawnModel()).stream()
                        .map(StringArgumentType::escapeIfRequired),
                builder);
    }
}
