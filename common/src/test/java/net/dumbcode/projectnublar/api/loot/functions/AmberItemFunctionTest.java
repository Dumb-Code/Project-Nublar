package net.dumbcode.projectnublar.api.loot.functions;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class AmberItemFunctionTest {
    @Test
    void warnsOnlyOncePerBlockMissingOriginProperties() {
        TestBootstrap.ensure();
        var stone = Constants.modLoc("test_stone");
        var dirt = Constants.modLoc("test_dirt");
        var warnings = new ArrayList<Identifier>();
        AmberItemFunction.warnMissingOrigin(stone, warnings::add);
        AmberItemFunction.warnMissingOrigin(dirt, warnings::add);
        AmberItemFunction.warnMissingOrigin(stone, warnings::add);
        assertEquals(List.of(stone, dirt), warnings);
    }
}
