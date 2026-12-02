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
 * was added and do not fail; a new one does.
 */
class ArchitectureTest {
    /** Packages meant for client-only code: any package with a segment named {@code client}. */
    private static final String CLIENT_PACKAGES = "..client..";

    /** The classes that used reflection when the rule was added; nested classes included. */
    private static final Set<String> REFLECTION_ALLOWED =
            Set.of("net.dumbcode.projectnublar.gametest.MachineGameTests");

    private static final JavaClasses COMMON_CLASSES =
            new ClassFileImporter().importPath(commonClassesFolder());

    @Test
    void sideNeutralCodeUsesNoClientOrLoaderClass() {
        DescribedPredicate<JavaClass> clientOrLoader =
                resideInAnyPackage("net.minecraft.client..", "net.neoforged..", "net.fabricmc..")
                        .and(not(configApi()));
        ArchRule rule =
                noClasses()
                        .that()
                        .resideOutsideOfPackage(CLIENT_PACKAGES)
                        .should()
                        .dependOnClassesThat(clientOrLoader)
                        .because(
                                "common code outside client packages runs on a dedicated server"
                                        + " and on both loaders");
        FreezingArchRule.freeze(rule).check(COMMON_CLASSES);
    }

    @Test
    void packagesCloseNoNewDependencyCycle() {
        ArchRule rule = classes().should(new PackageCycleCondition("net.dumbcode.projectnublar"));
        FreezingArchRule.freeze(rule).check(COMMON_CLASSES);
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
        rule.check(COMMON_CLASSES);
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
