package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The looks that a machine package gives its {@link MachineRenderer}: the GeckoLib model and the
 * textures. It has no glow layer (G5: the glow regions come with the machine packages).
 *
 * @param model       the GeckoLib model, as GeckoLib names it: {@code <namespace>:block/<name>}
 *                    for {@code assets/<namespace>/geckolib/models/block/<name>.geo.json}. Its
 *                    {@code visible_bounds_*} values set the machine's render box
 *                    ({@link MachineRenderBounds})
 * @param texture     the texture file, such as {@code projectnublar:textures/block/processor.png}
 * @param darkTexture the texture file that shows while the machine is dark (no power); null for
 *                    none, and then the machine keeps {@code texture}
 */
public record MachineLook(Identifier model, Identifier texture, @Nullable Identifier darkTexture) {
    /** Checks that the model and the texture are given. */
    public MachineLook {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(texture, "texture");
    }
}
