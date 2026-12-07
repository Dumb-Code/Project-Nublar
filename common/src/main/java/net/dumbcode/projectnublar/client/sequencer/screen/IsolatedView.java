package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The Isolated view of the Sequence tab: the gene list at the left ({@link GeneList}) and the card
 * of the selected gene at the right ({@link GeneCard}), as {@code drawIso} of the approved mock-up
 * {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html} draws them. In the narrow frame ({@code
 * drawIsoN}) one of them shows at a time, and the page says which one. With no drive every gene
 * shows what it needs, at 0.
 *
 * <p>The animals of each gene come from the gene data of the server. {@link #show} reads them when
 * the drive, the sample or the gene data changes. Client thread only.
 */
final class IsolatedView {
    private static final String BASE_COLOURS = "base";

    /**
     * The least brightness of a swatch and a bar, 0 to 1: the one of the darkest animal of the
     * mock-up, the cow (#5E3B24). A darker colour (a bat, a horse) does not show on the dark card.
     */
    private static final float LEAST_BRIGHTNESS = 0x5E / 255F;

    private final GeneList list;
    private final GeneCard card;
    private List<GeneProgress> genes = List.of();
    private GeneProgress.Count count = new GeneProgress.Count(0, 0);
    private boolean cardShows;

    /** The gene data that {@link #show} last read; a data pack reload gives another one. */
    private @Nullable GeneTable shownTable;

    /**
     * Makes the view with no genes.
     *
     * @param openEditTab opens the Edit tab
     * @param openCard opens the card of the selected gene in the narrow frame
     */
    IsolatedView(Runnable openEditTab, Runnable openCard) {
        this.list = new GeneList(openCard);
        this.card = new GeneCard(openEditTab);
    }

    /** Returns the widgets of the view, for the screen. */
    List<AbstractWidget> widgets() {
        return List.of(this.list, this.card.animals(), this.card.editLink());
    }

    /**
     * Places the list. Call it when the screen places its parts, on open and on resize.
     *
     * @param x the left edge of the inside of the list's panel
     * @param y the top edge of the inside of the list's panel
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     * @param font the screen's font
     */
    void placeList(int x, int y, boolean narrow, ContrastLevel contrast, Font font) {
        this.list.place(x, y, narrow, contrast, font::width);
    }

    /**
     * Places the card. Call it when the screen places its parts, on open and on resize.
     *
     * @param x the left edge of the card's panel
     * @param y the top edge of the card's panel
     * @param narrow true for the narrow frame
     * @param contrast the player's contrast level
     * @param font the screen's font
     */
    void placeCard(int x, int y, boolean narrow, ContrastLevel contrast, Font font) {
        this.card.place(x, y, narrow, contrast, font);
    }

    /**
     * Shows or hides the widgets of the list and of the card.
     *
     * @param listShows true while the list is on the screen
     * @param cardShows true while the card is on the screen
     * @param active true while they take input; false under an open slot pop-up
     */
    void setVisible(boolean listShows, boolean cardShows, boolean active) {
        if (cardShows && !this.cardShows) {
            this.card.startAgain();
        }
        this.cardShows = cardShows;
        this.list.visible = listShows;
        this.list.active = active;
        this.card.animals().visible = cardShows;
        this.card.animals().active = active;
        this.card.editLink().active = active;
        this.card.editLink().visible = cardShows && this.card.showsEditLink();
        endDrag();
    }

    /** Returns the gene list. */
    GeneList list() {
        return this.list;
    }

    /** Lets the scroll bars go. */
    void endDrag() {
        this.list.endDrag();
        this.card.animals().endDrag();
    }

    /**
     * Reads the genes of a drive.
     *
     * @param drive the drive's data; {@link DriveData#EMPTY} for no drive
     * @param afterRun the drive's data after the run of the sample in the machine; the same as
     *     {@code drive} for no sample
     * @param font the screen's font
     */
    void show(DriveData drive, DriveData afterRun, Font font) {
        GeneTable table = GeneTable.current();
        this.shownTable = table;
        this.genes = GeneProgress.of(drive, afterRun, donors(table, GeneInit.getList()));
        this.count = GeneProgress.count(this.genes);
        this.list.show(this.genes, font::width);
    }

    /** Returns true when the gene data is another one than {@link #show} last read. */
    boolean hasNewGeneData() {
        return this.shownTable != GeneTable.current();
    }

    /** Returns what the drive has of each gene, as {@link #show} last read it. */
    List<GeneProgress> genes() {
        return this.genes;
    }

    /** Returns the isolated genes for the status chip. */
    GeneProgress.Count count() {
        return this.count;
    }

    /** Returns every gene of {@code genes} with the animals that give it, sorted by name. */
    static Map<Genes.Gene, List<GeneProgress.Donor>> donors(
            GeneTable table, List<Genes.Gene> genes) {
        Map<Genes.Gene, List<GeneProgress.Donor>> donors = new LinkedHashMap<>();
        for (Genes.Gene gene : genes) {
            List<EntityType<?>> sorted = new ArrayList<>(table.donors(gene));
            sorted.sort(
                    Comparator.comparing(
                            type -> type.getDescription().getString(),
                            String.CASE_INSENSITIVE_ORDER));
            donors.put(
                    gene,
                    sorted.stream()
                            .map(type -> new GeneProgress.Donor(type, swatch(table.of(type))))
                            .toList());
        }
        return donors;
    }

    /**
     * Returns the ARGB colour of an animal's swatch and bar: the first base colour of its gene
     * data, lighter when it is too dark to show. An animal with coats and no base colour (a horse)
     * has the first colour of its first coat, and an animal with no colour (a cow) the cyan of
     * progress.
     *
     * @param data the gene data of the animal, or null for none
     */
    static int swatch(@Nullable GeneData data) {
        if (data == null) {
            return SequencerWidgetLooks.HIGHLIGHT;
        }
        List<Integer> base = data.colors().get(BASE_COLOURS);
        if (base != null && !base.isEmpty()) {
            return visible(base.getFirst());
        }
        for (List<Integer> coat : data.colors().values()) {
            if (!coat.isEmpty()) {
                return visible(coat.getFirst());
            }
        }
        return SequencerWidgetLooks.HIGHLIGHT;
    }

    private static int visible(int rgb) {
        int colour = ARGB.opaque(rgb);
        int brightest = Math.max(ARGB.red(colour), Math.max(ARGB.green(colour), ARGB.blue(colour)));
        return brightest / 255F < LEAST_BRIGHTNESS
                ? ARGB.setBrightness(colour, LEAST_BRIGHTNESS)
                : colour;
    }

    /**
     * Sets the run that the bars of the card show.
     *
     * @param sampleRuns true while the sample in the machine makes progress
     * @param runProgress the progress of the run, 0 to 1; 0 for no run
     */
    void setRun(boolean sampleRuns, double runProgress) {
        this.card.animals().setRun(sampleRuns, runProgress);
    }

    /**
     * Moves the view on by one frame. Call it once before {@link #extract}.
     *
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     * @param stepSeconds the time since the last frame in seconds
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param keyboard true after a key press
     * @param artAlpha the alpha of the art, 0 to 1; the text keeps its full alpha
     */
    void prepareFrame(
            Font font,
            double nowSeconds,
            double stepSeconds,
            int mouseX,
            int mouseY,
            boolean keyboard,
            float artAlpha) {
        GeneRow selected = this.list.selected();
        this.card.show(selected == null ? null : selected.progress(), font);
        this.card.editLink().visible = this.cardShows && this.card.showsEditLink();
        this.list.prepareFrame(nowSeconds, stepSeconds, mouseX, mouseY, artAlpha);
        this.card.animals().prepareFrame(nowSeconds, stepSeconds, mouseX, mouseY, artAlpha);
        this.card.editLink().step(stepSeconds, mouseX, mouseY, keyboard);
    }

    /**
     * Draws the rows, the card or both; the page draws the panel of the list.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param stepSeconds the time since the last frame in seconds
     * @param panelAlpha the alpha of the card's panel, 0 to 1
     * @param artAlpha the alpha of the other art, 0 to 1; the text keeps its full alpha
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            int mouseX,
            int mouseY,
            double stepSeconds,
            float panelAlpha,
            float artAlpha) {
        this.list.extractRenderState(graphics, mouseX, mouseY, 0);
        if (this.cardShows) {
            this.card.extract(graphics, font, stepSeconds, panelAlpha, artAlpha);
            this.card.animals().extractRenderState(graphics, mouseX, mouseY, 0);
        }
    }

    /**
     * Returns the whole text of the cut one under the pointer, else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        Component name = this.list.tooltip();
        return name != null || !this.cardShows ? name : this.card.tooltip(mouseX, mouseY);
    }

    /** Returns what the screen reader says about the gene of the card; empty for no card. */
    Component narration() {
        return this.cardShows ? this.card.narration() : Component.empty();
    }
}
