package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorPlay.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** The place of the parts that share one world. */
final class IncubatorYard {
    private static final int FIRST_EGG_SLOT = 9;
    private static final int LARGE_CAPACITY = 200;
    private static final int SPARE_LEAVES = 20;
    private static final double FIRST_SHARE = 0.03;
    private static final double SHARE_STEP = 0.1;

    final IncubatorPlay play;

    IncubatorYard(IncubatorPlay play) {
        this.play = play;
    }

    /** Repairs the floor, places a new powered machine and empties the inventory. */
    void reset() {
        play.context.getInput().releaseMouse(GLFW_MOUSE_BUTTON_LEFT);
        play.closeAnyScreen();
        play.input.gameMode(GameType.SURVIVAL);
        play.input.command("effect clear @p");
        play.input.command("fill -8 -60 -2 14 -50 8 minecraft:air");
        play.input.command("fill -8 -63 -8 14 -61 8 minecraft:light_blue_concrete");
        play.input.give(Map.of());
        play.renewMachine();
        play.scene.scene.place(MASTER.below(), BlockInit.CREATIVE_GENERATOR.get());
        play.context.waitFor(client -> IncubatorPlay.machine(client.level).isPowered());
    }

    void onMachine(Consumer<IncubatorBlockEntity> change) {
        play.world.getServer().runOnServer(server -> change.accept(IncubatorPlay.machine(server)));
    }

    /** Sets the gauge. The eggs and the slots stay as they are. */
    void plantMatter(int units) {
        onMachine(machine ->
                IncubatorScreenClientGameTest.load(
                        machine, units, EggPrinterScene.FULL_ENERGY_FE, 0, 0));
    }

    /**
     * Resets and fills the machine: a full gauge with leaves that wait in the slot, a hot bulb, a
     * large container, and nine eggs that the player puts on the bed with the mouse, each with its
     * own percent. The screen is open at the end.
     */
    void fill() {
        reset();
        onMachine(machine -> {
            machine.setItem(SLOT_BULB, new ItemStack(ItemInit.HOT_BULB.get()));
            machine.setItem(SLOT_CONTAINER, new ItemStack(ItemInit.LARGE_CONTAINER_UPGRADE.get()));
        });
        plantMatter(LARGE_CAPACITY);
        onMachine(machine ->
                machine.setItem(SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, SPARE_LEAVES)));
        Map<Integer, ItemStack> eggs = new HashMap<>();
        for (int egg = 0; egg < EGG_PLACES; egg++) {
            eggs.put(FIRST_EGG_SLOT + egg, egg(egg, FIRST_SHARE + SHARE_STEP * egg));
        }
        play.openByHand();
        play.input.put(eggs);
        for (int egg = 0; egg < EGG_PLACES; egg++) {
            GuiPoint wish = IncubatorPlay.NINE.get(egg);
            play.placeEgg(FIRST_EGG_SLOT + egg, wish.x(), wish.y());
        }
        play.input.parkMouse();
        onMachine(machine ->
                require(
                        machine.plantMatter() == LARGE_CAPACITY
                                && machine.getItem(SLOT_PLANT_MATTER).getCount() == SPARE_LEAVES,
                        "The gauge did not stay full: " + machine.plantMatter()));
    }

    static ItemStack egg(int index, double share) {
        ItemStack egg =
                IncubatorMachine.unincubatedEgg(IncubatorPlay.NINE_SPECIES.get(index).type());
        DinoData genome = DinoData.fromStack(egg);
        genome.setIncubationProgress(share);
        genome.saveTo(egg);
        return egg;
    }
}
