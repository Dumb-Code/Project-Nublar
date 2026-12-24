package net.dumbcode.projectnublar.client.renderer;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.dumbcode.projectnublar.CommonClasses;
import net.dumbcode.projectnublar.client.renderer.detail.SeenDistance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.junit.jupiter.api.Test;

/**
 * Rules for the code that draws animals: what it keeps per animal lives on the animal, and only
 * drawing code asks how far away an animal looks.
 */
class RenderRulesTest {
    private static final String FASTUTIL_INT_MAP = "it.unimi.dsi.fastutil.ints.Int2";

    @Test
    void noRenderClassHasAStaticMapKeyedByAnAnimal() {
        ArchRule rule =
                fields().that()
                        .areStatic()
                        .and()
                        .areDeclaredInClassesThat()
                        .resideInAnyPackage(
                                "..projectnublar.client.renderer..",
                                "..projectnublar.client.model..",
                                "..projectnublar.client.sequencer..")
                        .should(notBeAMapKeyedByAnAnimal())
                        .because(
                                "such a map keeps animals that are gone; per-animal render data is"
                                        + " a field of the client entity");
        rule.check(CommonClasses.get());

        // The rule finds each bad map, and leaves the two good fields alone.
        JavaClasses broken = new ClassFileImporter().importClasses(BrokenMaps.class);
        assertEquals(
                5, rule.evaluate(broken).getFailureReport().getDetails().size(), "broken fields");
    }

    @Test
    void onlyClientCodeReadsTheSeenDistance() {
        assertTrue(CommonClasses.get().contain(SeenDistance.class));
        seenDistanceStaysIn("..client..").check(CommonClasses.get());

        // The rule finds a caller outside the packages that it allows.
        JavaClasses caller = new ClassFileImporter().importClasses(SeenDistanceCaller.class);
        assertTrue(
                seenDistanceStaysIn("..client.renderer.detail..").evaluate(caller).hasViolation());
    }

    /** The rule for one allowed package pattern. The seen distance is itself in a client one. */
    private static ArchRule seenDistanceStaysIn(String packages) {
        return noClasses()
                .that()
                .resideOutsideOfPackage(packages)
                .should()
                .dependOnClassesThat()
                .areAssignableTo(SeenDistance.class)
                .because("the server has no field of view, and play must not depend on it");
    }

    private static ArchCondition<JavaField> notBeAMapKeyedByAnAnimal() {
        return new ArchCondition<>("not be a map keyed by an entity or an entity id") {
            @Override
            public void check(JavaField field, ConditionEvents events) {
                if (isKeyedByAnAnimal(field)) {
                    events.add(
                            SimpleConditionEvent.violated(
                                    field, field.getFullName() + " is keyed by an animal"));
                }
            }
        };
    }

    private static boolean isKeyedByAnAnimal(JavaField field) {
        JavaClass type = field.getRawType();
        if (!type.isAssignableTo(Map.class)) {
            return false;
        }
        if (type.getName().startsWith(FASTUTIL_INT_MAP)) {
            return true;
        }
        if (!(field.getType() instanceof JavaParameterizedType map)) {
            return false;
        }
        JavaClass key = map.getActualTypeArguments().getFirst().toErasure();
        return key.isAssignableTo(Entity.class)
                || key.isEquivalentTo(UUID.class)
                || key.isEquivalentTo(Integer.class);
    }

    /** Five static maps that the rule must find, and two fields that it must not. */
    @SuppressWarnings("unused")
    private static final class BrokenMaps {
        private static Map<Entity, String> byEntity;
        private static WeakHashMap<LivingEntity, String> byLivingEntity;
        private static HashMap<UUID, String> byUuid;
        private static Map<Integer, String> byInteger;
        private static Int2ObjectMap<String> byInt;

        private static Map<String, Integer> byName;
        private Map<UUID, String> ofOneScreen;
    }

    /** A class outside the seen distance's own package that reads it. */
    @SuppressWarnings("unused")
    private static final class SeenDistanceCaller {
        private static double tenthOfTheRealDistance() {
            return SeenDistance.seen(100, 7);
        }
    }
}
