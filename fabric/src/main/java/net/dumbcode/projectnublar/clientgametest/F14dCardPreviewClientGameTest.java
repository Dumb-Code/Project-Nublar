package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.F14dSequencerClientGameTest.angle;
import static net.dumbcode.projectnublar.clientgametest.F14dSequencerClientGameTest.drag;
import static net.dumbcode.projectnublar.clientgametest.F14dSequencerClientGameTest.picture;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.platform.FabricBlockCorners;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.BlockModelFeatureRenderer;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/**
 * The Sequence card, measured before the picture clips it.
 *
 * <p>{@code f14d_card_wide_<species>_<degrees>} and {@code f14d_card_narrow_<species>_<degrees>}
 * show the named animal whole at 0, 90, 180 and 270 degrees. Cod, salmon, tropical fish and
 * pufferfish stand upright without a sex button. {@code f14d_card_long} and {@code
 * f14d_card_long_narrow} show the longest dimorphic name ending before the button in each layout.
 * No current species name is cut.
 *
 * <p>{@code f14d_card_female} and {@code f14d_card_male} show the two Tyrannosaurus looks, matching
 * symbol and hover text. {@code f14d_card_zoom} shows 2x on the head, {@code f14d_card_pan} the
 * same pose shifted right, {@code f14d_card_turn} the turned animal. {@code f14d_card_inspect}
 * shows the large preview and sex button without a slot dialog. {@code f14d_card_back} and {@code
 * f14d_card_escape} restore the same card and turn.
 *
 * <p>{@code f114_card_mooshroom} shows the whole Mooshroom with its mushrooms under the row of its
 * name. {@code f114_card_mooshroom_zoom} shows it twice as large: the picture is cut under the name
 * row, so no mushroom and no horn stands behind or over a letter of "Mooshroom" (P38).
 */
public final class F14dCardPreviewClientGameTest implements FabricClientGameTest {
    private static final WindowSize NARROW = new WindowSize(668, 520, 2);

    /** A line of text with its shadow. */
    private static final int TEXT_HEIGHT = 9;

    private static final Set<EntityType<?>> FISH =
            Set.of(
                    EntityTypes.COD,
                    EntityTypes.SALMON,
                    EntityTypes.TROPICAL_FISH,
                    EntityTypes.PUFFERFISH);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            var rex = EntityInit.TYRANNOSAURUS_REX.get();
            test.place(Playtest.driveWith(rex), Playtest.genome(rex));
            var animals = context.computeOnClient(client -> animals());
            List<String> overflow = new ArrayList<>();
            try (Restore motion = test.scene.reducedMotion()) {
                try (Restore window = test.scene.window(Playtest.WIDE)) {
                    test.open();
                    sex(test, false);
                    test.click(test.box("SexButton"));
                    sex(test, true);
                    F14dSequencerClientGameTest.controls(test, 4, "f14d_card_");
                    inspect(test);
                    mooshroom(test);
                    sweep(test, animals, "wide", overflow);
                    test.close();
                }
                try (Restore window = test.scene.window(NARROW)) {
                    test.open();
                    sweep(test, animals, "narrow", overflow);
                }
            }
            require(overflow.isEmpty(), "Cards outside their picture " + overflow);
        }
    }

    private static List<EntityType<?>> animals() {
        Set<EntityType<?>> all = new LinkedHashSet<>(SpeciesRegistry.projections().keySet());
        require(all.contains(EntityInit.TYRANNOSAURUS_REX.get()), "Empty dinosaur list");
        all.addAll(GeneTable.current().animals().keySet());
        for (var id : AnimalCard.synced().keySet()) {
            // The default card and a species that is not in the game have no entity type.
            BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(all::add);
        }
        all.addAll(FISH);
        require(all.contains(EntityTypes.MOOSHROOM), "The sweep has no Mooshroom");
        return all.stream()
                .sorted(
                        Comparator.comparing(
                                type -> BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()))
                .toList();
    }

    private static void sex(Playtest test, boolean male) {
        var button = test.box("SexButton");
        int x = button.left() + button.width() / 2;
        int y = button.top() + button.height() / 2;
        test.fixture.pointAtGui(x, y);
        test.context.waitTicks(5);
        test.context.runOnClient(client -> {
            var frame = Playtest.frame(client, x, y);
            var group = EditPreviewClientGameTest.preview(frame);
            var state = (LivingEntityRenderState) group.entities().getFirst().renderState();
            Boolean shownMale = state.getGeckolibData(DinosaurRenderer.MALE);
            require(
                    state.entityType == EntityInit.TYRANNOSAURUS_REX.get()
                            && Boolean.valueOf(male).equals(shownMale)
                            && frame.hasText(male ? "♂" : "♀")
                            && frame.hasText(male ? "Male" : "Female")
                            && button.width() == 12
                            && button.height() == 11,
                    "Wrong Tyrannosaurus sex, button or hover text " + frame.texts());
        });
        test.fixture.capture(male ? "f14d_card_male" : "f14d_card_female");
        test.fixture.pointAtGui(2, 2);
        test.context.waitTicks(5);
        test.check(frame ->
                require(
                        frame.hasText(male ? "♂" : "♀")
                                && !frame.hasText("Male")
                                && !frame.hasText("Female"),
                        "The sex label remained when the pointer left the button "
                                + frame.texts()));
    }

    private static void inspect(Playtest test) {
        var slot = F14dSequencerClientGameTest.inputSlot(test);
        var before = picture(test);
        for (String exit : List.of("back", "escape")) {
            test.click(test.box("PreviewInspectButton"));
            test.box("SexButton");
            test.click(slot.x(), slot.y());
            test.check(frame -> {
                var menu = Playtest.screen(frame.client()).getMenu();
                require(
                        !menu.dnaInputDisplaySlot.isActive()
                                && !SequencerPlayer.showsPopup(frame.client())
                                && EditPreviewClientGameTest.preview(frame).x0() < before.x0(),
                        "Inspect exposed the sample slot");
            });
            if (exit.equals("back")) {
                test.capture("f14d_card_inspect");
                test.click(test.box("BackLink"));
            } else {
                test.escape();
            }
            var after = picture(test);
            require(
                    after.x0() == before.x0()
                            && Math.abs(angle(after) - angle(before)) < 1
                            && Math.abs(after.scale() - before.scale()) < 0.01
                            && after.entities().getFirst().renderState().entityType
                                    == EntityInit.TYRANNOSAURUS_REX.get(),
                    "Lost card view after " + exit);
            test.capture("f14d_card_" + exit);
        }
    }

    /** P38: a zoom that lifts the Mooshroom's mushrooms to its name draws none of them there. */
    private static void mooshroom(Playtest test) {
        show(test, EntityTypes.MOOSHROOM, false);
        test.capture("f114_card_mooshroom");
        var card = picture(test);
        test.fixture.pointAtGui((card.x0() + card.x1()) / 2, (card.y0() + card.y1()) / 2);
        for (int step = 0; step < 4; step++) {
            test.context.getInput().scroll(1);
            test.context.waitTick();
        }
        test.check(frame -> {
            var zoomed = EditPreviewClientGameTest.preview(frame);
            String full = EntityTypes.MOOSHROOM.getDescription().getString();
            int nameBottom =
                    frame.texts().stream()
                                    .filter(text ->
                                            text.value().equals(full)
                                                    && text.x() >= zoomed.x0()
                                                    && text.x() < zoomed.x1()
                                                    && text.y() >= zoomed.y0() - 1
                                                    && text.y() < zoomed.y1())
                                    .findFirst()
                                    .orElseThrow(() ->
                                            new IllegalStateException(
                                                    "The card has no whole name: " + frame.texts()))
                                    .y()
                            + TEXT_HEIGHT;
            var animal = zoomed.entities().getFirst();
            var bounds = bounds(frame, animal);
            require(bounds.carriedCorners > 0, "The check does not see the mushrooms");
            float top = animal.y() + bounds.top * zoomed.scale();
            require(
                    top < nameBottom,
                    "The Mooshroom ends at " + top + ", under its name: the check is blind");
            var cut = zoomed.scissorArea();
            require(
                    cut != null && cut.top() >= nameBottom,
                    "The Mooshroom draws over its name, which ends at " + nameBottom + ": " + cut);
        });
        test.capture("f114_card_mooshroom_zoom");
    }

    private static void sweep(
            Playtest test, List<EntityType<?>> animals, String layout, List<String> overflow) {
        boolean narrow = layout.equals("narrow");
        int longest = 0;
        EntityType<?> longestType = EntityInit.TYRANNOSAURUS_REX.get();
        for (var type : animals) {
            show(test, type, narrow);
            int width = test.context.computeOnClient(client -> checkName(client, type));
            if (width > longest) {
                longest = width;
                longestType = type;
            }
            for (int target = 0; target < 360; target += 90) {
                var group = picture(test);
                int delta = (int) Math.round(Math.IEEEremainder(target - angle(group), 360));
                drag(
                        test,
                        GLFW.GLFW_MOUSE_BUTTON_LEFT,
                        group.x0() + 24 + target / 10,
                        (group.y0() + group.y1()) / 2,
                        delta);
                String name =
                        "f14d_card_"
                                + layout
                                + "_"
                                + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()
                                + "_"
                                + target;
                int degrees = target;
                test.check(frame -> measure(frame, type, narrow, degrees, name, overflow));
                test.capture(name);
            }
        }
        require(longest > 0, "No dimorphic species in the " + layout + " list");
        if (longestType != animals.getLast()) {
            show(test, longestType, narrow);
        }
        test.capture(narrow ? "f14d_card_long_narrow" : "f14d_card_long");
    }

    private static int checkName(Minecraft client, EntityType<?> type) {
        var frame = Playtest.frame(client);
        var button =
                Playtest.widgets(client, AbstractWidget.class).stream()
                        .filter(widget -> widget.getClass().getSimpleName().equals("SexButton"))
                        .findFirst();
        if (button.isEmpty()) {
            return 0;
        }
        var box = button.orElseThrow().getRectangle();
        int left = EditPreviewClientGameTest.preview(frame).x0();
        String full = type.getDescription().getString();
        int width = client.font.width(full);
        require(
                width > 0
                        && frame.texts().stream()
                                .anyMatch(text ->
                                        text.value().equals(full)
                                                && text.y() >= box.top()
                                                && text.y() < box.bottom()
                                                && text.x() >= left
                                                && text.x() + width < box.left()),
                "Missing, cut or overlapping name before the sex button " + full);
        return width;
    }

    private static boolean hasButton(Minecraft client) {
        return Playtest.widgets(client, AbstractWidget.class).stream()
                .anyMatch(w -> w.getClass().getSimpleName().equals("SexButton"));
    }

    private static void show(Playtest test, EntityType<?> type, boolean narrow) {
        test.load(Playtest.driveWith(type), Playtest.genome(EntityInit.TYRANNOSAURUS_REX.get()));
        if (narrow) {
            var rows = test.box("SpeciesList");
            test.click(rows.left() + 12, rows.top() + 10);
        }
        test.context.waitFor(client -> Playtest.frame(client).hasSprite("card_panel"));
        test.fixture.sync();
        var group = picture(test);
        require(
                group.entities().size() == 1
                        && group.entities().getFirst().renderState().entityType == type,
                "Card failed to show " + type);
    }

    private static void measure(
            Playtest.Frame frame,
            EntityType<?> type,
            boolean narrow,
            int target,
            String name,
            List<String> overflow) {
        var group = EditPreviewClientGameTest.preview(frame);
        var animal = group.entities().getFirst();
        require(
                group.entities().size() == 1
                        && animal.renderState().entityType == type
                        && Math.abs(Math.IEEEremainder(angle(group) - target, 360)) < 1
                        && group.x1() - group.x0() == (narrow ? 158 : 134)
                        && group.y1() - group.y0() == (narrow ? 84 : 64),
                "Wrong card, frame or rotation " + name);
        if (FISH.contains(type)) {
            require(
                    animal.renderState() instanceof LivingEntityRenderState fish
                            && fish.isInWater
                            && !hasButton(frame.client()),
                    "Dry fish or sex button " + name);
        }
        var bounds = bounds(frame, animal);
        require(bounds.left < bounds.right && bounds.top < bounds.bottom, "Empty draw " + name);
        float scale = group.scale();
        require(scale > 0, "No size " + name);
        // The name's row is the top 16 px of the model area.
        float past =
                Math.max(
                        Math.max(
                                group.x0() - animal.x() - bounds.left * scale,
                                animal.x() + bounds.right * scale - group.x1()),
                        Math.max(
                                group.y0() + 15 - animal.y() - bounds.top * scale,
                                animal.y() + bounds.bottom * scale - group.y1()));
        if (past > 0.01) {
            overflow.add(name + " by " + past + " px");
        }
    }

    /** Replays the card's rotation into a fresh collector. Nothing clips these submissions. */
    private static Bounds bounds(Playtest.Frame frame, GuiEntityGroupRenderState.Entry animal) {
        var pose = new PoseStack();
        pose.mulPose(animal.rotation());
        var drawn = new SubmitNodeStorage();
        frame.client()
                .getEntityRenderDispatcher()
                .submit(animal.renderState(), new CameraRenderState(), 0, 0, 0, pose, drawn);
        var bounds = new Bounds();
        drawn.drainPhases(phase -> phase.sortInto((submit, ordered) -> bounds.include(submit)));
        return bounds;
    }

    /** Vanilla model corners, carried blocks and the custom vertices of dinosaur layers. */
    private static final class Bounds implements VertexConsumer {
        private float left = Float.POSITIVE_INFINITY;
        private float right = Float.NEGATIVE_INFINITY;
        private float top = Float.POSITIVE_INFINITY;
        private float bottom = Float.NEGATIVE_INFINITY;

        /** The corners of the blocks that the animal carries. */
        private int carriedCorners;

        void include(SubmitNode submit) {
            if (submit instanceof ModelFeatureRenderer.Submit<?> model) {
                model(model);
            } else if (submit instanceof CustomFeatureRenderer.Submit custom) {
                custom.customGeometryRenderer().render(custom.pose(), this);
            } else if (submit instanceof BlockModelFeatureRenderer.Submit block) {
                for (var part : block.modelParts()) {
                    for (var side : Direction.values()) {
                        quads(block, part.getQuads(side));
                    }
                    quads(block, part.getQuads(null));
                }
            } else {
                // Fabric submits a carried block, such as a mushroom, as a mesh.
                var corners = FabricBlockCorners.of(submit);
                corners.forEach(point -> addVertex(point.x(), point.y(), point.z()));
                this.carriedCorners += corners.size();
            }
        }

        private void quads(BlockModelFeatureRenderer.Submit block, List<BakedQuad> quads) {
            for (var quad : quads) {
                for (int i = 0; i < 4; i++) {
                    var point =
                            block.pose().pose().transformPosition(quad.position(i), new Vector3f());
                    addVertex(point.x(), point.y(), point.z());
                }
            }
        }

        private <S> void model(ModelFeatureRenderer.Submit<S> submit) {
            submit.model().setupAnim(submit.state());
            var pose = new PoseStack();
            pose.last().set(submit.pose());
            submit.model().root().getExtentsForGui(pose, p -> addVertex(p.x(), p.y(), p.z()));
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.left = Math.min(this.left, x);
            this.right = Math.max(this.right, x);
            this.top = Math.min(this.top, y);
            this.bottom = Math.max(this.bottom, y);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int colour) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
