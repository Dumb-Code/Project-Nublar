package net.dumbcode.projectnublar.client.processor;

import com.geckolib.renderer.base.RenderPassInfo;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.processor.rule.ProcessorGlow;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

/**
 * Renders the placed Processor parts and installed tank tiers, including while idle. The glow mask
 * pulses over a lights-off base while the Processor works. The two drum meters show run progress
 * and water level. The columns move and the console readout scrolls during extraction. All three
 * screens close and reopen with power changes.
 */
public final class ProcessorRenderer extends MachineRenderer<ProcessorBlockEntity> {
    /** The Processor model and its normal, unpowered and emissive textures. */
    public static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/processor"),
                    Constants.modLoc("textures/block/processor.png"),
                    Constants.modLoc("textures/block/processor_dark.png"),
                    Constants.modLoc("textures/block/processor_glow.png"));

    private static final Identifier LIGHTS_OFF =
            Constants.modLoc("textures/block/processor_lights_off.png");
    private static final Identifier DYE_MASK =
            Constants.modLoc("textures/block/processor_dye_mask.png");
    // Match the housing in processor_dark.png (D540).
    private static final float UNLIT_SHADE = 0.835F;
    private static final int EXTRACTION = 0;
    private final ItemModelResolver itemModelResolver;

    /** Creates the renderer for the Processor master. */
    public ProcessorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK, DYE_MASK);
        this.itemModelResolver = context.itemModelResolver();
    }

    /** Darkens the dye with the housing when the power goes out. */
    @Override
    protected int tintColour(DyeColor dye, boolean darkTexture) {
        return MachineDyeTint.bodyTint(dye, darkTexture, UNLIT_SHADE);
    }

    @Override
    protected Identifier lightsOffTexture() {
        return LIGHTS_OFF;
    }

    @Override
    protected ScreenState createScreenState() {
        return new ProcessorScreens();
    }

    @Override
    protected float glowBrightness(ProcessorBlockEntity machine, float partialTick) {
        var level = machine.getLevel();
        double now = level == null ? partialTick : ClientClock.now(level, partialTick);
        return ProcessorGlow.brightness(machine.isActive(), (long) now, ClientClock.part(now));
    }

    @Override
    protected void addPoseData(
            ProcessorBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        var screens = (ProcessorScreens) renderState.getGeckolibData(SCREEN_STATE);
        screens.sampleInput(machine, this.itemModelResolver);
        var level = machine.getLevel();
        double now = level == null ? partialTick : ClientClock.now(level, partialTick);
        long gameTime = (long) now;
        float part = ClientClock.part(now);
        screens.sample(
                machine.clock(EXTRACTION),
                machine.progressFraction(EXTRACTION, gameTime, part),
                machine.waterLevel(),
                machine.getBlockPos(),
                gameTime,
                ProcessorGlow.brightness(machine.isActive(), gameTime, part));
    }

    @Override
    protected void submitScreenLayer(
            RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks,
            ScreenState screens) {
        ((ProcessorScreens) screens).submit(pass, tasks, SCREEN_ORDER);
    }

    @Override
    protected void addHiddenBones(ProcessorBlockEntity machine, int partsMask, Set<String> hidden) {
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
