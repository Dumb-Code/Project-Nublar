package net.dumbcode.projectnublar.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import java.util.function.UnaryOperator;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A renderer that can also draw some parts of its build alone and see-through, before they are
 * placed. Client render thread only.
 *
 * @param <T> the block entity that owns the build
 */
public interface PartGhostRenderer<T extends BlockEntity> {
    /**
     * The look of a ghost.
     *
     * @param standing the parts that stand already and draw nothing, one bit per part index; 0
     *     while the build is not placed
     * @param tint gives the see-through copy of a texture in the colour of the ghost
     * @param colour the colour that the copy is multiplied by, in ARGB; its alpha is the opacity
     */
    record Ghost(int standing, UnaryOperator<Identifier> tint, int colour) {
        /** Checks that the tint is given. */
        public Ghost {
            Objects.requireNonNull(tint, "tint");
        }
    }

    /**
     * Draws the parts that a build has and that do not stand yet, at rest.
     *
     * @param build a block entity that no level holds, with the state after the click
     * @param ghost the look of the ghost
     * @param poses the pose of the build's own cell
     * @param tasks takes the draws of this frame
     * @param camera the camera of this frame
     */
    void submitPartGhost(
            T build,
            Ghost ghost,
            PoseStack poses,
            SubmitNodeCollector tasks,
            CameraRenderState camera);
}
