package net.dumbcode.projectnublar.item;

import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A bone from a carcass. Its sample has a species, a piece and the source remains. */
public final class RemainsItem extends DNADataItem {
    /** Creates the registered remains item. */
    public RemainsItem(Properties properties) {
        super(properties);
    }

    /**
     * Creates one fresh bone. It has no quality, because only a fossil has one.
     *
     * @throws IllegalArgumentException if the species ID is unregistered
     * @throws NullPointerException if the piece is null
     */
    public static ItemStack freshBone(Identifier species, FossilPiece piece) {
        var data = new DNAData();
        data.setEntityType(
                BuiltInRegistries.ENTITY_TYPE
                        .getOptional(species)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Unknown fresh bone species: " + species)));
        data.setFossilPiece(Objects.requireNonNull(piece, "piece"));
        data.setSource(DnaSource.REMAINS);
        var stack = new ItemStack(ItemInit.FRESH_BONE.get());
        data.saveTo(stack);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        // read only: component values are shared between stack copies
        DNAData data = stack.get(DataComponentInit.DNA_DATA.get());
        if (data == null || data.getEntityType() == null || data.getFossilPiece() == null) {
            return Component.translatable("item.projectnublar.fresh_bone_plain");
        }
        return Component.translatable(
                "item.projectnublar.fresh_bone",
                data.getFormattedType(),
                Component.translatable(
                        "piece.projectnublar." + data.getFossilPiece().getSerializedName()));
    }
}
