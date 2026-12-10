package net.dumbcode.projectnublar.syringe.rule;

/** The possible outcomes of using a syringe on a target. */
public enum DrawKind {
    /** Not a vanilla mob: the syringe does nothing. */
    NONE,
    /** An embryo donor in love mode: an Embryo Syringe, no harm to the animal. */
    EMBRYO,
    /** A vanilla mob with a donor row: a filled syringe with its DNA. */
    DNA,
    /** A vanilla mob with no donor row: a syringe with no usable DNA. */
    NO_DNA;

    /**
     * Selects the draw for a vanilla mob, giving an embryo draw priority over DNA.
     *
     * @param vanillaMob whether the target is a vanilla mob
     * @param embryoDonorInLove whether the target is an embryo donor in love mode
     * @param donor whether the target has a DNA donor row
     * @return the kind of draw, or {@link #NONE} for an ineligible target
     */
    public static DrawKind of(boolean vanillaMob, boolean embryoDonorInLove, boolean donor) {
        if (!vanillaMob) {
            return NONE;
        }
        if (embryoDonorInLove) {
            return EMBRYO;
        }
        return donor ? DNA : NO_DNA;
    }
}
