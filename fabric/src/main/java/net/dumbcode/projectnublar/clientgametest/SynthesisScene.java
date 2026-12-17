package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.BeginButton;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import org.joml.Matrix3x2fc;
import org.lwjgl.glfw.GLFW;

/**
 * The shared steps of the F1.6 Synthesis scenes: a Sequencer that can start a run (the server's
 * {@link SequencerMachine#rigSynthesis}: a Hard Drive with a whole Tyrannosaurus genome, a water
 * bucket, 16 bone meal, sugar and oak leaves, a chicken Embryo Syringe, a full buffer and a
 * Creative Generator), its screen on the Synthesis tab, and reads of the drawn frame. GameTest
 * thread only, unless a method says otherwise.
 */
final class SynthesisScene {
    /** The window of the 351 px frame: a GUI of 360 x 240 pixels, 3 x drawn. */
    static final WindowSize WIDE_WINDOW = new WindowSize(1080, 720, 3);

    /** The window of the 320 px frame: a GUI of 334 x 260 pixels, 2 x drawn (D934). */
    static final WindowSize NARROW_WINDOW = new WindowSize(668, 520, 2);

    static final int WIDE_WIDTH = 351;
    static final int NARROW_WIDTH = 320;

    /** The pointer's place for pictures: away from every control. */
    static final int AWAY = 2;

    /** The left edge of the embryo strip in the frame: wide and narrow (SynthesisLayout). */
    private static final int WIDE_STRIP_X = 111;

    private static final int NARROW_STRIP_X = 95;
    private static final int SYNTHESIS_TAB_X = 305;
    private static final int TAB_Y = 10;
    private static final int TIMEOUT_TICKS = 100;

    final ClientGameTestContext context;
    final TestSingleplayerContext world;
    final Fixture fixture;
    final ProcessorScene scene;

    SynthesisScene(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        this.fixture = new Fixture(context, world);
        this.scene = new ProcessorScene(context, world);
    }

    /**
     * Places a Sequencer that can start a run, then changes it on the server before its first tick,
     * so a changed input slot is what the first intake takes.
     */
    void place(Consumer<SequencerBlockEntity> change) {
        this.world
                .getServer()
                .runOnServer(server -> {
                    SequencerBlockEntity machine =
                            MachineChainClientGameTest.placeSequencer(
                                    server.overworld(), Fixture.MASTER);
                    SequencerMachine.rigSynthesis(machine);
                    change.accept(machine);
                });
        Fixture.waitForMachine(this.context, Fixture.MASTER, BlockInit.SEQUENCER.block().get());
    }

    /** Changes the Sequencer on the server and waits for both sides. */
    void change(Consumer<SequencerBlockEntity> change) {
        this.world.getServer().runOnServer(server -> change.accept(machine(server)));
        this.fixture.sync();
    }

    /** Runs a check of the Sequencer on the server thread. */
    void checkServer(Consumer<SequencerBlockEntity> check) {
        this.world.getServer().runOnServer(server -> check.accept(machine(server)));
    }

    private static SequencerBlockEntity machine(MinecraftServer server) {
        return (SequencerBlockEntity) server.overworld().getBlockEntity(Fixture.MASTER);
    }

    /** Opens the Sequencer with a use on its front and shows the Synthesis tab with a click. */
    void openSynthesis() {
        SequencerFaultChipClientGameTest.open(this.fixture);
        int[] tab =
                this.context.computeOnClient(client -> {
                    SequencerScreen screen = screen(client);
                    require(
                            screen.width >= WIDE_WIDTH,
                            "Open the Synthesis tab in the wide frame: the tab is placed for it");
                    return new int[] {screen.leftPos() + SYNTHESIS_TAB_X, screen.topPos() + TAB_Y};
                });
        click(tab[0], tab[1]);
        this.context.waitFor(
                client -> screen(client).getMenu().waterInputDisplaySlot.isActive(), TIMEOUT_TICKS);
        park();
    }

    /** Waits until the open menu sends this reason of the Synthesis tab. */
    void waitForReason(SynthesisBlock reason) {
        try {
            this.context.waitFor(
                    client ->
                            client.gui.screen() instanceof SequencerScreen screen
                                    && screen.getMenu()
                                                    .getDataSlot(
                                                            SequencerBlockEntity
                                                                    .DATA_SYNTHESIS_BLOCK)
                                            == reason.id(),
                    TIMEOUT_TICKS);
        } catch (AssertionError timeout) {
            int shown =
                    this.context.computeOnClient(client ->
                            screen(client)
                                    .getMenu()
                                    .getDataSlot(SequencerBlockEntity.DATA_SYNTHESIS_BLOCK));
            throw new IllegalStateException(
                    "The tab shows the reason " + SynthesisBlock.byId(shown) + ", not " + reason,
                    timeout);
        }
    }

    /** Waits until Begin takes clicks, then clicks its middle, as a player does. */
    void pressBegin() {
        this.context.waitFor(
                client -> {
                    BeginButton button = begin(screen(client));
                    return button.visible && button.active;
                },
                TIMEOUT_TICKS);
        ScreenRectangle box =
                this.context.computeOnClient(client -> begin(screen(client)).getRectangle());
        click(box.left() + box.width() / 2, box.top() + box.height() / 2);
    }

    /** Clicks a place in GUI pixels with the left button and waits for both sides. */
    void click(int x, int y) {
        this.fixture.pointAtGui(x, y);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.fixture.sync();
    }

    /** Moves the pointer away from every control. */
    void park() {
        this.fixture.pointAtGui(AWAY, AWAY);
    }

    /** Parks the pointer, waits one tick and saves a picture. */
    void capture(String name) {
        park();
        this.context.waitTick();
        this.fixture.capture(name);
    }

    /** The open Sequencer screen. Client thread only. */
    static SequencerScreen screen(Minecraft client) {
        return SequencerFaultChipClientGameTest.screen(client);
    }

    /** The Begin button of the Synthesis tab. Client thread only. */
    static BeginButton begin(SequencerScreen screen) {
        for (var child : screen.children()) {
            if (child instanceof BeginButton button) {
                return button;
            }
        }
        throw new IllegalStateException("The screen has no Begin button");
    }

    /** Draws one frame of the screen with the pointer away. Client thread only. */
    static GuiRenderState frame(Minecraft client) {
        return GuiProbe.screen(client, screen(client), AWAY, AWAY);
    }

    /** True for the 320 px frame. */
    static boolean isNarrow(SequencerScreen screen) {
        return screen.width < WIDE_WIDTH;
    }

    /** The width of the frame in GUI pixels: 351, or 320 in a narrow window. */
    static int frameWidth(SequencerScreen screen) {
        return isNarrow(screen) ? NARROW_WIDTH : WIDE_WIDTH;
    }

    /** The left edge of the frame art in the window, in GUI pixels. */
    static int frameLeft(SequencerScreen screen) {
        return screen.leftPos() + (WIDE_WIDTH - frameWidth(screen)) / 2;
    }

    /** The left edge of the embryo strip in the window, in GUI pixels. */
    static int stripLeft(SequencerScreen screen) {
        return frameLeft(screen) + (isNarrow(screen) ? NARROW_STRIP_X : WIDE_STRIP_X);
    }

    /**
     * A box of the frame in window GUI pixels.
     *
     * @param x the left edge from the frame's left edge
     * @param y the top edge from the frame's top edge
     */
    static ScreenRectangle inFrame(SequencerScreen screen, int x, int y, int width, int height) {
        return new ScreenRectangle(frameLeft(screen) + x, screen.topPos() + y, width, height);
    }

    /** The area that the start animation dims and clips its lights to (SynthesisLayout). */
    static ScreenRectangle motionArea(SequencerScreen screen) {
        return inFrame(screen, 4, 21, frameWidth(screen) - 8, 183 - 21);
    }

    /** The id of a sprite of the Synthesis tab. */
    static Identifier sprite(String name) {
        return Constants.modLoc("sequencer/synthesis/" + name);
    }

    /** The blits of an atlas sprite in a frame. Client thread only. */
    static List<BlitRenderState> sprites(Minecraft client, GuiRenderState state, String name) {
        return GuiProbe.blits(client, state, sprite(name));
    }

    /** The blits of a plain texture (not an atlas sprite), in draw order. Client thread only. */
    static List<BlitRenderState> textureBlits(
            Minecraft client, GuiRenderState state, Identifier texture) {
        var view = client.getTextureManager().getTexture(texture).getTextureView();
        List<BlitRenderState> found = new ArrayList<>();
        state.forEachElement(
                element -> {
                    if (element instanceof BlitRenderState blit
                            && blit.textureSetup().texure0() == view) {
                        found.add(blit);
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        return List.copyOf(found);
    }

    /** Every element of a frame, in the order of drawing. */
    static List<Object> elements(GuiRenderState state) {
        List<Object> all = new ArrayList<>();
        state.forEachElement(all::add, GuiRenderState.TraverseRange.ALL);
        return all;
    }

    /** The size factor of a pose: the length of its first column. */
    static float scaleOf(Matrix3x2fc pose) {
        return (float) Math.hypot(pose.m00(), pose.m01());
    }

    /** The drawn box of a blit in window GUI pixels. */
    static ScreenRectangle boundsOf(BlitRenderState blit) {
        ScreenRectangle bounds = blit.bounds();
        require(bounds != null, "A blit has no bounds: " + blit);
        return bounds;
    }

    /** True when {@code inner} lies inside {@code outer}. */
    static boolean inside(ScreenRectangle inner, ScreenRectangle outer) {
        return inner.left() >= outer.left()
                && inner.top() >= outer.top()
                && inner.right() <= outer.right()
                && inner.bottom() <= outer.bottom();
    }

    /** Returns the box grown by {@code margin} on each side. */
    static ScreenRectangle grow(ScreenRectangle box, int margin) {
        return new ScreenRectangle(
                box.left() - margin,
                box.top() - margin,
                box.width() + 2 * margin,
                box.height() + 2 * margin);
    }
}
