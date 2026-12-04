package net.dumbcode.projectnublar.energy;

import fuzs.forgeconfigapiport.fabric.api.v5.ModConfigEvents;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.config.ModConfig;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

/**
 * The Fabric switch for {@code power.team_reborn_energy_bridge}, and the Team Reborn Energy
 * provider at every block of a machine. The value is read once, when the common config file loads
 * at game start.
 *
 * <p>When the key is {@code true}, Balm's Team Reborn Energy fallback offers the energy of every
 * Nublar storage block to other mods. Balm finds the storage through the block entity, and of a
 * machine (Processor, Sequencer, Egg Printer, Incubator) only the core block has one, so this class
 * gives the four machine blocks a provider of their own: at a non-core block it answers with the
 * lookup at the machine's core, so a cable that touches any face of a machine reaches the core's
 * storage through Balm's fallback, the single source of that storage. At the core it returns null
 * and Balm's fallback answers, as before.
 *
 * <p>A framework machine ({@code net.dumbcode.projectnublar.machine}) needs no provider of its own
 * while the key is {@code true}: each of its cells has a block entity that hands out the master's
 * storage, so Balm's fallback answers at every cell.
 *
 * <p>When the key is {@code false}, every block of the four machines, the other three Nublar
 * storage block entities, and the master and part block entities of every framework machine
 * ({@code MachineDefinitions.all()}) get an explicit {@code EnergyStorage.SIDED} provider that
 * returns {@link EnergyStorage#EMPTY}. Fabric API's {@code BlockApiLookupImpl.find} asks the
 * block's own provider first and goes on to the fallback providers when that one returns null, so
 * a null provider would let Balm's fallback serve every Nublar storage. A non-null {@code EMPTY}
 * stops the lookup there. A Team Reborn Energy cable can still draw a connection to a Nublar
 * block, but no energy moves: {@code EMPTY} accepts and gives nothing. A block has one provider at
 * most: Fabric API keeps the first registration for a block and ignores a later one with a
 * warning, so the machine blocks are registered once, by block, in either case.
 *
 * <p>The switch never touches Nublar-to-Nublar power: the power network fills Nublar blocks
 * through their own storages in common code, not through this lookup. The power conduit, the
 * GameTest consumer and the GameTest cable offer no storage to any lookup, so they need no entry
 * here. {@code FabricPlatformHelper.insertEnergy} and {@code extractEnergy} read
 * {@link #bridgeEnabled()}, so the bridge is off in both directions. NeoForge ignores the key.
 */
public final class TeamRebornEnergySwitch {

    private static boolean loaded;
    private static boolean bridgeEnabled = true;

    /**
     * Subscribes to the loading of the common config file. Call it before the file is registered:
     * Forge Config API Port loads a common config, and fires its loading event, inside
     * {@code ConfigRegistry.register}. The blocks and block entity types must be registered
     * already.
     */
    public static void init() {
        ModConfigEvents.loading(Constants.MODID).register(TeamRebornEnergySwitch::onConfigLoading);
    }

    /**
     * Reads the switch at the first load of the common config file and registers the providers
     * that it calls for (see the class Javadoc). Later loads and other files, the server file
     * included, change nothing.
     */
    private static void onConfigLoading(ModConfig config) {
        if (loaded || config.getSpec() != NublarConfig.COMMON_SPEC) {
            return;
        }
        loaded = true;
        bridgeEnabled = NublarConfig.teamRebornEnergyBridge();
        Block[] machines = {
                BlockInit.PROCESSOR.get(),
                BlockInit.SEQUENCER.get(),
                BlockInit.EGG_PRINTER.get(),
                BlockInit.INCUBATOR.get()
        };
        if (bridgeEnabled) {
            EnergyStorage.SIDED.registerForBlocks(TeamRebornEnergySwitch::coreStorage, machines);
        } else {
            EnergyStorage.SIDED.registerForBlocks(
                    (level, pos, state, blockEntity, side) -> EnergyStorage.EMPTY, machines);
            EnergyStorage.SIDED.registerForBlockEntities((blockEntity, side) -> EnergyStorage.EMPTY,
                    BlockInit.GENERATOR.get(),
                    BlockInit.ELECTRIC_FENCE_POST_BLOCK_ENTITY.get(),
                    BlockInit.FEEDER_BLOCK_ENTITY.get());
            BlockEntityType<?>[] framework = frameworkBlockEntityTypes();
            if (framework.length > 0) {
                EnergyStorage.SIDED.registerForBlockEntities(
                        (blockEntity, side) -> EnergyStorage.EMPTY, framework);
            }
        }
    }

    /**
     * The master and part block entity types of every framework machine
     * ({@link MachineDefinitions#all()}), two per machine.
     */
    private static BlockEntityType<?>[] frameworkBlockEntityTypes() {
        List<BlockEntityType<?>> types = new ArrayList<>();
        for (MachineRegistration<?> machine : MachineDefinitions.all()) {
            types.add(machine.masterType().get());
            types.add(machine.partType().get());
        }
        return types.toArray(new BlockEntityType<?>[0]);
    }

    /**
     * Whether Nublar blocks exchange energy with Team Reborn Energy, as read at game start.
     *
     * @return the value of {@code power.team_reborn_energy_bridge} at the first config load;
     *         {@code true} before that load
     */
    public static boolean bridgeEnabled() {
        return bridgeEnabled;
    }

    /**
     * The storage of the machine that the block at {@code pos} belongs to: the lookup at its core
     * ({@link MultiEntityBlock#findCore}). Null at the core itself, so the fallback providers
     * (Balm's) answer there, and null when {@code findCore} finds no core.
     */
    private static @Nullable EnergyStorage coreStorage(Level level, BlockPos pos, BlockState state,
                                                       @Nullable BlockEntity blockEntity,
                                                       @Nullable Direction side) {
        BlockPos corePos = MultiEntityBlock.findCore(level, pos, state);
        if (corePos == null || corePos.equals(pos)) {
            return null;
        }
        return EnergyStorage.SIDED.find(level, corePos, side);
    }

    private TeamRebornEnergySwitch() {
    }
}
