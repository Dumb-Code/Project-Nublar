package net.dumbcode.projectnublar.client.model;

import static net.dumbcode.projectnublar.client.model.PigmentRig.RAPTOR;
import static net.dumbcode.projectnublar.client.model.PigmentRig.albino;
import static net.dumbcode.projectnublar.client.model.PigmentRig.animal;
import static net.dumbcode.projectnublar.client.model.PigmentRig.layer;
import static net.dumbcode.projectnublar.client.model.PigmentRig.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoPattern;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What the animals wear while every place for a skin with colours has one that is in view. */
class FullSkinCacheTest {
    /** The graphics card can draw a slot for this many frames after an animal drew it. */
    private static final int KEPT_FRAMES = 20;

    private final PigmentRig rig = new PigmentRig();
    private final BakerRig bakes = this.rig.bakes;

    /** The frame in which each texture was drawn last. */
    private final Map<Identifier, Integer> lastDrawn = new HashMap<>();

    private SkinLooks.Source source;
    private int frame;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void readTheFiles() {
        RenderNotices.clear();
        this.source = this.rig.source();
    }

    @AfterEach
    void forgetTheFiles() {
        RenderNotices.clear();
        SkinFiles.install(Map.of());
    }

    /**
     * Draws animals in some frames, and checks that no slot gets another skin while it can still be
     * drawn.
     *
     * @return what the first one wore in each frame, where null is its bare base file
     */
    private List<BakeKey> draw(int frames, List<DrawnSkin> states, List<SkinLooks.Animal> animals) {
        List<BakeKey> first = new ArrayList<>();
        for (int i = 0; i < frames; i++) {
            this.frame++;
            int uploads = this.bakes.uploads.size();
            List<Identifier> drawn = new ArrayList<>();
            this.bakes.frame(() -> {
                for (int number = 0; number < animals.size(); number++) {
                    DrawnSkin state = states.get(number);
                    DrawnSkin.Look look = SkinLooks.lookOf(state, animals.get(number), this.source);
                    drawn.add(SkinLooks.textureOf(state, look, this.bakes.baker, FrameCount.now()));
                }
                if (!drawn.isEmpty()) {
                    first.add(this.bakes.baker.keyOf(drawn.getFirst()));
                }
            });
            drawn.forEach(texture -> this.lastDrawn.put(texture, this.frame));
            for (var upload : this.bakes.uploads.subList(uploads, this.bakes.uploads.size())) {
                Integer last = this.lastDrawn.get(upload.texture());
                assertTrue(
                        last == null || this.frame - last >= KEPT_FRAMES,
                        upload.texture() + " can still be drawn");
            }
            this.bakes.background.runAll();
        }
        return first;
    }

    /** One animal goes from one look to the other and back in a cache with one place. */
    private void assertEachChangeShows(SkinLooks.Animal before, SkinLooks.Animal after) {
        this.bakes.baker.sizes(1, 1);
        DrawnSkin state = new DrawnSkin();
        BakeKey worn = this.rig.lookOf(before).own().key();
        assertEquals(worn, draw(40, List.of(state), List.of(before)).getLast());

        for (SkinLooks.Animal animal : List.of(after, before, after)) {
            DrawnSkin.Look look = this.rig.lookOf(animal);
            Set<BakeKey> itsOwn = new HashSet<>(Set.of(worn, look.own().key()));
            look.standIns().forEach(standIn -> itsOwn.add(standIn.key()));

            List<BakeKey> drawn = draw(40, List.of(state), List.of(animal));

            assertTrue(itsOwn.containsAll(drawn), "no other skin and no bare file");
            assertEquals(worn, drawn.getFirst(), "the frame of the change");
            worn = look.own().key();
            assertEquals(worn, drawn.getLast());
            assertNull(state.waitingFor());
            assertFalse(state.isStandIn());
            int uploads = this.bakes.uploads.size();
            draw(40, List.of(state), List.of(animal));
            assertEquals(uploads, this.bakes.uploads.size(), "frames with no change");
        }
    }

    @Test
    void anAlbinoShutsAndOpensItsEyes() {
        DinoData rare = albino(animal(Gender.MALE, ""));
        assertEachChangeShows(of(RAPTOR, rare, 0), of(RAPTOR, rare, 0).rests(true));
    }

    @Test
    void aVitiligoSpreads() {
        DinoData spotted =
                VitiligoRoll.with(
                        animal(Gender.FEMALE, ""),
                        new Vitiligo(VitiligoPattern.FACE_FIRST, 0, 5, 0.5, 1_600, 1));
        assertEachChangeShows(
                of(RAPTOR, spotted, 0).vitiligoStep(3), of(RAPTOR, spotted, 0).vitiligoStep(4));
    }

    @Test
    void theCarcassOfAnAlbinoDecays() {
        DinoData rare = albino(animal(Gender.MALE, ""));
        assertEachChangeShows(of(RAPTOR, rare, 1), of(RAPTOR, rare, 2));
    }

    /** A back in a colour of its own, which the player chose or the hatch rolled. */
    private static SkinLooks.Animal withBack(int rgb, boolean edited) {
        var variation =
                new CloneVariation(
                        Map.of(),
                        1,
                        Optional.of(Gender.MALE),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of(layer("", "back"), LayerColour.of(rgb)),
                        Optional.empty(),
                        false,
                        edited,
                        PigmentLook.NONE);
        return of(RAPTOR, animal(Gender.MALE, "").withVariation(variation), 0);
    }

    /** One of 100 colours that the bake keeps apart. */
    private static int colour(int number, int blue) {
        return 20 + number % 10 * 22 << 16 | 20 + number / 10 * 22 << 8 | blue;
    }

    /** The herd that was there first has 32 natural looks, and then 100 edited ones walk in. */
    @Test
    void everyEditedAnimalInViewGetsItsSkinAndTheNaturalOnesGiveWay() {
        List<DrawnSkin> states = new ArrayList<>();
        List<SkinLooks.Animal> herd = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            states.add(new DrawnSkin());
            herd.add(withBack(colour(i, 0x40), false));
        }
        draw(60, states, herd);
        assertEquals(32, wearersOfTheirOwn(states), "the natural herd alone");

        for (int i = 0; i < 100; i++) {
            states.add(new DrawnSkin());
            herd.add(withBack(colour(i, 0xC0), true));
        }
        Set<BakeKey> looks = new HashSet<>();
        herd.forEach(animal -> looks.add(this.rig.lookOf(animal).own().key()));
        assertEquals(132, looks.size());
        draw(160, states, herd);

        assertEquals(100, wearersOfTheirOwn(states.subList(32, 132)));
        assertEquals(28, wearersOfTheirOwn(states.subList(0, 32)));
        List<DrawnSkin> without = states.stream().filter(DrawnSkin::isStandIn).toList();
        assertEquals(4, without.size(), "a natural one that gave way wears its whole set");

        int uploads = this.bakes.uploads.size();
        draw(60, states, herd);
        assertEquals(uploads, this.bakes.uploads.size(), "frames with no change");
        assertEquals(without, states.stream().filter(DrawnSkin::isStandIn).toList());

        draw(60, states.subList(0, 32), herd.subList(0, 32));
        assertEquals(32, wearersOfTheirOwn(states.subList(0, 32)), "the edited ones are gone");
    }

    private static long wearersOfTheirOwn(List<DrawnSkin> states) {
        return states.stream()
                .filter(state -> state.waitingFor() == null && !state.isStandIn())
                .count();
    }
}
