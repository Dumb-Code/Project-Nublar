package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.RenderPassInfo;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jetbrains.annotations.Nullable;

/**
 * The outline of a dinosaur with the Glowing effect, such as one that a spectral arrow hit: it
 * shows through walls, in the colour of the animal's team.
 *
 * <p>Vanilla adds an outline to its own models only, and GeckoLib draws a dinosaur as custom
 * geometry. So the body is submitted once more, with the outline type of its own type, as vanilla
 * does. Render thread only.
 */
final class Outline {
    /**
     * How many colours are kept. Vanilla has 16 team colours and white; a mod whose glow changes
     * its colour all the time must not fill the memory.
     */
    private static final int KEPT_COLOURS = 64;

    private final Body body;

    /**
     * Each colour as the object that a data ticket takes. So animals of several teams that glow
     * together make no object in each frame.
     */
    private final Int2ObjectMap<Integer> colours = new Int2ObjectOpenHashMap<>();

    /**
     * Creates the outlines of one renderer.
     *
     * @param body submits the body once, in the colour of the render state
     */
    Outline(Body body) {
        this.body = body;
    }

    /**
     * Submits the body of an animal, and its outline while it appears glowing. An animal that this
     * player cannot see at all draws its outline alone: for it GeckoLib's own body type is an
     * outline in the colour of the body. An invisible one that he still sees, as of a team mate,
     * keeps its faint body.
     *
     * <p>Whether it glows is read here, and not when the state is extracted: a carcass and a
     * preview set the colour after that.
     *
     * @param pass the pass of the animal in this frame
     * @param tasks takes the draws
     * @param bodyType the type that GeckoLib picked for the body; null for an animal that draws
     *     nothing
     */
    void submitWithBody(
            RenderPassInfo<LivingEntityRenderState> pass,
            OrderedSubmitNodeCollector tasks,
            @Nullable RenderType bodyType) {
        LivingEntityRenderState state = pass.renderState();
        if (!state.isInvisibleToPlayer) {
            this.body.submit(pass, tasks, bodyType);
        }
        RenderType type = bodyType != null && state.appearsGlowing() ? typeFor(bodyType) : null;
        if (type == null) {
            return;
        }
        Integer bodyColour = state.getGeckolibData(DataTickets.RENDER_COLOR);
        state.addGeckolibData(DataTickets.RENDER_COLOR, kept(state.outlineColor));
        this.body.submit(pass, tasks, type);
        // The eyelids and the glow marks follow, in the colour of the body.
        state.addGeckolibData(DataTickets.RENDER_COLOR, bodyColour);
    }

    private Integer kept(int colour) {
        Integer kept = this.colours.get(colour);
        if (kept == null) {
            if (this.colours.size() >= KEPT_COLOURS) {
                this.colours.clear();
            }
            kept = colour;
            this.colours.put(colour, kept);
        }
        return kept;
    }

    /** The outline type of a body type, as vanilla picks it; null for a type with no outline. */
    private static @Nullable RenderType typeFor(RenderType bodyType) {
        return bodyType.isOutline() ? bodyType : bodyType.outline().orElse(null);
    }

    /** Submits the body of an animal once. */
    @FunctionalInterface
    interface Body {
        /** Submits it with this type, in the colour that the render state has now. */
        void submit(
                RenderPassInfo<LivingEntityRenderState> pass,
                OrderedSubmitNodeCollector tasks,
                @Nullable RenderType type);
    }
}
