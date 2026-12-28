package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.TyreMark;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.client.Camera;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which wheels mark the ground, and how the squares of a mark follow each other. */
class TyreMarkRuleTest {
    private static final double CLOSE = 1.0E-4;

    private static Map<TagKey<Block>, List<Holder<Block>>> tagsBefore = Map.of();

    /** Binds the kinds of ground, because a unit test loads no data pack. */
    @BeforeAll
    static void bindTheGround() {
        TestBootstrap.ensure();
        tagsBefore =
                BuiltInRegistries.BLOCK
                        .getTags()
                        .collect(
                                Collectors.toMap(
                                        HolderSet.Named::key, tag -> tag.stream().toList()));
        var tags = new HashMap<>(tagsBefore);
        tags.put(
                VehicleInit.GROUND_SAND,
                List.of(
                        holder(Blocks.SAND),
                        holder(Blocks.RED_SAND),
                        holder(Blocks.SOUL_SAND),
                        holder(Blocks.SNOW),
                        holder(Blocks.SNOW_BLOCK)));
        List<Holder<Block>> mud = List.of(holder(Blocks.MUD), holder(Blocks.MUDDY_MANGROVE_ROOTS));
        tags.put(BlockTags.MUD, mud);
        tags.put(
                VehicleInit.GROUND_MUD,
                List.of(mud.getFirst(), mud.getLast(), holder(Blocks.CLAY)));
        tags.put(VehicleInit.GROUND_ROAD, List.of(holder(Blocks.STONE), holder(Blocks.OAK_PLANKS)));
        tags.put(VehicleInit.GROUND_DIRT, List.of(holder(Blocks.DIRT), holder(Blocks.MUD)));
        bindTags(tags);
    }

    @AfterAll
    static void putTheTagsBack() {
        bindTags(tagsBefore);
    }

    private static Holder<Block> holder(Block block) {
        return BuiltInRegistries.BLOCK.wrapAsHolder(block);
    }

    private static void bindTags(Map<TagKey<Block>, List<Holder<Block>>> tags) {
        BuiltInRegistries.BLOCK
                .prepareTagReload(new TagLoader.LoadResult<>(Registries.BLOCK, tags))
                .apply();
    }

    @Test
    void aHardBrakeMarksEveryWheelAndTheHandbrakeOnlyTheRearWheels() {
        int hardBrake = CarModel.BRAKING | CarModel.HARD_BRAKE;
        assertTrue(TyreMarkRule.marks(hardBrake, true));
        assertTrue(TyreMarkRule.marks(hardBrake, false));
        int[] rearOnly = {
            CarModel.BRAKING | CarModel.WHEELS_LOCKED,
            CarModel.DRIFT_LEFT,
            CarModel.DRIFT_RIGHT,
            CarModel.BURNOUT
        };
        for (int flags : rearOnly) {
            assertTrue(TyreMarkRule.marks(flags, true), "bits " + flags);
            assertFalse(TyreMarkRule.marks(flags, false), "bits " + flags);
        }
    }

    @Test
    void brakingBelowTheHardBrakeLeavesNoMark() {
        assertFalse(TyreMarkRule.marks(CarModel.BRAKING, true));
        assertFalse(TyreMarkRule.marks(CarModel.BRAKING, false));
        assertFalse(TyreMarkRule.marks(CarModel.GAS | CarModel.BOOST, true));
    }

    @Test
    void aCarInTheAirLeavesNoMark() {
        assertFalse(TyreMarkRule.marks(CarModel.HARD_BRAKE | CarModel.AIR, true));
        assertFalse(TyreMarkRule.marks(CarModel.DRIFT_LEFT | CarModel.AIR, true));
    }

    /** The four causes of a mark, as on a road: a brake locks every wheel, the rest the rear. */
    @Test
    void sandAndMudTakeAMarkFromAHardBrakeADriftAndABurnout() {
        int hardBrake = CarModel.BRAKING | CarModel.HARD_BRAKE;
        int handbrake = CarModel.BRAKING | CarModel.WHEELS_LOCKED;
        for (GroundKind ground : List.of(GroundKind.SAND, GroundKind.MUD)) {
            for (int flags :
                    new int[] {hardBrake, handbrake, CarModel.DRIFT_LEFT, CarModel.BURNOUT}) {
                List<TestDrive.Mark> marks = marksOn(ground, flags);
                assertFalse(marks.isEmpty(), ground + ", bits " + flags);
                assertEquals(marksOn(GroundKind.ROAD, flags), marks, ground + ", bits " + flags);
            }
        }
    }

    @Test
    void iceTakesNone() {
        int all = CarModel.HARD_BRAKE | CarModel.DRIFT_LEFT | CarModel.BURNOUT;
        assertTrue(marksOn(GroundKind.ICE, all).isEmpty());
    }

    @Test
    void aCarThatOnlyRollsOnSandLeavesNone() {
        for (int flags : new int[] {0, CarModel.GAS, CarModel.GAS | CarModel.BOOST}) {
            assertTrue(marksOn(GroundKind.SAND, flags).isEmpty(), "bits " + flags);
        }
        assertTrue(marksOn(GroundKind.MUD, CarModel.BRAKING).isEmpty(), "a gentle brake");
    }

    /** Returns the marks of a Jeep that goes 10 blocks. */
    private static List<TestDrive.Mark> marksOn(GroundKind ground, int flags) {
        TestDrive drive = new TestDrive(VehicleKind.JEEP, -90.0F);
        drive.floor.ground = ground;
        drive.tick.flags = flags;
        drive.go(1.0, 10);
        return drive.marks;
    }

    @Test
    void aMarkOnSandHasTheColourOfItsBlockAndOneOnSnowIsNotSandColoured() {
        // 60 % of the colours on a map: 247 233 163, 216 127 51 and 255 255 255.
        assertEquals(0x948B61, colourOn(Blocks.SAND.defaultBlockState()));
        assertEquals(0x814C1E, colourOn(Blocks.RED_SAND.defaultBlockState()));
        assertEquals(0x999999, colourOn(Blocks.SNOW_BLOCK.defaultBlockState()));
    }

    /**
     * A new mark at its strongest pixel, 80 % of its colour over the picture of the block, has
     * about 70 to 75 % of the light of that picture. The colour of mud on a map is much lighter
     * than its picture.
     */
    @Test
    void aMarkIsDarkerThanThePictureOfItsBlockByAboutAQuarter() throws IOException {
        Map<Block, String> pictures =
                Map.of(
                        Blocks.SAND, "sand",
                        Blocks.RED_SAND, "red_sand",
                        Blocks.SOUL_SAND, "soul_sand",
                        Blocks.SNOW_BLOCK, "snow",
                        Blocks.CLAY, "clay",
                        Blocks.MUD, "mud",
                        Blocks.MUDDY_MANGROVE_ROOTS, "muddy_mangrove_roots_top");
        for (Map.Entry<Block, String> entry : pictures.entrySet()) {
            double ground = lightOfPicture(entry.getValue());
            double mark = light(colourOn(entry.getKey().defaultBlockState()));
            double share = (0.8 * mark + 0.2 * ground) / ground;
            assertTrue(share > 0.65 && share < 0.8, entry.getValue() + ": " + share);
        }
    }

    /** Returns the mean light of a picture of the game, 0 to 255. */
    private static double lightOfPicture(String name) throws IOException {
        String path = "/assets/minecraft/textures/block/" + name + ".png";
        BufferedImage picture;
        try (InputStream file = TyreMarkRuleTest.class.getResourceAsStream(path)) {
            picture = ImageIO.read(Objects.requireNonNull(file, path));
        }
        double sum = 0.0;
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                sum += light(picture.getRGB(x, y));
            }
        }
        return sum / (picture.getWidth() * picture.getHeight());
    }

    private static double light(int rgb) {
        return 0.299 * ARGB.red(rgb) + 0.587 * ARGB.green(rgb) + 0.114 * ARGB.blue(rgb);
    }

    @Test
    void aMarkOnRoadIsAsBefore() {
        for (Block block :
                List.of(Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.OAK_PLANKS)) {
            assertEquals(0xFFFFFF, colourOn(block.defaultBlockState()), "its picture is black");
        }
    }

    /** Returns the colour with which a mark on a block shows its picture. */
    private static int colourOn(BlockState block) {
        TestMark mark = TestMark.on(64.0);
        mark.blocks.put(5, 63, 0, block);
        boolean isWhitePicture = mark.takeColour(mark.blocks);
        SmokeRuleTest.Quad quad = mark.draw(0.0F);
        assertEquals(isWhitePicture, quad.rgb() != 0xFFFFFF);
        assertEquals(0.8, quad.opacity(), 0.005);
        return quad.rgb();
    }

    /** A car sinks into snow and mud, but its marks must not lie inside the block. */
    @Test
    void aMarkOnMudAndOnThinSnowLiesOnWhatAPlayerSees() {
        BlockState snow = Blocks.SNOW.defaultBlockState();
        assertMarkTop(64.0, 64.0, Blocks.SAND.defaultBlockState(), null);
        assertMarkTop(63.875, 64.0, Blocks.MUD.defaultBlockState(), null);
        assertMarkTop(64.0, 64.125, Blocks.GRASS_BLOCK.defaultBlockState(), snow);
        BlockState carpet = Blocks.CARPET.pick(DyeColor.RED).defaultBlockState();
        assertMarkTop(64.0625, 64.0625, Blocks.SAND.defaultBlockState(), carpet);
    }

    private static void assertMarkTop(
            double wheel, double mark, BlockState block, @Nullable BlockState above) {
        TestMark square = TestMark.on(mark);
        square.blocks.put(5, 63, 0, block);
        if (above != null) {
            square.blocks.put(5, 64, 0, above);
        }
        EffectState.Ground ground = square.blocks.ground();
        assertTrue(ground.find(5.6, wheel, 0.3));
        assertEquals(wheel, ground.top, CLOSE);
        assertEquals(mark, ground.markTop(), CLOSE);
        assertTrue(square.hasGround(), "it stays there");
    }

    @Test
    void aPieceOfOnePointFourBlocksOfTheJeepIsThreeSquaresAndTheNextPieceGoesOnAtTheSamePhase() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(Tread.JEEP, 0.0, 0.0);
        // One print is 0.919 long, so a square is 0.4595. The car goes to +x, which is yaw −90.
        assertSquare(trail, 1.4, 0.2298, 0.0F);
        assertSquare(trail, 1.4, 0.6893, 0.5F);
        assertSquare(trail, 1.4, 1.1488, 0.0F);
        assertFalse(trail.next(Tread.JEEP, 1.4, 0.0));

        trail.start(Tread.JEEP, 1.4, 0.0);
        assertSquare(trail, 2.8, 1.6083, 0.5F);
        assertSquare(trail, 2.8, 2.0678, 0.0F);
        assertSquare(trail, 2.8, 2.5273, 0.5F);
        assertFalse(trail.next(Tread.JEEP, 2.8, 0.0));
    }

    private static void assertSquare(
            TyreMarkRule.Trail trail, double wheelX, double middle, float print) {
        assertTrue(trail.next(Tread.JEEP, wheelX, 0.0));
        assertEquals(middle, trail.middleX(), CLOSE);
        assertEquals(0.0, trail.middleZ(), CLOSE);
        assertEquals(-90.0F, trail.yaw(), CLOSE);
        assertEquals(print, trail.printStart(), CLOSE);
        assertEquals(print + 0.5F, trail.printEnd(), CLOSE);
    }

    @Test
    void aSquareOfTheTruckShowsAWholePrint() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(Tread.TRUCK, 0.0, 0.0);
        for (int square = 0; square < 3; square++) {
            assertTrue(trail.next(Tread.TRUCK, 0.0, 1.7));
            assertEquals(0.2813 + 0.5625 * square, trail.middleZ(), CLOSE);
            assertEquals(0.0F, trail.yaw(), CLOSE);
            assertEquals(0.0F, trail.printStart());
            assertEquals(1.0F, trail.printEnd());
        }
        assertFalse(trail.next(Tread.TRUCK, 0.0, 1.7));
    }

    @Test
    void aMarkThatHasEndedBeginsAnewAtTheWheel() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(Tread.TRUCK, 0.0, 0.0);
        assertFalse(trail.next(Tread.TRUCK, 0.4, 0.0));
        trail.stop();
        trail.start(Tread.TRUCK, 10.0, 0.0);
        assertTrue(trail.next(Tread.TRUCK, 10.6, 0.0));
        assertEquals(10.2813, trail.middleX(), CLOSE);
    }

    /** The driver's car is set back or teleported, and its rear wheels still spin there. */
    @Test
    void aMarkDoesNotRunToAPlaceWhereTheCarWasSet() {
        for (double away : new double[] {1.2, 8.0, 500.0, 1.0E6}) {
            TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
            trail.start(Tread.TRUCK, 0.0, 0.0);
            assertTrue(trail.next(Tread.TRUCK, 0.6, 0.0));
            // The mark ends at 0.5625.
            trail.start(Tread.TRUCK, 0.6 + away, 0.0);
            assertFalse(trail.next(Tread.TRUCK, 0.6 + away, 0.0), "blocks " + away);
            assertTrue(trail.next(Tread.TRUCK, 1.2 + away, 0.0));
            assertEquals(0.8813 + away, trail.middleX(), CLOSE);
        }
    }

    @Test
    void theSquaresOfACurveTouchEachOther() {
        TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        trail.start(Tread.JEEP, 10.0, 0.0);
        double endX = 10.0;
        double endZ = 0.0;
        for (int tick = 1; tick <= 30; tick++) {
            double angle = 0.12 * tick;
            double x = 10.0 * Math.cos(angle);
            double z = 10.0 * Math.sin(angle);
            while (trail.next(Tread.JEEP, x, z)) {
                double yaw = Math.toRadians(trail.yaw());
                double halfX = -Math.sin(yaw) * 0.4595 / 2.0;
                double halfZ = Math.cos(yaw) * 0.4595 / 2.0;
                assertEquals(endX, trail.middleX() - halfX, CLOSE);
                assertEquals(endZ, trail.middleZ() - halfZ, CLOSE);
                endX = trail.middleX() + halfX;
                endZ = trail.middleZ() + halfZ;
                assertEquals(10.0, Math.hypot(endX, endZ), 0.08, "on the way of the wheel");
            }
        }
    }

    @Test
    void aMarkIsAsWideAsTheTyre() {
        assertEquals(Tread.JEEP, TyreMarkRule.tread(VehicleKind.JEEP));
        assertEquals(Tread.TRUCK, TyreMarkRule.tread(VehicleKind.TRUCK));
        assertEquals(0.467, new TestMark(Tread.JEEP, 0.0F).draw(0.0F).width(), CLOSE);
        assertEquals(0.5625, new TestMark(Tread.TRUCK, 0.0F).draw(0.0F).width(), CLOSE);
    }

    @Test
    void aMarkShowsForTenSecondsAndLiesStill() {
        TestMark mark = new TestMark(Tread.TRUCK, 0.0F);
        mark.bornAt(0.25);
        SmokeRuleTest.Frame early = new SmokeRuleTest.Frame();
        mark.extract(early, new Camera(), 0.2F);
        assertTrue(early.quads.isEmpty(), "the wheel is still on it");
        assertEquals(0.8, mark.draw(0.25F).opacity(), 0.005);
        for (int tick = 0; tick < 100; tick++) {
            mark.tick();
        }
        assertEquals(0.45, mark.draw(0.25F).opacity(), 0.005);
        assertEquals(5.5, mark.draw(0.25F).x(), CLOSE);
        for (int tick = 0; tick < 98; tick++) {
            mark.tick();
        }
        // The game draws no pixel with less than 10 % opacity.
        assertTrue(mark.draw(0.25F).opacity() > 0.1);
        for (int tick = 0; tick < 3; tick++) {
            assertTrue(mark.isAlive());
            mark.tick();
        }
        assertFalse(mark.isAlive());
    }

    // ---- The block under a mark ----

    @Test
    void aMarkGoesWithinTenTicksAfterItsBlock() {
        List<TestMark> marks = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            marks.add(new TestMark(Tread.JEEP, 0.0F));
        }
        for (int tick = 0; tick < 50; tick++) {
            marks.forEach(TestMark::tick);
        }
        assertTrue(marks.stream().allMatch(TestMark::isAlive), "on its block a mark stays");

        marks.forEach(mark -> mark.blocks.put(5, 63, 0, Blocks.AIR.defaultBlockState()));
        for (int tick = 0; tick < 10; tick++) {
            long alive = marks.stream().filter(TestMark::isAlive).count();
            marks.stream().filter(TestMark::isAlive).forEach(TestMark::tick);
            long gone = alive - marks.stream().filter(TestMark::isAlive).count();
            // Each tick a tenth of all marks looks: about 20 of 200.
            assertTrue(gone > 0 && gone < 60, "tick " + tick + ": " + gone);
        }
        assertTrue(marks.stream().noneMatch(TestMark::isAlive));
    }

    @Test
    void aMarkStaysOnWhateverHoldsItAndGoesWhenThatSinks() {
        TestMark onCarpet = TestMark.on(64.0625);
        onCarpet.blocks.put(5, 64, 0, Blocks.CARPET.pick(DyeColor.RED).defaultBlockState());
        assertTrue(onCarpet.hasGround());

        // A spade makes a path of the grass, which is 1/16 of a block lower.
        TestMark onGrass = TestMark.on(64.0);
        assertTrue(onGrass.hasGround());
        onGrass.blocks.put(5, 63, 0, Blocks.DIRT_PATH.defaultBlockState());
        assertFalse(onGrass.hasGround());

        // The upper half of the stairs is in the east.
        BlockState stairs =
                Blocks.STONE_STAIRS
                        .defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        TestMark onStairs = TestMark.on(65.0);
        onStairs.blocks.put(5, 64, 0, stairs);
        assertTrue(onStairs.hasGround());
        onStairs.blocks.put(
                5, 64, 0, stairs.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        assertFalse(onStairs.hasGround());
    }

    /** The game draws the upper side of a picture at +y, its right side at +x, its face at +z. */
    @Test
    void aMarkLiesFlatWithTheUpperSideOfItsPictureAhead() {
        for (float yaw : new float[] {0.0F, 90.0F, 37.0F}) {
            Vector3f face = TyreMarkParticle.turnTo(yaw).transform(new Vector3f(0, 0, 1));
            assertVector(0.0, 1.0, 0.0, face);
        }
        // Yaw 0 looks to +z, and 90 to −x.
        assertVector(0, 0, 1, TyreMarkParticle.turnTo(0.0F).transform(new Vector3f(0, 1, 0)));
        assertVector(-1, 0, 0, TyreMarkParticle.turnTo(90.0F).transform(new Vector3f(0, 1, 0)));
    }

    private static void assertVector(double x, double y, double z, Vector3f actual) {
        assertEquals(x, actual.x, CLOSE);
        assertEquals(y, actual.y, CLOSE);
        assertEquals(z, actual.z, CLOSE);
    }

    /** A mark on a block of stone, with no level and no picture. */
    static final class TestMark extends TyreMarkParticle {
        final EffectStateTest.Columns blocks = new EffectStateTest.Columns();

        TestMark(Tread tread, float yaw) {
            this(new TyreMark(tread, yaw, 0.0F, 1.0F), 5.5, 64.013, 0.5);
        }

        TestMark(TyreMark options, double x, double y, double z) {
            super(null, x, y, z, options, null);
            blocks.put(5, 63, 0, Blocks.STONE.defaultBlockState());
        }

        /** Returns a mark on ground of a height, in the north-east quarter of the block. */
        static TestMark on(double height) {
            TyreMark options = new TyreMark(Tread.JEEP, 0.0F, 0.0F, 1.0F);
            return new TestMark(options, 5.6, height + 0.013, 0.3);
        }

        boolean hasGround() {
            return hasGround(null);
        }

        @Override
        boolean hasGround(BlockGetter level) {
            return super.hasGround(blocks);
        }

        @Override
        protected int getLightCoords(float partialTick) {
            return 0;
        }

        @Override
        protected float getU0() {
            return 0.0F;
        }

        @Override
        protected float getU1() {
            return 1.0F;
        }

        @Override
        protected float getV0() {
            return 0.0F;
        }

        @Override
        protected float getV1() {
            return 1.0F;
        }

        SmokeRuleTest.Quad draw(float partialTick) {
            SmokeRuleTest.Frame frame = new SmokeRuleTest.Frame();
            extract(frame, new Camera(), partialTick);
            assertEquals(1, frame.quads.size());
            return frame.quads.getFirst();
        }
    }
}
