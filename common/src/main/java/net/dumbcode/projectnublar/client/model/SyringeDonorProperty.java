package net.dumbcode.projectnublar.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The donor's entity type id, used by {@code items/syringe.json} to select the fill colour. */
public record SyringeDonorProperty() implements SelectItemModelProperty<Identifier> {
    /** The select property id shared by both loaders. */
    public static final Identifier ID = Constants.modLoc("syringe_donor");

    /** A property with no extra fields and entity type ids as case values. */
    public static final SelectItemModelProperty.Type<SyringeDonorProperty, Identifier> TYPE =
            SelectItemModelProperty.Type.create(
                    MapCodec.unit(new SyringeDonorProperty()), Identifier.CODEC);

    @Override
    public @Nullable Identifier get(
            ItemStack stack,
            @Nullable ClientLevel level,
            @Nullable LivingEntity owner,
            int seed,
            ItemDisplayContext displayContext) {
        return donorId(stack.get(DataComponentInit.DNA_DATA.get()));
    }

    static @Nullable Identifier donorId(@Nullable DNAData sample) {
        return sample == null ? null : EntityType.getKey(sample.getEntityType());
    }

    @Override
    public Codec<Identifier> valueCodec() {
        return Identifier.CODEC;
    }

    @Override
    public SelectItemModelProperty.Type<SyringeDonorProperty, Identifier> type() {
        return TYPE;
    }
}
