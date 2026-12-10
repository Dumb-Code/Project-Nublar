package net.dumbcode.projectnublar.client.widget;

import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.CommonClientClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class GeneButton extends AbstractWidget {
    int baseColor;
    public Genes.Gene type;
    boolean selected = false;
    GeneEditHost parent;
    private static final int CHROMOSOME_COLOUR_MIN_R = 0x27;
    private static final int CHROMOSOME_COLOUR_R_RANGE = 0x4D - 0x27;
    private static final int CHROMOSOME_COLOUR_MIN_G = 0x55;
    private static final int CHROMOSOME_COLOUR_G_RANGE = 0x99 - 0x55;
    private static final int CHROMOSOME_COLOUR_MIN_B = 0x7A;
    private static final int CHROMOSOME_COLOUR_B_RANGE = 0xB1 - 0x7A;
    float randomDist = Minecraft.getInstance().level.getRandom().nextFloat();

    public GeneButton(GeneEditHost parent, int pX, int pY, Genes.Gene type) {
        super(pX, pY, 16, 5, Component.empty());
        this.type = type;
        this.parent = parent;
        int colourR = (int) (CHROMOSOME_COLOUR_MIN_R + CHROMOSOME_COLOUR_R_RANGE * randomDist);
        int colourG = (int) (CHROMOSOME_COLOUR_MIN_G + CHROMOSOME_COLOUR_G_RANGE * randomDist);
        int colourB = (int) (CHROMOSOME_COLOUR_MIN_B + CHROMOSOME_COLOUR_B_RANGE * randomDist);
        baseColor = 0xFF000000 | (colourR << 16) | (colourG << 8) | colourB;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    /**
     * Returns whether a click on a gene opens a control on the old Edit page. The old page has no
     * control for the genes added in F1.5, so a click on one of them does nothing until the new
     * Edit page replaces it.
     *
     * @param gene the button's gene, or null for an empty button
     */
    public static boolean opensControl(Genes.@Nullable Gene gene) {
        return gene != null && CommonClientClass.getGeneWidget(gene) != null;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (!opensControl(type)) {
            return;
        }
        selected = !selected;
        parent.geneButtons().stream().filter(button->button!=this).forEach(button-> button.setSelected(false));
        parent.selectGene(selected ? type : null);
        if(selected) {
            parent.dinoData().addGeneValue(type, 0);
            GeneHolder control = CommonClientClass.getGeneWidget(type).apply(parent, parent.dinoData());
            control.setGene(type, parent.dinoData());
            parent.replaceGeneControl(control);
        }
        ((AbstractWidget)parent.geneControl()).active = selected;
        ((AbstractWidget)parent.geneControl()).visible = selected;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        if (active) {
            if(selected) {
                pGuiGraphics.fill(getX(), getY(), getX() + this.width, getY() + this.height, 0xFFFF0000);
            } else {
                pGuiGraphics.fill(getX(), getY(), getX() + this.width, getY() + this.height, 0xFFFF00FF);
            }
        } else {
            pGuiGraphics.fill(getX(), getY(), getX() + this.width, getY() + this.height, baseColor);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput pNarrationElementOutput) {

    }
}
