package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.BodyMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Who may own the body of an animal, and what the move control does with the owner's motion. */
class MoveOperationTest {
    private static final Vec3 UP = new Vec3(0, 0.5, 0);

    private FakeAnimal animal;
    private DinoMoveControl control;

    /** The height of a jump needs the server file. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(file);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    @AfterAll
    static void unload() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
    }

    /** A swimming Velociraptor: the climb-out and the jump are open to it. */
    @BeforeEach
    void makeAnimal() throws ReflectiveOperationException, IOException {
        this.animal = FakeAnimal.of("velociraptor");
        this.control = new DinoMoveControl(this.animal);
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
    void aJumpIsRefusedWhileAClimbOutRuns() {
        assertTrue(this.control.request(MoveOperation.CLIMB_OUT, move(UP)));
        assertFalse(this.control.request(MoveOperation.JUMP, move(Vec3.ZERO)));
        assertEquals(MoveOperation.CLIMB_OUT, this.control.moveOperation());
        this.control.chooseOperationMotion();
        assertEquals(UP, this.control.takeOperationMotion());

        this.control.end(MoveOperation.CLIMB_OUT);
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
        assertTrue(this.control.request(MoveOperation.JUMP, move(UP)));
    }

    @Test
    void endOfAnotherOperationKeepsTheRunningOne() {
        this.control.request(MoveOperation.CLIMB_OUT, move(UP));
        this.control.end(MoveOperation.JUMP);
        this.control.end(MoveOperation.NONE);
        assertEquals(MoveOperation.CLIMB_OUT, this.control.moveOperation());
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

        DinoMoveControl triceratops = new DinoMoveControl(FakeAnimal.of("triceratops"));
        assertFalse(triceratops.request(MoveOperation.JUMP, move(UP)));
        assertEquals(MoveOperation.NONE, triceratops.moveOperation());
        assertTrue(triceratops.request(MoveOperation.CLIMB_OUT, move(UP)));
    }

    @Test
    void aJumpIsOpenToADilophosaurusWithARaisedJumpGeneOnly()
            throws ReflectiveOperationException, IOException {
        FakeAnimal dilophosaurus = FakeAnimal.of("dilophosaurus");
        DinoMoveControl itsControl = new DinoMoveControl(dilophosaurus);
        assertFalse(itsControl.request(MoveOperation.JUMP, move(UP)));

        dilophosaurus.genes = jumpGenes(30, 1);
        assertTrue(itsControl.request(MoveOperation.JUMP, move(UP)));
    }

    /** The hatch rolls each gene up or down by at most 8 %, and a roll raises no gene. */
    @Test
    void theRollOfTheHatchChangesNoJump() throws ReflectiveOperationException, IOException {
        for (double roll : new double[] {0.92, 1, 1.08}) {
            assertRise(0, "dilophosaurus", jumpGenes(0, roll));
            assertRise(2, "velociraptor", jumpGenes(0, roll));
            assertRise(3.125, "dilophosaurus", jumpGenes(30, roll));
            assertRise(3.125, "velociraptor", jumpGenes(30, roll));
        }
    }

    private static void assertRise(double blocks, String species, GeneFactors genes)
            throws ReflectiveOperationException, IOException {
        FakeAnimal animal = FakeAnimal.of(species);
        animal.genes = genes;
        assertEquals(blocks, JumpRules.riseBlocks(animal), 1e-6, species + " with " + genes);
    }

    private static GeneFactors jumpGenes(double percent, double roll) {
        Genes.Gene jump = Genes.byName("jump");
        DinoData genome = new DinoData();
        genome.setGeneValue(jump, percent);
        CloneVariation none = CloneVariation.EMPTY;
        CloneVariation rolled =
                new CloneVariation(
                        Map.of(jump, roll),
                        none.sizeFactor(),
                        none.gender(),
                        none.riskBehaviour(),
                        none.randomGenePercents(),
                        none.layerColours());
        GeneTable.publishLoaded(Map.of());
        return GeneFactors.of(
                genome.withVariation(rolled),
                GeneTable.loaded(),
                EditGates.DEFAULTS,
                RiskCoefficients.DEFAULTS);
    }

    @Test
    void aRequestWithNoMoveLeavesNoOperation() {
        assertThrows(
                NullPointerException.class,
                () -> this.control.request(MoveOperation.CLIMB_OUT, null));
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
        assertTrue(this.control.request(MoveOperation.JUMP, move(UP)));
    }

    @Test
    void aPassengerGetsNoOperation() {
        this.animal.rides = true;
        assertFalse(this.control.request(MoveOperation.CLIMB_OUT, move(UP)));
        assertFalse(this.control.request(MoveOperation.JUMP, move(UP)));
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
        this.control.request(MoveOperation.CLIMB_OUT, move(UP));
        assertNull(this.control.takeOperationMotion());
        assertTrue(this.control.chooseOperationMotion());
        assertEquals(UP, this.control.takeOperationMotion());
        assertNull(this.control.takeOperationMotion());
        assertTrue(this.control.chooseOperationMotion());
        assertEquals(UP, this.control.takeOperationMotion());
    }

    @Test
    void aNullMotionEndsTheOperation() {
        this.control.request(MoveOperation.CLIMB_OUT, move(null));
        // The tick still belongs to the operation.
        assertTrue(this.control.chooseOperationMotion());
        assertEquals(MoveOperation.NONE, this.control.moveOperation());
        assertNull(this.control.takeOperationMotion());
        assertFalse(this.control.chooseOperationMotion());
    }

    @Test
    void theLookAfterTheMoveEndsTheOperation() {
        FixedMove move = move(UP);
        this.control.request(MoveOperation.CLIMB_OUT, move);
        this.control.afterOperationMove();
        assertEquals(MoveOperation.CLIMB_OUT, this.control.moveOperation());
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

    /**
     * An adult with no level: it only knows its species' file, its size, its genes, its water mode
     * and its seat.
     */
    private static final class FakeAnimal extends TriceratopsEntity {
        private SpeciesData species;
        private SynchedEntityData states;
        private GeneFactors genes;
        private Mode mode;
        private boolean rides;

        private FakeAnimal() {
            super(null, null);
        }

        static FakeAnimal of(String species) throws ReflectiveOperationException, IOException {
            FakeAnimal animal = withoutConstructor(FakeAnimal.class);
            animal.species = shippedFile(species);
            animal.states = BareDinosaur.make().getEntityData();
            animal.genes = GeneFactors.NEUTRAL;
            animal.mode = Mode.SWIM;
            animal.setDeltaMovement(Vec3.ZERO);
            return animal;
        }

        @Override
        public SpeciesData getSpeciesData() {
            return this.species;
        }

        @Override
        public SynchedEntityData getEntityData() {
            return this.states;
        }

        @Override
        public GeneFactors geneFactors() {
            return this.genes;
        }

        @Override
        public Mode waterMode() {
            return this.mode;
        }

        @Override
        public Vec3 position() {
            return Vec3.ZERO;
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
