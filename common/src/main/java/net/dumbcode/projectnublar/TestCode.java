package net.dumbcode.projectnublar;

/**
 * Whether the GameTests are in this build. The game from the project's own runs has them; the jars
 * leave out their classes and data ({@code multiloader-loader.gradle}). Every class outside the
 * test packages asks {@link #PRESENT} before it touches one of them.
 */
public final class TestCode {
    /** True in the project's own runs, false in a jar. */
    public static final boolean PRESENT =
            TestCode.class
                            .getClassLoader()
                            .getResource("net/dumbcode/projectnublar/gametest/GameTestInit.class")
                    != null;

    private TestCode() {
        throw new AssertionError("No instances");
    }
}
