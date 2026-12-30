package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.SkinWatch.Seen;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The finished skins of crowds: how many are kept, when they come, and that no animal ever wears
 * the skin of another one. Up to 140 Gallimimus stand on a light blue floor at noon. {@link
 * SkinWatch} looks at every animal, from its first frame on. The skins of this scene take up to 0.8
 * GB of memory, so run it alone. After the checks {@link SkinCosts} times the crowds, and logs
 * lines that start with "Performance:".
 *
 * <ul>
 *   <li>{@code f24_cache_crowd}: 100 Gallimimus from above, in rows, in all colours of the rainbow.
 *       Each is whole and has a pattern. None is grey, black, white all over or checked in pink.
 *   <li>{@code f24_cache_horns}: the same view with 24 Triceratops in front of 100 Gallimimus. All
 *       Triceratops of a sex have the same painted body, and none has a colour of the rainbow. Each
 *       has whole horns, in brown, grey or black. Of the Gallimimus only a third has colours; the
 *       others have the painted skin of their sex.
 * </ul>
 */
public final class BakeCacheClientGameTest implements FabricClientGameTest {
    /** The start values of {@code render.bake_cache_size} and {@code bake_edited_ceiling}. */
    private static final int KEPT = 32;

    private static final int CEILING = 128;

    private static final int CROWD = 100;
    private static final int WALK_IN = 50;
    private static final int OVER_CEILING = 140;
    private static final int GROUP = 40;

    private static final int READ_FRAMES = 1200;
    private static final int SKIN_FRAMES = 600;

    /** So long may a crowd of edited animals wait for its skins. */
    private static final int EDITED_FRAMES = 200;

    private static final int WATCHED_FRAMES = 60;
    private static final int DRAGGED_FRAMES = 200;
    private static final int TIMEOUT_TICKS = 200;

    // Two groups, one west and one east of the camera.
    private static final Vec3 GROUPS_EYE = new Vec3(8.5, EggScene.FLOOR_Y + 6, -7);
    private static final float WEST = 90;
    private static final float EAST = -90;
    private static final float LOOK_DOWN = 10;

    private static final String BASE = "base";
    private static final String TEST_SET = "test_set";
    private static final String TEST_MODEL = "test_model";
    private static final String MISSING_LAYER = "belly";
    private static final String BROKEN_NOTICE = "Broken skin set";
    private static final String CEILING_NOTICE = "The skin cache is at its ceiling";

    /** 93 cubes of 24 vertices: the male Tyrannosaurus. The female has 88. */
    private static final int MALE_TYRANNOSAURUS = 2232;

    private static final int FEMALE_TYRANNOSAURUS = 2112;

    /** What midnight takes from the light of the sky, of 15. */
    private static final int MIDNIGHT_DARK = 11;

    private static final int OLD_SHINE = 0xC8F03C;
    private static final int NEW_SHINE = 0x3CC8F0;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        int lookupsBefore = context.computeOnClient(client -> SkinBaker.get().lookups());
        try (LogLines log = LogLines.start();
                Restore _ = FramePerformance.fixedSettings(context);
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            Run run = new Run(scene, log);
            try (Restore _ = scene.eggs.processor.window(Crowd.WINDOW);
                    Restore _ = scene.noHud()) {
                run.theLayersComeWithTheJoin(lookupsBefore);
                run.aCrowdSharesThirtyTwoSkins();
                run.hornsShowInAFullCache();
                run.noAnimalWearsTheSkinThatTookItsPlace();
                run.editedAnimalsAlwaysGetTheirOwnSkin();
                run.editedAnimalsTakePlacesFromTheNaturalOnesBeforeThem();
                run.growingTakesOneSkin();
                run.aSetThatLacksAFileWearsTheBaseSet();
                run.aNewModelAndANewEyeshineShowOnAnAnimalInView();
                run.standAt(Crowd.EYE, Crowd.MIDDLE);
                run.costs.ofTheCrowds();
            }
            run.oneSkinInAFrameWhileAColourIsDragged();
            scene.check(run.watch.faults().isEmpty(), "In a frame: " + run.watch.faults());
            checkModels(scene, log);
            scene.report();
        }
    }

    /** GeckoLib catches the error of a model that it cannot draw, and writes a line. */
    private static void checkModels(StillAnimalScene scene, LogLines log) {
        scene.check(
                log.with("Error while rendering GeckoLib model").isEmpty(),
                "GeckoLib could not draw a model; the log says why");
    }

    /** The steps with their scene. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;
        private final LogLines log;
        private final SkinWatch watch = new SkinWatch();
        private final SkinCosts costs;

        private Run(StillAnimalScene scene, LogLines log) {
            this.scene = scene;
            this.context = scene.eggs.context;
            this.log = log;
            this.costs = new SkinCosts(scene, this.watch);
        }

        /** Waits for a frame, and lets the watch see each one on the way. */
        private int until(int limit, String what, SeenCheck check) {
            return PresentedFrames.until(
                    this.context,
                    limit,
                    what,
                    (client, number) -> check.test(this.watch.look(client, number)));
        }

        /** Watches some frames in which nothing may come, go or be looked up. */
        private void requireStill(String what, SeenCheck check) {
            Baker before = this.context.computeOnClient(client -> Baker.now());
            PresentedFrames.each(
                    this.context,
                    WATCHED_FRAMES,
                    (client, number) -> {
                        Seen seen = this.watch.look(client, number);
                        require(check.test(seen), what + ": " + seen);
                    });
            Baker after = this.context.computeOnClient(client -> Baker.now());
            this.scene.check(before.equals(after), what + ": from " + before + " to " + after);
        }

        // The join.

        /** The watch sees an animal of each species from its first frame on. */
        void theLayersComeWithTheJoin(int lookupsBefore) {
            List<Crowd.Animal> animals = new ArrayList<>();
            for (Body body : Body.values()) {
                Vec3 place = Crowd.MIDDLE.add((body.ordinal() - 3) * 10, 0, body.ordinal() % 2 * 8);
                animals.add(
                        new Crowd.Animal(
                                body, HerdCostCases.genome(body, Gender.FEMALE, Map.of()), place));
            }
            standAt(Crowd.EYE, Crowd.MIDDLE);
            Set<UUID> ids = spawn(animals);
            until(
                    READ_FRAMES,
                    "a finished skin on one animal of each species",
                    seen -> seen.own().size() == Body.values().length);
            this.context.runOnClient(client -> {
                for (UUID id : ids) {
                    Dinosaur animal = EggScene.dinosaur(client.level, id);
                    Identifier file = SkinWatch.fileOf(animal, BASE);
                    require(
                            SkinBaker.get().sources().get(file) != null,
                            "The client did not read " + file);
                }
            });
            int lookups = this.context.computeOnClient(client -> SkinBaker.get().lookups());
            Constants.LOG.info("Playtest: {} looks for files at the join", lookups - lookupsBefore);
            this.scene.check(
                    lookups > lookupsBefore,
                    "The join looked for no layer file, so this count shows nothing");
            requireStill(
                    "One animal of each species in view",
                    seen -> seen.own().size() == Body.values().length);
            this.scene.eggs.clear();
        }

        // The crowds.

        void aCrowdSharesThirtyTwoSkins() {
            spawn(Crowd.rows(0, CROWD, false));
            until(
                    SKIN_FRAMES,
                    KEPT + " skins for " + CROWD + " animals",
                    seen ->
                            seen.drawn() == CROWD
                                    && seen.own().size() >= KEPT
                                    && seen.file().isEmpty());
            // An animal with no place of its own has a whole skin with no colours.
            requireStill(
                    "An unedited crowd",
                    seen ->
                            seen.own().size() == KEPT
                                    && seen.skins().size() == KEPT
                                    && seen.bare().size() == CROWD - KEPT);
        }

        /** The crowd still fills the cache. */
        void hornsShowInAFullCache() {
            List<Crowd.Animal> animals = Crowd.hornLooks();
            List<UUID> ids = List.copyOf(spawn(animals));
            Map<UUID, String> horns = new HashMap<>();
            for (int i = 0; i < ids.size(); i++) {
                RolledHorns look = animals.get(i).genome().variation().horns().orElseThrow();
                // The files of the brown horns have no colour in their names.
                String colour = look.colour().equals("brown") ? "" : "_" + look.colour();
                horns.put(ids.get(i), look.set() + colour);
            }
            until(
                    SKIN_FRAMES,
                    "a whole skin with no colours on each Triceratops",
                    seen ->
                            seen.file().isEmpty()
                                    && seen.bare().stream()
                                                    .filter(animal ->
                                                            horns.containsKey(animal.getUUID()))
                                                    .count()
                                            == horns.size());
            this.context.runOnClient(client -> checkHorns(client, horns));
            this.scene.picture("f24_cache_horns");
            this.scene.eggs.clear();
        }

        private void checkHorns(Minecraft client, Map<UUID, String> horns) {
            Set<BakeKey> skins = new HashSet<>();
            horns.forEach((id, name) -> {
                BakeKey key = keyOf(EggScene.dinosaur(client.level, id));
                skins.add(key);
                List<String> drawn =
                        key.layers().stream()
                                .map(SkinWatch::nameOf)
                                .filter(layer -> layer.startsWith("horn"))
                                .toList();
                this.scene.check(
                        drawn.equals(List.of(name)),
                        "A Triceratops with " + name + " shows the horns " + drawn);
            });
            this.scene.check(
                    skins.size() == horns.size(),
                    horns.size() + " horn looks have only " + skins.size() + " skins");
        }

        /**
         * Looks at one group until the cache is full, at another one until it has all the slots,
         * and at the first one again. The camera turns between two frames, so the watch sees all.
         */
        void noAnimalWearsTheSkinThatTookItsPlace() {
            standAt(GROUPS_EYE, GROUPS_EYE.add(-10, -2, 0));
            Set<UUID> west = spawn(group(0, -1));
            Set<UUID> east = spawn(group(GROUP, 1));
            Map<UUID, Identifier> worn = new HashMap<>();
            Map<UUID, BakeKey> keys = new HashMap<>();
            int[] lost = {0};
            int[] phase = {0};
            int[] back = {0};
            PresentedFrames.until(
                    this.context,
                    4 * SKIN_FRAMES,
                    "the first group with its skins after the second one had them",
                    (client, number) -> {
                        Seen seen = this.watch.look(client, number);
                        boolean isFull = seen.drawn() == GROUP && seen.own().size() == KEPT;
                        switch (phase[0]) {
                            case 0 -> {
                                if (isFull && areAll(seen, west)) {
                                    for (Dinosaur animal : seen.own()) {
                                        Identifier skin = animal.drawnSkin().textureOf(number);
                                        worn.put(animal.getUUID(), skin);
                                        keys.put(animal.getUUID(), SkinBaker.get().keyOf(skin));
                                    }
                                    turn(client, EAST);
                                    phase[0]++;
                                }
                            }
                            case 1 -> {
                                if (isFull && areAll(seen, east)) {
                                    worn.forEach((id, skin) -> {
                                        BakeKey now = SkinBaker.get().keyOf(skin);
                                        lost[0] += keys.get(id).equals(now) ? 0 : 1;
                                    });
                                    turn(client, WEST);
                                    phase[0]++;
                                }
                            }
                            default -> back[0] += areAll(seen, west) && seen.drawn() > 0 ? 1 : 0;
                        }
                        return back[0] >= WATCHED_FRAMES && isFull;
                    });
            require(
                    lost[0] > 0,
                    "No animal lost its place while it was out of view, so this shows nothing");
            Constants.LOG.info("Playtest: {} of {} places had another skin", lost[0], worn.size());
            this.scene.eggs.clear();
        }

        private static boolean areAll(Seen seen, Set<UUID> ids) {
            return seen.own().stream().allMatch(animal -> ids.contains(animal.getUUID()))
                    && seen.bare().stream().allMatch(animal -> ids.contains(animal.getUUID()))
                    && seen.file().stream().allMatch(animal -> ids.contains(animal.getUUID()));
        }

        private static void turn(Minecraft client, float yaw) {
            client.player.setYRot(yaw);
            client.player.yRotO = yaw;
            client.player.setXRot(LOOK_DOWN);
            client.player.xRotO = LOOK_DOWN;
        }

        void editedAnimalsAlwaysGetTheirOwnSkin() {
            standAt(Crowd.EYE, Crowd.MIDDLE);
            Set<UUID> edited = spawn(Crowd.rows(0, CROWD, true));
            until(SKIN_FRAMES, CROWD + " animals in view", seen -> seen.drawn() == CROWD);
            int frames =
                    until(
                            EDITED_FRAMES,
                            "its own skin on each of " + CROWD + " edited animals",
                            seen -> seen.own().size() == CROWD);
            Constants.LOG.info("Playtest: {} edited skins in {} frames", CROWD, frames);
            this.scene.picture("f24_cache_crowd");

            int evictions = this.context.computeOnClient(client -> SkinBaker.get().evictions());
            Set<UUID> unedited = spawn(Crowd.rows(CROWD, WALK_IN, false));
            until(
                    SKIN_FRAMES,
                    "whole skins on " + WALK_IN + " animals that walk in",
                    seen ->
                            seen.drawn() == CROWD + WALK_IN
                                    && seen.file().isEmpty()
                                    && hasOwn(seen, edited));
            requireStill("Edited and unedited animals", seen -> hasOwn(seen, edited));
            int now = this.context.computeOnClient(client -> SkinBaker.get().evictions());
            this.scene.check(
                    now == evictions,
                    WALK_IN
                            + " unedited animals took the place of "
                            + (now - evictions)
                            + " skins");
            unedited.forEach(this.scene::discard);

            require(
                    this.log.with(CEILING_NOTICE).isEmpty(),
                    "The ceiling was reached before: " + this.log.with(CEILING_NOTICE));
            spawn(Crowd.rows(CROWD, OVER_CEILING - CROWD, true));
            until(
                    SKIN_FRAMES,
                    CEILING + " skins for " + OVER_CEILING + " edited animals",
                    seen ->
                            seen.drawn() == OVER_CEILING
                                    && seen.file().isEmpty()
                                    && seen.own().size() >= CEILING);
            requireStill(
                    OVER_CEILING + " edited animals",
                    seen ->
                            seen.own().size() == CEILING
                                    && seen.bare().size() == OVER_CEILING - CEILING);
            List<String> notices = this.log.with(CEILING_NOTICE);
            this.scene.check(notices.size() == 1, "The notices of the ceiling: " + notices);
            this.scene.eggs.clear();
        }

        /**
         * The other order: the natural animals are there first and fill the cache, and then 100
         * edited ones come. All are in view, 4 more than the ceiling, so 4 natural ones give their
         * skins away. Then nobody asks for one back.
         */
        void editedAnimalsTakePlacesFromTheNaturalOnesBeforeThem() {
            forget(Body.GALLIMIMUS);
            spawn(Crowd.rows(0, KEPT, false));
            until(
                    SKIN_FRAMES,
                    "its own skin on each of " + KEPT + " natural animals",
                    seen -> seen.own().size() == KEPT);
            Set<UUID> edited = spawn(Crowd.rows(KEPT, CROWD, true));
            int all = KEPT + CROWD;
            until(SKIN_FRAMES, all + " animals in view", seen -> seen.drawn() == all);
            int frames =
                    until(
                            EDITED_FRAMES,
                            "its own skin on each of " + CROWD + " edited animals after them",
                            seen -> hasOwn(seen, edited));
            Constants.LOG.info("Playtest: {} later edited skins in {} frames", CROWD, frames);
            requireStill(
                    "Edited animals after natural ones",
                    seen ->
                            hasOwn(seen, edited)
                                    && seen.own().size() == CEILING
                                    && seen.bare().size() == all - CEILING);
            this.scene.eggs.clear();
        }

        private static boolean hasOwn(Seen seen, Set<UUID> ids) {
            return seen.own().stream().filter(animal -> ids.contains(animal.getUUID())).count()
                    == ids.size();
        }

        // One animal.

        void growingTakesOneSkin() {
            Vec3 spot = StillAnimalScene.SPOT;
            this.scene.look(Body.VELOCIRAPTOR.sideView(spot, 1));
            // The one of the join may still be there.
            forget(Body.VELOCIRAPTOR);
            int before = bakes();
            UUID id =
                    this.scene.spawn(
                            Body.VELOCIRAPTOR,
                            HerdCostCases.genome(Body.VELOCIRAPTOR, Gender.FEMALE, Map.of()),
                            0,
                            spot);
            until(SKIN_FRAMES, "the skin of a hatchling", seen -> seen.own().size() == 1);
            float hatchling = size(id);
            for (double fraction : new double[] {0.25, 0.5, 0.75, 1}) {
                float last = size(id);
                this.scene.change(id, animal -> animal.setGrowthFraction(fraction));
                this.context.waitFor(
                        client ->
                                EggScene.dinosaur(client.level, id)
                                                .getEntityData()
                                                .get(Dinosaur.SIZE_RATIO)
                                        > last,
                        TIMEOUT_TICKS);
                until(1, "its skin on a growing animal", seen -> seen.own().size() == 1);
                PresentedFrames.pass(this.context, WATCHED_FRAMES);
            }
            require(size(id) > 2 * hatchling, "The hatchling did not grow up");
            int grown = bakes();
            this.scene.check(
                    grown - before == 1,
                    "An animal that grew up took " + (grown - before) + " skins");

            Map<VariantLayer, LayerColour> colours =
                    Crowd.coloured(Body.VELOCIRAPTOR, Gender.FEMALE, 1, 3).layerColours();
            this.scene.change(
                    id,
                    animal -> animal.setDinoData(animal.getDinoData().withLayerColours(colours)));
            // It wears its skin from before until the new one is there, so the watch must not look.
            PresentedFrames.until(
                    this.context,
                    SKIN_FRAMES,
                    "the new colours on the animal",
                    (client, number) -> {
                        Dinosaur animal = EggScene.dinosaur(client.level, id);
                        Identifier skin = animal.drawnSkin().textureOf(number);
                        return animal.getDinoData().layerColours().equals(colours)
                                && skin != null
                                && SkinWatch.kindOf(client, animal, skin) == SkinWatch.Skin.OWN;
                    });
            PresentedFrames.pass(this.context, WATCHED_FRAMES);
            this.scene.check(
                    bakes() - grown == 1, "A new colour took " + (bakes() - grown) + " skins");
            this.scene.eggs.clear();
        }

        private float size(UUID id) {
            return this.scene.onClient(
                    id, (client, animal) -> animal.getEntityData().get(Dinosaur.SIZE_RATIO));
        }

        private int bakes() {
            return this.context.computeOnClient(client -> SkinBaker.get().bakesMade());
        }

        private void forget(Body body) {
            this.context.runOnClient(client -> SkinCosts.forget(body));
        }

        // The packs and the species.

        /**
         * Two Gallimimus and two Velociraptors are in view: the packs load again, the species
         * change for the Gallimimus alone, and the packs load again.
         */
        void aSetThatLacksAFileWearsTheBaseSet() {
            Vec3 spot = StillAnimalScene.SPOT;
            standAt(spot.add(0, 5, -16), spot);
            List<UUID> ids = List.copyOf(spawn(animalsOfTwoSpecies(spot)));
            List<UUID> gallimimus = ids.subList(0, 2);
            List<UUID> velociraptors = ids.subList(2, 4);
            UUID tested = ids.getFirst();
            Map<UUID, BakeCache.Slot> atFirst = settledSlots(ids, "before the reloads");

            Map<Identifier, Identifier> files = testFiles();
            Identifier missing =
                    Constants.modLoc(
                            "textures/entity/gallimimus/%s/female/%s.png"
                                    .formatted(TEST_SET, MISSING_LAYER));
            require(files.containsKey(missing), "The test set has no file " + missing);
            TestPack allButOne = new TestPack();
            TestPack lastOne = new TestPack();
            files.forEach((to, from) -> {
                byte[] copy = this.context.computeOnClient(client -> TestPack.read(client, from));
                (to.equals(missing) ? lastOne : allButOne).with(to, copy);
            });

            try (Restore _ = allButOne.select(this.context)) {
                Map<UUID, BakeCache.Slot> reloaded = settledSlots(ids, "after a resource reload");
                requireNewSkins(ids, atFirst, reloaded, "A resource reload");

                checkModels(this.scene, this.log);
                this.log.clear();
                try (Restore _ =
                        TestSpecies.change(
                                this.context,
                                Body.GALLIMIMUS,
                                species ->
                                        TestSpecies.withSet(
                                                species,
                                                TestSpecies.set(
                                                        species, TEST_SET, TEST_SET, null, 1)))) {
                    Map<UUID, BakeCache.Slot> changed =
                            settledSlots(ids, "after a change of one species");
                    requireNewSkins(gallimimus, reloaded, changed, "A change of the Gallimimus");
                    for (UUID id : velociraptors) {
                        this.scene.check(
                                changed.get(id).equals(reloaded.get(id)),
                                "A change of the Gallimimus baked a Velociraptor again");
                    }
                    checkBrokenSet(tested, missing);

                    checkModels(this.scene, this.log);
                    this.log.clear();
                    try (Restore _ = lastOne.select(this.context)) {
                        settledSlots(ids, "after the complete pack");
                        checkRepairedSet(tested, missing);
                    }
                }
            }
            this.scene.eggs.clear();
        }

        /** Two Gallimimus, the first of the test set, and two Velociraptors. */
        private static List<Crowd.Animal> animalsOfTwoSpecies(Vec3 spot) {
            DinoData ofTestSet =
                    TestSpecies.ofSet(
                            HerdCostCases.genome(Body.GALLIMIMUS, Gender.FEMALE, Map.of()),
                            TEST_SET);
            return List.of(
                    new Crowd.Animal(Body.GALLIMIMUS, ofTestSet, spot.add(-8, 0, 0)),
                    new Crowd.Animal(
                            Body.GALLIMIMUS,
                            Crowd.coloured(Body.GALLIMIMUS, Gender.FEMALE, 0, 3),
                            spot.add(-2.5, 0, 0)),
                    new Crowd.Animal(
                            Body.VELOCIRAPTOR,
                            Crowd.coloured(Body.VELOCIRAPTOR, Gender.MALE, 1, 3),
                            spot.add(3, 0, 0)),
                    new Crowd.Animal(
                            Body.VELOCIRAPTOR,
                            Crowd.coloured(Body.VELOCIRAPTOR, Gender.MALE, 2, 3),
                            spot.add(8, 0, 0)));
        }

        /**
         * Waits until each animal draws the finished skin of its own look.
         *
         * @return the place of the skin of each animal, another one after each bake
         */
        private Map<UUID, BakeCache.Slot> settledSlots(List<UUID> ids, String when) {
            Map<UUID, BakeCache.Slot> slots = new HashMap<>();
            // The new species or files arrive with the next frame.
            PresentedFrames.pass(this.context, 2);
            PresentedFrames.until(
                    this.context,
                    READ_FRAMES,
                    "a finished skin on each of " + ids.size() + " animals " + when,
                    (client, number) -> {
                        slots.clear();
                        for (UUID id : ids) {
                            Dinosaur animal = EggScene.dinosaur(client.level, id);
                            DrawnSkin state = animal.drawnSkin();
                            Identifier texture = state.textureOf(number);
                            BakeKey key = texture == null ? null : SkinBaker.get().keyOf(texture);
                            boolean isDone = state.waitingFor() == null && !state.isStandIn();
                            if (key != null && isDone && key.equals(state.key())) {
                                slots.put(id, state.slot());
                            }
                        }
                        return slots.size() == ids.size();
                    });
            return Map.copyOf(slots);
        }

        private void requireNewSkins(
                List<UUID> ids,
                Map<UUID, BakeCache.Slot> before,
                Map<UUID, BakeCache.Slot> after,
                String what) {
            for (UUID id : ids) {
                this.scene.check(
                        after.get(id).generation() != before.get(id).generation(),
                        what + " left a skin as it was");
            }
        }

        /**
         * Returns the files of the test set, each with the file of the mod that it is a copy of: a
         * set with no rows of its own has the rows of the base set.
         */
        private static Map<Identifier, Identifier> testFiles() {
            Map<Identifier, Identifier> files = new LinkedHashMap<>();
            Identifier species = EntityType.getKey(Body.GALLIMIMUS.type());
            for (Gender sex : Gender.values()) {
                addFile(files, sex.getSerializedName(), BASE);
                for (SpeciesLayers.Layer row :
                        SpeciesLayers.of(species, VariantLayer.OWN_SET, sex)) {
                    addFile(
                            files,
                            row.sharedByGenders() ? "shared" : sex.getSerializedName(),
                            row.name());
                }
            }
            return files;
        }

        private static void addFile(
                Map<Identifier, Identifier> files, String folder, String layer) {
            String start = "textures/entity/gallimimus/";
            String end = folder + "/" + layer + ".png";
            files.put(
                    Constants.modLoc(start + TEST_SET + "/" + end), Constants.modLoc(start + end));
        }

        private void checkBrokenSet(UUID id, Identifier missing) {
            checkFiles(id, SkinSets.BASE, "of a set that lacks a file");
            List<String> notices = this.log.with(BROKEN_NOTICE);
            this.scene.check(
                    notices.size() == 1 && notices.getFirst().contains(missing.toString()),
                    "The notices of a set that lacks " + missing + ": " + notices);
        }

        private void checkRepairedSet(UUID id, Identifier repaired) {
            List<Identifier> drawn = checkFiles(id, TEST_SET, "of the complete set");
            this.scene.check(
                    drawn.contains(repaired),
                    "An animal of the complete set does not draw the new file " + repaired);
            this.scene.check(
                    this.log.with(BROKEN_NOTICE).isEmpty(),
                    "The complete set has the notices " + this.log.with(BROKEN_NOTICE));
        }

        /** Checks that an animal draws each file of a whole skin set in its order; returns them. */
        private List<Identifier> checkFiles(UUID id, String set, String whose) {
            List<Identifier> drawn =
                    this.scene.onClient(id, (client, animal) -> BakedSkins.filesOf(keyOf(animal)));
            List<Identifier> whole =
                    this.scene.onClient(id, (client, animal) -> SkinWatch.filesOf(animal, set));
            this.scene.check(
                    drawn.equals(whole),
                    "An animal " + whose + " draws " + drawn + ", and the set has " + whole);
            return drawn;
        }

        void aNewModelAndANewEyeshineShowOnAnAnimalInView() {
            Vec3 spot = StillAnimalScene.SPOT;
            standAt(spot.add(0, 5, -20), spot);
            this.scene.eggs.input.command("time set midnight");
            this.context.waitFor(
                    client -> client.level.getSkyDarken() >= MIDNIGHT_DARK, TIMEOUT_TICKS);
            try (Restore _ = testModel(null, OLD_SHINE)) {
                List<UUID> ids = List.copyOf(spawn(animalsWithShiningEyes(spot)));
                UUID tyrannosaurus = ids.getFirst();
                UUID dilophosaurus = ids.getLast();
                GlowMasks.Pass old = awaitEyes(tyrannosaurus, null);
                GlowMasks.Pass kept = awaitEyes(dilophosaurus, null);
                awaitModel(tyrannosaurus, FEMALE_TYRANNOSAURUS);
                checkShine(old, OLD_SHINE, NEW_SHINE);

                SkinModel male =
                        new SkinModel(Constants.modLoc("tyrannosaurus_rex_male"), 4.2, 12.4, 4.2);
                try (Restore _ = testModel(male, NEW_SHINE)) {
                    awaitModel(tyrannosaurus, MALE_TYRANNOSAURUS);
                    this.scene.check(
                            this.scene
                                    .onClient(
                                            tyrannosaurus,
                                            (client, animal) -> SkinLooks.modelOf(animal))
                                    .equals(male.files()),
                            "The skin of the animal is not that of its new model");
                    checkShine(awaitEyes(tyrannosaurus, old), NEW_SHINE, OLD_SHINE);
                    GlowMasks.Pass now =
                            this.scene.onClient(
                                    dilophosaurus, (client, animal) -> GlowMasks.eyeshine(animal));
                    this.scene.check(
                            now == kept,
                            "A change of the Tyrannosaurus made the eyes of the Dilophosaurus"
                                    + " again");
                }
            }
            this.scene.eggs.clear();
            this.scene.eggs.input.command("time set noon");
        }

        /** A Tyrannosaurus with the test set of another model, and a Dilophosaurus. */
        private static List<Crowd.Animal> animalsWithShiningEyes(Vec3 spot) {
            DinoData ofTestModel =
                    TestSpecies.ofSet(
                            HerdCostCases.genome(Body.TYRANNOSAURUS, Gender.FEMALE, Map.of()),
                            TEST_MODEL);
            DinoData dilophosaurus =
                    HerdCostCases.genome(Body.DILOPHOSAURUS, Gender.FEMALE, Map.of());
            return List.of(
                    new Crowd.Animal(Body.TYRANNOSAURUS, ofTestModel, spot.add(-6, 0, 0)),
                    new Crowd.Animal(Body.DILOPHOSAURUS, dilophosaurus, spot.add(6, 0, 0)));
        }

        /** Gives the Tyrannosaurus the test set with this model, and this colour of the eyes. */
        private Restore testModel(@Nullable SkinModel model, int eyeshine) {
            return TestSpecies.change(
                    this.context,
                    Body.TYRANNOSAURUS,
                    species ->
                            TestSpecies.withEyeshine(
                                    TestSpecies.withSet(
                                            species,
                                            TestSpecies.set(species, TEST_MODEL, "", model, 1)),
                                    eyeshine));
        }

        /** Waits for a frame that draws the body of an animal with this many vertices. */
        private void awaitModel(UUID id, int vertices) {
            GameDraws.until(
                    this.context,
                    id,
                    READ_FRAMES,
                    "a body of " + vertices + " vertices",
                    drawn -> drawn.vertices(0) == vertices);
        }

        /**
         * Waits for a frame that draws the shining eyes of an animal: other ones than those before.
         */
        private GlowMasks.Pass awaitEyes(UUID id, GlowMasks.@Nullable Pass before) {
            GlowMasks.Pass[] found = {null};
            GameDraws.until(
                    this.context,
                    id,
                    READ_FRAMES,
                    "the shining eyes of the animal",
                    drawn -> {
                        // This call makes the mask when there is none, so the renderer goes first.
                        if (GameDraws.passes(drawn, GameDraws::isGlow).isEmpty()) {
                            return false;
                        }
                        Minecraft client = Minecraft.getInstance();
                        found[0] = GlowMasks.eyeshine(EggScene.dinosaur(client.level, id));
                        return found[0] != null
                                && found[0] != before
                                && drawn.types().contains(RenderTypes.eyes(found[0].texture()));
                    });
            return found[0];
        }

        private void checkShine(GlowMasks.Pass eyes, int colour, int other) {
            int[] texels = BakedSkins.texels(this.context, eyes.texture());
            long right = IntStream.of(texels).filter(at -> at == ARGB.opaque(colour)).count();
            long wrong = IntStream.of(texels).filter(at -> at == ARGB.opaque(other)).count();
            this.scene.check(
                    right > 0 && wrong == 0,
                    "The eyes have "
                            + right
                            + " texels of their colour "
                            + Integer.toHexString(colour)
                            + " and "
                            + wrong
                            + " of "
                            + Integer.toHexString(other));
        }

        // The Edit page.

        /**
         * A player drags a colour on the Edit page while 40 Gallimimus behind the Sequencer wait
         * for their skins.
         */
        void oneSkinInAFrameWhileAColourIsDragged() {
            Playtest test = new Playtest(this.context, this.scene.eggs.world);
            this.scene.eggs.input.gameMode(GameType.CREATIVE);
            this.scene.eggs.input.stand(new Vec3(4.5, -60, -3.5), new Vec3(4.5, -59, 0.5));
            try (Restore _ = test.scene.window(Playtest.WIDE)) {
                EditColourTryClientGameTest.rig(test);
                spawn(behindTheSequencer());
                EditColourTryClientGameTest.openColour(test);
                until(
                        SKIN_FRAMES,
                        "a herd with skins behind the Edit page",
                        seen ->
                                seen.drawn() == GROUP
                                        && seen.own().size() == KEPT
                                        && seen.file().isEmpty());
                ColourDrag mouse = new ColourDrag(DRAGGED_FRAMES);
                PresentedFrames.until(
                        this.context,
                        SKIN_FRAMES,
                        "a finished skin in the Edit preview",
                        (client, number) -> mouse.isReady(client));

                Set<String> wrong = this.costs.drag(mouse, DRAGGED_FRAMES, GROUP);
                this.scene.check(wrong.isEmpty(), "While a colour is dragged: " + wrong);
                until(
                        EDITED_FRAMES,
                        "the skins of the herd after the drag",
                        seen -> seen.own().size() == KEPT && seen.file().isEmpty());
                this.context.runOnClient(mouse::release);
                test.close();
            }
        }

        private static List<Crowd.Animal> behindTheSequencer() {
            List<Crowd.Animal> herd = new ArrayList<>();
            for (int number = 0; number < GROUP; number++) {
                herd.add(
                        Crowd.gallimimus(
                                number,
                                GROUP,
                                false,
                                new Vec3(
                                        4.5 + (number % 8 - 3.5) * 5,
                                        EggScene.FLOOR_Y,
                                        20 + number / 8 * 3)));
            }
            return herd;
        }

        // The animals.

        /**
         * Adds animals and waits until the client has them. The watch sees them from their first
         * frame on.
         *
         * @return their ids in the same order
         */
        private Set<UUID> spawn(List<Crowd.Animal> animals) {
            Set<UUID> ids = Crowd.add(this.scene, animals);
            PresentedFrames.until(
                    this.context,
                    READ_FRAMES,
                    ids.size() + " new animals on the client",
                    (client, number) -> {
                        this.watch.look(client, number);
                        return ids.stream()
                                .allMatch(id -> client.level.getEntity(id) instanceof Dinosaur);
                    });
            return ids;
        }

        private void standAt(Vec3 eye, Vec3 target) {
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            this.scene.eggs.input.stand(eye.subtract(0, eyeHeight, 0), target);
            this.scene.eggs.world.getConnection().waitForChunksRender();
        }

        /** A group of 8 rows and 5 columns beside the camera of the two groups. */
        private static List<Crowd.Animal> group(int first, int side) {
            return Crowd.numbered(
                    first,
                    GROUP,
                    number ->
                            Crowd.gallimimus(
                                    number,
                                    2 * GROUP,
                                    false,
                                    new Vec3(
                                            GROUPS_EYE.x + side * (15 + number % 5 * 4.5),
                                            EggScene.FLOOR_Y,
                                            GROUPS_EYE.z + ((number - first) / 5 - 3.5) * 2.5)));
        }
    }

    /** Asks something of a frame. */
    @FunctionalInterface
    private interface SeenCheck {
        boolean test(Seen seen);
    }

    /**
     * What the skin baker did since the client started.
     *
     * @param bakes the skins that it made
     * @param evictions the skins that gave their place to another one
     * @param lookups the looks for a file
     */
    private record Baker(int bakes, int evictions, int lookups) {
        static Baker now() {
            SkinBaker baker = SkinBaker.get();
            return new Baker(baker.bakesMade(), baker.evictions(), baker.lookups());
        }
    }

    /** Returns the finished skin that an animal drew last. Client thread only. */
    private static BakeKey keyOf(Dinosaur animal) {
        BakeKey key = animal.drawnSkin().key();
        require(key != null, animal + " draws no finished skin");
        return key;
    }
}
