package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.SyncedEdge;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The end of the pairing reaches each edge of an animal. */
class SyncedEdgePairingTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** With no end of its pairing an edge stores the value and tells nobody. */
    @Test
    void eachEdgeTellsItsListenersAfterTheAnimalWasAdded() throws ReflectiveOperationException {
        EdgeAnimal animal = EdgeAnimal.create();
        List<String> heard = new ArrayList<>();
        animal.swimEdge.listen(value -> heard.add("swim " + value));
        animal.reverseEdge.listen(value -> heard.add("reverse " + value));

        SyncedEdgePairing pairing = new SyncedEdgePairing();
        pairing.bundleStarted();
        pairing.entityAdded(animal);
        animal.reverseEdge.onUpdate(true);
        pairing.bundleEnded();
        assertEquals(List.of(), heard, "the first data of the animal is no change");

        animal.reverseEdge.onUpdate(false);
        animal.swimEdge.onUpdate(true);
        assertEquals(List.of("reverse false", "swim true"), heard);
    }

    /** A new edge of the animal needs a line in the pairing and one in the test above. */
    @Test
    void theAnimalHasNoEdgeThatThisTestDoesNotKnow() {
        List<String> edges =
                Stream.of(Dinosaur.class.getDeclaredMethods())
                        .filter(method -> method.getReturnType() == SyncedEdge.class)
                        .map(Method::getName)
                        .sorted()
                        .toList();
        assertEquals(List.of("reverseEdge", "swimEdge"), edges);
    }

    /** An animal with no level, which has its edges and nothing else. */
    private static final class EdgeAnimal extends TriceratopsEntity {
        private SyncedEdge<Boolean> swimEdge;
        private SyncedEdge<Boolean> reverseEdge;

        private EdgeAnimal() {
            super(null, null);
        }

        static EdgeAnimal create() throws ReflectiveOperationException {
            // By name, because javac warns on a direct use of Unsafe.
            Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
            Field field = unsafeType.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            EdgeAnimal animal =
                    (EdgeAnimal)
                            unsafeType
                                    .getMethod("allocateInstance", Class.class)
                                    .invoke(field.get(null), EdgeAnimal.class);
            animal.swimEdge = new SyncedEdge<>(false);
            animal.reverseEdge = new SyncedEdge<>(false);
            return animal;
        }

        @Override
        public SyncedEdge<Boolean> swimEdge() {
            return this.swimEdge;
        }

        @Override
        public SyncedEdge<Boolean> reverseEdge() {
            return this.reverseEdge;
        }
    }
}
