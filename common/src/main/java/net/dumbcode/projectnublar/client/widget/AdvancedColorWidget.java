package net.dumbcode.projectnublar.client.widget;





import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.CommonClientClass;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.gui.widget.DinoColorPickerWidget;
import net.dumbcode.projectnublar.gui.widget.FilteredSelectionWidget;
import net.dumbcode.projectnublar.gui.widget.ParentWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdvancedColorWidget extends ParentWidget<GuiEventListener> implements GeneHolder{

    /** The Edit page that this editor changes. */
    private final GeneEditHost host;

    FilteredSelectionWidget<String, FilteredSelectionWidget.SelectionEntry<String>> colorWidget;
    private int currentLayer = 0;
    private List<String> entries;
    private DinoColorPickerWidget<AdvancedColorWidget> colorWheelWidget;


    /**
     * Makes the colour editor of the Advanced view.
     *
     * @param host the Edit page whose data the editor changes
     * @param pX the left edge
     * @param pY the top edge
     * @param pWidth the width
     * @param pHeight the height
     * @param pMessage the narration message
     * @param entries the colour layers after "base"
     */
    public AdvancedColorWidget(GeneEditHost host,int pX, int pY, int pWidth, int pHeight, Component pMessage, List<String> entries) {
        super(null, pX, pY, pWidth, pHeight, pMessage);
        this.host = host;
        List<String> blah = new ArrayList<>(List.of("base"));
        blah.addAll(entries);
        this.entries = blah;
    }

    public void setEntries(List<String> entries) {
        this.entries = entries;
    }

    @Override
    public void init(boolean rebuild) {
        this.colorWidget = new FilteredSelectionWidget<>(this.getX(), this.getY(), this.getWidth(), Component.empty(), (selection) -> {
            currentLayer = entries.indexOf(selection);
            colorWheelWidget.setFromRBG(host.dinoData().colourOf(selection).argb());
            this.host.sendUpdate(host.dinoData());
        });
        colorWheelWidget = new DinoColorPickerWidget<>(this,this.getX(), this.getY() + 20, 80, 80, Component.empty(), (color) -> {
            setLayerColour(host.dinoData(), entries.get(currentLayer), color);
            this.host.sendUpdate(host.dinoData());

        });
        this.addRenderableWidget(colorWidget);
        this.addRenderableWidget(colorWheelWidget);
        // The dropdown draws last, so its open list lies over the colour wheel (P36).
        Collections.reverse(this.renderables);

    }


    /**
     * Puts the picked colour on the named layer of {@code data}, in place, under the variant that
     * the animal draws (the key that {@link DinoData#colourOf} reads).
     */
    private static void setLayerColour(DinoData data, String layer, int argb) {
        Map<VariantLayer, LayerColour> colours = new HashMap<>(data.layerColours());
        String variant = data.lookChoices().phenotype().modelVariant();
        colours.put(new VariantLayer(variant, layer), LayerColour.of(argb));
        data.setLayerColours(colours);
    }

    @Override
    protected void renderBackground(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {

    }

    @Override
    protected void renderForeground(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {

    }

    @Override
    public void setGene(Genes.Gene gene, DinoData data) {
        List<String> blah = new ArrayList<>(List.of("base"));
        blah.addAll(CommonClientClass.getDinoLayers(data.getBaseDino()).stream().filter(l->l.getBasicLayer()!=-1).map(DinoLayer::getLayerName).toList());
        setEntries(blah);
        colorWheelWidget.setFromRBG(data.colourOf(entries.get(0)).argb());
        entries.stream().map((s) -> new FilteredSelectionWidget.SelectionEntry<>(s, Component.literal(s))).forEach(colorWidget::addEntry);

    }
}
