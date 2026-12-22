package net.dumbcode.projectnublar.gametest;

import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.chicken.ChickenVariants;
import net.minecraft.world.entity.animal.cow.CowVariants;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.equine.Markings;
import net.minecraft.world.entity.animal.equine.Variant;
import net.minecraft.world.entity.animal.feline.CatVariants;
import net.minecraft.world.entity.animal.frog.FrogVariants;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.pig.PigVariants;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.wolf.WolfVariants;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/** Survival draws with an empty syringe and the syringes available in creative mode. */
public final class SyringeGameTests {
    private static final BlockPos DRAW_POS = new BlockPos(3, 2, 3);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final int COW_HP = 10;

    private SyringeGameTests() {
        throw new AssertionError();
    }

    /** One draw consumes one empty syringe, identifies its source and costs one hit point. */
    public static void aCowDrawGivesOneSyringeOfCowDna(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, DRAW_POS);
        Player player = player(helper, 2);
        draw(player, cow);
        assertEmptySyringes(helper, player, 1);
        DNAData sample = onlySample(helper, player, EntityTypes.COW);
        double fraction = sample.getDnaPercentage();
        helper.assertTrue(fraction >= 0 && fraction <= 1, "cow DNA outside 0 to 100 percent");
        helper.assertValueEqual(cow.getHealth(), 9.0F, "cow HP after one draw");
        helper.assertTrue(cow.getLastHurtByMob() == player, "the player caused the draw damage");
        helper.succeed();
    }

    /** Successive draws each cost one hit point and fill one syringe, including the fatal draw. */
    public static void tenDrawsInTenTicksKillATenHpCow(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, DRAW_POS);
        Player player = player(helper, COW_HP);
        var sequence = helper.startSequence();
        for (int i = 1; i <= COW_HP; i++) {
            int draws = i;
            sequence.thenExecuteAfter(
                    1,
                    () -> {
                        draw(player, cow);
                        helper.assertValueEqual(
                                cow.getHealth(),
                                (float) (COW_HP - draws),
                                "HP after draw " + draws);
                        int filled = samples(player).stream().mapToInt(ItemStack::getCount).sum();
                        helper.assertValueEqual(
                                filled, draws, "filled syringes after draw " + draws);
                    });
        }
        sequence.thenExecute(() -> helper.assertTrue(!cow.isAlive(), "cow survived ten draws"))
                .thenSucceed();
    }

    /** Zero configured damage still fills the syringe and leaves the donor at full health. */
    public static void aDamageOfZeroHurtsNoAnimal(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, DRAW_POS);
        Player player = player(helper, 1);
        float before = cow.getHealth();
        ModConfigSpec.DoubleValue damage =
                NublarConfig.COMMON_SPEC.getValues().get("sequencer.syringe_damage");
        double previous = damage.getAsDouble();
        try {
            damage.set(0.0);
            draw(player, cow);
        } finally {
            damage.set(previous);
        }
        onlySample(helper, player, EntityTypes.COW);
        helper.assertValueEqual(cow.getHealth(), before, "cow HP with zero draw damage");
        helper.assertTrue(cow.getLastHurtByMob() == null, "zero damage registered an attacker");
        helper.succeed();
    }

    /** Non-donors keep their vanilla interaction without damage, a sample or a draw sound. */
    public static void aSyringeOnANonDonorDoesNothing(GameTestHelper helper) {
        Player player = MachineFrameworkGameTests.makeMenuPlayer(helper, DRAW_POS);
        assertDrawSounds(
                helper,
                player,
                0,
                () -> {
                    assertNonDonor(helper, player, EntityTypes.STRIDER);
                    assertNonDonor(helper, player, EntityTypes.ALLAY);
                    assertNonDonor(helper, player, EntityTypes.TADPOLE);
                    assertNonDonor(helper, player, EntityTypes.HAPPY_GHAST);
                    assertNonDonor(helper, player, EntityTypes.SULFUR_CUBE);
                });
        helper.succeed();
    }

    private static void assertNonDonor(
            GameTestHelper helper, Player player, EntityType<? extends LivingEntity> type) {
        var mob = helper.spawn(type, DRAW_POS);
        float before = mob.getHealth();
        ItemStack held = new ItemStack(ItemInit.SYRINGE.get());
        player.setItemInHand(HAND, held);
        helper.assertValueEqual(
                held.interactLivingEntity(player, mob, HAND),
                InteractionResult.PASS,
                "syringe result for " + type);
        helper.assertValueEqual(mob.getHealth(), before, "health after syringe use on " + type);
        assertEmptySyringes(helper, player, 1);

        InteractionResult result = player.interactOn(mob, HAND, Vec3.ZERO);
        if (type == EntityTypes.STRIDER) {
            helper.assertValueEqual(result, InteractionResult.PASS, "unsaddled Strider click");
            assertEmptySyringes(helper, player, 1);
        }
        helper.assertValueEqual(mob.getHealth(), before, "health after clicking " + type);
        helper.assertTrue(samples(player).isEmpty(), "sample in inventory from " + type);
        assertNoFilledSyringe(helper, player.getItemInHand(HAND));
        assertNoFilledSyringe(helper, mob.getMainHandItem());
        assertNoFilledSyringe(helper, mob.getOffhandItem());
    }

    private static void assertNoFilledSyringe(GameTestHelper helper, ItemStack stack) {
        helper.assertTrue(
                !stack.has(DataComponentInit.DNA_DATA.get())
                        && !stack.has(DataComponentInit.EMBRYO.get()),
                "non-donor click produced a filled syringe");
    }

    /** A trader llama contributes to the same DNA entry as a llama. */
    public static void aTraderLlamaGivesLlamaDna(GameTestHelper helper) {
        Player player = player(helper, 1);
        draw(player, helper.spawn(EntityTypes.TRADER_LLAMA, DRAW_POS));
        onlySample(helper, player, EntityTypes.LLAMA);
        helper.succeed();
    }

    /** Even at equal yields, the two parrot colours keep different sample components. */
    public static void twoParrotColoursGiveSyringesThatDoNotStack(GameTestHelper helper) {
        var parrot = helper.spawn(EntityTypes.PARROT, DRAW_POS);
        ItemStack red = parrotDraw(helper, parrot, Parrot.Variant.RED_BLUE);
        ItemStack blue = parrotDraw(helper, parrot, Parrot.Variant.BLUE);
        helper.assertTrue(
                !ItemStack.isSameItemSameComponents(red, blue), "different parrot colours stack");
        helper.succeed();
    }

    private static ItemStack parrotDraw(
            GameTestHelper helper, Parrot parrot, Parrot.Variant colour) {
        parrot.setComponent(DataComponents.PARROT_VARIANT, colour);
        Player player = player(helper, 1);
        draw(player, parrot);
        DNAData sample = onlySample(helper, player, EntityTypes.PARROT).copy();
        helper.assertValueEqual(
                sample.getVariant(), colour.getSerializedName(), "sample parrot colour");
        ItemStack equalYield = samples(player).getFirst().copy();
        sample.setDnaPercentage(0.5);
        sample.saveTo(equalYield);
        return equalYield;
    }

    /** The cat's registered breed is stored on its sample. */
    public static void aCatDrawKeepsItsBreed(GameTestHelper helper) {
        var cat = helper.spawn(EntityTypes.CAT, DRAW_POS);
        Player player = player(helper, 1);
        draw(player, cat);
        helper.assertValueEqual(
                onlySample(helper, player, EntityTypes.CAT).getVariant(),
                cat.getVariant().getRegisteredName(),
                "sample cat breed");
        helper.succeed();
    }

    /** A wolf's coat is stored by its registry id. */
    public static void aWolfDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.WOLF,
                DataComponents.WOLF_VARIANT,
                registered(helper, Registries.WOLF_VARIANT, WolfVariants.SPOTTED),
                "minecraft:spotted");
        helper.succeed();
    }

    /** A cow's climate variant is stored by its registry id. */
    public static void aCowDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.COW,
                DataComponents.COW_VARIANT,
                registered(helper, Registries.COW_VARIANT, CowVariants.COLD),
                "minecraft:cold");
        helper.succeed();
    }

    /** A pig's climate variant is stored by its registry id. */
    public static void aPigDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.PIG,
                DataComponents.PIG_VARIANT,
                registered(helper, Registries.PIG_VARIANT, PigVariants.WARM),
                "minecraft:warm");
        helper.succeed();
    }

    /** A chicken's climate variant is stored by its registry id. */
    public static void aChickenDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.CHICKEN,
                DataComponents.CHICKEN_VARIANT,
                registered(helper, Registries.CHICKEN_VARIANT, ChickenVariants.COLD),
                "minecraft:cold");
        helper.succeed();
    }

    /** A frog's climate variant is stored by its registry id. */
    public static void aFrogDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.FROG,
                DataComponents.FROG_VARIANT,
                registered(helper, Registries.FROG_VARIANT, FrogVariants.WARM),
                "minecraft:warm");
        helper.succeed();
    }

    /** An axolotl's colour is stored by its name. */
    public static void anAxolotlDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.AXOLOTL,
                DataComponents.AXOLOTL_VARIANT,
                Axolotl.Variant.BLUE,
                "blue");
        helper.succeed();
    }

    /** A rabbit's coat is stored by its name. */
    public static void aRabbitDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.RABBIT,
                DataComponents.RABBIT_VARIANT,
                Rabbit.Variant.WHITE_SPLOTCHED,
                "white_splotched");
        helper.succeed();
    }

    /** A mooshroom's colour is stored by its name. */
    public static void aMooshroomDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.MOOSHROOM,
                DataComponents.MOOSHROOM_VARIANT,
                MushroomCow.Variant.BROWN,
                "brown");
        helper.succeed();
    }

    /** Only a wool colour that a sheep spawns with is stored, by its name. */
    public static void aSheepDrawRecordsItsVariant(GameTestHelper helper) {
        Map<DyeColor, String> naturalWool =
                Map.of(
                        DyeColor.WHITE, "white",
                        DyeColor.LIGHT_GRAY, "light_gray",
                        DyeColor.GRAY, "gray",
                        DyeColor.BLACK, "black",
                        DyeColor.BROWN, "brown",
                        DyeColor.PINK, "pink");
        for (DyeColor wool : DyeColor.values()) {
            var sheep = helper.spawn(EntityTypes.SHEEP, DRAW_POS);
            sheep.setComponent(DataComponents.SHEEP_COLOR, wool);
            helper.assertTrue(
                    Objects.equals(
                            variantDraw(helper, sheep, EntityTypes.SHEEP), naturalWool.get(wool)),
                    "wrong variant in the sample of a sheep with wool colour " + wool);
        }
        helper.succeed();
    }

    /** A colour that no sheep spawns with is a dye, so the sample is of a plain sheep. */
    public static void aDyedSheepDrawRecordsNoVariant(GameTestHelper helper) {
        var sheep = helper.spawn(EntityTypes.SHEEP, DRAW_POS);
        sheep.setComponent(DataComponents.SHEEP_COLOR, DyeColor.BLUE);
        Player player = player(helper, 1);
        draw(player, sheep);
        DNAData sample = onlySample(helper, player, EntityTypes.SHEEP);
        helper.assertTrue(sample.getVariant() == null, "a dyed sheep's sample has a variant");
        helper.assertValueEqual(
                sample.getDonorLabel(),
                EntityTypes.SHEEP.getDescription(),
                "name of a dyed sheep's sample");
        helper.succeed();
    }

    /** A horse with no marking is stored by its coat only. */
    public static void aHorseDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.HORSE,
                DataComponents.HORSE_VARIANT,
                Variant.CHESTNUT,
                "chestnut");
        helper.succeed();
    }

    /** A llama's coat is stored by its name. */
    public static void aLlamaDrawRecordsItsVariant(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.LLAMA,
                DataComponents.LLAMA_VARIANT,
                Llama.Variant.GRAY,
                "gray");
        helper.succeed();
    }

    private static <T> Holder<T> registered(
            GameTestHelper helper, ResourceKey<Registry<T>> registry, ResourceKey<T> variant) {
        return helper.getLevel().registryAccess().lookupOrThrow(registry).getOrThrow(variant);
    }

    private static <T> void assertVariantDraw(
            GameTestHelper helper,
            EntityType<? extends LivingEntity> type,
            DataComponentType<T> component,
            T variant,
            String expectedId) {
        var animal = helper.spawn(type, DRAW_POS);
        animal.setComponent(component, variant);
        helper.assertValueEqual(
                variantDraw(helper, animal, type), expectedId, "variant in the sample of " + type);
    }

    /** Returns the variant that one draw from the animal stores on its sample, or null for none. */
    private static @Nullable String variantDraw(
            GameTestHelper helper, LivingEntity animal, EntityType<?> sampleType) {
        if (animal instanceof AbstractHorse horse) {
            // Vanilla's click makes an untamed one mad before it uses the item.
            horse.setTamed(true);
        }
        Player player = player(helper, 1);
        draw(player, animal);
        return onlySample(helper, player, sampleType).getVariant();
    }

    /** The marking of a horse is a second part of its id. */
    public static void aHorseDrawRecordsCoatAndMarking(GameTestHelper helper) {
        var horse = helper.spawn(EntityTypes.HORSE, DRAW_POS);
        AnimalVariants.apply(horse, "chestnut.white_dots", helper.getLevel().registryAccess());
        helper.assertValueEqual(horse.getVariant(), Variant.CHESTNUT, "horse coat");
        helper.assertValueEqual(horse.getMarkings(), Markings.WHITE_DOTS, "horse marking");
        helper.assertValueEqual(
                variantDraw(helper, horse, EntityTypes.HORSE),
                "chestnut.white_dots",
                "sample horse coat and marking");
        helper.succeed();
    }

    /** What a llama carries and wears is not part of its variant. */
    public static void aLlamaWithACarpetAndAChestRecordsOnlyItsCoat(GameTestHelper helper) {
        var llama = helper.spawn(EntityTypes.LLAMA, DRAW_POS);
        llama.setComponent(DataComponents.LLAMA_VARIANT, Llama.Variant.WHITE);
        llama.setChest(true);
        llama.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.CARPET.pick(DyeColor.CYAN)));
        helper.assertValueEqual(
                variantDraw(helper, llama, EntityTypes.LLAMA), "white", "sample llama coat");
        helper.succeed();
    }

    /** A donkey has one look, so its chest gives its sample no variant. */
    public static void aDonkeyWithAChestRecordsNoVariant(GameTestHelper helper) {
        var donkey = helper.spawn(EntityTypes.DONKEY, DRAW_POS);
        donkey.setChest(true);
        helper.assertTrue(
                variantDraw(helper, donkey, EntityTypes.DONKEY) == null, "donkey variant");
        helper.succeed();
    }

    /** A trader llama fills the drive entry of a llama with the same coat. */
    public static void aTraderLlamaDrawGivesALlamaSampleWithItsCoat(GameTestHelper helper) {
        var llama = helper.spawn(EntityTypes.TRADER_LLAMA, DRAW_POS);
        llama.setComponent(DataComponents.LLAMA_VARIANT, Llama.Variant.BROWN);
        helper.assertValueEqual(
                variantDraw(helper, llama, EntityTypes.LLAMA), "brown", "sample llama coat");
        helper.succeed();
    }

    /** Drives of older worlds hold these two id forms, so a new draw must give the same ones. */
    public static void aParrotAndACatDrawKeepTheirOldVariantIds(GameTestHelper helper) {
        assertVariantDraw(
                helper,
                EntityTypes.PARROT,
                DataComponents.PARROT_VARIANT,
                Parrot.Variant.YELLOW_BLUE,
                "yellow_blue");
        assertVariantDraw(
                helper,
                EntityTypes.CAT,
                DataComponents.CAT_VARIANT,
                registered(helper, Registries.CAT_VARIANT, CatVariants.SIAMESE),
                "minecraft:siamese");
        helper.succeed();
    }

    /** Each id form has its own language line; an id with no line still shows the species. */
    public static void theTooltipNamesTheVariantForARegistryIdAndForAnEnumId(
            GameTestHelper helper) {
        assertDonorLabel(helper, EntityTypes.WOLF, "minecraft:pale", "wolf.minecraft.pale");
        assertDonorLabel(helper, EntityTypes.PARROT, "red_blue", "parrot.minecraft.red_blue");
        assertDonorLabel(helper, EntityTypes.SHEEP, "pink", "sheep.minecraft.pink");
        assertDonorLabel(helper, EntityTypes.HORSE, "chestnut", "horse.minecraft.chestnut");
        assertTooltip(
                helper,
                variantSyringe(EntityTypes.HORSE, "chestnut.white_dots"),
                "item.projectnublar.syringe.dna",
                containsLine(
                        donorLabel(
                                "horse.marking.minecraft.white_dots",
                                donorLabel(
                                        "horse.minecraft.chestnut",
                                        EntityTypes.HORSE.getDescription()))));
        helper.succeed();
    }

    private static void assertDonorLabel(
            GameTestHelper helper, EntityType<?> type, String variant, String key) {
        assertTooltip(
                helper,
                variantSyringe(type, variant),
                "item.projectnublar.syringe.dna",
                containsLine(donorLabel(key, type.getDescription())));
    }

    private static ItemStack variantSyringe(EntityType<?> type, String variant) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setVariant(variant);
        sample.setDnaPercentage(0.5);
        ItemStack stack = new ItemStack(ItemInit.SYRINGE.get());
        sample.saveTo(stack);
        return stack;
    }

    private static Component donorLabel(String key, Component animal) {
        // A coat or variant with no line shows the words of its id; a marking shows its coat alone.
        String words = ProjectNublar.checkReplace(key.substring(key.lastIndexOf('.') + 1));
        String fallback = key.contains(".marking.") ? "%s" : words + " %s";
        return Component.translatableWithFallback(
                "tooltip.projectnublar.syringe." + key, fallback, animal);
    }

    private static Component containsLine(Component donor) {
        return Component.translatable(
                "tooltip.projectnublar.syringe.contains", DNAData.percentText(0.5), donor);
    }

    /** Ineligible targets leave the syringe in hand and take no damage. */
    public static void aMinecartAnArmorStandAndAPlayerGiveNothing(GameTestHelper helper) {
        Player player = player(helper, 1);
        var cart = helper.spawn(EntityTypes.MINECART, DRAW_POS);
        float damage = cart.getDamage();
        draw(player, cart);
        helper.assertValueEqual(cart.getDamage(), damage, "minecart damage");
        assertEmptySyringes(helper, player, 1);
        assertNoDraw(helper, player, helper.spawn(EntityTypes.ARMOR_STAND, DRAW_POS));
        assertNoDraw(helper, player, player(helper, 0));
        helper.succeed();
    }

    /** A dinosaur gives no sample and still obeys its owner's sit and stand commands. */
    public static void aDinosaurGivesNothing(GameTestHelper helper) {
        Player owner = player(helper, 1);
        TamableAnimal dinosaur = helper.spawn(EntityInit.VELOCIRAPTOR.get(), DRAW_POS);
        assertNoDraw(helper, owner, dinosaur);

        dinosaur.tame(owner);
        assertNoDraw(helper, owner, dinosaur);
        helper.assertTrue(dinosaur.isOrderedToSit(), "owner's syringe click should order a sit");
        assertNoDraw(helper, owner, dinosaur);
        helper.assertTrue(!dinosaur.isOrderedToSit(), "second syringe click should order a stand");
        helper.succeed();
    }

    private static void assertNoDraw(GameTestHelper helper, Player player, LivingEntity target) {
        float before = target.getHealth();
        draw(player, target);
        assertEmptySyringes(helper, player, 1);
        helper.assertTrue(samples(player).isEmpty(), "ineligible target produced a sample");
        helper.assertValueEqual(target.getHealth(), before, "ineligible target HP");
    }

    /** With no inventory slot available, exactly one filled syringe drops at the player. */
    public static void aFullInventoryDropsTheFilledSyringe(GameTestHelper helper) {
        Player player = player(helper, 2);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (slot != player.getInventory().getSelectedSlot()) {
                player.getInventory().setItem(slot, new ItemStack(Items.STONE));
            }
        }
        draw(player, helper.spawn(EntityTypes.COW, DRAW_POS));
        assertEmptySyringes(helper, player, 1);
        helper.assertTrue(samples(player).isEmpty(), "filled syringe in a full inventory");
        var drops = helper.findEntities(EntityTypes.ITEM, 3, 2, 3, 5);
        helper.assertValueEqual(drops.size(), 1, "dropped items near the player");
        assertSample(helper, drops.getFirst().getItem(), EntityTypes.COW);
        helper.succeed();
    }

    /** A real draw keeps both fish colours and both draws contribute to the same drive entry. */
    public static void aTropicalFishDrawKeepsItsTwoColours(GameTestHelper helper) {
        var fish = helper.spawn(EntityTypes.TROPICAL_FISH, DRAW_POS);
        fish.setComponent(DataComponents.TROPICAL_FISH_PATTERN_COLOR, DyeColor.ORANGE);
        fish.setComponent(DataComponents.TROPICAL_FISH_BASE_COLOR, DyeColor.WHITE);
        Player player = player(helper, 1);
        draw(player, fish);
        DNAData first = onlySample(helper, player, EntityTypes.TROPICAL_FISH);
        helper.assertValueEqual(first.gettFish1(), DyeColor.ORANGE, "drawn pattern colour");
        helper.assertValueEqual(first.gettFish2(), DyeColor.WHITE, "drawn base colour");
        assertTooltip(
                helper,
                samples(player).getFirst(),
                "item.projectnublar.syringe.dna",
                Component.translatable(
                        "tooltip.projectnublar.syringe.contains",
                        DNAData.percentText(first.getDnaPercentage()),
                        EntityTypes.TROPICAL_FISH.getDescription()),
                Component.translatable(
                        "tooltip.projectnublar.tropical",
                        Component.translatable("color.minecraft.orange"),
                        Component.translatable("color.minecraft.white")));

        fish.setComponent(DataComponents.TROPICAL_FISH_PATTERN_COLOR, DyeColor.BLACK);
        fish.setComponent(DataComponents.TROPICAL_FISH_BASE_COLOR, DyeColor.BLUE);
        Player secondPlayer = player(helper, 1);
        draw(secondPlayer, fish);
        DNAData second = onlySample(helper, secondPlayer, EntityTypes.TROPICAL_FISH);
        DriveData drive = DriveData.EMPTY.withSample(first).withSample(second);
        helper.assertValueEqual(
                drive.ids(), Set.of("minecraft:tropical_fish"), "tropical fish drive entries");
        helper.assertValueEqual(
                drive.fishColours(),
                Set.of(DyeColor.ORANGE, DyeColor.WHITE, DyeColor.BLUE),
                "recorded colours exclude black");
        int total =
                (int)
                        Math.round(
                                DriveData.FULL_HUNDREDTHS
                                        * (first.getDnaPercentage() + second.getDnaPercentage()));
        helper.assertValueEqual(
                drive.speciesHundredths(EntityTypes.TROPICAL_FISH),
                Math.min(DriveData.FULL_HUNDREDTHS, total),
                "both draws contribute DNA");
        helper.succeed();
    }

    /** A chicken in love yields a syringe named for the chicken. */
    public static void aChickenInLoveGivesAnEmbryoSyringeNamedChicken(GameTestHelper helper) {
        assertNamedEmbryo(helper, EntityTypes.CHICKEN);
        helper.succeed();
    }

    /** A turtle in love yields a syringe named for the turtle. */
    public static void aTurtleInLoveGivesAnEmbryoSyringeNamedTurtle(GameTestHelper helper) {
        assertNamedEmbryo(helper, EntityTypes.TURTLE);
        helper.succeed();
    }

    private static void assertNamedEmbryo(
            GameTestHelper helper, EntityType<? extends Animal> type) {
        Player player = player(helper, 1);
        drawInLove(helper, player, type);
        ItemStack filled = player.getItemInHand(HAND);
        assertEmbryo(helper, filled);
        helper.assertValueEqual(
                filled.getHoverName(),
                Component.translatable(
                        "item.projectnublar.syringe.embryo_of", type.getDescription()),
                "embryo syringe name");
    }

    /** Chickens outside love mode still give ordinary chicken DNA. */
    public static void aChickenNotInLoveGivesDna(GameTestHelper helper) {
        Player player = player(helper, 1);
        draw(player, helper.spawn(EntityTypes.CHICKEN, DRAW_POS));
        onlySample(helper, player, EntityTypes.CHICKEN);
        helper.assertFalse(
                player.getItemInHand(HAND).has(DataComponentInit.EMBRYO.get()),
                "chicken DNA carried an embryo");
        helper.succeed();
    }

    /** Even a parrot put into love mode gives only parrot DNA. */
    public static void aParrotGivesDnaOnly(GameTestHelper helper) {
        Player player = player(helper, 1);
        drawInLove(helper, player, EntityTypes.PARROT);
        onlySample(helper, player, EntityTypes.PARROT);
        helper.assertFalse(
                player.getItemInHand(HAND).has(DataComponentInit.EMBRYO.get()),
                "parrot DNA carried an embryo");
        helper.succeed();
    }

    /** Neither embryo donor loses health, registers an attacker or leaves love mode. */
    public static void anEmbryoDrawLeavesTheAnimalInLoveAndUnhurt(GameTestHelper helper) {
        for (var type : List.of(EntityTypes.CHICKEN, EntityTypes.TURTLE)) {
            Player player = player(helper, 1);
            Animal animal = helper.spawn(type, DRAW_POS);
            animal.setInLove(player);
            int love = animal.getInLoveTime();
            float health = animal.getHealth();
            draw(player, animal);
            helper.assertValueEqual(animal.getHealth(), health, "donor health");
            helper.assertValueEqual(animal.getInLoveTime(), love, "donor love timer");
            helper.assertTrue(
                    animal.getTarget() == null && animal.getLastHurtByMob() == null,
                    "donor registered a target or attacker");
            assertEmbryo(helper, player.getItemInHand(HAND));
        }
        helper.succeed();
    }

    /**
     * A stacked syringe fills once, including when the only room for the result is on the ground.
     */
    public static void anEmbryoDrawUsesOneSyringe(GameTestHelper helper) {
        Player player = player(helper, 2);
        assertDrawSounds(helper, player, 1, () -> drawInLove(helper, player, EntityTypes.CHICKEN));
        assertEmptySyringes(helper, player, 1);
        var filled =
                player.getInventory().getNonEquipmentItems().stream()
                        .filter(stack -> stack.has(DataComponentInit.EMBRYO.get()))
                        .toList();
        helper.assertValueEqual(filled.size(), 1, "embryo stacks in inventory");
        assertEmbryo(helper, filled.getFirst());

        Player full = player(helper, 2);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (slot != full.getInventory().getSelectedSlot()) {
                full.getInventory().setItem(slot, new ItemStack(Items.STONE));
            }
        }
        drawInLove(helper, full, EntityTypes.TURTLE);
        assertEmptySyringes(helper, full, 1);
        var drops = helper.findEntities(EntityTypes.ITEM, 3, 2, 3, 5);
        helper.assertValueEqual(drops.size(), 1, "dropped embryo stacks");
        assertEmbryo(helper, drops.getFirst().getItem());
        helper.succeed();
    }

    private static void assertDrawSounds(
            GameTestHelper helper, Player player, long expected, Runnable draw) {
        // NeoForge requires loader-specific channel setup before a mock listener can join.
        if (!"Fabric".equals(Services.PLATFORM.getPlatformName())) {
            draw.run();
            return;
        }
        var players = helper.getLevel().getServer().getPlayerList();
        var listener = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        try {
            players.placeNewPlayer(
                    connection,
                    listener,
                    CommonListenerCookie.createInitial(listener.getGameProfile(), false));
            listener.snapTo(player.position());
            draw.run();
            long sounds =
                    channel.outboundMessages().stream()
                            .filter(packet ->
                                    packet instanceof ClientboundSoundPacket sound
                                            && sound.getSound().value() == SoundEvents.BEE_STING)
                            .count();
            helper.assertValueEqual(sounds, expected, "bee-sting sounds from the syringe");
        } finally {
            if (players.getPlayers().contains(listener)) {
                players.remove(listener);
            }
            channel.finishAndReleaseAll();
        }
    }

    /** The Egg Printer takes a dinosaur embryo, and neither an empty syringe nor a bird embryo. */
    public static void theEggPrinterSlotRefusesTheBirdEmbryoSyringe(GameTestHelper helper) {
        Player player = player(helper, 1);
        var printer = EggPrinterFixtures.place(helper, new BlockPos(6, 1, 6));
        var slot = new EggPrinterMenu(0, player.getInventory(), printer).getSlot(0);
        helper.assertFalse(
                slot.mayPlace(player.getItemInHand(HAND)), "printer took an empty syringe");
        drawInLove(helper, player, EntityTypes.CHICKEN);
        assertEmbryo(helper, player.getItemInHand(HAND));
        helper.assertFalse(
                slot.mayPlace(player.getItemInHand(HAND)), "printer took the bird embryo");
        var rex = DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get());
        helper.assertTrue(
                slot.mayPlace(SyringeItem.dinoEmbryo(rex)), "printer refused a dinosaur embryo");
        helper.succeed();
    }

    /** An item save keeps the turtle donor, and older embryo items still have a readable name. */
    public static void theDonorSurvivesASaveAndLoad(GameTestHelper helper) {
        Player player = player(helper, 1);
        drawInLove(helper, player, EntityTypes.TURTLE);
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var saved =
                (CompoundTag)
                        ItemStack.CODEC.encodeStart(ops, player.getItemInHand(HAND)).getOrThrow();
        var components = saved.getCompoundOrEmpty("components");
        helper.assertValueEqual(
                components.getStringOr("projectnublar:embryo_donor", ""),
                "minecraft:turtle",
                "saved embryo donor");
        var loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        assertEmbryo(helper, loaded);
        helper.assertValueEqual(
                loaded.getHoverName(),
                Component.translatable(
                        "item.projectnublar.syringe.embryo_of",
                        EntityTypes.TURTLE.getDescription()),
                "loaded name");
        components.remove("projectnublar:embryo_donor");
        var legacy = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        assertEmbryo(helper, legacy);
        helper.assertValueEqual(
                legacy.getHoverName(),
                Component.translatable("item.projectnublar.syringe.embryo"),
                "legacy name");
        helper.succeed();
    }

    /** Checks that one Silverfish draw fills one syringe and deals the configured damage. */
    public static void aSilverfishDrawGivesSilverfishDna(GameTestHelper helper) {
        var silverfish = helper.spawnWithNoFreeWill(EntityTypes.SILVERFISH, DRAW_POS);
        Player player = player(helper, 2);
        float before = silverfish.getHealth();

        draw(player, silverfish);

        onlySample(helper, player, EntityTypes.SILVERFISH);
        assertEmptySyringes(helper, player, 1);
        helper.assertValueEqual(
                silverfish.getHealth(),
                before - (float) NublarConfig.syringeDamage(),
                "Silverfish HP after one draw");
        helper.succeed();
    }

    /** Checks that the empty syringe is followed by one embryo syringe per tagged donor. */
    public static void theSyringeTabHoldsAnEmbryoSyringeOfEachEmbryoDonor(GameTestHelper helper) {
        var level = helper.getLevel();
        var registries = level.registryAccess();
        var tab = CreativeTabInit.SYRINGE_TAB.get();
        tab.buildContents(
                new CreativeModeTab.ItemDisplayParameters(
                        level.enabledFeatures(), false, registries));
        var entries = tab.getDisplayItems().iterator();
        ItemStack empty = new ItemStack(ItemInit.SYRINGE.get());
        helper.assertTrue(
                entries.hasNext() && ItemStack.matches(entries.next(), empty),
                "expected an empty syringe first");

        var donors = registries.getOrThrow(TagInit.EMBRYO_ENTITY);
        helper.assertTrue(donors.size() > 0, "no embryo donors loaded");
        for (var donor : donors) {
            helper.assertTrue(entries.hasNext(), "missing embryo syringe for " + donor.value());
            ItemStack stack = entries.next();
            assertEmbryo(helper, stack);
            helper.assertTrue(
                    stack.get(DataComponentInit.EMBRYO_DONOR.get()) == donor.value(),
                    "expected embryo donor " + donor.value());
        }
        while (entries.hasNext()) {
            helper.assertFalse(
                    entries.next().has(DataComponentInit.EMBRYO.get()), "extra embryo syringe");
        }
        helper.succeed();
    }

    private static void drawInLove(
            GameTestHelper helper, Player player, EntityType<? extends Animal> type) {
        var animal = helper.spawn(type, DRAW_POS);
        animal.setInLove(player);
        draw(player, animal);
    }

    private static void assertEmbryo(GameTestHelper helper, ItemStack stack) {
        helper.assertTrue(
                stack.is(ItemInit.SYRINGE.get())
                        && stack.getOrDefault(DataComponentInit.EMBRYO.get(), false),
                "missing embryo syringe");
        helper.assertValueEqual(stack.getCount(), 1, "filled embryo syringe count");
        helper.assertFalse(
                stack.has(DataComponentInit.DNA_DATA.get()), "embryo syringe carried DNA");
    }

    private static void assertTooltip(
            GameTestHelper helper, ItemStack stack, String nameKey, Component... expectedLines) {
        helper.assertValueEqual(
                stack.getHoverName(), Component.translatable(nameKey), "filled syringe name");
        var lines =
                stack.getTooltipLines(
                        Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL);
        helper.assertValueEqual(
                lines.subList(1, lines.size()), List.of(expectedLines), "filled syringe tooltip");
    }

    private static Player player(GameTestHelper helper, int count) {
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, DRAW_POS);
        player.setItemInHand(HAND, new ItemStack(ItemInit.SYRINGE.get(), count));
        return player;
    }

    private static void draw(Player player, Entity target) {
        player.interactOn(target, HAND, Vec3.ZERO);
    }

    private static List<ItemStack> samples(Player player) {
        return player.getInventory().getNonEquipmentItems().stream()
                .filter(stack -> stack.has(DataComponentInit.DNA_DATA.get()))
                .toList();
    }

    private static DNAData onlySample(GameTestHelper helper, Player player, EntityType<?> type) {
        var filled = samples(player);
        helper.assertValueEqual(filled.size(), 1, "sample stacks after drawing from " + type);
        return assertSample(helper, filled.getFirst(), type);
    }

    private static DNAData assertSample(
            GameTestHelper helper, ItemStack stack, EntityType<?> type) {
        helper.assertTrue(stack.is(ItemInit.SYRINGE.get()), "sample item is a syringe");
        helper.assertValueEqual(stack.getCount(), 1, "filled syringe count");
        DNAData sample = DNAData.fromStack(stack);
        helper.assertValueEqual(sample.getSource(), DnaSource.SYRINGE, "sample source");
        helper.assertValueEqual(sample.getEntityType(), type, "sample species");
        return sample;
    }

    private static void assertEmptySyringes(GameTestHelper helper, Player player, int count) {
        ItemStack held = player.getItemInHand(HAND);
        helper.assertTrue(
                held.is(ItemInit.SYRINGE.get())
                        && !held.has(DataComponentInit.DNA_DATA.get())
                        && !held.has(DataComponentInit.EMBRYO.get()),
                "hand should still contain empty syringes");
        helper.assertValueEqual(held.getCount(), count, "empty syringes in hand");
    }
}
