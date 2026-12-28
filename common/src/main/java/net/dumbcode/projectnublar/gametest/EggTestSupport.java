package net.dumbcode.projectnublar.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.LyingEgg;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.Outcome;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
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

    /** Returns whether the look of an egg, or of a piece of its shell, shows the printer stamp. */
    static boolean showsStamp(ItemStack look) {
        var data = look.get(DataComponents.CUSTOM_MODEL_DATA);
        return data != null && Boolean.TRUE.equals(data.getBoolean(0));
    }

    /**
     * Returns an id that no entity has and whose hatch roll for the genome of the stack wins or
     * loses, as asked. The mark of a sure egg plays no part in it.
     *
     * @throws IllegalStateException on an invalid egg, or a species that never gives that roll
     */
    public static UUID idWithOutcome(ServerLevel level, ItemStack stack, boolean hatches) {
        return findId(level, stack, hatches, _ -> true);
    }

    /**
     * Returns such an id of an egg that hatches and that opens this way when it lies.
     *
     * @throws IllegalStateException on an invalid egg, or a species that never hatches
     */
    public static UUID idWithOpening(ServerLevel level, ItemStack stack, LyingEgg.Opening way) {
        return findId(level, stack, true, id -> LyingEgg.opening(id) == way);
    }

    private static UUID findId(
            ServerLevel level, ItemStack stack, boolean hatches, Predicate<UUID> wanted) {
        var genome =
                EggHatch.validGenome(stack)
                        .orElseThrow(() -> new IllegalStateException("Invalid egg " + stack));
        var species = SpeciesRegistry.records().get(genome.getBaseDino());
        if (species == null) {
            throw new IllegalStateException("No loaded species for " + stack);
        }
        double rate = EggHatch.rate(species, EggOrigin.LAB);
        if (hatches ? rate <= 0 : rate >= 1) {
            throw new IllegalStateException("No such roll at the rate " + rate);
        }

        // Several eggs from the same stack may hatch in the same arena on one tick.
        for (int n = 0; ; n++) {
            UUID id = UUID.nameUUIDFromBytes(("sure-egg-" + n).getBytes(StandardCharsets.UTF_8));
            if (EggHatch.hatches(id, rate) == hatches
                    && wanted.test(id)
                    && level.getEntity(id) == null
                    && level.getEntity(EggHatch.babyId(id)) == null) {
                return id;
            }
        }
    }

    /**
     * Places one egg of the stack in the arena, by an id that gives it this outcome from the start,
     * so its drive counts no other roll. The stack keeps all its eggs.
     */
    static PlacedEggEntity placeWithOutcome(
            GameTestHelper helper, ItemStack stack, boolean hatches) {
        ServerLevel level = helper.getLevel();
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(GenomeGameTests.ANIMAL_POS));
        PlacedEggEntity egg =
                PlacedEggEntity.place(level, place, stack, idWithOutcome(level, stack, hatches))
                        .orElseThrow(
                                () -> new IllegalStateException("Could not place an egg " + stack));
        Outcome expected = hatches ? Outcome.WILL_HATCH : Outcome.NEVER;
        helper.assertValueEqual(egg.outcome(), expected, "outcome of the placed egg");
        return egg;
    }

    /**
     * Returns the placed egg, or, when it lost its roll, a winner of the same stack in its place.
     * The new egg keeps the heading, the placer and whether it stands. The loser has counted on its
     * drive by then, so a test of the counts takes {@link #placeWithOutcome}.
     *
     * @throws IllegalStateException on an egg with no roll yet, a broken or invalid egg, or a
     *     refused placement
     */
    public static PlacedEggEntity sureEgg(PlacedEggEntity placed) {
        if (!(placed.level() instanceof ServerLevel level)
                || placed.isRemoved()
                || placed.isBroken()
                || placed.outcome() == Outcome.UNDECIDED) {
            throw new IllegalStateException(
                    "Expected an intact server egg after its roll " + placed);
        }
        if (placed.outcome() == Outcome.WILL_HATCH) {
            return placed;
        }
        ItemStack stack = placed.getEgg();
        UUID id = idWithOutcome(level, stack, true);
        placed.discard();
        return PlacedEggEntity.place(
                        level,
                        placed.position(),
                        stack,
                        id,
                        placed.getYRot(),
                        placed.getPlacerId(),
                        !placed.isLying())
                .orElseThrow(() -> new IllegalStateException("Could not replace egg " + id));
    }

    /**
     * Uses a real item against the arena floor and finds only the newly placed egg. The player is
     * not on the server's player list, so the egg has no placer.
     */
    static PlacedEggEntity useEgg(GameTestHelper helper, ItemStack stack) {
        return useEgg(helper, helper.makeMockPlayer(GameType.SURVIVAL), stack);
    }

    /** Does the same with a player who sneaks, so that the egg stands upright. */
    static PlacedEggEntity standEgg(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        return useEgg(helper, player, stack);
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

    /**
     * Uses one egg of the stack as a player who sneaks does and finishes its hatch on the server
     * thread. The egg stands, so its hatchling is at the place of the egg. The egg gets the mark of
     * a sure egg first, so no lost roll counts on its drive.
     */
    static Dinosaur hatchEgg(GameTestHelper helper, ItemStack stack) {
        ItemStack egg = stack.split(1);
        egg.set(DataComponentInit.SURE_HATCH.get(), true);
        return hatch(helper, standEgg(helper, egg));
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
