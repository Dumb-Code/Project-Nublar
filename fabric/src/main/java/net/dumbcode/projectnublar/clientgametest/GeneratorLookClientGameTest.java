package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.entity.ConduitBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Burning and empty Basic Generators at night.
 *
 * <p>{@code f111_p03_basic_generators}: the textured generator on the left lights the ground and
 * sends a smoke puff. The identical generator on the right is dark and has no smoke. Every visible
 * face uses its block texture.
 */
public final class GeneratorLookClientGameTest implements FabricClientGameTest {
    private static final BlockPos BURNING = Fixture.MASTER;
    // Separation keeps the second generator outside the first generator's block light.
    private static final BlockPos EMPTY = BURNING.east(GeneratorBlock.LIT_LIGHT + 1);
    private static final int SMOKE_INTERVAL_TICKS = 40;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            scene.place(BURNING, BlockInit.BASIC_GENERATOR.get());
            scene.place(EMPTY, BlockInit.BASIC_GENERATOR.get());
            scene.command("time set midnight");
            scene.view(11.5, -59, -9.5, 11.5, -59.5, 0.5);
            scene.fuel(BURNING, 1);
            world.getServer()
                    .waitFor(
                            server ->
                                    server.overworld().getBlockEntity(BURNING)
                                                    instanceof GeneratorBlockEntity generator
                                            && generator.smokePuffsSent() > 0,
                            SMOKE_INTERVAL_TICKS);
            context.waitFor(client ->
                    hasLight(client, BURNING, GeneratorBlock.LIT_LIGHT)
                            && hasLight(client, EMPTY, 0));
            capturePair(scene);
        }
    }

    private static void capturePair(Scene scene) {
        var server = scene.world.getServer();
        int puffs = server.computeOnServer(s -> generator(s.overworld(), BURNING).smokePuffsSent());
        server.waitFor(
                s ->
                        s.overworld().getBlockEntity(BURNING)
                                        instanceof GeneratorBlockEntity generator
                                && generator.smokePuffsSent() > puffs,
                2 * SMOKE_INTERVAL_TICKS);
        scene.world.getConnection().waitForClientboundPackets();
        server.runOnServer(s -> {
            var level = s.overworld();
            require(
                    generator(level, BURNING).burnTicksLeft() > 0,
                    "The lit generator has no burning coal");
            GeneratorBlockEntity empty = generator(level, EMPTY);
            require(
                    !empty.hasFuel() && empty.smokePuffsSent() == 0,
                    "The empty generator had fuel or sent smoke");
        });
        scene.context.runOnClient(client -> {
            require(
                    hasLight(client, BURNING, GeneratorBlock.LIT_LIGHT)
                            && hasLight(client, EMPTY, 0),
                    "The two Basic Generators do not show the expected lit and dark states");
            requireInView(client, BURNING);
            requireInView(client, EMPTY);
            requireTexturedModel(client, BURNING);
            requireTexturedModel(client, EMPTY);
        });
        scene.capture("f111_p03_basic_generators");
    }

    static GeneratorBlockEntity generator(BlockGetter level, BlockPos pos) {
        require(
                level.getBlockEntity(pos) instanceof GeneratorBlockEntity,
                "Missing generator block entity at " + pos);
        return (GeneratorBlockEntity) level.getBlockEntity(pos);
    }

    static TestConsumerBlockEntity consumer(BlockGetter level, BlockPos pos) {
        require(
                level.getBlockEntity(pos) instanceof TestConsumerBlockEntity,
                "Missing consumer block entity at " + pos);
        return (TestConsumerBlockEntity) level.getBlockEntity(pos);
    }

    static List<String> hoverLines(Minecraft client, BlockPos pos) {
        List<String> lines = new ArrayList<>();
        generator(client.level, pos)
                .addHoverLines(line -> lines.add(line.getString()), client.level.getGameTime());
        return List.copyOf(lines);
    }

    static boolean hasLight(Minecraft client, BlockPos pos, int light) {
        var state = client.level.getBlockState(pos);
        return state.is(BlockInit.BASIC_GENERATOR.get())
                && state.getValue(GeneratorBlock.LIT) == (light != 0)
                && state.getLightEmission() == light
                && client.level.getBrightness(LightLayer.BLOCK, pos) == light
                && client.level.getBrightness(LightLayer.BLOCK, pos.above())
                        == Math.max(0, light - 1);
    }

    static void requireInView(Minecraft client, BlockPos pos) {
        var camera = client.gameRenderer.mainCamera();
        require(
                camera.isInitialized() && camera.getCullFrustum().isVisible(new AABB(pos)),
                "Block at " + pos + " is outside the screenshot");
    }

    static Set<Identifier> requireTexturedModel(Minecraft client, BlockPos pos) {
        var models = client.getModelManager().getBlockStateModelSet();
        var state = client.level.getBlockState(pos);
        var model = models.get(state);
        require(model != models.missingModel(), "Missing model for " + state + " at " + pos);
        require(
                !model.particleMaterial()
                        .sprite()
                        .contents()
                        .name()
                        .equals(MissingTextureAtlasSprite.getLocation()),
                "Missing particle sprite for " + state + " at " + pos);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(state.getSeed(pos)), parts);
        require(!parts.isEmpty(), "No baked model parts for " + state + " at " + pos);
        Set<Identifier> textures = new HashSet<>();
        for (BlockStateModelPart part : parts) {
            collectTextures(part, null, textures);
            for (Direction face : Direction.values()) {
                collectTextures(part, face, textures);
            }
        }
        require(!textures.isEmpty(), "No textured quads for " + state + " at " + pos);
        return Set.copyOf(textures);
    }

    private static void collectTextures(
            BlockStateModelPart part, @Nullable Direction face, Set<Identifier> textures) {
        for (var quad : part.getQuads(face)) {
            Identifier sprite = quad.materialInfo().sprite().contents().name();
            require(
                    !sprite.equals(MissingTextureAtlasSprite.getLocation()),
                    "Missing atlas sprite on baked quad facing " + quad.direction());
            textures.add(sprite);
        }
    }

    /** Placement, camera and packet helpers for the power playtests. */
    static final class Scene {
        final ClientGameTestContext context;
        final TestSingleplayerContext world;
        final Fixture machines;

        Scene(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            this.machines = new Fixture(context, world);
        }

        void command(String command) {
            world.getServer().runCommand(command);
        }

        void place(BlockPos pos, Block block) {
            world.getServer()
                    .runOnServer(server -> {
                        var level = server.overworld();
                        var state =
                                Block.updateFromNeighbourShapes(
                                        block.defaultBlockState(), level, pos);
                        level.setBlockAndUpdate(pos, state);
                        require(
                                level.getBlockState(pos).is(block),
                                "Failed to place " + block + " at " + pos);
                    });
            if (block instanceof GeneratorBlock) {
                Fixture.waitForMachine(this.context, pos, block);
            }
        }

        void line(BlockPos first, int length) {
            world.getServer()
                    .runOnServer(server -> {
                        var level = server.overworld();
                        Block block = BlockInit.POWER_CONDUIT.get();
                        for (int offset = 0; offset < length; offset++) {
                            BlockPos pos = first.east(offset);
                            level.setBlockAndUpdate(
                                    pos,
                                    Block.updateFromNeighbourShapes(
                                            block.defaultBlockState(), level, pos));
                            require(
                                    level.getBlockEntity(pos) instanceof ConduitBlockEntity,
                                    "Missing conduit block entity at " + pos);
                        }
                    });
        }

        void fuel(BlockPos pos, int coal) {
            world.getServer()
                    .runOnServer(server ->
                            generator(server.overworld(), pos)
                                    .setItem(0, new ItemStack(Items.COAL, coal)));
        }

        void view(double x, double y, double z, double targetX, double targetY, double targetZ) {
            world.getServer()
                    .runOnServer(server -> {
                        var player = world.getConnection().getServerPlayer();
                        if (player.getAbilities().mayfly) {
                            player.getAbilities().flying = true;
                            player.onUpdateAbilities();
                        }
                    });
            command(
                    "execute anchored eyes run tp @p "
                            + x
                            + " "
                            + y
                            + " "
                            + z
                            + " facing "
                            + targetX
                            + " "
                            + targetY
                            + " "
                            + targetZ);
            world.getConnection().waitForClientboundPackets();
            world.getConnection().waitForChunksRender();
            context.waitTick();
        }

        void aim(BlockPos pos) {
            context.getInput().lookAt(pos);
            context.waitFor(client -> targets(client, pos));
        }

        void capture(String name) {
            ClientGameTestScreenshots.capture(context, name);
        }
    }

    static boolean targets(Minecraft client, BlockPos pos) {
        return client.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(pos);
    }
}
