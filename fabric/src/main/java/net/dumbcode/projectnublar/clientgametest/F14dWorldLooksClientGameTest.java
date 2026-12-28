package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.SequencerScreensClientGameTest.sequencer;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.client.sequencer.SequencerScreenState;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * F1.4d placed blocks and item models.
 *
 * <p>{@code f14d_ores} shows three pairs of fossil and amber faces in water, in stone, deepslate
 * and sandstone, with no flowing streaks. {@code f14d_cables} shows copper joined to gold. {@code
 * f14d_processor_empty} shows a translucent skull on the powered left screen and {@code
 * f14d_processor_fossil} a solid fossil in its place.
 *
 * <p>{@code f14d_hotbar} shows glow, red, blue, yellow, embryo and empty syringes with tips at top
 * left. {@code f14d_glow} shows one luminous blue fill and a dark barrel in the hand.
 *
 * <p>{@code f14d_plain_closed}, {@code f14d_plain_half}, {@code f14d_plain_open} and {@code
 * f14d_red_closed}, {@code f14d_red_half}, {@code f14d_red_open} show each powered cabinet from the
 * same spot. The door swings out, with the original paint, trim and brightness throughout each
 * series. {@code f14d_plain_after} and {@code f14d_red_after} show the first closing tick after
 * leaving the screen, with no flash or colour change on the computer housing.
 */
public final class F14dWorldLooksClientGameTest implements FabricClientGameTest {
    private static final DataTicket<ScreenState> SCREENS =
            DataTicket.create("projectnublar_machine_screen_state", ScreenState.class);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = ProcessorScene.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            cables(fixture);
            ores(fixture);
            syringes(new SyringeScene(context, world));
        }
        try (var world = ProcessorScene.createWorld(context)) {
            processor(new ProcessorScene(context, world));
        }
        try (var world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            world.getServer()
                    .runOnServer(server ->
                            MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER));
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            try (Restore hidden = new ProcessorScene(context, world).hideReadouts()) {
                doors(fixture, null, "f14d_plain_");
                fixture.hold(new ItemStack(Items.DYE.pick(DyeColor.RED)));
                fixture.use(MASTER, Direction.NORTH);
                fixture.hold(ItemStack.EMPTY);
                doors(fixture, DyeColor.RED, "f14d_red_");
            }
        }
    }

    private static Block cable(int index) {
        return index < 3 ? BlockInit.POWER_CONDUIT.get() : BlockInit.GOLD_POWER_CONDUIT.get();
    }

    private static void cables(Fixture fixture) {
        fixture.world
                .getServer()
                .runOnServer(server -> {
                    for (int i = 0; i < 6; i++) {
                        var pos = new BlockPos(i + 2, -60, 0);
                        var level = server.overworld();
                        level.setBlockAndUpdate(
                                pos,
                                Block.updateFromNeighbourShapes(
                                        cable(i).defaultBlockState(), level, pos));
                    }
                });
        fixture.view(4.5, -60, -4.5, 0.5);
        fixture.context.runOnClient(client -> {
            for (int i = 0; i < 6; i++) {
                var pos = new BlockPos(i + 2, -60, 0);
                var state = client.level.getBlockState(pos);
                require(
                        state.is(cable(i))
                                && state.getValue(PipeBlock.WEST) == (i > 0)
                                && state.getValue(PipeBlock.EAST) == (i < 5),
                        "Wrong cable or connection at " + pos);
                GeneratorLookClientGameTest.requireInView(client, pos);
            }
        });
        fixture.capture("f14d_cables");
    }

    private static void ores(Fixture fixture) {
        fixture.command("fill -2 -60 -7 10 -56 2 minecraft:water");
        var hosts = FossilBase.values();
        require(hosts.length == 3, "Expected three host stones");
        fixture.world
                .getServer()
                .runOnServer(server -> {
                    for (int i = 0; i < hosts.length; i++) {
                        var fossil =
                                FossilBlocks.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), hosts[i]);
                        require(fossil != null, "Missing ore for " + hosts[i]);
                        server.overworld()
                                .setBlockAndUpdate(
                                        new BlockPos(2 + i * 2, -59, 0),
                                        fossil.defaultBlockState());
                        server.overworld()
                                .setBlockAndUpdate(
                                        new BlockPos(3 + i * 2, -59, 0),
                                        FossilBlocks.amber(hosts[i]).defaultBlockState());
                    }
                });
        fixture.view(4.5, -60, -4.5, 1.5);
        fixture.context.waitFor(client -> client.player.isUnderWater());
        // The fill replaces the cables: give the game a second to draw the new section.
        fixture.context.waitTicks(20);
        fixture.world.getConnection().waitForChunksRender();
        fixture.context.runOnClient(client -> {
            for (int i = 0; i < 6; i++) {
                var pos = new BlockPos(2 + i, -59, 0);
                var host = hosts[i / 2];
                var expected =
                        i % 2 == 0
                                ? FossilBlocks.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), host)
                                : FossilBlocks.amber(host);
                var state = client.level.getBlockState(pos);
                require(
                        state.getBlock() == expected
                                && state.canOcclude()
                                && client.level.getBlockState(pos.north()).is(Blocks.WATER)
                                && client.level.getFluidState(pos.north()).isSource()
                                && client.level.getFluidState(pos.above()).isSource(),
                        "Missing submerged solid ore at " + pos);
                GeneratorLookClientGameTest.requireInView(client, pos);
            }
        });
        fixture.capture("f14d_ores");
    }

    private static void processor(ProcessorScene scene) {
        var frames = ProcessorScreensClientGameTest.frames(scene);
        scene.place(MASTER);
        scene.power(MASTER);
        scene.powerUp(MASTER);
        try (Restore hidden = scene.hideReadouts();
                Restore close = ProcessorScreensClientGameTest.closeUp(frames)) {
            frames.awaitMetersLoaded();
            scene.context.runOnClient(client -> {
                var machine = ProcessorScene.machine(client.level, MASTER);
                require(
                        machine.isPowered()
                                && !machine.isDark()
                                && machine.getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty()
                                && Pictures.submittedItemSprites(client, MASTER).isEmpty(),
                        "Processor must be lit with an empty glass");
                checkGlass(client, machine, false);
            });
            scene.captureMachine("f14d_processor_empty");
            var skull = FossilItem.pristineRexSkull();
            scene.change(machine -> machine.setItem(ProcessorBlockEntity.SLOT_INPUT, skull.copy()));
            var sprites =
                    scene.context.computeOnClient(client ->
                            ItemQuads.sprites(
                                    ItemQuads.of(client, skull, ItemDisplayContext.FIXED)));
            require(!sprites.isEmpty(), "No fossil sprite");
            scene.context.waitFor(client ->
                    ProcessorScene.machine(client.level, MASTER).isPowered()
                            && Pictures.submittedItemSprites(client, MASTER).equals(sprites));
            scene.context.runOnClient(client ->
                    checkGlass(client, ProcessorScene.machine(client.level, MASTER), true));
            scene.captureMachine("f14d_processor_fossil");
        }
    }

    // Observe the two quads produced by ProcessorScreens.coversModelSkull and skullAlpha.
    private static void checkGlass(Minecraft client, ProcessorBlockEntity machine, boolean filled) {
        var dispatcher = client.getBlockEntityRenderDispatcher();
        var state =
                dispatcher.tryExtractRenderState(
                        machine,
                        client.getDeltaTracker().getGameTimeDeltaPartialTick(false),
                        null,
                        true);
        require(state != null, "Missing processor render state");
        var tasks = new SubmitNodeStorage();
        var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        dispatcher.submit(state, new PoseStack(), tasks, camera);
        var glass = new Glass();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, ordered) -> {
                    if (submit instanceof CustomFeatureRenderer.Submit custom) {
                        glass.read(custom);
                    }
                }));
        require(glass.backings == 1, "Expected one opaque cover over the model skull");
        require(glass.skulls == (filled ? 0 : 1), "Wrong ghost skull count " + glass.skulls);
    }

    /** Identify each left glass layer by all four corners on the 128-pixel processor texture. */
    private static final class Glass implements VertexConsumer {
        private int backings;
        private int skulls;
        private int vertices;
        private int alpha;
        private boolean backing;
        private boolean skull;
        private boolean opaque;
        private boolean translucent;

        void read(CustomFeatureRenderer.Submit custom) {
            this.vertices = 0;
            this.backing = true;
            this.skull = true;
            this.opaque = true;
            this.translucent = true;
            custom.customGeometryRenderer().render(custom.pose(), this);
            if (this.vertices == 4 && this.backing) {
                require(this.opaque, "The painted model skull shows through the cover");
                this.backings++;
            }
            if (this.vertices == 4 && this.skull) {
                require(this.translucent, "Expected 60% opacity on the empty processor skull");
                this.skulls++;
            }
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int left = Math.round(u * 128) - (this.vertices >= 2 ? 10 : 0);
            int top = Math.round(v * 128) - (this.vertices == 1 || this.vertices == 2 ? 8 : 0);
            this.backing &= left == 84 && top == 8;
            this.skull &= left == 83 && top == 76;
            this.opaque &= this.alpha == 255;
            this.translucent &= Math.abs(this.alpha - 0.6 * 255) < 1;
            this.vertices++;
            return this;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.alpha = -1;
            return this;
        }

        @Override
        public VertexConsumer setColor(int colour) {
            this.alpha = colour >>> 24;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.alpha = alpha;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }

    static ItemStack blood(EntityType<?> type, @Nullable String variant) {
        var sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1);
        if (variant != null) {
            sample.setVariant(variant);
        }
        var stack = new ItemStack(ItemInit.SYRINGE.get());
        sample.saveTo(stack);
        return stack;
    }

    private static void syringes(SyringeScene test) {
        var embryo = new ItemStack(ItemInit.SYRINGE.get());
        embryo.set(DataComponentInit.EMBRYO.get(), true);
        embryo.set(DataComponentInit.EMBRYO_DONOR.get(), EntityTypes.COW);
        var glow = blood(EntityTypes.GLOW_SQUID, null);
        test.scene.command("tp @p 0.5 -60 15.5 0 0");
        test.scene.give(
                Map.of(
                        0,
                        glow,
                        1,
                        blood(EntityTypes.COW, null),
                        2,
                        blood(EntityTypes.SQUID, null),
                        3,
                        blood(EntityTypes.BEE, null),
                        4,
                        embryo,
                        5,
                        new ItemStack(ItemInit.SYRINGE.get())));
        test.select(0);
        test.context.waitTicks(10);
        test.context.runOnClient(client -> {
            var inv = client.player.getInventory();
            SyringeScene.requireSprite(client, inv.getItem(1), "item/syringe_blood");
            SyringeScene.requireSprite(client, inv.getItem(2), "item/syringe_blood_blue");
            SyringeScene.requireSprite(client, inv.getItem(3), "item/syringe_blood_yellow");
            SyringeScene.requireSprite(client, inv.getItem(4), "item/syringe_embryo");
            SyringeScene.requireSprite(client, inv.getItem(5), "item/syringe");
            require(
                    ItemStack.matches(inv.getItem(0), glow) && !client.gui.hud.isHidden(),
                    "Missing Glow Squid syringe or hidden hotbar");
        });
        test.scene.capture("f14d_hotbar");
        test.scene.command("time set midnight");
        test.scene.command("fill -3 -61 13 3 -56 19 minecraft:stone hollow");
        test.world.getConnection().waitForChunksRender();
        test.context.waitTicks(40);
        test.context.runOnClient(client -> {
            var hand = client.player.getMainHandItem();
            int light = client.level.getMaxLocalRawBrightness(client.player.blockPosition());
            require(
                    ItemStack.matches(hand, glow) && light == 0,
                    "Expected the Glow Squid syringe in darkness");
            var quads = ItemQuads.of(client, hand, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
            var fill = Constants.modLoc("item/syringe_fill_glow");
            require(
                    ItemQuads.sprites(quads)
                            .equals(Set.of(Constants.modLoc("item/syringe_blood_glow"), fill)),
                    "Missing glow layer in hand");
            for (var quad : quads) {
                var material = quad.materialInfo();
                boolean lit = material.sprite().contents().name().equals(fill);
                require(material.lightEmission() == (lit ? 15 : 0), "Wrong syringe light");
            }
        });
        test.scene.capture("f14d_glow");
    }

    /**
     * Shows the powered Sequencer at {@code MASTER} with its door shut, half open, open and at the
     * start of its way back.
     *
     * @param dye the colour of its base, or null for none
     */
    static void doors(Fixture fixture, @Nullable DyeColor dye, String prefix) {
        var context = fixture.context;
        fixture.view(4.5, -60, -3.5, 0.7);
        context.waitFor(client -> {
            var machine = sequencer(client.level);
            return machine.isPowered()
                    && !machine.isDark()
                    && !machine.screenOpen()
                    && hasRestLook(machine, dye)
                    && machine.dye().body() == dye
                    && MachineDyeCache.client().dye(MASTER).body() == dye;
        });
        fixture.world.getConnection().waitForChunksRender();
        context.runOnClient(client -> GeneratorLookClientGameTest.requireInView(client, MASTER));
        context.waitTicks(10);
        var closed = housing(fixture, prefix + "closed");
        SequencerFaultChipClientGameTest.open(fixture);
        var screen = context.computeOnClient(SequencerFaultChipClientGameTest::screen);
        context.waitFor(client ->
                sequencer(client.level).screenOpen()
                        && client.level.getGameTime() - sequencer(client.level).screenFlipGameTime()
                                >= 10);
        var frames =
                SequencerScreensClientGameTest.frames(new ProcessorScene(context, fixture.world));
        try (Restore frozen = frames.freeze()) {
            context.runOnClient(client -> client.gui.setScreen(null));
            Colour half;
            Colour open;
            try {
                half = door(fixture, dye, true, 3, 45.9F, prefix + "half");
                open = door(fixture, dye, true, 10, 90, prefix + "open");
            } finally {
                frames.restoreClock();
                context.runOnClient(client -> screen.onClose());
                fixture.sync();
            }
            frames.step(1);
            context.waitFor(client -> !sequencer(client.level).screenOpen());
            var after = door(fixture, dye, false, 1, 89.1F, prefix + "after");
            closed.compare(half, prefix + "half");
            closed.compare(open, prefix + "open");
            closed.compare(after, prefix + "after");
        }
        context.waitFor(client ->
                !sequencer(client.level).screenOpen() && hasRestLook(sequencer(client.level), dye));
    }

    /** At rest a plain Sequencer is its block model, and a dyed one is drawn by its renderer. */
    private static boolean hasRestLook(SequencerBlockEntity machine, @Nullable DyeColor dye) {
        return machine.getBlockState().getValue(MachineBlock.ANIMATED) == (dye != null);
    }

    private static Colour door(
            Fixture fixture,
            @Nullable DyeColor dye,
            boolean opening,
            int ticks,
            float angle,
            String name) {
        fixture.context.runOnClient(client -> {
            var machine = sequencer(client.level);
            ClientTime.set(client.level, machine.screenFlipGameTime() + ticks - 1);
            GeneratorLookClientGameTest.requireInView(client, MASTER);
            var state =
                    client.getBlockEntityRenderDispatcher()
                            .tryExtractRenderState(machine, 1, null, true);
            ScreenState screens = state == null ? null : state.getGeckolibData(SCREENS);
            require(
                    machine.isPowered()
                            && !machine.isDark()
                            && machine.screenOpen() == opening
                            && machine.getBlockState().getValue(MachineBlock.ANIMATED)
                            && machine.dye().body() == dye
                            && MachineDyeCache.client().dye(MASTER).body() == dye
                            && screens instanceof SequencerScreenState view
                            && Math.abs(view.doorAngle() - angle) < 0.01,
                    "Wrong door angle, paint or power at " + name);
        });
        return housing(fixture, name);
    }

    private record Colour(double red, double green, double blue) {
        void compare(Colour sample, String name) {
            require(
                    close(this.red, sample.red)
                            && close(this.green, sample.green)
                            && close(this.blue, sample.blue),
                    "Housing changed at " + name + " from " + this + " to " + sample);
        }

        private static boolean close(double before, double after) {
            return Math.abs(before - after) <= Math.max(1, before * 0.03);
        }
    }

    private static Colour housing(Fixture fixture, String name) {
        var image = Pictures.read(ClientGameTestScreenshots.capture(fixture.context, name));
        // The flat front of the computer above its projecting tray, east of the door.
        // Project the same strip of the model for every window size and field of view.
        var area =
                fixture.context.computeOnClient(client -> {
                    var camera = client.gameRenderer.mainCamera();
                    var matrix = camera.getViewRotationProjectionMatrix(new Matrix4f());
                    var eye = camera.position();
                    // A negative extent starts the union at the first projected point.
                    var rect = new java.awt.Rectangle(-1, -1);
                    for (double x : new double[] {4.12, 4.36}) {
                        for (double y : new double[] {-59.49, -59.40}) {
                            var clip =
                                    new Vector4f(
                                                    (float) (x - eye.x),
                                                    (float) (y - eye.y),
                                                    (float) (0.5 - eye.z),
                                                    1)
                                            .mul(matrix);
                            require(clip.w > 0, "Housing behind camera");
                            int column = Math.round((1 + clip.x / clip.w) * image.getWidth() / 2);
                            int row = Math.round((1 - clip.y / clip.w) * image.getHeight() / 2);
                            rect.add(column, row);
                        }
                    }
                    return rect;
                });
        int count = area.width * area.height;
        require(
                count >= 16 && image.getRaster().getBounds().contains(area),
                "Missing housing in " + name + " at " + area);
        double red = 0;
        double green = 0;
        double blue = 0;
        for (int y = area.y; y < area.y + area.height; y++) {
            for (int x = area.x; x < area.x + area.width; x++) {
                int pixel = image.getRGB(x, y);
                red += (pixel >>> 16) & 255;
                green += (pixel >>> 8) & 255;
                blue += pixel & 255;
            }
        }
        require(red + green + blue > 0, "Black housing in " + name);
        return new Colour(red / count, green / count, blue / count);
    }
}
