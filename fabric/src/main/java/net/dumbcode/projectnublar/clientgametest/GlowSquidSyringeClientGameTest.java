package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F1.4c P2 (D590). A survival player draws from a Glow Squid and from a Squid with a syringe (the
 * crosshair on the mob and the right mouse button), builds nothing, walks into a closed stone room
 * at midnight, hangs two item frames on its wall with right-clicks and puts each filled syringe
 * into a frame with a right-click.
 *
 * <p>Code checks: each draw gives a syringe with that donor's DNA; each frame holds its syringe on
 * the server. The faces of the Glow Squid's syringe, in the inventory and in an item frame, use
 * exactly {@code item/syringe_blood_glow} and {@code item/syringe_fill_glow}; every face of {@code
 * item/syringe_fill_glow} has light emission 15 and no other face has any. The Squid's syringe uses
 * only {@code item/syringe_blood_blue}, and none of its faces has light emission. The room has no
 * block light and no sky light at the frames when the dark picture is taken.
 *
 * <p>Pictures, the player in the room facing the wall with the two frames side by side, the Glow
 * Squid's syringe in the left frame and the Squid's in the right frame:
 *
 * <ul>
 *   <li>{@code f14c_p02_glow_dark.png}: midnight, the room closed. Everything is near black; only
 *       the Glow Squid's fill, a short diagonal line of bright blue in the left frame, is bright.
 *       The rest of both syringes and the whole Squid syringe are dark. The fill shows no dark
 *       patch. The HUD is hidden (F1).
 *   <li>{@code f14c_p02_glow_day.png}: noon, the room's roof gone. Both syringes are lit: the Glow
 *       Squid's fill is a brighter, lighter blue than the plain blue fill of the Squid's syringe
 *       beside it. The barrels, plungers and needles look the same.
 * </ul>
 */
public final class GlowSquidSyringeClientGameTest implements FabricClientGameTest {
    private static final Identifier GLOW_SPRITE = Constants.modLoc("item/syringe_blood_glow");
    private static final Identifier GLOW_FILL = Constants.modLoc("item/syringe_fill_glow");
    private static final Identifier BLUE_SPRITE = Constants.modLoc("item/syringe_blood_blue");
    private static final int FULL_LIGHT = 15;
    private static final BlockPos GLOW_SQUID = new BlockPos(-4, -60, -6);
    private static final BlockPos SQUID = new BlockPos(4, -60, -6);
    private static final int FRAMES_SLOT = 8;

    /** The wall that holds the frames, the room's south wall. */
    private static final int WALL_Z = 12;

    private static final int FRAME_Y = -59;
    private static final BlockPos LEFT_WALL = new BlockPos(1, FRAME_Y, WALL_Z);
    private static final BlockPos RIGHT_WALL = new BlockPos(-1, FRAME_Y, WALL_Z);

    /** The player's feet in the room, 2.5 blocks from the frames: inside the entity reach. */
    private static final Vec3 STAND = new Vec3(0.5, -60, 9.5);

    private static final int LIGHT_TICKS = 40;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            SyringeScene syringes = new SyringeScene(context, world);
            PlayerInput input = new PlayerInput(context, world);
            syringes.survival();
            syringes.scene.give(
                    Map.of(
                            SyringeScene.HAND_SLOT,
                            new ItemStack(ItemInit.SYRINGE.get(), 2),
                            FRAMES_SLOT,
                            new ItemStack(Items.ITEM_FRAME, 2)));
            syringes.select(SyringeScene.HAND_SLOT);
            int glowSlot = draw(syringes, EntityTypes.GLOW_SQUID, GLOW_SQUID);
            int squidSlot = draw(syringes, EntityTypes.SQUID, SQUID);
            context.runOnClient(client -> {
                checkGlowFaces(client, client.player.getInventory().getItem(glowSlot));
                checkPlainFaces(client, client.player.getInventory().getItem(squidSlot));
            });

            input.command("time set midnight");
            input.command("fill -3 -61 5 3 -57 12 minecraft:stone hollow");
            world.getConnection().waitForChunksRender();
            syringes.select(FRAMES_SLOT);
            input.useOn(STAND, LEFT_WALL, Direction.NORTH);
            input.useOn(STAND, RIGHT_WALL, Direction.NORTH);
            UUID left = frameAt(world, LEFT_WALL);
            UUID right = frameAt(world, RIGHT_WALL);
            frame(input, syringes, glowSlot, left);
            frame(input, syringes, squidSlot, right);
            requireFramed(world, left, EntityTypes.GLOW_SQUID);
            requireFramed(world, right, EntityTypes.SQUID);
            context.runOnClient(client -> {
                ItemFrame glowFrame = (ItemFrame) client.level.getEntity(left);
                require(glowFrame != null, "The client lacks the Glow Squid's frame");
                checkGlowFaces(client, glowFrame.getItem());
            });

            input.stand(STAND, new Vec3(0.5, FRAME_Y + 0.5, WALL_Z));
            context.waitTicks(LIGHT_TICKS);
            world.getConnection().waitForChunksRender();
            captureDark(syringes);

            input.command("time set noon");
            input.command("fill -2 -57 6 2 -57 11 minecraft:air");
            context.waitTicks(LIGHT_TICKS);
            world.getConnection().waitForChunksRender();
            syringes.scene.capture("f14c_p02_glow_day");
        }
    }

    /** Requires no light at the frames and saves the dark picture with the HUD hidden by F1. */
    private static void captureDark(SyringeScene syringes) {
        ClientGameTestContext context = syringes.context;
        context.runOnClient(client -> {
            BlockPos front = LEFT_WALL.north();
            int light = client.level.getMaxLocalRawBrightness(front);
            require(light == 0, "The closed room has light " + light + " at the frames");
        });
        // The player hides the HUD with F1, so the hotbar adds no light to the dark picture.
        context.getInput().pressKey(GLFW.GLFW_KEY_F1);
        context.waitFor(client -> client.gui.hud.isHidden());
        syringes.scene.capture("f14c_p02_glow_dark");
        context.getInput().pressKey(GLFW.GLFW_KEY_F1);
        context.waitFor(client -> !client.gui.hud.isHidden());
    }

    /** Uses the held syringe on a new mob of the type; returns the filled syringe's slot. */
    private static int draw(SyringeScene syringes, EntityType<? extends Mob> type, BlockPos at) {
        UUID id = syringes.spawn(type, at);
        List<Integer> before = syringes.slots(stack -> stack.has(DataComponentInit.DNA_DATA.get()));
        syringes.use(id);
        List<Integer> after = syringes.slots(stack -> stack.has(DataComponentInit.DNA_DATA.get()));
        int slot =
                after.stream()
                        .filter(s -> !before.contains(s))
                        .findFirst()
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "The draw from " + type + " gave no filled syringe"));
        ItemStack filled = syringes.stack(slot);
        require(
                DNAData.fromStack(filled).getEntityType() == type,
                "The draw from " + type + " gave " + filled.getComponents());
        syringes.awaitClientSlot(slot, filled);
        return slot;
    }

    /** Returns the item frame that hangs in front of a wall block on the server. */
    private static UUID frameAt(TestSingleplayerContext world, BlockPos wall) {
        return world.getServer()
                .computeOnServer(server -> {
                    List<ItemFrame> frames =
                            server.overworld()
                                    .getEntitiesOfClass(ItemFrame.class, new AABB(wall.north()));
                    require(
                            frames.size() == 1,
                            "The right-click on " + wall + " hung " + frames.size() + " frames");
                    return frames.getFirst().getUUID();
                });
    }

    /** Selects the syringe's hotbar slot and puts it into the frame with a right-click. */
    private static void frame(PlayerInput input, SyringeScene syringes, int slot, UUID frame) {
        require(slot < 9, "The filled syringe is in slot " + slot + ", out of the hotbar");
        syringes.select(slot);
        input.context.waitFor(client -> client.level.getEntity(frame) instanceof ItemFrame);
        input.useOnEntity(STAND, frame);
    }

    private static void requireFramed(
            TestSingleplayerContext world, UUID frame, EntityType<?> donor) {
        world.getServer()
                .runOnServer(server -> {
                    var entity = server.overworld().getEntity(frame);
                    require(entity instanceof ItemFrame, "The frame " + frame + " is gone");
                    ItemStack held = ((ItemFrame) entity).getItem();
                    require(
                            held.is(ItemInit.SYRINGE.get())
                                    && DNAData.fromStack(held).getEntityType() == donor,
                            "The frame holds " + held + ", not the syringe of " + donor);
                });
    }

    /**
     * Requires the two glow sprites, full light on every face of the bright fill and none on the
     * others, in the inventory and in an item frame. Client thread only.
     */
    private static void checkGlowFaces(Minecraft client, ItemStack stack) {
        for (ItemDisplayContext display :
                List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIXED)) {
            List<BakedQuad> quads = ItemQuads.of(client, stack, display);
            require(
                    ItemQuads.sprites(quads).equals(Set.of(GLOW_SPRITE, GLOW_FILL)),
                    "The Glow Squid's syringe draws "
                            + ItemQuads.sprites(quads)
                            + " in "
                            + display);
            int bright = 0;
            for (BakedQuad quad : quads) {
                boolean fill = quad.materialInfo().sprite().contents().name().equals(GLOW_FILL);
                int light = quad.materialInfo().lightEmission();
                require(
                        fill ? light == FULL_LIGHT : light == 0,
                        "A face of "
                                + quad.materialInfo().sprite().contents().name()
                                + " has light emission "
                                + light
                                + " in "
                                + display);
                if (fill) {
                    bright++;
                }
            }
            require(bright > 0, "The Glow Squid's syringe draws no bright fill in " + display);
        }
    }

    /** Requires the plain blue sprite and no light emission on any face. Client thread only. */
    private static void checkPlainFaces(Minecraft client, ItemStack stack) {
        List<BakedQuad> quads = ItemQuads.of(client, stack);
        require(
                ItemQuads.sprites(quads).equals(Set.of(BLUE_SPRITE)),
                "The Squid's syringe draws " + ItemQuads.sprites(quads));
        for (BakedQuad quad : quads) {
            require(
                    quad.materialInfo().lightEmission() == 0,
                    "A face of the Squid's syringe has light emission "
                            + quad.materialInfo().lightEmission());
        }
    }
}
