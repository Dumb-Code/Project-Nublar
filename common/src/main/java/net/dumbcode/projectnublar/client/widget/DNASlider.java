package net.dumbcode.projectnublar.client.widget;


import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.gui.widget.EditBox;
import net.dumbcode.projectnublar.gui.widget.NGLSlider;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

/**
 * One DNA source slider of the Sequencer's basic Edit tab: a select box at the left, then a
 * slider for the source's share. Drawn with the Nublar sprites (D289).
 */
public class DNASlider extends NGLSlider {
    /** The width of the handle in GUI pixels. */
    private static final int HANDLE_WIDTH = 10;
    /** The track's top edge below the slider's top edge, in GUI pixels. */
    private static final int TRACK_TOP = 3;
    boolean selected = false;
    int buttonWidth = 16;
    int buttonHeight = 16;
    int barHeight = 10;
    EntityType<?> entityType;
    DNAData dnaData;
    OnClick consumer = (dnaSlider, selected) -> {
    };

    public DNASlider(int x, int y, int width, int height, Component prefix, Component suffix, double minValue, double maxValue, double currentValue, double stepSize, int precision, boolean drawString, OnValueChanged consumer) {
        super(x, y, width, height, prefix, suffix, minValue, maxValue, currentValue, stepSize, precision, drawString, consumer);
    }

    public DNASlider(int x, int y, int width, int height, Component prefix, Component suffix, double minValue, double maxValue, double currentValue, boolean drawString, OnValueChanged consumer) {
        super(x, y, width, height, prefix, suffix, minValue, maxValue, currentValue, drawString, consumer);
    }

    public EntityType<?> getEntityType() {
        return entityType;
    }

    public void setEntityType(EntityType<?> entityType) {
        this.entityType = entityType;
    }

    public DNAData getDnaData() {
        return dnaData;
    }

    public double maxDNA() {
        if(dnaData == null)
            return 0;
        return dnaData.getDnaPercentage();
    }

    public void setDNAData(DNAData dnaData) {
        this.dnaData = dnaData;
    }

    public void setConsumer(OnClick consumer) {
        this.consumer = consumer;
    }
    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (mouseX >= getX() && mouseX <= getX() + buttonWidth && mouseY >= getY() && mouseY <= getY() + buttonHeight) {
        } else
            super.onDrag(event, dragX, dragY);

    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (mouseX >= getX() && mouseX <= getX() + buttonWidth && mouseY >= getY() && mouseY <= getY() + buttonHeight) {
            selected = !selected;
            consumer.onClick(this, selected);
        } else {
            super.onClick(event, doubleClick);
        }
    }



    public void setValueFromMouse(double mouseX) {
        int barStart = this.getX() + buttonWidth;
        int barWidth = this.width - 16;
        this.setSliderValue((mouseX - barStart) / barWidth);
    }


    /**
     * Draws the handle with the Nublar slider handle sprite (D289), 10 px wide and as tall as the
     * slider: highlighted while hovered or changing the value.
     */
    @Override
    public void renderSliderBar(GuiGraphicsExtractor guiGraphics) {
        int posX = (this.getX() + buttonWidth - 1) + (int) (this.value * (double) (this.width - buttonWidth - 9));
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, getHandleSprite(), posX, this.getY(),
                HANDLE_WIDTH, this.height);
    }

    /**
     * The label sits half the select box's width to the right, so it is centred over the bar.
     * Public because NeoForge's own access transformer makes the overridden method public.
     */
    @Override
    public void extractScrollingStringOverContents(ActiveTextCollector output, Component message, int margin) {
        int i = this.getX() + margin + buttonWidth / 2;
        int j = this.getX() + this.getWidth() - margin + buttonWidth / 2;
        output.acceptScrollingWithDefaultCenter(message, i, j, this.getY(), this.getY() + this.getHeight());
    }

    /**
     * Draws the select box and the track. The select box is the Nublar text box frame, and the
     * focused frame while selected: lighter, with a second border line, so a shape marks the
     * choice and not only a colour (D354). The track is the Nublar slider track (D289), highlighted
     * while focused but not changing the value.
     */
    @Override
    public void renderSliderBackground(GuiGraphicsExtractor guiGraphics) {
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                selected ? EditBox.FRAME_FOCUSED_SPRITE : EditBox.FRAME_SPRITE,
                getX(), getY(), buttonWidth, buttonHeight);
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, getSprite(), getX() + buttonWidth,
                getY() + TRACK_TOP, width - buttonWidth, barHeight);
    }

    public interface OnClick {
        void onClick(DNASlider widget, boolean selected);
    }
}
