package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds three walls of fossil and amber ores in a creative flat world and photographs them, for
 * the backlog line "Visual check on both loaders: tint, opacity and rotation change per block, and
 * the overlay shows the quality" and the Art rows "Poor overlays" and "Amber ore" (Fabric half;
 * the lead checks NeoForge).
 *
 * <p>Code checks: every placed state reaches the server and the client as placed; each state has
 * a baked block model that is not the missing model; each fossil model draws its host stone and
 * the overlay of its own piece and quality, and each amber model its own host stone; the model
 * parts the renderer picks for the 16 equal blocks (seeded per position, as the section compiler
 * seeds them) use more than one opacity level; every overlay sprite of each shown piece and
 * quality (the full look and its 15, 43 and 72 % copies) and the amber layer are in the block
 * atlas; the fossil ores have a tint source whose colour changes across the sandstone and the
 * deepslate rows; the amber ores have no tint source.
 *
 * <p>Each picture is taken from the south, looking north, with the HUD and the hand hidden: east
 * (+x) is on the right.
 *
 * <ul>
 * <li>{@code f1_1_ore_sixteen_equal.png} shows a 4 by 4 wall of stone T. rex skull ores, all of
 * one state (Common). Each block shows the grey stone texture under the Common T. rex skull
 * overlay, which is red-brown and tan in its own art file. The overlay is at a different strength
 * on different blocks and is turned by different amounts (the skull points different ways). A
 * block at the faintest level (15 %) looks nearly blank, with only a trace of the skull; a block
 * at 100 % shows the bold red-brown skull. No block shows the magenta and black missing texture.
 * Stone does not tint, so the overlays keep the colours of the art file.</li>
 * <li>{@code f1_1_ore_quality_grid.png} shows a wall 14 blocks wide and 3 high. The top row is
 * stone, the middle row sandstone, the bottom row deepslate; each row shows its own host
 * texture. Left to right are three groups of four blocks with one empty column between them:
 * the Velociraptor skull, the rib cage and the shared pelvis, each as Fragmented, Poor, Common and
 * Pristine. In each group the four blocks show four different overlay drawings (Poor looks like
 * the Common bone broken in two). The overlay strength varies from block to block, as on the
 * first wall, so some blocks show a faint or nearly blank overlay; that is correct. On the
 * sandstone row the overlays are tinted yellow-brown by different amounts; on the deepslate row
 * they are darkened by different amounts. No block shows the missing texture.</li>
 * <li>{@code f1_1_ore_amber.png} shows three single blocks with a gap between them: from left to
 * right amber ore in stone, in sandstone and in deepslate. Each shows its own host stone
 * texture with orange-yellow amber flecks on top. No block shows the missing texture.</li>
 * </ul>
 *
 * <p><b>Not checked in code:</b> the rotation a block shows, and the opacity of blocks other than
 * the 16 equal ones. Only the pictures show them.
 */
public final class FossilOreLookClientGameTest implements FabricClientGameTest {
    private static final Identifier SPECIES = Constants.modLoc("velociraptor");
    private static final List<FossilPiece> GRID_PIECES =
            List.of(FossilPiece.VELOCIRAPTOR_SKULL, FossilPiece.RIBCAGE, FossilPiece.PELVIS);
    /** The three hosts, top row first. */
    private static final List<FossilBase> GRID_HOSTS =
            List.of(FossilBase.STONE, FossilBase.SANDSTONE, FossilBase.DEEPSLATE);
    /** The opacity copies of Task 11 (plan): 15, 43 and 72 %; 100 % is the look's own file. */
    private static final List<Integer> OPACITY_COPIES = List.of(15, 43, 72);
    private static final int GROUND_Y = -60;
    private static final int WALL_SIZE = 4;
    private static final BlockPos EQUAL_WALL = new BlockPos(-2, GROUND_Y, 0);
    private static final BlockPos GRID = new BlockPos(20, GROUND_Y, 0);
    private static final BlockPos AMBER = new BlockPos(50, GROUND_Y + 1, 0);
    private static final int TINT_INDEX = 0;
    /** Blocks between a wall's front face and the camera, per picture. */
    private static final double EQUAL_WALL_DISTANCE = 5D;
    private static final double GRID_DISTANCE = 7D;
    private static final double AMBER_DISTANCE = 4D;
    private static final int GRID_WIDTH = 14;
    private static final int AMBER_WIDTH = 5;
    /** The 100 % level is the overlay's own file, outside the opacity copy folders. */
    private static final int FULL_OPACITY = 100;
    private static final String OPACITY_FOLDER = "block/fossil_overlay_opacity/";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(FossilOreLookClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("weather clear");
            List<Placed> placed = world.getServer().computeOnServer(
                    server -> buildWalls(server.overworld()));
            world.getConnection().waitForClientboundPackets();
            context.waitTicks(2);
            context.runOnClient(client -> checkClient(client, placed));

            photograph(context, world, "f1_1_ore_sixteen_equal",
                    new Wall(EQUAL_WALL, WALL_SIZE, WALL_SIZE), EQUAL_WALL_DISTANCE);
            photograph(context, world, "f1_1_ore_quality_grid",
                    new Wall(GRID, GRID_WIDTH, GRID_HOSTS.size()), GRID_DISTANCE);
            photograph(context, world, "f1_1_ore_amber", new Wall(AMBER, AMBER_WIDTH, 1),
                    AMBER_DISTANCE);
        }
    }

    private static List<Placed> buildWalls(ServerLevel level) {
        List<Placed> placed = new ArrayList<>();
        // The plan's wall shows one state 16 times; the T. rex skull is the original ore art.
        BlockState equal = FossilBlocks.state(Constants.modLoc("tyrannosaurus_rex"),
                FossilBase.STONE, FossilPiece.TYRANNOSAURUS_SKULL.getSerializedName(),
                Quality.COMMON, BiomeGroup.DESERT);
        require(equal != null, "No stone T. rex skull ore state");
        for (int row = 0; row < WALL_SIZE; row++) {
            for (int column = 0; column < WALL_SIZE; column++) {
                placed.add(place(level, EQUAL_WALL.offset(column, row, 0), equal));
            }
        }
        for (int hostRow = 0; hostRow < GRID_HOSTS.size(); hostRow++) {
            FossilBase host = GRID_HOSTS.get(hostRow);
            int y = GRID_HOSTS.size() - 1 - hostRow;
            for (int group = 0; group < GRID_PIECES.size(); group++) {
                for (Quality quality : Quality.values()) {
                    int x = group * (Quality.values().length + 1) + quality.getValue() - 1;
                    placed.add(place(level, GRID.offset(x, y, 0),
                            fossil(host, GRID_PIECES.get(group), quality)));
                }
            }
        }
        int column = 0;
        for (FossilBase host : FossilBase.values()) {
            BlockState amber = FossilBlocks.amber(host).defaultBlockState();
            placed.add(place(level, AMBER.offset(column, 0, 0), amber));
            column += 2;
        }
        return List.copyOf(placed);
    }

    private static BlockState fossil(FossilBase host, FossilPiece piece, Quality quality) {
        BlockState state = FossilBlocks.state(SPECIES, host, piece.getSerializedName(), quality,
                BiomeGroup.DESERT);
        require(state != null, "No " + host.getName() + " Velociraptor ore for " + piece);
        return state;
    }

    private static Placed place(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        BlockState stored = level.getBlockState(pos);
        require(stored == state, "Server holds " + stored + " at " + pos + " in place of " + state);
        return new Placed(pos.immutable(), state);
    }

    private static void checkClient(Minecraft client, List<Placed> placed) {
        BlockStateModelSet models = client.getModelManager().getBlockStateModelSet();
        Set<Integer> equalWallLevels = new HashSet<>();
        for (Placed block : placed) {
            BlockState shown = client.level.getBlockState(block.pos());
            require(shown == block.state(), "Client shows " + shown + " at " + block.pos()
                    + " in place of " + block.state());
            BlockStateModel model = models.get(block.state());
            require(model != models.missingModel(), "Missing block model for " + block.state());
            int opacity = checkModelTextures(block, model);
            if (isInEqualWall(block.pos())) {
                equalWallLevels.add(opacity);
            }
        }
        // GUESS: at least 2 of the 4 levels over 16 blocks. With equal weights (N4) all 16 on one
        // level has a chance of 4 in 4^16; one level means the variants ignore the position.
        require(equalWallLevels.size() > 1,
                "The 16 equal ores all draw opacity level " + equalWallLevels);
        checkSprites(client.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS));
        checkTints(client, placed);
    }

    /**
     * A fossil ore draws two parts: its host stone and the overlay of its piece and quality. The
     * overlay part's particle is its overlay texture (any opacity copy). An amber ore is one
     * model whose particle is its host stone.
     */
    private static int checkModelTextures(Placed block, BlockStateModel model) {
        BlockState state = block.state();
        if (state.getBlock() instanceof AmberOreBlock) {
            Identifier expected = Identifier.withDefaultNamespace(
                    "block/" + amberHost(state.getBlock()).getName());
            Identifier particle = model.particleMaterial().sprite().contents().name();
            require(particle.equals(expected), state + " shows " + particle + ", not " + expected);
            return FULL_OPACITY;
        }
        FossilBlock fossil = (FossilBlock) state.getBlock();
        FossilPiece piece = state.getValue(fossil.piece());
        Quality quality = state.getValue(FossilBlock.QUALITY);
        String overlay = "/" + piece.folder() + "/" + quality.artFolder() + "/"
                + piece.getSerializedName();
        Identifier host = Identifier.withDefaultNamespace("block/" + fossil.base().getName());
        // As SectionCompiler and ModelBlockRenderer do: one random reseeded per block position.
        RandomSource random = RandomSource.createThreadLocalInstance(0L);
        random.setSeed(state.getSeed(block.pos()));
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(random, parts);
        boolean hasHost = false;
        int opacity = -1;
        for (BlockStateModelPart part : parts) {
            Identifier texture = part.particleMaterial().sprite().contents().name();
            hasHost |= texture.equals(host);
            if (texture.getNamespace().equals(Constants.MODID)
                    && texture.getPath().endsWith(overlay)) {
                opacity = opacityLevel(texture.getPath());
            }
        }
        require(hasHost && opacity > 0, state + " at " + block.pos() + " lacks its host " + host
                + " or its overlay " + overlay + " among " + parts.size() + " model parts");
        return opacity;
    }

    /** The opacity percent of an overlay texture path: a copy's folder level, or 100. */
    private static int opacityLevel(String path) {
        if (!path.startsWith(OPACITY_FOLDER)) {
            return FULL_OPACITY;
        }
        int end = path.indexOf('/', OPACITY_FOLDER.length());
        return Integer.parseInt(path.substring(OPACITY_FOLDER.length(), end));
    }

    private static boolean isInEqualWall(BlockPos pos) {
        int column = pos.getX() - EQUAL_WALL.getX();
        int row = pos.getY() - EQUAL_WALL.getY();
        return pos.getZ() == EQUAL_WALL.getZ() && column >= 0 && column < WALL_SIZE && row >= 0
                && row < WALL_SIZE;
    }

    private static FossilBase amberHost(Block block) {
        for (FossilBase host : FossilBase.values()) {
            if (FossilBlocks.amber(host) == block) {
                return host;
            }
        }
        throw new IllegalStateException("Amber ore " + block + " has no registered host");
    }

    private static void checkSprites(TextureAtlas blocks) {
        for (FossilPiece piece : GRID_PIECES) {
            for (Quality quality : Quality.values()) {
                requireSprite(blocks, piece.texturePath(quality));
                for (int opacity : OPACITY_COPIES) {
                    requireSprite(blocks, "block/fossil_overlay_opacity/" + opacity + "/"
                            + piece.folder() + "/" + quality.artFolder() + "/"
                            + piece.getSerializedName());
                }
            }
        }
        requireSprite(blocks, FossilPiece.TYRANNOSAURUS_SKULL.texturePath(Quality.COMMON));
        requireSprite(blocks, "block/fossil_overlay/amber/amber_ore_layer");
    }

    private static void requireSprite(TextureAtlas atlas, String path) {
        Identifier id = Constants.modLoc(path);
        require(atlas.getSprite(id) != atlas.missingSprite(), "Block atlas lacks sprite " + id);
    }

    private static void checkTints(Minecraft client, List<Placed> placed) {
        Set<Integer> sandstone = new HashSet<>();
        Set<Integer> deepslate = new HashSet<>();
        for (Placed block : placed) {
            BlockTintSource tint = client.getBlockColors().getTintSource(block.state(), TINT_INDEX);
            if (block.state().getBlock() instanceof AmberOreBlock) {
                require(tint == null,
                        "Amber ore has a tint source; its layer must keep its colours");
                continue;
            }
            require(tint != null, "No tint source for fossil ore " + block.state());
            int colour = tint.colorInWorld(block.state(), client.level, block.pos());
            FossilBase host = ((FossilBlock) block.state().getBlock()).base();
            if (host == FossilBase.SANDSTONE) {
                sandstone.add(colour);
            } else if (host == FossilBase.DEEPSLATE) {
                deepslate.add(colour);
            }
        }
        // GUESS: more than one tint among 12 blocks per row. The strength is a hash of the
        // position in 91 steps; one tint for all 12 would mean the strength ignores the position.
        require(sandstone.size() > 1, "All sandstone ores have one tint " + sandstone);
        require(deepslate.size() > 1, "All deepslate ores have one tint " + deepslate);
    }

    /**
     * Teleports the player south of the wall, eyes level with its middle, facing its front (south)
     * face, and takes the picture with the HUD and the hand hidden.
     */
    private static void photograph(ClientGameTestContext context, TestSingleplayerContext world,
                                   String name, Wall wall, double distance) {
        double centreX = wall.origin().getX() + wall.width() / 2D;
        double centreY = wall.origin().getY() + wall.height() / 2D;
        double face = wall.origin().getZ() + 1D;
        world.getServer().runCommand(String.format(Locale.ROOT,
                "execute anchored eyes run tp @p %.2f %d %.2f facing %.2f %.2f %.2f", centreX,
                GROUND_Y, face + distance, centreX, centreY, face));
        world.getConnection().waitForClientboundPackets();
        world.getConnection().waitForChunksRender();
        context.waitTicks(2);
        setHudHidden(context, true);
        try {
            ClientGameTestScreenshots.capture(context, name);
        } finally {
            setHudHidden(context, false);
        }
    }

    private static void setHudHidden(ClientGameTestContext context, boolean hidden) {
        context.runOnClient(client -> {
            if (client.gui.hud.isHidden() != hidden) {
                client.gui.hud.toggle();
            }
        });
        context.waitTicks(1);
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }

    private record Placed(BlockPos pos, BlockState state) {
    }

    /** A wall in the x-y plane: its lowest west block, its width along +x, its height. */
    private record Wall(BlockPos origin, int width, int height) {
    }
}
