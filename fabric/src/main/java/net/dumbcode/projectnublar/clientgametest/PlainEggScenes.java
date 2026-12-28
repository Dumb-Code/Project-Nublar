package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggFaces;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The F1.15 row of {@link PlacedEggLookClientGameTest}, whose Javadoc says what its pictures show:
 * a printed egg and an egg of the Eggs tab, side by side on the ground, as shell pieces and on the
 * bed of an Incubator (PT6). GameTest thread only.
 */
final class PlainEggScenes {
    private static final Species SPECIES = Species.VELOCIRAPTOR;

    private static final Vec3 CENTRE = new Vec3(8.5, EggScene.FLOOR_Y, -6.5);
    private static final double SPACING_BLOCKS = 0.42;
    private static final double DROP_BLOCKS = 0.5;
    private static final int FALL_TICKS = 30;

    /** Ticks into a stage at which no rock turns the egg. */
    private static final int REST_TICKS = 15;

    /** Far enough that no piece of one shell lies among those of the other. */
    private static final double SHELL_SPACING_BLOCKS = 1.2;

    /** The pieces lie still by then, and stay for another 90 ticks. */
    private static final int OPENED_TICKS = EggOpening.OPEN_TICKS + 10;

    private static final Vec3 SHELL_VIEW = new Vec3(0, 0.6, -1);

    private static final BlockPos MASTER = ProcessorScene.MASTER;

    /** Two eggs beside each other on the tray. They lean to the back, so the codes face north. */
    private static final List<EggSpot> SPOTS = List.of(leaningBack(16.5F), leaningBack(10.5F));

    /** The two eggs under the glass dome. */
    private static final AABB BED = new AABB(-0.75, 1.1, 0.05, 0.06, 1.6, 0.5).move(MASTER);

    private static final Vec3 BED_VIEW = new Vec3(0, 0.16, -1);

    private PlainEggScenes() {
        throw new AssertionError("No PlainEggScenes instances");
    }

    /** Shows the pair in the three places. The Incubator stays in the world. */
    static void run(EggScene scene) {
        onTheGround(scene);
        asShellPieces(scene);
        onTheBed(scene);
    }

    /** Places the printed egg at the right of the picture and the creative egg at its left. */
    private static List<Egg> placePair(EggScene scene, double spacing, double drop) {
        Vec3 left = new Vec3(spacing / 2, 0, 0);
        Vec3 centre = CENTRE.add(0, drop, 0);
        ItemStack creative = creative(SPECIES.stack(GenderChoice.MALE));
        return List.of(
                scene.place(SPECIES, centre.subtract(left)),
                scene.place(SPECIES, creative, centre.add(left)));
    }

    /** Marks the egg as the Eggs tab does, and returns it. */
    private static ItemStack creative(ItemStack egg) {
        egg.set(DataComponentInit.PLAIN_SHELL.get(), true);
        return egg;
    }

    private static void onTheGround(EggScene scene) {
        List<Egg> eggs = placePair(scene, SPACING_BLOCKS, DROP_BLOCKS);
        scene.context.waitTicks(FALL_TICKS);
        scene.freeze();
        scene.setStage(eggs, 0, REST_TICKS);
        List<EggFaces> drawn = scene.faces(eggs);
        drawn.getFirst().requireSprites(Set.of(sprite("shell"), sprite("stamp")));
        drawn.getFirst().requireStampOnShell();
        drawn.getLast().requireSprites(Set.of(sprite("shell")));
        for (EggFaces faces : drawn) {
            faces.requireOnFloor();
        }
        scene.look(EggScene.rowBox(CENTRE, eggs.size(), SPACING_BLOCKS), EggScene.FRONT);
        scene.requireLarge(eggs, "f115_pt06_ground");
        scene.picture("f115_pt06_ground");
        scene.clear();
    }

    private static void asShellPieces(EggScene scene) {
        List<UUID> babies =
                placePair(scene, SHELL_SPACING_BLOCKS, 0).stream().map(scene::hatch).toList();
        scene.context.waitTicks(OPENED_TICKS);
        scene.freeze();
        // They stand in the middle of the pieces.
        scene.world
                .getServer()
                .runOnServer(server -> {
                    for (UUID baby : babies) {
                        EggScene.dinosaur(server.overworld(), baby).discard();
                    }
                });
        scene.context.waitFor(
                client -> babies.stream().noneMatch(id -> client.level.getEntity(id) != null));

        AABB box =
                EggScene.rowBox(CENTRE, babies.size(), SHELL_SPACING_BLOCKS).inflate(0.3, 0, 0.3);
        scene.context.runOnClient(client -> checkPieces(client, box));
        scene.look(box, SHELL_VIEW);
        scene.picture("f115_pt06_shell");
        scene.clear();
    }

    /** Requires two open shells, of which only the right one has parts of the code. */
    private static void checkPieces(Minecraft client, AABB box) {
        List<EggShellEntity> shells =
                client.level.getEntitiesOfClass(EggShellEntity.class, box).stream()
                        .sorted(Comparator.comparingDouble(EggShellEntity::getX))
                        .toList();
        require(shells.size() == 2, shells.size() + " open shells");
        Set<Identifier> plain =
                Set.of(
                        sprite("shell"),
                        sprite("inner"),
                        sprite("crack_2"),
                        sprite("crack_2_highlight"));
        Set<Identifier> stamped = new HashSet<>(plain);
        stamped.add(sprite("stamp"));
        requirePieces(client, shells.getFirst(), stamped);
        requirePieces(client, shells.getLast(), plain);
    }

    private static void requirePieces(
            Minecraft client, EggShellEntity shell, Set<Identifier> expected) {
        Set<Identifier> found = new HashSet<>();
        for (int piece = 0; piece < shell.pieceCount(); piece++) {
            // Fails on a piece that draws nothing or the missing texture.
            var quads = ItemQuads.of(client, shell.pieceStack(piece), ItemDisplayContext.NONE);
            found.addAll(ItemQuads.sprites(quads));
        }
        require(found.equals(expected), shell + " draws " + found + ", not " + expected);
    }

    private static void onTheBed(EggScene scene) {
        ItemStack printed = IncubatorMachine.unincubatedEgg(SPECIES.type());
        ItemStack plain = creative(printed.copy());
        scene.world
                .getServer()
                .runOnServer(server -> IncubatorFixtures.place(server.overworld(), MASTER));
        Fixture.waitForMachine(scene.context, MASTER, IncubatorFixtures.block());

        // Alone first, so that no code of the other egg is among the faces of the machine.
        lay(scene, List.of(plain));
        requireStamp(scene, false);
        lay(scene, List.of(printed, plain));
        scene.look(BED, BED_VIEW);
        requireStamp(scene, true);
        scene.picture("f115_pt06_bed");
    }

    /** Puts the eggs on the bed at {@link #SPOTS} and waits until the client has them. */
    private static void lay(EggScene scene, List<ItemStack> eggs) {
        scene.world.getServer().runOnServer(server -> load(server.overworld(), eggs));
        scene.context.waitFor(client -> {
            var bed = (IncubatorBlockEntity) client.level.getBlockEntity(MASTER);
            for (int place = 0; place < eggs.size(); place++) {
                boolean isPlain = eggs.get(place).has(DataComponentInit.PLAIN_SHELL.get());
                if (!SPOTS.get(place).equals(bed.eggSpot(place))
                        || bed.hasPlainShell(place) != isPlain) {
                    return false;
                }
            }
            return true;
        });
    }

    /** Lays the eggs through the machine's own save, because a click picks a random direction. */
    private static void load(ServerLevel level, List<ItemStack> eggs) {
        var bed = (IncubatorBlockEntity) level.getBlockEntity(MASTER);
        for (int place = 0; place < eggs.size(); place++) {
            bed.setItem(place, eggs.get(place).copy());
        }
        var registries = level.registryAccess();
        CompoundTag save = bed.saveWithFullMetadata(registries);
        var saved = save.getCompoundOrEmpty(Constants.MODID).getListOrEmpty("eggs");
        for (int place = 0; place < eggs.size(); place++) {
            saved.getCompoundOrEmpty(place).store("spot", EggSpot.CODEC, SPOTS.get(place));
        }
        bed.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
        var state = bed.getBlockState();
        level.sendBlockUpdated(MASTER, state, state, Block.UPDATE_CLIENTS);
    }

    private static void requireStamp(EggScene scene, boolean expected) {
        scene.context.runOnClient(client -> {
            Set<Identifier> sprites = Pictures.submittedItemSprites(client, MASTER);
            require(
                    sprites.contains(sprite("shell"))
                            && sprites.contains(sprite("stamp")) == expected,
                    "The eggs on the bed draw " + sprites);
        });
    }

    private static Identifier sprite(String part) {
        return SPECIES.sprite(part);
    }

    /** Returns a spot whose egg leans ten degrees to the back of the machine. */
    private static EggSpot leaningBack(float x) {
        double lean = Math.toRadians(10);
        return new EggSpot(
                x, -4, 0, (float) Math.cos(lean), (float) Math.sin(lean), EggShapes.VELOCIRAPTOR);
    }
}
