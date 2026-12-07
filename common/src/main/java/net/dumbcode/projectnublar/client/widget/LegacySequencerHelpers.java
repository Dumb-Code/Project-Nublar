package net.dumbcode.projectnublar.client.widget;

import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EntityTypes;

/**
 * The helpers that the Sequencer's legacy pages and their widgets share: the thin frame of the old
 * panels and the old sample view of a drive entry. They go with the last legacy page.
 */
public final class LegacySequencerHelpers {
    private LegacySequencerHelpers() {
        throw new AssertionError("no instances");
    }

    /**
     * Draws a frame of {@code thickness} pixels just inside the given rectangle.
     *
     * @param guiGraphics the draw target
     * @param x the left edge
     * @param y the top edge
     * @param width the width
     * @param height the height
     * @param color the colour, ARGB
     * @param thickness the frame thickness in GUI pixels
     */
    public static void drawBorder(
            GuiGraphicsExtractor guiGraphics,
            int x,
            int y,
            int width,
            int height,
            int color,
            int thickness) {
        guiGraphics.fill(x, y, x + width, y + thickness, color);
        guiGraphics.fill(x, y, x + thickness, y + height, color);
        guiGraphics.fill(x + width - thickness, y, x + width, y + height, color);
        guiGraphics.fill(x, y + height - thickness, x + width, y + height, color);
    }

    /**
     * Returns the drive's entry {@code id} as the DNA sample that the old Sequence and Edit widgets
     * read: its species, variant and DNA fraction. A pig sample with no DNA when the drive has no
     * such entry, as the old drive read gave.
     *
     * @param drive the drive's data
     * @param id the entry id
     * @return a new sample
     */
    public static DNAData legacySample(DriveData drive, String id) {
        DNAData sample = new DNAData();
        DriveData.Entry entry = drive.entry(id);
        if (entry == null) {
            sample.setEntityType(EntityTypes.PIG);
            return sample;
        }
        sample.setEntityType(entry.entityType());
        sample.setVariant(entry.variant());
        sample.setDnaPercentage(entry.percentHundredths() / (double) DriveData.FULL_HUNDREDTHS);
        return sample;
    }
}
