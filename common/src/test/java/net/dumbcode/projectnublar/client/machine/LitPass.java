package net.dumbcode.projectnublar.client.machine;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.BlockFaceLightingTest.LightLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;

/** A render pass of a machine model in its rest pose, lit by the code that lights it in game. */
public final class LitPass extends RenderPassInfo<GeoRenderState> {
    /**
     * Makes the pass.
     *
     * @param poses the pose of the model
     * @param model the machine's model
     * @param faces the face shades of the level
     * @param blendsSlopes what the loader's block lighter does with a sloped face
     */
    public LitPass(
            PoseStack poses, BakedGeoModel model, CardinalLighting faces, boolean blendsSlopes) {
        super(null, frame(faces, blendsSlopes), poses, model, null, true);
    }

    private static GeoRenderState frame(CardinalLighting faces, boolean blendsSlopes) {
        BlockPos master = BlockPos.ZERO;
        var level = new LightLevel(Map.of(), master.above(2), LightCoordsUtil.FULL_SKY, faces);
        var frame = new GeoRenderState.Impl();
        // The status panel keeps its font for later; nothing here draws text.
        new MachineRenderer.MachineView(
                        SequencerMachine.DEFINITION, new Font(null), () -> blendsSlopes)
                .light(frame, level, master, level.getBlockState(master), 0);
        return frame;
    }
}
