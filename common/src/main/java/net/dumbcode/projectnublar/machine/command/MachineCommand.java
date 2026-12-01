package net.dumbcode.projectnublar.machine.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The tester commands of the machine framework (T11), all under {@code /projectnublar machine}
 * and all for permission level 2 (game masters; the requirement sits on {@code machine}, so a
 * later {@code /projectnublar} subcommand of another package keeps its own):
 * <ul>
 * <li>{@code turbo on|off}: turns {@link MachineTurbo} on or off; the answer names the new
 * state.</li>
 * <li>{@code rig <machine>}: runs the definition's {@code rig} hook on the nearest machine of
 * that name whose master cell centre is at most {@link #RIG_REACH_BLOCKS} blocks from the
 * source; it fails when there is none. It loads no chunk.</li>
 * <li>{@code kit}: gives the player who runs it one of each part item of every framework machine,
 * the three computer chips and the four tank upgrades; what does not fit drops at the
 * player.</li>
 * <li>{@code layout <machine>}: sends the machine's slot layout
 * ({@code MachineLayout.describe()}) to the source.</li>
 * </ul>
 * {@code <machine>} is a machine name of {@link MachineDefinitions}, which the command suggests.
 * Each loader calls {@link #register} from its command registration event.
 */
public final class MachineCommand {
    /** How far from the source {@code rig} looks for a machine, in blocks. */
    public static final int RIG_REACH_BLOCKS = 8;
    /** The answer to {@code turbo on}; its argument is the turbo run time in ticks. */
    public static final String TURBO_ON_KEY = "commands.projectnublar.machine.turbo.on";
    /** The answer to {@code turbo off}. */
    public static final String TURBO_OFF_KEY = "commands.projectnublar.machine.turbo.off";
    /** The answer to {@code rig}; its arguments are the machine's name and x, y, z. */
    public static final String RIG_KEY = "commands.projectnublar.machine.rig.success";
    /** The failure of {@code rig}; its arguments are the machine's name and the reach. */
    public static final String RIG_NONE_KEY = "commands.projectnublar.machine.rig.none";
    /** The answer to {@code kit}; its argument is the number of items. */
    public static final String KIT_KEY = "commands.projectnublar.machine.kit.success";
    /** The failure for a machine name that no machine has; its argument is the name. */
    public static final String UNKNOWN_KEY = "commands.projectnublar.machine.unknown";

    private static final String MACHINE_ARGUMENT = "machine";
    private static final double RIG_REACH_SQUARED = (double) RIG_REACH_BLOCKS * RIG_REACH_BLOCKS;
    private static final DynamicCommandExceptionType UNKNOWN_MACHINE =
            new DynamicCommandExceptionType(name -> Component.translatable(UNKNOWN_KEY, name));

    private MachineCommand() {
        throw new AssertionError("No instances");
    }

    /**
     * Registers {@code /projectnublar machine} with its four subcommands.
     *
     * @param dispatcher the server's command dispatcher
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(Constants.MODID)
                .then(Commands.literal("machine")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("turbo")
                                .then(Commands.literal("on")
                                        .executes(context -> setTurbo(context, true)))
                                .then(Commands.literal("off")
                                        .executes(context -> setTurbo(context, false))))
                        .then(Commands.literal("rig")
                                .then(machineArgument().executes(MachineCommand::rig)))
                        .then(Commands.literal("kit")
                                .executes(MachineCommand::giveKit))
                        .then(Commands.literal("layout")
                                .then(machineArgument().executes(MachineCommand::sendLayout)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> machineArgument() {
        return Commands.argument(MACHINE_ARGUMENT, StringArgumentType.word())
                .suggests((context, builder) ->
                        SharedSuggestionProvider.suggest(machineNames(), builder));
    }

    private static List<String> machineNames() {
        List<String> names = new ArrayList<>();
        for (MachineRegistration<?> registration : MachineDefinitions.all()) {
            names.add(registration.definition().name());
        }
        return names;
    }

    /** Returns the registration that the {@code <machine>} argument names. */
    private static MachineRegistration<?> machine(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, MACHINE_ARGUMENT);
        MachineRegistration<?> registration = MachineDefinitions.get(name);
        if (registration == null) {
            throw UNKNOWN_MACHINE.create(name);
        }
        return registration;
    }

    private static int setTurbo(CommandContext<CommandSourceStack> context, boolean on) {
        MachineTurbo.set(on);
        Component answer = on
                ? Component.translatable(TURBO_ON_KEY, MachineTurbo.RUN_TIME_TICKS)
                : Component.translatable(TURBO_OFF_KEY);
        context.getSource().sendSuccess(() -> answer, true);
        return 1;
    }

    private static int rig(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        MachineRegistration<?> registration = machine(context);
        CommandSourceStack source = context.getSource();
        Component name = registration.block().get().getName();
        MachineBlockEntity nearest = findNearest(source.getLevel(), source.getPosition(),
                registration.definition());
        if (nearest == null) {
            source.sendFailure(Component.translatable(RIG_NONE_KEY, name, RIG_REACH_BLOCKS));
            return 0;
        }
        registration.definition().rig().accept(nearest);
        BlockPos pos = nearest.getBlockPos();
        source.sendSuccess(() -> Component.translatable(RIG_KEY, name, pos.getX(), pos.getY(),
                pos.getZ()), true);
        return 1;
    }

    /**
     * Returns the machine of the definition whose master cell centre is nearest to {@code from}
     * and at most {@link #RIG_REACH_BLOCKS} blocks away; null for none. It reads only loaded
     * chunks.
     */
    private static @Nullable MachineBlockEntity findNearest(ServerLevel level, Vec3 from,
            MachineDefinition definition) {
        MachineBlockEntity nearest = null;
        double nearestSquared = RIG_REACH_SQUARED;
        int minChunkX = SectionPos.blockToSectionCoord(from.x - RIG_REACH_BLOCKS);
        int maxChunkX = SectionPos.blockToSectionCoord(from.x + RIG_REACH_BLOCKS);
        int minChunkZ = SectionPos.blockToSectionCoord(from.z - RIG_REACH_BLOCKS);
        int maxChunkZ = SectionPos.blockToSectionCoord(from.z + RIG_REACH_BLOCKS);
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof MachineBlockEntity machine)
                            || machine.definition() != definition) {
                        continue;
                    }
                    double squared = Vec3.atCenterOf(machine.getBlockPos()).distanceToSqr(from);
                    if (squared <= nearestSquared) {
                        nearest = machine;
                        nearestSquared = squared;
                    }
                }
            }
        }
        return nearest;
    }

    private static int giveKit(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        List<Item> kit = kitItems();
        for (Item item : kit) {
            player.getInventory().placeItemBackInInventory(new ItemStack(item));
        }
        int count = kit.size();
        context.getSource().sendSuccess(() -> Component.translatable(KIT_KEY, count), true);
        return count;
    }

    /**
     * Returns the kit: one of each part item of every framework machine, then the iron, gold and
     * diamond computer chips and the iron, gold, diamond and netherite tank upgrades.
     */
    private static List<Item> kitItems() {
        List<Item> kit = new ArrayList<>();
        for (MachineRegistration<?> registration : MachineDefinitions.all()) {
            for (Supplier<MachinePartItem> part : registration.partItems()) {
                kit.add(part.get());
            }
        }
        kit.add(ItemInit.IRON_COMPUTER_CHIP.get());
        kit.add(ItemInit.GOLD_COMPUTER_CHIP.get());
        kit.add(ItemInit.DIAMOND_COMPUTER_CHIP.get());
        kit.add(ItemInit.IRON_TANK_UPGRADE.get());
        kit.add(ItemInit.GOLD_TANK_UPGRADE.get());
        kit.add(ItemInit.DIAMOND_TANK_UPGRADE.get());
        kit.add(ItemInit.NETHERITE_TANK_UPGRADE.get());
        return kit;
    }

    private static int sendLayout(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        String layout = machine(context).definition().layout().describe();
        context.getSource().sendSuccess(() -> Component.literal(layout), false);
        return 1;
    }
}
