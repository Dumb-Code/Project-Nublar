package net.dumbcode.projectnublar.client.sequencer;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * The Sequencer's block entity renderer on the machine framework. The framework draws its GeckoLib
 * model with the bones of the parts that are not placed hidden (the door, the computer and the
 * monitor, through the part list of {@link SequencerMachine#DEFINITION}), lights it as a block and
 * boxes it from the model's visible bounds. Without power it shows the dark texture; with power its
 * glow mask lights the monitor face, the lamps, the rack indicators and the tube liquid, as its
 * idle block model does ({@code models/block/sequencer_idle.json}). The glow is steady (lead
 * decision L4), so it keeps the framework's default brightness. It moves no bone. Client render
 * thread only.
 */
public final class SequencerRenderer extends MachineRenderer<SequencerBlockEntity> {
    /** The Sequencer's looks: its geo model, its block texture, its dark texture and glow mask. */
    public static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/" + SequencerMachine.NAME),
                    Constants.modLoc("textures/block/" + SequencerMachine.NAME + ".png"),
                    Constants.modLoc("textures/block/" + SequencerMachine.NAME + "_dark.png"),
                    Constants.modLoc("textures/block/" + SequencerMachine.NAME + "_glow.png"));

    /**
     * Makes the renderer; the loaders register it for the Sequencer's master block entity.
     *
     * @param context the renderer context that the game gives
     */
    public SequencerRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK);
    }
}
