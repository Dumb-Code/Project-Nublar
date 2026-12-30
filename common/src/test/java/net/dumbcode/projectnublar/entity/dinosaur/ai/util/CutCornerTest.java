package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.junit.jupiter.api.Test;

class CutCornerTest {
    /** A detour round a corner 3 blocks beside the straight way from block 0 to block 6. */
    private static final BlockPos CORNER = new BlockPos(3, 64, -3);

    private final CutCorner cut = new CutCorner();

    @Test
    void aBendThatTheBodyGoesPastIsShownFor200Ticks() {
        assertNull(this.cut.place(100));
        this.goOn(detour(), 1, false, 120);

        assertEquals(CORNER, this.cut.place(120));
        assertEquals(0, this.cut.age(120));
        assertEquals(200, this.cut.age(320));
        assertEquals(CORNER, this.cut.place(320));
        assertEquals(-1, this.cut.age(321));
        assertNull(this.cut.place(321));
    }

    @Test
    void aBendToWhichTheBodyCameIsNotCutAndTheLandingOfAJumpNever() {
        this.goOn(detour(), 1, true, 100);
        assertNull(this.cut.place(100));

        Path jump = detour();
        jump.replaceNode(1, new JumpEdge.Landing(jump.getNode(1)));
        this.goOn(jump, 1, false, 101);
        assertNull(this.cut.place(101));
    }

    /** The first place and the goal are no corners either. */
    @Test
    void aPlaceOfAStraightLineIsNoCorner() {
        Path straight = path(at(0, 0), at(1, 0), at(2, 0), at(3, 0));
        for (int index = 0; index < straight.getNodeCount(); index++) {
            this.goOn(straight, index, false, 100);
            assertNull(this.cut.place(100), "place " + index);
        }
    }

    @Test
    void ofTwoCornersTheOneThatTheBodyPassedLastIsShown() {
        BlockPos second = at(8, 3);
        Path path = path(at(0, 0), CORNER, second, at(12, 0));
        this.goOn(path, 1, false, 100);
        assertEquals(CORNER, this.cut.place(100));
        this.goOn(path, 2, false, 130);
        assertEquals(second, this.cut.place(130));
    }

    private void goOn(Path path, int index, boolean isThere, long now) {
        path.setNextNodeIndex(index);
        this.cut.goOn(path, isThere, now);
    }

    private static Path detour() {
        return path(at(0, 0), CORNER, at(6, 0));
    }

    private static Path path(BlockPos... places) {
        List<Node> nodes = new ArrayList<>();
        for (BlockPos place : places) {
            nodes.add(new Node(place.getX(), place.getY(), place.getZ()));
        }
        return new Path(nodes, places[places.length - 1], true);
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 64, z);
    }
}
