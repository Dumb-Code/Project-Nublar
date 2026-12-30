package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.ItemInit.SpawnEgg;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the eleven spawn eggs (F1.15): the look and the sex of the animal, its size, and
 * what a use takes from the stack. Run a test with {@code /test run projectnublar:<name>}, where
 * the name is the method name in lower case.
 */
public final class SpawnEggGameTests {
    private static final BlockPos MIDDLE = GrowthGameTests.MIDDLE;
    private static final BlockPos FLOOR = MIDDLE.below();

    /** A female Dilophosaurus is one tenth larger than the average of its species. */
    private static final double FEMALE_FACTOR = 1.1;

    /** The heights of an average adult Dilophosaurus: 3.01 blocks times 1.1 and 1.0. */
    private static final double FEMALE_DILOPHOSAURUS = 3.311;

    private static final double MALE_DILOPHOSAURUS = 3.01;
    private static final double HEIGHT_TOLERANCE = 0.005;
    private static final double BOX_TOLERANCE = 1.0E-4;

    /** A dispenser works 4 ticks after its signal. */
    private static final int DISPENSE_TICKS = 6;

    private static final float LOOK_DOWN = 90;

    private SpawnEggGameTests() {
        throw new AssertionError("No SpawnEggGameTests instances");
    }

    // The animal.

    /** Every egg: an adult female with the look of the egg and with no edit. */
    public static void useGivesAFullGrownFemaleOfTheLook(GameTestHelper helper) {
        for (SpawnEgg egg : ItemInit.SPAWN_EGGS) {
            Dinosaur animal = useOnFloor(helper, walking(helper), fresh(egg, 1));
            assertAnimal(helper, animal, egg, Gender.FEMALE, 1);
            animal.discard();
        }
        helper.succeed();
    }

    /** Every egg: the same animal as a male. */
    public static void sneakAndUseGivesAMale(GameTestHelper helper) {
        for (SpawnEgg egg : ItemInit.SPAWN_EGGS) {
            Dinosaur animal = useOnFloor(helper, sneaking(helper), fresh(egg, 1));
            assertAnimal(helper, animal, egg, Gender.MALE, 1);
            animal.discard();
        }
        helper.succeed();
    }

    /**
     * A new animal has the height and the boxes of an adult of its size, and its first tick keeps
     * them. A female Dilophosaurus is larger than an adult that got no size from the egg.
     */
    public static void theAdultHasItsSizeBeforeItsFirstTick(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.DILOPHOSAURUS.get();
        Dinosaur adult =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, type),
                        MIDDLE,
                        GrowthGameTests.withSizeRoll(type, FEMALE_FACTOR),
                        1);
        EntityDimensions body = adult.bodyBox();
        EntityDimensions walkBox = adult.getDimensions(adult.getPose());
        adult.discard();

        Dinosaur animal = useOnFloor(helper, walking(helper), fresh(egg(type, SkinSets.BASE), 1));
        animal.setNoAi(true);
        helper.assertValueEqual(animal.tickCount, 0, "ticks of the new animal");
        assertSize(helper, animal, FEMALE_FACTOR, FEMALE_DILOPHOSAURUS);
        assertBoxes(helper, animal, body, walkBox, "before the first tick");
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertSize(helper, animal, FEMALE_FACTOR, FEMALE_DILOPHOSAURUS);
                            assertBoxes(helper, animal, body, walkBox, "after the first tick");
                        })
                .thenSucceed();
    }

    private static void assertBoxes(
            GameTestHelper helper,
            Dinosaur animal,
            EntityDimensions body,
            EntityDimensions walkBox,
            String when) {
        assertBox(helper, animal.bodyBox(), body, "the body box " + when);
        assertBox(helper, animal.getDimensions(animal.getPose()), walkBox, "the box " + when);
        GrowthGameTests.assertNear(
                helper,
                animal.getBoundingBox().getYsize(),
                walkBox.height(),
                BOX_TOLERANCE,
                "the height of the box in the world " + when);
    }

    private static void assertBox(
            GameTestHelper helper, EntityDimensions box, EntityDimensions expected, String what) {
        GrowthGameTests.assertNear(
                helper, box.height(), expected.height(), BOX_TOLERANCE, "the height of " + what);
        GrowthGameTests.assertNear(
                helper, box.width(), expected.width(), BOX_TOLERANCE, "the width of " + what);
    }

    /** Both looks: the size factor of the species for each sex, with no roll. */
    public static void aFemaleDilophosaurusIsExactlyOneTenthLarger(GameTestHelper helper) {
        for (String lookSet : List.of(SkinSets.BASE, "jptg")) {
            SpawnEgg egg = egg(EntityInit.DILOPHOSAURUS.get(), lookSet);
            Dinosaur female = useOnFloor(helper, walking(helper), fresh(egg, 1));
            assertSize(helper, female, FEMALE_FACTOR, FEMALE_DILOPHOSAURUS);
            female.discard();
            Dinosaur male = useOnFloor(helper, sneaking(helper), fresh(egg, 1));
            assertSize(helper, male, 1.0, MALE_DILOPHOSAURUS);
            male.discard();
        }
        helper.succeed();
    }

    private static void assertSize(
            GameTestHelper helper, Dinosaur animal, double factor, double height) {
        helper.assertValueEqual(
                animal.getDinoData().variation().sizeFactor(), factor, "size factor");
        GrowthGameTests.assertNear(
                helper, BodyMass.heightBlocks(animal), height, HEIGHT_TOLERANCE, "height");
    }

    /** Nothing is rolled. */
    public static void twoFemalesFromOneEggHaveTheSameSize(GameTestHelper helper) {
        Player player = walking(helper);
        ItemStack stack = fresh(egg(EntityInit.TRICERATOPS.get(), SkinSets.BASE), 2);
        Dinosaur first = useOnFloor(helper, player, stack);
        double height = BodyMass.heightBlocks(first);
        first.discard();
        Dinosaur second = useOnFloor(helper, player, stack);
        helper.assertValueEqual(BodyMass.heightBlocks(second), height, "height of the second");
        helper.assertValueEqual(second.getDinoData(), first.getDinoData(), "genome of the second");
        second.discard();
        helper.succeed();
    }

    // A use on an adult.

    /** Both looks of the Velociraptor, each on an adult of the other look. */
    public static void useOnAnAdultGivesAFemaleHatchlingOfTheEggsLook(GameTestHelper helper) {
        checkHatchlings(helper, false);
        helper.succeed();
    }

    /** The same while the player sneaks. */
    public static void sneakAndUseOnAnAdultGivesAMaleHatchling(GameTestHelper helper) {
        checkHatchlings(helper, true);
        helper.succeed();
    }

    private static void checkHatchlings(GameTestHelper helper, boolean isSneaking) {
        EntityType<?> type = EntityInit.VELOCIRAPTOR.get();
        SpawnEgg nublar = egg(type, SkinSets.BASE);
        SpawnEgg sorna = egg(type, "sorna");
        for (SpawnEgg egg : List.of(nublar, sorna)) {
            Dinosaur adult =
                    useOnFloor(helper, walking(helper), fresh(egg == nublar ? sorna : nublar, 1));
            Player player = isSneaking ? sneaking(helper) : walking(helper);
            ItemStack stack = fresh(egg, 2);
            Dinosaur young =
                    onlyNewAnimal(
                            helper,
                            () -> {
                                InteractionResult result = useOnAnimal(player, stack, adult);
                                helper.assertTrue(result.consumesAction(), "refused: " + result);
                            });

            assertAnimal(helper, young, egg, isSneaking ? Gender.MALE : Gender.FEMALE, 0);
            assertRest(helper, stack, egg, 1);
            young.discard();
            adult.discard();
        }
    }

    // The stack.

    /** A spawner takes an egg in each game mode, and a creative player gets it back. */
    public static void aSpawnerTakesOneEggAndKeepsTheStacksMark(GameTestHelper helper) {
        SpawnEgg egg = egg(EntityInit.VELOCIRAPTOR.get(), "sorna");
        helper.setBlock(MIDDLE, Blocks.SPAWNER);
        BlockHitResult hit = topOf(helper, MIDDLE);
        try {
            ItemStack stack = fresh(egg, 3);
            Player player = sneaking(helper);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.useBlock(MIDDLE, player, hit);
            assertRest(helper, stack, egg, 2);
            String spawner =
                    helper.getBlockEntity(MIDDLE, SpawnerBlockEntity.class)
                            .saveWithoutMetadata(helper.getLevel().registryAccess())
                            .toString();
            helper.assertTrue(
                    spawner.contains(egg.species().toString()), "the spawner holds " + spawner);

            // The game mode gives the used egg back in the same stack, which was empty.
            ItemStack last = fresh(egg, 1);
            ServerPlayer creative = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
            creative.setShiftKeyDown(true);
            creative.setItemInHand(InteractionHand.MAIN_HAND, last);
            creative.gameMode.useItemOn(
                    creative, helper.getLevel(), last, InteractionHand.MAIN_HAND, hit);
            assertRest(helper, last, egg, 1);
        } finally {
            helper.setBlock(MIDDLE, Blocks.AIR);
        }
        helper.assertValueEqual(animals(helper), List.of(), "animals beside the spawner");
        helper.succeed();
    }

    /** A dispenser has no player who sneaks. */
    public static void aDispenserGivesAFemale(GameTestHelper helper) {
        SpawnEgg egg = egg(EntityInit.GALLIMIMUS.get(), "jw");
        helper.setBlock(
                MIDDLE,
                Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
        DispenserBlockEntity dispenser = helper.getBlockEntity(MIDDLE, DispenserBlockEntity.class);
        dispenser.setItem(0, fresh(egg, 2));
        helper.setBlock(MIDDLE.east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(
                        DISPENSE_TICKS,
                        () -> {
                            List<Dinosaur> animals = animals(helper);
                            helper.assertValueEqual(animals.size(), 1, "dispensed animals");
                            Dinosaur animal = animals.getFirst();
                            // It has ticked, and a new day takes a step from its bars.
                            assertKind(helper, animal, egg, Gender.FEMALE, 1);
                            assertRest(helper, dispenser.getItem(0), egg, 1);
                            animal.discard();
                        })
                .thenSucceed();
    }

    /** One spawn in the world takes one egg from a survival player and none from a creative one. */
    public static void oneEggIsUsedInSurvivalAndNoneInCreative(GameTestHelper helper) {
        SpawnEgg egg = egg(EntityInit.VELOCIRAPTOR.get(), SkinSets.BASE);
        for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
            Player player = helper.makeMockPlayer(mode);
            mode.updatePlayerAbilities(player.getAbilities());
            ItemStack stack = fresh(egg, 2);
            useOnFloor(helper, player, stack).discard();
            assertRest(helper, stack, egg, mode == GameType.CREATIVE ? 2 : 1);
        }
        helper.succeed();
    }

    /**
     * Three uses by a sneaking player that spawn nothing: into the air, on water that the player
     * may not change, and on an animal of another species.
     */
    public static void aFailedUseKeepsTheStackAsItWas(GameTestHelper helper) {
        SpawnEgg egg = egg(EntityInit.VELOCIRAPTOR.get(), "sorna");
        Dinosaur other = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), MIDDLE, 1);
        ItemStack stack = fresh(egg, 2);
        Player player = sneaking(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        standAt(helper, player, MIDDLE.east(4), -LOOK_DOWN);
        InteractionResult inAir = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertFalse(inAir.consumesAction(), "a use into the air: " + inAir);
        assertRest(helper, stack, egg, 2);

        player.getAbilities().mayBuild = false;
        InteractionResult onWater = useOnWater(helper, player, stack, MIDDLE.east(4));
        player.getAbilities().mayBuild = true;
        helper.assertFalse(onWater.consumesAction(), "a refused use on water: " + onWater);
        assertRest(helper, stack, egg, 2);

        InteractionResult onOther = useOnAnimal(player, stack, other);
        helper.assertFalse(onOther.consumesAction(), "a use on another species: " + onOther);
        assertRest(helper, stack, egg, 2);

        helper.assertValueEqual(animals(helper), List.of(other), "the animals");
        other.discard();
        helper.succeed();
    }

    /** Vanilla handles water in {@code use} and not in {@code useOn}. */
    public static void sneakAndUseOnWaterGivesAMale(GameTestHelper helper) {
        SpawnEgg egg = egg(EntityInit.DILOPHOSAURUS.get(), "jptg");
        ItemStack stack = fresh(egg, 2);
        Player player = sneaking(helper);
        Dinosaur animal =
                onlyNewAnimal(
                        helper,
                        () -> {
                            InteractionResult result = useOnWater(helper, player, stack, MIDDLE);
                            helper.assertTrue(result.consumesAction(), "refused: " + result);
                        });
        assertAnimal(helper, animal, egg, Gender.MALE, 1);
        assertRest(helper, stack, egg, 1);
        animal.discard();
        helper.succeed();
    }

    /** A sneaking use marks the stack for its own time only. */
    public static void afterAMaleTheRestOfTheStackStacksWithAFreshEgg(GameTestHelper helper) {
        SpawnEgg egg = egg(EntityInit.TRICERATOPS.get(), "sorna");
        ItemStack stack = fresh(egg, 3);
        useOnFloor(helper, sneaking(helper), stack).discard();
        assertRest(helper, stack, egg, 2);
        helper.succeed();
    }

    // The item of an animal, and the tab.

    /** Every look, and an animal with no look picked, which wears the first one. */
    public static void pickBlockGivesTheEggOfTheAnimalsLook(GameTestHelper helper) {
        for (SpawnEgg egg : ItemInit.SPAWN_EGGS) {
            Dinosaur animal = useOnFloor(helper, sneaking(helper), fresh(egg, 1));
            assertPicked(helper, animal, egg);
            animal.discard();
        }
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur plain = GrowthGameTests.spawn(helper, type, 1);
        assertPicked(helper, plain, egg(type, SkinSets.BASE));
        plain.discard();
        helper.succeed();
    }

    private static void assertPicked(GameTestHelper helper, Dinosaur animal, SpawnEgg egg) {
        ItemStack picked = animal.getPickResult();
        helper.assertTrue(
                picked != null && ItemStack.matches(picked, fresh(egg, 1)),
                "pick block on " + egg + " gives " + picked);
    }

    /** The Eggs tab ends with the fifteen eggs and the stick. */
    public static void theElevenSpawnEggsStandAfterTheEggsOfTheTab(GameTestHelper helper) {
        List<Item> expected = new ArrayList<>();
        ItemInit.SPAWN_EGGS.forEach(egg -> expected.add(egg.item().get()));
        helper.assertValueEqual(Set.copyOf(expected).size(), 15, "spawn eggs");
        expected.add(ItemInit.DEV_STICK.get());

        List<Item> shown =
                AllVariantTubeGameTests.contents(helper, CreativeTabInit.EGG_TAB.get()).stream()
                        .map(ItemStack::getItem)
                        .toList();
        helper.assertValueEqual(
                shown.subList(shown.size() - expected.size(), shown.size()),
                expected,
                "the end of the Eggs tab");
        helper.succeed();
    }

    // The uses.

    private static SpawnEgg egg(EntityType<?> type, String lookSet) {
        Identifier species = EntityType.getKey(type);
        return ItemInit.SPAWN_EGGS.stream()
                .filter(egg -> egg.species().equals(species) && egg.lookSet().equals(lookSet))
                .findFirst()
                .orElseThrow();
    }

    private static ItemStack fresh(SpawnEgg egg, int count) {
        return new ItemStack(egg.item().get(), count);
    }

    private static Player walking(GameTestHelper helper) {
        return helper.makeMockPlayer(GameType.SURVIVAL);
    }

    private static Player sneaking(GameTestHelper helper) {
        Player player = walking(helper);
        player.setShiftKeyDown(true);
        return player;
    }

    /** Uses the stack on the floor of the arena, as a player does. */
    private static Dinosaur useOnFloor(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return onlyNewAnimal(helper, () -> helper.useBlock(FLOOR, player, topOf(helper, FLOOR)));
    }

    private static BlockHitResult topOf(GameTestHelper helper, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        return new BlockHitResult(
                Vec3.atBottomCenterOf(absolute.above()), Direction.UP, absolute, false);
    }

    private static InteractionResult useOnAnimal(Player player, ItemStack stack, Dinosaur animal) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    /** Uses the stack on one block of water in the floor, which is there for this use only. */
    private static InteractionResult useOnWater(
            GameTestHelper helper, Player player, ItemStack stack, BlockPos above) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        standAt(helper, player, above, LOOK_DOWN);
        BlockState floor = helper.getBlockState(above.below());
        helper.setBlock(above.below(), Blocks.WATER);
        try {
            return stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        } finally {
            helper.setBlock(above.below(), floor);
        }
    }

    private static void standAt(GameTestHelper helper, Player player, BlockPos pos, float pitch) {
        Vec3 place = Vec3.atBottomCenterOf(helper.absolutePos(pos));
        player.snapTo(place.x, place.y, place.z, 0, pitch);
    }

    private static Dinosaur onlyNewAnimal(GameTestHelper helper, Runnable use) {
        List<Dinosaur> before = animals(helper);
        use.run();
        List<Dinosaur> added = new ArrayList<>(animals(helper));
        added.removeAll(before);
        helper.assertValueEqual(added.size(), 1, "animals of one use");
        return added.getFirst();
    }

    private static List<Dinosaur> animals(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Dinosaur.class, helper.getBounds());
    }

    // The checks.

    /** Checks an animal before its first tick: what it is, and that it has all of its bars. */
    private static void assertAnimal(
            GameTestHelper helper, Dinosaur animal, SpawnEgg egg, Gender sex, double fraction) {
        assertKind(helper, animal, egg, sex, fraction);
        String who = " of the animal from " + egg.species() + " '" + egg.lookSet() + "'";
        helper.assertValueEqual(animal.getHealth(), animal.getMaxHealth(), "health" + who);
        helper.assertValueEqual(
                DinoNeedsUtils.getCurrentHunger(animal),
                DinoNeedsUtils.getMaxHunger(animal),
                "food bar" + who);
        helper.assertValueEqual(
                DinoNeedsUtils.getCurrentThirst(animal),
                DinoNeedsUtils.getMaxThirst(animal),
                "water bar" + who);
    }

    private static void assertKind(
            GameTestHelper helper, Dinosaur animal, SpawnEgg egg, Gender sex, double fraction) {
        String who = " of the animal from " + egg.species() + " '" + egg.lookSet() + "'";
        helper.assertValueEqual(EntityType.getKey(animal.getType()), egg.species(), "type" + who);
        helper.assertValueEqual(animal.getGrowthFraction(), fraction, "growth" + who);
        helper.assertValueEqual(animal.isBaby(), fraction < 1, "baby" + who);
        helper.assertValueEqual(animal.getDinoData().gender(), sex, "sex" + who);
        helper.assertValueEqual(animal.skinSet().id(), egg.lookSet(), "look" + who);
        helper.assertValueEqual(
                animal.getDinoData().getBaseDino(), animal.getType(), "base species" + who);
        helper.assertValueEqual(animal.getDinoData().editCount(), 0, "edits" + who);
    }

    /** What is left of a stack still stacks with a fresh egg. */
    private static void assertRest(
            GameTestHelper helper, ItemStack stack, SpawnEgg egg, int count) {
        helper.assertValueEqual(stack.getCount(), count, "eggs left");
        helper.assertTrue(
                ItemStack.isSameItemSameComponents(stack, fresh(egg, 1)),
                "the rest does not stack with a fresh egg: " + stack.getComponentsPatch());
    }
}
