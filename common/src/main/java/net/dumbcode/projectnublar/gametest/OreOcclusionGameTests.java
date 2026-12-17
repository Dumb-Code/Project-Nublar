package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;

/** The ores hide the faces beside them, as their host stones do. */
public final class OreOcclusionGameTests {
    private OreOcclusionGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks every ore: water draws its flowing side against a block that does not occlude. */
    public static void everyFossilOreAndAmberOreOccludes(GameTestHelper helper) {
        var ores = new ArrayList<Block>(FossilBlocks.fossilOres());
        helper.assertTrue(!ores.isEmpty(), "No fossil ore is registered");
        ores.addAll(FossilBlocks.amberOres());

        var open = new ArrayList<Block>();
        for (Block ore : ores) {
            if (!ore.defaultBlockState().canOcclude()) {
                open.add(ore);
            }
        }
        helper.assertTrue(open.isEmpty(), "Ores that do not occlude: " + open);
        helper.succeed();
    }
}
