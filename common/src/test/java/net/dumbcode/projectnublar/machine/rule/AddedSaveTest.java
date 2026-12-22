package net.dumbcode.projectnublar.machine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.Test;

/** A machine owns a copy of the whole projectnublar compound, including unknown keys. */
class AddedSaveTest {
    @Test
    void aSaveWithNoCompoundLoadsEmpty() {
        CompoundTag root = new CompoundTag();
        root.putInt("energy", 100);
        assertTrue(load(root).isEmpty());
    }

    @Test
    void anEmptyCompoundWritesNothing() {
        assertTrue(save(new CompoundTag()).isEmpty());
    }

    @Test
    void aKeyThatThisBuildDoesNotKnowComesBackUnchanged() {
        CompoundTag root = new CompoundTag();
        CompoundTag added = new CompoundTag();
        CompoundTag unknown = new CompoundTag();
        unknown.putInt("count", 7);
        added.put("future", unknown);
        root.put("projectnublar", added);

        CompoundTag loaded = load(root);
        loaded.putString("dye_color", "red");
        CompoundTag saved = save(loaded);
        loaded.getCompoundOrEmpty("future").putInt("count", 8);
        CompoundTag result = saved.getCompoundOrEmpty("projectnublar");
        assertEquals(7, result.getCompoundOrEmpty("future").getIntOr("count", 0));
        assertEquals("red", result.getStringOr("dye_color", ""));
    }

    @Test
    void twoLoadsNeverShareOneTag() {
        CompoundTag root = new CompoundTag();
        assertNotSame(load(root), load(root));
        CompoundTag added = new CompoundTag();
        added.putString("dye_color", "red");
        root.put("projectnublar", added);

        CompoundTag first = load(root);
        CompoundTag second = load(root);
        first.putString("dye_color", "green");
        assertEquals("red", second.getStringOr("dye_color", ""));
        assertEquals("red", added.getStringOr("dye_color", ""));
    }

    private static CompoundTag load(CompoundTag root) {
        return AddedSave.load(
                TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, root));
    }

    private static CompoundTag save(CompoundTag added) {
        TagValueOutput output = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
        AddedSave.save(output, added);
        return output.buildResult();
    }
}
