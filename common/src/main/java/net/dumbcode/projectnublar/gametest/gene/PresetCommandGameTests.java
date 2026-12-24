package net.dumbcode.projectnublar.gametest.gene;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.NamedVariantLog;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.machine.command.PresetCommand;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * GameTests of the named-variant log line and of {@code /projectnublar debug preset} (F1.5b Task
 * 26). Each gives the Velociraptor named variants and sets the slider range, and puts both back in
 * the same tick; each runs alone. Run a test with {@code /test run projectnublar:<name>}, where the
 * name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code arangechangelogsthecutgenesonetime}
 *   <li>{@code debugpresetchangesnothingandneedslevel2}
 * </ul>
 */
public final class PresetCommandGameTests {
    private static final String RANGE_AT_FULL = "editing.slider_range.at_full";

    private static final int RANGE = 30;

    private static final int SMALLER_RANGE = 20;

    private static final String BLUE = "blue";

    private static final String CALM = "calm";

    private static final BlockPos ANIMAL = new BlockPos(6, 1, 6);

    private static final int PLAYER_DISTANCE_BLOCKS = 2;

    /** The animal's own aggression edit before the command. */
    private static final double OWN_EDIT = 10;

    private PresetCommandGameTests() {
        throw new AssertionError("No PresetCommandGameTests instances");
    }

    /**
     * The log has one line for each named variant with a cut gene: at a species load, at a change
     * of the slider range with the new values, and at the next load; a reload that changes neither
     * logs nothing. A second build of the commands, as after a resource reload, adds no line.
     */
    public static void aRangeChangeLogsTheCutGenesOneTime(GameTestHelper helper) {
        MachineCommand.register(new CommandDispatcher<>());
        MachineCommand.register(new CommandDispatcher<>());
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        ModConfigSpec.IntValue range = NublarConfig.SERVER_SPEC.getValues().get(RANGE_AT_FULL);
        int rangeBefore = range.getAsInt();
        try {
            range.set(RANGE);
            Map<EntityType<?>, SpeciesData> records = withNamedVariants(loaded);
            List<String> atThirty =
                    List.of(
                            "velociraptor/blue: aggression 40 -> 30 (slider range ±30);"
                                    + " stress_tolerance -45 -> -30");
            List<String> atTwenty =
                    List.of(
                            "velociraptor/blue: aggression 40 -> 20 (slider range ±20);"
                                    + " stress_tolerance -45 -> -20",
                            "velociraptor/calm: social 25 -> 20, "
                                    + groupSize(records, SMALLER_RANGE)
                                    + " (slider range ±20)");

            List<String> atLoad = linesOf(() -> SpeciesRegistry.replace(records));
            range.set(SMALLER_RANGE);
            List<String> atChange = linesOf(RuleReloads::changed);
            List<String> atSameRange = linesOf(RuleReloads::changed);
            List<String> atNextLoad = linesOf(() -> SpeciesRegistry.replace(records));

            helper.assertValueEqual(atLoad, atThirty, "the lines of a species load");
            helper.assertValueEqual(atChange, atTwenty, "the lines of a range change");
            helper.assertValueEqual(atSameRange, List.of(), "the lines of an unchanged range");
            helper.assertValueEqual(atNextLoad, atTwenty, "the lines of the next species load");
        } finally {
            range.set(rangeBefore);
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    /**
     * The command prints each gene of the variant for the Velociraptor in sight, with the animal's
     * own value now. The animal's genome and the operator's inventory stay equal. It answers an
     * unknown variant, and a look at no animal, with one message, and a source of level 0 cannot
     * run it.
     */
    public static void debugPresetChangesNothingAndNeedsLevel2(GameTestHelper helper) {
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        ModConfigSpec.IntValue range = NublarConfig.SERVER_SPEC.getValues().get(RANGE_AT_FULL);
        int rangeBefore = range.getAsInt();
        try {
            range.set(RANGE);
            SpeciesRegistry.replace(withNamedVariants(loaded));
            checkTheCommand(helper);
        } finally {
            range.set(rangeBefore);
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    private static void checkTheCommand(GameTestHelper helper) {
        Dinosaur animal = helper.spawn(EntityInit.VELOCIRAPTOR.get(), ANIMAL);
        DinoData genome = DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get());
        genome.setGeneValue(GeneInit.AGGRESSION.get(), OWN_EDIT);
        animal.setDinoData(genome);
        ServerPlayer operator = MachineFrameworkGameTests.makeMenuPlayer(helper, ANIMAL);
        operator.snapTo(animal.position().add(0, 0, -PLAYER_DISTANCE_BLOCKS));
        operator.lookAt(EntityAnchorArgument.Anchor.EYES, animal.getBoundingBox().getCenter());
        operator.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        DinoData genomeBefore = animal.getDinoData().copy();
        List<ItemStack> itemsBefore = itemsOf(operator);
        Output output = new Output();
        CommandSourceStack source =
                helper.getLevel()
                        .getServer()
                        .createCommandSourceStack()
                        .withEntity(operator)
                        .withSource(output);

        run(helper, source, BLUE, 2);
        helper.assertValueEqual(
                output.take(),
                List.of(
                        PresetCommand.HEADER_KEY + " [blue, 30]",
                        PresetCommand.GENE_KEY + " [10, 40, 30]",
                        PresetCommand.GENE_KEY + " [0, -45, -30]"),
                "the lines of the variant with two cut genes");
        run(helper, source, CALM, 2);
        helper.assertValueEqual(
                output.take().get(1),
                PresetCommand.GENE_EFFECT_KEY
                        + " [0, 25, 25, "
                        + groupSize(SpeciesRegistry.records(), 25)
                        + "]",
                "the line of the social gene");
        run(helper, source, "no_such_variant", 0);
        helper.assertValueEqual(
                output.take(),
                List.of(PresetCommand.UNKNOWN_KEY + " [no_such_variant]"),
                "the answer to an unknown variant");
        assertRefused(helper, source.withPermission(PermissionSet.NO_PERMISSIONS));

        helper.assertValueEqual(animal.getDinoData(), genomeBefore, "the animal's genome");
        assertSameItems(helper, operator, itemsBefore);

        operator.lookAt(
                EntityAnchorArgument.Anchor.EYES,
                operator.getEyePosition().add(0, 0, -PLAYER_DISTANCE_BLOCKS));
        run(helper, source, BLUE, 0);
        helper.assertValueEqual(
                output.take(),
                List.of(PresetCommand.NO_ANIMAL_KEY + " []"),
                "the answer with no animal in sight");
    }

    /** Runs the command for a variant as level 2 and checks its result. */
    private static void run(
            GameTestHelper helper, CommandSourceStack source, String variant, int expected) {
        try {
            int result =
                    execute(
                            helper,
                            source.withPermission(LevelBasedPermissionSet.GAMEMASTER),
                            variant);
            helper.assertValueEqual(result, expected, "the result of debug preset " + variant);
        } catch (CommandSyntaxException e) {
            throw helper.assertionException(
                    Component.literal("debug preset was refused: " + e.getMessage()));
        }
    }

    private static void assertRefused(GameTestHelper helper, CommandSourceStack source) {
        try {
            execute(helper, source, BLUE);
        } catch (CommandSyntaxException _) {
            // The source cannot use the command, so the dispatcher does not know it.
            return;
        }
        throw helper.assertionException(
                Component.literal("debug preset ran for a source of level 0"));
    }

    private static int execute(GameTestHelper helper, CommandSourceStack source, String variant)
            throws CommandSyntaxException {
        return helper.getLevel()
                .getServer()
                .getCommands()
                .getDispatcher()
                .execute("projectnublar debug preset " + variant, source);
    }

    private static void assertSameItems(
            GameTestHelper helper, ServerPlayer player, List<ItemStack> expected) {
        List<ItemStack> items = itemsOf(player);
        helper.assertValueEqual(items.size(), expected.size(), "the slots of the inventory");
        for (int slot = 0; slot < items.size(); slot++) {
            helper.assertTrue(
                    ItemStack.matches(items.get(slot), expected.get(slot)),
                    "the command changed inventory slot " + slot);
        }
    }

    private static List<ItemStack> itemsOf(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        List<ItemStack> items = new ArrayList<>(inventory.getContainerSize());
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            items.add(inventory.getItem(slot).copy());
        }
        return items;
    }

    /** The records with two named variants of the Velociraptor, which the shipped file has not. */
    private static Map<EntityType<?>, SpeciesData> withNamedVariants(
            Map<EntityType<?>, SpeciesData> loaded) {
        EntityType<?> velociraptor = EntityInit.VELOCIRAPTOR.get();
        NamedVariant blue =
                new NamedVariant(
                        BLUE,
                        VariantLayer.OWN_SET,
                        Map.of(
                                GeneInit.AGGRESSION.get(),
                                40D,
                                GeneInit.STRESS_TOLERANCE.get(),
                                -45D));
        NamedVariant calm =
                new NamedVariant(
                        CALM,
                        VariantLayer.OWN_SET,
                        Map.of(GeneInit.SOCIAL.get(), 25D, GeneInit.TAMABILITY.get(), 10D));
        Map<EntityType<?>, SpeciesData> records = new HashMap<>(loaded);
        records.computeIfPresent(
                velociraptor, (type, record) -> withNamedVariants(record, List.of(blue, calm)));
        return records;
    }

    private static SpeciesData withNamedVariants(SpeciesData record, List<NamedVariant> variants) {
        SpeciesData.Look look = record.look();
        return new SpeciesData(
                record.entityType(),
                record.clade(),
                record.stats(),
                record.group(),
                record.breeding(),
                record.growth(),
                record.behaviour(),
                record.diet(),
                record.fossil(),
                record.movement(),
                new SpeciesData.Look(
                        look.eggModel(),
                        look.eggTint(),
                        look.variants(),
                        look.palettes(),
                        look.colourRange(),
                        look.colourFamilies(),
                        look.colourLinks(),
                        variants),
                record.carriedOver(),
                record.body(),
                record.mouth(),
                record.bodyProfile());
    }

    /** The effect text of the Velociraptor's social gene at a percent. */
    private static String groupSize(Map<EntityType<?>, SpeciesData> records, double percent) {
        SpeciesData velociraptor = records.get(EntityInit.VELOCIRAPTOR.get());
        return NamedVariantLog.effectOf(velociraptor, GeneInit.SOCIAL.get().name(), percent)
                .orElseThrow();
    }

    /** Runs {@code action} and returns the named-variant lines that it logs. */
    private static List<String> linesOf(Runnable action) {
        List<String> lines = new ArrayList<>();
        NamedVariantLog.runWithOutput(lines::add, action);
        return lines;
    }

    /**
     * Keeps the translation key of each message of a command, with its text arguments: {@code key
     * [blue, 30]}. An argument that is a component, such as a name, is left out.
     */
    private static final class Output implements CommandSource {
        private final List<String> messages = new ArrayList<>();

        /** Returns the messages since the last call. */
        List<String> take() {
            List<String> taken = List.copyOf(messages);
            messages.clear();
            return taken;
        }

        @Override
        public void sendSystemMessage(Component message) {
            keep(message);
        }

        /**
         * Keeps the key of a translated part and of each part behind it. A failure is an empty
         * component with the message behind it. {@code toFlatList} would turn each part into plain
         * text.
         */
        private void keep(Component message) {
            if (message.getContents() instanceof TranslatableContents contents) {
                List<Object> texts =
                        Arrays.stream(contents.getArgs()).filter(String.class::isInstance).toList();
                messages.add(contents.getKey() + " " + texts);
            }
            for (Component sibling : message.getSiblings()) {
                keep(sibling);
            }
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
