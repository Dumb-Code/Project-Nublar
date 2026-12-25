package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggFaces;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * F1.9 P6 to P8, the sounds and shell bits of P9, and P13, on the flat floor of the egg pictures.
 * The whole test needs Task 5 of the plan.
 *
 * <p>The client's sound listener names each sound that the player's game starts, and the particle
 * engine shows each shell bit with its sprite. Each step gives the egg the saved times of one that
 * was placed some seconds ago, then lets the real ticks run over the moment of the line. An egg has
 * the age 400 ticks at 20 s and 800 ticks at 40 s.
 *
 * <ul>
 *   <li>{@code f19_p09_hatch}: shell-coloured bits in the air round a cracked egg that starts to
 *       open.
 *   <li>{@code f19_p13_attack}: shell-coloured bits in the air, with no egg and no item; only a
 *       part of the husk shows, at the left edge.
 * </ul>
 *
 * <p>F1.14 P47, with a Velociraptor and a Dilophosaurus, which have one egg model and two colours:
 *
 * <ul>
 *   <li>{@code f114_p47_cracks}: the two eggs side by side with the cracks of stage 3. The dark
 *       lines on each egg are a darker tone of its own shell.
 *   <li>{@code f114_p47_bits_velociraptor} and {@code f114_p47_bits_dilophosaurus}: the bits that
 *       fly from each egg have the colour of its shell in the first picture.
 * </ul>
 *
 * <p>The chips of stage 3 and the explosion have no picture. Only 0 to 3 small chips would show,
 * and the puffs of the explosion can hide the egg's bits. The code proves both.
 */
public final class PlacedEggEffectsClientGameTest implements FabricClientGameTest {
    private static final Vec3 SPOT = new Vec3(8.5, EggScene.FLOOR_Y, -6.5);
    private static final WindowSize WINDOW = new WindowSize(1280, 720, 2);
    private static final int HATCH_TICKS = 1200;
    private static final int BREAK_WATCH_TICKS = 10;
    private static final float EXPLOSION_POWER = 3F;

    /** Ticks into a crack stage at which no rock turns the egg. */
    private static final int REST_TICKS = 15;

    private static final double TINT_SPACING_BLOCKS = 0.6;
    private static final int NO_TINT = -1;
    private static final int RGB = 0xFFFFFF;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            try (Restore _ = scene.processor.window(WINDOW);
                    Restore _ = scene.narrowView();
                    Watch watch = new Watch(scene)) {
                scene.input.gameMode(GameType.SPECTATOR);
                scene.look(AABB.ofSize(SPOT.add(0, 0.6, 0), 1.6, 1.2, 0.6), EggScene.FRONT);
                tapsAndCracks(scene, watch);
                hatch(scene, watch);
                destroy(
                        scene,
                        watch,
                        new Loss("The attack", Species.TRICERATOPS, "f19_p13_attack"),
                        PlacedEggEffectsClientGameTest::attack);
                destroy(
                        scene,
                        watch,
                        new Loss("The explosion", Species.TRICERATOPS, null),
                        (level, egg) -> explode(level));
                twoTints(scene, watch);
            }
        }
    }

    /** P47: the cracks and the bits of two species with one egg model and two tints. */
    private static void twoTints(EggScene scene, Watch watch) {
        List<Species> species = List.of(Species.VELOCIRAPTOR, Species.DILOPHOSAURUS);
        List<Egg> eggs = new ArrayList<>();
        for (int index = 0; index < species.size(); index++) {
            Vec3 place = SPOT.add((index - 0.5) * TINT_SPACING_BLOCKS, 0, 0);
            eggs.add(scene.place(species.get(index), place));
        }
        scene.freeze();
        scene.setStage(eggs, 2, REST_TICKS);
        scene.look(EggScene.rowBox(SPOT, 2, TINT_SPACING_BLOCKS), EggScene.FRONT);
        Set<Integer> tints = new HashSet<>();
        List<EggFaces> faces = scene.faces(eggs);
        for (int index = 0; index < faces.size(); index++) {
            tints.add(crackTint(eggs.get(index), faces.get(index)));
        }
        require(tints.size() == species.size(), "The two species have the tints " + tints);
        scene.picture("f114_p47_cracks");
        scene.clear();
        scene.look(AABB.ofSize(SPOT.add(0, 0.6, 0), 1.6, 1.2, 0.6), EggScene.FRONT);
        for (Species kind : species) {
            String picture = "f114_p47_bits_" + kind.id().getPath();
            destroy(
                    scene,
                    watch,
                    new Loss("The attack on " + kind, kind, picture),
                    PlacedEggEffectsClientGameTest::attack);
        }
    }

    /** Requires the tint of the shell on the dark cracks and none on their light edges. */
    private static int crackTint(Egg egg, EggFaces faces) {
        Set<Integer> shell = faces.tints(egg.sprite("shell"));
        Set<Integer> dark = faces.tints(egg.sprite("crack_2"));
        Set<Integer> light = faces.tints(egg.sprite("crack_2_highlight"));
        require(
                shell.size() == 1
                        && !shell.contains(NO_TINT)
                        && dark.equals(shell)
                        && light.equals(Set.of(NO_TINT)),
                egg + " has the shell " + shell + ", the cracks " + dark + " and edges " + light);
        return shell.iterator().next();
    }

    /** P6, P7 and P8: the taps, the two cracks and the chips of stage 3. */
    private static void tapsAndCracks(EggScene scene, Watch watch) {
        Egg egg = scene.place(Species.VELOCIRAPTOR, SPOT);

        // Stage 1 rocks at the ages 80 and 160.
        watch.reset();
        scene.setAge(egg, 70, HATCH_TICKS);
        Beat first = watch.run(timeOfAge(scene, egg, 170), null);
        first.require("The ages 70 to 170", SoundEvents.TURTLE_EGG_CRACK, 2);
        first.require("The ages 70 to 170", SoundEvents.SNIFFER_EGG_CRACK, 0);
        require(first.chipTicks() == 0, "Chips fly in stage 1");

        // Stage 2 starts at 400 with a crack and a rock. Its next rock is at 440.
        watch.reset();
        scene.setAge(egg, 390, HATCH_TICKS);
        Beat second = watch.run(timeOfAge(scene, egg, 410), null);
        second.require("The crack at 20 s", SoundEvents.SNIFFER_EGG_CRACK, 1);
        second.require("The crack at 20 s", SoundEvents.TURTLE_EGG_CRACK, 1);
        require(second.chipTicks() == 0, "Chips fly in stage 2");

        // Stage 3 starts at 800 with a crack and rocks at 800, 820 and 840.
        watch.reset();
        scene.setAge(egg, 790, HATCH_TICKS);
        Beat third = watch.run(timeOfAge(scene, egg, 850), null);
        third.require("The crack at 40 s", SoundEvents.SNIFFER_EGG_CRACK, 1);
        third.require("The rocks of stage 3", SoundEvents.TURTLE_EGG_CRACK, 3);
        require(
                third.chipTicks() == 3,
                "Chips fly at " + third.chipTicks() + " of the 3 rocks of stage 3");
        third.requireShellChips(egg, shellTint(scene, egg));
        scene.clear();
    }

    /** Returns the game time at which the egg has this age. */
    private static long timeOfAge(EggScene scene, Egg egg, int ageTicks) {
        return scene.onServer(level -> EggScene.egg(level, egg.id()).getStartGameTime()) + ageTicks;
    }

    /** The effects of P9: a crack, the hatch sound and shell bits when the baby steps out. */
    private static void hatch(EggScene scene, Watch watch) {
        Egg egg = scene.sure(scene.place(Species.VELOCIRAPTOR, SPOT));
        UUID baby = EggHatch.babyId(egg.id());
        int tint = shellTint(scene, egg);
        watch.reset();
        scene.setAge(egg, HATCH_TICKS - 10, HATCH_TICKS);
        Beat beat = watch.run(timeOfAge(scene, egg, HATCH_TICKS + 10), "f19_p09_hatch");
        beat.require("The hatch", SoundEvents.SNIFFER_EGG_CRACK, 1);
        beat.require("The hatch", SoundEvents.SNIFFER_EGG_HATCH, 1);
        beat.requireShellChips(egg, tint);
        scene.world
                .getServer()
                .runOnServer(server -> {
                    EggScene.dinosaur(server.overworld(), baby);
                    requireNoEgg(server.overworld());
                });
        scene.clear();
    }

    /** P13: the break sound and shell bits; no egg, no item and no baby stays. */
    private static void destroy(EggScene scene, Watch watch, Loss loss, Harm harm) {
        String cause = loss.cause();
        Egg egg = scene.place(loss.species(), SPOT);
        int tint = shellTint(scene, egg);
        watch.reset();
        scene.world.getServer().runOnServer(server -> harm.act(server.overworld(), egg));
        Beat beat =
                watch.run(scene.onServer(Level::getGameTime) + BREAK_WATCH_TICKS, loss.picture());
        beat.require(cause, SoundEvents.TURTLE_EGG_BREAK, 1);
        beat.requireShellChips(egg, tint);
        scene.world
                .getServer()
                .runOnServer(server -> {
                    ServerLevel level = server.overworld();
                    requireNoEgg(level);
                    var items =
                            level.getEntitiesOfClass(
                                    ItemEntity.class, AABB.ofSize(SPOT, 12, 6, 12));
                    var babies = level.getEntities(egg.species().type(), Entity::isAlive);
                    require(
                            items.isEmpty() && babies.isEmpty(),
                            cause + " left the items " + items + " and the animals " + babies);
                });
        scene.clear();
    }

    /** Returns the colour that the drawn egg gives its shell. */
    private static int shellTint(EggScene scene, Egg egg) {
        Set<Integer> tints = scene.faces(List.of(egg)).getFirst().tints(egg.sprite("shell"));
        require(tints.size() == 1, egg + " has a shell with the tints " + tints);
        return tints.iterator().next() & RGB;
    }

    private static void requireNoEgg(ServerLevel level) {
        var eggs = level.getEntities(EntityInit.PLACED_EGG.get(), Entity::isAlive);
        require(eggs.isEmpty(), "The egg is still there: " + eggs);
    }

    /** Lets a husk hit the egg as its own attack does. */
    private static void attack(ServerLevel level, Egg egg) {
        var husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
        require(husk != null, "No husk made");
        husk.snapTo(SPOT.add(0.8, 0, 0.4));
        husk.setNoAi(true);
        require(level.addFreshEntity(husk), "The husk was not added");
        require(
                husk.doHurtTarget(level, EggScene.egg(level, egg.id())),
                "The attack of the husk did nothing to the egg");
    }

    private static void explode(ServerLevel level) {
        level.explode(
                null,
                SPOT.x,
                SPOT.y + 0.5,
                SPOT.z + 1.5,
                EXPLOSION_POWER,
                Level.ExplosionInteraction.NONE);
    }

    /**
     * One egg that breaks.
     *
     * @param cause what breaks it, for a failure
     * @param species what the egg holds
     * @param picture the name of the picture of its bits, or null for none
     */
    private record Loss(String cause, Species species, @Nullable String picture) {}

    /** What destroys the egg, on the server thread. */
    @FunctionalInterface
    private interface Harm {
        void act(ServerLevel level, Egg egg);
    }

    /**
     * What the player heard and saw in one watch.
     *
     * @param sounds the sounds that started, in their order
     * @param chipTicks the ticks in which new item bits appeared
     * @param chipSprites the sprites of those bits
     * @param chipColours the colours of those bits as they are drawn, with no opacity
     */
    private record Beat(
            List<Identifier> sounds,
            int chipTicks,
            Set<Identifier> chipSprites,
            Set<Integer> chipColours) {
        /** Requires that this sound started exactly so many times. */
        void require(String when, SoundEvent sound, int times) {
            int heard = Collections.frequency(this.sounds, sound.location());
            MachineAssemblyClientGameTest.require(
                    heard == times,
                    when
                            + ": "
                            + sound.location()
                            + " played "
                            + heard
                            + " times, not "
                            + times
                            + ", of the sounds "
                            + this.sounds);
        }

        /** Requires item bits, all with the sprite and the colour of the egg's shell. */
        void requireShellChips(Egg egg, int tint) {
            MachineAssemblyClientGameTest.require(
                    this.chipSprites.equals(Set.of(egg.sprite("shell"))),
                    egg + " gives bits of " + this.chipSprites + ", not of its shell");
            MachineAssemblyClientGameTest.require(
                    this.chipColours.equals(Set.of(tint)),
                    egg + " gives bits in " + this.chipColours + ", its shell has " + tint);
        }
    }

    /**
     * Records the client's sounds and item bits until it closes. The fields belong to the client
     * thread; each method goes there itself.
     */
    private static final class Watch implements SoundEventListener, AutoCloseable {
        private static final Field ENGINE_GROUPS = field(ParticleEngine.class, "particles");
        private static final Field GROUP_PARTICLES = field(ParticleGroup.class, "particles");
        private static final Field SPRITE = field(SingleQuadParticle.class, "sprite");

        private final EggScene scene;
        private final List<Identifier> sounds = new ArrayList<>();
        private final Set<Identifier> chipSprites = new HashSet<>();
        private final Set<Integer> chipColours = new HashSet<>();
        private final Set<Particle> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        private int chipTicks;

        /** Starts to listen; fails when the game has no sound device and so plays no sound. */
        Watch(EggScene scene) {
            this.scene = scene;
            scene.context.runOnClient(client -> {
                client.getSoundManager().addListener(this);
                client.getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
                require(
                        !this.sounds.isEmpty(),
                        "The sound listener hears nothing: the game started no sound engine");
            });
        }

        @Override
        public void onPlaySound(SoundInstance sound, WeighedSoundEvents soundEvent, float range) {
            this.sounds.add(sound.getIdentifier());
        }

        /** Forgets what was heard and seen. */
        void reset() {
            this.scene.context.runOnClient(client -> {
                this.sounds.clear();
                this.chipSprites.clear();
                this.chipColours.clear();
                this.seen.addAll(chips(client));
                this.chipTicks = 0;
            });
        }

        /**
         * Watches until a game time, with a picture of the first bits; returns all since the reset.
         */
        Beat run(long endTime, @Nullable String picture) {
            boolean shown = picture == null;
            // A picture takes ticks too, so the end is a time and not a count of turns.
            while (this.scene.context.computeOnClient(client -> client.level.getGameTime())
                    < endTime) {
                this.scene.context.waitTick();
                boolean fresh = this.scene.context.computeOnClient(this::readChips);
                if (fresh && !shown) {
                    this.scene.picture(picture);
                    shown = true;
                }
            }
            this.scene.input.sync();
            return this.scene.context.computeOnClient(client -> {
                readChips(client);
                return new Beat(
                        List.copyOf(this.sounds),
                        this.chipTicks,
                        Set.copyOf(this.chipSprites),
                        Set.copyOf(this.chipColours));
            });
        }

        private boolean readChips(Minecraft client) {
            boolean fresh = false;
            for (BreakingItemParticle chip : chips(client)) {
                if (this.seen.add(chip)) {
                    this.chipSprites.add(sprite(chip));
                    DrawnPuff drawn = DrawnPuff.at(client, chip, 1);
                    require(drawn != null, "A bit is not drawn");
                    this.chipColours.add(drawn.rgb());
                    fresh = true;
                }
            }
            if (fresh) {
                this.chipTicks++;
            }
            return fresh;
        }

        private static List<BreakingItemParticle> chips(Minecraft client) {
            List<BreakingItemParticle> found = new ArrayList<>();
            Map<?, ?> groups = (Map<?, ?>) read(ENGINE_GROUPS, client.particleEngine);
            for (Object group : groups.values()) {
                for (Object particle : (Collection<?>) read(GROUP_PARTICLES, group)) {
                    if (particle instanceof BreakingItemParticle chip) {
                        found.add(chip);
                    }
                }
            }
            return found;
        }

        private static Identifier sprite(Particle chip) {
            return ((TextureAtlasSprite) read(SPRITE, chip)).contents().name();
        }

        private static Object read(Field field, Object owner) {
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
                        "Cannot read " + owner.getName() + "." + name, exception);
            }
        }

        @Override
        public void close() {
            this.scene.context.runOnClient(client -> client.getSoundManager().removeListener(this));
        }
    }
}
