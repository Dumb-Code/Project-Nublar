package net.dumbcode.projectnublar.client.sequencer.screen;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.api.util.NublarMath;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.widget.IsolatedDataDisplayWidget;
import net.dumbcode.projectnublar.client.widget.LegacySequencerHelpers;
import net.dumbcode.projectnublar.client.widget.SequenceDataDisplayWidget;
import net.dumbcode.projectnublar.client.widget.TextScrollBox;
import net.dumbcode.projectnublar.gui.widget.ProgressWidget;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The Sequence tab of the screen before the framework: the sample list, the Regular and Isolated
 * views, the details box, the turning animal and the helix bar, cut out of the old screen with no
 * change of look or rule. Task 17 replaces it. It ignores the narrow window (decision 15).
 */
final class LegacySequencePage implements SequencerPage {
    private static final Identifier PAGE = Constants.modLoc("textures/gui/sequencer_page.png");
    private static final Identifier INVENTORY =
            Constants.modLoc("textures/gui/inventory_overlay.png");
    private static final Identifier SPIRAL = Constants.modLoc("textures/gui/dna_spiral.png");
    private static final int WIDTH = SequencerFrameLayout.WIDE_WIDTH;
    private static final int HEIGHT = SequencerFrameLayout.HEIGHT;

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final LegacyEntityPreview previews;
    private int left;
    private int top;
    private boolean shown;
    private ProgressWidget progressWidget;
    private ScrollingButtonListWidget<SequencerScreen> listWidget;
    private ScrollingButtonListWidget<SequencerScreen> isolatedWidget;
    private TextScrollBox textScrollBox;
    private TextScrollBox isolatedTextScrollBox;
    private @Nullable LivingEntity selectedDino;

    /**
     * Makes the page of a screen.
     *
     * @param screen the frame that hosts the page
     * @param previews the turning animals of the screen
     */
    LegacySequencePage(SequencerScreen screen, LegacyEntityPreview previews) {
        this.screen = screen;
        this.menu = screen.getMenu();
        this.previews = previews;
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        this.left = left;
        this.top = top;
        progressWidget =
                new ProgressWidget(
                        left + 56,
                        top + 152,
                        241,
                        19,
                        null,
                        SPIRAL,
                        -1,
                        () -> {
                            if (menu.getDataSlot(1) == 0) {
                                return 0F;
                            }
                            return (menu.getDataSlot(0)) / (float) menu.getDataSlot(1);
                        },
                        true,
                        false) {
                    @Override
                    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                        return false;
                    }

                    /**
                     * Takes the pointer only on the Sequence tab, the one tab that draws the bar,
                     * so a widget under it on another tab gets the click. 26.2 {@code
                     * ContainerEventHandler.mouseClicked} ends a click at the first child under the
                     * pointer, and this bar is the first child: on the Edit tab it would end every
                     * click on the right part of the lowest DNA sliders whenever 6 or more show.
                     * The tooltip does not use this test; it follows {@code isHovered}, which the
                     * Sequence tab's draw sets.
                     */
                    @Override
                    public boolean isMouseOver(double mouseX, double mouseY) {
                        return shown && super.isMouseOver(mouseX, mouseY);
                    }
                };
        screen.addPageWidget(progressWidget);
        listWidget = panelList(left, top);
        isolatedWidget = panelList(left, top);
        screen.addPageWidget(listWidget);
        screen.addPageWidget(isolatedWidget);
        isolatedWidget.visible = false;
        textScrollBox = new TextScrollBox(left + 210, top + 70, 120, 70, List.of());
        textScrollBox.setBordered(true);
        textScrollBox.setBackgroundColor(0xCF193B59);
        isolatedTextScrollBox =
                new TextScrollBox(left + 36 + 150 + 9, top + 42, 150, 98, List.of());
        isolatedTextScrollBox.setBordered(true);
        isolatedTextScrollBox.setBackgroundColor(0xCF193B59);
        isolatedTextScrollBox.visible = false;
        screen.addPageWidget(textScrollBox);
        screen.addPageWidget(isolatedTextScrollBox);
        buildGeneIsolationMap();
    }

    /** Makes one of the two lists of the page, in the old dark panel with its thin frame. */
    private ScrollingButtonListWidget<SequencerScreen> panelList(int left, int top) {
        return new ScrollingButtonListWidget<>(
                screen, left + 36, top + 42, 150, 102, Component.empty()) {
            @Override
            protected void renderBackground(
                    GuiGraphicsExtractor pGuiGraphics,
                    int pMouseX,
                    int pMouseY,
                    float pPartialTick) {
                LegacySequencerHelpers.drawBorder(
                        pGuiGraphics,
                        getX(),
                        getY(),
                        this.width,
                        this.height,
                        Constants.BORDER_COLOR,
                        1);
                pGuiGraphics.fill(
                        getX() + 1,
                        getY() + 1,
                        getX() + this.width - 1,
                        getY() + this.height - 1,
                        0xCF0F2234);
            }
        };
    }

    /** Switches between the Regular and the Isolated view on a click on their labels. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (mouseX > left + 113 && mouseX < left + 176 && mouseY > top + 21 && mouseY < top + 33) {
            isolatedWidget.visible = false;
            listWidget.visible = true;
            textScrollBox.visible = true;
            isolatedTextScrollBox.visible = false;
            selectedDino = null;
            listWidget.getButtons().forEach(b -> ((SequenceDataDisplayWidget) b).selected = false);
            textScrollBox.setText(List.of());
        }
        if (mouseX > left + 177 && mouseX < left + 240 && mouseY > top + 21 && mouseY < top + 33) {
            isolatedWidget.visible = true;
            listWidget.visible = false;
            textScrollBox.visible = false;
            isolatedTextScrollBox.visible = true;
            selectedDino = null;
            isolatedWidget
                    .getButtons()
                    .forEach(b -> ((IsolatedDataDisplayWidget) b).selected = false);
            isolatedTextScrollBox.setText(List.of());
            buildGeneIsolationMap();
        }
        return false;
    }

    @Override
    public void onShown() {
        shown = true;
        isolatedWidget.visible = false;
        listWidget.visible = true;
        listWidget.active = true;
        textScrollBox.visible = true;
        textScrollBox.active = true;
        isolatedTextScrollBox.visible = false;
        isolatedWidget
                .getButtons()
                .forEach(b -> {
                    ((IsolatedDataDisplayWidget) b).selected = false;
                    b.active = true;
                });
        isolatedTextScrollBox.setText(List.of());
        listWidget
                .getButtons()
                .forEach(b -> {
                    ((SequenceDataDisplayWidget) b).selected = false;
                    b.active = true;
                });

        textScrollBox.setText(List.of());
        menu.dnaInputDisplaySlot.setActive(true);
        menu.emptyVialOutputDisplaySlot.setActive(true);
        menu.storageDisplaySlot.setActive(true);
    }

    @Override
    public void onHidden() {
        shown = false;
        isolatedWidget.visible = false;
        listWidget.visible = false;
        textScrollBox.visible = false;
        isolatedTextScrollBox.visible = false;
        menu.dnaInputDisplaySlot.setActive(false);
        isolatedWidget.getButtons().forEach(b -> ((IsolatedDataDisplayWidget) b).selected = false);
        isolatedTextScrollBox.setText(List.of());
        listWidget.getButtons().forEach(b -> ((SequenceDataDisplayWidget) b).selected = false);
        textScrollBox.setText(List.of());
        menu.slots.forEach(slot -> menu.setActive(slot, false));
        selectedDino = null;
    }

    @Override
    public void extract(
            GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        int x = left;
        int y = top;
        Font font = screen.getFont();
        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                PAGE,
                x,
                y,
                0,
                0,
                WIDTH,
                HEIGHT,
                472,
                199,
                screen.pageArtColour());
        progressWidget.setTooltip(
                Tooltip.create(
                        (Component.literal(
                                StringUtil.formatTickDuration(
                                        Mth.floor(
                                                menu.getDataSlot(1)
                                                        - (progressWidget.progress.get()
                                                                * menu.getDataSlot(1))),
                                        SharedConstants.TICKS_PER_SECOND)))));
        progressWidget.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        boolean inventory = screen.showInventory();
        if (inventory) {
            guiGraphics.enableScissor(left, top, left + 87, top + screen.height);
        }
        listWidget.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        isolatedWidget.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        if (inventory) {
            guiGraphics.disableScissor();
            guiGraphics.enableScissor(left + 261, top, left + screen.width, top + screen.height);
        }
        textScrollBox.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        isolatedTextScrollBox.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        if (inventory) {
            guiGraphics.disableScissor();
            guiGraphics.fillGradient(0, 0, screen.width, screen.height, -1072689136, -804253680);
            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED, INVENTORY, x, y, 0, 0, WIDTH, HEIGHT, 351, 199);
        }
        // The labels and the turning dinosaur come after the inventory dim and overlay: on 1.20.1
        // depth kept them in front of both (P76). Nothing above overlaps the labels, and the
        // dinosaur
        // still comes after the text boxes it overlaps.
        Component text = Component.translatable("button." + Constants.MODID + ".regular");
        int textWidth = font.width(text);
        guiGraphics.text(
                font,
                Component.translatable("button." + Constants.MODID + ".regular"),
                left + 174 - textWidth,
                top + 22,
                0xFFFFFFFF);
        guiGraphics.text(
                font,
                Component.translatable("button." + Constants.MODID + ".isolated"),
                left + 180,
                top + 22,
                0xFFFFFFFF);
        if (selectedDino != null) {
            if (inventory) {
                guiGraphics.enableScissor(
                        left + 261, top, left + screen.width, top + screen.height);
            }
            previews.extractEntity(
                    guiGraphics,
                    left + 270,
                    top + 68,
                    10,
                    new Quaternionf()
                            .rotateZ((float) Math.PI)
                            .rotateY(
                                    Minecraft.getInstance().level.getGameTime()
                                            * 5f
                                            * (float) (Math.PI / 180f)),
                    selectedDino);
            if (inventory) {
                guiGraphics.disableScissor();
            }
        }
    }

    /** Fills the sample list again when the drive's entry count changes. */
    @Override
    public void containerTick() {
        if (menu.storageSlot.getItem().has(DataComponentInit.DISK_STORAGE.get())) {
            // read only: component values are shared between stack copies
            DriveData storage = DriveData.fromStack(menu.storageSlot.getItem());
            if (storage.ids().size() != listWidget.size()) {
                listWidget.clearButtons();
                storage.ids()
                        .forEach(key -> {
                            listWidget.addButton(
                                    new SequenceDataDisplayWidget(
                                            0,
                                            0,
                                            120,
                                            14,
                                            () -> menu.storageSlot.getItem(),
                                            key,
                                            (button, selected) -> {
                                                if (selected) {
                                                    // read only: component values are shared
                                                    // between stack copies
                                                    DriveData drive =
                                                            DriveData.fromStack(
                                                                    menu.storageSlot.getItem());
                                                    DNAData data =
                                                            LegacySequencerHelpers.legacySample(
                                                                    drive, button.getValue());
                                                    textScrollBox.setText(
                                                            List.of(
                                                                    data.getFormattedType()
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .GOLD),
                                                                    Component.literal("Time Period")
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .UNDERLINE),
                                                                    Component.literal("Cretaceous")
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .AQUA),
                                                                    Component.literal("Diet")
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .UNDERLINE),
                                                                    Component.literal("Apple")));
                                                    selectedDino =
                                                            (LivingEntity)
                                                                    previews.createPreview(
                                                                            data.getEntityType());
                                                    listWidget
                                                            .getButtons()
                                                            .forEach(b -> {
                                                                if (b != button) {
                                                                    ((SequenceDataDisplayWidget) b)
                                                                                    .selected =
                                                                            false;
                                                                }
                                                            });
                                                } else {
                                                    textScrollBox.setText(List.of());
                                                    selectedDino = null;
                                                }
                                            }),
                                    true,
                                    0);
                        });
            }
        } else if (listWidget.size() > 0) {
            listWidget.clearButtons();
        }
    }

    /** Fills the Isolated list: each gene that a sample on the drive gives, with its share. */
    private void buildGeneIsolationMap() {
        isolatedWidget.clearButtons();
        if (!menu.storageSlot.getItem().has(DataComponentInit.DISK_STORAGE.get())) {
            return;
        }
        // read only: component values are shared between stack copies
        DriveData storage = DriveData.fromStack(menu.storageSlot.getItem());
        GeneInit.GENES
                .getRegistrar()
                .forEach(gene -> {
                    double totalPercent = 0;
                    String geneInfo = ProjectNublar.checkReplace(gene.name()) + " ";
                    for (String key : storage.ids()) {
                        DNAData data = LegacySequencerHelpers.legacySample(storage, key);
                        if (Genes.GENE_STORAGE.get(gene).stream()
                                .map(Pair::getFirst)
                                .toList()
                                .contains(data.getEntityType())) {
                            totalPercent += data.getDnaPercentage();
                        }
                    }
                    double genePercent = totalPercent / Genes.GENE_STORAGE.get(gene).size();
                    if (totalPercent > 0) {
                        isolatedWidget.addButton(
                                new IsolatedDataDisplayWidget(
                                        0,
                                        0,
                                        120,
                                        14,
                                        geneInfo + NublarMath.round(genePercent * 100, 2) + "%",
                                        (button, selected) -> {
                                            if (selected) {
                                                List<Component> dinoDnas = new ArrayList<>();
                                                List<EntityType<?>> entities =
                                                        new ArrayList<>(
                                                                Genes.GENE_STORAGE
                                                                        .get(gene)
                                                                        .stream()
                                                                        .map(Pair::getFirst)
                                                                        .toList());
                                                // read only: component values are shared between
                                                // stack copies
                                                DriveData current =
                                                        DriveData.fromStack(
                                                                menu.storageSlot.getItem());
                                                for (String key : current.ids()) {
                                                    DNAData data =
                                                            LegacySequencerHelpers.legacySample(
                                                                    current, key);
                                                    if (Genes.GENE_STORAGE.get(gene).stream()
                                                            .map(Pair::getFirst)
                                                            .toList()
                                                            .contains(data.getEntityType())) {
                                                        entities.remove(data.getEntityType());
                                                        dinoDnas.add(
                                                                data.getFormattedType()
                                                                        .append(" ")
                                                                        .append(
                                                                                data
                                                                                        .getFormattedDNANoDescriptor()));
                                                    }
                                                }
                                                for (EntityType<?> entity : entities) {
                                                    dinoDnas.add(
                                                            entity.getDescription()
                                                                    .copy()
                                                                    .append(" ")
                                                                    .append("0%"));
                                                }
                                                isolatedTextScrollBox.setText(dinoDnas);
                                                isolatedWidget
                                                        .getButtons()
                                                        .forEach(b -> {
                                                            if (b != button) {
                                                                ((IsolatedDataDisplayWidget) b)
                                                                                .selected =
                                                                        false;
                                                            }
                                                        });
                                            } else {
                                                isolatedTextScrollBox.setText(List.of());
                                            }
                                        }),
                                true,
                                0);
                    }
                });
    }
}
