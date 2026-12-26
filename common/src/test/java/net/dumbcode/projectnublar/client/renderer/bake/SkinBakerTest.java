package net.dumbcode.projectnublar.client.renderer.bake;

import static net.dumbcode.projectnublar.client.renderer.bake.BakerRig.baseFile;
import static net.dumbcode.projectnublar.client.renderer.bake.BakerRig.key;
import static net.dumbcode.projectnublar.client.renderer.bake.BakerRig.painted;
import static net.dumbcode.projectnublar.client.renderer.bake.BakerRig.piebald;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.textures.GpuTexture;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.client.model.ReloadRig;
import net.dumbcode.projectnublar.client.model.SkinFiles;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig.Upload;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * When a skin is made and what an animal draws until then. The frames, the graphics card, the other
 * threads, the server and the resource packs are moved by hand.
 */
class SkinBakerTest {
    private static final int RED = 0xAA0000;
    private static final int GREEN = 0x00AA00;
    private static final int BLUE = 0x0000AA;
    private static final int TEXELS = BakerRig.SIDE * BakerRig.SIDE;

    private final BakerRig rig = new BakerRig();
    private final SkinBaker baker = this.rig.baker;
    private final DrawnSkin animal = new DrawnSkin();

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void forgetTheNotices() {
        RenderNotices.clear();
    }

    private static Identifier slot(int number) {
        return Identifier.fromNamespaceAndPath("projectnublar", "dino_bake/slot_" + number);
    }

    /** The layer files as the baker has them, laid as they are painted. */
    private Supplier<List<LayerCompositor.Source>> painting(BakeKey key) {
        LayerSources sources = this.baker.sources();
        return () ->
                key.layers().stream()
                        .map(layer -> sources.get(layer.texture()))
                        .map(texels -> new LayerCompositor.Half(texels, (argb, _) -> argb, 1, null))
                        .map(half -> new LayerCompositor.Source(half, null, null))
                        .toList();
    }

    private Identifier askPainted(BakeKey key) {
        return this.baker.skinOf(this.animal, key, Room.PLAIN, painting(key));
    }

    @Test
    void oneHundredRequestsInOneFrameMakeOneBake() {
        this.rig.withFilesOf("rex");

        this.rig.frame(() -> {
            for (int colour = 1; colour <= 100; colour++) {
                assertNull(this.rig.ask(key("rex", colour), Room.PLAIN));
            }
            assertEquals(List.of(), this.rig.uploads, "nothing is baked while a frame is prepared");
        });

        assertEquals(List.of(new Upload(slot(0), 0xFF000001, TEXELS)), this.rig.uploads);
        assertEquals(1, this.baker.bakesMade());
        this.rig.frame(() -> {
            assertEquals(slot(0), this.rig.ask(this.animal, key("rex", 1), Room.PLAIN));
            assertNull(this.rig.ask(key("rex", 2), Room.PLAIN));
        });
        assertEquals(key("rex", 1), this.animal.key(), "the animal remembers what it draws");
        assertEquals(2, this.baker.bakesMade());
    }

    @Test
    void aWorldRequestAndALaterPreviewRequestInOneFrameMakeOneBakeAndThePreviewIsIt() {
        this.rig.withFilesOf("rex");
        List<Identifier> preview = new ArrayList<>();

        this.rig.frame(() -> {
            this.rig.ask(key("rex", RED), Room.PRIORITY);
            preview.add(this.rig.ask(key("rex", BLUE), Room.PREVIEW));
        });

        assertEquals(
                List.of(new Upload(preview.getFirst(), 0xFF000000 | BLUE, TEXELS)),
                this.rig.uploads);
        this.rig.frame(() -> this.rig.ask(key("rex", RED), Room.PRIORITY));
        assertEquals(0xFF000000 | RED, this.rig.uploads.getLast().colour());
        assertEquals(2, this.rig.uploads.size());
    }

    /** The renderer leaves out sides of an animal only when it knows that its skin has no hole. */
    @Test
    void aSkinOfTheWorldKnowsItsHolesUntilItIsForgottenAndAPreviewDoesNot() {
        this.rig.withFilesOf("rex");
        Identifier world = this.rig.bake(this.animal, key("rex", RED), Room.PLAIN);
        List<Identifier> preview = new ArrayList<>();
        this.rig.frame(() -> preview.add(this.rig.ask(key("rex", BLUE), Room.PREVIEW)));

        assertNull(this.baker.holesOf(preview.getFirst()));
        assertNull(this.baker.holesOf(BakerRig.baseFile("rex")), "a file and no skin");
        SkinHoles holes = this.baker.holesOf(world);
        List<Boolean> anyHole = new ArrayList<>();
        SkinHoles.Model model =
                clear -> {
                    anyHole.add(clear.anyIn(0, 0, 1, 1));
                    return new BitSet();
                };
        assertSame(holes.solidSidesOf(model), holes.solidSidesOf(model));
        assertEquals(List.of(false), anyHole, "the model is asked once");
        assertNull(holes.solidSidesOf(_ -> new BitSet()), "the texels are gone by now");

        this.baker.clear();
        assertNull(this.baker.holesOf(world));
    }

    @Test
    void theNewestPreviewKeyGetsThePreviewSlotInItsOwnFrame() {
        this.rig.withFilesOf("rex");
        Set<Identifier> names = new HashSet<>();

        for (int colour = 1; colour <= 50; colour++) {
            BakeKey older = key("rex", 1000 + colour);
            BakeKey newest = key("rex", colour);
            this.rig.frame(() -> {
                this.rig.ask(this.animal, older, Room.PREVIEW);
                names.add(this.rig.ask(this.animal, newest, Room.PREVIEW));
            });
            assertEquals(1, names.size(), "one name for every preview");
            Identifier name = names.iterator().next();
            assertEquals(new Upload(name, 0xFF000000 | colour, TEXELS), this.rig.uploads.getLast());
            assertEquals(newest, this.baker.keyOf(name));
        }
        assertEquals(50, this.rig.uploads.size());
        assertEquals(slot(144), names.iterator().next(), "after 128 and 16 other slots");
    }

    @Test
    void aPanoramaExtractionMovesNoFrameAndRunsNoJob() throws IOException {
        String call =
                "Lnet/minecraft/client/renderer/GameRenderer;"
                        + "extract(Lnet/minecraft/client/DeltaTracker;Z)V";
        assertEquals(List.of("renderFrame(Z)V", "grabPanoramixScreenshot"), callersOf(call));

        String at = "@Inject(method=\"renderFrame(Z)V\",at=@At(value=\"INVOKE\",target=\"" + call;
        String head = "(booleanadvanceGameTime,CallbackInfocallback)";
        for (String loader : List.of("fabric", "neoforge")) {
            Path main = RepositoryFiles.resolve(Path.of(loader, "src", "main"));
            String mixin =
                    Files.readString(
                                    main.resolve(
                                            "java/net/dumbcode/projectnublar/mixin/"
                                                    + "MinecraftMixin.java"))
                            .replaceAll("\\s+", "")
                            .replace("\"+\"", "");
            assertEquals(2, mixin.split("@Inject", -1).length - 1, loader);
            assertTrue(
                    mixin.contains(
                            at
                                    + "\"))privatevoidprojectnublar$startFrame"
                                    + head
                                    + "{FrameCount.next();SkinReload.beforeFrame();}"),
                    loader);
            assertTrue(
                    mixin.contains(
                            at
                                    + "\",shift=At.Shift.AFTER))privatevoid"
                                    + "projectnublar$makeOneSkin"
                                    + head
                                    + "{SkinBaker.get().runJob();}"),
                    loader);
            String config =
                    Files.readString(
                            main.resolve("resources/projectnublar." + loader + ".mixins.json"));
            assertTrue(
                    config.substring(config.indexOf("\"client\"")).contains("\"MinecraftMixin\""),
                    loader);
            // Nothing else of the loader moves the frame or bakes.
            assertEquals(1, filesWith(main, "FrameCount.next()"), loader);
            assertEquals(1, filesWith(main, ".runJob()"), loader);
        }
    }

    /** The methods of the game's client class that make a call, in the order of the class file. */
    private static List<String> callersOf(String call) throws IOException {
        byte[] bytes;
        try (InputStream stream = Minecraft.class.getResourceAsStream("Minecraft.class")) {
            bytes = stream.readAllBytes();
        }
        List<String> callers = new ArrayList<>();
        for (MethodModel method : ClassFile.of().parse(bytes).methods()) {
            long calls =
                    method.code().stream()
                            .flatMap(code -> code.elementStream())
                            .filter(InvokeInstruction.class::isInstance)
                            .map(InvokeInstruction.class::cast)
                            .filter(invoke ->
                                    call.equals(
                                            "L"
                                                    + invoke.owner().asInternalName()
                                                    + ";"
                                                    + invoke.name().stringValue()
                                                    + invoke.type().stringValue()))
                            .count();
            for (long i = 0; i < calls; i++) {
                String name = method.methodName().stringValue();
                callers.add(
                        name.equals("renderFrame")
                                ? name + method.methodType().stringValue()
                                : name);
            }
        }
        return callers;
    }

    /** Counts the files of the mod with a text. The client scenes are no part of the mod. */
    private static long filesWith(Path folder, String text) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(file -> file.toString().endsWith(".java"))
                    .filter(file -> !file.toString().contains("clientgametest"))
                    .filter(file -> {
                        try {
                            return Files.readString(file).contains(text);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    })
                    .count();
        }
    }

    @Test
    void aSnapshotThatChangesOneSpeciesKeepsTheSkinsOfTheOthers() {
        ReloadRig client = new ReloadRig(this.baker);
        client.send(ReloadRig.species("rex", 1), ReloadRig.species("raptor", 1));
        client.startFrameAndRead();
        DrawnSkin raptor = new DrawnSkin();
        Identifier rexSlot = this.rig.bake(this.animal, key("rex", RED), Room.PLAIN);
        Identifier raptorSlot = this.rig.bake(raptor, key("raptor", GREEN), Room.PLAIN);
        int read = client.read.size();

        client.send(ReloadRig.species("rex", 2), ReloadRig.species("raptor", 1));
        client.startFrame();

        assertNull(this.baker.keyOf(rexSlot));
        assertEquals(key("raptor", GREEN), this.baker.keyOf(raptorSlot));
        this.rig.frame(() -> {
            assertNull(this.rig.ask(this.animal, key("rex", RED), Room.PLAIN));
            assertEquals(raptorSlot, this.rig.ask(raptor, key("raptor", GREEN), Room.PLAIN));
        });
        assertEquals(3, this.baker.bakesMade(), "only the changed species bakes again");
        assertEquals(key("rex", RED), this.baker.keyOf(rexSlot));
        assertEquals(0, client.background.waiting(), "every file is here already");
        assertEquals(read, client.read.size());

        // The palettes stay, and the skin sets of the other species change.
        client.send(ReloadRig.species("rex", 2), ReloadRig.species("raptor", 3, 1));
        client.startFrame();
        assertEquals(key("rex", RED), this.baker.keyOf(rexSlot));
        assertNull(this.baker.keyOf(raptorSlot));
    }

    @Test
    void aResourceReloadClearsEverySkin() {
        ReloadRig client = new ReloadRig(this.baker);
        client.send(ReloadRig.species("rex", 1));
        client.startFrameAndRead();
        this.rig.frame(() -> askPainted(key("rex", RED)));
        assertEquals(new Upload(slot(0), 0xFF101010, TEXELS), this.rig.uploads.getLast());
        assertEquals(Set.of(slot(0)), this.rig.textures);
        RenderNotices.once(RenderNotices.Reason.MISSING_BONE, "rex: jaw");

        client.packColour = 0x303030;
        client.reloadPacks();

        assertEquals(Set.of(), this.rig.textures);
        assertNull(this.baker.keyOf(slot(0)));
        client.startFrame();
        this.rig.frame(() -> assertNull(askPainted(key("rex", RED))));
        assertEquals(new Upload(slot(0), 0xFF303030, TEXELS), this.rig.uploads.getLast());
        List<String> lines =
                BakerRig.linesOf(
                        () -> RenderNotices.once(RenderNotices.Reason.MISSING_BONE, "rex: jaw"));
        assertEquals(1, lines.size(), "each notice can come again");
    }

    @Test
    void aJoinAfterTheFirstResourceReloadLoadsTheSourcesOfItsSpecies() {
        ReloadRig client = new ReloadRig(this.baker);
        client.reloadPacks();
        client.startFrame();
        assertEquals(List.of(), client.read, "no species, no file");

        client.send(ReloadRig.species("rex", 1));
        client.startFrame();
        assertTrue(client.background.waiting() > 0);
        assertNull(this.baker.sources().get(baseFile("rex")));
        this.rig.frame(() -> this.rig.ask(key("rex", RED), Room.PLAIN));
        assertEquals(0, this.baker.bakesMade(), "no layer, no skin");

        client.background.runAll();
        assertNull(this.baker.sources().get(baseFile("rex")), "only a frame takes the files");
        client.startFrame();
        assertNotNull(this.baker.sources().get(baseFile("rex")));
        this.rig.frame(() -> this.rig.ask(key("rex", RED), Room.PLAIN));
        assertEquals(1, this.baker.bakesMade());
    }

    @Test
    void aDecodeOfAnOlderSnapshotIsDropped() {
        ReloadRig client = new ReloadRig(this.baker);
        client.send(ReloadRig.species("rex", 1));
        client.startFrame();
        int older = client.background.waiting();

        // The same species in a newer snapshot: its own read runs later.
        client.send(ReloadRig.species("rex", 2));
        client.startFrame();
        client.background.run(older);
        client.startFrame();
        assertNull(this.baker.sources().get(baseFile("rex")));

        client.packColour = 0x303030;
        client.background.runAll();
        client.startFrame();
        assertEquals(0xFF303030, this.baker.sources().get(baseFile("rex")).argb(0));
    }

    @Test
    void aDecodeThatAResourceReloadOvertakesIsDropped() {
        ReloadRig client = new ReloadRig(this.baker);
        client.send(ReloadRig.species("rex", 1));
        client.startFrame();

        HandExecutor tasks = new HandExecutor();
        var reload = client.startReload(tasks);
        client.background.runAll();
        client.startFrame();
        assertNull(this.baker.sources().get(baseFile("rex")), "a file of the old packs");

        client.packColour = 0x303030;
        tasks.runAll();
        reload.join();
        client.startFrame();
        assertEquals(0xFF303030, this.baker.sources().get(baseFile("rex")).argb(0));
    }

    @Test
    void aJoinDuringAResourceReloadStillGetsItsSpecies() {
        ReloadRig client = new ReloadRig(this.baker);
        HandExecutor tasks = new HandExecutor();
        var reload = client.startReload(tasks);
        client.send(ReloadRig.species("rex", 1));
        client.startFrame();
        tasks.runAll();
        reload.join();

        client.startFrameAndRead();

        assertNotNull(this.baker.sources().get(baseFile("rex")));
    }

    @Test
    void aDisconnectDuringADecodeDropsItsResultAndFreesTheSlotsOnTheRenderThread() {
        ReloadRig client = new ReloadRig(this.baker);
        client.send(ReloadRig.species("rex", 1));
        client.startFrameAndRead();
        this.rig.bake(this.animal, key("rex", RED), Room.PLAIN);
        client.send(ReloadRig.species("rex", 1), ReloadRig.species("raptor", 1));
        client.startFrame();
        assertTrue(client.background.waiting() > 0);
        this.rig.releasedOn.clear();

        client.leaveOnANetworkThread();
        assertEquals(Set.of(slot(0)), this.rig.textures, "the network thread frees nothing");
        client.renderThread.runAll();

        assertEquals(Set.of(), this.rig.textures);
        assertEquals(List.of(Thread.currentThread()), this.rig.releasedOn);
        assertNull(this.baker.sources().get(baseFile("rex")));
        client.background.runAll();
        client.startFrame();
        assertNull(this.baker.sources().get(baseFile("raptor")));
        assertNull(this.baker.skinBefore(this.animal, key("rex", RED).model()));
    }

    @Test
    void aDisconnectWhoseCleanupIsLostIsSeenInTheNextFrame() {
        ReloadRig client = new ReloadRig(this.baker);
        client.send(ReloadRig.species("rex", 1));
        client.startFrameAndRead();
        this.rig.bake(this.animal, key("rex", RED), Room.PLAIN);

        // The client drops the tasks that wait for the render thread when it disconnects.
        client.leaveOnANetworkThread();
        client.startFrame();

        assertEquals(Set.of(), this.rig.textures);
        assertNull(this.baker.sources().get(baseFile("rex")));
    }

    @Test
    void aChangeOfTheLevelFreesTheSlotsAndKeepsTheLayers() {
        ReloadRig client = new ReloadRig(this.baker);
        client.send(ReloadRig.species("rex", 1));
        client.startFrameAndRead();
        this.rig.bake(this.animal, key("rex", RED), Room.PLAIN);
        client.forgottenMasks.clear();

        client.leaveLevel();

        assertEquals(Set.of(), this.rig.textures);
        assertEquals(List.of(ReloadRig.ALL_MASKS), client.forgottenMasks, "the masks go too");
        assertNotNull(this.baker.sources().get(baseFile("rex")));
    }

    @Test
    void aSlotWhoseKeyChangedGivesNoTexture() {
        this.rig.withFilesOf("rex");
        this.baker.sizes(1, 1);
        Identifier name = this.rig.bake(this.animal, key("rex", RED), Room.PLAIN);
        assertEquals(name, this.baker.skinBefore(this.animal, key("rex", RED).model()));
        assertNull(this.baker.skinBefore(this.animal, key("raptor", RED).model()), "other model");
        this.rig.emptyFrames(30);

        assertEquals(name, this.rig.bake(new DrawnSkin(), key("rex", BLUE), Room.PLAIN));

        assertNull(this.baker.skinBefore(this.animal, key("rex", RED).model()));
        assertNull(this.rig.ask(this.animal, key("rex", RED), Room.PLAIN));
        assertEquals(key("rex", BLUE), this.baker.keyOf(name));
        assertEquals(1, this.baker.evictions());
        this.baker.sizes(2, 2);
        assertNull(this.baker.keyOf(name), "another size starts with no skin");
        assertEquals(1, this.baker.evictions(), "the count goes on");
    }

    @Test
    void aLookWithAPatchBakesInTheBackgroundAndUploadsInALaterFrame() {
        this.rig.withFilesOf("rex");
        Identifier before = this.rig.bake(this.animal, key("rex", RED), Room.PRIORITY);
        BakeKey spread = piebald("rex", BLUE);
        Runnable requests =
                () -> {
                    assertNull(this.rig.ask(this.animal, spread, Room.PRIORITY));
                    assertEquals(before, this.baker.skinBefore(this.animal, spread.model()));
                    this.rig.ask(key("rex", GREEN), Room.PLAIN);
                    this.rig.ask(key("rex", GREEN + 1), Room.PLAIN);
                };

        this.rig.frame(requests);
        assertEquals(1, this.rig.background.waiting(), "the job of the frame starts the look");
        assertEquals(1, this.rig.uploads.size());
        this.rig.frame(requests);
        assertEquals(0xFF000000 | GREEN, this.rig.uploads.getLast().colour(), "others go on");
        assertEquals(1, this.rig.background.waiting(), "it starts one time");

        this.rig.background.runAll();
        assertEquals(2, this.rig.uploads.size(), "another thread uploads nothing");
        this.rig.frame(requests);

        assertEquals(3, this.rig.uploads.size(), "one upload in the frame, also with it");
        assertEquals(0xFF000000 | BLUE, this.rig.uploads.getLast().colour());
        Identifier now = this.rig.ask(this.animal, spread, Room.PRIORITY);
        assertEquals(this.rig.uploads.getLast().texture(), now);
        assertNotEquals(before, now);
        assertEquals(spread, this.baker.keyOf(now));
    }

    @Test
    void aLookWithAPatchIsLaidOnceAndOnlyOnTheOtherThread() {
        this.rig.withFilesOf("rex");
        BakeKey first = piebald("rex", BLUE);
        BakeKey second = piebald("rex", GREEN);
        List<BakeKey> laid = new ArrayList<>();
        Runnable requests =
                () ->
                        List.of(first, second)
                                .forEach(key ->
                                        this.baker.skinOf(
                                                new DrawnSkin(),
                                                key,
                                                Room.PRIORITY,
                                                () -> {
                                                    laid.add(key);
                                                    return BakerRig.layersOf(key).get();
                                                }));

        this.rig.frame(requests);
        this.rig.frame(requests);
        assertEquals(List.of(), laid, "the frames lay nothing");
        assertEquals(1, this.rig.background.waiting(), "one look at a time");
        this.rig.background.runAll();
        this.rig.frame(requests);
        assertEquals(List.of(first), laid);
        assertEquals(1, this.baker.bakesMade());

        this.rig.frame(requests);
        assertEquals(1, this.rig.background.waiting(), "then the next one");
        this.rig.background.runAll();
        this.rig.frame(requests);
        assertEquals(List.of(first, second), laid);
        assertEquals(2, this.baker.bakesMade());
    }

    @Test
    void aPreviewWithAPatchKeepsThePictureOfBeforeUntilItIsReady() {
        this.rig.withFilesOf("rex");
        BakeKey plain = key("rex", RED);
        BakeKey patched = piebald("rex", BLUE);
        this.rig.frame(() ->
                assertNull(this.rig.ask(this.animal, patched, Room.PREVIEW), "no picture before"));
        this.rig.frame(() -> assertNotNull(this.rig.ask(this.animal, plain, Room.PREVIEW)));
        Identifier name = this.rig.uploads.getLast().texture();
        this.rig.background.runAll();
        this.rig.frame(() -> this.rig.ask(this.animal, plain, Room.PREVIEW));
        assertEquals(1, this.rig.uploads.size(), "the replaced preview is dropped");

        Runnable request =
                () -> assertEquals(name, this.rig.ask(this.animal, patched, Room.PREVIEW));
        this.rig.frame(request);
        this.rig.frame(request);
        assertEquals(plain, this.baker.keyOf(name), "the picture of before");
        assertEquals(1, this.rig.uploads.size());

        this.rig.background.runAll();
        this.rig.frame(request);
        assertEquals(patched, this.baker.keyOf(name));
        assertEquals(new Upload(name, 0xFF000000 | BLUE, TEXELS), this.rig.uploads.getLast());
    }

    @Test
    void aBackgroundBakeOfAForgottenKeyIsDropped() {
        this.rig.withFilesOf("rex");
        BakeKey patched = piebald("rex", BLUE);
        Runnable request = () -> this.rig.ask(patched, Room.PRIORITY);
        List<Runnable> losses =
                List.of(
                        () -> this.baker.forget(patched::equals),
                        this.baker::clear,
                        () -> this.baker.sizes(33, 129),
                        () -> this.rig.emptyFrames(20));

        for (Runnable loss : losses) {
            this.rig.withFilesOf("rex");
            this.rig.frame(request);
            assertEquals(1, this.rig.background.waiting());
            loss.run();
            // Asked for again, but the pixels that come are those of the look that was forgotten.
            this.rig.frame(request);
            this.rig.background.runAll();
            this.rig.frame(request);
            assertEquals(0, this.baker.bakesMade());
            assertEquals(1, this.rig.background.waiting(), "it starts again");
            this.rig.background.runAll();
            this.baker.clear();
            this.rig.emptyFrames(1);
        }
        assertEquals(List.of(), this.rig.uploads);
    }

    @Test
    void theSlotNamesAreAFixedPool() {
        this.rig.withFilesOf("rex");
        this.baker.sizes(4, 8);
        for (int colour = 1; colour <= 60; colour++) {
            BakeKey key = key("rex", colour);
            this.rig.frame(() -> this.rig.ask(key, Room.PLAIN));
            this.rig.frame(() -> this.rig.ask(key, Room.WHOLE_SET));
            this.rig.frame(() -> this.rig.ask(key, Room.UNCOLOURED));
            this.rig.emptyFrames(6);
        }

        assertEquals(180, this.rig.uploads.size());
        Set<Integer> used = new HashSet<>();
        for (Upload upload : this.rig.uploads) {
            String path = upload.texture().getPath();
            assertTrue(path.matches("dino_bake/slot_\\d+"), path);
            used.add(Integer.parseInt(path.substring("dino_bake/slot_".length())));
        }
        assertTrue(used.stream().allMatch(number -> number < 32), "numbers used: " + used);
        SkinSlots slots = new SkinSlots(null);
        assertSame(slots.name(7), slots.name(7), "a render type is kept for each name");
        assertEquals(slot(7), slots.name(7));
        assertEquals(7, slots.indexOf(slot(7)));
        assertNull(this.baker.keyOf(baseFile("rex")));
    }

    @Test
    void aLayerOfAnotherSizeIsSkippedWithOneNotice() {
        Identifier belly = baseFile("rex").withPath(path -> path.replace("base", "belly"));
        Identifier gone = baseFile("rex").withPath(path -> path.replace("base", "gone"));
        var skin =
                new LayerSources.Skin(baseFile("rex"), Set.of(baseFile("rex"), belly, gone), false);
        LayerSources.Reader reader =
                (file, _) -> {
                    if (file.equals(gone)) {
                        throw new IOException("a broken picture");
                    }
                    return painted(0x808080, file.equals(belly) ? 4 : BakerRig.SIDE);
                };

        List<String> lines =
                BakerRig.linesOf(() -> {
                    LayerSources sources = this.baker.sources();
                    sources.add(sources.decodeMissing(List.of(skin), reader, Runnable::run).join());
                    // A second pass finds nothing left to read.
                    sources.add(
                            sources.decodeMissing(
                                            List.of(skin),
                                            (file, _) -> {
                                                throw new AssertionError("read again: " + file);
                                            },
                                            Runnable::run)
                                    .join());
                });

        String notice = "Skin layer of another size than its base: " + belly;
        assertEquals(1, lines.stream().filter(notice::equals).count(), () -> "" + lines);
        assertEquals(
                1,
                lines.stream().filter(("Cannot read the skin layer " + gone)::equals).count(),
                () -> "" + lines);
        assertNull(this.baker.sources().get(belly));
        assertTrue(this.baker.sources().hasAll(List.of(skin)));

        // The animal draws without that layer; one of another pack's size is left out at the bake.
        BakeKey key =
                BakeKey.of(
                        baseFile("rex"),
                        List.of(
                                new BakeLayer(baseFile("rex"), RED, 1, BakeLayer.NO_MOVE),
                                new BakeLayer(belly, 0, 1, BakeLayer.NO_MOVE)),
                        LookPart.PLAIN,
                        0);
        List<LayerCompositor.Source> mixed =
                List.of(
                        BakerRig.source(painted(0, BakerRig.SIDE), 0xFF000000 | RED),
                        BakerRig.source(painted(0, 4), 0xFFFFFFFF));
        List<String> atTheBake =
                BakerRig.linesOf(() ->
                        this.rig.frame(() ->
                                this.baker.skinOf(this.animal, key, Room.PLAIN, () -> mixed)));
        assertEquals(
                List.of("Skin layer of another size than its base: on " + baseFile("rex")),
                atTheBake);
        assertEquals(List.of(new Upload(slot(0), 0xFF000000 | RED, TEXELS)), this.rig.uploads);
    }

    @Test
    void aSkinWithNoReadableBaseIsNeverBaked() {
        var skin = new LayerSources.Skin(baseFile("rex"), Set.of(baseFile("rex")), false);
        LayerSources sources = this.baker.sources();
        sources.replace(
                LayerSources.decode(
                                List.of(skin),
                                BakerRig.readerOf(Set.of(), BakerRig.SIDE),
                                Runnable::run)
                        .join());

        this.rig.frame(() -> assertNull(this.rig.ask(key("rex", RED), Room.PREVIEW)));

        assertEquals(0, this.baker.bakesMade());
        assertTrue(sources.isUnusable(baseFile("rex")));
        assertTrue(sources.hasAll(List.of(skin)), "nothing reads it again before a reload");
    }

    // Base files of a resource pack that cannot be used

    private static final Identifier RAPTOR =
            Identifier.fromNamespaceAndPath("projectnublar", "velociraptor");
    private static final Identifier SORNA_MODEL =
            Identifier.fromNamespaceAndPath("projectnublar", "velociraptor_test");

    private static Identifier raptorFile(String path) {
        return RAPTOR.withPath("textures/entity/velociraptor/" + path + ".png");
    }

    /** The notices of broken skin sets among some lines of the log. */
    private static List<String> brokenSetsIn(List<String> lines) {
        return lines.stream().filter(line -> line.startsWith("Broken skin set")).toList();
    }

    @Test
    void aDamagedBaseOfAVariantGivesItsAnimalsTheBaseSetUntilAReloadRepairsIt() {
        ReloadRig client = new ReloadRig(this.baker);
        Identifier sornaBase = raptorFile("sorna/male/base");
        client.damaged.add(sornaBase);
        client.send(ReloadRig.raptorWithSorna(SORNA_MODEL));

        List<String> lines =
                BakerRig.linesOf(() -> {
                    client.startFrameAndRead();
                    client.startFrameAndRead();
                    // The server sends the species again, and the packs are the same.
                    client.send(
                            ReloadRig.raptorWithSorna(SORNA_MODEL), ReloadRig.species("rex", 1));
                    client.startFrameAndRead();
                });

        SkinFiles.Resolved male = SkinFiles.of(RAPTOR, "sorna", Gender.MALE);
        assertNull(male.model(), "it draws the model of its species");
        assertEquals(raptorFile("male/base"), male.file("base", SORNA_MODEL));
        assertNotNull(this.baker.sources().get(raptorFile("male/base")));
        SkinFiles.Resolved female = SkinFiles.of(RAPTOR, "sorna", Gender.FEMALE);
        assertEquals(SORNA_MODEL, female.model());
        assertEquals(raptorFile("sorna/female/base"), female.file("base", SORNA_MODEL));
        assertEquals(
                List.of(
                        "Broken skin set: projectnublar:velociraptor, sorna set, male:"
                                + " no usable file "
                                + sornaBase),
                brokenSetsIn(lines));
        assertEquals(1, client.read.stream().filter(sornaBase::equals).count());

        client.damaged.clear();
        assertEquals(List.of(), brokenSetsIn(BakerRig.linesOf(client::reloadPacks)));
        client.startFrame();
        assertEquals(SORNA_MODEL, SkinFiles.of(RAPTOR, "sorna", Gender.MALE).model());
        assertNotNull(this.baker.sources().get(sornaBase));
    }

    @Test
    void aDamagedPackFileOverTheBaseSetGivesTheFilesOfTheModUntilAReloadRepairsIt() {
        ReloadRig client = new ReloadRig(this.baker);
        client.damaged.add(raptorFile("female/base"));
        client.send(ReloadRig.species("velociraptor", 1));
        BakeKey female = keyOf(raptorFile("female/base"));

        List<String> lines =
                BakerRig.linesOf(() -> {
                    client.startFrameAndRead();
                    client.startFrameAndRead();
                });
        assertEquals(1, brokenSetsIn(lines).size(), lines.toString());
        this.rig.frame(() -> askPainted(female));
        assertEquals(0xFF202020, this.rig.uploads.getLast().colour(), "the paint of the mod");
        for (String layer : List.of("female/base", "female/stripes")) {
            assertEquals(0xFF202020, this.baker.sources().get(raptorFile(layer)).argb(0), layer);
        }
        assertEquals(
                0xFF101010,
                this.baker.sources().get(raptorFile("male/base")).argb(0),
                "the other sex keeps the paint of the pack");
        assertEquals(0, client.background.waiting());

        // A reload finds the same fault again.
        client.reloadPacks();
        client.startFrameAndRead();
        this.rig.frame(() -> askPainted(female));
        assertEquals(0xFF202020, this.rig.uploads.getLast().colour());

        client.damaged.clear();
        client.reloadPacks();
        client.startFrame();
        this.rig.frame(() -> askPainted(female));
        assertEquals(0xFF101010, this.rig.uploads.getLast().colour(), "the repaired pack");
        assertEquals(3, this.rig.uploads.size());
    }

    private static BakeKey keyOf(Identifier base) {
        return BakeKey.of(
                RAPTOR, List.of(new BakeLayer(base, 0, 1, BakeLayer.NO_MOVE)), LookPart.PLAIN, 0);
    }

    // Looks that cannot be laid

    /** A layer with a fault, on the other thread and on this one. */
    @Test
    void aLookThatCannotBeLaidIsLoggedOnceAndTheNextOneBakes() {
        this.rig.withFilesOf("rex");
        for (BakeKey broken : List.of(piebald("rex", RED), key("rex", RED))) {
            List<BakeKey> laid = new ArrayList<>();
            Supplier<List<LayerCompositor.Source>> fault =
                    () -> {
                        laid.add(broken);
                        throw new IllegalStateException("a fault of the test");
                    };
            BakeKey good = key("rex", broken.look() == LookPart.PLAIN ? GREEN : BLUE);
            int uploads = this.rig.uploads.size();

            List<String> lines =
                    BakerRig.linesOf(() -> {
                        for (int i = 0; i < 30; i++) {
                            this.rig.frame(() ->
                                    assertNull(
                                            this.baker.skinOf(
                                                    this.animal, broken, Room.PRIORITY, fault)));
                            this.rig.background.runAll();
                        }
                    });

            assertEquals(List.of(broken), laid, "it is tried once");
            assertEquals(
                    List.of("Cannot make the dinosaur skin " + broken),
                    lines.stream().filter(line -> line.startsWith("Cannot make")).toList());
            assertEquals(uploads, this.rig.uploads.size());
            assertNull(this.animal.key());
            assertNotNull(this.rig.bake(new DrawnSkin(), good, Room.PRIORITY));
            assertEquals(uploads + 1, this.rig.uploads.size(), "the next look");
        }

        this.baker.clear();
        this.rig.bake(this.animal, key("rex", RED), Room.PRIORITY);
        assertEquals(key("rex", RED), this.animal.key(), "a reload tries again");
    }

    @Test
    void theClientTestsMayCopyASkinBackFromTheGraphicsCard() {
        assertTrue((BakedSkinTexture.USAGE & GpuTexture.USAGE_COPY_SRC) != 0);
    }

    @Test
    void aColourDragOnAPatchedAnimalShowsEachFinishedPictureUntilANewerOneIsThere() {
        this.rig.withFilesOf("rex");
        Identifier name = this.rig.bake(this.animal, key("rex", RED), Room.PREVIEW);
        int uploads = this.rig.uploads.size();
        List<Integer> shown = new ArrayList<>();

        // The colour moves in each frame, and a look takes four frames.
        for (int colour = 1; colour <= 12; colour++) {
            BakeKey dragged = piebald("rex", colour);
            this.rig.frame(
                    () -> assertEquals(name, this.rig.ask(this.animal, dragged, Room.PREVIEW)));
            assertTrue(this.rig.background.waiting() <= 1, "one look at a time");
            if (colour % 4 == 0) {
                this.rig.background.runAll();
            }
            shown.add(this.baker.keyOf(name).layers().getFirst().packedColour());
        }
        assertEquals(List.of(RED, RED, RED, RED, 1, 1, 1, 1, 6, 6, 6, 6), shown);
        assertEquals(uploads + 2, this.rig.uploads.size());

        // The drag rests: the last colour comes.
        BakeKey last = piebald("rex", 12);
        for (int i = 0; i < 4; i++) {
            this.rig.frame(() -> assertEquals(name, this.rig.ask(this.animal, last, Room.PREVIEW)));
            this.rig.background.runAll();
        }
        assertEquals(last, this.baker.keyOf(name));
        assertEquals(last, this.animal.key());
        assertEquals(0xFF00000C, this.rig.uploads.getLast().colour());
    }

    @Test
    void aReplacedPreviewIsDroppedAfterAReloadASnapshotAndALogOut() {
        ReloadRig client = new ReloadRig(this.baker);
        BakeKey older = piebald("rex", RED);
        BakeKey newest = piebald("rex", BLUE);
        List<Runnable> losses =
                List.of(
                        client::reloadPacks,
                        () -> client.send(ReloadRig.species("rex", 7)),
                        () -> {
                            client.leaveOnANetworkThread();
                            client.renderThread.runAll();
                        });

        for (Runnable loss : losses) {
            client.send(ReloadRig.species("rex", 1));
            client.startFrameAndRead();
            this.rig.frame(() -> this.rig.ask(this.animal, older, Room.PREVIEW));
            this.rig.frame(() -> this.rig.ask(this.animal, newest, Room.PREVIEW));
            assertEquals(1, this.rig.background.waiting());

            loss.run();
            client.startFrame();
            this.rig.background.runAll();
            this.rig.frame(() -> assertNull(this.rig.ask(this.animal, newest, Room.PREVIEW)));
            this.rig.emptyFrames(21);
            this.rig.background.runAll();
            this.rig.emptyFrames(1);
        }
        assertEquals(List.of(), this.rig.uploads);
    }

    @Test
    void aReplacedPreviewIsNeverShownOnAnotherAnimal() {
        this.rig.withFilesOf("rex");
        this.rig.frame(() -> this.rig.ask(this.animal, piebald("rex", RED), Room.PREVIEW));
        DrawnSkin other = new DrawnSkin();
        Runnable request =
                () -> assertNull(this.rig.ask(other, piebald("rex", BLUE), Room.PREVIEW));

        this.rig.frame(request);
        this.rig.background.runAll();
        this.rig.frame(request);
        this.rig.frame(request);

        assertNull(other.key());
    }

    @Test
    void aPreviewThatGoesToAnotherModelAndBackKeepsItsPicture() {
        this.rig.withFilesOf("rex", "raptor");
        BakeKey first = key("rex", RED);
        BakeKey back = piebald("rex", GREEN);
        Identifier name = this.rig.bake(this.animal, first, Room.PREVIEW);
        this.rig.frame(() ->
                assertNull(
                        this.rig.ask(this.animal, piebald("raptor", BLUE), Room.PREVIEW),
                        "no picture for this model"));
        this.rig.background.runAll();

        Runnable request = () -> assertEquals(name, this.rig.ask(this.animal, back, Room.PREVIEW));
        this.rig.frame(request);
        assertEquals(first, this.baker.keyOf(name), "no paint of the other model in this frame");
        this.rig.frame(request);
        assertEquals(first, this.baker.keyOf(name));

        this.rig.background.runAll();
        this.rig.frame(request);
        assertEquals(back, this.baker.keyOf(name));
        assertEquals(2, this.rig.uploads.size(), "the look of the other model is never uploaded");
    }

    /**
     * 12 animals walk in and out of view for some hours, in a cache of 3 skins that grows to 8.
     * Whatever texture an animal gets in a frame, that frame draws it with the skin of this animal:
     * no texture that it holds was freed, and none has the skin of another one.
     */
    @Test
    void noAnimalEverDrawsATextureThatWasFreedOrHasAnotherSkin() {
        this.rig.withFilesOf("rex");
        this.baker.sizes(3, 8);
        RandomSource random = RandomSource.create(7);
        DrawnSkin[] animals = new DrawnSkin[12];
        boolean[] isInView = new boolean[animals.length];
        for (int i = 0; i < animals.length; i++) {
            animals[i] = new DrawnSkin();
        }
        Map<Identifier, Integer> colourOf = new HashMap<>();
        int seen = 0;
        int freed = 0;
        for (int i = 0; i < 20_000; i++) {
            Map<Identifier, Integer> drawn = new HashMap<>();
            // Long stays and long absences, so that the cache is over its size with idle skins.
            for (int animal = 0; animal < animals.length; animal++) {
                isInView[animal] ^= random.nextInt(isInView[animal] ? 60 : 300) == 0;
            }
            Set<Identifier> before = Set.copyOf(this.rig.textures);
            this.rig.millis += 500;
            this.rig.frame(() -> {
                for (int animal = 0; animal < animals.length; animal++) {
                    if (isInView[animal]) {
                        BakeKey key = key("rex", animal + 1);
                        Identifier texture = this.rig.ask(animals[animal], key, Room.PRIORITY);
                        if (texture == null) {
                            texture = this.baker.skinBefore(animals[animal], key.model());
                        }
                        if (texture != null) {
                            drawn.put(texture, 0xFF000000 | animal + 1);
                        }
                    }
                }
            });
            this.rig.uploads.forEach(upload -> colourOf.put(upload.texture(), upload.colour()));
            this.rig.uploads.clear();
            for (Map.Entry<Identifier, Integer> texture : drawn.entrySet()) {
                String where = texture.getKey() + " in frame " + i;
                assertTrue(this.rig.textures.contains(texture.getKey()), where);
                assertEquals(texture.getValue(), colourOf.get(texture.getKey()), where);
            }
            seen += drawn.size();
            Set<Identifier> gone = new HashSet<>(before);
            gone.removeAll(this.rig.textures);
            assertTrue(gone.size() <= 1, "freed in one frame: " + gone);
            freed += gone.size();
        }
        assertTrue(seen > 10_000, seen + " drawn skins");
        assertTrue(freed > 50, freed + " freed textures");
    }

    /** An animal that comes back draws nothing of its own until its skin is made again. */
    @Test
    void anAnimalWhoseTextureWasFreedGetsItsSkinAgain() {
        this.rig.withFilesOf("rex");
        this.baker.sizes(1, 2);
        DrawnSkin other = new DrawnSkin();
        this.rig.bake(this.animal, key("rex", RED), Room.PRIORITY);
        this.rig.bake(other, key("rex", BLUE), Room.PRIORITY);
        assertEquals(Set.of(slot(0), slot(1)), this.rig.textures);

        for (int i = 0; i < 100; i++) {
            this.rig.millis += 1_000;
            this.rig.frame(() -> this.rig.ask(other, key("rex", BLUE), Room.PRIORITY));
        }
        assertEquals(Set.of(slot(1)), this.rig.textures, "the texture of the animal is freed");
        assertNull(this.baker.keyOf(slot(0)));

        this.rig.frame(() -> {
            assertNull(this.rig.ask(this.animal, key("rex", RED), Room.PRIORITY));
            assertNull(this.baker.skinBefore(this.animal, key("rex", RED).model()));
        });
        assertEquals(new Upload(slot(0), 0xFF000000 | RED, TEXELS), this.rig.uploads.getLast());
        assertEquals(Set.of(slot(0), slot(1)), this.rig.textures);
    }

    @Test
    void aSlotOfTheOldSizeIsNeverDrawnAgain() {
        this.rig.withFilesOf("rex");
        this.rig.bake(this.animal, key("rex", RED), Room.PLAIN);
        this.baker.sizes(33, 128);

        this.rig.bake(new DrawnSkin(), key("rex", RED), Room.PLAIN);

        assertNull(this.baker.skinBefore(this.animal, key("rex", RED).model()));
    }

    @Test
    void aSharedLayerStaysForTheSexWhoseBaseItFits() {
        Identifier maleBase = baseFile("rex").withPath(path -> path.replace("female", "male"));
        Identifier eyes =
                baseFile("rex").withPath(path -> path.replace("female/base", "shared/eyes"));
        var female = new LayerSources.Skin(baseFile("rex"), Set.of(baseFile("rex"), eyes), false);
        var male = new LayerSources.Skin(maleBase, Set.of(maleBase, eyes), false);
        LayerSources.Reader reader =
                (file, _) ->
                        painted(
                                0x808080,
                                file.equals(maleBase) ? 2 * BakerRig.SIDE : BakerRig.SIDE);

        LayerSources sources = this.baker.sources();
        for (List<LayerSources.Skin> skins :
                List.of(List.of(female, male), List.of(male, female))) {
            RenderNotices.clear();
            List<String> lines =
                    BakerRig.linesOf(() ->
                            sources.replace(
                                    LayerSources.decode(skins, reader, Runnable::run).join()));
            assertNotNull(sources.get(eyes));
            assertEquals(List.of("Skin layer of another size than its base: " + eyes), lines);
        }
    }

    @Test
    void aSharedFileOfABrokenAndAWholeSkinIsThatOfThePacks() {
        Identifier eyes =
                baseFile("rex").withPath(path -> path.replace("female/base", "shared/eyes"));
        Identifier maleBase = baseFile("rex").withPath(path -> path.replace("female", "male"));
        var whole = new LayerSources.Skin(baseFile("rex"), Set.of(baseFile("rex"), eyes), false);
        var broken = new LayerSources.Skin(maleBase, Set.of(maleBase, eyes), true);

        for (List<LayerSources.Skin> skins :
                List.of(List.of(whole, broken), List.of(broken, whole))) {
            Set<Identifier> ofMod = new HashSet<>();
            LayerSources.decode(
                            skins,
                            (file, isOfMod) -> {
                                if (isOfMod) {
                                    ofMod.add(file);
                                }
                                return painted(0x808080, BakerRig.SIDE);
                            },
                            Runnable::run)
                    .join();
            assertEquals(Set.of(maleBase), ofMod);
        }
    }
}
