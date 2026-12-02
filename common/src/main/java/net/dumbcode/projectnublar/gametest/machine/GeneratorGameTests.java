package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.FLOOR_Y;

import java.util.ArrayList;
import java.util.List;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * GameTests of the coal generator's hover box: it says "Burning" only while it burns, and it
 * shows the stored energy that the server synced. A test reads the lines of a second generator
 * that loads the first one's update tag, as a client does. The test uses the herd arena template
 * and {@code minecraft:default}; {@code GameTestInit} registers it, and
 * {@code ModGameTestProvider} writes its test instance.
 * <p>
 * <b>Time limit</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 80 for
 * {@code coalgeneratorburnsonlywithroom} (41 + 21 ticks).
 */
public final class GeneratorGameTests {
    /** Where the generator stands; nothing next to it takes energy. */
    private static final BlockPos GENERATOR = new BlockPos(3, FLOOR_Y, 3);
    /** The coal in the generator's slot. */
    private static final int COAL = 4;
    /** Ticks that hold two burn checks, one every 20 ticks. */
    private static final int TWO_BURN_CHECKS_TICKS = 41;
    /** Ticks that hold at least one burn check. */
    private static final int ONE_BURN_CHECK_TICKS = 21;
    /** The hover line with the state, "Burning" or "Idle". */
    private static final int STATE_LINE = 1;
    /** The hover line with the stored energy. */
    private static final int ENERGY_LINE = 2;

    private GeneratorGameTests() {
    }

    /**
     * A coal generator with coal and a full buffer burns nothing: after two burn checks it still
     * holds all its coal, and a client shows "Idle" and the full buffer's energy. Once its buffer
     * is empty, the next burn check burns coal, and a client shows "Burning" and the new energy.
     */
    public static void coalGeneratorBurnsOnlyWithRoom(GameTestHelper helper) {
        helper.setBlock(GENERATOR, BlockInit.COAL_GENERATOR.get().defaultBlockState());
        GeneratorBlockEntity generator =
                helper.getBlockEntity(GENERATOR, GeneratorBlockEntity.class);
        generator.setItem(0, new ItemStack(Items.COAL, COAL));
        EnergyStorage storage = generator.getEnergyStorage();
        storage.setEnergy(storage.getCapacity());

        helper.startSequence()
                .thenExecuteAfter(TWO_BURN_CHECKS_TICKS, () -> {
                    helper.assertValueEqual(generator.getItem(0).getCount(), COAL,
                            "coal left with a full buffer");
                    assertClientLines(helper, generator, MachineBlockEntity.IDLE_KEY,
                            storage.getCapacity());
                    storage.setEnergy(0);
                })
                .thenExecuteAfter(ONE_BURN_CHECK_TICKS, () -> {
                    helper.assertTrue(generator.getItem(0).getCount() < COAL,
                            "the generator burned no coal with an empty buffer");
                    assertClientLines(helper, generator, GeneratorBlockEntity.BURNING_KEY,
                            storage.getEnergy());
                })
                .thenSucceed();
    }

    /**
     * Loads the generator's update tag into a second generator, as a client loads a block entity
     * packet, and checks that its hover box says {@code stateKey} and shows {@code energyFe}.
     */
    private static void assertClientLines(GameTestHelper helper, GeneratorBlockEntity generator,
            String stateKey, int energyFe) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag tag = generator.getUpdateTag(registries);
        GeneratorBlockEntity client = new GeneratorBlockEntity(generator.getBlockPos(),
                generator.getBlockState());
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(client.problemPath(), Constants.LOG)) {
            client.loadWithComponents(TagValueInput.create(reporter, registries, tag));
        }
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, 0L);
        helper.assertTrue(lines.size() > ENERGY_LINE, "the hover box has the lines " + lines
                + ", with no energy line; tag " + tag);
        helper.assertTrue(isKey(lines.get(STATE_LINE), stateKey), "the state line is "
                + lines.get(STATE_LINE) + ", not " + stateKey + "; tag " + tag);
        Component energy = lines.get(ENERGY_LINE);
        helper.assertTrue(isKey(energy, GeneratorBlockEntity.ENERGY_KEY)
                && ((TranslatableContents) energy.getContents()).getArgs().length == 1
                && ((TranslatableContents) energy.getContents()).getArgs()[0]
                        .equals(energyFe),
                "the energy line is " + energy + ", not " + energyFe + " FE; tag " + tag);
    }

    private static boolean isKey(Component line, String key) {
        return line.getContents() instanceof TranslatableContents text
                && text.getKey().equals(key);
    }
}
