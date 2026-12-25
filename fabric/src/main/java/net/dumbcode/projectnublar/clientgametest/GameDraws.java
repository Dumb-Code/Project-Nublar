package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.clientgametest.DrawnFrames.Frame;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * What the game itself drew of the dinosaurs in the frames that it showed, in the order of the
 * frames. No drawing of a test and no picture is among them. GameTest thread only, but for the
 * counts of a drawing.
 */
final class GameDraws {
    private GameDraws() {
        throw new AssertionError("No instances");
    }

    /**
     * Keeps every drawing of a species in some frames in a row.
     *
     * @param one an animal of the species
     * @return the drawings of each frame; a frame that shows no animal of it has an empty list
     */
    static List<List<Frame>> ofSpecies(ClientGameTestContext context, UUID one, int frames) {
        List<List<Frame>> seen = new ArrayList<>();
        DrawnFrames layer = start(context, one);
        try {
            PresentedFrames.each(
                    context, frames, (client, number) -> seen.add(inFrame(layer, number)));
        } finally {
            context.runOnClient(client -> layer.stop());
        }
        return seen;
    }

    /**
     * Keeps the drawings of one animal in some frames in a row.
     *
     * @throws IllegalStateException if a frame does not draw it exactly once
     */
    static List<DrawnAnimal> ofAnimal(ClientGameTestContext context, UUID id, int frames) {
        int entity = entityId(context, id);
        List<DrawnAnimal> drawn = new ArrayList<>();
        for (List<Frame> frame : ofSpecies(context, id, frames)) {
            List<Frame> own = frame.stream().filter(one -> one.entityId() == entity).toList();
            require(own.size() == 1, "A frame draws the animal " + own.size() + " times");
            drawn.add(own.getFirst().drawn());
        }
        return drawn;
    }

    /**
     * Waits for a frame that draws an animal as the check wants.
     *
     * @param limit how many frames may pass
     * @param what what the drawing must show, for the failure message
     */
    static void until(
            ClientGameTestContext context,
            UUID id,
            int limit,
            String what,
            Predicate<DrawnAnimal> check) {
        int entity = entityId(context, id);
        DrawnFrames layer = start(context, id);
        try {
            PresentedFrames.until(
                    context,
                    limit,
                    what,
                    (client, number) ->
                            inFrame(layer, number).stream()
                                    .anyMatch(one ->
                                            one.entityId() == entity && check.test(one.drawn())));
        } finally {
            context.runOnClient(client -> layer.stop());
        }
    }

    /** Starts to keep the drawings of a species. The caller stops it on the client thread. */
    static DrawnFrames start(ClientGameTestContext context, UUID one) {
        return context.computeOnClient(
                client -> DrawnFrames.start(client, EggScene.dinosaur(client.level, one)));
    }

    /** Takes the drawings of the frame with this number, and drops the ones before. Client. */
    static List<Frame> inFrame(DrawnFrames layer, long number) {
        return layer.take().stream().filter(frame -> frame.number() == number).toList();
    }

    /** Returns the number that the level gives an animal. */
    static int entityId(ClientGameTestContext context, UUID id) {
        return context.computeOnClient(client -> EggScene.dinosaur(client.level, id).getId());
    }

    /** Returns the places of the passes of a drawing whose type passes the check. */
    static List<Integer> passes(DrawnAnimal drawn, Predicate<RenderType> check) {
        List<RenderType> types = drawn.types();
        List<Integer> places = new ArrayList<>();
        for (int pass = 0; pass < types.size(); pass++) {
            if (check.test(types.get(pass))) {
                places.add(pass);
            }
        }
        return places;
    }

    /** Whether a pass draws light: shining eyes or glow marks. */
    static boolean isGlow(RenderType type) {
        return type.pipeline() == RenderPipelines.EYES;
    }
}
