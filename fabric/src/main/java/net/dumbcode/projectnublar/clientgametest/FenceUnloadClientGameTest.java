package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.Locale;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A player builds an electric fence, goes away until its chunk unloads, and comes back. A fence
 * post reads its own block from the world while the game saves it ({@code
 * BlockEntityElectricFencePole.saveData}). At an unload the chunk is no longer there to read. The
 * scene shows what the game makes of that, with Project Nublar alone and beside another mod such as
 * C2ME. It makes no picture.
 *
 * <p>Three places lie 2,000 blocks from the start of the world. All have a chest and a marker
 * block. The place {@code control} has no fence and goes first, so its lines are there also when a
 * fence stops the server. The place {@code no_power} has two posts and their wires. The place
 * {@code power} has a Creative Generator too.
 *
 * <p>The game unloads and saves chunks only in the time that is left of a tick, and a GameTest
 * leaves none at 20 ticks in a second. So the scene runs at 10 ticks in a second.
 *
 * <p>A round of a place: the world saves; then the chest, the marker block and the way the post
 * looks change; the player leaves at once, and returns a number of ticks after the chunk unloads.
 * The change is newer than the last save, so old data shows. The scene sets the changes on the
 * server, as a player's hands would take ticks in which the game can save again.
 *
 * <p>Then the place {@code no_power} shows how much a player loses in play: the scene saves nothing
 * itself, the player stays for a time after the change, and only the game's own saves count. The
 * line {@code fence_unload_stay | round | stay ticks} comes before each such round.
 *
 * <p>The lines of the log:
 *
 * <ul>
 *   <li>{@code fence_unload | place | round | delay | loads | unloads | load inside unload |
 *       longest tick ms | chest ok | block ok | post ok}, one for each round. The loads count the
 *       return too, so 1 load and 1 unload are right. The control has no post and shows {@code -};
 *   <li>{@code fence_unload_save}, before the world saves, and {@code fence_unload_leave}, before
 *       the player leaves. The last of them in the log of a server that stands names the round and
 *       tells whether the save or the unload stopped it;
 *   <li>{@code fence_unload_event}, for each load and unload ({@link ChunkUnloadWatch});
 *   <li>{@code fence_unload_data}, the data before and after. The energy of a post changes in each
 *       tick, so it is only a value to read.
 * </ul>
 *
 * <p>A round fails when the player finds other data than before, or when the chunk did not unload.
 * A load inside the unload is a line and no failure. The scene has no limit for a server that
 * stands: the run then waits until something from outside ends it.
 */
public final class FenceUnloadClientGameTest implements FabricClientGameTest {
    private static final String C2ME_MOD = "c2me";
    private static final int ROUNDS = 5;

    /** The ticks between the unload and the return, one after the other. */
    private static final int[] DELAYS = {0, 1, 5, 20, 200};

    /** How long the player stays after the change, when only the game itself saves. */
    private static final int[] STAYS = {0, 50, 150, 300, 600};

    /** One second between the unload and the return after such a stay. */
    private static final int STAY_DELAY = 10;

    private static final int GROUND_Y = -60;

    /** The smallest distances that the options have, in chunks. */
    private static final int VIEW_CHUNKS = 2;

    private static final int SIMULATION_CHUNKS = 5;

    private static final Vec3 HOME = new Vec3(0.5, GROUND_Y, 0.5);
    private static final int POST_HEIGHT = 3;
    private static final String POST = "projectnublar:low_security_electric_fence_post";

    /** How far in the north of a post's middle the player stands to click it. */
    private static final double REACH_BLOCKS = 3;

    private static final int TIMEOUT_TICKS = 200;
    private static final int UNLOAD_TIMEOUT_TICKS = 200;

    /** Enough for the game's own save of a chunk that changed a first time after its load. */
    private static final int OWN_SAVE_TICKS = 5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        Constants.LOG.info(
                "fence_unload_run | group {} | C2ME {}",
                OtherModsRig.groupName(),
                FabricLoader.getInstance()
                        .getModContainer(C2ME_MOD)
                        .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                        .orElse("is not there"));
        GapParts parts = new GapParts("The unload of an electric fence");
        try (Restore _ = smallView(context);
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            PlayerInput input = new PlayerInput(context, world);
            input.command("tick rate 10");
            for (Place place : Place.values()) {
                Visit visit = new Visit(input, place);
                visit.build();
                for (int round = 1; round <= place.rounds; round++) {
                    int number = round;
                    parts.run(
                            "fence_unload " + place.label() + " round " + round,
                            () -> visit.play(number));
                }
                if (place == Place.NO_POWER) {
                    for (int i = 0; i < STAYS.length; i++) {
                        int number = place.rounds + 1 + i;
                        int stay = STAYS[i];
                        parts.run(
                                "fence_unload stay of " + stay + " ticks",
                                () -> visit.stay(number, stay));
                    }
                }
            }
        }
        parts.finish();
    }

    /** Sets the smallest view, so that a chunk unloads soon; the restore puts the old one back. */
    private static Restore smallView(ClientGameTestContext context) {
        int view = context.computeOnClient(client -> client.options.renderDistance().get());
        int simulation =
                context.computeOnClient(client -> client.options.simulationDistance().get());
        setView(context, VIEW_CHUNKS, SIMULATION_CHUNKS);
        return () -> setView(context, view, simulation);
    }

    private static void setView(ClientGameTestContext context, int view, int simulation) {
        context.runOnClient(client -> {
            client.options.renderDistance().set(view);
            client.options.simulationDistance().set(simulation);
        });
    }

    /** A chunk far from the start of the world and from the other place. */
    private enum Place {
        CONTROL(new ChunkPos(-125, 0), false, false, ROUNDS),
        NO_POWER(new ChunkPos(0, 125), true, false, ROUNDS),
        POWER(new ChunkPos(125, 0), true, true, ROUNDS);

        private final ChunkPos chunk;
        private final boolean hasFence;
        private final boolean hasPower;
        private final int rounds;

        Place(ChunkPos chunk, boolean hasFence, boolean hasPower, int rounds) {
            this.chunk = chunk;
            this.hasFence = hasFence;
            this.hasPower = hasPower;
            this.rounds = rounds;
        }

        private String label() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Returns a block on the ground of the chunk. */
        private BlockPos at(int x, int z) {
            return this.chunk.getBlockAt(x, GROUND_Y, z);
        }

        private Vec3 feet() {
            return Vec3.atBottomCenterOf(at(7, 5));
        }

        private BlockPos sourcePost() {
            return at(4, 8);
        }

        private BlockPos otherPost() {
            return at(10, 8);
        }

        private BlockPos chest() {
            return at(3, 12);
        }

        private BlockPos marker() {
            return at(5, 12);
        }

        /** A block that changes before the save, so that the game's own save is over. */
        private BlockPos firstChange() {
            return at(7, 12);
        }
    }

    /** The player at one place. GameTest thread only. */
    private static final class Visit {
        private final PlayerInput input;
        private final Place place;

        Visit(PlayerInput input, Place place) {
            this.input = input;
            this.place = place;
        }

        void build() {
            arrive();
            set(this.place.chest(), "minecraft:chest");
            set(this.place.marker(), "minecraft:gold_block");
            if (this.place.hasFence) {
                buildFence();
            }
        }

        private void set(BlockPos pos, String block) {
            this.input.command(
                    "setblock %d %d %d %s".formatted(pos.getX(), pos.getY(), pos.getZ(), block));
        }

        private void buildFence() {
            set(this.place.sourcePost(), POST);
            set(this.place.otherPost(), POST);
            Block post = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
            for (int layer = 0; layer < POST_HEIGHT; layer++) {
                Fixture.waitForMachine(
                        this.input.context, this.place.sourcePost().above(layer), post);
                Fixture.waitForMachine(
                        this.input.context, this.place.otherPost().above(layer), post);
            }
            this.input.give(Map.of(0, new ItemStack(ItemInit.WIRE_SPOOL.get())));
            // The first tick of a post moves its outline, at which the player aims.
            this.input.sync();
            useSpool(this.place.sourcePost());
            useSpool(this.place.otherPost());
            if (this.place.hasPower) {
                addPower();
            }
            this.input
                    .world
                    .getServer()
                    .runOnServer(server -> {
                        for (int x = 5; x < 10; x++) {
                            BlockPos wire = this.place.at(x, 8);
                            require(
                                    server.overworld()
                                            .getBlockState(wire)
                                            .is(BlockInit.ELECTRIC_FENCE.get()),
                                    "No wire at " + wire);
                        }
                    });
        }

        private void addPower() {
            set(this.place.sourcePost().west(), "projectnublar:creative_generator");
            this.input
                    .world
                    .getServer()
                    .waitFor(
                            server ->
                                    isPowered(server.overworld(), this.place.sourcePost())
                                            && isPowered(
                                                    server.overworld(), this.place.otherPost()),
                            TIMEOUT_TICKS);
        }

        private void useSpool(BlockPos post) {
            Vec3 target =
                    this.input
                            .world
                            .getServer()
                            .computeOnServer(server ->
                                    pole(server.overworld(), post)
                                            .getCachedShape()
                                            .bounds()
                                            .getCenter()
                                            .add(Vec3.atLowerCornerOf(post)));
            Vec3 feet = new Vec3(target.x, GROUND_Y, post.getZ() + 0.5 - REACH_BLOCKS);
            this.input.useAt(feet, target, hit -> hit.getBlockPos().equals(post));
        }

        private static boolean isPowered(ServerLevel level, BlockPos post) {
            return level.getBlockState(post).getValue(ElectricFencePostBlock.POWERED_PROPERTY)
                    && pole(level, post).getEnergyStorage().getEnergy() > 0;
        }

        /** Runs one round. The player is at the place before and after it. */
        void play(int round) {
            arriveAndRepair(round);
            set(this.place.firstChange(), round % 2 == 0 ? "minecraft:stone" : "minecraft:dirt");
            this.input.context.waitTicks(OWN_SAVE_TICKS);
            Constants.LOG.info("fence_unload_save | {}", label(round));
            // The command save-all is only there on a dedicated server.
            this.input
                    .world
                    .getServer()
                    .runOnServer(server ->
                            require(
                                    server.saveEverything(true, true, true),
                                    "The world did not save"));
            leaveAndReturn(round, 0, DELAYS[(round - 1) % DELAYS.length]);
        }

        /** Runs one round in which only the game itself saves, as in play. */
        void stay(int round, int stayTicks) {
            arriveAndRepair(round);
            Constants.LOG.info("fence_unload_stay | round {} | {}", round, stayTicks);
            leaveAndReturn(round, stayTicks, STAY_DELAY);
        }

        private String label(int round) {
            return "%s | round %d".formatted(this.place.label(), round);
        }

        private void arriveAndRepair(int round) {
            arrive();
            if (isGone()) {
                Constants.LOG.info(
                        "fence_unload_rebuild | {} | round {}", this.place.label(), round);
                build();
            }
        }

        private void leaveAndReturn(int round, int stayTicks, int delay) {
            try (ChunkUnloadWatch watch = new ChunkUnloadWatch(this.place.chunk, label(round))) {
                Marks before = change(round);
                if (stayTicks > 0) {
                    this.input.context.waitTicks(stayTicks);
                }
                Constants.LOG.info(
                        "fence_unload_leave | {} | delay {} | unsaved changes {} | nanoTime {}",
                        label(round),
                        delay,
                        hasUnsavedChanges(),
                        System.nanoTime());
                teleport(HOME);
                boolean hasUnloaded = awaitUnload(watch);
                if (delay > 0) {
                    this.input.context.waitTicks(delay);
                }
                arrive();
                report(round, delay, watch, before, marks());
                require(
                        hasUnloaded,
                        "The chunk did not unload in " + UNLOAD_TIMEOUT_TICKS + " ticks");
            }
        }

        private boolean hasUnsavedChanges() {
            return this.input
                    .world
                    .getServer()
                    .computeOnServer(server -> {
                        LevelChunk chunk = chunk(server.overworld());
                        return chunk != null && chunk.isUnsaved();
                    });
        }

        /** Returns whether a round before this one lost what the player built. */
        private boolean isGone() {
            Marks now = marks();
            return now.chestItems() < 0 || this.place.hasFence && now.post() == null;
        }

        private boolean awaitUnload(ChunkUnloadWatch watch) {
            for (int tick = 0; tick < UNLOAD_TIMEOUT_TICKS && watch.unloads() == 0; tick++) {
                this.input.context.waitTick();
            }
            return watch.unloads() > 0;
        }

        private void teleport(Vec3 feet) {
            this.input.command(
                    String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f", feet.x, feet.y, feet.z));
        }

        /** Goes to the place and waits until both sides have its chunk. */
        private void arrive() {
            teleport(this.place.feet());
            this.input.world.getConnection().waitForClientboundPackets();
            this.input
                    .world
                    .getServer()
                    .waitFor(server -> chunk(server.overworld()) != null, TIMEOUT_TICKS);
            this.input.context.waitFor(
                    client ->
                            client.level
                                    .getChunkSource()
                                    .hasChunk(this.place.chunk.x(), this.place.chunk.z()),
                    TIMEOUT_TICKS);
            this.input.sync();
        }

        /** Returns the chunk when it is loaded. It loads nothing itself. */
        private @Nullable LevelChunk chunk(ServerLevel level) {
            return level.getChunkSource().getChunkNow(this.place.chunk.x(), this.place.chunk.z());
        }

        /** Gives each marker a value that it did not have at the save, and returns the values. */
        private Marks change(int round) {
            return this.input
                    .world
                    .getServer()
                    .computeOnServer(server -> {
                        ServerLevel level = server.overworld();
                        Marks saved = Marks.read(level, this.place);
                        require(
                                level.getBlockEntity(this.place.chest())
                                        instanceof ChestBlockEntity,
                                "The chest is gone: " + saved);
                        ChestBlockEntity chest =
                                (ChestBlockEntity) level.getBlockEntity(this.place.chest());
                        // An old count is below the new one also after a round with old data.
                        chest.setItem(0, new ItemStack(Items.DIAMOND, round));
                        Block block =
                                saved.block() == Blocks.GOLD_BLOCK
                                        ? Blocks.DIAMOND_BLOCK
                                        : Blocks.GOLD_BLOCK;
                        level.setBlockAndUpdate(this.place.marker(), block.defaultBlockState());
                        if (this.place.hasFence) {
                            // What ElectricFencePostBlock.flipPole does for an empty hand.
                            var pole = pole(level, this.place.sourcePost());
                            pole.setFlippedAround(!pole.isFlippedAround());
                            pole.setChanged();
                        }
                        return Marks.read(level, this.place);
                    });
        }

        private Marks marks() {
            return this.input
                    .world
                    .getServer()
                    .computeOnServer(server -> Marks.read(server.overworld(), this.place));
        }

        private void report(
                int round, int delay, ChunkUnloadWatch watch, Marks before, Marks after) {
            boolean isChestOk = before.chestItems() == after.chestItems();
            boolean isBlockOk = before.block() == after.block();
            boolean isPostOk = before.hasSamePost(after);
            Constants.LOG.info(
                    "fence_unload_data | {} | round {} | left {} | found {}",
                    this.place.label(),
                    round,
                    before,
                    after);
            Constants.LOG.info(
                    "fence_unload | {} | {} | {} | {} | {} | {} | {} | {} | {} | {}",
                    this.place.label(),
                    round,
                    delay,
                    watch.loads(),
                    watch.unloads(),
                    watch.loadsInsideSave(),
                    String.format(Locale.ROOT, "%.1f", watch.longestTickMillis()),
                    isChestOk,
                    isBlockOk,
                    this.place.hasFence ? isPostOk : "-");
            require(
                    isChestOk && isBlockOk && isPostOk,
                    "The player left %s and found %s".formatted(before, after));
        }
    }

    private static BlockEntityElectricFencePole pole(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlockEntityElectricFencePole pole) {
            return pole;
        }
        throw new IllegalStateException(
                "No fence post at " + pos + ", but " + level.getBlockState(pos));
    }

    /**
     * What a place holds.
     *
     * @param chestItems the items in the first slot of the chest; -1 with no chest
     * @param block the marker block
     * @param post the source post; null when the place has none
     */
    private record Marks(int chestItems, Block block, @Nullable Post post) {
        /** Reads a place whose chunk is loaded. Server thread only. */
        static Marks read(ServerLevel level, Place place) {
            int items =
                    level.getBlockEntity(place.chest()) instanceof ChestBlockEntity chest
                            ? chest.getItem(0).getCount()
                            : -1;
            Post post = null;
            if (level.getBlockEntity(place.sourcePost())
                    instanceof BlockEntityElectricFencePole pole) {
                post = new Post(pole.isFlippedAround(), pole.getEnergyStorage().getEnergy());
            }
            return new Marks(items, level.getBlockState(place.marker()).getBlock(), post);
        }

        /** Returns whether both have no post, or a post that looks the same way. */
        boolean hasSamePost(Marks other) {
            if (this.post == null || other.post == null) {
                return this.post == other.post;
            }
            return this.post.isFlipped() == other.post.isFlipped();
        }
    }

    /**
     * What a fence post saves.
     *
     * @param isFlipped whether the post looks the other way
     * @param energy its energy in FE
     */
    private record Post(boolean isFlipped, int energy) {}
}
