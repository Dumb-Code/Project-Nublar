package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.client.model.GlowRig;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * Which passes the body of an animal with the Glowing effect draws, and in which colour. GeckoLib
 * submits the body; the test takes the draws in place of the game.
 */
class OutlineTest {
    private static final Identifier SKIN = GlowRig.id("textures/entity/test.png");

    /** The type that GeckoLib picks for a visible animal. */
    private static final RenderType SOLID = RenderTypes.entityCutout(SKIN);

    /** The type that it picks for an invisible animal that the player still sees. */
    private static final RenderType GHOST = RenderTypes.entityTranslucentCullItemTarget(SKIN);

    private static final int WHITE = 0xFFFFFFFF;

    /** GeckoLib's colour of an invisible animal that the player still sees: 15 % of white. */
    private static final int FAINT = 0x26FFFFFF;

    private static final int RED_TEAM = 0xFFFF5555;
    private static final int BLUE_TEAM = 0xFF5555FF;

    /** Two bones with one cube each. */
    private static final int VERTICES = 2 * 24;

    private final Renderer renderer =
            new Renderer(new GlowRig().model("test", "body - 0 0", "head body 4 0"));
    private final Outline outline = new Outline(this.renderer::submitRenderTasks);

    @Test
    void aGlowingAnimalHasOneOutlinePassInTheOutlineColour() {
        State state = new State(WHITE);
        // A carcass and a preview get the colour after the extraction, as here.
        state.outlineColor = RED_TEAM;

        List<Draw> draws = submit(state, SOLID);

        assertEquals(List.of(SOLID, SOLID.outline().orElseThrow()), types(draws));
        assertTrue(draws.get(1).type.isOutline());
        assertColour(WHITE, draws.get(0));
        assertColour(RED_TEAM, draws.get(1));
        assertEquals(
                WHITE,
                state.getGeckolibData(DataTickets.RENDER_COLOR),
                "the eyelids and the glow marks draw in the colour of the body");

        State ofAnotherTeam = new State(WHITE);
        ofAnotherTeam.outlineColor = BLUE_TEAM;
        assertColour(BLUE_TEAM, submit(ofAnotherTeam, SOLID).get(1));
    }

    /**
     * Two teams that glow side by side: each colour is one object, however often they take turns.
     */
    @Test
    void eachTeamColourIsOneObject() {
        List<Integer> given = new ArrayList<>();
        Outline teams =
                new Outline((pass, _, type) -> {
                    if (type.isOutline()) {
                        given.add(pass.getGeckolibData(DataTickets.RENDER_COLOR));
                    }
                });
        for (int turn = 0; turn < 3; turn++) {
            for (int colour : new int[] {RED_TEAM, BLUE_TEAM}) {
                State state = new State(WHITE);
                state.outlineColor = colour;
                teams.submitWithBody(
                        RenderPassInfo.create(this.renderer, state, new PoseStack(), null, true),
                        null,
                        SOLID);
            }
        }

        assertEquals(List.of(RED_TEAM, BLUE_TEAM, RED_TEAM, BLUE_TEAM, RED_TEAM, BLUE_TEAM), given);
        for (int i = 2; i < given.size(); i++) {
            assertSame(given.get(i - 2), given.get(i));
        }
    }

    @Test
    void anAnimalThatDoesNotGlowHasNone() {
        State state = new State(WHITE);
        assertEquals(List.of(SOLID), types(submit(state, SOLID)));

        state.outlineColor = RED_TEAM;
        assertEquals(2, submit(state, SOLID).size());

        // The effect has ended.
        state.outlineColor = 0;
        List<Draw> draws = submit(state, SOLID);
        assertEquals(List.of(SOLID), types(draws));
        assertColour(WHITE, draws.getFirst());
    }

    @Test
    void anInvisibleAnimalThatThePlayerStillSeesKeepsItsFaintBody() {
        State state = new State(FAINT);
        state.isInvisible = true;
        state.outlineColor = RED_TEAM;

        List<Draw> draws = submit(state, GHOST);

        assertEquals(List.of(GHOST, GHOST.outline().orElseThrow()), types(draws));
        assertColour(FAINT, draws.get(0));
        assertColour(RED_TEAM, draws.get(1));

        state.outlineColor = 0;
        assertEquals(List.of(GHOST), types(submit(state, GHOST)));
    }

    /** GeckoLib picks an outline type for it, and would draw that in the white of the body. */
    @Test
    void anAnimalThatThePlayerCannotSeeDrawsItsOutlineAlone() {
        State state = new State(WHITE);
        state.isInvisible = true;
        state.isInvisibleToPlayer = true;
        state.outlineColor = RED_TEAM;

        List<Draw> draws = submit(state, RenderTypes.outline(SKIN));

        assertEquals(List.of(RenderTypes.outline(SKIN)), types(draws));
        assertColour(RED_TEAM, draws.getFirst());

        // GeckoLib picks no type for one that does not glow.
        state.outlineColor = 0;
        assertEquals(List.of(), submit(state, null));
    }

    private List<Draw> submit(State state, @Nullable RenderType bodyType) {
        List<Draw> draws = new ArrayList<>();
        this.outline.submitWithBody(
                RenderPassInfo.create(this.renderer, state, new PoseStack(), null, true),
                collector(draws),
                bodyType);
        return draws;
    }

    private static OrderedSubmitNodeCollector collector(List<Draw> draws) {
        return proxy(
                OrderedSubmitNodeCollector.class,
                "submitCustomGeometry",
                arguments ->
                        draws.add(
                                new Draw(
                                        (RenderType) arguments[1],
                                        (SubmitNodeCollector.CustomGeometryRenderer)
                                                arguments[2])));
    }

    /** An object that takes the calls of one method. Any other call fails the test. */
    private static <T> T proxy(Class<T> type, String name, Taker taker) {
        return type.cast(
                Proxy.newProxyInstance(
                        OutlineTest.class.getClassLoader(),
                        new Class<?>[] {type},
                        (_, method, arguments) -> {
                            assertEquals(name, method.getName());
                            taker.take(arguments);
                            return null;
                        }));
    }

    private static List<RenderType> types(List<Draw> draws) {
        return draws.stream().map(draw -> draw.type).toList();
    }

    /** Draws it as the game does, after it has collected the frame: each vertex has the colour. */
    private static void assertColour(int colour, Draw draw) {
        List<Integer> colours = new ArrayList<>();
        draw.geometry.render(
                new PoseStack().last(),
                proxy(
                        VertexConsumer.class,
                        "addVertex",
                        arguments -> colours.add((Integer) arguments[3])));
        assertEquals(VERTICES, colours.size());
        for (int drawn : colours) {
            assertEquals(Integer.toHexString(colour), Integer.toHexString(drawn));
        }
    }

    /** Takes the arguments of one call. */
    private interface Taker {
        void take(Object[] arguments);
    }

    /** One draw that was submitted. */
    private record Draw(RenderType type, SubmitNodeCollector.CustomGeometryRenderer geometry) {}

    /** The render state of an animal. In the game GeckoLib adds the data to vanilla's class. */
    private static final class State extends LivingEntityRenderState {
        private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();

        private State(int bodyColour) {
            addGeckolibData(DataTickets.RENDER_COLOR, bodyColour);
        }

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return this.data;
        }
    }

    /** A renderer that only gives the model. */
    private static final class Renderer
            implements GeoRenderer<GeoAnimatable, Void, LivingEntityRenderState> {
        private final GeoModel<GeoAnimatable> model;

        private Renderer(BakedGeoModel model) {
            // The model that stands in for a missing one needs a loader.
            BakedGeoModel loaded =
                    new BakedGeoModel(model.topLevelBones(), model.locators(), model.properties()) {
                        @Override
                        public boolean isMissingno() {
                            return false;
                        }
                    };
            this.model =
                    new GeoModel<>() {
                        @Override
                        public Identifier getModelResource(GeoRenderState renderState) {
                            return SKIN;
                        }

                        @Override
                        public Identifier getTextureResource(GeoRenderState renderState) {
                            return SKIN;
                        }

                        @Override
                        public Identifier getAnimationResource(GeoAnimatable animatable) {
                            return SKIN;
                        }

                        @Override
                        public BakedGeoModel getBakedModel(Identifier location) {
                            return loaded;
                        }
                    };
        }

        @Override
        public GeoModel<GeoAnimatable> getGeoModel() {
            return this.model;
        }

        @Override
        public LivingEntityRenderState createRenderState(
                GeoAnimatable animatable, @Nullable Void relatedObject) {
            return new State(WHITE);
        }

        @Override
        public void fireCompileRenderLayersEvent() {}

        @Override
        public void fireCompileRenderStateEvent(
                GeoAnimatable animatable,
                @Nullable Void relatedObject,
                LivingEntityRenderState renderState,
                float partialTick) {}

        @Override
        public boolean firePreRenderEvent(
                RenderPassInfo<LivingEntityRenderState> renderPassInfo,
                SubmitNodeCollector renderTasks) {
            return true;
        }
    }
}
