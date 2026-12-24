package net.dumbcode.projectnublar.client.sequencer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.renderer.SubmitNodeCollector;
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
 * idle block model does ({@code models/block/sequencer_idle.json}). The glow pulses over unlit
 * lamps during work and settles to full brightness at idle. A power flip fades the housing, lamps
 * and dye together. The two glass faces carry the readout, run ring and job meters.
 *
 * <p>A dyed Sequencer shows its colour on the texture's blue paint (D539): the framework's tint
 * pass draws the dye mask ({@link #DYE_MASK}) over the model in the colour of {@link
 * MachineDyeTint#bodyTint}. The dye darkens with the housing. A Sequencer without dye skips this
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

    /** The dye mask: the blue paint of the texture as light greys, every other pixel clear. */
    public static final Identifier DYE_MASK =
            Constants.modLoc("textures/block/" + SequencerMachine.NAME + "_dye_mask.png");

    /** The brightness of the housing without power, shared with the idle block tint (D540). */
    public static final float UNLIT_SHADE = 0.934F;

    private static final Identifier LIGHTS_OFF =
            Constants.modLoc("textures/block/" + SequencerMachine.NAME + "_lights_off.png");

    /** The bone of the door part, which turns about Y at its pivot [23.5, 13.5, -2]. */
    private static final String DOOR_BONE =
            SequencerMachine.DEFINITION.parts().get(SequencerMachine.DOOR).bone();

    private static final Set<String> HIDDEN_WITHOUT_CHIP =
            Set.of("computer_chip01", "computer_chip02", "computer_chip03", "computer_chip04");
    private static final Set<String> HIDDEN_WITH_IRON =
            Set.of("computer_chip02", "computer_chip03", "computer_chip04");
    private static final Set<String> HIDDEN_WITH_GOLD =
            Set.of("computer_chip03", "computer_chip04");
    private static final Set<String> HIDDEN_WITH_DIAMOND = Set.of();

    /**
     * Makes the renderer; the loaders register it for the Sequencer's master block entity.
     *
     * @param context the renderer context that the game gives
     */
    public SequencerRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK, DYE_MASK);
    }

    @Override
    protected Identifier lightsOffTexture() {
        return LIGHTS_OFF;
    }

    @Override
    protected ScreenState createScreenState() {
        return new SequencerScreenState();
    }

    @Override
    protected float glowBrightness(
            SequencerBlockEntity machine, float partialTick, ScreenState screens) {
        return screens.glowBrightness();
    }

    /** Darkens the dye with the housing while the model shows the dark texture. */
    @Override
    protected int tintColour(SequencerBlockEntity machine, boolean darkTexture) {
        return MachineDyeTint.bodyTint(machine.dye().body(), darkTexture, UNLIT_SHADE);
    }

    /** Extracts the door angle and the two synced run clocks within the pose view distance. */
    @Override
    protected void addPoseData(
            SequencerBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        Level level = machine.getLevel();
        SequencerScreenState screens =
                (SequencerScreenState) renderState.getGeckolibData(SCREEN_STATE);
        double now = level == null ? partialTick : ClientClock.now(level, partialTick);
        long gameTime = (long) now;
        float part = ClientClock.part(now);
        var sequence = machine.clock(SequencerMachine.SEQUENCE_TASK);
        var synthesis = machine.clock(SequencerMachine.SYNTHESIS_TASK);
        screens.clocks(sequence, synthesis);
        screens.sample(
                machine.progressFraction(SequencerMachine.SEQUENCE_TASK, gameTime, part),
                sequence.running(),
                machine.progressFraction(SequencerMachine.SYNTHESIS_TASK, gameTime, part),
                synthesis.running());
        screens.doorAngle =
                level == null
                        ? DoorSwing.CLOSED_ANGLE
                        : DoorSwing.angle(
                                machine.screenOpen(),
                                machine.screenFlipGameTime(),
                                machine.doorAngleAtFlip(),
                                gameTime,
                                part);
    }

    @Override
    protected void submitScreenLayer(
            RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks,
            ScreenState screens) {
        ((SequencerScreenState) screens).pictures.submit(pass, tasks, SCREEN_ORDER);
    }

    /** Leaves the blue contact visible in each empty socket behind the door. */
    @Override
    protected void addHiddenBones(SequencerBlockEntity machine, Set<String> hidden) {
        hidden.addAll(hiddenChipBones(machine.tier(SequencerMachine.CHIP_UPGRADE)));
    }

    static Set<String> hiddenChipBones(int chipTier) {
        return switch (chipTier) {
            case 0 -> HIDDEN_WITHOUT_CHIP;
            case 1 -> HIDDEN_WITH_IRON;
            case 2 -> HIDDEN_WITH_GOLD;
            default -> HIDDEN_WITH_DIAMOND;
        };
    }

    /** Turns the {@code Door} bone about Y at its pivot by the stored angle. */
    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        SequencerScreenState screens = (SequencerScreenState) pass.getGeckolibData(SCREEN_STATE);
        if (screens.doorAngle == DoorSwing.CLOSED_ANGLE) {
            return;
        }
        BoneSnapshot door = snapshots.get(DOOR_BONE).orElse(null);
        if (door != null) {
            door.setRotY(door.getRotY() + screens.doorAngle * Mth.DEG_TO_RAD);
            keepLightWhileTurned(pass, door);
        }
    }
}
