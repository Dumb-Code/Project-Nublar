package net.dumbcode.projectnublar.machine;

import java.util.function.Supplier;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Makes the master block of a machine for {@link MachineRegistration#register}. A machine whose
 * block state holds values of its own, such as a light level, gives the constructor of its own
 * subclass of {@link MachineBlock}.
 */
@FunctionalInterface
public interface MachineBlockFactory {
    /**
     * Makes the block. The block register calls this once, when it runs.
     *
     * @param properties the block properties, with the block's registry key
     * @param definition the machine's definition
     * @param shapes the machine's shape cache, shared with its part block
     * @param registration gives the machine's registration once registering is done
     * @return a new block
     */
    MachineBlock create(
            BlockBehaviour.Properties properties,
            MachineDefinition definition,
            MachineShapes shapes,
            Supplier<MachineRegistration<?>> registration);
}
