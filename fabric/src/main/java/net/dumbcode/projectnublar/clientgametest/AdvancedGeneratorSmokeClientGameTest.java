package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.client.particle.DustPuffParticle;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Vent;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * F1.11b S5. The smoke of four Advanced Generators over 100 ticks: off with energy, working and
 * overloaded, all to the south, and one that works to the east.
 *
 * <p>The code counts each new puff at the vent where it starts, and checks its shade, its sprite
 * and that it leaves outward.
 *
 * <p>{@code f111b_s5_smoke}: the first three from the plain front, left to right off, working and
 * overloaded, the last two with their load at the left socket. No smoke at the first; grey puffs
 * from the roof and the sides of the second; more and darker ones at the third.
 */
public final class AdvancedGeneratorSmokeClientGameTest implements FabricClientGameTest {
    private static final BlockPos OFF = new BlockPos(0, -60, 0);
    private static final BlockPos WORKING = new BlockPos(6, -60, 0);
    private static final BlockPos RIDING = new BlockPos(12, -60, 0);
    private static final BlockPos WORKING_EAST = new BlockPos(19, -60, 1);
    private static final int LOAD_FE = 400;
    private static final int OVERLOAD_FE = 1000;
    private static final int WATCH_TICKS = 100;

    /** The vents keep fractions of a puff, so a count can be off by one at each end. */
    private static final int COUNT_SLACK = 2;

    private static final int WORKING_GREY = 0x80;
    private static final int RIDING_GREY = 0x2A;
    private static final double VENT_REACH_BLOCKS = 0.8;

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
                build(site);
                count(site);
                site.scene.freeze();
                site.look(
                        Site.footprints(Direction.SOUTH, OFF, WORKING, RIDING)
                                .expandTowards(0, 2, 0),
                        new Vec3(0, 0.35, 1));
                site.scene.picture("f111b_s5_smoke");
                site.thaw();
            }
        }
    }

    private static void build(Site site) {
        AdvancedGeneratorFixtures off = site.place(OFF, Direction.SOUTH);
        AdvancedGeneratorFixtures working = site.place(WORKING, Direction.SOUTH);
        AdvancedGeneratorFixtures riding = site.place(RIDING, Direction.SOUTH);
        AdvancedGeneratorFixtures east = site.place(WORKING_EAST, Direction.EAST);
        site.load(working, LOAD_FE);
        site.load(riding, OVERLOAD_FE);
        site.load(east, LOAD_FE);
        site.server(level -> {
            for (AdvancedGeneratorFixtures generator : List.of(off, working, riding, east)) {
                generator.fill();
                generator.fuel(1);
            }
        });
        // The game adds no particle more than 32 blocks from the camera.
        site.scene.input.stand(new Vec3(10, -56, 14), new Vec3(10, -59, 2));
        site.start(working, riding, east);
        site.waitAge(RIDING, Site.RUNNING_AGE);
        site.expect(OFF, "Off", 99, -1);
        site.expect(WORKING, "Working", 99, 50);
        site.expect(WORKING_EAST, "Working", 99, 50);
        site.expectOverload(RIDING);
    }

    private static void count(Site site) {
        List<Outlet> outlets = new ArrayList<>();
        for (Vent vent : Vent.values()) {
            boolean roof = vent == Vent.ROOF;
            outlets.add(new Outlet(OFF, Direction.SOUTH, vent, 0, 0));
            outlets.add(new Outlet(WORKING, Direction.SOUTH, vent, roof ? 5 : 1, WORKING_GREY));
            outlets.add(new Outlet(WORKING_EAST, Direction.EAST, vent, roof ? 5 : 1, WORKING_GREY));
            outlets.add(new Outlet(RIDING, Direction.SOUTH, vent, roof ? 13 : 4.5, RIDING_GREY));
        }

        Set<Particle> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        long start =
                site.context.computeOnClient(client -> {
                    seen.addAll(Puffs.all(client));
                    return client.level.getGameTime();
                });
        long elapsed = 0;
        while (elapsed < WATCH_TICKS) {
            site.context.waitTick();
            elapsed =
                    site.context.computeOnClient(client -> {
                        for (Particle puff : Puffs.all(client)) {
                            if (seen.add(puff)) {
                                sort(outlets, puff);
                            }
                        }
                        return client.level.getGameTime() - start;
                    });
        }
        for (Outlet outlet : outlets) {
            outlet.checkCount(elapsed);
        }
        site.context.runOnClient(client -> {
            for (Particle puff : Puffs.all(client)) {
                Puffs.requireDustSprite(puff);
            }
        });
    }

    private static void sort(List<Outlet> outlets, Particle puff) {
        Vec3 pos = Puffs.vector(puff, Puffs.POSITION);
        for (Outlet outlet : outlets) {
            if (outlet.place().distanceTo(pos) <= VENT_REACH_BLOCKS) {
                outlet.take(puff);
                return;
            }
        }
        throw new IllegalStateException("A puff started away from every vent, at " + pos);
    }

    /** One vent of one generator with its expected smoke and the count so far. Client thread. */
    private static final class Outlet {
        private static final double TICKS_PER_SECOND = 20;

        private final BlockPos core;
        private final Direction facing;
        private final Vent vent;
        private final double puffsPerSecond;
        private final int grey;
        private int count;

        Outlet(BlockPos core, Direction facing, Vent vent, double puffsPerSecond, int grey) {
            this.core = core;
            this.facing = facing;
            this.vent = vent;
            this.puffsPerSecond = puffsPerSecond;
            this.grey = grey;
        }

        Vec3 place() {
            Vec3 centre = AdvancedGeneratorCells.vent(this.vent).center();
            return AdvancedGeneratorCells.toWorld(
                    this.core, this.facing, centre.x, centre.y, centre.z);
        }

        private Direction outward() {
            return switch (this.vent) {
                case ROOF -> Direction.UP;
                case LEFT -> this.facing.getCounterClockWise();
                case RIGHT -> this.facing.getClockWise();
            };
        }

        void take(Particle puff) {
            this.count++;
            Vec3 speed = Puffs.vector(puff, Puffs.SPEED);
            require(
                    speed.dot(outward().getUnitVec3()) > 0,
                    "A puff moves inward at " + this + ": " + speed);
            int shade = Math.round((float) Puffs.read(Puffs.RED, puff) * 0xFF);
            require(shade == this.grey, "A puff has the grey " + shade + " at " + this);
        }

        void checkCount(long ticks) {
            double expected = this.puffsPerSecond * ticks / TICKS_PER_SECOND;
            double slack = this.puffsPerSecond == 0 ? 0 : COUNT_SLACK;
            require(
                    Math.abs(this.count - expected) <= slack,
                    this
                            + " gave "
                            + this.count
                            + " puffs in "
                            + ticks
                            + " ticks, not "
                            + expected);
        }

        @Override
        public String toString() {
            return "the vent " + this.vent + " of the generator at " + this.core;
        }
    }

    /** Reads the client's dust puffs, whose fields the game keeps to itself. Client thread only. */
    private static final class Puffs {
        private static final Field ENGINE_GROUPS = field(ParticleEngine.class, "particles");
        private static final Field GROUP_PARTICLES = field(ParticleGroup.class, "particles");
        private static final Field SPRITE = field(SingleQuadParticle.class, "sprite");
        static final Field RED = field(SingleQuadParticle.class, "rCol");
        static final List<Field> POSITION =
                List.of(
                        field(Particle.class, "x"),
                        field(Particle.class, "y"),
                        field(Particle.class, "z"));
        static final List<Field> SPEED =
                List.of(
                        field(Particle.class, "xd"),
                        field(Particle.class, "yd"),
                        field(Particle.class, "zd"));
        private static final Set<Identifier> DUST =
                Set.of(
                        Constants.modLoc("dust_0"),
                        Constants.modLoc("dust_1"),
                        Constants.modLoc("dust_2"),
                        Constants.modLoc("dust_3"));

        private Puffs() {
            throw new AssertionError("No instances");
        }

        static List<Particle> all(Minecraft client) {
            List<Particle> found = new ArrayList<>();
            Map<?, ?> groups = (Map<?, ?>) read(ENGINE_GROUPS, client.particleEngine);
            for (Object group : groups.values()) {
                for (Object particle : (Collection<?>) read(GROUP_PARTICLES, group)) {
                    if (particle instanceof DustPuffParticle puff) {
                        found.add(puff);
                    }
                }
            }
            return found;
        }

        static void requireDustSprite(Particle puff) {
            Identifier sprite = ((TextureAtlasSprite) read(SPRITE, puff)).contents().name();
            require(DUST.contains(sprite), "A puff shows the sprite " + sprite);
        }

        static Vec3 vector(Particle puff, List<Field> axes) {
            return new Vec3(
                    (double) read(axes.get(0), puff),
                    (double) read(axes.get(1), puff),
                    (double) read(axes.get(2), puff));
        }

        static Object read(Field field, Object owner) {
            try {
                return field.get(owner);
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Cannot read " + field, exception);
            }
        }

        private static Field field(Class<?> owner, String name) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(
                        "Cannot inspect " + owner.getName() + "." + name, exception);
            }
        }
    }
}
