package net.dumbcode.projectnublar.client.widget;


import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.gui.widget.NGLSlider;
import net.minecraft.network.chat.Component;

public class GeneSlider extends NGLSlider implements GeneHolder {
    public GeneSlider(int x, int y, int width, int height, Component prefix, Component suffix, double minValue, double maxValue, double currentValue, double stepSize, int precision, boolean drawString, OnValueChanged consumer) {
        super(x, y, width, height, prefix, suffix, minValue, maxValue, currentValue, stepSize, precision, drawString, consumer);
    }

    public GeneSlider(int x, int y, int width, int height, Component prefix, Component suffix, double minValue, double maxValue, double currentValue, boolean drawString, OnValueChanged consumer) {
        super(x, y, width, height, prefix, suffix, minValue, maxValue, currentValue, drawString, consumer);
    }

    /**
     * Shows the gene's edit alone, not the donor value plus the edit: the slider writes its value
     * back as the edit, so a slider that showed the sum would count the donor value twice.
     */
    @Override
    public void setGene(Genes.Gene gene, DinoData data) {
        Double edit = data.getAdvancedGenes().get(gene);
        this.setValue(edit == null ? 0 : edit);
    }

}
