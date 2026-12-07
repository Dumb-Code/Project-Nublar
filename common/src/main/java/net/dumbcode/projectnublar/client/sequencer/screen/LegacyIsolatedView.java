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
import net.dumbcode.projectnublar.client.widget.TextScrollBox;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

/**
 * The Isolated view of the screen before the framework: the gene list and the details box, cut out
 * of the old Sequence page with no change of look or rule. Task 18 replaces it. Client thread only.
 */
final class LegacyIsolatedView {
    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private ScrollingButtonListWidget<SequencerScreen> list;
    private TextScrollBox details;

    /**
     * Makes the view of a screen.
     *
     * @param screen the frame that hosts the page
     */
    LegacyIsolatedView(SequencerScreen screen) {
        this.screen = screen;
        this.menu = screen.getMenu();
    }

    /**
     * Adds the view's widgets to the screen, hidden. The page calls it on open and on resize.
     *
     * @param left the left edge of the page
     * @param top the top edge of the page
     */
    void init(int left, int top) {
        list = panelList(left, top);
        details = new TextScrollBox(left + 36 + 150 + 9, top + 42, 150, 98, List.of());
        details.setBordered(true);
        details.setBackgroundColor(0xCF193B59);
        screen.addPageWidget(list);
        screen.addPageWidget(details);
        setVisible(false);
    }

    /**
     * Shows the view with the genes of the drive in the slot and no gene chosen, or hides it.
     *
     * @param visible true to show it
     */
    void setVisible(boolean visible) {
        list.visible = visible;
        list.active = visible;
        details.visible = visible;
        details.active = visible;
        details.setText(List.of());
        if (visible) {
            fillList();
        }
    }

    /**
     * Draws the view while it shows.
     *
     * @param graphics the draw target
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param partialTick the part of the tick since the last game tick
     */
    void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        list.extractRenderState(graphics, mouseX, mouseY, partialTick);
        details.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    /** Makes the gene list in the old dark panel with its thin frame. */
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

    /** Fills the Isolated list: each gene that a sample on the drive gives, with its share. */
    private void fillList() {
        list.clearButtons();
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
                        list.addButton(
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
                                                details.setText(dinoDnas);
                                                list.getButtons()
                                                        .forEach(b -> {
                                                            if (b != button) {
                                                                ((IsolatedDataDisplayWidget) b)
                                                                                .selected =
                                                                        false;
                                                            }
                                                        });
                                            } else {
                                                details.setText(List.of());
                                            }
                                        }),
                                true,
                                0);
                    }
                });
    }
}
