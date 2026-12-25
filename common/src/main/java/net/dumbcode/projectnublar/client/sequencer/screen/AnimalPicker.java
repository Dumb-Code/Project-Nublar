package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The animal picker of the Edit tab: a {@link RaisedPanel} right of the preview with a list of
 * animals ({@code drawEB} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). It opens only after a click on a row (D314).
 * Its title is "Pick a donor", or "Swap Turtle" for a filled row. Each row shows the animal's
 * swatch, its name and its DNA on the drive; an animal in the mix is dim and reads "In mix", and
 * the row's own animal is the solid blue chosen row.
 *
 * <p>For a donor row it lists the sequenced animals that have gene data; for the base row the
 * sequenced dinosaurs (decision 23), where one below the clone threshold reads "Needs 50% DNA". A
 * click on an animal gives the page the pick ({@link #pick}); the page fills the row and closes the
 * picker in the same frame.
 *
 * <p>An animal with two or more sampled coats reads {@code "5 coats >"}, and a click on it lists
 * its coats in the same panel ({@code docs/mockups/2026-12-17-donor-coat-picker-approved.png},
 * D904). A click on a coat puts it in the mix and the coats stay, so the next click swaps it;
 * {@code "<"} or the left key brings the animals back. The picker of a filled row opens on the
 * coats of its donor.
 *
 * <p>The list scrolls by the wheel, a drag of its bar and the up and down keys; Enter picks the row
 * of the keys. The page closes the picker on a click outside it, on the close mark and on Esc.
 * Client thread only.
 */
final class AnimalPicker extends ScrollingRows<AnimalPicker.Row> {
    /** The key of the title for a new donor: "Pick a donor". */
    static final String PICK_DONOR_KEY = key("picker.donor");

    /** The key of the title for a filled row: "Swap Turtle". */
    static final String SWAP_KEY = key("picker.swap");

    /** The key of an animal that is in the mix already: "In mix". */
    static final String IN_MIX_KEY = key("picker.in_mix");

    /** The key of a dinosaur below the clone threshold: "Needs 50% DNA". */
    static final String NEEDS_DNA_KEY = key("picker.needs_dna");

    /** The key of an animal whose coats a click lists: "5 coats". */
    static final String COATS_KEY = key("picker.coats");

    /** The key of the screen reader's name of the list. */
    static final String LIST_KEY = key("picker.list");

    /** The key of the event message of a new donor: "Wolf added as a donor". */
    static final String ADDED_KEY = key("event.added");

    /** The distance from one row of the list to the next. */
    static final int PITCH = 13;

    /** The room above the first row and below the last one. */
    static final int ROOM = 1;

    /**
     * The height of the wide list, six whole rows and their room. The narrow list leaves 2 px below
     * its scrolling area (drawEBN).
     */
    static final int LIST_HEIGHT = 79;

    private static final int LIST_BOTTOM = 2;

    /** The height of a row's fill. */
    static final int ROW_HEIGHT = 12;

    /** The room of the bold title, from its left edge to the close mark. */
    static final int TITLE_ROOM = 90;

    private static final int LIST_X = 1;
    private static final int LIST_Y = 17;
    private static final int LIST_WIDTH = 107;
    private static final int ROW_X = 1;
    private static final int ROW_WIDTH = 100;
    private static final int LINE_X = 4;
    private static final int LINE_Y = 15;
    private static final int LINE_WIDTH = 101;
    private static final int SWATCH_X = 3;
    private static final int NAME_X = 12;
    private static final int TEXT_Y = 2;
    private static final int DETAIL_RIGHT = 97;
    private static final int TEXT_GAP = 3;
    private static final int DETAIL_ROOM = 60;
    private static final int TITLE_LEFT = 5;
    private static final int TITLE_TOP = 4;
    private static final int TEXT_HEIGHT = 9;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;
    private static final float IN_MIX_ALPHA = 0.55F;
    private static final int HUNDREDTHS_PER_PERCENT = 100;

    /** The mark before the title of a coat list, which brings the animals back. */
    private static final Component BACK_MARK = Component.literal("<");

    /** The mark at the right end of an animal whose coats a click lists. */
    private static final String OPENS_MARK = " >";

    /** The left edge of the animal's name in the title of a coat list, right of {@code "<"}. */
    private static final int COATS_TITLE_LEFT = 13;

    /** The click box of {@code "<"} and the name after it: 11 px high, 3 px round the text. */
    private static final int BACK_X = 2;

    private static final int BACK_Y = 2;
    private static final int BACK_HEIGHT = 11;
    private static final int BACK_ROOM = 3;

    private final RaisedPanel panel =
            new RaisedPanel(SequencerWidgetLooks.raisedPanel(MotionSettings.contrast()));
    private final Consumer<Choice> onPick;
    private final Runnable onLetGo;
    private final Runnable clickSound;
    private Component fullTitle = Component.empty();
    private boolean titleCut;

    /** The bold name after {@code "<"} while the coats show, and its width. */
    private Component coatsTitle = Component.empty();

    private int coatsTitleWidth;

    /** What the player opened the picker for; null while it is closed. */
    private @Nullable Target opened;

    /** The animals that the filled row had since the picker opened, the oldest first. */
    private final List<EntityType<?>> rowDonors = new ArrayList<>();

    /** What a pick fills now: {@link #opened}, or the donor that a coat pick put in the mix. */
    private @Nullable Target target;

    /** What the open list was built from; null while the picker is closed. */
    private @Nullable Source source;

    /** The animal whose coats the list shows; null while it shows the animals. */
    private @Nullable EntityType<?> coatsOf;

    private int keyRow = -1;
    private int lineColour = ContrastLevel.STANDARD.line();
    private int dimText = ContrastLevel.STANDARD.dimText();

    /**
     * Makes a closed picker.
     *
     * @param onPick takes the animal that the player picked, on the press of the mouse or the key
     * @param onLetGo ends a pick by a key at once; the page ends a pick by the mouse on its release
     * @param clickSound plays the click of a row that picks an animal or lists its coats
     * @throws NullPointerException if an argument is null
     */
    AnimalPicker(Consumer<Choice> onPick, Runnable onLetGo, Runnable clickSound) {
        super(
                new Layout(LIST_WIDTH, LIST_HEIGHT, ROW_X, ROW_WIDTH),
                new ListScroll(LIST_HEIGHT, PITCH, ROOM),
                Component.translatable(LIST_KEY));
        this.onPick = Objects.requireNonNull(onPick, "onPick");
        this.onLetGo = Objects.requireNonNull(onLetGo, "onLetGo");
        this.clickSound = Objects.requireNonNull(clickSound, "clickSound");
        this.visible = false;
    }

    private static String key(String name) {
        return "gui." + Constants.MODID + ".sequencer.edit." + name;
    }

    /**
     * Returns the animals that the picker lists for a target, sorted by name.
     *
     * @param target what a pick fills
     * @param candidate the page's candidate genome
     * @param pool the drive and the rules that pick the animals
     */
    static List<Choice> choices(Target target, DinoData candidate, Pool pool) {
        return sorted(
                target instanceof ForBase
                        ? dinosaurs(candidate, pool)
                        : new DonorChoices(pool).animals(target, candidate));
    }

    /** Sorts the rows of a list by name, then by the id of the animal. */
    static List<Choice> sorted(List<Choice> choices) {
        choices.sort(
                Comparator.comparing(
                                (Choice choice) -> choice.name().getString(),
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(
                                choice -> EntityType.getKey(choice.animal().type()).toString()));
        return List.copyOf(choices);
    }

    /**
     * Returns the dinosaur that the Edit tab starts from ({@link DefaultBase#forEdits}, the
     * server's rule): the base of the Sequencer's genome. A genome with no dinosaur base, and one
     * of another drive whose base this drive cannot make, take the drive's own dinosaur: the one
     * that the Sequence tab selects when it has DNA at the clone threshold, else the drive's first
     * dinosaur by id that has.
     *
     * @param pool the drive and the rules that pick the animals
     * @param stored the Sequencer's genome as the client has it
     * @param selected the species that the Sequence tab selects, or null
     * @return the base, or null when the genome has none and the drive has no dinosaur DNA
     */
    static @Nullable EntityType<?> baseOf(
            Pool pool, DinoData stored, @Nullable EntityType<?> selected) {
        return DefaultBase.forEdits(
                stored, pool.drive(), pool.isDinosaur(), pool.gates(), selected);
    }

    /** The sequenced dinosaurs, one row per species with the DNA of all its variants. */
    private static List<Choice> dinosaurs(DinoData candidate, Pool pool) {
        Set<EntityType<?>> species = new LinkedHashSet<>();
        for (String id : pool.drive().ids()) {
            DriveData.Entry entry = pool.drive().entry(id);
            if (entry != null && pool.isDinosaur().test(entry.entityType())) {
                species.add(entry.entityType());
            }
        }
        List<Choice> choices = new ArrayList<>(species.size());
        for (EntityType<?> type : species) {
            int hundredths = pool.drive().speciesHundredths(type);
            boolean clonable =
                    EditRules.canClone(hundredths / (double) HUNDREDTHS_PER_PERCENT, pool.gates());
            State state = type == candidate.getBaseDino() ? State.CHOSEN : State.PICKABLE;
            Component detail =
                    clonable
                            ? percentText(hundredths)
                            : Component.translatable(NEEDS_DNA_KEY, pool.gates().cloneThreshold());
            choices.add(
                    new Choice(
                            new DinoData.EntityInfo(type, null),
                            type.getDescription(),
                            detail,
                            EditModel.BASE_COLOURS,
                            state,
                            !clonable,
                            0));
        }
        return choices;
    }

    /** The whole percent of a DNA share, rounded down as the Sequence tab shows it. */
    static Component percentText(int hundredths) {
        return Component.literal(hundredths / HUNDREDTHS_PER_PERCENT + "%");
    }

    /**
     * Returns the candidate that a pick gives: a clean genome of another base dinosaur for the base
     * row ({@link EditModel#withBase}, D840), the animal in the place of the row's donor with its
     * share, or a new donor at its first share from the base ({@link EditModel#withDonor}), which
     * the candidate of the moment must still have room for.
     *
     * @param target what the pick fills
     * @param candidate the page's candidate genome; not changed
     * @param choice the picked animal
     * @param gates the editing values
     * @return a new candidate, or {@code candidate} itself when the pick changes nothing
     */
    static DinoData pick(Target target, DinoData candidate, Choice choice, EditGates gates) {
        return switch (target) {
            case ForBase _ -> EditModel.withBase(candidate, choice.animal().type());
            case ForNewDonor _ -> EditModel.withDonor(candidate, null, choice.animal(), gates);
            case ForSwap swap ->
                    EditModel.withDonor(candidate, swap.replaced(), choice.animal(), gates);
        };
    }

    /**
     * Returns true when a pick changes the base: a pick of the base row with DNA at or above the
     * clone threshold, which the page sends at the let-go. A dinosaur below it is only looked at
     * (decision 23) and changes nothing yet, so the page keeps its colour try for it.
     *
     * @param target what the pick fills
     * @param choice the picked animal
     */
    static boolean switchesBase(Target target, Choice choice) {
        return target instanceof ForBase && !choice.needsDna();
    }

    /**
     * Returns the event message of a donor pick that the page sends, "Wolf added as a donor", or
     * null for a base pick or a pick that the server's check refuses.
     *
     * @param model the model of the picked candidate
     * @param server the Sequencer's genome as the client has it, or null when the block is gone
     * @param donor the picked donor's name, or null for a base pick
     */
    static @Nullable Component donorAddedMessage(
            EditModel model, @Nullable DinoData server, @Nullable Component donor) {
        if (donor == null || server == null || !model.isSendable(server)) {
            return null;
        }
        return Component.translatable(ADDED_KEY, donor);
    }

    /**
     * Places the panel where it rests and takes the player's contrast level. Call it when the page
     * places its parts, on open and on resize.
     *
     * @param box the panel's box in GUI pixels
     * @param contrast the player's contrast level
     */
    void place(ScreenRectangle box, ContrastLevel contrast) {
        this.panel.place(box);
        int height = Math.min(LIST_HEIGHT, box.height() - LIST_Y - LIST_BOTTOM);
        setLayout(new Layout(LIST_WIDTH, height, ROW_X, ROW_WIDTH));
        this.lineColour = contrast.line();
        this.dimText = contrast.dimText();
        setPosition(box.left() + LIST_X, box.top() + LIST_Y);
    }

    /**
     * Opens the picker for a target, from this frame on: on the coats of the target's donor when
     * the drive has more than one, else on the animals.
     *
     * @param opened what a pick fills
     * @param candidate the page's candidate genome
     * @param donors the donors that the drive gives
     * @param nowSeconds the frame time in seconds
     * @param font the screen's font
     */
    void open(
            Target opened, DinoData candidate, DonorChoices donors, double nowSeconds, Font font) {
        this.opened = opened;
        this.target = opened;
        this.source = new Source(candidate, donors, font);
        this.coatsOf = null;
        this.rowDonors.clear();
        if (opened instanceof ForSwap swap) {
            this.coatsOf = swap.replaced().type();
            this.rowDonors.add(this.coatsOf);
        }
        this.visible = true;
        showList(nowSeconds);
        startAt(chosenRow());
    }

    /**
     * Shows the rows of a new candidate or drive in the open picker, for example after a pick or
     * after the server synced the genome. The list stays where it is; the coats give way to the
     * animals when the drive no longer has two coats of the animal, or when the animal joined the
     * mix in another row. The picker of a filled row closes when its donor is gone. Does nothing
     * while the picker is closed.
     *
     * @param candidate the page's candidate genome
     * @param donors the donors that the drive gives
     * @param font the screen's font
     */
    void follow(DinoData candidate, DonorChoices donors, Font font) {
        Target first = this.opened;
        if (first == null) {
            return;
        }
        Target settled = DonorChoices.settled(first, this.target, this.rowDonors, candidate);
        if (settled == null) {
            close();
            return;
        }
        this.target = settled;
        this.source = new Source(candidate, donors, font);
        boolean hadCoats = showsCoats();
        showList(nowSeconds());
        if (hadCoats && !showsCoats()) {
            startAt(-1);
        } else if (this.keyRow >= rows().size()) {
            this.keyRow = -1;
        }
    }

    /**
     * Takes a picked row: the picker closes after an animal and stays open after a coat, whose
     * donor the next pick replaces.
     *
     * @param choice the picked row
     * @param model the page's model
     * @param modelOf builds the model of a candidate
     * @return the new candidate, or null when the pick changes nothing
     */
    @Nullable
    DinoData take(Choice choice, EditModel model, Function<DinoData, EditModel> modelOf) {
        Target filled = this.target;
        boolean coat = showsCoats();
        if (!coat) {
            close();
        }
        if (filled == null) {
            return null;
        }
        DinoData next = DonorChoices.pickWithItsColours(filled, model, choice, modelOf);
        if (next.equals(model.candidate())) {
            return null;
        }
        if (coat) {
            this.target = new ForSwap(choice.animal());
            this.rowDonors.add(choice.animal().type());
        }
        return next;
    }

    /** Returns true while the list shows the coats of an animal. */
    boolean showsCoats() {
        return this.coatsOf != null;
    }

    /**
     * Lists the coats of an animal of the open list. An animal with fewer than two coats or in
     * another row of the mix does not open.
     *
     * @param type the animal
     */
    void openCoats(EntityType<?> type) {
        this.coatsOf = type;
        showList(nowSeconds());
        if (showsCoats()) {
            startAt(chosenRow());
        }
    }

    /** Lists the animals again, with the keys on the animal whose coats showed. */
    void backToAnimals() {
        EntityType<?> left = this.coatsOf;
        this.coatsOf = null;
        showList(nowSeconds());
        int row = -1;
        for (int i = 0; i < rows().size(); i++) {
            if (rows().get(i).choice().animal().type() == left) {
                row = i;
            }
        }
        startAt(row);
    }

    /** Returns the chosen row of the list, or -1 for none. */
    private int chosenRow() {
        for (int i = 0; i < rows().size(); i++) {
            if (rows().get(i).choice().state() == State.CHOSEN) {
                return i;
            }
        }
        return -1;
    }

    /** Starts a new list at the top, or where the row of the keys shows; -1 for no such row. */
    private void startAt(int row) {
        endDrag();
        scroll().reset();
        this.keyRow = row;
        if (row >= 0) {
            scroll().reveal(row);
        }
    }

    /** Builds the rows and the title of the open picker. */
    private void showList(double nowSeconds) {
        Target filled = this.target;
        Source from = this.source;
        if (filled == null || from == null) {
            return;
        }
        List<Choice> choices =
                filled instanceof ForBase
                        ? choices(filled, from.candidate(), from.donors().pool())
                        : sorted(from.donors().animals(filled, from.candidate()));
        EntityType<?> animal = this.coatsOf;
        if (animal != null && opensCoatsOf(choices, animal)) {
            choices = from.donors().coats(filled, animal);
            this.fullTitle = animal.getDescription();
        } else {
            this.coatsOf = null;
            this.fullTitle = filled.title();
        }
        List<Row> built = new ArrayList<>(choices.size());
        for (Choice choice : choices) {
            built.add(new Row(choice));
        }
        setRows(built);
        fitRows(from.font()::width);
        showTitle(from.font(), nowSeconds);
    }

    private static boolean opensCoatsOf(List<Choice> choices, EntityType<?> type) {
        for (Choice choice : choices) {
            if (choice.animal().type() == type) {
                return choice.opensCoats();
            }
        }
        return false;
    }

    /**
     * Gives the panel its title: "Pick a donor", or {@code "<"} with the animal's name after it.
     */
    private void showTitle(Font font, double nowSeconds) {
        ToIntFunction<String> boldWidth = text -> font.width(bold(Component.literal(text)));
        int left = showsCoats() ? COATS_TITLE_LEFT : TITLE_LEFT;
        Component shown = fitTitle(this.fullTitle, TITLE_LEFT + TITLE_ROOM - left, boldWidth);
        this.titleCut = shown != this.fullTitle;
        this.coatsTitle = bold(shown);
        this.coatsTitleWidth = font.width(this.coatsTitle);
        Component title = showsCoats() ? BACK_MARK : shown;
        this.panel.open(title, SequencerWidgetLooks.HIGHLIGHT, nowSeconds);
    }

    private static Component bold(Component text) {
        return text.copy().withStyle(ChatFormatting.BOLD);
    }

    /**
     * Returns a title cut to its room with "…" (D353), or the title itself when it fits, so it
     * never reaches the close mark.
     *
     * @param title the whole title
     * @param room the room up to the close mark: {@link #TITLE_ROOM}, less for a name after {@code
     *     "<"}
     * @param boldWidth the width of a text in the bold title font
     */
    static Component fitTitle(Component title, int room, ToIntFunction<String> boldWidth) {
        String full = title.getString();
        String fitted = TextFit.fit(full, room, boldWidth);
        return fitted.equals(full) ? title : Component.literal(fitted);
    }

    /**
     * Returns the whole title while the pointer is on a cut one, else null.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param nowSeconds the frame time in seconds
     */
    @Nullable
    Component titleTooltip(int mouseX, int mouseY, double nowSeconds) {
        if (!isOpen() || !this.titleCut) {
            return null;
        }
        ScreenRectangle box = this.panel.box();
        int x = box.left() + this.panel.slideOffset(nowSeconds) + TITLE_LEFT;
        int y = box.top() + TITLE_TOP;
        boolean on =
                mouseX >= x && mouseX < x + TITLE_ROOM && mouseY >= y && mouseY < y + TEXT_HEIGHT;
        return on ? this.fullTitle : null;
    }

    /** Closes the picker at once. Does nothing when it is closed. */
    void close() {
        this.panel.close();
        this.opened = null;
        this.target = null;
        this.source = null;
        this.coatsOf = null;
        this.visible = false;
        endDrag();
    }

    /** Returns true while the picker is open. */
    boolean isOpen() {
        return this.panel.isOpen();
    }

    /** Returns what a pick fills while the picker is open, else null. */
    @Nullable
    Target target() {
        return this.target;
    }

    /** Returns the title of the open picker, for the screen reader. */
    Component title() {
        return this.fullTitle;
    }

    /** Returns the panel's box where it rests, for the glow. */
    ScreenRectangle box() {
        return this.panel.box();
    }

    /**
     * Returns how far right of its resting place the panel is at a time ({@link
     * RaisedPanel#slideOffset}).
     *
     * @param nowSeconds the frame time in seconds
     */
    int slideOffset(double nowSeconds) {
        return this.panel.slideOffset(nowSeconds);
    }

    /**
     * Returns true when a point is on the open panel where it is drawn at a time.
     *
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     * @param nowSeconds the frame time in seconds
     */
    boolean panelContains(double x, double y, double nowSeconds) {
        return this.panel.contains(x, y, nowSeconds);
    }

    /**
     * Returns true when a point is on the open panel's close mark at a time.
     *
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     * @param nowSeconds the frame time in seconds
     */
    boolean isOnCloseMark(double x, double y, double nowSeconds) {
        return this.panel.isOnCloseMark(x, y, nowSeconds);
    }

    /**
     * Draws the open panel with its title, close mark, line and list at this frame's slide; draws
     * nothing while it is closed.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param nowSeconds the frame time in seconds
     * @param stepSeconds the time since the last frame in seconds
     */
    void extractPanel(
            GuiGraphicsExtractor graphics,
            Font font,
            int mouseX,
            int mouseY,
            double nowSeconds,
            double stepSeconds) {
        if (!isOpen()) {
            return;
        }
        ScreenRectangle box = this.panel.box();
        int left = box.left() + this.panel.slideOffset(nowSeconds);
        this.panel.extract(graphics, font, nowSeconds);
        int lineY = box.top() + LINE_Y;
        graphics.fill(left + LINE_X, lineY, left + LINE_X + LINE_WIDTH, lineY + 1, this.lineColour);
        setPosition(left + LIST_X, box.top() + LIST_Y);
        prepareFrame(nowSeconds, stepSeconds, mouseX, mouseY, 1);
        if (showsCoats()) {
            extractCoatsTitle(graphics, font, mouseX, mouseY);
        }
        extractRenderState(graphics, mouseX, mouseY, 0);
    }

    /**
     * Draws the animal's name after the panel's {@code "<"}, with a light while the pointer is on
     * them.
     */
    private void extractCoatsTitle(
            GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        ScreenRectangle back = backBox();
        if (back.containsPoint(mouseX, mouseY)) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_HOVER,
                    back.left(),
                    back.top(),
                    back.width(),
                    back.height());
        }
        graphics.text(
                font,
                this.coatsTitle,
                back.left() - BACK_X + COATS_TITLE_LEFT,
                back.top() - BACK_Y + TITLE_TOP,
                SequencerWidgetLooks.HIGHLIGHT,
                true);
    }

    /** Returns the click box of {@code "<"} and the name after it where they are drawn now. */
    private ScreenRectangle backBox() {
        ScreenRectangle box = this.panel.box();
        return new ScreenRectangle(
                box.left() + this.panel.slideOffset(nowSeconds()) + BACK_X,
                box.top() + BACK_Y,
                COATS_TITLE_LEFT - BACK_X + this.coatsTitleWidth + BACK_ROOM,
                BACK_HEIGHT);
    }

    /**
     * Brings the animals back on a click on {@code "<"} above the list; else the list takes the
     * click.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (isActive()
                && showsCoats()
                && isValidClickButton(event.buttonInfo())
                && backBox().containsPoint((int) event.x(), (int) event.y())) {
            backToAnimals();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void extractRow(GuiGraphicsExtractor graphics, Font font, Row row) {
        Choice choice = row.choice();
        if (choice.state() == State.CHOSEN) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_SELECTED,
                    0,
                    0,
                    ROW_WIDTH,
                    ROW_HEIGHT);
        }
        if (row == hovered() || (showsKeyboardFocus() && row == keyboardRow())) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_HOVER,
                    0,
                    0,
                    ROW_WIDTH,
                    ROW_HEIGHT);
        }
        boolean inMix = choice.state() == State.IN_MIX;
        float swatchAlpha = inMix ? IN_MIX_ALPHA : 1;
        choice.colours()
                .extract(
                        graphics,
                        SequencerWidgetLooks.SWATCH_BAND,
                        SWATCH_X,
                        TEXT_Y + 1,
                        swatchAlpha);
        graphics.text(
                font, row.shownName(), NAME_X, TEXT_Y, inMix ? this.dimText : TEXT_COLOUR, true);
        graphics.text(
                font,
                row.shownDetail(),
                DETAIL_RIGHT - row.detailWidth(),
                TEXT_Y,
                this.dimText,
                true);
    }

    @Override
    protected @Nullable Row keyboardRow() {
        return this.keyRow >= 0 && this.keyRow < rows().size() ? rows().get(this.keyRow) : null;
    }

    /**
     * Picks the clicked animal on the press of the mouse, or lists its coats; the page ends a pick
     * when the mouse is let go. An animal in the mix takes no click.
     */
    @Override
    protected void clickRow(Row row) {
        pickRow(row);
    }

    /** Picks a row's animal or lists its coats, with the click; returns true for a pick. */
    private boolean pickRow(Row row) {
        if (row.choice().state() == State.IN_MIX) {
            return false;
        }
        this.clickSound.run();
        if (row.choice().opensCoats()) {
            openCoats(row.choice().animal().type());
            return false;
        }
        this.onPick.accept(row.choice());
        return true;
    }

    /** The inventory key can also be Space or an arrow. Close before acting on the row. */
    boolean keyPressed(KeyEvent event, boolean closeKey) {
        if (closeKey) {
            close();
            return true;
        }
        return keyPressed(event);
    }

    /**
     * Moves the row of the keys with the up and down keys and shows it; Enter or Space picks it or
     * lists its coats, and Left goes back from the coats to the animals. At an end of the list the
     * key goes on to the screen.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || rows().isEmpty()) {
            return false;
        }
        if (showsCoats() && event.isLeft()) {
            backToAnimals();
            return true;
        }
        if (event.isSelection() && this.keyRow >= 0) {
            // A key is a press and a let-go at once, as a key step of a share slider.
            if (pickRow(rows().get(this.keyRow))) {
                this.onLetGo.run();
            }
            return true;
        }
        if (!(event.isUp() || event.isDown())) {
            return false;
        }
        int next = this.keyRow + (event.isDown() ? 1 : -1);
        if (next < 0 || next >= rows().size()) {
            return false;
        }
        this.keyRow = next;
        scroll().reveal(next);
        return true;
    }

    /**
     * Narrates the title, then the row under the pointer or of the keys with its DNA or its number
     * of coats.
     */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.fullTitle);
        Row row = hovered();
        if (row == null) {
            row = keyboardRow();
        }
        if (row != null) {
            output.add(
                    NarratedElementType.HINT,
                    CommonComponents.joinForNarration(row.choice().name(), row.choice().detail()));
        }
    }

    /** What a pick fills. */
    sealed interface Target permits ForBase, ForNewDonor, ForSwap {
        /** Returns the picker's title for this target. */
        Component title();
    }

    /**
     * The base row: a pick makes the animal the base dinosaur.
     *
     * @param current the base dinosaur now, or null for none
     */
    record ForBase(@Nullable EntityType<?> current) implements Target {
        @Override
        public Component title() {
            return this.current == null
                    ? Component.translatable(DonorRows.PICK_BASE_KEY)
                    : Component.translatable(SWAP_KEY, this.current.getDescription());
        }
    }

    /** The "+ Add donor" row: a pick adds the animal as a new donor. */
    record ForNewDonor() implements Target {
        @Override
        public Component title() {
            return Component.translatable(PICK_DONOR_KEY);
        }
    }

    /**
     * A donor's row: a pick puts the animal in the donor's place, with its share.
     *
     * @param replaced the row's donor, with its variant
     */
    record ForSwap(DinoData.EntityInfo replaced) implements Target {
        /** Checks the donor. */
        ForSwap {
            Objects.requireNonNull(replaced, "replaced");
        }

        @Override
        public Component title() {
            return Component.translatable(SWAP_KEY, this.replaced.type().getDescription());
        }
    }

    /**
     * What the open list is built from.
     *
     * @param candidate the page's candidate genome
     * @param donors the donors that the drive gives
     * @param font the screen's font
     */
    private record Source(DinoData candidate, DonorChoices donors, Font font) {}

    /**
     * What picks the animals of the list.
     *
     * @param drive the drive in the slot
     * @param table the gene table: a donor needs gene data
     * @param isDinosaur true for a dinosaur of the mod, which only the base row lists
     * @param gates the editing values
     * @param colours the three colours of a donor: its variant's coat, its animal card's set, or
     *     the dim set
     */
    record Pool(
            DriveData drive,
            GeneTable table,
            Predicate<EntityType<?>> isDinosaur,
            EditGates gates,
            Function<DinoData.EntityInfo, ColourSwatch> colours) {
        /** Checks that no component is null. */
        Pool {
            Objects.requireNonNull(drive, "drive");
            Objects.requireNonNull(table, "table");
            Objects.requireNonNull(isDinosaur, "isDinosaur");
            Objects.requireNonNull(gates, "gates");
            Objects.requireNonNull(colours, "colours");
        }
    }

    /** How a row of the list reads and whether a click picks it. */
    enum State {
        /** A click picks the animal, or lists its coats. */
        PICKABLE,
        /** The row's own animal or entry: the solid blue chosen row. A click keeps it. */
        CHOSEN,
        /** A donor in the mix already: dim, "In mix", and a click does nothing. */
        IN_MIX
    }

    /**
     * One animal of the list, or one coat of an animal.
     *
     * @param animal the animal with its variant; no variant for a dinosaur
     * @param name the name that the row shows
     * @param detail the text at the right end: its DNA, "5 coats", "In mix" or "Needs 50% DNA"
     * @param colours the animal's three colours for the swatch; the base set for a dinosaur
     * @param state how the row reads and whether a click picks it
     * @param needsDna true for a dinosaur below the clone threshold, also when it is chosen: a pick
     *     shows it in the preview, and the page never sends it
     * @param coats the number of sampled coats of an animal with more than one; 0 for any other row
     */
    record Choice(
            DinoData.EntityInfo animal,
            Component name,
            Component detail,
            ColourSwatch colours,
            State state,
            boolean needsDna,
            int coats) {
        /** Checks that no component is null. */
        Choice {
            Objects.requireNonNull(animal, "animal");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(detail, "detail");
            Objects.requireNonNull(colours, "colours");
            Objects.requireNonNull(state, "state");
        }

        /** Returns true when a click lists the coats of the animal and picks nothing. */
        boolean opensCoats() {
            return this.coats > 0 && this.state != State.IN_MIX;
        }
    }

    /** A row of the list: a choice with its name and its detail cut to fit (D353). */
    static final class Row implements ScrollingRows.Row {
        private final Choice choice;

        /**
         * The whole text at the right end: the detail, with {@code ">"} when a click lists coats.
         */
        private final Component detail;

        private Component shownName;
        private Component shownDetail;
        private @Nullable Component cutText;
        private int detailWidth;

        Row(Choice choice) {
            this.choice = choice;
            this.shownName = choice.name();
            this.detail =
                    choice.opensCoats()
                            ? choice.detail().copy().append(OPENS_MARK)
                            : choice.detail();
            this.shownDetail = this.detail;
        }

        Choice choice() {
            return this.choice;
        }

        Component shownName() {
            return this.shownName;
        }

        Component shownDetail() {
            return this.shownDetail;
        }

        int detailWidth() {
            return this.detailWidth;
        }

        @Override
        public Component name() {
            return this.choice.name();
        }

        @Override
        public @Nullable Component cutText() {
            return this.cutText;
        }

        @Override
        public void fit(ToIntFunction<String> textWidth) {
            this.shownDetail = fitted(this.detail, DETAIL_ROOM, textWidth);
            int nameWidth = textWidth.applyAsInt(this.choice.name().getString());
            if (this.choice.opensCoats() && nameWidth > nameRoom(textWidth)) {
                // "3 coats >" would cut the animal's name: "3 >" leaves it whole.
                this.shownDetail = Component.literal(this.choice.coats() + OPENS_MARK);
            }
            int room = nameRoom(textWidth);
            this.detailWidth = textWidth.applyAsInt(this.shownDetail.getString());
            this.shownName = fitted(this.choice.name(), room, textWidth);
            boolean cut = this.shownName != this.choice.name() || this.shownDetail != this.detail;
            this.cutText =
                    cut
                            ? CommonComponents.joinForNarration(
                                    this.choice.name(), this.choice.detail())
                            : null;
        }

        /** The room of the name left of the shown detail. */
        private int nameRoom(ToIntFunction<String> textWidth) {
            int detail = textWidth.applyAsInt(this.shownDetail.getString());
            return DETAIL_RIGHT - detail - TEXT_GAP - NAME_X;
        }

        private static Component fitted(Component text, int room, ToIntFunction<String> textWidth) {
            String full = text.getString();
            String fitted = TextFit.fit(full, room, textWidth);
            return fitted.equals(full) ? text : Component.literal(fitted);
        }
    }
}
