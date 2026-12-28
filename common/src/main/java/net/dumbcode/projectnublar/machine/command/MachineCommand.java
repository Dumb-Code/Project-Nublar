package net.dumbcode.projectnublar.machine.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.machine.InstantFinish;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The tester commands, all for permission level 2 (game masters; the requirement sits on each
 * subcommand of {@code /projectnublar}, so a later one of another package keeps its own). Under
 * {@code /projectnublar machine} (the machine framework, T11):
 * <ul>
 * <li>{@code turbo on|off}: turns {@link MachineTurbo} on or off; the answer names the new
 * state.</li>
 * <li>{@code rig <machine>}: runs the definition's {@code rig} hook on the nearest machine of
 * that name whose master cell centre is at most {@link #RIG_REACH_BLOCKS} blocks from the
 * source; it fails when there is none. It loads no chunk.</li>
 * <li>{@code kit}: gives the player each machine part, upgrade and filter available in play.
 * What does not fit drops at the player.</li>
 * <li>{@code layout <machine>}: sends the machine's slot layout
 * ({@code MachineLayout.describe()}) to the source.</li>
 * <li>{@code finish}: ends the runs of the machine that the player looks at
 * ({@link InstantFinish}; any block of the machine will do), or hatches the placed egg that the
 * player looks at.</li>
 * </ul>
 * {@code <machine>} is a machine name of {@link MachineDefinitions}, which the command suggests.
 * <p>
 * {@code /projectnublar drive <dinosaur>} gives the player who runs it a Hard Drive that opens
 * every edit of that dinosaur ({@link TesterDrive}). {@code <dinosaur>} is the entity id's path,
 * such as {@code gallimimus}, which the command suggests.
 * <p>
 * {@code /projectnublar debug} has {@code preset <variant id>} ({@link PresetCommand}),
 * {@code spawn <species>} ({@link DebugSpawnCommand}) and {@code watch <entity>}
 * ({@link DebugWatchCommand}).
 * <p>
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
    /** The answer to {@code finish}; its argument is the number of runs. */
    public static final String FINISH_DONE_KEY = "commands.projectnublar.machine.finish.done";
    /** The failure of {@code finish} on a machine or an egg that runs nothing. */
    public static final String FINISH_NOTHING_KEY = "commands.projectnublar.machine.finish.nothing";
    /** The failure of {@code finish} when the player looks at no machine and no egg in reach. */
    public static final String FINISH_NO_MACHINE_KEY =
            "commands.projectnublar.machine.finish.no_machine";
    /** The answer to {@code drive}; its argument is the dinosaur's name. */
    public static final String DRIVE_KEY = "commands.projectnublar.drive.success";
    /** The failure for a name that no dinosaur has; its argument is the name. */
    public static final String UNKNOWN_DINOSAUR_KEY = "commands.projectnublar.drive.unknown";

    private static final String MACHINE_ARGUMENT = "machine";
    private static final String DINOSAUR_ARGUMENT = "dinosaur";
    private static final double RIG_REACH_SQUARED = (double) RIG_REACH_BLOCKS * RIG_REACH_BLOCKS;
    private static final DynamicCommandExceptionType UNKNOWN_MACHINE =
            new DynamicCommandExceptionType(name -> Component.translatable(UNKNOWN_KEY, name));
    private static final DynamicCommandExceptionType UNKNOWN_DINOSAUR =
            new DynamicCommandExceptionType(
                    name -> Component.translatable(UNKNOWN_DINOSAUR_KEY, name));

    private MachineCommand() {
        throw new AssertionError("No instances");
    }

    /**
     * Registers {@code /projectnublar machine} with its five subcommands,
     * {@code /projectnublar drive} and {@code /projectnublar debug}.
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
                                .then(machineArgument().executes(MachineCommand::sendLayout)))
                        .then(Commands.literal("finish")
                                .executes(MachineCommand::finish)))
                .then(Commands.literal("drive")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(dinosaurArgument(DINOSAUR_ARGUMENT)
                                .executes(MachineCommand::giveDrive)))
                .then(PresetCommand.node()
                        .then(DebugSpawnCommand.node())
                        .then(DebugWatchCommand.node())
                        .then(DebugRouteCommand.node())
                        .then(DebugPoseCommand.node())));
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

    /** Returns the parts and upgrades in the order the kit gives them to the player. */
    private static List<Item> kitItems() {
        List<Item> kit = new ArrayList<>();
        for (MachineRegistration<?> registration : MachineDefinitions.all()) {
            if (registration.definition().name().startsWith("gametest_")) {
                continue;
            }
            for (Supplier<MachinePartItem> part : registration.partItems()) {
                kit.add(part.get());
            }
        }
        for (var part : ItemInit.ADVANCED_GENERATOR_PARTS) {
            kit.add(part.get());
        }
        kit.add(ItemInit.IRON_COMPUTER_CHIP.get());
        kit.add(ItemInit.GOLD_COMPUTER_CHIP.get());
        kit.add(ItemInit.DIAMOND_COMPUTER_CHIP.get());
        kit.add(ItemInit.IRON_TANK_UPGRADE.get());
        kit.add(ItemInit.GOLD_TANK_UPGRADE.get());
        kit.add(ItemInit.DIAMOND_TANK_UPGRADE.get());
        kit.add(ItemInit.NETHERITE_TANK_UPGRADE.get());
        kit.add(ItemInit.WARM_BULB.get());
        kit.add(ItemInit.WARMER_BULB.get());
        kit.add(ItemInit.HOT_BULB.get());
        kit.add(ItemInit.SMALL_CONTAINER_UPGRADE.get());
        kit.add(ItemInit.LARGE_CONTAINER_UPGRADE.get());
        kit.add(ItemInit.IRON_FILTER.get());
        kit.add(ItemInit.GOLD_FILTER.get());
        kit.add(ItemInit.DIAMOND_FILTER.get());
        kit.add(ItemInit.LEVELING_SENSOR.get());
        return kit;
    }

    private static int sendLayout(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        String layout = machine(context).definition().layout().describe();
        context.getSource().sendSuccess(() -> Component.literal(layout), false);
        return 1;
    }

    private static int finish(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        OptionalInt runs = finishInSight(source.getPlayerOrException());
        if (runs.isEmpty()) {
            source.sendFailure(Component.translatable(FINISH_NO_MACHINE_KEY));
            return 0;
        }
        int count = runs.getAsInt();
        if (count == 0) {
            source.sendFailure(Component.translatable(FINISH_NOTHING_KEY));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(FINISH_DONE_KEY, count), true);
        return count;
    }

    /**
     * Ends the runs of what the player looks at, up to the player's block reach: a placed egg, or
     * else the machine of the block behind it. An egg keeps its normal chance to fail.
     *
     * @param player the player who looks
     * @return how many runs it ended, 0 for a broken egg or one with no room; empty when the player
     *         looks at no egg and no machine with timed runs
     */
    public static OptionalInt finishInSight(Player player) {
        HitResult look = lookOf(player);
        if (entityInSight(player, look, PlacedEggEntity.class::isInstance)
                instanceof PlacedEggEntity egg) {
            return OptionalInt.of(switch (egg.completeHatchNow()) {
                case HATCHED, FAILED -> 1;
                case NO_ROOM, IGNORED -> 0;
            });
        }
        return look instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? finishRuns(player.level(), hit.getBlockPos())
                : OptionalInt.empty();
    }

    /**
     * Returns the block that the player looks at, up to the player's block reach: the look of
     * {@code machine finish} and {@code debug preset}.
     *
     * @param player the player who looks
     * @return the hit; a miss when no block is in reach
     */
    static HitResult lookOf(Player player) {
        return player.pick(player.blockInteractionRange(), 1, false);
    }

    /**
     * Returns the nearest entity that the player looks at on the ray of {@code look}, which ends at
     * the block in sight, so a wall hides what stands behind it.
     *
     * @param player the player who looks
     * @param look the player's look ({@link #lookOf})
     * @param matching which entities count
     * @return the entity; null for none
     */
    static @Nullable Entity entityInSight(
            Player player, HitResult look, Predicate<Entity> matching) {
        Vec3 from = player.getEyePosition();
        Vec3 to = look.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, from, to,
                new AABB(from, to).inflate(1), matching, from.distanceToSqr(to));
        return entity == null ? null : entity.getEntity();
    }

    /**
     * Ends the runs of the machine that the block at {@code pos} belongs to: the work of
     * {@code machine finish} for the block that the player looks at.
     *
     * @param level the server level
     * @param pos   any block of the machine, also a part
     * @return how many runs it moved to their end ({@link InstantFinish#finishRunsNow}); empty
     *         when the block belongs to no machine with timed runs
     */
    public static OptionalInt finishRuns(Level level, BlockPos pos) {
        BlockPos owner = ownerOf(level, pos);
        return owner != null && level.getBlockEntity(owner) instanceof InstantFinish machine
                ? OptionalInt.of(machine.finishRunsNow())
                : OptionalInt.empty();
    }

    /**
     * Returns the block that holds the block entity for {@code pos}: the master of a framework
     * part, the core of an Egg Printer or Incubator block, else {@code pos}; null when the master
     * or the core is gone or not loaded.
     */
    private static @Nullable BlockPos ownerOf(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof MachinePartBlock) {
            return MachineBlock.findMaster(level, pos, state);
        }
        return block instanceof MultiEntityBlock
                ? MultiEntityBlock.findCore(level, pos, state)
                : pos;
    }

    /**
     * Returns an argument that takes and suggests the path of a dinosaur's entity id.
     *
     * @param name the argument's name, for {@link #dinosaur}
     */
    static RequiredArgumentBuilder<CommandSourceStack, String> dinosaurArgument(String name) {
        return Commands.argument(name, StringArgumentType.word())
                .suggests((context, builder) ->
                        SharedSuggestionProvider.suggest(dinosaurs().keySet(), builder));
    }

    /** Returns the mod's dinosaurs by the path of their entity id, in register order. */
    private static Map<String, EntityType<?>> dinosaurs() {
        Map<String, EntityType<?>> byName = new LinkedHashMap<>();
        for (RegistrySupplier<EntityType<?>> entry : EntityInit.ENTITIES) {
            if (DefaultBase.isDinosaur(entry.get())) {
                byName.put(entry.getId().getPath(), entry.get());
            }
        }
        return byName;
    }

    /**
     * Returns the dinosaur that a {@link #dinosaurArgument} names.
     *
     * @param context the command
     * @param argument the argument's name
     * @return the dinosaur's entity type
     * @throws CommandSyntaxException if no dinosaur of the mod has the name
     */
    static EntityType<?> dinosaur(CommandContext<CommandSourceStack> context, String argument)
            throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, argument);
        EntityType<?> dinosaur = dinosaurs().get(name);
        if (dinosaur == null) {
            throw UNKNOWN_DINOSAUR.create(name);
        }
        return dinosaur;
    }

    private static int giveDrive(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        EntityType<?> dinosaur = dinosaur(context, DINOSAUR_ARGUMENT);
        ServerPlayer player = context.getSource().getPlayerOrException();
        player.getInventory().placeItemBackInInventory(
                TesterDrive.of(dinosaur, GeneTable.current(), NublarConfig.editing().gates()));
        context.getSource().sendSuccess(
                () -> Component.translatable(DRIVE_KEY, dinosaur.getDescription()), true);
        return 1;
    }
}
