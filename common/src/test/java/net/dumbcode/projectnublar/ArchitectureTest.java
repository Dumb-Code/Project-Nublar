package net.dumbcode.projectnublar;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameStartingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.properties.HasName;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Structure rules for the common module's production classes.
 *
 * <p>The classes come from the folder that holds common's own compiled {@link Constants}, not from
 * a loader jar, so the rules see exactly what common compiles. The side and cycle rules are frozen:
 * the violations in the store under {@code src/test/archunit-store} were in the code when the rule
 * was added and do not fail; a new one does. A run removes the entries that the code no longer has,
 * and the smaller store is committed with the change.
 */
class ArchitectureTest {
    /** Packages meant for client-only code: any package with a segment named {@code client}. */
    private static final String CLIENT_PACKAGES = "..client..";

    /**
     * Packages that a dedicated server does not have, and the loaders' own packages. The client
     * packages are the ones in the Minecraft 26.2 client jar and its libraries that the server jar
     * and its bundled libraries lack.
     */
    private static final String[] CLIENT_ONLY_LIBRARIES = {
        "net.minecraft.client..",
        "net.minecraft.realms..",
        "com.mojang.blaze3d..",
        "com.mojang.realmsclient..",
        "com.mojang.blocklist..",
        "com.mojang.patchy..",
        "com.mojang.text2speech..",
        "com.jcraft..",
        "org.lwjgl..",
        "net.neoforged..",
        "net.fabricmc..",
    };

    /**
     * The classes that used reflection when the rule was added, and IrisHook: the lead chose Iris's
     * own pipeline hook with no dependency on Iris (F1.5 Task 8c), so it finds Iris's API by name.
     * Nested classes included.
     */
    private static final Set<String> REFLECTION_ALLOWED =
            Set.of(
                    "net.dumbcode.projectnublar.gametest.MachineGameTests",
                    "net.dumbcode.projectnublar.client.renderer.IrisHook");

    private static final JavaClasses COMMON_CLASSES =
            new ClassFileImporter().importPath(commonClassesFolder());

    @Test
    void sideNeutralCodeUsesNoClientOrLoaderClass() {
        DescribedPredicate<JavaClass> clientOrLoader =
                resideInAnyPackage(CLIENT_ONLY_LIBRARIES).and(not(configApi()));
        ArchRule rule =
                noClasses()
                        .that()
                        .resideOutsideOfPackage(CLIENT_PACKAGES)
                        .should()
                        .dependOnClassesThat(clientOrLoader)
                        .because(
                                "common code outside client packages runs on a dedicated server"
                                        + " and on both loaders");
        checkWithAdvice(
                FreezingArchRule.freeze(rule),
                "To fix: move the new client or loader use into a client package or behind a"
                        + " platform service; never re-freeze the store to pass. If the code is"
                        + " old and was only removed and put back, restore"
                        + " common/src/test/archunit-store/ from git.");
    }

    @Test
    void packagesCloseNoNewDependencyCycle() {
        ArchRule rule = classes().should(new PackageCycleCondition("net.dumbcode.projectnublar"));
        checkWithAdvice(
                FreezingArchRule.freeze(rule),
                "To fix: remove the new package dependency that closes the cycle; never re-freeze"
                        + " the store to pass. If the dependency is old and was only removed and"
                        + " put back, restore common/src/test/archunit-store/ from git.");
    }

    @Test
    void onlyAllowedClassesUseReflection() {
        ArchRule rule =
                noClasses()
                        .that(not(allowedForReflection()))
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage("java.lang.reflect..")
                        .orShould()
                        .callMethod(Class.class, "forName", String.class)
                        .orShould()
                        .callMethod(
                                Class.class,
                                "forName",
                                String.class,
                                boolean.class,
                                ClassLoader.class)
                        .because("docs/java-best-practices.md allows reflection in one class only");
        checkWithAdvice(
                rule,
                "To fix: replace the new reflection with an interface, an access widener or a Mixin"
                        + " accessor; never add to the allow-list to pass.");
    }

    /**
     * Checks the rule and ends any failure message with one sentence that tells a builder what to
     * do. The rule's own text stays as it is: a frozen rule's text is its key in the store.
     */
    private static void checkWithAdvice(ArchRule rule, String advice) {
        try {
            rule.check(COMMON_CLASSES);
        } catch (AssertionError e) {
            throw new AssertionError(e.getMessage() + System.lineSeparator() + advice, e);
        }
    }

    /**
     * ModConfigSpec is NeoForge's config API, and Forge Config API Port provides it on Fabric, so
     * common code may use it.
     */
    private static DescribedPredicate<HasName> configApi() {
        return nameStartingWith("net.neoforged.neoforge.common.ModConfigSpec");
    }

    private static DescribedPredicate<JavaClass> allowedForReflection() {
        return DescribedPredicate.describe(
                "allowed to use reflection",
                javaClass -> REFLECTION_ALLOWED.contains(topLevelName(javaClass)));
    }

    private static String topLevelName(JavaClass javaClass) {
        String name = javaClass.getName();
        int nested = name.indexOf('$');
        return nested < 0 ? name : name.substring(0, nested);
    }

    private static Path commonClassesFolder() {
        try {
            return Path.of(
                    Constants.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Cannot locate common's compiled classes", e);
        }
    }
}
