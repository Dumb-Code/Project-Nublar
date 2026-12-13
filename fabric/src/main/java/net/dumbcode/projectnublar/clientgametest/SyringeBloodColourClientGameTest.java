package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * F1.4c P1 (D590). A survival player draws blood with a syringe from a Cow, a Squid, a Spider, a
 * Cave Spider, a Nautilus, a Bee and a Silverfish, through the client: the crosshair on the mob and
 * a press of the right mouse button. The plan drew the Cave Spider and the Nautilus with stacks
 * made in code because the Nautilus was no donor before F1.5; this branch holds F1.5, so both are
 * drawn as a player draws them. The player then feeds a Chicken wheat seeds with a right-click and
 * uses a syringe on it in love mode, which gives an Embryo Syringe.
 *
 * <p>Code checks, on the server: each draw takes one syringe from the hand and adds one filled
 * syringe with that donor's species. On the client, the faces of each icon (its submitted quads):
 * the Cow's syringe draws {@code item/syringe_blood}; the Squid's, the Spider's, the Cave Spider's
 * and the Nautilus's draw {@code item/syringe_blood_blue}; the Bee's and the Silverfish's draw
 * {@code item/syringe_blood_yellow}; the empty syringe left in the hand draws {@code item/syringe};
 * the Embryo Syringe draws {@code item/syringe_embryo}. Each icon draws only that one sprite, so a
 * fill on the wrong sprite or a missing model fails.
 *
 * <p>{@code f14c_p01_syringe_fills.png}: the survival inventory over the flat daytime world, with
 * no tooltip. The hotbar holds, from the left: one empty syringe (a clear barrel), then seven
 * filled syringes side by side: one red fill (Cow), four blue fills (Squid, Spider, Cave Spider,
 * Nautilus) and two pale yellow fills (Bee, Silverfish), then the wheat seeds. The Embryo Syringe,
 * with its pink fill, is in the first slot of the main inventory above. The barrel, the plunger and
 * the needle are the same on every syringe; only the fill colour differs.
 */
public final class SyringeBloodColourClientGameTest implements FabricClientGameTest {
    private static final String RED = "item/syringe_blood";
    private static final String BLUE = "item/syringe_blood_blue";
    private static final String YELLOW = "item/syringe_blood_yellow";
    private static final List<Donor> DONORS =
            List.of(
                    new Donor(EntityTypes.COW, RED),
                    new Donor(EntityTypes.SQUID, BLUE),
                    new Donor(EntityTypes.SPIDER, BLUE),
                    new Donor(EntityTypes.CAVE_SPIDER, BLUE),
                    new Donor(EntityTypes.NAUTILUS, BLUE),
                    new Donor(EntityTypes.BEE, YELLOW),
                    new Donor(EntityTypes.SILVERFISH, YELLOW));

    /** One syringe per donor, one for the embryo and one that stays empty in the hand. */
    private static final int SYRINGES = DONORS.size() + 2;

    private static final int SEEDS_SLOT = 8;
    private static final int SPACING_BLOCKS = 3;
    private static final int MOB_Z = 2;
    private static final int FLOOR_Y = -60;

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
                            new ItemStack(Items.WHEAT_SEEDS, 4)));
            syringes.select(SyringeScene.HAND_SLOT);
            for (int index = 0; index < DONORS.size(); index++) {
                Donor donor = DONORS.get(index);
                UUID id = syringes.spawn(donor.type(), place(index));
                int slot = draw(syringes, id, donor.type(), SYRINGES - 1 - index);
                ItemStack filled = syringes.stack(slot);
                syringes.awaitClientSlot(slot, filled);
                syringes.context.runOnClient(client ->
                        SyringeScene.requireSprite(
                                client,
                                client.player.getInventory().getItem(slot),
                                donor.sprite()));
            }
            int left = SYRINGES - DONORS.size();
            ItemStack hand = syringes.stack(SyringeScene.HAND_SLOT);
            require(
                    hand.is(ItemInit.SYRINGE.get())
                            && hand.getCount() == left
                            && !hand.has(DataComponentInit.DNA_DATA.get()),
                    "The hand holds " + hand + " after the draws, not " + left + " empty syringes");
            syringes.awaitClientSlot(SyringeScene.HAND_SLOT, hand);
            syringes.context.runOnClient(client ->
                    SyringeScene.requireSprite(
                            client,
                            client.player.getInventory().getItem(SyringeScene.HAND_SLOT),
                            "item/syringe"));
            drawEmbryo(syringes);
            showInventory(syringes);
        }
    }

    private static BlockPos place(int index) {
        return new BlockPos(2 + SPACING_BLOCKS * index, FLOOR_Y, MOB_Z);
    }

    /** Uses the held syringe on a donor; returns the inventory index of the new sample. */
    private static int draw(SyringeScene syringes, UUID id, EntityType<?> species, int leftInHand) {
        List<Integer> before = sampleSlots(syringes);
        syringes.use(id);
        List<Integer> after = sampleSlots(syringes);
        require(
                after.size() == before.size() + 1,
                "The draw from "
                        + species
                        + " gave "
                        + (after.size() - before.size())
                        + " filled syringes");
        int slot = after.stream().filter(s -> !before.contains(s)).findFirst().orElseThrow();
        DNAData sample = DNAData.fromStack(syringes.stack(slot));
        require(
                sample.getEntityType() == species,
                "The draw from " + species + " holds the DNA of " + sample.getEntityType());
        ItemStack hand = syringes.stack(SyringeScene.HAND_SLOT);
        require(
                hand.is(ItemInit.SYRINGE.get()) && hand.getCount() == leftInHand,
                "The hand holds " + hand + " after the draw from " + species);
        return slot;
    }

    private static List<Integer> sampleSlots(SyringeScene syringes) {
        return syringes.slots(stack -> stack.has(DataComponentInit.DNA_DATA.get()));
    }

    /** Feeds a Chicken seeds by right-click, then uses a syringe on it in love mode. */
    private static void drawEmbryo(SyringeScene syringes) {
        UUID chicken = syringes.spawn(EntityTypes.CHICKEN, place(DONORS.size()));
        syringes.select(SEEDS_SLOT);
        syringes.use(chicken);
        syringes.world
                .getServer()
                .runOnServer(server ->
                        require(
                                ((Animal) syringes.mob(chicken)).isInLove(),
                                "The wheat seeds did not put the Chicken in love mode"));
        syringes.select(SyringeScene.HAND_SLOT);
        syringes.use(chicken);
        List<Integer> embryos = syringes.slots(stack -> stack.has(DataComponentInit.EMBRYO.get()));
        require(embryos.size() == 1, "The use on the Chicken gave embryo syringes in " + embryos);
        int slot = embryos.getFirst();
        ItemStack embryo = syringes.stack(slot);
        syringes.awaitClientSlot(slot, embryo);
        syringes.context.runOnClient(client ->
                SyringeScene.requireSprite(
                        client, client.player.getInventory().getItem(slot), "item/syringe_embryo"));
    }

    private static void showInventory(SyringeScene syringes) {
        PlayerInput input = new PlayerInput(syringes.context, syringes.world);
        input.openInventory();
        input.parkMouse();
        syringes.context.waitTicks(2);
        syringes.scene.capture("f14c_p01_syringe_fills");
        input.closeScreen();
    }

    /**
     * A donor and the fill sprite of its syringe.
     *
     * @param type the mob that the player draws from
     * @param sprite the fill sprite that the filled syringe's icon draws
     */
    private record Donor(EntityType<? extends Mob> type, String sprite) {}
}
