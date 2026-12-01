package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredSupplier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.item.FossilOreBlockItem;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Shared ore registrations, ordered by host stone. */
public final class FossilBlocks {
    private static final Map<FossilBase, DeferredSupplier<Block>> AMBER = registerAmber();
    private static volatile Map<Identifier, Map<FossilBase, DeferredSupplier<FossilBlock>>>
            fossils = Map.of();

    private FossilBlocks() {
        throw new AssertionError("No instances");
    }

    /** Loads the ore registrations while BlockInit is registering blocks and items. */
    static void init() {
        Map<Identifier, Map<FossilBase, DeferredSupplier<FossilBlock>>> bySpecies = new HashMap<>();
        for (Identifier species : SpeciesPieces.species()) {
            var byBase = new EnumMap<FossilBase, DeferredSupplier<FossilBlock>>(FossilBase.class);
            for (FossilBase base : FossilBase.values()) {
                String id = base.getName() + "_" + species.getPath() + "_fossil";
                DeferredSupplier<FossilBlock> block = BlockInit.BLOCKS.register(id,
                        () -> FossilBlock.create(BlockBehaviour.Properties
                                .ofLegacyCopy(base.getBlock()).noOcclusion()
                                .setId(BlockInit.blockKey(id)), species, base,
                                SpeciesPieces.of(species)));
                ItemInit.ITEMS.register(id, () -> new FossilOreBlockItem(block.get(),
                        ItemInit.getItemProperties(id).useBlockDescriptionPrefix()));
                byBase.put(base, block);
            }
            bySpecies.put(species, Map.copyOf(byBase));
        }
        fossils = Map.copyOf(bySpecies);
    }

    /** Returns the registered ore for this species and host, or null for an unknown species. */
    public static @Nullable FossilBlock fossil(Identifier species, FossilBase base) {
        var byBase = fossils.get(species);
        return byBase == null ? null : byBase.get(base).get();
    }

    /** Returns the ores in species table order, then host stone order. */
    public static List<FossilBlock> fossilOres() {
        var ores = new ArrayList<FossilBlock>();
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilBase base : FossilBase.values()) {
                ores.add(fossil(species, base));
            }
        }
        return List.copyOf(ores);
    }

    /** Returns the requested ore state, or null for a piece absent from the species' block. */
    public static @Nullable BlockState state(Identifier species, FossilBase base, String pieceName,
                                             Quality quality, BiomeGroup group) {
        FossilPiece piece = SpeciesPieces.blockPiece(species, pieceName);
        if (piece == null) {
            return null;
        }
        FossilBlock block = fossil(species, base);
        return block.defaultBlockState().setValue(block.piece(), piece)
                .setValue(FossilBlock.QUALITY, quality).setValue(FossilBlock.BIOME_GROUP, group);
    }

    private static Map<FossilBase, DeferredSupplier<Block>> registerAmber() {
        var ores = new EnumMap<FossilBase, DeferredSupplier<Block>>(FossilBase.class);
        for (FossilBase base : FossilBase.values()) {
            String id = base.getName() + "_amber_ore";
            ores.put(base, BlockInit.registerBlock(id, ignored -> new AmberOreBlock(
                    BlockBehaviour.Properties.ofLegacyCopy(base.getBlock()).noOcclusion()
                            .setId(BlockInit.blockKey(id)))));
        }
        return Collections.unmodifiableMap(ores);
    }

    /** Returns the registered amber ore for this host stone. */
    public static Block amber(FossilBase base) {
        return AMBER.get(base).get();
    }

    /** Returns all registered amber ores in host stone order. */
    public static List<Block> amberOres() {
        return AMBER.values().stream().map(DeferredSupplier::get).toList();
    }
}
