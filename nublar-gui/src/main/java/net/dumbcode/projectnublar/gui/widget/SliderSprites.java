package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.dumbcode.projectnublar.gui.NublarGuiConstants;
import net.minecraft.resources.Identifier;

/**
 * The four GUI sprites that an {@link AbstractSliderButton} draws. The track and the handle are
 * nine-sliced by their {@code .png.mcmeta}, so a resource pack can restyle them.
 *
 * @param track the track at rest
 * @param trackHighlighted the track while focused but not changing the value
 * @param handle the handle at rest
 * @param handleHighlighted the handle while hovered or changing the value
 */
public record SliderSprites(Identifier track, Identifier trackHighlighted, Identifier handle,
        Identifier handleHighlighted) {
    /** The Nublar look of machine screens (D289): {@code projectnublar:widget/slider...}. */
    public static final SliderSprites NUBLAR = new SliderSprites(
            nublar("widget/slider"),
            nublar("widget/slider_highlighted"),
            nublar("widget/slider_handle"),
            nublar("widget/slider_handle_highlighted"));

    /** The vanilla 26.2 slider sprites, for a screen that keeps the vanilla look. */
    public static final SliderSprites VANILLA = new SliderSprites(
            Identifier.withDefaultNamespace("widget/slider"),
            Identifier.withDefaultNamespace("widget/slider_highlighted"),
            Identifier.withDefaultNamespace("widget/slider_handle"),
            Identifier.withDefaultNamespace("widget/slider_handle_highlighted"));

    /**
     * Checks that no sprite is missing.
     *
     * @throws NullPointerException if an id is {@code null}
     */
    public SliderSprites {
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(trackHighlighted, "trackHighlighted");
        Objects.requireNonNull(handle, "handle");
        Objects.requireNonNull(handleHighlighted, "handleHighlighted");
    }

    private static Identifier nublar(String path) {
        return Identifier.fromNamespaceAndPath(NublarGuiConstants.MODID, path);
    }
}
