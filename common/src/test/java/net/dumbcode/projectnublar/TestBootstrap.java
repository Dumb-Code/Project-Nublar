package net.dumbcode.projectnublar;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;

/**
 * Starts vanilla's registries once per test JVM. Tests that touch {@code EntityType} constants,
 * registry keys or codecs that read built-in registries call {@link #ensure()} in
 * {@code @BeforeAll}. This is the only bootstrap helper; other tests reuse it.
 */
public final class TestBootstrap {
    private static boolean done;
    private static boolean itemsDone;

    private TestBootstrap() {
    }

    /** Detects the game version and bootstraps the built-in registries; later calls do nothing. */
    public static synchronized void ensure() {
        if (done) {
            return;
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        done = true;
    }

    /**
     * Also binds the default components of the items, which a server does while it loads its data.
     * A test that makes an {@code ItemStack} calls this, so that it needs no other test before it.
     */
    public static synchronized void ensureItems() {
        ensure();
        if (itemsDone) {
            return;
        }
        for (var components :
                BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(
                        VanillaRegistries.createLookup())) {
            components.apply();
        }
        itemsDone = true;
    }
}
