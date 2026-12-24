package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * A mouse that drags the colour of the base layer once round the wheel of the Edit page, one step
 * after each frame, while the page shows a Brachiosaurus. Client thread only.
 */
final class ColourDrag {
    private static final double HOW_FAR_OUT = 0.8;
    private static final MouseButtonInfo LEFT = new MouseButtonInfo(0, 0);

    private final int steps;
    private int done;
    private int wanted;
    private boolean isMale;

    /** Creates a drag of this many steps for the whole way round. */
    ColourDrag(int steps) {
        this.steps = steps;
    }

    /**
     * Reads which animal the page shows. Ask in a frame before the first step, which needs the sex
     * of the animal for the colour that the preview must show.
     *
     * @return false while the preview has no finished skin
     */
    boolean isReady(Minecraft client) {
        BakeKey key = previewKey(client);
        if (key == null) {
            return false;
        }
        this.isMale = key.layers().getFirst().texture().getPath().contains("/male/");
        return true;
    }

    /** Presses the mouse at the first step, and moves it on at each other one. */
    void move(Minecraft client) {
        ColourWheel wheel = wheel(client);
        double angle = 2 * Math.PI * this.done / this.steps;
        double radius = wheel.getWidth() / 2.0 * HOW_FAR_OUT;
        MouseButtonEvent mouse =
                new MouseButtonEvent(
                        wheel.getX() + wheel.getWidth() / 2.0 + Math.cos(angle) * radius,
                        wheel.getY() + wheel.getHeight() / 2.0 - Math.sin(angle) * radius,
                        LEFT);
        if (this.done == 0) {
            require(wheel.mouseClicked(mouse, false), "The wheel took no click");
        } else {
            require(wheel.mouseDragged(mouse, 0, 0), "The wheel took no drag");
        }
        this.done++;
        this.wanted = colourOf(client, wheel);
    }

    /** Returns whether the preview of this frame shows the colour of the last step. */
    boolean isShown(Minecraft client) {
        BakeKey key = previewKey(client);
        return key != null && key.layers().getFirst().packedColour() == this.wanted;
    }

    /** Lets the mouse go. */
    void release(Minecraft client) {
        ColourWheel wheel = wheel(client);
        wheel.onRelease(new MouseButtonEvent(wheel.getX(), wheel.getY(), LEFT));
    }

    private static ColourWheel wheel(Minecraft client) {
        return Playtest.widgets(client, ColourWheel.class).getFirst();
    }

    /** The colour of the wheel and the strip, as a skin has it. */
    private int colourOf(Minecraft client, ColourWheel wheel) {
        var strip = Playtest.widgets(client, BrightnessStrip.class).getFirst();
        int rgb =
                Mth.hsvToRgb(
                                (float) wheel.hue(),
                                (float) wheel.saturation(),
                                (float) strip.brightness())
                        & LayerColour.MAX_RGB;
        var species = Dinosaur.speciesProjection(Body.BRACHIOSAURUS.type());
        return LayerTint.pack(
                LayerColour.of(rgb),
                species.medianOf(
                        VariantLayer.ownSet("base"), this.isMale ? Gender.MALE : Gender.FEMALE),
                true);
    }

    /**
     * Returns the skin of the animal in the Edit preview of this frame, or null for none. Ask in a
     * frame, as {@link PresentedFrames} does: between two frames the answer is always null.
     */
    static @Nullable BakeKey previewKey(Minecraft client) {
        LivingEntityRenderState animal = previewState(client);
        return animal == null ? null : BakedSkins.keyOf(animal);
    }

    /**
     * Returns the animal in the Edit preview of this frame, or null for none. Between two frames
     * the answer is always null, as in {@link #previewKey}.
     */
    static @Nullable LivingEntityRenderState previewState(Minecraft client) {
        List<GuiEntityGroupRenderState> groups = new ArrayList<>();
        client.gameRenderer
                .gameRenderState()
                .guiRenderState
                .forEachPictureInPicture(state -> {
                    if (state instanceof GuiEntityGroupRenderState group) {
                        groups.add(group);
                    }
                });
        if (groups.isEmpty()) {
            return null;
        }
        return groups.getLast().entities().getFirst().renderState()
                        instanceof LivingEntityRenderState animal
                ? animal
                : null;
    }
}
