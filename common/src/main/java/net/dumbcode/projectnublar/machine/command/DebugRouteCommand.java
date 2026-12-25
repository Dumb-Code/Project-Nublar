package net.dumbcode.projectnublar.machine.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RoutePins;
import net.dumbcode.projectnublar.entity.dinosaur.ai.RouteReport;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /projectnublar debug route pin <x y z>}, {@code again} and {@code clear} (F2.2): asks a
 * way for one dinosaur, and asks for it again, so an operator sees whether a change in the world
 * changed the route. The animal is the one at which the operator looks, up to {@value
 * #REACH_BLOCKS} blocks away. One that he watches ({@link DebugWatches}) does not count.
 *
 * <p>An ask only looks ({@link SearchControl#inspect}): the animal walks on as before. It takes one
 * place of the path budget of the level. The pins are in {@link RoutePins}. Only the operator who
 * runs the command gets the answer.
 */
public final class DebugRouteCommand {
    private static final String KEYS = "commands.projectnublar.debug.route.";

    /** The first answer to {@code pin}; its arguments are the place and the animal's name. */
    public static final String PIN_KEY = KEYS + "pin";

    /** The answer to {@code clear}; its argument is the animal's name. */
    public static final String CLEAR_KEY = KEYS + "clear";

    /**
     * The route of an ask that comes to the place; its arguments are the number of places and the
     * last one.
     */
    public static final String REACHES_KEY = KEYS + "reaches";

    /** The route of an ask that does not come to the place; the arguments are the same. */
    public static final String ENDS_KEY = KEYS + "ends";

    /**
     * How the search of an ask ended: at the goal. Its arguments are the number of places at which
     * it looked, and the limit.
     */
    public static final String EXIT_REACHED_KEY = KEYS + "exit.reached";

    /** {@link #EXIT_REACHED_KEY} for a search that stopped at its limit. */
    public static final String EXIT_LIMIT_KEY = KEYS + "exit.limit";

    /** {@link #EXIT_REACHED_KEY} for a search that had no place left. */
    public static final String EXIT_NO_MORE_KEY = KEYS + "exit.no_more";

    /** The route is that of the ask before. */
    public static final String SAME_KEY = KEYS + "same";

    /** The route is another one; its argument is the number of the first place that differs. */
    public static final String DIFFERS_KEY = KEYS + "differs";

    /**
     * The routes differ behind the places that are kept; its arguments are the number of those, the
     * number of places now and the one before.
     */
    public static final String DIFFERS_LATER_KEY = KEYS + "differs_later";

    /** The answer when the animal can plan no path now; its argument is the animal's name. */
    public static final String NO_PATH_KEY = KEYS + "no_path";

    /** The failure of an ask when the path budget of this tick is spent. */
    public static final String BUDGET_KEY = KEYS + "budget";

    /** The failure of {@code again} and {@code clear} with no pin; its argument is the name. */
    public static final String NO_PIN_KEY = KEYS + "no_pin";

    /** The failure when the operator looks at no dinosaur; its argument is the reach. */
    public static final String NO_ANIMAL_KEY = KEYS + "no_animal";

    private static final int REACH_BLOCKS = 32;
    private static final String PLACE_ARGUMENT = "place";

    private static final SimpleCommandExceptionType NO_ANIMAL =
            new SimpleCommandExceptionType(Component.translatable(NO_ANIMAL_KEY, REACH_BLOCKS));
    private static final DynamicCommandExceptionType NO_PIN =
            new DynamicCommandExceptionType(name -> Component.translatable(NO_PIN_KEY, name));

    static {
        LevelWork.everyTick(RoutePins::tick);
    }

    private DebugRouteCommand() {
        throw new AssertionError("No DebugRouteCommand instances");
    }

    /** Returns the {@code route} node, a child of {@link PresetCommand#node}. */
    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("route")
                .then(
                        Commands.literal("pin")
                                .then(
                                        Commands.argument(
                                                        PLACE_ARGUMENT, BlockPosArgument.blockPos())
                                                .executes(DebugRouteCommand::pin)))
                .then(Commands.literal("again").executes(DebugRouteCommand::again))
                .then(Commands.literal("clear").executes(DebugRouteCommand::clear));
    }

    private static int pin(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer operator = source.getPlayerOrException();
        Dinosaur animal = animalOf(operator);
        BlockPos place =
                BlockPosArgument.getLoadedBlockPos(context, operator.level(), PLACE_ARGUMENT);
        RoutePins.pin(animal, place);
        source.sendSuccess(
                () ->
                        Component.translatable(
                                PIN_KEY, place.toShortString(), animal.getDisplayName()),
                false);
        return ask(source, animal, place);
    }

    private static int again(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Dinosaur animal = animalOf(source.getPlayerOrException());
        BlockPos place = RoutePins.placeOf(animal);
        if (place == null) {
            throw NO_PIN.create(animal.getDisplayName());
        }
        if (!animal.level().hasChunkAt(place)) {
            // No search runs there, so there is no route to compare with the last one.
            throw BlockPosArgument.ERROR_NOT_LOADED.create();
        }
        return ask(source, animal, place);
    }

    private static int clear(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Dinosaur animal = animalOf(source.getPlayerOrException());
        if (!RoutePins.clear(animal)) {
            throw NO_PIN.create(animal.getDisplayName());
        }
        source.sendSuccess(() -> Component.translatable(CLEAR_KEY, animal.getDisplayName()), false);
        return 1;
    }

    private static Dinosaur animalOf(ServerPlayer operator) throws CommandSyntaxException {
        Dinosaur animal = PresetCommand.inSight(operator, operator.pick(REACH_BLOCKS, 1, false));
        if (animal == null) {
            throw NO_ANIMAL.create();
        }
        return animal;
    }

    /** Asks for the route once and answers what it is, and how it differs from the last one. */
    private static int ask(CommandSourceStack source, Dinosaur animal, BlockPos place) {
        SearchControl search = SearchControl.of(animal);
        RouteReport report = search == null ? RouteReport.NO_PATH : search.inspect(place);
        if (report.result() == SearchResult.REFUSED) {
            source.sendFailure(Component.translatable(BUDGET_KEY));
            return 0;
        }
        RouteReport before = RoutePins.keep(animal, report);
        if (report.result() == SearchResult.PATH) {
            source.sendSuccess(() -> routeLine(report), false);
            source.sendSuccess(() -> searchLine(report), false);
        } else {
            source.sendSuccess(
                    () -> Component.translatable(NO_PATH_KEY, animal.getDisplayName()), false);
        }
        if (before != null) {
            source.sendSuccess(() -> comparison(report, before), false);
        }
        return 1;
    }

    private static Component routeLine(RouteReport report) {
        BlockPos end = report.route().end();
        return Component.translatable(
                report.reaches() ? REACHES_KEY : ENDS_KEY,
                report.route().count(),
                end == null ? "-" : end.toShortString());
    }

    private static Component searchLine(RouteReport report) {
        String key =
                switch (report.exit()) {
                    case REACHED -> EXIT_REACHED_KEY;
                    case LIMIT -> EXIT_LIMIT_KEY;
                    case NO_MORE_PLACES -> EXIT_NO_MORE_KEY;
                };
        return Component.translatable(key, report.placesLookedAt(), report.placeLimit());
    }

    private static Component comparison(RouteReport now, RouteReport before) {
        int different = now.firstDifference(before);
        if (different == RouteReport.SAME_ROUTE) {
            return Component.translatable(SAME_KEY);
        }
        return different <= RouteReport.KEPT_PLACES
                ? Component.translatable(DIFFERS_KEY, different)
                : Component.translatable(
                        DIFFERS_LATER_KEY,
                        RouteReport.KEPT_PLACES,
                        now.route().count(),
                        before.route().count());
    }
}
