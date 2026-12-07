package net.dumbcode.projectnublar.client.sequencer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * The Sequencer's block entity renderer on the machine framework. The framework draws its GeckoLib
 * model with the bones of the parts that are not placed hidden (the door, the computer and the
 * monitor, through the part list of {@link SequencerMachine#DEFINITION}), lights it as a block and
 * boxes it from the model's visible bounds. Without power it shows the dark texture; with power its
 * glow mask lights the monitor face, the lamps, the rack indicators and the tube liquid, as its
 * idle block model does ({@code models/block/sequencer_idle.json}). The glow is steady (lead
 * decision L4), so it keeps the framework's default brightness.
 *
 * <p>A dyed Sequencer shows its colour on every black part of the texture: the framework's tint
 * pass draws the dye mask ({@link #DYE_MASK}) over the model in the colour of {@link
 * SequencerDyeTint#tint}, darker with the dark texture; a Sequencer with no colour draws no tint
 * pass. The idle block models show the same colour through the master block's tint.
 *
 * <p>The door swings open while a player has the screen open (backlog "Animation"; no clip exists,
 * so it moves in code): the {@code Door} bone turns about Y at its pivot by the angle of {@link
 * DoorSwing}, from the machine's synced screen flag, the game time of its last flip and the angle
 * then, at the level's game time and the frame's partial tick. Every client gets the same angle at
 * the same tick, and the renderer counts no frames. A positive turn swings the door's free edge out
 * of the cabinet's front, so the open door shows the racks and the chips. The framework keeps the
 * Sequencer {@code ANIMATED} while the screen is open and the door swings, so this renderer draws
 * it then. Client render thread only.
 */
public final class SequencerRenderer extends MachineRenderer<SequencerBlockEntity> {
    /** The Sequencer's looks: its geo model, its block texture, its dark texture and glow mask. */
    public static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/" + SequencerMachine.NAME),
                    Constants.modLoc("textures/block/" + SequencerMachine.NAME + ".png"),
                    Constants.modLoc("textures/block/" + SequencerMachine.NAME + "_dark.png"),
                    Constants.modLoc("textures/block/" + SequencerMachine.NAME + "_glow.png"));

    /** The dye mask: the black parts of the texture as light greys, every other pixel clear. */
    public static final Identifier DYE_MASK =
            Constants.modLoc("textures/block/" + SequencerMachine.NAME + "_dye_mask.png");

    /** The door's angle in this frame, in degrees; absent while the door is shut. */
    private static final DataTicket<Float> DOOR_ANGLE =
            DataTicket.create("projectnublar_sequencer_door_angle", Float.class);

    /** The bone of the door part, which turns about Y at its pivot [23.5, 13.5, -2]. */
    private static final String DOOR_BONE =
            SequencerMachine.DEFINITION.parts().get(SequencerMachine.DOOR).bone();

    /**
     * Makes the renderer; the loaders register it for the Sequencer's master block entity.
     *
     * @param context the renderer context that the game gives
     */
    public SequencerRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK, DYE_MASK);
    }

    /**
     * Returns the Sequencer's dye colour ({@link SequencerDyeTint#tint}), darker while the model
     * shows the dark texture; none for a Sequencer with no colour.
     */
    @Override
    protected int tintColour(SequencerBlockEntity machine, boolean darkTexture) {
        return SequencerDyeTint.tint(machine.dyeColor(), darkTexture);
    }

    /**
     * Stores the door's angle of this frame ({@link DoorSwing#angle}) while the door is not shut.
     */
    @Override
    protected void addPoseData(
            SequencerBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        Level level = machine.getLevel();
        if (level == null) {
            return;
        }
        float angle =
                DoorSwing.angle(
                        machine.screenOpen(),
                        machine.screenFlipGameTime(),
                        machine.doorAngleAtFlip(),
                        level.getGameTime(),
                        partialTick);
        if (angle == DoorSwing.CLOSED_ANGLE) {
            // A shut door stores nothing, so an idle Sequencer boxes no Float per frame.
            return;
        }
        // The data map holds objects: one Float per frame while the door is open or swings.
        renderState.addGeckolibData(DOOR_ANGLE, angle);
    }

    /** Turns the {@code Door} bone about Y at its pivot by the stored angle. */
    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        Float angle = pass.getGeckolibData(DOOR_ANGLE);
        if (angle == null) {
            return;
        }
        BoneSnapshot door = snapshots.get(DOOR_BONE).orElse(null);
        if (door != null) {
            door.setRotY(door.getRotY() + angle * Mth.DEG_TO_RAD);
        }
    }
}
