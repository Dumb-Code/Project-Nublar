package net.dumbcode.projectnublar.gametest.machine.client;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * The renderer of the test machine (T7). It shows the framework's paths: the {@code top} bone
 * stays hidden until the top part is placed, and while a run goes on the {@code top} bone lifts
 * and settles once in code, from the run's synced clock ({@code progressFraction}); no clip
 * exists. It uses the hand-written two-cube geo model and the vanilla iron block texture, and has
 * no dark texture and no glow mask. The lift is a fixture value, not a tuned look.
 */
public final class TestMachineRenderer extends MachineRenderer<TestMachineBlockEntity> {
    /** The test machine's looks: its geo model and the vanilla iron block texture. */
    public static final MachineLook LOOK = new MachineLook(
            Constants.modLoc("block/" + TestMachine.NAME),
            Identifier.withDefaultNamespace("textures/block/iron_block.png"),
            null,
            null);

    /** The index of the machine's one task, which makes stone. */
    private static final int STONE_TASK = 0;
    /** The highest lift of the {@code top} bone, at the middle of a run, in model pixels. */
    private static final float TOP_LIFT_PIXELS = 2.0F;
    /** The {@code top} bone's lift in this frame, in model pixels. */
    private static final DataTicket<Float> TOP_LIFT =
            DataTicket.create("projectnublar_gametest_machine_top_lift", Float.class);
    /** The bone of the {@code top} part. */
    private static final String TOP_BONE =
            TestMachine.DEFINITION.parts().get(TestMachine.TOP).bone();

    /**
     * Makes the renderer; the loaders register it for the test machine's master block entity.
     *
     * @param context the renderer context that the game gives
     */
    public TestMachineRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK);
    }

    /**
     * Stores the {@code top} bone's lift: 0 at the start and the end of a run and with no run,
     * {@code TOP_LIFT_PIXELS} at the middle.
     */
    @Override
    protected void addPoseData(TestMachineBlockEntity machine, BlockEntityRenderState renderState,
            float partialTick) {
        Level level = machine.getLevel();
        float done = level == null
                ? 0.0F
                : machine.progressFraction(STONE_TASK, level.getGameTime(), partialTick);
        if (done == 0.0F) {
            // No lift: store nothing, so a machine with no run boxes no Float per frame.
            return;
        }
        // The data map holds objects: one Float per frame of a running test machine only.
        renderState.addGeckolibData(TOP_LIFT, TOP_LIFT_PIXELS * Mth.sin(Mth.PI * done));
    }

    /** Lifts the {@code top} bone by the stored lift. */
    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass,
            BoneSnapshots snapshots) {
        Float lift = pass.getGeckolibData(TOP_LIFT);
        if (lift == null || lift == 0.0F) {
            return;
        }
        BoneSnapshot top = snapshots.get(TOP_BONE).orElse(null);
        if (top != null) {
            top.setTranslateY(lift);
        }
    }
}
