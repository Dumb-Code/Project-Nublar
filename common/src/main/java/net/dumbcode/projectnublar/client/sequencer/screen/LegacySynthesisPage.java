package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.widget.BorderedButton;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The Synthesis tab of the screen before the framework: the four ingredient bars, the embryo that
 * fills, the output arrow and the Begin button, cut out of the old screen with no change of look or
 * rule. F1.6 rebuilds it. It ignores the narrow window (decision 15). One addition: the Sequence
 * tab's status chip, in the same place, says why the server refuses Begin for Edit data with no
 * dinosaur base ({@link DefaultBase#missing}).
 */
final class LegacySynthesisPage implements SequencerPage {
    private static final Identifier SYNTH = Constants.modLoc("textures/gui/synth_page.png");
    private static final int WIDTH = SequencerFrameLayout.WIDE_WIDTH;
    private static final int HEIGHT = SequencerFrameLayout.HEIGHT;

    /** The chip's top edge from the page's top, as on the Sequence tab. */
    private static final int CHIP_TOP = 21;

    private static final String DRIVE_KEY = "gui." + Constants.MODID + ".sequencer.chip.drive";

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final RiskStrip.SummaryLine riskLine = new RiskStrip.SummaryLine();
    private final StatusChip chip = new StatusChip(SequencerWidgetLooks.CHIP_NEXT);

    /** Why Begin is refused now ({@link #refusal}); null while it is not. */
    private @Nullable Component chipText;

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
        this.chip.place(left + new SequenceLayout(false).chipRight(), top + CHIP_TOP);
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

    /** Shows in the chip why Begin is refused now, when the reason changed. */
    @Override
    public void containerTick() {
        Component text = refusal();
        if (text != null && !text.equals(this.chipText)) {
            this.chip.show(text, SequencerWidgetLooks.CHIP_NEXT);
        }
        this.chipText = text;
    }

    /**
     * Returns why the server refuses Begin now, by its own rule ({@link DefaultBase#missing}): the
     * Edit data has no dinosaur base and the drive gives none at the clone threshold. "Insert a
     * drive", "Sequence a dinosaur" or "Needs 50% DNA"; null while Begin takes the Edit data or
     * synthesis runs.
     */
    private @Nullable Component refusal() {
        if (!(Minecraft.getInstance().level.getBlockEntity(menu.pos())
                        instanceof SequencerBlockEntity sequencer)
                || sequencer.isSynthesizing()
                || DefaultBase.isDinosaur(sequencer.getDinoData().getBaseDino())) {
            return null;
        }
        // The slot takes only a drive, as the Sequence tab reads it.
        ItemStack stack = this.menu.storageSlot.getItem();
        DriveData drive = stack.isEmpty() ? null : DriveData.fromStack(stack);
        EditGates gates = NublarConfig.editing().gates();
        return switch (DefaultBase.missing(drive, DefaultBase::isDinosaur, gates)) {
            case NONE -> null;
            case DRIVE -> Component.translatable(DRIVE_KEY);
            case DINOSAUR -> Component.translatable(DonorRows.NO_DINOSAUR_KEY);
            case DNA -> Component.translatable(AnimalPicker.NEEDS_DNA_KEY, gates.cloneThreshold());
        };
    }

    /** Returns the chip's text while Begin is refused. */
    @Override
    public Component narration() {
        return this.chipText != null ? this.chipText : Component.empty();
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
        if (this.chipText != null) {
            this.chip.extract(guiGraphics, screen.getFont(), screen.frameSeconds(), false);
        }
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
        this.riskLine.extract(guiGraphics, screen.getFont(), menu, left, top);
        // Last, so the dim covers the whole page.
        screen.extractSlotPopup(guiGraphics);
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
