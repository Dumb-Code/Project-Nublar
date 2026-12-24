package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.SkinWatch.Seen;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The finished skins of crowds: how many are kept, when they come, and that no animal ever wears
 * the skin of another one. Up to 140 Gallimimus stand on a light blue floor at noon. {@link
 * SkinWatch} looks at every animal in every frame. The skins of this scene take up to 0.8 GB of
 * memory, so run it alone.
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
    private static final WindowSize WINDOW = new WindowSize(1280, 720, 2);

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

    // The crowd stands in rows south of the camera.
    private static final Vec3 CROWD_EYE = new Vec3(8.5, EggScene.FLOOR_Y + 28, -50);
    private static final Vec3 CROWD_MIDDLE = new Vec3(8.5, EggScene.FLOOR_Y, -8);
    private static final int CROWD_COLUMNS = 14;
    private static final double CROWD_COLUMN_BLOCKS = 5;
    private static final double CROWD_ROW_BLOCKS = 2.8;
    private static final double CROWD_NORTH = -16;

    // The Triceratops stand before it.
    private static final int HORN_COLUMNS = 8;
    private static final double HORN_COLUMN_BLOCKS = 6.5;
    private static final double HORN_ROW_BLOCKS = 4;
    private static final double HORN_NORTH = -30;

    // Two groups, one west and one east of the camera.
    private static final Vec3 GROUPS_EYE = new Vec3(8.5, EggScene.FLOOR_Y + 6, -7);
    private static final float WEST = 90;
    private static final float EAST = -90;
    private static final float LOOK_DOWN = 10;

    private static final double GOLDEN_STEP = 0.38;
    private static final float SATURATION = 0.75F;
    private static final float BRIGHTNESS = 0.85F;

    private static final String BASE = "base";
    private static final String TEST_SET = "test_set";
    private static final String TEST_MODEL = "test_model";
    private static final String MISSING_LAYER = "belly";
    private static final String BROKEN_NOTICE = "Broken skin set";
    private static final String CEILING_NOTICE = "The skin cache is at its ceiling";

    /** 93 cubes of 24 vertices: the male Tyrannosaurus. The female has 88. */
    private static final int MALE_TYRANNOSAURUS = 2232;

    private static final int FEMALE_TYRANNOSAURUS = 2112;
    private static final int OLD_SHINE = 0xC8F03C;
    private static final int NEW_SHINE = 0x3CC8F0;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        int lookupsBefore = context.computeOnClient(client -> SkinBaker.get().lookups());
        try (LogLines log = LogLines.start();
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            Run run = new Run(scene, log);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.noHud()) {
                run.theLayersComeWithTheJoin(lookupsBefore);
                run.aCrowdSharesThirtyTwoSkins();
                run.hornsShowInAFullCache();
                run.noAnimalWearsTheSkinThatTookItsPlace();
                run.editedAnimalsAlwaysGetTheirOwnSkin();
                run.growingTakesOneSkin();
                run.aSetThatLacksAFileWearsTheBaseSet();
                run.aNewModelAndANewEyeshineShowOnAnAnimalInView();
            }
            run.oneSkinInAFrameWhileAColourIsDragged();
            scene.check(run.watch.faults().isEmpty(), "In a frame: " + run.watch.faults());
            scene.check(
                    log.with("Error while rendering GeckoLib model").isEmpty(),
                    "GeckoLib could not draw a model; the log says why");
            scene.report();
        }
    }

    /** The steps with their scene. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;
        private final LogLines log;
        private final SkinWatch watch = new SkinWatch();

        private Run(StillAnimalScene scene, LogLines log) {
            this.scene = scene;
            this.context = scene.eggs.context;
            this.log = log;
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

        /** An animal of each species comes into view as soon as the player is there. */
        void theLayersComeWithTheJoin(int lookupsBefore) {
            List<Animal> animals = new ArrayList<>();
            for (Body body : Body.values()) {
                Vec3 place =
                        CROWD_MIDDLE.add((body.ordinal() - 2.5) * 10, 0, body.ordinal() % 2 * 8);
                animals.add(
                        new Animal(
                                body, HerdCostCases.genome(body, Gender.FEMALE, Map.of()), place));
            }
            Set<UUID> ids = spawn(animals);
            standAt(CROWD_EYE, CROWD_MIDDLE);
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
            requireStill("Six animals in view", seen -> seen.own().size() == Body.values().length);
            this.scene.eggs.clear();
        }

        // The crowds.

        void aCrowdSharesThirtyTwoSkins() {
            spawn(crowd(0, CROWD, false));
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
            Map<UUID, String> horns = new HashMap<>();
            List<Animal> animals = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (Gender sex : Gender.values()) {
                for (String set : HornLook.SETS) {
                    for (String colour : HornLook.COLOURS) {
                        int number = animals.size();
                        Vec3 place =
                                new Vec3(
                                        CROWD_MIDDLE.x
                                                + (number % HORN_COLUMNS - (HORN_COLUMNS - 1) / 2.0)
                                                        * HORN_COLUMN_BLOCKS,
                                        EggScene.FLOOR_Y,
                                        HORN_NORTH + number / HORN_COLUMNS * HORN_ROW_BLOCKS);
                        DinoData genome =
                                coloured(Body.TRICERATOPS, sex, number, HornLook.SETS.size() * 6)
                                        .withVariation(
                                                rolled(
                                                        Optional.of(new RolledHorns(set, colour)),
                                                        false));
                        animals.add(new Animal(Body.TRICERATOPS, genome, place));
                        // The files of the brown horns have no colour in their names.
                        names.add(colour.equals("brown") ? set : set + "_" + colour);
                    }
                }
            }
            List<UUID> ids = List.copyOf(spawn(animals));
            for (int i = 0; i < ids.size(); i++) {
                horns.put(ids.get(i), names.get(i));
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
            standAt(CROWD_EYE, CROWD_MIDDLE);
            Set<UUID> edited = spawn(crowd(0, CROWD, true));
            until(SKIN_FRAMES, CROWD + " animals in view", seen -> seen.drawn() == CROWD);
            int frames =
                    until(
                            EDITED_FRAMES,
                            "its own skin on each of " + CROWD + " edited animals",
                            seen -> seen.own().size() == CROWD);
            Constants.LOG.info("Playtest: {} edited skins in {} frames", CROWD, frames);
            this.scene.picture("f24_cache_crowd");

            int evictions = this.context.computeOnClient(client -> SkinBaker.get().evictions());
            Set<UUID> unedited = spawn(crowd(CROWD, WALK_IN, false));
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
            spawn(crowd(CROWD, OVER_CEILING - CROWD, true));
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
                    coloured(Body.VELOCIRAPTOR, Gender.FEMALE, 1, 3).layerColours();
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
            this.context.runOnClient(client -> forgetNow(body));
        }

        private static void forgetNow(Body body) {
            String folder = "textures/entity/" + EntityType.getKey(body.type()).getPath() + "/";
            SkinBaker.get()
                    .forget(key -> key.layers().getFirst().texture().getPath().startsWith(folder));
        }

        // The packs and the species.

        /**
         * Two Gallimimus and two Velociraptors are in view: the packs load again, the species
         * change for the Gallimimus alone, and the packs load again.
         */
        void aSetThatLacksAFileWearsTheBaseSet() {
            Vec3 spot = StillAnimalScene.SPOT;
            standAt(spot.add(0, 5, -16), spot);
            DinoData ofTestSet =
                    TestSpecies.ofSet(
                            HerdCostCases.genome(Body.GALLIMIMUS, Gender.FEMALE, Map.of()),
                            TEST_SET);
            List<UUID> ids =
                    List.copyOf(
                            spawn(
                                    List.of(
                                            new Animal(
                                                    Body.GALLIMIMUS, ofTestSet, spot.add(-8, 0, 0)),
                                            new Animal(
                                                    Body.GALLIMIMUS,
                                                    coloured(Body.GALLIMIMUS, Gender.FEMALE, 0, 3),
                                                    spot.add(-2.5, 0, 0)),
                                            new Animal(
                                                    Body.VELOCIRAPTOR,
                                                    coloured(Body.VELOCIRAPTOR, Gender.MALE, 1, 3),
                                                    spot.add(3, 0, 0)),
                                            new Animal(
                                                    Body.VELOCIRAPTOR,
                                                    coloured(Body.VELOCIRAPTOR, Gender.MALE, 2, 3),
                                                    spot.add(8, 0, 0)))));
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

                    this.log.clear();
                    try (Restore _ = lastOne.select(this.context)) {
                        settledSlots(ids, "after the complete pack");
                        checkWholeSet(tested, files.keySet());
                    }
                }
            }
            this.scene.eggs.clear();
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
            List<Identifier> drawn = files(id);
            this.scene.check(
                    drawn.stream().noneMatch(file -> file.getPath().contains(TEST_SET)),
                    "An animal of a set that lacks a file draws " + drawn);
            List<String> notices = this.log.with(BROKEN_NOTICE);
            this.scene.check(
                    notices.size() == 1 && notices.getFirst().contains(missing.toString()),
                    "The notices of a set that lacks " + missing + ": " + notices);
        }

        private void checkWholeSet(UUID id, Set<Identifier> files) {
            List<Identifier> drawn = files(id);
            this.scene.check(
                    drawn.size() > 1 && files.containsAll(drawn),
                    "An animal of the complete set draws " + drawn);
            this.scene.check(
                    this.log.with(BROKEN_NOTICE).isEmpty(),
                    "The complete set has the notices " + this.log.with(BROKEN_NOTICE));
        }

        private List<Identifier> files(UUID id) {
            return this.scene.onClient(
                    id,
                    (client, animal) ->
                            keyOf(animal).layers().stream().map(BakeLayer::texture).toList());
        }

        void aNewModelAndANewEyeshineShowOnAnAnimalInView() {
            Vec3 spot = StillAnimalScene.SPOT;
            standAt(spot.add(0, 5, -20), spot);
            try (Restore _ = testModel(null, OLD_SHINE)) {
                List<UUID> ids =
                        List.copyOf(
                                spawn(
                                        List.of(
                                                new Animal(
                                                        Body.TYRANNOSAURUS,
                                                        TestSpecies.ofSet(
                                                                HerdCostCases.genome(
                                                                        Body.TYRANNOSAURUS,
                                                                        Gender.FEMALE,
                                                                        Map.of()),
                                                                TEST_MODEL),
                                                        spot.add(-6, 0, 0)),
                                                new Animal(
                                                        Body.DILOPHOSAURUS,
                                                        HerdCostCases.genome(
                                                                Body.DILOPHOSAURUS,
                                                                Gender.FEMALE,
                                                                Map.of()),
                                                        spot.add(6, 0, 0)))));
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

        /** Waits for the shining eyes of an animal: other ones than those before. */
        private GlowMasks.Pass awaitEyes(UUID id, GlowMasks.@Nullable Pass before) {
            GlowMasks.Pass[] found = {null};
            PresentedFrames.until(
                    this.context,
                    READ_FRAMES,
                    "the mask of the shining eyes",
                    (client, number) -> {
                        found[0] = GlowMasks.eyeshine(EggScene.dinosaur(client.level, id));
                        return found[0] != null && found[0] != before;
                    });
            return found[0];
        }

        private void checkShine(GlowMasks.Pass eyes, int colour, int other) {
            int[] texels = CarcassClientGameTest.texels(this.scene, eyes.texture());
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
                PresentedFrames.until(
                        this.context,
                        SKIN_FRAMES,
                        "a finished skin in the Edit preview",
                        (client, number) -> previewKey(client) != null);

                Drag drag = new Drag(this.watch);
                PresentedFrames.each(this.context, DRAGGED_FRAMES + 1, drag::step);
                this.scene.check(drag.wrong.isEmpty(), "While a colour is dragged: " + drag.wrong);
                Constants.LOG.info("Playtest: {} dragged colours, each in its frame", drag.right);
                this.scene.check(
                        drag.right == DRAGGED_FRAMES,
                        "Only " + drag.right + " dragged colours showed in their frame");
                until(
                        EDITED_FRAMES,
                        "the skins of the herd after the drag",
                        seen -> seen.own().size() == KEPT && seen.file().isEmpty());
                this.context.runOnClient(client -> drag.end(client));
                test.close();
            }
        }

        private static List<Animal> behindTheSequencer() {
            List<Animal> herd = new ArrayList<>();
            for (int number = 0; number < GROUP; number++) {
                herd.add(
                        gallimimus(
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

        /** Adds animals and waits until the client has them; their ids in the same order. */
        private Set<UUID> spawn(List<Animal> animals) {
            List<UUID> ids =
                    this.scene.eggs.onServer(level ->
                            animals.stream()
                                    .map(animal ->
                                            HerdCostCases.addStill(
                                                    level,
                                                    animal.body(),
                                                    animal.genome(),
                                                    animal.place()))
                                    .toList());
            this.context.waitFor(
                    client ->
                            ids.stream()
                                    .allMatch(id -> client.level.getEntity(id) instanceof Dinosaur),
                    TIMEOUT_TICKS);
            Set<UUID> ordered = new LinkedHashSet<>(ids);
            require(ordered.size() == animals.size(), "Two animals have one id");
            return ordered;
        }

        private void standAt(Vec3 eye, Vec3 target) {
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            this.scene.eggs.input.stand(eye.subtract(0, eyeHeight, 0), target);
            this.scene.eggs.world.getConnection().waitForChunksRender();
        }

        private static List<Animal> crowd(int first, int count, boolean isEdited) {
            return numbered(
                    first,
                    count,
                    number ->
                            gallimimus(
                                    number,
                                    OVER_CEILING + WALK_IN,
                                    isEdited,
                                    new Vec3(
                                            CROWD_MIDDLE.x
                                                    + (number % CROWD_COLUMNS
                                                                    - (CROWD_COLUMNS - 1) / 2.0)
                                                            * CROWD_COLUMN_BLOCKS,
                                            EggScene.FLOOR_Y,
                                            CROWD_NORTH
                                                    + number / CROWD_COLUMNS * CROWD_ROW_BLOCKS)));
        }

        /** A group of 8 rows and 5 columns beside the camera of the two groups. */
        private static List<Animal> group(int first, int side) {
            return numbered(
                    first,
                    GROUP,
                    number ->
                            gallimimus(
                                    number,
                                    2 * GROUP,
                                    false,
                                    new Vec3(
                                            GROUPS_EYE.x + side * (15 + number % 5 * 4.5),
                                            EggScene.FLOOR_Y,
                                            GROUPS_EYE.z + ((number - first) / 5 - 3.5) * 2.5)));
        }

        private static List<Animal> numbered(int first, int count, IntFunction<Animal> maker) {
            return IntStream.range(first, first + count).mapToObj(maker).toList();
        }

        private static Animal gallimimus(int number, int of, boolean isEdited, Vec3 place) {
            Gender sex = number % 2 == 0 ? Gender.FEMALE : Gender.MALE;
            DinoData genome =
                    coloured(Body.GALLIMIMUS, sex, number, of)
                            .withVariation(rolled(Optional.empty(), isEdited));
            return new Animal(Body.GALLIMIMUS, genome, place);
        }

        /** Returns a genome with a colour on each layer: no two numbers have one on the base. */
        private static DinoData coloured(Body body, Gender sex, int number, int of) {
            Map<String, LayerColour> colours = new LinkedHashMap<>();
            for (String layer : HerdCostCases.colourLayers(body, sex)) {
                double hue = Mth.frac((double) number / of + colours.size() * GOLDEN_STEP);
                colours.put(
                        layer, LayerColour.of(Mth.hsvToRgb((float) hue, SATURATION, BRIGHTNESS)));
            }
            return HerdCostCases.genome(body, sex, colours);
        }

        /** What a hatch rolled: maybe horns, and whether a player had coloured the egg. */
        private static CloneVariation rolled(Optional<RolledHorns> horns, boolean isEdited) {
            CloneVariation none = CloneVariation.EMPTY;
            return new CloneVariation(
                    none.statFactors(),
                    none.sizeFactor(),
                    none.gender(),
                    none.riskBehaviour(),
                    none.randomGenePercents(),
                    none.layerColours(),
                    horns,
                    false,
                    isEdited,
                    none.pigmentLook());
        }
    }

    /** Asks something of a frame. */
    @FunctionalInterface
    private interface SeenCheck {
        boolean test(Seen seen);
    }

    /**
     * An animal to add: an adult that stands side-on.
     *
     * @param body its species
     * @param genome its genome
     * @param place where it stands
     */
    private record Animal(Body body, DinoData genome, Vec3 place) {}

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

    /** Returns the skin of the animal in the Edit preview of this frame, or null for none. */
    private static @Nullable BakeKey previewKey(Minecraft client) {
        List<GuiEntityGroupRenderState> groups = new ArrayList<>();
        client.gameRenderer
                .gameRenderState()
                .guiRenderState
                .forEachPictureInPicture(state -> {
                    if (state instanceof GuiEntityGroupRenderState group) {
                        groups.add(group);
                    }
                });
        if (groups.isEmpty()
                || !(groups.getLast().entities().getFirst().renderState()
                        instanceof LivingEntityRenderState animal)) {
            return null;
        }
        Identifier texture = animal.getGeckolibData(DinosaurRenderer.TEXTURE);
        return texture == null ? null : SkinBaker.get().keyOf(texture);
    }

    /**
     * Moves the colour once round the wheel, one step after each frame, and looks in the next frame
     * whether the preview has it. Client thread only.
     */
    private static final class Drag {
        private static final double HOW_FAR_OUT = 0.8;
        private static final MouseButtonInfo LEFT = new MouseButtonInfo(0, 0);

        private final SkinWatch watch;
        private final Set<String> wrong = new TreeSet<>();
        private int right;
        private int steps;
        private int wanted;

        private Drag(SkinWatch watch) {
            this.watch = watch;
        }

        void step(Minecraft client, long number) {
            Seen seen = this.watch.look(client, number);
            if (this.steps > 0) {
                checkPreview(client);
                if (seen.uploads() != 1) {
                    this.wrong.add("a frame with " + seen.uploads() + " skins");
                }
                // The preview takes the one skin of each of these frames.
                if (seen.drawn() != GROUP || !seen.own().isEmpty()) {
                    this.wrong.add("the herd has " + seen);
                }
            }
            if (this.steps < DRAGGED_FRAMES) {
                if (this.steps == 0) {
                    Run.forgetNow(Body.GALLIMIMUS);
                }
                move(client);
            }
            this.steps++;
        }

        private void checkPreview(Minecraft client) {
            BakeKey key = previewKey(client);
            int shown = key == null ? LayerTint.NONE : key.layers().getFirst().packedColour();
            if (shown == this.wanted) {
                this.right++;
            } else {
                this.wrong.add("the preview shows another colour than the wheel");
            }
        }

        private void move(Minecraft client) {
            ColourWheel wheel = Playtest.widgets(client, ColourWheel.class).getFirst();
            double angle = 2 * Math.PI * this.steps / DRAGGED_FRAMES;
            double radius = wheel.getWidth() / 2.0 * HOW_FAR_OUT;
            MouseButtonEvent mouse =
                    new MouseButtonEvent(
                            wheel.getX() + wheel.getWidth() / 2.0 + Math.cos(angle) * radius,
                            wheel.getY() + wheel.getHeight() / 2.0 - Math.sin(angle) * radius,
                            LEFT);
            if (this.steps == 0) {
                require(wheel.mouseClicked(mouse, false), "The wheel took no click");
            } else {
                require(wheel.mouseDragged(mouse, 0, 0), "The wheel took no drag");
            }
            this.wanted = wanted(client, wheel);
        }

        /** The colour of the wheel and the strip, as a skin has it. */
        private static int wanted(Minecraft client, ColourWheel wheel) {
            var strip = Playtest.widgets(client, BrightnessStrip.class).getFirst();
            int rgb =
                    Mth.hsvToRgb(
                                    (float) wheel.hue(),
                                    (float) wheel.saturation(),
                                    (float) strip.brightness())
                            & LayerColour.MAX_RGB;
            BakeKey key = previewKey(client);
            require(key != null, "The Edit preview draws no finished skin");
            boolean isMale = key.layers().getFirst().texture().getPath().contains("/male/");
            var species = Dinosaur.speciesProjection(Body.BRACHIOSAURUS.type());
            return LayerTint.pack(
                    LayerColour.of(rgb),
                    species.medianOf(
                            VariantLayer.ownSet(BASE), isMale ? Gender.MALE : Gender.FEMALE),
                    true);
        }

        void end(Minecraft client) {
            ColourWheel wheel = Playtest.widgets(client, ColourWheel.class).getFirst();
            wheel.onRelease(new MouseButtonEvent(wheel.getX(), wheel.getY(), LEFT));
        }
    }
}
