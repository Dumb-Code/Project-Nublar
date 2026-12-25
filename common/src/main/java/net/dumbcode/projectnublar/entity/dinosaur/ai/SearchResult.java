package net.dumbcode.projectnublar.entity.dinosaur.ai;

/** How the request of an animal for a path ended (F2.2). */
public enum SearchResult {
    /**
     * The request gave a path. The path can end before the goal: {@code Path.canReach()} says
     * whether it reaches it.
     */
    PATH,
    /** No search ran, and the request is still open: the animal asks again. It is no failure. */
    REFUSED,
    /** The request gave no path: there is no goal, or the animal can plan no path now. */
    FAILED
}
