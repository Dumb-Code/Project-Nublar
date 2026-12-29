package net.dumbcode.projectnublar.client.ghost;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.UnaryOperator;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.client.machine.BlockModelGhost;
import net.dumbcode.projectnublar.client.machine.PartGhostRenderer;
import net.dumbcode.projectnublar.client.machine.PartGhostRenderer.Ghost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the ghost of {@link MachineGhost} over the finished world, with the renderer of its build,
 * or from the block model of a build that has no renderer. A first piece has no block in the world
 * yet, so nothing draws it by itself. Client render thread only.
 */
public final class MachineGhostLayer {
    private static final int SEE_THROUGH = ARGB.white(GhostTint.ALPHA);

    /**
     * The share of its distance to the camera at which a ghost draws: a hair behind its true place,
     * so that it does not flicker through a face of a block or a placed part in the same plane.
     */
    private static final float BEHIND_SCALE = 1 + 1 / 4096F;

    private static final UnaryOperator<Identifier> MACHINE =
            texture -> GhostTint.texture(texture, GhostTint.MACHINE_RGB);
    private static final UnaryOperator<Identifier> GENERATOR =
            texture -> GhostTint.texture(texture, GhostTint.GENERATOR_RGB);
    private static final UnaryOperator<Identifier> BLOCKED =
            texture -> GhostTint.texture(texture, GhostTint.BLOCKED_RGB);

    private static final BlockModelGhost BLOCK_MODEL = new BlockModelGhost();

    private MachineGhostLayer() {
        throw new AssertionError("No instances");
    }

    /**
     * Submits the ghost that shows now, if there is one. F1 hides it, as it hides the outline of
     * the aimed block. Each loader calls this once per frame, when it collects the draws of the
     * level.
     *
     * @param poses the pose of the level, with the camera at its origin
     * @param tasks takes the draws of this frame
     * @param camera the camera of this frame
     */
    public static void submit(
            PoseStack poses, SubmitNodeCollector tasks, CameraRenderState camera) {
        MachineGhost.Shown shown = MachineGhost.shown();
        BlockEntity build = MachineGhost.build();
        if (shown == null || build == null || Minecraft.getInstance().gui.hud.isHidden()) {
            return;
        }
        Ghost ghost = new Ghost(MachineGhost.standing(), tint(shown, build), SEE_THROUGH);
        BlockPos master = shown.master();
        Vec3 eye = camera.pos;
        poses.pushPose();
        poses.translate(master.getX() - eye.x, master.getY() - eye.y, master.getZ() - eye.z);
        poses.last().pose().scaleLocal(BEHIND_SCALE);
        submit(build, ghost, poses, tasks, camera);
        poses.popPose();
    }

    private static UnaryOperator<Identifier> tint(MachineGhost.Shown shown, BlockEntity build) {
        if (shown.blocked()) {
            return BLOCKED;
        }
        return build.getBlockState().getBlock() instanceof GeneratorBlock ? GENERATOR : MACHINE;
    }

    @SuppressWarnings("unchecked") // The dispatcher keeps each renderer by the type of its entity.
    private static <T extends BlockEntity> void submit(
            T build,
            Ghost ghost,
            PoseStack poses,
            SubmitNodeCollector tasks,
            CameraRenderState camera) {
        var renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(build);
        if (renderer == null) {
            BLOCK_MODEL.submitPartGhost(build, ghost, poses, tasks, camera);
        } else if (renderer instanceof PartGhostRenderer<?> ghosts) {
            ((PartGhostRenderer<T>) ghosts).submitPartGhost(build, ghost, poses, tasks, camera);
        }
    }
}
