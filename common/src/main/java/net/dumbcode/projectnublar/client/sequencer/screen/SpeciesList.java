package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The species list of the Sequence tab: one {@link SpeciesRow} for each entry of the drive, sorted
 * by name. The choice stays while the drive has the entry. {@link #show} builds the rows when the
 * drive data changes. In the narrow frame the selected row has no fill, as in {@code drawSeqN} of
 * the approved mock-up. Client thread only.
 */
final class SpeciesList extends SelectableRows<SpeciesRow> {
    private static final Component TITLE =
            Component.translatable("gui." + Constants.MODID + ".sequencer.list");

    private static final Comparator<SpeciesRow> BY_NAME =
            Comparator.comparing(
                            (SpeciesRow row) -> row.name().getString(),
                            String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(SpeciesRow::id);

    private @Nullable String runningId;
    private SpeciesRow.Look look = SpeciesRow.Look.of(ContrastLevel.STANDARD);

    /**
     * Makes an empty list at the top left corner.
     *
     * @param openCard opens the card of the selected row in the narrow frame
     */
    SpeciesList(Runnable openCard) {
        super(TITLE, openCard);
    }

    /**
     * Returns the species of the row that the Sequence tab's list selects among a screen's widgets:
     * the row that the player clicked, else the first row, which the list selects by itself; null
     * with no list or no row. The Edit tab takes it as the base of a genome with none ({@code
     * DefaultBase}).
     *
     * @param widgets the screen's widgets
     */
    static @Nullable EntityType<?> selectedIn(List<? extends GuiEventListener> widgets) {
        for (GuiEventListener widget : widgets) {
            SpeciesRow row = widget instanceof SpeciesList list ? list.selected() : null;
            if (row != null) {
                return row.species();
            }
        }
        return null;
    }

    /**
     * Places the list and takes the player's contrast level. Call it when the screen places its
     * parts, on open and on resize; the choice and the scroll place stay.
     *
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     * @param textWidth the width of a text in the screen's font
     */
    void place(
            int x, int y, boolean narrow, ContrastLevel contrast, ToIntFunction<String> textWidth) {
        place(x, y, narrow);
        this.look = SpeciesRow.Look.of(contrast);
        for (SpeciesRow row : rows()) {
            row.setPlaces(places());
        }
        fitRows(textWidth);
    }

    private SpeciesRow.Places places() {
        return isNarrow() ? SpeciesRow.Places.NARROW : SpeciesRow.Places.WIDE;
    }

    /**
     * Builds the rows of a drive. An entry that had a row keeps it, so its bar moves to the new
     * percent.
     *
     * @param drive the drive's data; {@link DriveData#EMPTY} for no drive
     * @param textWidth the width of a text in the screen's font
     */
    void show(DriveData drive, ToIntFunction<String> textWidth) {
        Map<String, SpeciesRow> known = new HashMap<>();
        for (SpeciesRow row : rows()) {
            known.put(row.id(), row);
        }
        List<SpeciesRow> built = new ArrayList<>(drive.ids().size());
        for (String id : drive.ids()) {
            DriveData.Entry entry = Objects.requireNonNull(drive.entry(id), id);
            SpeciesRow row = known.get(id);
            if (row == null) {
                row = new SpeciesRow(id, entry);
                row.setPlaces(places());
                row.fit(textWidth);
            } else {
                row.update(entry);
            }
            built.add(row);
        }
        built.sort(BY_NAME);
        showRows(built);
    }

    /**
     * Returns the row that the info card of the wide frame shows: the one under the pointer, else
     * the selected one.
     */
    @Nullable
    SpeciesRow cardRow() {
        SpeciesRow hovered = hovered();
        return hovered != null ? hovered : selected();
    }

    /** Sets the id of the entry whose sample runs; null for none. Its bar waves. */
    void setRunning(@Nullable String id) {
        this.runningId = id;
    }

    @Override
    protected void extractRow(GuiGraphicsExtractor graphics, Font font, SpeciesRow row) {
        boolean filled = row == selected() && !isNarrow();
        row.step(stepSeconds(), filled, isLit(row), row.id().equals(this.runningId));
        row.extract(graphics, font, this.look, artAlpha(), nowSeconds());
    }

    /** Narrates the row under the pointer, else the selected one, with its percent. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        SpeciesRow row = cardRow();
        if (row != null) {
            output.add(
                    NarratedElementType.HINT,
                    CommonComponents.joinForNarration(row.name(), row.percent()));
        }
    }
}
