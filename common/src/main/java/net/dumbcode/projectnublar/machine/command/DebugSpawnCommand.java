package net.dumbcode.projectnublar.machine.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.serialization.DataResult;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.IdRedirects;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentRoll;
import net.dumbcode.projectnublar.api.gene.DonorEffects;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.BodyRoom;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /projectnublar debug spawn <species> [male|female] [genome <tag>]} (design D34): one adult
 * with known genes at the command's place. The animal has no rolled variation, a size roll of 1 and
 * no risk behaviour, so two animals of one command are equal but for a rolled gender. The pigment
 * conditions that its genes show have one fixed look ({@link PigmentRoll#fixedLook}). A place with
 * no room for the body gives an error and no animal.
 *
 * <p>The tag is the saved form of a genome ({@link DinoData#CODEC}). That codec drops a gene name
 * that it does not know and a pigment condition under the wrong gene, and holds no limits, so the
 * raw tag is checked too. A fault gives an error that names the field or the condition, and no
 * animal.
 */
public final class DebugSpawnCommand {
    /** The answer; its argument is the animal's name. */
    public static final String SUCCESS_KEY = "commands.projectnublar.debug.spawn.success";

    /** The failure with no room; its arguments are the height and the width of the body. */
    public static final String NO_ROOM_KEY = "commands.projectnublar.debug.spawn.no_room";

    /** The fault of a field that does not decode; its arguments are the field and the reason. */
    public static final String UNREADABLE_KEY = "commands.projectnublar.debug.spawn.unreadable";

    /**
     * The fault of a list with too many entries; its arguments are the field, its number of entries
     * and the most entries.
     */
    public static final String TOO_MANY_KEY = "commands.projectnublar.debug.spawn.too_many";

    /** The fault of a gene name that no gene has; its argument is the field. */
    public static final String UNKNOWN_GENE_KEY = "commands.projectnublar.debug.spawn.unknown_gene";

    /**
     * The fault of a gene value outside its edit limits; its arguments are the field, the value and
     * the two limits.
     */
    public static final String OUT_OF_RANGE_KEY = "commands.projectnublar.debug.spawn.out_of_range";

    /**
     * The fault of a pigment condition under a gene that is not its own; its arguments are the
     * condition and the gene that it belongs to.
     */
    public static final String WRONG_PIGMENT_GENE_KEY =
            "commands.projectnublar.debug.spawn.wrong_pigment_gene";

    /**
     * The fault of a genome of another species; its arguments are the field and the species that
     * the command names.
     */
    public static final String OTHER_SPECIES_KEY =
            "commands.projectnublar.debug.spawn.other_species";

    /** The fault of a genome that is still in the egg; its argument is the field. */
    public static final String INCUBATING_KEY = "commands.projectnublar.debug.spawn.incubating";

    // The keys of DinoData.CODEC, a frozen save contract.
    private static final String GENES_FIELD = "genes";
    private static final String PIGMENT_FIELD = "pigment";
    private static final String DONORS_FIELD = "entityPercentages";
    private static final String BASE_FIELD = "baseDino";
    private static final String PROGRESS_FIELD = "incubationProgress";
    private static final String TIME_LEFT_FIELD = "incubationTimeLeft";

    private static final String SPECIES_ARGUMENT = "species";
    private static final String GENOME_ARGUMENT = "genome";

    private static final double FEMALE_GENE_VALUE = 1;
    private static final double MALE_GENE_VALUE = 2;
    private static final double FULL_DNA_PERCENT = 100;
    private static final double ADULT = 1;

    private static final SimpleCommandExceptionType FAILED =
            new SimpleCommandExceptionType(Component.translatable("commands.summon.failed"));
    private static final SimpleCommandExceptionType INVALID_POSITION =
            new SimpleCommandExceptionType(
                    Component.translatable("commands.summon.invalidPosition"));

    private DebugSpawnCommand() {
        throw new AssertionError("No DebugSpawnCommand instances");
    }

    /** Returns the {@code spawn} node, a child of {@link PresetCommand#node}. */
    static LiteralArgumentBuilder<CommandSourceStack> node() {
        var species = MachineCommand.dinosaurArgument(SPECIES_ARGUMENT);
        addGenome(species, null);
        for (Gender gender : Gender.values()) {
            species.then(addGenome(Commands.literal(gender.getSerializedName()), gender));
        }
        return Commands.literal("spawn").then(species);
    }

    /** Makes a node run the command, with and without a genome behind it. */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T addGenome(
            T node, @Nullable Gender gender) {
        Command<CommandSourceStack> plain = context -> spawn(context, gender, null);
        Command<CommandSourceStack> edited =
                context ->
                        spawn(
                                context,
                                gender,
                                CompoundTagArgument.getCompoundTag(context, GENOME_ARGUMENT));
        return node.executes(plain)
                .then(
                        Commands.literal("genome")
                                .then(
                                        Commands.argument(
                                                        GENOME_ARGUMENT,
                                                        CompoundTagArgument.compoundTag())
                                                .executes(edited)));
    }

    private static int spawn(
            CommandContext<CommandSourceStack> context,
            @Nullable Gender gender,
            @Nullable CompoundTag tag)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        EntityType<?> type = MachineCommand.dinosaur(context, SPECIES_ARGUMENT);
        DinoData genome = tag == null ? DefaultBase.cleanGenome(type) : genomeOf(tag, type);
        Vec3 place = source.getPosition();
        if (!Level.isInSpawnableBounds(BlockPos.containing(place))) {
            throw INVALID_POSITION.create();
        }

        ServerLevel level = source.getLevel();
        if (!(type.create(level, EntitySpawnReason.COMMAND) instanceof Dinosaur animal)) {
            throw FAILED.create();
        }
        animal.snapTo(place.x, place.y, place.z, 0, 0);
        animal.prepareSpawn(withKnownRolls(genome, gender, level.getRandom()), ADULT);
        double sizeRatio = BodyMass.sizeRatio(animal);
        if (!BodyRoom.hasRoom(animal, sizeRatio, place)) {
            EntityDimensions body = BodyRoom.standingBox(animal, sizeRatio);
            throw fault(NO_ROOM_KEY, blocks(body.height()), blocks(body.width()));
        }
        if (!level.tryAddFreshEntityWithPassengers(animal)) {
            throw FAILED.create();
        }
        source.sendSuccess(
                () -> Component.translatable(SUCCESS_KEY, animal.getDisplayName()), true);
        return 1;
    }

    /**
     * Returns the genome with no rolled variation, with the fixed look of its pigment conditions
     * and with a gender: the given one, else the one that the genome holds or picks, else a coin.
     */
    private static DinoData withKnownRolls(
            DinoData genome, @Nullable Gender given, RandomSource random) {
        DinoData known = genome.withVariation(knownVariation(genome.pigment()));
        Genes.Gene gene = GeneInit.GENDER.get();
        Gender gender = given;
        if (gender == null && known.getAdvancedGenes().containsKey(gene)) {
            gender = known.gender();
        }
        if (gender == null) {
            gender = pickedOrRolled(known.genderChoice(), random);
        }
        known.setGeneValue(gene, gender == Gender.MALE ? MALE_GENE_VALUE : FEMALE_GENE_VALUE);
        return known;
    }

    /** Nothing rolled; for genes that show a condition, with the look that makes it visible. */
    private static CloneVariation knownVariation(PigmentGenes genes) {
        CloneVariation none = CloneVariation.EMPTY;
        if (genes.shown().isEmpty()) {
            return none;
        }
        return new CloneVariation(
                none.statFactors(),
                none.sizeFactor(),
                none.gender(),
                none.riskBehaviour(),
                none.randomGenePercents(),
                none.layerColours(),
                none.horns(),
                none.yellowTips(),
                none.coloursEdited(),
                new PigmentLook(PigmentRoll.fixedLook(genes), Optional.empty(), Optional.empty()));
    }

    private static Gender pickedOrRolled(GenderChoice choice, RandomSource random) {
        return switch (choice) {
            case MALE -> Gender.MALE;
            case FEMALE -> Gender.FEMALE;
            case RANDOM -> random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
        };
    }

    // The check of the tag.

    /** Decodes a genome tag for a species and refuses each fault of the tag. */
    private static DinoData genomeOf(CompoundTag tag, EntityType<?> type)
            throws CommandSyntaxException {
        requireAtMost(tag, GENES_FIELD, DinoData.MAX_WISH_GENES);
        requireAtMost(tag, DONORS_FIELD, DinoData.MAX_WISH_DONORS);
        DataResult<DinoData> decoded = DinoData.CODEC.parse(NbtOps.INSTANCE, tag);
        DataResult.Error<DinoData> error = decoded.error().orElse(null);
        if (error != null) {
            throw fault(UNREADABLE_KEY, unreadableField(tag), error.message());
        }

        for (String field : new String[] {PROGRESS_FIELD, TIME_LEFT_FIELD}) {
            if (tag.contains(field)) {
                throw fault(INCUBATING_KEY, field);
            }
        }
        DinoData genome = decoded.getOrThrow();
        if (genome.getBaseDino() != null && genome.getBaseDino() != type) {
            throw fault(OTHER_SPECIES_KEY, BASE_FIELD, type.getDescription());
        }
        requireGenes(tag.getCompoundOrEmpty(GENES_FIELD), type);
        requireOwnPigmentGenes(tag.getCompoundOrEmpty(PIGMENT_FIELD));
        genome.setBaseDino(type);
        return genome;
    }

    private static void requireAtMost(CompoundTag tag, String field, int most)
            throws CommandSyntaxException {
        int entries = tag.getCompoundOrEmpty(field).size();
        if (entries > most) {
            throw fault(TOO_MANY_KEY, field, entries, most);
        }
    }

    /**
     * Finds the first field that does not decode by itself. Every field of the genome is optional,
     * so a tag with one field is a whole genome.
     */
    private static String unreadableField(CompoundTag tag) {
        for (Map.Entry<String, Tag> field : tag.entrySet()) {
            CompoundTag alone = new CompoundTag();
            alone.put(field.getKey(), field.getValue());
            if (DinoData.CODEC.parse(NbtOps.INSTANCE, alone).isError()) {
                return field.getKey();
            }
        }
        return GENOME_ARGUMENT;
    }

    /** Checks the raw genes of a tag that decodes, so each value is a number. */
    private static void requireGenes(CompoundTag genes, EntityType<?> type)
            throws CommandSyntaxException {
        for (Map.Entry<String, Tag> entry : genes.entrySet()) {
            String field = GENES_FIELD + "." + entry.getKey();
            Genes.Gene gene = Genes.byName(IdRedirects.gene(entry.getKey()));
            if (gene == null) {
                throw fault(UNKNOWN_GENE_KEY, field);
            }
            Limits limits = Limits.of(gene, type);
            if (!(entry.getValue() instanceof NumericTag number)
                    || !limits.contains(number.doubleValue())) {
                throw fault(
                        OUT_OF_RANGE_KEY,
                        field,
                        entry.getValue().toString(),
                        limits.least(),
                        limits.most());
            }
        }
    }

    /**
     * Checks that each pigment condition stands under its own gene: the codec reads a copy of
     * another gene as normal, and skips one with no gene round it, so the animal would lose the
     * condition without a word.
     */
    private static void requireOwnPigmentGenes(CompoundTag pigment) throws CommandSyntaxException {
        for (Map.Entry<String, Tag> entry : pigment.entrySet()) {
            requireOwnPigmentGene(entry.getKey(), entry.getValue());
            for (Tag copy : pigment.getCompoundOrEmpty(entry.getKey()).values()) {
                requireOwnPigmentGene(entry.getKey(), copy);
            }
        }
    }

    /** Refuses the name of a condition under a key that is not its gene; passes any other tag. */
    private static void requireOwnPigmentGene(String key, Tag copy) throws CommandSyntaxException {
        PigmentCondition condition = PigmentCondition.CODEC.byName(copy.asString().orElse(""));
        if (condition == null || condition.gene() == null) {
            return;
        }
        String ownGene = condition.gene().getSerializedName();
        if (!ownGene.equals(key)) {
            throw fault(WRONG_PIGMENT_GENE_KEY, condition.getSerializedName(), ownGene);
        }
    }

    private static CommandSyntaxException fault(String key, Object... arguments) {
        return new SimpleCommandExceptionType(Component.translatable(key, arguments)).create();
    }

    private static String blocks(float size) {
        return String.format(Locale.ROOT, "%.2f", size);
    }

    /**
     * The values that a gene can have in a genome tag, both ends included.
     *
     * @param least the least value
     * @param most the most value
     */
    private record Limits(double least, double most) {
        /**
         * The limits of the Edit tab with all the DNA on the drive ({@link
         * EditRules#sliderRangePercent}). The jump of a species that takes no jump, and the colour
         * gene, take no value but 0. The gender gene has its two values.
         */
        static Limits of(Genes.Gene gene, EntityType<?> type) {
            if (gene.kind() == GeneKind.GENDER) {
                return new Limits(FEMALE_GENE_VALUE, MALE_GENE_VALUE);
            }
            boolean isFixed =
                    gene.kind() != GeneKind.NUMBER
                            || gene.equals(GeneInit.JUMP.get()) && DonorEffects.noDonorJump(type);
            int range =
                    isFixed
                            ? 0
                            : EditRules.sliderRangePercent(
                                    FULL_DNA_PERCENT, NublarConfig.editing().gates());
            return new Limits(-range, range);
        }

        /** False for a value that is not a number. */
        boolean contains(double value) {
            return value >= least && value <= most;
        }
    }
}
