package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Predicate;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/** The thin things that lie on water, such as a lily pad: a dinosaur in water breaks them. */
public final class ThinCover {
    private static final Predicate<BlockState> COVERS = state -> state.is(TagInit.THIN_WATER_COVER);
    private static final Predicate<BlockState> NEVER = state -> false;

    private ThinCover() {
        throw new AssertionError("No ThinCover instances");
    }

    /**
     * Returns which blocks on the water count as air for an animal: the blocks of the tag {@code
     * projectnublar:thin_water_cover} while mobs may break blocks, else none. A client does not
     * know the game rule and gets none. Makes no object.
     */
    public static Predicate<BlockState> readAsAir(Dinosaur animal) {
        return mayBreakBlocks(animal) ? COVERS : NEVER;
    }

    /**
     * Returns whether the game rule {@code mob_griefing} lets an animal break blocks. False on a
     * client, which does not know the rule.
     */
    static boolean mayBreakBlocks(Dinosaur animal) {
        return animal.level() instanceof ServerLevel level
                && level.getGameRules().get(GameRules.MOB_GRIEFING);
    }
}
