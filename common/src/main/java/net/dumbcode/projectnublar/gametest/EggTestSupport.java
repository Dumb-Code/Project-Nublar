package net.dumbcode.projectnublar.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Server-thread fixtures for real placed eggs without changing any loaded species record. */
public final class EggTestSupport {
    private EggTestSupport() {
        throw new AssertionError("No EggTestSupport instances");
    }

    /**
     * Returns a successful egg, replacing the placed egg only if its UUID would fail. The new egg
     * keeps the placer.
     *
     * @throws IllegalStateException on an invalid egg, impossible success or refused placement
     */
    public static PlacedEggEntity sureEgg(PlacedEggEntity placed) {
        return withOutcome(placed, true);
    }

    /**
     * Returns a failing egg, replacing the placed egg only if its UUID would succeed. The new egg
     * keeps the placer.
     *
     * @throws IllegalStateException on an invalid egg, impossible failure or refused placement
     */
    public static PlacedEggEntity failingEgg(PlacedEggEntity placed) {
        return withOutcome(placed, false);
    }

    private static PlacedEggEntity withOutcome(PlacedEggEntity placed, boolean success) {
        if (!(placed.level() instanceof ServerLevel level)
                || placed.isRemoved()
                || placed.isBroken()) {
            throw new IllegalStateException("Expected a live, intact server egg " + placed);
        }
        ItemStack stack = placed.getEgg();
        var genome =
                EggHatch.validGenome(stack)
                        .orElseThrow(() -> new IllegalStateException("Invalid egg " + stack));
        var species = SpeciesRegistry.records().get(genome.getBaseDino());
        if (species == null) {
            throw new IllegalStateException("No loaded species for " + placed.getSpeciesId());
        }
        double rate = EggHatch.rate(species, EggOrigin.LAB);
        if (EggHatch.hatches(placed.getUUID(), rate) == success) {
            return placed;
        }
        if (rate <= 0 || rate >= 1) {
            throw new IllegalStateException("Cannot change egg outcome at rate " + rate);
        }

        // Several eggs from the same stack may hatch in the same arena on one tick.
        for (int n = 0; ; n++) {
            UUID id = UUID.nameUUIDFromBytes(("sure-egg-" + n).getBytes(StandardCharsets.UTF_8));
            if (EggHatch.hatches(id, rate) == success
                    && level.getEntity(id) == null
                    && level.getEntity(EggHatch.babyId(id)) == null) {
                Vec3 position = placed.position();
                placed.discard();
                return PlacedEggEntity.place(
                                level, position, stack, id, placed.getYRot(), placed.getPlacerId())
                        .orElseThrow(
                                () -> new IllegalStateException("Could not replace egg " + id));
            }
        }
    }

    /**
     * Uses a real item against the arena floor and finds only the newly placed egg. The player is
     * not on the server's player list, so the egg has no placer.
     */
    static PlacedEggEntity useEgg(GameTestHelper helper, ItemStack stack) {
        return useEgg(helper, helper.makeMockPlayer(GameType.SURVIVAL), stack);
    }

    /** Does the same with the given player, who is the placer when the server's list has him. */
    static PlacedEggEntity useEgg(GameTestHelper helper, Player player, ItemStack stack) {
        var type = EntityInit.PLACED_EGG.get();
        var before = Set.copyOf(helper.getEntities(type));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos floor = GenomeGameTests.ANIMAL_POS.below();
        BlockPos absolute = helper.absolutePos(floor);
        helper.useBlock(
                floor,
                player,
                new BlockHitResult(
                        Vec3.atBottomCenterOf(absolute.above()), Direction.UP, absolute, false));
        var added = new ArrayList<>(helper.getEntities(type));
        added.removeAll(before);
        helper.assertValueEqual(added.size(), 1, "eggs placed by one use");
        return added.getFirst();
    }

    /** Uses one egg and finishes its normal successful hatch on the server thread. */
    static Dinosaur hatchEgg(GameTestHelper helper, ItemStack stack) {
        return hatch(helper, useEgg(helper, stack));
    }

    /** Finishes the normal successful hatch of a placed egg on the server thread. */
    static Dinosaur hatch(GameTestHelper helper, PlacedEggEntity egg) {
        PlacedEggEntity placed = sureEgg(egg);
        helper.assertValueEqual(placed.completeHatchNow(), HatchResult.HATCHED, "egg hatch");
        Entity baby = helper.getLevel().getEntity(EggHatch.babyId(placed.getUUID()));
        helper.assertTrue(baby instanceof Dinosaur && baby.isAlive(), "missing hatchling");
        return (Dinosaur) baby;
    }
}
