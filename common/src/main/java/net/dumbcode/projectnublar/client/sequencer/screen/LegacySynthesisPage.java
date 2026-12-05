package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.widget.BorderedButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The Synthesis tab of the screen before the framework: the four ingredient bars, the embryo that
 * fills, the output arrow and the Begin button, cut out of the old screen with no change of look or
 * rule. F1.6 rebuilds it. It ignores the narrow window (decision 15).
 */
final class LegacySynthesisPage implements SequencerPage {
    private static final Identifier SYNTH = Constants.modLoc("textures/gui/synth_page.png");
    private static final Identifier INVENTORY =
            Constants.modLoc("textures/gui/inventory_overlay.png");
    private static final int WIDTH = SequencerFrameLayout.WIDE_WIDTH;
    private static final int HEIGHT = SequencerFrameLayout.HEIGHT;

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private int left;
    private int top;
    private BorderedButton beginButton;

    /**
     * Makes the page of a screen.
     *
     * @param screen the frame that hosts the page
     */
    LegacySynthesisPage(SequencerScreen screen) {
        this.screen = screen;
        this.menu = screen.getMenu();
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        this.left = left;
        this.top = top;
        beginButton =
                screen.addPageWidget(
                        BorderedButton.builder(
                                        Component.literal("Begin"),
                                        Component.literal("Cancel"),
                                        button -> {
                                            Minecraft.getInstance()
                                                    .gameMode
                                                    .handleInventoryButtonClick(
                                                            menu.containerId,
                                                            SequencerMenu.MenuButton.TOGGLE_SYNTH
                                                                    .getId());
                                        })
                                .width(100)
                                .pos(left + (WIDTH / 2) - 50, top + 20)
                                .build());
        beginButton.setMessageConsumer(button -> {
            return ((SequencerBlockEntity) Minecraft.getInstance().level.getBlockEntity(menu.pos()))
                    .isSynthesizing();
        });
    }

    @Override
    public void onShown() {
        menu.boneMatterInputDisplaySlot.setActive(true);
        menu.emptyVialInputDisplaySlot.setActive(true);
        menu.dnaTestTubeOutputDisplaySlot.setActive(true);
        menu.waterInputDisplaySlot.setActive(true);
        menu.sugarInputDisplaySlot.setActive(true);
        menu.plantMatterInputDisplaySlot.setActive(true);
        this.beginButton.active = true;
    }

    @Override
    public void onHidden() {
        menu.boneMatterInputDisplaySlot.setActive(false);
        menu.emptyVialInputDisplaySlot.setActive(false);
        menu.dnaTestTubeOutputDisplaySlot.setActive(false);
        menu.waterInputDisplaySlot.setActive(false);
        menu.sugarInputDisplaySlot.setActive(false);
        menu.plantMatterInputDisplaySlot.setActive(false);
        this.beginButton.active = false;
    }

    @Override
    public void extract(
            GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        int x = left;
        int y = top;
        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SYNTH,
                x,
                y,
                0,
                0,
                WIDTH,
                HEIGHT,
                479,
                199,
                screen.pageArtColour());
        float percent = menu.getDataSlot(6) / (float) menu.getDataSlot(9);
        int yOffset = Mth.floor(128 - (128 * percent));
        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SYNTH,
                x + (WIDTH / 2) - 64,
                y + (HEIGHT / 2) - 63 + yOffset,
                351,
                yOffset,
                128,
                Mth.floor(128 * percent),
                479,
                199);
        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SYNTH,
                x + 159,
                y + 171,
                351,
                136,
                Mth.floor(33 * percent),
                11,
                479,
                199);
        beginButton.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderSynthIngredientBar(
                guiGraphics, left + 9, top + 68, menu.getDataSlot(2) / (float) menu.getDataSlot(8));
        this.renderSynthIngredientBar(
                guiGraphics,
                left + 9,
                top + 68 + 70,
                menu.getDataSlot(4) / (float) menu.getDataSlot(7));
        this.renderSynthIngredientBar(
                guiGraphics,
                left + 9 + 236,
                top + 68,
                menu.getDataSlot(3) / (float) menu.getDataSlot(7));
        this.renderSynthIngredientBar(
                guiGraphics,
                left + 9 + 236,
                top + 68 + 70,
                menu.getDataSlot(5) / (float) menu.getDataSlot(7));
        if (screen.showInventory()) {
            guiGraphics.fillGradient(0, 0, screen.width, screen.height, -1072689136, -804253680);
            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED, INVENTORY, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, 199);
        }
        // The labels come after the inventory dim and overlay: on 1.20.1 depth kept them in front
        // of
        // both (P76). Nothing drawn earlier in this tab overlaps them.
        guiGraphics.centeredText(
                screen.getFont(), Component.literal("Water"), left + 58, top + 58, 0xFFFFFFFF);
        guiGraphics.centeredText(
                screen.getFont(),
                Component.literal("Bone Matter"),
                left + 58 + 236,
                top + 58,
                0xFFFFFFFF);
        guiGraphics.centeredText(
                screen.getFont(),
                Component.literal("Plant Matter"),
                left + 58 + 236,
                top + 58 + 70,
                0xFFFFFFFF);
        guiGraphics.centeredText(
                screen.getFont(), Component.literal("Sugar"), left + 58, top + 58 + 70, 0xFFFFFFFF);
    }

    private void renderSynthIngredientBar(
            GuiGraphicsExtractor guiGraphics, int x, int y, float percent) {
        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SYNTH,
                x,
                y,
                351,
                128,
                Mth.floor(98 * percent),
                8,
                479,
                199);
    }
}
