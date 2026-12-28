package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BodyMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Who may own the body of an animal, and what the move control does with the owner's motion. */
class MoveOperationTest {
    private static final Vec3 UP = new Vec3(0, 0.5, 0);

    private FakeAnimal animal;
    private HerdMoveControl control;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A swimming Velociraptor: the climb-out, the jump and the reverse are open to it. */
    @BeforeEach
    void makeAnimal() throws ReflectiveOperationException, IOException {
        this.animal = FakeAnimal.of("velociraptor");
        this.control = new HerdMoveControl(this.animal);
    }

    @Test
    void aNewControlHasNoOperation() {
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
        assertFalse(this.control.chooseOperationMotion());
        assertNull(this.control.takeOperationMotion());
        this.control.afterOperationMove();
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
    }

    @Test
    void aJumpIsRefusedWhileAReverseRuns() {
        assertTrue(this.control.request(MoveOperation.REVERSE, move(UP)));
        assertFalse(this.control.request(MoveOperation.JUMP, move(Vec3.ZERO)));
        assertEquals(MoveOperation.REVERSE, this.control.moveOperation());
        this.control.chooseOperationMotion();
        assertEquals(UP, this.control.takeOperationMotion());

        this.control.end(MoveOperation.REVERSE);
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
        assertTrue(this.control.request(MoveOperation.JUMP, move(UP)));
    }

    @Test
    void endOfAnotherOperationKeepsTheRunningOne() {
        this.control.request(MoveOperation.REVERSE, move(UP));
        this.control.end(MoveOperation.JUMP);
        this.control.end(MoveOperation.NONE);
        assertEquals(MoveOperation.REVERSE, this.control.moveOperation());
        this.control.chooseOperationMotion();
        assertEquals(UP, this.control.takeOperationMotion());
    }

    /** The move that runs goes on: a second ask does not start it again. */
    @Test
    void theRunningOperationMayAskAgain() {
        this.control.request(MoveOperation.CLIMB_OUT, move(UP));
        assertTrue(this.control.request(MoveOperation.CLIMB_OUT, move(Vec3.ZERO)));
        this.control.chooseOperationMotion();
        assertEquals(UP, this.control.takeOperationMotion());
    }

    @Test
    void aJumpIsRefusedForATriceratops() throws ReflectiveOperationException, IOException {
        assertTrue(this.control.request(MoveOperation.JUMP, move(UP)));

        HerdMoveControl triceratops = new HerdMoveControl(FakeAnimal.of("triceratops"));
        assertFalse(triceratops.request(MoveOperation.JUMP, move(UP)));
        assertEquals(MoveOperation.NONE, triceratops.moveOperation());
        assertTrue(triceratops.request(MoveOperation.REVERSE, move(UP)));
    }

    @Test
    void aRequestWithNoMoveLeavesNoOperation() {
        assertThrows(
                NullPointerException.class,
                () -> this.control.request(MoveOperation.REVERSE, null));
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
        assertTrue(this.control.request(MoveOperation.JUMP, move(UP)));
    }

    @Test
    void aPassengerGetsNoOperation() {
        this.animal.rides = true;
        assertFalse(this.control.request(MoveOperation.CLIMB_OUT, move(UP)));
        assertFalse(this.control.request(MoveOperation.JUMP, move(UP)));
        assertFalse(this.control.request(MoveOperation.REVERSE, move(UP)));
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
    }

    @Test
    void onlyASwimmerClimbsOut() {
        for (Mode mode : new Mode[] {Mode.UNSET, Mode.LAND, Mode.WADE}) {
            this.animal.mode = mode;
            assertFalse(this.control.request(MoveOperation.CLIMB_OUT, move(UP)), mode.name());
        }
        this.animal.mode = Mode.SWIM;
        assertTrue(this.control.request(MoveOperation.CLIMB_OUT, move(UP)));
    }

    @Test
    void theMotionIsTakenOnceATick() {
        this.control.request(MoveOperation.REVERSE, move(UP));
        assertNull(this.control.takeOperationMotion());
        assertTrue(this.control.chooseOperationMotion());
        assertEquals(UP, this.control.takeOperationMotion());
        assertNull(this.control.takeOperationMotion());
        assertTrue(this.control.chooseOperationMotion());
        assertEquals(UP, this.control.takeOperationMotion());
    }

    @Test
    void aNullMotionEndsTheOperation() {
        this.control.request(MoveOperation.REVERSE, move(null));
        // The tick still belongs to the operation.
        assertTrue(this.control.chooseOperationMotion());
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
        assertNull(this.control.takeOperationMotion());
        assertFalse(this.control.chooseOperationMotion());
    }

    @Test
    void theLookAfterTheMoveEndsTheOperation() {
        FixedMove move = move(UP);
        this.control.request(MoveOperation.REVERSE, move);
        this.control.afterOperationMove();
        assertEquals(MoveOperation.REVERSE, this.control.moveOperation());
        move.isDone = true;
        this.control.afterOperationMove();
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
    }

    private static FixedMove move(@Nullable Vec3 motion) {
        return new FixedMove(motion);
    }

    private static final class FixedMove implements BodyMove {
        private final @Nullable Vec3 motion;
        private boolean isDone;

        FixedMove(@Nullable Vec3 motion) {
            this.motion = motion;
        }

        @Override
        public @Nullable Vec3 motion(Dinosaur animal) {
            return this.motion;
        }

        @Override
        public boolean afterMove(Dinosaur animal) {
            return !this.isDone;
        }
    }

    /** An animal with no level: it only knows its species' file, its water mode and its seat. */
    private static final class FakeAnimal extends TriceratopsEntity {
        private SpeciesData species;
        private Mode mode;
        private boolean rides;

        private FakeAnimal() {
            super(null, null);
        }

        static FakeAnimal of(String species) throws ReflectiveOperationException, IOException {
            FakeAnimal animal = withoutConstructor(FakeAnimal.class);
            animal.species = shippedFile(species);
            animal.mode = Mode.SWIM;
            return animal;
        }

        @Override
        public SpeciesData getSpeciesData() {
            return this.species;
        }

        @Override
        public Mode waterMode() {
            return this.mode;
        }

        @Override
        public boolean isPassenger() {
            return this.rides;
        }
    }

    private static SpeciesData shippedFile(String species) throws IOException {
        String path = "/data/projectnublar/species/" + species + ".json";
        InputStream stream = MoveOperationTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return SpeciesData.CODEC.parse(JsonOps.INSTANCE, GsonHelper.parse(reader)).getOrThrow();
        }
    }

    private static <T> T withoutConstructor(Class<T> type) throws ReflectiveOperationException {
        // By name, because javac warns on a direct use of Unsafe.
        Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
        Field field = unsafeType.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(
                unsafeType
                        .getMethod("allocateInstance", Class.class)
                        .invoke(field.get(null), type));
    }
}
