package net.dumbcode.projectnublar.item;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.Nullable;

/** An identified fossil carrying the mined bone, its quality and its biome group of origin. */
public final class FossilItem extends DNADataItem {
    /** Creates the registered fossil item. */
    public FossilItem(Properties properties) {
        super(properties);
    }

    /**
     * Creates one identified fossil that remembers no biome, optionally recording the mined ore's
     * biome group.
     *
     * @throws IllegalArgumentException if the species ID is unregistered
     * @throws NullPointerException if the piece or quality is null
     */
    public static ItemStack create(Identifier species, FossilPiece piece, Quality quality,
                                   @Nullable BiomeGroup group) {
        return create(species, piece, quality, group, null);
    }

    /**
     * Creates one identified fossil, optionally recording the mined ore's biome group and biome.
     *
     * @param biome the biome that the fossil remembers ({@code PigmentBiomes.stored}), or null
     * @throws IllegalArgumentException if the species ID is unregistered
     * @throws NullPointerException if the piece or quality is null
     */
    public static ItemStack create(Identifier species, FossilPiece piece, Quality quality,
                                   @Nullable BiomeGroup group, @Nullable Identifier biome) {
        var data = new DNAData();
        data.setEntityType(BuiltInRegistries.ENTITY_TYPE.getOptional(species).orElseThrow(
                () -> new IllegalArgumentException("Unknown fossil species: " + species)));
        data.setFossilPiece(Objects.requireNonNull(piece, "piece"));
        data.setQuality(Objects.requireNonNull(quality, "quality"));
        data.setBiomeGroup(group);
        data.setBiome(biome);
        data.setSource(DnaSource.FOSSIL);
        data.setState(DnaState.IDENTIFIED);
        var stack = new ItemStack(ItemInit.FOSSIL_ITEM.get());
        data.saveTo(stack);
        return stack;
    }

    /** Creates a pristine T. rex skull stack. */
    public static ItemStack pristineRexSkull() {
        return create(EntityInit.TYRANNOSAURUS_REX.getId(), FossilPiece.TYRANNOSAURUS_SKULL,
                Quality.PRISTINE, null);
    }

    private static @Nullable DNAData sample(ItemStack stack) {
        return stack.getItem() instanceof FossilItem ? stack.get(DataComponentInit.DNA_DATA.get())
                : null;
    }

    /** Returns the fossil's saved species, when present. */
    public static @Nullable EntityType<?> species(ItemStack stack) {
        DNAData data = sample(stack);
        return data == null ? null : data.getEntityType();
    }

    /** Returns the fossil's saved piece, when recognized. */
    public static @Nullable FossilPiece piece(ItemStack stack) {
        DNAData data = sample(stack);
        return data == null ? null : data.getFossilPiece();
    }

    /** Returns the fossil's saved quality, when recognized. */
    public static @Nullable Quality quality(ItemStack stack) {
        DNAData data = sample(stack);
        return data == null ? null : data.getQuality();
    }

    /** Returns the fossil's original biome group, when recorded. */
    public static @Nullable BiomeGroup biomeGroup(ItemStack stack) {
        DNAData data = sample(stack);
        return data == null ? null : data.getBiomeGroup();
    }

    @Override
    public Component getName(ItemStack stack) {
        DNAData data = sample(stack);
        if (data == null || data.getEntityType() == null || data.getQuality() == null
                || data.getFossilPiece() == null) {
            return Component.translatable("item.projectnublar.fossil_plain");
        }
        return Component.translatable("item.projectnublar.fossil", qualityName(data.getQuality()),
                data.getDonorLabel(), pieceName(data.getFossilPiece()))
                .withStyle(data.getQuality().getColor());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltips, TooltipFlag flag) {
        DNAData data = sample(stack);
        if (data == null) {
            super.appendHoverText(stack, context, display, tooltips, flag);
            return;
        }
        appendSampleTooltip(data, tooltips);
    }

    static void appendSampleTooltip(DNAData data, Consumer<Component> tooltips) {
        // Empty legacy DNA decodes as a pig with neither a fossil piece nor a quality.
        if (data.getEntityType() != null && (data.getEntityType() != EntityTypes.PIG
                || data.getFossilPiece() != null || data.getQuality() != null)) {
            tooltips.accept(data.getDonorLabel());
        }
        if (data.getFossilPiece() != null) {
            tooltips.accept(pieceName(data.getFossilPiece()));
        }
        if (data.getQuality() != null) {
            tooltips.accept(qualityName(data.getQuality()));
        }
        if (data.getBiomeGroup() != null) {
            tooltips.accept(PigmentBiomes.originLine(data.getBiomeGroup(), data.getBiome()));
        }
        if (data.getQuality() != null) {
            tooltips.accept(Component.translatable("tooltip.projectnublar.dna_yield",
                    DNAData.percentText(data.getDnaPercentage())));
        }
    }

    private static Component qualityName(Quality quality) {
        return Component.translatable("quality.projectnublar." + quality.getSerializedName());
    }

    private static Component pieceName(FossilPiece piece) {
        return Component.translatable("piece.projectnublar." + piece.getSerializedName());
    }
}
