package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

/**
 * The mods that change the server: a herd on the flat stage, and a flight over new land of a normal
 * world with structures. GameTest thread only.
 */
final class OtherModsWorldPart {
    static final List<String> SERVER_MODS =
            List.of("c2me", "lithium", "krypton", "servercore", "clumps");

    private static final int HERD = 20;

    /** 60 seconds, read every five. */
    private static final int WALK_TICKS = 1200;

    private static final int READ_TICKS = 100;
    private static final double MOVED_BLOCKS = 2;

    private static final String SEED = "20261130";
    private static final int NEW_CHUNKS = 200;
    private static final int STEP_BLOCKS = 16;
    private static final int STEP_TICKS = 10;
    private static final int MAX_STEPS = 120;
    private static final int FLIGHT_Y = 140;
    private static final int VIEW_CHUNKS = 5;
    private static final int LOAD_TICKS = 6000;
    private static final int VILLAGE_SEARCH_CHUNKS = 100;
    private static final int VILLAGE_BLOCKS = 40;
    private static final int BLOCKS_IN_SECTION = 4096;

    private OtherModsWorldPart() {
        throw new AssertionError("No instances");
    }

    // The herd.

    static void herd(OtherModsRig rig) {
        rig.part(SERVER_MODS, "herd", () -> walk(rig));
    }

    private static void walk(OtherModsRig rig) {
        rig.input.gameMode(GameType.SPECTATOR);
        List<UUID> dinosaurs =
                OtherModsAnimals.spawnHerd(
                        rig, EntityInit.GALLIMIMUS.get(), HERD, new Vec3(-12, -60, -14), 4);
        List<UUID> cows =
                OtherModsAnimals.spawnHerd(rig, EntityTypes.COW, HERD, new Vec3(10, -60, -4), 3);
        rig.input.stand(new Vec3(4.5, -48, -24), new Vec3(4.5, -60, 0));
        Map<UUID, Vec3> starts = rig.onServer(level -> places(level, dinosaurs, cows));
        Set<UUID> moved = new HashSet<>();
        for (int ticks = 0; ticks < WALK_TICKS; ticks += READ_TICKS) {
            rig.context.waitTicks(READ_TICKS);
            rig.onServer(level -> places(level, dinosaurs, cows))
                    .forEach((id, place) -> {
                        if (place.distanceTo(starts.get(id)) > MOVED_BLOCKS) {
                            moved.add(id);
                        }
                    });
        }
        int alive = rig.onServer(level -> places(level, dinosaurs, cows)).size();
        long movedDinosaurs = dinosaurs.stream().filter(moved::contains).count();
        long movedCows = cows.stream().filter(moved::contains).count();
        note(
                "herd: {} of {} Gallimimus and {} of {} cows moved, {} animals live",
                movedDinosaurs,
                HERD,
                movedCows,
                HERD,
                alive);
        rig.picture("herd");
        rig.check(movedDinosaurs >= HERD / 2, "only " + movedDinosaurs + " Gallimimus moved");
        rig.check(movedCows >= HERD / 2, "only " + movedCows + " cows moved");
        rig.check(alive == 2 * HERD, "only " + alive + " animals are left");
    }

    @SafeVarargs
    private static Map<UUID, Vec3> places(ServerLevel level, List<UUID>... herds) {
        Map<UUID, Vec3> places = new HashMap<>();
        for (List<UUID> herd : herds) {
            for (UUID id : herd) {
                Entity entity = level.getEntity(id);
                if (entity != null && entity.isAlive()) {
                    places.put(id, entity.position());
                }
            }
        }
        return places;
    }

    // The flight, in a world of its own.

    /** Returns the problems of the flight; none when no mod of the group is there. */
    static List<String> flight(ClientGameTestContext context, OtherModsLog log) {
        String mods =
                String.join("+", SERVER_MODS.stream().filter(OtherModsRig::isLoaded).toList());
        if (mods.isEmpty()) {
            note("{} flight not installed", String.join("+", SERVER_MODS));
            return List.of();
        }
        List<String> problems = new ArrayList<>();
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(false)
                        .adjustSettings(settings -> {
                            ClientGameTestScreenshots.configureWorld(settings);
                            settings.setSeed(SEED);
                        })
                        .create()) {
            fly(context, world, problems);
            village(context, world, problems);
        } catch (RuntimeException | AssertionError failure) {
            // The caller fails the scene after its other parts.
            Constants.LOG.error(OtherModsRig.PREFIX + "{} flight with the trace", mods, failure);
            problems.add(String.valueOf(failure.getMessage()));
        }
        for (OtherModsLog.Entry entry : log.drain()) {
            note("{} flight log: {}", mods, entry.text().replace('\n', ' '));
            if (entry.isNublarError()) {
                problems.add("an error names Nublar: " + entry.text());
            }
        }
        note(
                "{} flight {}",
                mods,
                problems.isEmpty() ? "ok" : "FAILED " + String.join("; ", problems));
        return problems;
    }

    /** Flies to the east until 200 more chunks have come, and counts Nublar's ores in them. */
    private static void fly(
            ClientGameTestContext context, TestSingleplayerContext world, List<String> problems) {
        PlayerInput input = new PlayerInput(context, world);
        input.gameMode(GameType.SPECTATOR);
        BlockPos start =
                world.getServer().computeOnServer(server -> input.player().blockPosition());
        Set<Long> seen = new HashSet<>();
        Count total = new Count(0, 0);
        int first = -1;
        for (int step = 0; step < MAX_STEPS; step++) {
            Vec3 place = new Vec3(start.getX() + step * STEP_BLOCKS, FLIGHT_Y, start.getZ() + 0.5);
            input.stand(place, place.add(10, -4, 0));
            context.waitTicks(STEP_TICKS);
            total =
                    total.plus(
                            world.getServer()
                                    .computeOnServer(server ->
                                            countNew(
                                                    server.overworld(),
                                                    BlockPos.containing(place),
                                                    seen)));
            if (first < 0) {
                first = seen.size();
            }
            if (seen.size() - first >= NEW_CHUNKS) {
                break;
            }
        }
        note(
                "flight: {} new chunks, {} fossil ores, {} amber ores",
                seen.size() - first,
                total.fossils(),
                total.amber());
        if (seen.size() - first < NEW_CHUNKS) {
            problems.add("only " + (seen.size() - first) + " new chunks came");
        }
        if (total.fossils() == 0 || total.amber() == 0) {
            problems.add("new land has " + total);
        }
        context.takeScreenshot("f18_m_" + OtherModsRig.groupName() + "_flight");
    }

    /** Counts the ores of the full chunks around a place that no earlier call counted. */
    private static Count countNew(ServerLevel level, BlockPos place, Set<Long> seen) {
        int middleX = place.getX() >> 4;
        int middleZ = place.getZ() >> 4;
        Count count = new Count(0, 0);
        for (int x = middleX - VIEW_CHUNKS; x <= middleX + VIEW_CHUNKS; x++) {
            for (int z = middleZ - VIEW_CHUNKS; z <= middleZ + VIEW_CHUNKS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null && seen.add(ChunkPos.pack(x, z))) {
                    count = count.plus(ores(chunk));
                }
            }
        }
        return count;
    }

    private static Count ores(LevelChunk chunk) {
        int fossils = 0;
        int amber = 0;
        for (LevelChunkSection section : chunk.getSections()) {
            if (!section.maybeHas(OtherModsWorldPart::isOre)) {
                continue;
            }
            for (int index = 0; index < BLOCKS_IN_SECTION; index++) {
                BlockState state =
                        section.getBlockState(index & 15, index >> 8 & 15, index >> 4 & 15);
                if (state.getBlock() instanceof FossilBlock) {
                    fossils++;
                } else if (state.getBlock() instanceof AmberOreBlock) {
                    amber++;
                }
            }
        }
        return new Count(fossils, amber);
    }

    private static boolean isOre(BlockState state) {
        return state.getBlock() instanceof FossilBlock || state.getBlock() instanceof AmberOreBlock;
    }

    /** Goes to the nearest vanilla village and requires its beds or its bell. */
    private static void village(
            ClientGameTestContext context, TestSingleplayerContext world, List<String> problems) {
        PlayerInput input = new PlayerInput(context, world);
        BlockPos village =
                world.getServer()
                        .computeOnServer(server ->
                                server.overworld()
                                        .findNearestMapStructure(
                                                StructureTags.VILLAGE,
                                                input.player().blockPosition(),
                                                VILLAGE_SEARCH_CHUNKS,
                                                false));
        require(village != null, "No village in " + VILLAGE_SEARCH_CHUNKS + " chunks");
        Vec3 place = new Vec3(village.getX(), FLIGHT_Y, village.getZ());
        input.stand(place, place.add(0.1, -10, 0.1));
        world.getConnection().waitForChunksDownload(LOAD_TICKS);
        world.getConnection().waitForChunksRender(LOAD_TICKS);
        int blocks =
                world.getServer()
                        .computeOnServer(server -> villageBlocks(server.overworld(), village));
        note("flight: village at {} with {} beds and bells", village.toShortString(), blocks);
        if (blocks == 0) {
            problems.add("the village at " + village.toShortString() + " has no bed and no bell");
        }
        context.takeScreenshot("f18_m_" + OtherModsRig.groupName() + "_village");
    }

    private static int villageBlocks(ServerLevel level, BlockPos centre) {
        int count = 0;
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        centre.offset(-VILLAGE_BLOCKS, 0, -VILLAGE_BLOCKS).atY(50),
                        centre.offset(VILLAGE_BLOCKS, 0, VILLAGE_BLOCKS).atY(FLIGHT_Y))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.BEDS) || state.is(Blocks.BELL)) {
                count++;
            }
        }
        return count;
    }

    /** The ores of some chunks. */
    private record Count(int fossils, int amber) {
        Count plus(Count other) {
            return new Count(this.fossils + other.fossils, this.amber + other.amber);
        }
    }
}
