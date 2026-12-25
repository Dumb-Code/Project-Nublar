package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;

/** The syringe that holds a dinosaur embryo: its creative stacks, name, tooltip and use. */
public final class DinoEmbryoSyringeGameTests {
    private static final BlockPos ANIMAL_POS = new BlockPos(3, 2, 3);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final String EGG = "tooltip.projectnublar.egg.";

    private DinoEmbryoSyringeGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * The syringe tab has one syringe per dinosaur, each with an unedited genome at 100 %. They
     * come right after the bird embryos, before the first DNA syringe.
     */
    public static void theSyringeTabHoldsOneDinoEmbryoSyringePerSpeciesWithACleanGenome(
            GameTestHelper helper) {
        Set<EntityType<?>> missing = AllVariantTubeGameTests.dinosaurs();
        boolean birdsDone = false;
        for (ItemStack stack :
                AllVariantTubeGameTests.contents(helper, CreativeTabInit.SYRINGE_TAB.get())) {
            DinoData genome = stack.get(DataComponentInit.DINO_DATA.get());
            if (genome == null) {
                helper.assertFalse(
                        stack.has(DataComponentInit.DNA_DATA.get()) && !missing.isEmpty(),
                        "a DNA syringe comes before the dinosaur embryos");
                helper.assertFalse(
                        SyringeItem.isBirdEmbryo(stack) && birdsDone,
                        "a bird embryo comes after the dinosaur embryos");
                continue;
            }
            birdsDone = true;
            EntityType<?> type = genome.getBaseDino();
            helper.assertTrue(missing.remove(type), "unexpected or second syringe of " + type);
            helper.assertTrue(SyringeItem.isDinoEmbryo(stack), "no dinosaur embryo: " + type);
            DinoData clean = new DinoData();
            clean.setBaseDino(type);
            clean.setBasePercentage(100);
            helper.assertValueEqual(genome, clean, "creative genome of " + type);
        }
        helper.assertTrue(missing.isEmpty(), "no dinosaur-embryo syringe of " + missing);
        helper.succeed();
    }

    /** The syringe carries only the genome, is no bird embryo, and has the name of its species. */
    public static void aDinoEmbryoSyringeHasNoEmbryoComponentAndItsSpeciesName(
            GameTestHelper helper) {
        for (EntityType<?> type : AllVariantTubeGameTests.dinosaurs()) {
            ItemStack stack = SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(type));
            helper.assertTrue(stack.is(ItemInit.SYRINGE.get()), "the item is " + stack);
            helper.assertValueEqual(stack.getCount(), 1, "syringes in the stack");
            helper.assertFalse(stack.has(DataComponentInit.EMBRYO.get()), "a bird embryo");
            helper.assertFalse(stack.has(DataComponentInit.EMBRYO_DONOR.get()), "a bird donor");
            helper.assertFalse(stack.has(DataComponentInit.DNA_DATA.get()), "a DNA sample");
            helper.assertTrue(SyringeItem.isDinoEmbryo(stack), "no dinosaur embryo: " + type);
            helper.assertFalse(SyringeItem.isBirdEmbryo(stack), "a bird embryo: " + type);
            helper.assertValueEqual(
                    stack.getHoverName(),
                    Component.translatable(
                            "item.projectnublar.syringe.dino_embryo", type.getDescription()),
                    "name of the syringe of " + type);
        }
        helper.succeed();
    }

    /** The cow and the chicken change no speed, so the speed line is the edit alone. */
    public static void theTooltipShowsFullSpeciesDonorsEditsGenderAndFailureChance(
            GameTestHelper helper) {
        EntityType<?> base = EntityInit.TYRANNOSAURUS_REX.get();
        DinoData genome =
                DefaultBase.cleanGenome(base).withGenderChoice(GenderChoice.FEMALE, false);
        genome.setBasePercentage(75);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 20);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.CHICKEN, null), 5);
        genome.setGeneValue(GeneInit.SPEED.get(), 20);

        // Chicken DNA counts for half (D868), so 20 % + 2.5 % donors give 25 % x (22.5 / 50)^2 =
        // 5.06 % failure, and the edit adds 2 %.
        helper.assertValueEqual(
                details(helper, SyringeItem.dinoEmbryo(genome)),
                List.of(
                        Component.translatable("dna_state.projectnublar.full"),
                        base.getDescription(),
                        Component.translatable(
                                EGG + "may_be_random",
                                Component.translatable(
                                        "gui.projectnublar.sequencer.edit.gender.female")),
                        Component.translatable(EGG + "incubation_failure", 7L),
                        Component.translatable(
                                EGG + "edit",
                                Component.translatable("gene.projectnublar.speed"),
                                20L),
                        Component.translatable(
                                EGG + "donor", EntityTypes.COW.getDescription(), 20L),
                        Component.translatable(
                                EGG + "donor", EntityTypes.CHICKEN.getDescription(), 5L)),
                "tooltip of the dinosaur-embryo syringe");
        helper.succeed();
    }

    /** A genome with no base, or with a base that is no dinosaur, shows as a plain syringe. */
    public static void aSyringeWithABrokenGenomeHasThePlainNameAndNoGenomeLines(
            GameTestHelper helper) {
        ItemStack noBase =
                SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get()));
        helper.assertTrue(SyringeItem.isDinoEmbryo(noBase), "the whole genome was refused");
        helper.assertFalse(details(helper, noBase).isEmpty(), "the whole genome has no lines");
        // saveTo would store a missing base as the pig, as a save does.
        noBase.set(DataComponentInit.DINO_DATA.get(), new DinoData());
        assertPlain(helper, noBase, "no base");

        ItemStack noDinosaur =
                SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(EntityInit.PLACED_EGG.get()));
        assertPlain(helper, noDinosaur, "a base that is no dinosaur");
        helper.succeed();
    }

    private static void assertPlain(GameTestHelper helper, ItemStack stack, String genome) {
        helper.assertTrue(stack.has(DataComponentInit.DINO_DATA.get()), "lost genome: " + genome);
        helper.assertFalse(SyringeItem.isDinoEmbryo(stack), "a dinosaur embryo with " + genome);
        helper.assertValueEqual(
                stack.getHoverName(),
                Component.translatable("item.projectnublar.syringe"),
                "name with " + genome);
        helper.assertValueEqual(details(helper, stack), List.of(), "tooltip with " + genome);
    }

    /** The {@code embryo} component alone makes a bird embryo; a genome beside it does not. */
    public static void anOlderBirdSyringeWithNoDonorIsStillABirdEmbryo(GameTestHelper helper) {
        ItemStack bird = new ItemStack(ItemInit.SYRINGE.get());
        helper.assertFalse(SyringeItem.isBirdEmbryo(bird), "the empty syringe is a bird embryo");
        bird.set(DataComponentInit.EMBRYO.get(), true);
        helper.assertTrue(SyringeItem.isBirdEmbryo(bird), "the older syringe is no bird embryo");
        helper.assertFalse(SyringeItem.isDinoEmbryo(bird), "the bird embryo is a dinosaur's");
        helper.assertValueEqual(
                bird.getHoverName(),
                Component.translatable("item.projectnublar.syringe.embryo"),
                "name of the older syringe");

        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        tube.set(DataComponentInit.EMBRYO.get(), true);
        helper.assertFalse(SyringeItem.isBirdEmbryo(tube), "a test tube is a bird embryo");
        ItemStack genomeTube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        DefaultBase.cleanGenome(EntityInit.TRICERATOPS.get()).saveTo(genomeTube);
        helper.assertFalse(
                SyringeItem.isDinoEmbryo(genomeTube), "a test tube is a dinosaur embryo");

        DefaultBase.cleanGenome(EntityInit.TRICERATOPS.get()).saveTo(bird);
        helper.assertFalse(SyringeItem.isBirdEmbryo(bird), "a genome is a bird embryo");
        helper.succeed();
    }

    /** An empty syringe draws from the same cow first, so only the embryo stops the second draw. */
    public static void aDinoEmbryoSyringeDrawsNoSample(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, ANIMAL_POS);
        Player drawer = player(helper, new ItemStack(ItemInit.SYRINGE.get()));
        drawer.interactOn(cow, HAND, Vec3.ZERO);
        helper.assertTrue(
                drawer.getItemInHand(HAND).has(DataComponentInit.DNA_DATA.get()),
                "the empty syringe drew no cow DNA");
        helper.assertValueEqual(cow.getHealth(), 9.0F, "cow HP after one draw");
        assertNoDraw(helper, cow);
        helper.assertValueEqual(cow.getHealth(), 9.0F, "cow HP after the dinosaur embryo");

        var chicken = helper.spawn(EntityTypes.CHICKEN, ANIMAL_POS);
        chicken.setInLove(drawer);
        assertNoDraw(helper, chicken);
        helper.assertTrue(chicken.isInLove(), "the chicken lost its love");
        helper.succeed();
    }

    private static void assertNoDraw(GameTestHelper helper, LivingEntity animal) {
        ItemStack filled =
                SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get()));
        Player player = player(helper, filled.copy());
        player.interactOn(animal, HAND, Vec3.ZERO);
        helper.assertTrue(
                ItemStack.matches(player.getItemInHand(HAND), filled),
                "the syringe changed on " + animal.getType());
        long stacks =
                player.getInventory().getNonEquipmentItems().stream()
                        .filter(stack -> !stack.isEmpty())
                        .count();
        helper.assertValueEqual(stacks, 1L, "stacks after a use on " + animal.getType());
    }

    private static Player player(GameTestHelper helper, ItemStack held) {
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, ANIMAL_POS);
        player.setItemInHand(HAND, held);
        return player;
    }

    /** Returns the tooltip lines under the name. */
    private static List<Component> details(GameTestHelper helper, ItemStack stack) {
        var lines =
                stack.getTooltipLines(
                        Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL);
        return List.copyOf(lines.subList(1, lines.size()));
    }
}
