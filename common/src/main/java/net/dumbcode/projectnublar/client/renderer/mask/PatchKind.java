package net.dumbcode.projectnublar.client.renderer.mask;

/** The kinds of layout that a patch mask can have on the body of an animal. */
public enum PatchKind {
    /**
     * Piebald: white from the feet, the belly, the face and the tail tip, with dark islands left.
     */
    EXTREMITIES,
    /** Piebald: long white splashes on a dark body, each with a half-pale ring. */
    SPLASHES,
    /** Piebald: a white body with rounded dark spots and dark lower legs. */
    ROUNDED_SPOTS,
    /** Piebald: white that many dark mottles break up. */
    MOTTLED,
    /** Vitiligo: light frosting over the whole body, with a few white clusters on head and neck. */
    FROSTING,
    /**
     * Vitiligo: white rings round the eyes and a white muzzle, with patches that spread backward.
     */
    FACE_FIRST,
    /** Chimera: the left half of the body against the right half. */
    SPLIT_LENGTH,
    /** Chimera: the front half of the body against the rear half. */
    SPLIT_ACROSS,
    /** Chimera: two halves on the sides of an upright plane that is turned by an angle. */
    SPLIT_SLANTED,
    /** Chimera: large cubes of the body, half of them of the second animal. */
    PATCHWORK
}
