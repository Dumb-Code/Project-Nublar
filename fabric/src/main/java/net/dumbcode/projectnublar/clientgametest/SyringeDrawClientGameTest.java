package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.item.ItemStack;

/**
 * F1.2 P1. A survival player draws with a syringe from a cow and from a red parrot, then uses the
 * last syringe on a Strider, which gives no DNA (D560). Every use goes through the client: the
 * crosshair on the mob and a press of the right mouse button, so Fabric's use-entity callback runs
 * (a server GameTest's {@code Player.interactOn} skips it).
 *
 * <p>The parrot is tamed to the player and stands on the ground. Vanilla's click on such a parrot
 * makes it sit before any item is used, so its draw happens only through the use-entity callback;
 * the test requires that it does not sit after the draw.
 *
 * <p>Code checks, on the server: each draw takes one syringe from the hand (3, then 2, then 1) and
 * puts exactly one new filled syringe in the inventory, with the donor's species, the source {@code
 * SYRINGE} and a yield of 0 to 100 %; the parrot's sample keeps the colour {@code red_blue}; each
 * donor loses the configured {@code sequencer.syringe_damage} (1 HP) and names the player as its
 * attacker. After the use on the Strider the hand still holds one empty syringe, no new sample is
 * in the inventory and the Strider's health is unchanged. On the client: the tooltip lines of each
 * filled syringe ("DNA Filled Syringe", "Contains NN% Cow DNA", "Contains NN% Red Parrot DNA", with
 * NN the sample's percent), the icon's sprite ({@code item/syringe_blood}, and {@code item/syringe}
 * for the empty one), and that the open inventory draws those lines at the mouse.
 *
 * <p>Each picture shows the survival inventory over the flat daytime world, with the mouse on one
 * slot and its tooltip beside it:
 *
 * <ul>
 *   <li>{@code f12_p1_cow_syringe.png}: a syringe with red blood in its barrel. The tooltip reads
 *       "DNA Filled Syringe", then "Contains NN% Cow DNA" (NN is a whole number from 0 to 100).
 *   <li>{@code f12_p1_red_parrot_syringe.png}: the same blood sprite. The tooltip reads "DNA Filled
 *       Syringe", then "Contains NN% Red Parrot DNA".
 *   <li>{@code f12_p1_empty_after_strider.png}: the hotbar's first slot holds one empty syringe (a
 *       clear barrel, no number on the icon). The tooltip reads only "Syringe". No other slot holds
 *       a third filled syringe: the inventory shows the cow and the parrot syringes only.
 * </ul>
 */
public final class SyringeDrawClientGameTest implements FabricClientGameTest {
    private static final BlockPos COW = new BlockPos(2, -60, 2);
    private static final BlockPos PARROT = new BlockPos(6, -60, 2);
    private static final BlockPos STRIDER = new BlockPos(10, -60, 2);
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
            UUID cow = syringes.spawn(EntityTypes.COW, COW);
            UUID parrot = syringes.spawn(EntityTypes.PARROT, PARROT);
            world.getServer()
                    .runOnServer(server -> {
                        Parrot bird = (Parrot) syringes.mob(parrot);
                        bird.setComponent(DataComponents.PARROT_VARIANT, Parrot.Variant.RED_BLUE);
                        // Tamed to the player and on the ground, vanilla's parrot click would make
                        // it sit before any item use: only the use-entity callback draws first.
                        bird.tame(syringes.player());
                        bird.setOnGround(true);
                    });
            UUID strider = syringes.spawn(EntityTypes.STRIDER, STRIDER);

            int cowSlot = draw(syringes, cow, EntityTypes.COW, SYRINGES - 1, 1);
            showSample(syringes, cowSlot, "Cow", "f12_p1_cow_syringe");

            world.getServer()
                    .runOnServer(server -> {
                        Parrot bird = (Parrot) syringes.mob(parrot);
                        require(
                                bird.isTame()
                                        && bird.isOwnedBy(syringes.player())
                                        && !bird.isFlying()
                                        && !bird.isOrderedToSit(),
                                "The parrot must stand tamed to the player on the ground");
                    });
            int parrotSlot = draw(syringes, parrot, EntityTypes.PARROT, SYRINGES - 2, 2);
            world.getServer()
                    .runOnServer(server ->
                            require(
                                    !((Parrot) syringes.mob(parrot)).isOrderedToSit(),
                                    "The click made the parrot sit: the draw did not come first"));
            DNAData parrotSample = DNAData.fromStack(syringes.stack(parrotSlot));
            require(
                    Parrot.Variant.RED_BLUE.getSerializedName().equals(parrotSample.getVariant()),
                    "The parrot's sample has the colour " + parrotSample.getVariant());
            showSample(syringes, parrotSlot, "Red Parrot", "f12_p1_red_parrot_syringe");

            useOnStrider(syringes, strider);
        }
    }

    /**
     * Uses the held syringe on a donor and checks the result. Returns the inventory index of the
     * new filled syringe.
     */
    private static int draw(
            SyringeScene syringes, UUID id, EntityType<?> species, int leftInHand, int samples) {
        float before = syringes.health(id);
        double damage =
                syringes.world.getServer().computeOnServer(server -> NublarConfig.syringeDamage());
        List<Integer> oldSlots = sampleSlots(syringes);
        syringes.use(id);

        List<Integer> slots = sampleSlots(syringes);
        require(
                slots.size() == samples,
                "Expected " + samples + " filled syringes, found " + slots);
        int slot = slots.stream().filter(s -> !oldSlots.contains(s)).findFirst().orElseThrow();
        ItemStack filled = syringes.stack(slot);
        DNAData sample = DNAData.fromStack(filled);
        require(
                filled.is(ItemInit.SYRINGE.get())
                        && filled.getCount() == 1
                        && sample.getEntityType() == species
                        && sample.getSource() == DnaSource.SYRINGE
                        && sample.getDnaPercentage() >= 0
                        && sample.getDnaPercentage() <= 1,
                "The draw from " + species + " gave " + filled + " with " + sample.getEntityType());
        requireHand(syringes, leftInHand);
        syringes.world
                .getServer()
                .runOnServer(server -> {
                    var mob = syringes.mob(id);
                    require(
                            Math.abs(mob.getHealth() - (before - damage)) < 1.0E-4,
                            species
                                    + " has "
                                    + mob.getHealth()
                                    + " HP after a draw, not "
                                    + (before - damage));
                    require(
                            mob.getLastHurtByMob() == syringes.player(),
                            "The player did not cause the draw damage of " + species);
                });
        syringes.awaitClientSlot(slot, filled);
        return slot;
    }

    private static List<Integer> sampleSlots(SyringeScene syringes) {
        return syringes.slots(stack -> stack.has(DataComponentInit.DNA_DATA.get()));
    }

    private static void requireHand(SyringeScene syringes, int count) {
        ItemStack hand = syringes.stack(SyringeScene.HAND_SLOT);
        require(
                hand.is(ItemInit.SYRINGE.get())
                        && hand.getCount() == count
                        && !hand.has(DataComponentInit.DNA_DATA.get())
                        && !hand.has(DataComponentInit.EMBRYO.get()),
                "The hand holds "
                        + hand
                        + " with "
                        + hand.getComponents()
                        + ", not "
                        + count
                        + " empty syringes");
    }

    private static void showSample(SyringeScene syringes, int slot, String donor, String picture) {
        ItemStack filled = syringes.stack(slot);
        String contains =
                "Contains "
                        + DNAData.percentText(DNAData.fromStack(filled).getDnaPercentage())
                        + "% "
                        + donor
                        + " DNA";
        List<String> lines = List.of("DNA Filled Syringe", contains);
        syringes.context.runOnClient(client -> {
            ItemStack shown = client.player.getInventory().getItem(slot);
            require(
                    SyringeScene.tooltip(client, shown).equals(lines),
                    "The tooltip is " + SyringeScene.tooltip(client, shown) + ", not " + lines);
            SyringeScene.requireSprite(client, shown, "item/syringe_blood");
        });
        syringes.showTooltip(slot, lines, picture);
    }

    private static void useOnStrider(SyringeScene syringes, UUID strider) {
        float before = syringes.health(strider);
        syringes.use(strider);
        requireHand(syringes, SYRINGES - 2);
        List<Integer> samples = sampleSlots(syringes);
        require(samples.size() == 2, "The Strider gave a filled syringe: " + samples);
        float after = syringes.health(strider);
        require(after == before, "The Strider has " + after + " HP, not " + before);
        syringes.world
                .getServer()
                .runOnServer(server ->
                        require(
                                syringes.mob(strider).getLastHurtByMob() == null,
                                "The Strider was hurt by the player"));
        ItemStack hand = syringes.stack(SyringeScene.HAND_SLOT);
        syringes.awaitClientSlot(SyringeScene.HAND_SLOT, hand);
        syringes.context.runOnClient(client ->
                SyringeScene.requireSprite(
                        client,
                        client.player.getInventory().getItem(SyringeScene.HAND_SLOT),
                        "item/syringe"));
        syringes.showTooltip(
                SyringeScene.HAND_SLOT, List.of("Syringe"), "f12_p1_empty_after_strider");
    }
}
