package net.dumbcode.projectnublar.api.dinosaur;



/**
 * The result of the edit check ({@link EditRules#check}): {@link #OK}, or the one reason why the
 * server refuses an edit wish. The server logs the reason; a refused wish changes nothing. The
 * constants are in the order of the check.
 */
public enum EditVerdict {
    /** The drive allows the wish: the server stores its own copy of it. */
    OK,
    /**
     * The screen made the wish or the preset on an older view of the Sequencer: the drive data in
     * the slot or the rules changed since (D927). The server refuses it before the check.
     */
    STALE_VIEW,
    /** A share or a gene value is not a number: NaN or infinite. */
    NOT_A_NUMBER,
    /** The base share or a donor share is not a whole percent from 0 to 100. */
    SHARE_NOT_WHOLE,
    /** The wish has no base species, or its base is not a dinosaur of the mod. */
    BASE_NOT_DINOSAUR,
    /** The wish holds a value that only the hatch rolls ({@link CloneVariation}). */
    ROLLED_VALUE,
    /** The wish holds an incubation progress or an incubation time. */
    INCUBATING,
    /**
     * The slot holds no drive. The Sequencer refuses it before the check; a drive with no id
     * passes, because the Sequencer names it before the stored copy ({@link
     * EditRules#storedGenome}).
     */
    NO_DRIVE,
    /** The drive has less of the base dinosaur than the clone threshold. */
    BASE_BELOW_CLONE_THRESHOLD,
    /** The base share and the donor shares do not add up to 100. */
    SHARES_NOT_ONE_HUNDRED,
    /** The base has less share than the least that the base keeps in the mix (D919). */
    BASE_BELOW_MIN_SHARE,
    /** The mix has more donors than the drive's open donor slots. */
    TOO_MANY_DONORS,
    /** A donor has more share than the most that one donor may have. */
    DONOR_ABOVE_MAX_SHARE,
    /** A donor is not on the drive. */
    DONOR_NOT_ON_DRIVE,
    /** A donor has no gene data. */
    DONOR_WITHOUT_GENE_DATA,
    /** The mix lists one donor animal twice. */
    DONOR_LISTED_TWICE,
    /** A gene value is not for a number gene of the registry: an unknown gene, colour or gender. */
    GENE_NOT_EDITABLE,
    /** A gene edit below the edit threshold. */
    EDIT_BELOW_THRESHOLD,
    /** A jump edit for a species that takes no jump (the {@code no_donor_jump} tag). */
    NO_JUMP_FOR_SPECIES,
    /** An edit of a gene that the drive has not isolated. */
    GENE_NOT_ISOLATED,
    /** An edit outside the slider range of the drive. */
    EDIT_OUT_OF_RANGE,
    /** An attack or defense edit below its threshold. */
    ATTACK_DEFENSE_BELOW_THRESHOLD,
    /** More edits than the drive's edit slots for the base species. */
    TOO_MANY_EDITS,
    /** More special genes than the open special slots. */
    TOO_MANY_SPECIAL_GENES,
    /** One special gene twice. */
    SPECIAL_GENE_TWICE,
    /**
     * A look choice whose list is not open ({@link EditRules#isOpen}), or a pick that its list does
     * not hold ({@link EditRules#lookEntries}): only the Triceratops lists horns, and F2.7 fills
     * the special list (decision 12). Also a pigment condition that the drive has not unlocked
     * ({@link EditRules#pigmentEntries}).
     */
    LOOK_CLOSED,
    /** A Variant pick or a fixed layer of a variant that the species does not list. */
    PHENOTYPE_UNKNOWN_VARIANT,
    /** Layer picks while the gender choice is Random. */
    PHENOTYPE_GENDER_RANDOM,
    /** Layer picks before the drive has hatched every variant of the species. */
    PHENOTYPE_NOT_HATCHED,
    /**
     * An order entry that is the base, is not a colour layer of the species and sex, or is there
     * twice; or a fixed layer that is a colour layer of the species for either sex.
     */
    PHENOTYPE_LAYER_INVALID,
    /** A sure gender claimed below the gender threshold. */
    GENDER_SURE_BELOW_THRESHOLD,
    /** A colour that is not a donor swatch while the colour gene is locked. */
    COLOUR_LOCKED,
    /**
     * A colour on a layer that the species does not have for the chosen sex; also more colours than
     * the species has layers.
     */
    COLOUR_LAYER_UNKNOWN,
    /**
     * An edit of a linked follower alone (D796): it moves with its lead only. The answer names the
     * lead ({@link ApplyColours#leadOfFollowerEditedAlone}).
     */
    COLOUR_LINKED_FOLLOWER,
    /** A new named variant pick (D800) with an id that the base species does not list. */
    NAMED_VARIANT_UNKNOWN,
    /** A new named variant pick that sets a gene that the drive has not isolated. */
    NAMED_VARIANT_GENE_NOT_ISOLATED,
    /** A changed own edit of a gene that the wish's named variant sets: its bar is locked. */
    GENE_SET_BY_VARIANT,
    /** A colour preset with no colour: the check of "Save preset" ({@link ColourPresets#check}). */
    PRESET_EMPTY
}
