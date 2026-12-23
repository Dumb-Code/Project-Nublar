package net.dumbcode.projectnublar.block.entity;

import java.util.function.Supplier;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The master block of the Incubator. Its lamp lights the world while the machine has power. It is
 * in this package, as {@link IncubatorMenu}, because the package {@code block} may not name the
 * machine framework: that closes a package cycle.
 */
public final class IncubatorBlock extends MachineBlock {
    /** The light level that the master cell gives. The block entity sets it. */
    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

    /**
     * Makes the block; {@link MachineRegistration} calls this.
     *
     * @param properties the block properties, with the block's registry key
     * @param definition the machine's definition
     * @param shapes the machine's shape cache, shared with its part block
     * @param registration gives the machine's registration once registering is done
     */
    public IncubatorBlock(
            Properties properties,
            MachineDefinition definition,
            MachineShapes shapes,
            Supplier<MachineRegistration<?>> registration) {
        super(
                properties.lightLevel(state -> state.getValue(LIGHT)),
                definition,
                shapes,
                registration);
        registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIGHT);
    }
}
