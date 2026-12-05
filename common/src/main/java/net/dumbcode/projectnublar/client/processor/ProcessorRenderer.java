package net.dumbcode.projectnublar.client.processor;

import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.processor.rule.ProcessorGlow;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Renders the placed Processor parts and its installed tank tiers, including while idle. */
public final class ProcessorRenderer extends MachineRenderer<ProcessorBlockEntity> {
    /** The Processor model and its normal, unpowered and emissive textures. */
    public static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/processor"),
                    Constants.modLoc("textures/block/processor.png"),
                    Constants.modLoc("textures/block/processor_dark.png"),
                    Constants.modLoc("textures/block/processor_glow.png"));

    /** Creates the renderer for the Processor master. */
    public ProcessorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK);
    }

    @Override
    protected float glowBrightness(ProcessorBlockEntity machine, float partialTick) {
        var level = machine.getLevel();
        return ProcessorGlow.brightness(
                machine.isActive(), level == null ? 0L : level.getGameTime(), partialTick);
    }

    @Override
    protected void addHiddenBones(ProcessorBlockEntity machine, Set<String> hidden) {
        hidden.addAll(hiddenTankBones(machine.tier(ProcessorMachine.TANK_UPGRADE)));
    }

    static Set<String> hiddenTankBones(int tankTier) {
        return switch (tankTier) {
            case 0 -> Set.of("iron_tanks", "gold_tanks", "diamond_tanks");
            case 1 -> Set.of("gold_tanks", "diamond_tanks");
            case 2 -> Set.of("diamond_tanks");
            default -> Set.of();
        };
    }
}
