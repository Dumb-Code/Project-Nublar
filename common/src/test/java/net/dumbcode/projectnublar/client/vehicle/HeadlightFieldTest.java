package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The real light of the headlights in a small world with the game's own light engine: it is there
 * where a car wants it, and nothing of it stays when no car wants it, whatever the server sends.
 *
 * <p>The road is stone with its top at 64. A Jeep at (8.5, 64, 0.5) that looks to the south has its
 * cells at z 7, 13 and 19, one block over the road.
 */
class HeadlightFieldTest {
    private static final BlockPos NEAR = new BlockPos(8, 65, 7);
    private static final BlockPos MIDDLE = new BlockPos(8, 65, 13);
    private static final BlockPos FAR = new BlockPos(8, 65, 19);

    private final BlockState air = Blocks.AIR.defaultBlockState();
    private final BlockState stone = Blocks.STONE.defaultBlockState();
    private final HeadlightField field = new HeadlightField();
    private final LightWorld world = road();

    /** The world as the server has it: the same blocks and no light of a car. */
    private final LightWorld server = road();

    private boolean realLight = true;
    private boolean softLight;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static LightWorld road() {
        LightWorld world = new LightWorld();
        world.fill(-24, 60, -24, 40, 63, 56);
        return world;
    }

    @BeforeEach
    void forgetTheRoadWorks() {
        world.writes = 0;
        world.dirtySections.clear();
    }

    @Test
    void theRoadAheadIsLitAndDarkAgainBehindTheCar() {
        drive(1, 0.5);
        assertEquals(Set.of(NEAR, MIDDLE, FAR), world.lightBlocks());
        // 14 at the cell, one less for each block of the way.
        assertEquals(14, world.light(NEAR));
        assertEquals(13, world.light(NEAR.below()));
        // Ten blocks ahead of the lamps, on the road.
        assertEquals(12, world.light(new BlockPos(8, 64, 13)));

        for (int tick = 1; tick <= 20; tick++) {
            drive(1, 0.5 + 1.4 * tick);
        }
        assertEquals(3, world.lightBlocks().size());
        assertEquals(0, world.light(NEAR), "28 blocks later");
        assertEquals(0, world.light(new BlockPos(8, 64, 13)));
        everythingIsDarkOnceTheCarIsGone();
    }

    @Test
    void twoCarsOnOneCellShareItAtTheHigherLevel() {
        // The first cell of car 2 is the third one of car 1.
        note(1, 0.5);
        note(2, 12.5);
        step();
        assertEquals(light(14), world.block(FAR));
        assertEquals(5, world.lightBlocks().size());

        // The nearer car turns off: the cell goes on with what the other one wants.
        drive(1, 0.5);
        assertEquals(light(11), world.block(FAR));
        assertEquals(11, world.light(FAR));
        note(1, 0.5);
        note(2, 12.5);
        step();
        assertEquals(14, world.light(FAR));
        everythingIsDarkOnceTheCarIsGone();
    }

    @Test
    void theCellStaysUntilTheLastCarLeavesIt() {
        note(1, 0.5);
        note(2, 0.5);
        step();
        int writes = world.writes;
        drive(2, 0.5);
        assertEquals(light(14), world.block(NEAR));
        assertEquals(writes, world.writes, "nobody touches a cell that stays");
        step();
        assertEquals(air, world.block(NEAR));
    }

    @Test
    void aCellThatTheServerReplacedIsGivenUpWithNoWrite() {
        drive(1, 0.5);
        int writes = world.writes;
        world.serverPuts(FAR, stone);
        // The car is gone in the same moment, so the field wants no cell in its place.
        step();
        assertEquals(stone, world.block(FAR));
        assertEquals(writes + 2, world.writes, "the two other cells went back to air");
        for (int tick = 0; tick < 20; tick++) {
            step();
        }
        assertEquals(stone, world.block(FAR));
        assertEquals(writes + 2, world.writes);
    }

    @Test
    void aLightBlockThatTheServerPutsIntoACellIsNotTheModsOwn() {
        drive(1, 0.5);
        BlockState servers = light(12);
        world.serverPuts(NEAR, servers);
        server.serverPuts(NEAR, servers);
        drive(1, 0.5);
        assertEquals(light(14), world.block(NEAR.above()), "the cell stands over it now");
        step();
        assertEquals(servers, world.block(NEAR));
        assertTheWorldHasTheServersLight("the car is gone");
    }

    @Test
    void aLightBlockOfTheServerThatIsAsBrightAsTheCellStays() {
        drive(1, 0.5);
        serverPuts(NEAR, light(14));
        drive(1, 0.5);
        assertEquals(light(14), world.block(NEAR.above()), "the cell stands over it now");
        step();
        assertEquals(Set.of(NEAR), world.lightBlocks());
        assertTheWorldHasTheServersLight("the car is gone");
        for (int tick = 0; tick < 20; tick++) {
            step();
        }
        assertEquals(light(14), world.block(NEAR));
    }

    /** The car has had two levels there, and the server puts a block there twice. */
    @Test
    void aLightBlockOfTheServerStaysWhereACellOfItsLevelHasBeen() {
        for (int level : new int[] {10, 14}) {
            softLight = true;
            drive(1, 0.5);
            assertEquals(light(10), world.block(NEAR));
            softLight = false;
            drive(1, 0.5);
            assertEquals(light(14), world.block(NEAR));

            serverPuts(NEAR, stone);
            for (int tick = 0; tick < 40; tick++) {
                step();
            }
            serverPuts(NEAR, light(level));
            step();
            assertEquals(light(level), world.block(NEAR));
            assertTheWorldHasTheServersLight("a light block of level " + level);
            serverPuts(NEAR, air);
            step();
        }
    }

    @Test
    void aLightBlockInAChunkThatTheServerSendsAgainStays() {
        drive(1, 0.5);
        server.serverPuts(NEAR, light(14));
        world.serverSendsChunk(0, 0, server);
        field.giveUpChunk(world.getLevel(), 0, 0);
        step();
        world.serverSendsChunkLight(0, 0, server);
        step();
        assertEquals(Set.of(NEAR), world.lightBlocks());
        assertTheWorldHasTheServersLight("the chunk is new and the car is gone");
    }

    @Test
    void aCellIsNeverLaidIntoABlockThatIsNotAir() {
        world.serverPuts(NEAR, Blocks.WATER.defaultBlockState());
        world.serverPuts(MIDDLE, Blocks.SHORT_GRASS.defaultBlockState());
        for (int up = 0; up <= 2; up++) {
            world.serverPuts(FAR.above(up), Blocks.LIGHT.defaultBlockState());
        }
        drive(1, 0.5);
        assertEquals(Blocks.WATER.defaultBlockState(), world.block(NEAR));
        assertEquals(light(14), world.block(NEAR.above()));
        assertEquals(Blocks.SHORT_GRASS.defaultBlockState(), world.block(MIDDLE));
        assertEquals(light(13), world.block(MIDDLE.above()));
        // A light block that the server has put there is not the mod's own.
        step();
        for (int up = 0; up <= 2; up++) {
            assertEquals(Blocks.LIGHT.defaultBlockState(), world.block(FAR.above(up)));
        }
        assertEquals(air, world.block(NEAR.above()));
    }

    @Test
    void aCellThatNoCarWantsGoesBackToAir() {
        BlockState caveAir = Blocks.CAVE_AIR.defaultBlockState();
        world.serverPuts(NEAR, caveAir);
        drive(1, 0.5);
        assertEquals(light(14), world.block(NEAR));
        drive(1, 2.5);
        assertEquals(caveAir, world.block(NEAR), "the kind of air that was there");
        assertEquals(air, world.block(MIDDLE));
        everythingIsDarkOnceTheCarIsGone();
    }

    @Test
    void theSwitchInTheSettingsPutsTheRealLightOut() {
        drive(1, 0.5);
        realLight = false;
        drive(1, 0.5);
        assertEquals(Set.of(), world.lightBlocks());
        assertTheWorldHasTheServersLight("off");
    }

    @Test
    void theSoftLightMakesTheCellsWeaker() {
        softLight = true;
        drive(1, 0.5);
        assertEquals(light(10), world.block(NEAR));
        assertEquals(light(10), world.block(MIDDLE));
        assertEquals(light(9), world.block(FAR));
        softLight = false;
        drive(1, 0.5);
        assertEquals(light(14), world.block(NEAR));
        everythingIsDarkOnceTheCarIsGone();
    }

    @Test
    void anotherLevelObjectForgetsEveryCellWithNoWrite() {
        drive(1, 0.5);
        int writes = world.writes;
        LightWorld other = road();
        other.writes = 0;
        // The new level has light blocks of its own at the same places.
        other.serverPuts(NEAR, light(14));
        field.step(other, other, 4, true, false);
        assertEquals(writes, world.writes, "the old level");
        assertEquals(0, other.writes, "the new level");
        assertEquals(light(14), other.block(NEAR));
    }

    @Test
    void whoLeavesTheGameTakesNoCellAlong() {
        drive(1, 0.5);
        int writes = world.writes;
        field.leave();
        assertFalse(field.isRanked(1));
        // The same level again, as if the player had come back to it: these cells are not the
        // field's own any more.
        step();
        assertEquals(writes, world.writes);
    }

    @Test
    void aCellOverwrittenWithAirIsSetAgainWithinSixTicks() {
        drive(1, 0.5);
        world.serverPuts(MIDDLE, air);
        int ticks = 0;
        while (world.light(MIDDLE.below()) < 12) {
            drive(1, 0.5);
            ticks++;
            assertTrue(ticks <= 6, "still dark after " + ticks + " ticks");
        }
        assertEquals(light(13), world.block(MIDDLE));
        everythingIsDarkOnceTheCarIsGone();
    }

    @Test
    void aCellWhoseLightBesideItWasWipedShinesAgain() {
        // The first cell stands in the section of z 0 to 15, the light goes on into the next one.
        // First the section of the cell gets the light of the server, then the one beside it.
        for (SectionPos wiped : new SectionPos[] {SectionPos.of(MIDDLE), SectionPos.of(FAR)}) {
            for (int tick = 0; tick < 3; tick++) {
                drive(1, 0.5);
            }
            int writes = world.writes;
            world.serverSendsLight(wiped, server);
            BlockPos dark = wiped.equals(SectionPos.of(FAR)) ? FAR.north(3) : MIDDLE.north();
            assertEquals(0, world.light(dark), "the server knows no headlights");
            for (int tick = 0; tick < 6; tick++) {
                drive(1, 0.5);
            }
            assertTrue(world.light(dark) >= 10, "light after six ticks: " + world.light(dark));
            assertEquals(writes, world.writes, "the light blocks stay");
            assertEquals(Set.of(NEAR, MIDDLE, FAR), world.lightBlocks());
        }
        everythingIsDarkOnceTheCarIsGone();
    }

    /** The last cell stands in the corner of its section: its light goes round to a fourth one. */
    @Test
    void lightInASectionAtACornerComesBackAfterTheServerHasWipedIt() {
        softLight = true;
        BlockPos roundTheCorner = new BlockPos(16, 65, 16);
        driveAt(15.5, -3.5);
        assertEquals(light(9), world.block(new BlockPos(15, 65, 15)));
        assertEquals(7, world.light(roundTheCorner));

        world.serverSendsLight(SectionPos.of(1, 4, 1), server);
        assertEquals(0, world.light(roundTheCorner), "the server knows no headlights");
        for (int tick = 0; tick < 6; tick++) {
            driveAt(15.5, -3.5);
        }
        assertEquals(7, world.light(roundTheCorner));
        everythingIsDarkOnceTheCarIsGone();
    }

    /** No straight line goes from a cell to the wiped section: the wall stands between them. */
    @Test
    void lightThatWentRoundAWallComesBackAfterTheServerHasWipedIt() {
        world.fill(-1, 64, 0, -1, 79, 15);
        server.fill(-1, 64, 0, -1, 79, 15);
        BlockPos behindTheWall = new BlockPos(-2, 65, 0);
        driveAt(1.5, -5.5);
        // From the cell at (1, 65, 1) it is six blocks round the north end of the wall.
        assertEquals(8, world.light(behindTheWall));

        world.serverSendsLight(SectionPos.of(-1, 4, 0), server);
        assertEquals(0, world.light(behindTheWall), "the server knows no headlights");
        for (int tick = 0; tick < 6; tick++) {
            driveAt(1.5, -5.5);
        }
        assertEquals(8, world.light(behindTheWall));
        everythingIsDarkOnceTheCarIsGone();
    }

    /**
     * The straight lines from the cells are all in order here: the light behind the wall came round
     * its end, and there the server has wiped it.
     */
    @Test
    void lightThatWentRoundAWallThroughAWipedSectionGoesOutToo() {
        // The wall is at x -1, from z 0 to 15. The light goes round its north end.
        world.fill(-1, 64, 0, -1, 79, 15);
        server.fill(-1, 64, 0, -1, 79, 15);
        LightCellsTest.note(field, 1, VehicleSpec.JEEP, 1.5, 64.0, -5.5, 0.0F);
        step();
        BlockPos behindTheWall = new BlockPos(-2, 65, 0);
        assertTrue(world.light(behindTheWall) > 0, "the light comes round the wall");

        world.serverSendsLight(SectionPos.of(-1, 4, -1), server);
        assertTrue(world.light(behindTheWall) > 0, "and stays with no way back to its cell");
        everythingIsDarkOnceTheCarIsGone();
    }

    /** As above, with a torch under a slab right below that light: it lights nothing above it. */
    @Test
    void aTorchUnderASlabDoesNotHideLightThatStays() {
        BlockPos slab = new BlockPos(-2, 65, 0);
        BlockState upperHalf =
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (LightWorld each : List.of(world, server)) {
            each.fill(-1, 64, 0, -1, 79, 15);
            each.fill(-3, 64, -1, -2, 65, 1);
            each.serverPuts(slab, upperHalf);
            each.serverPuts(slab.below(), Blocks.TORCH.defaultBlockState());
        }
        assertEquals(13, server.light(slab), "the torch lights the block of the slab");
        assertEquals(0, server.light(slab.above()), "and nothing over it");

        LightCellsTest.note(field, 1, VehicleSpec.JEEP, 1.5, 64.0, -5.5, 0.0F);
        step();
        world.serverSendsLight(SectionPos.of(-1, 4, -1), server);
        assertEquals(7, world.light(slab.above()), "light with no way back to its cell");
        everythingIsDarkOnceTheCarIsGone();
    }

    /**
     * The light engine follows a light from its source. When the server has wiped the section of
     * the cell, the light in the section beside it has no way back to its source any more.
     */
    @Test
    void aCarThatDrivesOnInTheMomentOfAWipeLeavesNoLight() {
        drive(1, 0.5);
        assertTrue(world.light(new BlockPos(8, 65, 24)) > 0, "light in the next section");
        world.serverSendsLight(SectionPos.of(MIDDLE), server);
        world.serverSendsLight(SectionPos.of(FAR), server);
        step();
        assertTheWorldHasTheServersLight("the car went in the same tick");
    }

    @Test
    void aChunkThatTheServerSendsAgainLeavesNoLightBesideIt() {
        drive(1, 0.5);
        assertTrue(world.light(new BlockPos(-1, 65, 7)) > 0, "light in the chunk beside it");
        world.serverSendsChunk(0, 0, server);
        step();
        world.serverSendsChunkLight(0, 0, server);
        step();
        assertEquals(Set.of(), world.lightBlocks());
        assertTheWorldHasTheServersLight("the chunk is new and the car is gone");
    }

    @Test
    void aChunkThatGoesOutOfViewLeavesNoLightBesideIt() {
        drive(1, 0.5);
        world.unload(0, 1);
        drive(1, 0.5);
        world.unloadLight(0, 1);
        assertEquals(Set.of(NEAR, MIDDLE), world.lightBlocks());
        int writes = world.writes;
        drive(1, 0.5);
        assertEquals(writes, world.writes, "nobody writes where no chunk is");
        everythingIsDarkOnceTheCarIsGone();
    }

    /** The client cannot work out the light of a torch whose chunk it has no more. */
    @Test
    void theLightOfATorchInAChunkThatWentOutOfViewStays() {
        BlockPos torch = new BlockPos(8, 65, 17);
        world.serverPuts(torch, Blocks.TORCH.defaultBlockState());
        server.serverPuts(torch, Blocks.TORCH.defaultBlockState());
        drive(1, 0.5);
        world.unload(0, 1);
        step();
        assertEquals(Set.of(), world.lightBlocks());
        for (BlockPos pos : BlockPos.betweenClosed(-8, 64, 2, 24, 74, 15)) {
            assertEquals(server.light(pos), world.light(pos), "light at " + pos);
        }
        assertEquals(12, world.light(new BlockPos(8, 65, 15)));
    }

    /** A door is two blocks high. When the server refuses it, it names only one of them. */
    @Test
    void aLightBlockThatComesBackWithTheServersAnswerIsTakenOut() {
        drive(1, 0.5);
        // The player's client puts the block there and keeps in mind what was there: the cell.
        BlockState kept = world.block(NEAR);
        world.serverPuts(NEAR, stone);
        for (int tick = 0; tick < 40; tick++) {
            step();
        }
        // The game puts back what it has kept. No packet names this place.
        world.serverPuts(NEAR, kept);
        step();
        assertEquals(air, world.block(NEAR));
        everythingIsDarkOnceTheCarIsGone();
    }

    @Test
    void aCarIsRankedAlsoWithTheRealLightOff() {
        realLight = false;
        drive(7, 0.5);
        assertTrue(field.isRanked(7));
        assertEquals(Set.of(), world.lightBlocks());
        step();
        assertFalse(field.isRanked(7), "its lights are off now");
    }

    @Test
    void aCarThatStandsCostsNothing() {
        for (int tick = 0; tick < 3; tick++) {
            drive(1, 0.5);
        }
        int writes = world.writes;
        world.dirtySections.clear();
        for (int tick = 0; tick < 40; tick++) {
            drive(1, 0.5);
        }
        assertEquals(writes, world.writes);
        assertEquals(Set.of(), world.dirtySections, "sections that the game draws anew");
    }

    /** At the side of a section light changes in many ways, and none of them is a gap to mend. */
    @Test
    void aCarThatStandsBesideWallsSlabsAndTorchesCostsNothing() {
        BlockState upperHalf =
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        world.fill(4, 64, 15, 6, 66, 15);
        world.serverPuts(new BlockPos(10, 64, 15), Blocks.TORCH.defaultBlockState());
        world.serverPuts(new BlockPos(10, 65, 15), upperHalf);
        world.serverPuts(new BlockPos(10, 64, 16), Blocks.STONE_SLAB.defaultBlockState());
        world.serverPuts(new BlockPos(11, 65, 16), upperHalf);
        world.serverPuts(new BlockPos(9, 64, 16), Blocks.STONE_STAIRS.defaultBlockState());
        world.serverPuts(new BlockPos(7, 64, 16), Blocks.OAK_LEAVES.defaultBlockState());
        for (int tick = 0; tick < 3; tick++) {
            drive(1, 0.5);
        }
        assertEquals(Set.of(NEAR, MIDDLE, FAR), world.lightBlocks());
        int checks = world.checks;
        for (int tick = 0; tick < 40; tick++) {
            drive(1, 0.5);
        }
        assertEquals(checks, world.checks, "places whose light is worked out anew");
    }

    /**
     * A light goes on for one tick and is gone in the next one, as when the driver gets out. The
     * game then has a lit and a dark picture of each section, and can keep the lit one by chance.
     * One more picture, a second later, has no rival.
     */
    @Test
    void everySectionThatShowedTheLightIsDrawnOnceMoreAfterItIsGone() {
        drive(1, 0.5);
        Set<Long> lit = sectionsThatShowLight();
        assertTrue(lit.contains(SectionPos.asLong(NEAR)), "the section of the nearest cell");
        assertTrue(lit.contains(SectionPos.asLong(0, 3, 1)), "the road below it");

        step();
        assertEquals(Set.of(), world.lightBlocks());
        assertTrue(world.drawnAgain.isEmpty(), "the light has only just changed");
        for (int tick = 0; tick < 19; tick++) {
            step();
        }
        assertTrue(world.drawnAgain.isEmpty(), "not within 19 ticks: a frame can take 10");

        step();
        assertEquals(lit, Set.copyOf(world.drawnAgain), "all that have shown the light, no other");
        assertEquals(lit.size(), world.drawnAgain.size(), "once each");
        world.drawnAgain.clear();
        for (int tick = 0; tick < 100; tick++) {
            step();
        }
        assertTrue(world.drawnAgain.isEmpty(), "and never again");
    }

    /** Also a section that only the last level of the light reaches, wherever the car stands. */
    @Test
    void theSectionsThatAreDrawnOnceMoreAreThoseThatShowedTheLight() {
        for (int x = 0; x < 16; x++) {
            LightCellsTest.note(field, 1, VehicleSpec.JEEP, x + 0.5, 64.0, x + 0.5, 0.0F);
            step();
            Set<Long> lit = sectionsThatShowLight();
            world.drawnAgain.clear();
            for (int tick = 0; tick < 21; tick++) {
                step();
            }
            assertEquals(lit, Set.copyOf(world.drawnAgain), "the car at x and z " + x);
        }
    }

    @Test
    void theSectionsBehindADrivingCarAreDrawnOnceMoreAlsoAfterItIsFarAway() {
        Set<Long> lit = new HashSet<>();
        for (int tick = 0; tick < 25; tick++) {
            drive(1, -12.0 + 1.4 * tick);
            lit.addAll(sectionsThatShowLight());
        }
        for (int tick = 0; tick < 21; tick++) {
            step();
        }
        assertTrue(world.drawnAgain.containsAll(lit));
    }

    @Test
    void theSectionsAroundACellThatTheServerTookAwayAreDrawnOnceMore() {
        drive(1, 0.5);
        Set<Long> lit = sectionsThatShowLight();
        for (int tick = 0; tick < 21; tick++) {
            drive(1, 0.5);
        }
        world.drawnAgain.clear();

        world.serverSendsChunk(0, 0, server);
        world.serverSendsChunkLight(0, 0, server);
        for (int tick = 0; tick < 22; tick++) {
            step();
        }
        assertTrue(world.drawnAgain.containsAll(lit));
    }

    @Test
    void aParkedCarLetsItsSectionsBeDrawnOnceMoreAndThenNoMore() {
        for (int tick = 0; tick < 21; tick++) {
            drive(1, 0.5);
        }
        assertFalse(world.drawnAgain.isEmpty());
        world.drawnAgain.clear();
        for (int tick = 0; tick < 100; tick++) {
            drive(1, 0.5);
        }
        assertTrue(world.drawnAgain.isEmpty(), "a parked car costs nothing");
    }

    @Test
    void aNewLevelHasNoSectionsToDrawOnceMore() {
        drive(1, 0.5);
        LightWorld nether = road();
        for (int tick = 0; tick < 30; tick++) {
            field.step(nether, nether, 4, true, false);
        }
        assertTrue(nether.drawnAgain.isEmpty(), "the sections of the old level are gone with it");
    }

    /** Four cars side by side, 5 blocks between two; the player drives the third one. */
    @Test
    void ofFourCarsSideBySideOnlyTheNearestTwoLayCells() {
        double[] distances = {10.0, 5.0, 0.0, 5.5};
        for (int tick = 0; tick < 20; tick++) {
            // The second and the fourth car change places in each tick.
            distances[1] = 5.0 + 1.5 * (tick % 2);
            fourCars(distances, 2, 4);
            assertEquals(Set.of(-2, 3), columnsOfCells(), "tick " + tick);
            assertEquals(6, world.lightBlocks().size());
        }
        assertEquals(6, world.writes, "each light block is laid once");
        for (int id = 0; id < 4; id++) {
            assertTrue(field.isRanked(id), "all four have the soft light");
        }

        // The fourth car is clearly nearer now: in the same tick its cells come and the others go.
        distances[1] = 8.0;
        fourCars(distances, 2, 4);
        assertEquals(Set.of(3, 8), columnsOfCells());
        assertEquals(12, world.writes, "three new ones, three taken out");

        everythingIsDarkOnceTheCarIsGone();
    }

    @Test
    void theOwnCarHasTheRealLightAlsoWhenItIsTheFarthest() {
        fourCars(new double[] {3.0, 6.0, 9.0, 40.0}, 3, 4);
        assertEquals(Set.of(-7, 8), columnsOfCells());
    }

    @Test
    void withOneCarInTheSettingOnlyTheOwnOneLaysCells() {
        double[] distances = {3.0, 6.0, 0.0, 9.0};
        fourCars(distances, 2, 1);
        assertEquals(Set.of(3), columnsOfCells());
        fourCars(distances, 2, 0);
        assertEquals(Set.of(), columnsOfCells());
        everythingIsDarkOnceTheCarIsGone();
    }

    /**
     * One tick with cars at x -6.5, -1.5, 3.5 and 8.5, their ids 0 to 3.
     *
     * @param distances how far each one is from the player
     * @param own the car of the player
     * @param most the value of {@code headlight_cars}
     */
    private void fourCars(double[] distances, int own, int most) {
        for (int id = 0; id < 4; id++) {
            LightCells.Car car =
                    LightCellsTest.note(
                            field, id, VehicleSpec.JEEP, -6.5 + 5.0 * id, 64.0, 0.5, 0.0F);
            car.distance = distances[id];
            car.own = id == own;
        }
        field.step(world, world, most, true, false);
    }

    private Set<Integer> columnsOfCells() {
        return world.lightBlocks().stream().map(BlockPos::getX).collect(Collectors.toSet());
    }

    /**
     * Cars drive about in a village with walls, a tunnel and torches, while the server builds,
     * sends light and sends chunks again. When the cars are gone the client has the light of the
     * server, and no light block. Every chunk stays loaded here.
     */
    /** Every place is asked at most for the light that a cell can bring there through free air. */
    @Test
    void theMostLightOfTheCellsFallsByOneWithEachBlock() {
        assertEquals(0, field.strongestAt(NEAR), "no car yet");
        drive(1, 0.5);
        assertEquals(14, field.strongestAt(NEAR));
        assertEquals(10, field.strongestAt(NEAR.north(3).above()));
        assertEquals(13, field.strongestAt(MIDDLE));
        assertEquals(0, field.strongestAt(NEAR.north(14)));

        // The cell of a block that the server has put there shines no more.
        world.serverPuts(NEAR, stone);
        world.serverPuts(NEAR.above(), stone);
        world.serverPuts(NEAR.above(2), stone);
        drive(1, 0.5);
        assertTrue(field.strongestAt(NEAR) < 14);
        step();
        assertEquals(0, field.strongestAt(MIDDLE), "the car is gone");
        drive(1, 0.5);
        field.leave();
        assertEquals(0, field.strongestAt(MIDDLE), "the player has left the game");
    }

    /** The third car has no cells, but it can drive in the light of the two others. */
    @Test
    void everyCarWithItsLightsOnGlowsWhileACellCanExist() {
        for (int id = 1; id <= 3; id++) {
            LightCellsTest.note(field, id, VehicleSpec.JEEP, 8.5, 64.0, 0.5, 0.0F).distance =
                    10.0 * id;
        }
        step();
        assertTrue(field.hasLights(1) && field.hasLights(3));
        assertEquals(14, field.glow());

        softLight = true;
        drive(1, 0.5);
        assertEquals(10, field.glow());
        assertFalse(field.hasLights(3), "its lights are off");

        note(1, 0.5);
        field.step(world, world, 0, true, true);
        assertEquals(0, field.glow(), "headlight_cars is 0");
        realLight = false;
        drive(1, 0.5);
        assertEquals(0, field.glow(), "the setting is off");
    }

    @Test
    void whateverTheServerSendsNoLightStaysWhenTheCarsAreGone() {
        for (int seed = 0; seed < 60; seed++) {
            new Village(seed, false).run();
        }
    }

    /**
     * As above, and chunks at the edge of the view go away and come back. No place may be brighter
     * than on the server. Beside a chunk that was gone it can be darker: the light of a torch in
     * that chunk is lost with it, and a game with no headlights has the same gap.
     */
    @Test
    void noLightStaysWhenChunksLeaveTheViewAndComeBack() {
        for (int seed = 0; seed < 60; seed++) {
            new Village(seed, true).run();
        }
    }

    private final class Village {
        private final Random random;
        private final int seed;

        /** Whether chunks leave the view. */
        private final boolean chunksLeave;

        /** The chunks that the client does not have now. */
        private final Set<ChunkPos> gone = new HashSet<>();

        /** The chunks that the client did not have at some time. */
        private final Set<ChunkPos> wereGone = new HashSet<>();

        private final HeadlightField cars = new HeadlightField();
        private final LightWorld client = road();
        private final LightWorld truth = road();

        private Village(int seed, boolean chunksLeave) {
            this.seed = seed;
            this.chunksLeave = chunksLeave;
            random = new Random(seed);
            for (int wall = 0; wall < 12; wall++) {
                int x = random.nextInt(-20, 36);
                int z = random.nextInt(-20, 50);
                boolean along = random.nextBoolean();
                int x1 = x + (along ? 12 : 0);
                int z1 = z + (along ? 0 : 12);
                client.fill(x, 64, z, x1, 67, z1);
                truth.fill(x, 64, z, x1, 67, z1);
            }
            // A roof, so that the light has to go round corners.
            client.fill(0, 68, 0, 30, 68, 30);
            truth.fill(0, 68, 0, 30, 68, 30);
        }

        private void run() {
            double[] places = new double[8];
            for (int tick = 0; tick < 60; tick++) {
                for (int car = 0; car < 2; car++) {
                    int at = 4 * car;
                    if (tick % 20 == 0) {
                        places[at] = random.nextDouble(-10.0, 26.0);
                        places[at + 1] = random.nextDouble(-10.0, 40.0);
                        places[at + 2] = random.nextDouble(360.0);
                        places[at + 3] = random.nextDouble(1.4);
                    }
                    float yaw = (float) places[at + 2];
                    places[at] += VehicleSpec.offsetX(places[at + 3], 0.0, yaw);
                    places[at + 1] += VehicleSpec.offsetZ(places[at + 3], 0.0, yaw);
                    LightCellsTest.note(
                            cars, car, VehicleSpec.JEEP, places[at], 64.0, places[at + 1], yaw);
                }
                cars.step(client, client, 4, true, tick % 17 > 8);
                serverActs();
                if (chunksLeave) {
                    chunkLeavesOrComesBack();
                }
            }
            for (ChunkPos chunk : Set.copyOf(gone)) {
                sendChunk(chunk.x(), chunk.z());
            }
            for (int tick = 0; tick < 3; tick++) {
                cars.step(client, client, 4, true, false);
            }
            assertEquals(truth.lightBlocks(), client.lightBlocks(), "seed " + seed);
            if (chunksLeave) {
                assertNoLightStayed();
            } else {
                assertSameLight(client, truth, "seed " + seed);
            }
        }

        /** The village has the chunks -2 to 2 and -2 to 3; only the outer ones leave the view. */
        private void chunkLeavesOrComesBack() {
            ChunkPos chunk = new ChunkPos(random.nextInt(-2, 3), random.nextInt(-2, 4));
            boolean isOuter = Math.abs(chunk.x()) == 2 || chunk.z() == -2 || chunk.z() == 3;
            if (gone.contains(chunk)) {
                sendChunk(chunk.x(), chunk.z());
            } else if (isOuter && random.nextInt(3) == 0) {
                gone.add(chunk);
                wereGone.add(chunk);
                client.unload(chunk.x(), chunk.z());
                if (random.nextBoolean()) {
                    cars.step(client, client, 4, true, false);
                }
                client.unloadLight(chunk.x(), chunk.z());
            }
        }

        private void sendChunk(int x, int z) {
            gone.remove(new ChunkPos(x, z));
            client.serverSendsChunk(x, z, truth);
            cars.giveUpChunk(client.getLevel(), x, z);
            if (random.nextBoolean()) {
                cars.step(client, client, 4, true, false);
            }
            client.serverSendsChunkLight(x, z, truth);
        }

        private void assertNoLightStayed() {
            for (BlockPos pos : BlockPos.betweenClosed(-40, 60, -40, 56, 84, 72)) {
                int more = client.light(pos) - truth.light(pos);
                boolean isFine = more == 0 || more < 0 && isBesideOneThatWasGone(pos);
                assertTrue(isFine, () -> "seed " + seed + ": " + more + " levels at " + pos);
            }
        }

        private boolean isBesideOneThatWasGone(BlockPos pos) {
            return wereGone.stream()
                    .anyMatch(chunk ->
                            Math.abs(chunk.x() - (pos.getX() >> 4)) <= 1
                                    && Math.abs(chunk.z() - (pos.getZ() >> 4)) <= 1);
        }

        private void serverActs() {
            BlockPos place =
                    new BlockPos(
                            random.nextInt(-20, 36),
                            random.nextInt(64, 67),
                            random.nextInt(-20, 50));
            switch (random.nextInt(6)) {
                case 0 -> build(place, Blocks.TORCH.defaultBlockState());
                case 1 -> build(place, stone);
                case 2 -> build(place, air);
                case 3 -> {
                    if (!gone.contains(ChunkPos.containing(place))) {
                        client.serverSendsLight(SectionPos.of(place), truth);
                    }
                }
                case 4 -> sendChunk(place.getX() >> 4, place.getZ() >> 4);
                // As bright as one of the cells.
                default -> build(place, light(random.nextInt(9, 15)));
            }
        }

        private void build(BlockPos place, BlockState block) {
            truth.dirtySections.clear();
            truth.serverPuts(place, block);
            client.serverPuts(place, block);
            cars.giveUp(place);
            if (gone.contains(ChunkPos.containing(place))) {
                // The client cannot work this light out, so the server sends it.
                for (long section : truth.dirtySections) {
                    SectionPos lit = SectionPos.of(section);
                    if (!gone.contains(lit.chunk())) {
                        client.serverSendsLight(lit, truth);
                    }
                }
            }
        }
    }

    // ---- Help ----

    /** Returns the sections with a lit place in them or right beside them: a block shows both. */
    private Set<Long> sectionsThatShowLight() {
        Set<Long> sections = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(-24, 60, -24, 40, 84, 56)) {
            if (world.light(pos) > 0) {
                SectionPos.aroundAndAtBlockPos(pos.asLong(), sections::add);
            }
        }
        return sections;
    }

    /** One tick in which this car, on its way to the south, is the only one with its lights on. */
    private void drive(int id, double z) {
        note(id, z);
        step();
    }

    private void note(int id, double z) {
        LightCellsTest.note(field, id, VehicleSpec.JEEP, 8.5, 64.0, z, 0.0F);
    }

    /** As {@link #drive}, with the car at another x. */
    private void driveAt(double x, double z) {
        LightCellsTest.note(field, 1, VehicleSpec.JEEP, x, 64.0, z, 0.0F);
        step();
    }

    private void step() {
        field.step(world, world, 4, realLight, softLight);
    }

    /** The server changes a block, and the client tells the field so. */
    private void serverPuts(BlockPos pos, BlockState block) {
        server.serverPuts(pos, block);
        world.serverPuts(pos, block);
        field.giveUp(pos);
    }

    private void everythingIsDarkOnceTheCarIsGone() {
        step();
        assertEquals(Set.of(), world.lightBlocks());
        assertTheWorldHasTheServersLight("the car is gone");
    }

    private void assertTheWorldHasTheServersLight(String when) {
        assertSameLight(world, server, when);
    }

    private static void assertSameLight(LightWorld client, LightWorld truth, String when) {
        for (BlockPos pos : BlockPos.betweenClosed(-40, 60, -40, 56, 84, 72)) {
            if (client.light(pos) != truth.light(pos)) {
                assertEquals(truth.light(pos), client.light(pos), when + ", light at " + pos);
            }
        }
    }

    private static BlockState light(int level) {
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level);
    }
}
