package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The light on the body of a Brachiosaurus, whose eyes are 10 blocks above its feet. */
class TallLightTest {
    private static final int X = -7;
    private static final int Z = 12;
    private static final int FEET = 64;
    private static final int MIDDLE = 69;
    private static final int HEAD = 74;

    private final LitLevel level = LitLevel.make();
    private final BareDinosaur animal = BareDinosaur.make();

    TallLightTest() {
        this.animal.level = this.level;
        // On a slab, so the middle is not half way between two whole numbers.
        this.animal.standAt(-6.25, 64.5, 12.75);
        this.animal.lookFrom(10);
    }

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @Test
    void theBrightestOfFeetMiddleAndHeadLightsTheAnimal() {
        light(LightLayer.SKY, 15, 9, 0);
        light(LightLayer.BLOCK, 0, 3, 11);
        assertEquals(15, TallLight.skyLight(this.animal));
        assertEquals(11, TallLight.blockLight(this.animal));

        light(LightLayer.SKY, 0, 13, 4);
        light(LightLayer.BLOCK, 2, 14, 1);
        assertEquals(13, TallLight.skyLight(this.animal));
        assertEquals(14, TallLight.blockLight(this.animal));

        light(LightLayer.SKY, 0, 0, 12);
        light(LightLayer.BLOCK, 7, 0, 0);
        assertEquals(12, TallLight.skyLight(this.animal));
        assertEquals(7, TallLight.blockLight(this.animal));
    }

    @Test
    void inADarkCaveAllThreeAreDark() {
        light(LightLayer.SKY, 0, 0, 0);
        light(LightLayer.BLOCK, 0, 0, 0);

        assertEquals(0, TallLight.skyLight(this.animal));
        assertEquals(0, TallLight.blockLight(this.animal));
    }

    /** What the eyes that shine ask for: the light at the head alone, unless it is in a block. */
    @Test
    void theLightAtTheHeadCountsTheOthersOnlyInASolidBlock() {
        this.level.lightNow(FEET, 12);
        this.level.lightNow(MIDDLE, 9);
        this.level.lightNow(HEAD, 2);

        assertEquals(2, TallLight.atHead(this.animal));

        this.level.atHead = Blocks.STONE.defaultBlockState();
        assertEquals(12, TallLight.atHead(this.animal));
    }

    private void light(LightLayer layer, int feet, int middle, int head) {
        this.level.lights.put(layer, Map.of(FEET, feet, MIDDLE, middle, HEAD, head));
    }

    /** A level with light in three blocks of one column. Any other question fails the test. */
    private static final class LitLevel extends ClientLevel {
        private Map<LightLayer, Map<Integer, Integer>> lights;
        private Map<Integer, Integer> lightsNow;
        private BlockState atHead;

        private LitLevel() {
            super(null, null, null, null, 0, 0, null, false, 0, 0);
        }

        private static LitLevel make() {
            LitLevel level = BareDinosaur.withoutConstructor(LitLevel.class);
            level.lights = new HashMap<>();
            level.lightsNow = new HashMap<>();
            level.atHead = Blocks.AIR.defaultBlockState();
            return level;
        }

        private void lightNow(int y, int light) {
            this.lightsNow.put(y, light);
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return at(pos, this.lights.get(layer));
        }

        @Override
        public int getMaxLocalRawBrightness(BlockPos pos) {
            return at(pos, this.lightsNow);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            assertEquals(new BlockPos(X, HEAD, Z), pos.immutable());
            return this.atHead;
        }

        private static int at(BlockPos pos, Map<Integer, Integer> column) {
            assertEquals(X, pos.getX());
            assertEquals(Z, pos.getZ());
            Integer light = column.get(pos.getY());
            return Objects.requireNonNull(light, () -> "asked at the height " + pos.getY());
        }
    }
}
