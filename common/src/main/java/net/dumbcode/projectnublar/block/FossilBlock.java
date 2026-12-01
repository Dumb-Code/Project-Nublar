package net.dumbcode.projectnublar.block;

import java.util.List;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.minecraft.resources.Identifier;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** A species' fossil ore in one host stone, with its piece, quality and biome saved in the state. */
public abstract class FossilBlock extends DropExperienceBlock {
    public static final EnumProperty<Quality> QUALITY = EnumProperty.create("quality", Quality.class);
    public static final EnumProperty<BiomeGroup> BIOME_GROUP =
            EnumProperty.create("biome_group", BiomeGroup.class);

    private final EnumProperty<FossilPiece> piece;
    private final Identifier species;
    private final FossilBase base;

    private FossilBlock(Properties properties, Identifier species, FossilBase base,
                        FossilPiece firstPiece) {
        super(ConstantInt.of(0), properties);
        this.piece = pieceProperty();
        this.species = species;
        this.base = base;
        registerDefaultState(stateDefinition.any().setValue(piece, firstPiece)
                .setValue(QUALITY, Quality.COMMON).setValue(BIOME_GROUP, BiomeGroup.DESERT));
    }

    /**
     * Creates an ore whose piece property contains exactly the supplied species' pieces.
     * The anonymous subclass captures the property before its super constructor runs, so
     * Block can call createBlockStateDefinition before FossilBlock's fields are initialized.
     */
    public static FossilBlock create(Properties properties, Identifier species, FossilBase base,
                                     List<FossilPiece> pieces) {
        var piece = EnumProperty.create("piece", FossilPiece.class, List.copyOf(pieces));
        return new FossilBlock(properties, species, base, pieces.getFirst()) {
            @Override
            protected EnumProperty<FossilPiece> pieceProperty() {
                return piece;
            }
        };
    }

    /** Supplies the species-specific property during superclass construction. */
    protected abstract EnumProperty<FossilPiece> pieceProperty();

    /** Returns the piece property registered for this ore's species. */
    public final EnumProperty<FossilPiece> piece() {
        return piece;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(pieceProperty(), QUALITY, BIOME_GROUP);
    }

    /** Returns the species saved on a mined fossil. */
    public Identifier species() {
        return species;
    }

    /** Returns the host stone used by this ore. */
    public FossilBase base() {
        return base;
    }
}
