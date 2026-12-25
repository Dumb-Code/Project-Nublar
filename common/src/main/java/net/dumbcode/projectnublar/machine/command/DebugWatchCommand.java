package net.dumbcode.projectnublar.machine.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * {@code /projectnublar debug watch <entity>} and {@code debug watch clear}: marks one dinosaur for
 * the operator who runs it ({@link DebugWatches}). {@code debug preset} reads that animal, wherever
 * the operator looks.
 */
public final class DebugWatchCommand {
    /** The answer to a new watch; its argument is the animal's name. */
    public static final String WATCH_KEY = "commands.projectnublar.debug.watch.success";

    /** The answer to {@code clear}. */
    public static final String CLEAR_KEY = "commands.projectnublar.debug.watch.clear";

    /** The failure of {@code clear} with no watch. */
    public static final String NONE_KEY = "commands.projectnublar.debug.watch.none";

    /** The failure for an entity that is no dinosaur; its argument is the entity's name. */
    public static final String NOT_DINOSAUR_KEY = "commands.projectnublar.debug.watch.not_dinosaur";

    /** The failure for an animal in another dimension; its argument is the animal's name. */
    public static final String OTHER_DIMENSION_KEY =
            "commands.projectnublar.debug.watch.other_dimension";

    private static final String ENTITY_ARGUMENT = "entity";

    private DebugWatchCommand() {
        throw new AssertionError("No DebugWatchCommand instances");
    }

    /** Returns the {@code watch} node, a child of {@link PresetCommand#node}. */
    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("watch")
                .then(Commands.literal("clear").executes(DebugWatchCommand::clear))
                .then(
                        Commands.argument(ENTITY_ARGUMENT, EntityArgument.entity())
                                .executes(DebugWatchCommand::watch));
    }

    private static int watch(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer operator = source.getPlayerOrException();
        Entity entity = EntityArgument.getEntity(context, ENTITY_ARGUMENT);
        // The entity in sight can be a part of the body of an animal.
        Dinosaur animal = PresetCommand.dinosaurOf(entity);
        if (animal == null) {
            source.sendFailure(Component.translatable(NOT_DINOSAUR_KEY, entity.getDisplayName()));
            return 0;
        }
        if (animal.level() != operator.level()) {
            source.sendFailure(
                    Component.translatable(OTHER_DIMENSION_KEY, animal.getDisplayName()));
            return 0;
        }
        DebugWatches.watch(operator, animal);
        source.sendSuccess(() -> Component.translatable(WATCH_KEY, animal.getDisplayName()), false);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!DebugWatches.clear(source.getPlayerOrException())) {
            source.sendFailure(Component.translatable(NONE_KEY));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(CLEAR_KEY), false);
        return 1;
    }
}
