package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;

/**
 * F1.2 P2. A survival player uses a syringe on a chicken and on a turtle in love mode, through the
 * client (crosshair and right mouse button). Each gives an Embryo Syringe that names its donor.
 *
 * <p>Code checks, on the server: each use takes one syringe from the hand (3, then 2, then 1) and
 * puts one new stack in the inventory with the {@code embryo} flag, the donor {@code embryo_donor}
 * of the animal's type and no DNA data; the animal keeps its health, has no attacker and is still
 * in love. On the client: the tooltip's name is "Embryo Syringe (Chicken)" or "Embryo Syringe
 * (Turtle)", the icon draws {@code item/syringe_embryo}, and the open inventory draws that name at
 * the mouse.
 *
 * <p>Each picture shows the survival inventory over the flat daytime world, with the mouse on one
 * slot and its tooltip beside it:
 *
 * <ul>
 *   <li>{@code f12_p2_chicken_embryo.png}: the 1.12 embryo syringe sprite: a thick barrel of pink
 *       liquid with a dark spot in it and a dark T-shaped plunger (not the DNA sprite, whose thin
 *       barrel holds dark red). The tooltip reads "Embryo Syringe (Chicken)".
 *   <li>{@code f12_p2_turtle_embryo.png}: the same embryo sprite. The tooltip reads "Embryo Syringe
 *       (Turtle)".
 * </ul>
 */
public final class EmbryoSyringeClientGameTest implements FabricClientGameTest {
    private static final BlockPos CHICKEN = new BlockPos(2, -60, 2);
    private static final BlockPos TURTLE = new BlockPos(7, -60, 2);
    private static final int SYRINGES = 3;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            SyringeScene syringes = new SyringeScene(context, world);
            syringes.survival();
            syringes.holdSyringes(SYRINGES);
            UUID chicken = syringes.spawn(EntityTypes.CHICKEN, CHICKEN);
            UUID turtle = syringes.spawn(EntityTypes.TURTLE, TURTLE);

            int chickenSlot = drawEmbryo(syringes, chicken, EntityTypes.CHICKEN, 1);
            show(syringes, chickenSlot, "Embryo Syringe (Chicken)", "f12_p2_chicken_embryo");
            int turtleSlot = drawEmbryo(syringes, turtle, EntityTypes.TURTLE, 2);
            show(syringes, turtleSlot, "Embryo Syringe (Turtle)", "f12_p2_turtle_embryo");
        }
    }

    /** Puts the animal in love, uses a syringe on it and returns the new embryo's slot. */
    private static int drawEmbryo(
            SyringeScene syringes, UUID id, EntityType<?> donor, int embryos) {
        int love =
                syringes.world
                        .getServer()
                        .computeOnServer(server -> {
                            require(
                                    syringes.mob(id) instanceof Animal,
                                    donor + " is not an animal");
                            Animal animal = (Animal) syringes.mob(id);
                            animal.setAge(0);
                            animal.setInLove(syringes.player());
                            require(animal.isInLove(), donor + " is not in love");
                            return animal.getInLoveTime();
                        });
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
}
