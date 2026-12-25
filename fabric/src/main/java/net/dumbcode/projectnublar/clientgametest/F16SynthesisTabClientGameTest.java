package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.sequencer.screen.BeginButton;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * F1.6 scene P1: the Synthesis tab of the approved picture ({@code
 * docs/mockups/2026-12-17-synthesis-upgrade-slots-approved.png}, D915; the 320 px frame D934), with
 * reduced motion on. The Sequencer has a drive with a whole Tyrannosaurus genome, a chicken Embryo
 * Syringe, a water bucket, 16 sugar and 16 oak leaves; the bone matter changes per picture.
 *
 * <p>{@code f16_p1_low_bone_351}: the 351 px frame with 2 bone meal in the tank. The "Bone Matter"
 * name, its amount "2/16" and its white tick line at the middle of the bar are amber; the bone meal
 * slot above that bar has the amber glow and is the only thing that glows. The status chip at the
 * top left shows the amber alert icon and "Add bone matter". Begin, the tab-shaped button at the
 * top centre, is dim blue-grey with its label "Begin". The other three tanks have white names, a
 * full bar in their own colours and a white tick at the middle (water at "100%").
 *
 * <p>{@code f16_p1_ready_351}: the same tab with 16 bone meal. All four bars are full; names are
 * white and the amounts "100%" and "16/16" are dim and bold. The status chip shows a green tick and
 * "Ready". Begin is green, it has a soft green glow around it, and nothing else glows. The embryo
 * outline sits in the centre over the still blue rings, with no cyan fill; the empty arrow points
 * from the syringe slot under it to the empty output slot. The outlined "Upgrades" box at the
 * bottom left holds the empty chip and tank slots. No text is cut ("…") and no text, bar or slot
 * lies on another one. Behind each amount the blue rings are only faint, so the "100%" of the water
 * reads at once although a ring crosses it (P39).
 *
 * <p>{@code f16_p1_ready_320}: the same state in the 320 px frame: every part as in {@code
 * f16_p1_ready_351}, closer together; the Bone Matter and Plant Matter amounts move under their
 * bars. Nothing is cut off at the frame's edges.
 */
public final class F16SynthesisTabClientGameTest implements FabricClientGameTest {
    private static final int LOW_BONE_MEAL = 2;
    private static final int MORE_BONE_MEAL = 14;
    private static final int FULL_MATTER = 16;
    private static final int FULL_WATER_MB = 1_000;
    private static final int MATTER_PER_RUN = 8;
    private static final int BONE_FILL_LEFT = 245;
    private static final int HALF_OF_FILL = 48;
    private static final int AMBER = 0xFFF0B43C;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int TEXT_HEIGHT = 9;
    private static final int GLOW_ROOM = 8;

    /** The ring arcs and the logo, and the frame art that covers them behind a number. */
    private static final Identifier RINGS = Constants.modLoc("textures/gui/center_pieces.png");

    private static final Identifier FRAME = Constants.modLoc("textures/gui/sequencer.png");
    private static final float RING_RADIUS = 87.5F;
    private static final int FRAME_HEIGHT = 199;

    /** The share of a ring's light behind a number: the plan's start value for P39. */
    private static final float RING_LIGHT = 0.35F;

    private static final float LIGHT_TOLERANCE = 0.01F;
    private static final List<String> NAMES =
            List.of("Water", "Sugar", "Bone Matter", "Plant Matter");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            SynthesisScene scene = new SynthesisScene(context, world);
            try (Restore motion = scene.scene.reducedMotion();
                    Restore window = scene.scene.window(SynthesisScene.WIDE_WINDOW)) {
                scene.place(machine ->
                        machine.setItem(
                                SequencerMachine.SLOT_BONE_MATTER,
                                new ItemStack(Items.BONE_MEAL, LOW_BONE_MEAL)));
                scene.openSynthesis();
                scene.waitForReason(SynthesisBlock.BONE_MATTER);
                waitForLevels(scene, LOW_BONE_MEAL);
                context.runOnClient(F16SynthesisTabClientGameTest::checkLowBone);
                scene.capture("f16_p1_low_bone_351");

                scene.change(machine ->
                        machine.setItem(
                                SequencerMachine.SLOT_BONE_MATTER,
                                new ItemStack(Items.BONE_MEAL, MORE_BONE_MEAL)));
                scene.waitForReason(SynthesisBlock.NONE);
                waitForLevels(scene, FULL_MATTER);
                context.runOnClient(client -> checkReady(client, SynthesisScene.WIDE_WIDTH));
                scene.capture("f16_p1_ready_351");

                try (Restore narrow = scene.scene.window(SynthesisScene.NARROW_WINDOW)) {
                    context.waitFor(client ->
                            SynthesisScene.isNarrow(SynthesisScene.screen(client))
                                    && SynthesisScene.screen(client)
                                            .getMenu()
                                            .waterInputDisplaySlot
                                            .isActive());
                    context.runOnClient(client -> checkReady(client, SynthesisScene.NARROW_WIDTH));
                    scene.capture("f16_p1_ready_320");
                }
            }
        }
    }

    /** Waits until the tab's data shows a full water tank, 16 sugar and plant matter, and bone. */
    private static void waitForLevels(SynthesisScene scene, int bone) {
        scene.context.waitFor(client -> {
            SequencerMenu menu = SynthesisScene.screen(client).getMenu();
            return menu.getDataSlot(SequencerBlockEntity.DATA_WATER_LEVEL) == FULL_WATER_MB
                    && menu.getDataSlot(SequencerBlockEntity.DATA_SUGAR_LEVEL) == FULL_MATTER
                    && menu.getDataSlot(SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL) == FULL_MATTER
                    && menu.getDataSlot(SequencerBlockEntity.DATA_BONE_MATTER_LEVEL) == bone
                    && menu.getDataSlot(SequencerBlockEntity.DATA_BONE_MATTER_COST)
                            == MATTER_PER_RUN;
        });
    }

    /** 2 bone matter: amber name, amount and tick, the bone slot's glow, the chip, a dim Begin. */
    private static void checkLowBone(Minecraft client) {
        SequencerScreen screen = SynthesisScene.screen(client);
        GuiRenderState state = SynthesisScene.frame(client);
        List<DrawnText> texts = GuiProbe.text(state);
        require(text(texts, "Add bone matter") != null, "The chip does not say Add bone matter");
        for (String name : NAMES) {
            DrawnText line = text(texts, name);
            require(line != null, "The tab does not name " + name);
            int expected = name.equals("Bone Matter") ? AMBER : WHITE;
            require(
                    line.colour() == expected,
                    name + " is drawn in " + Integer.toHexString(line.colour()));
        }
        DrawnText amount = text(texts, "2/16");
        require(amount != null && amount.colour() == AMBER, "The bone amount is not amber 2/16");

        List<BlitRenderState> ticks = SynthesisScene.sprites(client, state, "tick");
        int boneTickX = SynthesisScene.frameLeft(screen) + BONE_FILL_LEFT + HALF_OF_FILL;
        List<BlitRenderState> amber = ticks.stream().filter(tick -> tick.color() == AMBER).toList();
        require(
                ticks.size() == 4 && amber.size() == 1 && amber.getFirst().x0() == boneTickX,
                "Expected one amber tick at x " + boneTickX + " of four: " + ticks);

        ScreenRectangle boneWell = SynthesisScene.inFrame(screen, 284, 36, 18, 18);
        List<BlitRenderState> glow = SynthesisScene.sprites(client, state, "glow_well");
        require(!glow.isEmpty(), "The bone matter slot does not glow");
        for (BlitRenderState piece : glow) {
            require(
                    SynthesisScene.inside(
                            SynthesisScene.boundsOf(piece),
                            SynthesisScene.grow(boneWell, GLOW_ROOM)),
                    "A slot glow lies outside the bone matter slot: " + piece.bounds());
        }
        require(
                SynthesisScene.sprites(client, state, "glow_begin").isEmpty()
                        && SynthesisScene.sprites(client, state, "glow_well_done").isEmpty(),
                "Something other than the bone matter slot glows");

        BeginButton begin = SynthesisScene.begin(screen);
        require(
                begin.visible
                        && !begin.active
                        && !SynthesisScene.sprites(client, state, "begin_dim").isEmpty()
                        && GuiProbe.blits(client, state, BeginButton.READY_SPRITE).isEmpty(),
                "Begin is not dim with 2 bone matter");
    }

    /** Every input in: Ready, a green Begin with the only glow, nothing cut, nothing on another. */
    private static void checkReady(Minecraft client, int frameWidth) {
        SequencerScreen screen = SynthesisScene.screen(client);
        require(
                SynthesisScene.frameWidth(screen) == frameWidth,
                "The window shows the " + SynthesisScene.frameWidth(screen) + " px frame");
        GuiRenderState state = SynthesisScene.frame(client);
        List<DrawnText> texts = GuiProbe.text(state);
        for (String expected : List.of("Ready", "Upgrades", "Begin", "100%")) {
            require(text(texts, expected) != null, "The tab does not show " + expected);
        }
        long counts = texts.stream().filter(line -> line.value().equals("16/16")).count();
        require(counts == 3, "Expected three 16/16 amounts, found " + counts);
        for (DrawnText line : texts) {
            require(!line.value().contains("…"), "A text is cut: " + line.value());
        }

        int left = SynthesisScene.frameLeft(screen);
        Set<String> laidOut = Set.of("Water", "Sugar", "Bone Matter", "Plant Matter", "Upgrades");
        List<ScreenRectangle> boxes = new ArrayList<>();
        for (DrawnText line : texts) {
            if (laidOut.contains(line.value()) || line.value().matches("100%|16/16")) {
                ScreenRectangle box =
                        new ScreenRectangle(
                                line.x(), line.y(), client.font.width(line.value()), TEXT_HEIGHT);
                require(
                        box.left() >= left && box.right() <= left + frameWidth,
                        line.value() + " leaves the " + frameWidth + " px frame");
                boxes.add(box);
            }
        }
        require(boxes.size() == 9, "Expected 9 names and amounts, found " + boxes.size());
        for (int i = 0; i < boxes.size(); i++) {
            for (int j = i + 1; j < boxes.size(); j++) {
                require(
                        boxes.get(i).intersection(boxes.get(j)) == null,
                        "Two texts lie on each other: " + boxes.get(i) + " " + boxes.get(j));
            }
        }

        requireFaintRings(client, screen, state, texts);
        BeginButton begin = SynthesisScene.begin(screen);
        require(
                begin.visible
                        && begin.active
                        && !GuiProbe.blits(client, state, BeginButton.READY_SPRITE).isEmpty(),
                "Begin is not green with every input in");
        List<BlitRenderState> glow = SynthesisScene.sprites(client, state, "glow_begin");
        require(!glow.isEmpty(), "Begin does not glow");
        for (BlitRenderState piece : glow) {
            require(
                    SynthesisScene.inside(
                            SynthesisScene.boundsOf(piece),
                            SynthesisScene.grow(begin.getRectangle(), GLOW_ROOM)),
                    "A glow lies outside Begin: " + piece.bounds());
        }
        require(
                SynthesisScene.sprites(client, state, "glow_well").isEmpty()
                        && SynthesisScene.sprites(client, state, "glow_well_done").isEmpty(),
                "A slot glows beside Begin");
        List<BlitRenderState> ticks = SynthesisScene.sprites(client, state, "tick");
        require(
                ticks.size() == 4 && ticks.stream().allMatch(tick -> tick.color() == WHITE),
                "Expected four white ticks: " + ticks);
    }

    /**
     * P39: over the rings and under each amount lies a piece of the frame art that leaves about a
     * third of the ring's light. At least one amount must lie inside the circle of the rings. The
     * game sorts elements that do not overlap as it likes, so only a ring at the amount counts.
     */
    private static void requireFaintRings(
            Minecraft client, SequencerScreen screen, GuiRenderState state, List<DrawnText> texts) {
        List<Object> order = SynthesisScene.elements(state);
        List<BlitRenderState> rings = SynthesisScene.textureBlits(client, state, RINGS);
        require(!rings.isEmpty(), "The tab draws no rings");
        List<BlitRenderState> shades =
                SynthesisScene.textureBlits(client, state, FRAME).stream()
                        .filter(blit -> hidesMostLight(blit.color()))
                        .toList();
        float centreX = SynthesisScene.frameLeft(screen) + SynthesisScene.frameWidth(screen) / 2F;
        float centreY = screen.topPos() + FRAME_HEIGHT / 2F;
        int crossed = 0;
        for (DrawnText line : texts) {
            if (!line.value().matches("100%|16/16")) {
                continue;
            }
            ScreenRectangle box =
                    new ScreenRectangle(
                            line.x(), line.y(), client.font.width(line.value()), TEXT_HEIGHT);
            int lastRing =
                    rings.stream()
                            .filter(ring -> SynthesisScene.boundsOf(ring).overlaps(box))
                            .mapToInt(order::indexOf)
                            .max()
                            .orElse(-1);
            require(
                    shades.stream()
                            .filter(blit -> order.indexOf(blit) > lastRing)
                            .anyMatch(blit ->
                                    SynthesisScene.inside(box, SynthesisScene.boundsOf(blit))),
                    "The rings shine at full light behind " + line.value() + " at " + box);
            double dx = Math.max(0, Math.max(box.left() - centreX, centreX - box.right()));
            double dy = Math.max(0, Math.max(box.top() - centreY, centreY - box.bottom()));
            if (Math.hypot(dx, dy) < RING_RADIUS) {
                crossed++;
            }
        }
        require(crossed > 0, "No amount lies on the rings: the check of their light is blind");
    }

    private static boolean hidesMostLight(int colour) {
        float light = 1 - ARGB.alpha(colour) / 255F;
        return Math.abs(light - RING_LIGHT) < LIGHT_TOLERANCE;
    }

    private static @Nullable DrawnText text(List<DrawnText> texts, String value) {
        for (DrawnText line : texts) {
            if (line.value().equals(value)) {
                return line;
            }
        }
        return null;
    }
}
