package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * F1.2 P2 and F1.4c P13 (Task 18, D283). A survival player feeds a chicken wheat seeds and a turtle
 * seagrass with right-clicks, which puts each in love mode, then uses a syringe on each through the
 * client (crosshair and right mouse button). Each gives an Embryo Syringe that names its donor. The
 * player then draws blood from a cow, so the inventory holds the empty, the filled and the embryo
 * syringe.
 *
 * <p>Code checks, on the server: each feeding puts the animal in love; each embryo draw takes one
 * syringe from the hand and puts one new stack in the inventory with the {@code embryo} flag, the
 * donor {@code embryo_donor} of the animal's type and no DNA data; the animal keeps its health, has
 * no attacker and is still in love. On the client: the tooltip's name is "Embryo Syringe (Chicken)"
 * or "Embryo Syringe (Turtle)", the icon draws only {@code item/syringe_embryo}, and the open
 * inventory draws that name at the mouse. The game loaded the asset repository's embryo sprite as
 * F1.4d turned it (its SHA-256 is {@value #EMBRYO_SHA256}) and the atlas holds it at 16 x 16
 * pixels, the size of the syringe set. The empty syringe draws only {@code item/syringe} and the
 * cow's syringe only {@code item/syringe_blood}.
 *
 * <p>Pictures, the survival inventory over the flat daytime world:
 *
 * <ul>
 *   <li>{@code f12_p2_chicken_embryo.png}: the new embryo syringe sprite: the barrel, plunger and
 *       needle of the syringe set with a pink fill. The tooltip reads "Embryo Syringe (Chicken)".
 *   <li>{@code f12_p2_turtle_embryo.png}: the same embryo sprite. The tooltip reads "Embryo Syringe
 *       (Turtle)".
 *   <li>{@code f14c_p13_syringe_set.png}: no tooltip. The hotbar holds the empty syringe (a clear
 *       barrel), the two embryo syringes (pink fills) and the cow's syringe (a red fill), side by
 *       side: one shape, three fills.
 * </ul>
 */
public final class EmbryoSyringeClientGameTest implements FabricClientGameTest {
    private static final BlockPos CHICKEN = new BlockPos(2, -60, 2);
    private static final BlockPos TURTLE = new BlockPos(7, -60, 2);
    private static final BlockPos COW = new BlockPos(12, -60, 2);

    /** Two for the embryos, one for the cow and one that stays empty in the hand. */
    private static final int SYRINGES = 4;

    private static final int SEEDS_SLOT = 7;
    private static final int SEAGRASS_SLOT = 8;

    /**
     * The asset repository's sprite, a quarter turn clockwise, so the needle points up left: commit
     * 6555943c (F1.4d task A4, "Needle").
     */
    private static final String EMBRYO_SHA256 =
            "fb78b534b3c58c632f02aa4022ed7485487a7581bca572f6fc392466029b119b";

    private static final int SPRITE_PIXELS = 16;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            SyringeScene syringes = new SyringeScene(context, world);
            syringes.survival();
            syringes.scene.give(
                    Map.of(
                            SyringeScene.HAND_SLOT,
                            new ItemStack(ItemInit.SYRINGE.get(), SYRINGES),
                            SEEDS_SLOT,
                            new ItemStack(Items.WHEAT_SEEDS, 2),
                            SEAGRASS_SLOT,
                            new ItemStack(Items.SEAGRASS, 2)));
            syringes.select(SyringeScene.HAND_SLOT);
            UUID chicken = syringes.spawn(EntityTypes.CHICKEN, CHICKEN);
            UUID turtle = syringes.spawn(EntityTypes.TURTLE, TURTLE);
            context.runOnClient(EmbryoSyringeClientGameTest::checkEmbryoSprite);

            int chickenSlot = drawEmbryo(syringes, chicken, EntityTypes.CHICKEN, SEEDS_SLOT, 1);
            show(syringes, chickenSlot, "Embryo Syringe (Chicken)", "f12_p2_chicken_embryo");
            int turtleSlot = drawEmbryo(syringes, turtle, EntityTypes.TURTLE, SEAGRASS_SLOT, 2);
            show(syringes, turtleSlot, "Embryo Syringe (Turtle)", "f12_p2_turtle_embryo");
            showSet(syringes, syringes.spawn(EntityTypes.COW, COW));
        }
    }

    /**
     * Feeds the animal its food with a right-click, uses a syringe on it and returns the new
     * embryo's slot.
     */
    private static int drawEmbryo(
            SyringeScene syringes, UUID id, EntityType<?> donor, int foodSlot, int embryos) {
        syringes.select(foodSlot);
        syringes.use(id);
        int love =
                syringes.world
                        .getServer()
                        .computeOnServer(server -> {
                            require(
                                    syringes.mob(id) instanceof Animal,
                                    donor + " is not an animal");
                            Animal animal = (Animal) syringes.mob(id);
                            require(
                                    animal.isInLove(),
                                    "The food did not put " + donor + " in love");
                            return animal.getInLoveTime();
                        });
        syringes.select(SyringeScene.HAND_SLOT);
        float before = syringes.health(id);
        List<Integer> old = embryoSlots(syringes);
        syringes.use(id);

        List<Integer> slots = embryoSlots(syringes);
        require(
                slots.size() == embryos,
                "Expected " + embryos + " embryo syringes, found " + slots);
        int slot = slots.stream().filter(s -> !old.contains(s)).findFirst().orElseThrow();
        ItemStack embryo = syringes.stack(slot);
        require(
                embryo.is(ItemInit.SYRINGE.get())
                        && embryo.getCount() == 1
                        && Boolean.TRUE.equals(embryo.get(DataComponentInit.EMBRYO.get()))
                        && embryo.get(DataComponentInit.EMBRYO_DONOR.get()) == donor
                        && !embryo.has(DataComponentInit.DNA_DATA.get()),
                "The use on " + donor + " gave " + embryo + " with " + embryo.getComponents());
        ItemStack hand = syringes.stack(SyringeScene.HAND_SLOT);
        require(
                hand.is(ItemInit.SYRINGE.get())
                        && hand.getCount() == SYRINGES - embryos
                        && !hand.has(DataComponentInit.EMBRYO.get()),
                "The hand holds " + hand + " after " + embryos + " embryo draws");
        syringes.world
                .getServer()
                .runOnServer(server -> {
                    Animal animal = (Animal) syringes.mob(id);
                    require(
                            animal.getHealth() == before,
                            donor + " has " + animal.getHealth() + " HP, not " + before);
                    require(animal.getLastHurtByMob() == null, donor + " was hurt by the draw");
                    // The love timer only counts down; a draw that ended love mode would zero it.
                    require(
                            animal.isInLove() && animal.getInLoveTime() <= love,
                            donor + " left love mode: " + animal.getInLoveTime() + " of " + love);
                });
        syringes.awaitClientSlot(slot, embryo);
        return slot;
    }

    private static List<Integer> embryoSlots(SyringeScene syringes) {
        return syringes.slots(stack -> stack.has(DataComponentInit.EMBRYO.get()));
    }

    private static void show(SyringeScene syringes, int slot, String name, String picture) {
        syringes.context.runOnClient(client -> {
            ItemStack shown = client.player.getInventory().getItem(slot);
            List<String> lines = SyringeScene.tooltip(client, shown);
            require(
                    !lines.isEmpty() && lines.getFirst().equals(name),
                    "The embryo tooltip is " + lines + ", not " + name);
            SyringeScene.requireSprite(client, shown, "item/syringe_embryo");
        });
        syringes.showTooltip(slot, List.of(name), picture);
    }

    /** Requires that the game loaded the turned embryo sprite of F1.4d at 16 x 16 pixels. */
    private static void checkEmbryoSprite(Minecraft client) {
        Identifier sprite = Constants.modLoc("item/syringe_embryo");
        Identifier file = sprite.withPath(path -> "textures/" + path + ".png");
        try (InputStream stream = client.getResourceManager().getResourceOrThrow(file).open()) {
            String hash =
                    HexFormat.of()
                            .formatHex(
                                    MessageDigest.getInstance("SHA-256")
                                            .digest(stream.readAllBytes()));
            require(EMBRYO_SHA256.equals(hash), "The game loaded the embryo sprite " + hash);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("No SHA-256 in this Java", exception);
        }
        var contents =
                client.getAtlasManager()
                        .getAtlasOrThrow(AtlasIds.ITEMS)
                        .getSprite(sprite)
                        .contents();
        require(
                contents.name().equals(sprite)
                        && contents.width() == SPRITE_PIXELS
                        && contents.height() == SPRITE_PIXELS,
                "The item atlas holds "
                        + contents.name()
                        + " at "
                        + contents.width()
                        + " x "
                        + contents.height());
    }

    /** Draws from the cow, then shows the three kinds of syringe side by side in the inventory. */
    private static void showSet(SyringeScene syringes, UUID cow) {
        List<Integer> before = syringes.slots(stack -> stack.has(DataComponentInit.DNA_DATA.get()));
        syringes.use(cow);
        List<Integer> filled = syringes.slots(stack -> stack.has(DataComponentInit.DNA_DATA.get()));
        require(filled.size() == before.size() + 1, "The draw from the cow gave no filled syringe");
        int filledSlot = filled.getFirst();
        syringes.awaitClientSlot(filledSlot, syringes.stack(filledSlot));
        // embryoSlots reads the server; computeOnServer refuses the client thread.
        List<Integer> embryos = embryoSlots(syringes);
        require(embryos.size() == 2, "The set holds embryo syringes in " + embryos + ", not 2");
        syringes.context.runOnClient(client -> {
            var inventory = client.player.getInventory();
            SyringeScene.requireSprite(
                    client, inventory.getItem(SyringeScene.HAND_SLOT), "item/syringe");
            SyringeScene.requireSprite(client, inventory.getItem(filledSlot), "item/syringe_blood");
            for (int slot : embryos) {
                SyringeScene.requireSprite(client, inventory.getItem(slot), "item/syringe_embryo");
            }
        });
        PlayerInput input = new PlayerInput(syringes.context, syringes.world);
        input.openInventory();
        input.parkMouse();
        syringes.context.waitTicks(2);
        syringes.scene.capture("f14c_p13_syringe_set");
        input.closeScreen();
    }
}
