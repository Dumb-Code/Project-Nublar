package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * F1.11b S4. Dyed Advanced Generators at half load with all lamps lit, and one with no power.
 *
 * <ul>
 *   <li>{@code f111b_s4_first_rear_right} and {@code f111b_s4_first_front_left}: undyed, red, lime
 *       and lime with no power. From the rear the undyed one is at the right of the picture, from
 *       the front it is at the left. The two views show every side, the roof and both ports. A
 *       cable with one arm to the generator and one into the floor is at each lit left port.
 *   <li>{@code f111b_s4_light_rear_right} and {@code f111b_s4_light_front_left}: white and yellow.
 *   <li>{@code f111b_s4_lime_overload}: the lime one on an overload, from the rear.
 *   <li>{@code f111b_s4_far}: the first four, level, from 66 blocks away.
 *   <li>{@code f111b_s4_before_dye} and {@code f111b_s4_washed}: the lime one before its dye and
 *       after a wet sponge. The code requires the same picture.
 * </ul>
 */
public final class AdvancedGeneratorDyeClientGameTest implements FabricClientGameTest {
    private static final BlockPos UNDYED = new BlockPos(0, -60, 0);
    private static final BlockPos RED = new BlockPos(5, -60, 0);
    private static final BlockPos LIME = new BlockPos(10, -60, 0);
    private static final BlockPos LIME_DARK = new BlockPos(15, -60, 0);
    private static final BlockPos WHITE = new BlockPos(25, -60, 0);
    private static final BlockPos YELLOW = new BlockPos(30, -60, 0);
    private static final Vec3 REAR_RIGHT = new Vec3(-0.6, 0.6, -1);
    private static final Vec3 FRONT_LEFT = new Vec3(0.6, 0.6, 1);
    private static final int LOAD_FE = 400;
    private static final int OVERLOAD_FE = 1000;
    private static final double FAR_BLOCKS = 64;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = site.scene.processor.window(Site.WINDOW);
                    Restore _ = site.scene.narrowView()) {
                site.scene.input.gameMode(GameType.SPECTATOR);
                colours(site);
            }
        }
    }

    private static void colours(Site site) {
        AdvancedGeneratorFixtures undyed = site.place(UNDYED, Direction.SOUTH);
        AdvancedGeneratorFixtures red = site.place(RED, Direction.SOUTH);
        AdvancedGeneratorFixtures lime = site.place(LIME, Direction.SOUTH);
        AdvancedGeneratorFixtures limeDark = site.place(LIME_DARK, Direction.SOUTH);
        AdvancedGeneratorFixtures white = site.place(WHITE, Direction.SOUTH);
        AdvancedGeneratorFixtures yellow = site.place(YELLOW, Direction.SOUTH);
        TestConsumerBlockEntity limeLoad = site.loadByCable(lime, LOAD_FE);
        for (AdvancedGeneratorFixtures other : List.of(undyed, red, white, yellow)) {
            site.loadByCable(other, LOAD_FE);
        }
        AdvancedGeneratorFixtures[] running = {undyed, red, lime, white, yellow};
        site.server(level -> {
            for (AdvancedGeneratorFixtures generator : running) {
                generator.fuel(1);
                generator.fill();
            }
        });
        site.start(running);
        site.waitAge(LIME, Site.RUNNING_AGE);
        site.freezeAtBlink(LIME);
        requirePortLamps(site, UNDYED, RED, LIME, WHITE, YELLOW);

        wash(site, lime);
        Map.of(
                        red, DyeColor.RED,
                        lime, DyeColor.LIME,
                        limeDark, DyeColor.LIME,
                        white, DyeColor.WHITE,
                        yellow, DyeColor.YELLOW)
                .forEach((generator, colour) -> dye(site, generator, colour));
        views(site);
        site.thaw();

        site.server(level -> limeLoad.setRatedDrawFePerTick(OVERLOAD_FE));
        site.context.waitFor(
                client -> AdvancedGeneratorDisplay.overloadMeterShown(Site.reading(client, LIME)));
        site.freezeAtBlink(LIME);
        site.expectOverload(LIME);
        site.look(Site.footprints(Direction.SOUTH, LIME), REAR_RIGHT);
        site.still("f111b_s4_lime_overload");
        site.thaw();
    }

    private static void requirePortLamps(Site site, BlockPos... cores) {
        site.context.runOnClient(client -> {
            for (BlockPos core : cores) {
                require(
                        AdvancedGeneratorDisplay.portLampsShown(Site.reading(client, core)),
                        "The port lamps are dark at " + core);
            }
        });
    }

    private static void dye(Site site, AdvancedGeneratorFixtures generator, DyeColor colour) {
        site.use(generator, Items.DYE.pick(colour));
        waitColour(site, generator, colour);
    }

    private static void waitColour(
            Site site, AdvancedGeneratorFixtures generator, @Nullable DyeColor colour) {
        BlockPos core = generator.core().getBlockPos();
        site.context.waitFor(client -> Site.core(client.level, core).dye().body() == colour);
    }

    private static void wash(Site site, AdvancedGeneratorFixtures lime) {
        site.look(Site.footprints(Direction.SOUTH, LIME), REAR_RIGHT);
        Path before = site.still("f111b_s4_before_dye");
        dye(site, lime, DyeColor.LIME);
        site.use(lime, Items.WET_SPONGE);
        waitColour(site, lime, null);
        site.requireSame(before, site.still("f111b_s4_washed"));
    }

    private static void views(Site site) {
        AABB first = Site.footprints(Direction.SOUTH, UNDYED, RED, LIME, LIME_DARK);
        site.look(first, REAR_RIGHT);
        site.still("f111b_s4_first_rear_right");
        site.look(first, FRONT_LEFT);
        site.still("f111b_s4_first_front_left");
        AABB light = Site.footprints(Direction.SOUTH, WHITE, YELLOW);
        site.look(light, REAR_RIGHT);
        site.still("f111b_s4_light_rear_right");
        site.look(light, FRONT_LEFT);
        site.still("f111b_s4_light_front_left");

        Vec3 target = AdvancedGeneratorCells.footprint(LIME, Direction.SOUTH).getCenter();
        site.scene.input.stand(new Vec3(target.x, -60, -FAR_BLOCKS), target);
        site.world.getConnection().waitForChunksRender();
        site.still("f111b_s4_far");
    }
}
