package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.client.model.SkinFiles;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * {@code f15b_horns_first} shows the first horn set on the female Triceratops in Advanced. {@code
 * f15b_horns_second} shows the second set at the same angle with its row checked. {@code
 * f15b_horns_hatched} shows the second set on the hatched animal in the world, half-grown, because
 * the horns of a hatchling are too small to see. In each case the finished skin of the animal has
 * the file of this one horn set, in brown, and in the preview its texels show these horns.
 */
public final class F15bTriceratopsHornsClientGameTest implements FabricClientGameTest {
    // ChoiceList uses the default ListScroll spacing.
    private static final int CHOICE_ROW_PITCH = 16;
    private static final int CHOICE_TOP_PADDING = 2;
    // Forced gender, horn colour and horn set each use one slot.
    private static final int REQUIRED_EDITS = 3;
    private static final BlockPos EGG_FLOOR = new BlockPos(7, -61, -3);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            var test = new Playtest(context, world);
            try (var motion = test.scene.reducedMotion();
                    var window = test.scene.window(Playtest.WIDE)) {
                var type = EntityInit.TRICERATOPS.get();
                var drive = Playtest.sample(Playtest.driveWith(), type, 1.0).withHatch(type);
                var gates = NublarConfig.editing().gates();
                while (EditRules.editSlots(drive.cloneCount(type), gates) < REQUIRED_EDITS) {
                    drive = drive.withHatch(type);
                }
                test.place(
                        drive, Playtest.genome(type).withGenderChoice(GenderChoice.FEMALE, true));
                test.openEdit();
                test.named("Advanced");
                test.look(LookChoice.HORN_COLOUR);
                pickRow(test, HornLook.COLOURS.indexOf("brown"));
                test.syncGenome(data -> data.lookChoices().hornColour().orElse("").equals("brown"));
                // An outside click would only dismiss the colour panel.
                test.escape();
                context.runOnClient(client ->
                        require(
                                Playtest.widgets(client, AbstractWidget.class).stream()
                                        .noneMatch(widget ->
                                                widget.getClass()
                                                        .getSimpleName()
                                                        .equals("ChoiceList")),
                                "Horn Colour stayed open after Escape"));
                test.look(LookChoice.HORN_SET);
                pick(test, 0, "f15b_horns_first");
                pick(test, 1, "f15b_horns_second");
                hatch(test);
            }
        }
    }

    private static void pick(Playtest test, int set, String picture) {
        pickRow(test, set);
        String expected = HornLook.SETS.get(set);
        test.syncGenome(data -> data.lookChoices().hornSet().orElse("").equals(expected));
        checkPreviewHorns(test, expected);
        test.capture(picture);
    }

    /** Checks the horn file of the preview's skin, and each texel that shows it. */
    private static void checkPreviewHorns(Playtest test, String expected) {
        Identifier texture =
                test.context.computeOnClient(client ->
                        BakedSkins.textureOf(
                                EditPreviewClientGameTest.animal(Playtest.frame(client))));
        BakeKey key =
                test.context.computeOnClient(
                        client -> EditPreviewClientGameTest.skin(Playtest.frame(client)));
        int place = requireHorns(key, expected, false, "The preview");
        SparseLayer horns = BakedSkins.uncovered(key, place);
        int[] skin = BakedSkins.texels(test.context, texture);
        int wrong = 0;
        for (int i = 0; i < horns.size(); i++) {
            if (skin[horns.index(i)] != horns.argb(i)) {
                wrong++;
            }
        }
        require(
                wrong == 0,
                wrong + " of " + horns.size() + " texels of the preview do not show " + expected);
    }

    /**
     * Checks that a skin has one horn layer, the brown horns of a set, and over it the yellow tips
     * of this set when the animal has them.
     *
     * @return the place of the horn layer in the skin
     */
    private static int requireHorns(
            BakeKey key, String expected, boolean hasYellowTips, String where) {
        // The brown horns have no colour in the name of their file.
        Identifier brown = hornFile(expected);
        List<Identifier> wanted =
                hasYellowTips ? List.of(brown, hornFile(expected + "_yellow")) : List.of(brown);
        List<Identifier> files = BakedSkins.filesOf(key);
        List<Identifier> horns = files.stream().filter(DinosaurPasses::isHornFile).toList();
        require(horns.equals(wanted), where + " shows " + horns + ", not " + wanted);
        return files.indexOf(brown);
    }

    private static Identifier hornFile(String layer) {
        Identifier species = EntityType.getKey(EntityInit.TRICERATOPS.get());
        return Objects.requireNonNull(
                SkinFiles.of(species, SkinSets.BASE, Gender.FEMALE).file(layer, null), layer);
    }

    private static void pickRow(Playtest test, int index) {
        var list = test.box("ChoiceList");
        int row = CHOICE_TOP_PADDING + index * CHOICE_ROW_PITCH + CHOICE_ROW_PITCH / 2;
        require(
                index >= 0 && list.width() > 0 && row < list.height(),
                "Choice row " + index + " is outside the visible list " + list);
        test.click(list.left() + list.width() / 2, list.top() + row);
    }

    private static void hatch(Playtest test) {
        var genome = test.serverGenome();
        test.close();
        var egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(egg);
        test.fixture.hold(egg);
        test.fixture.use(EGG_FLOOR, Direction.UP);
        var bounds = new AABB(EGG_FLOOR).inflate(3);
        var id =
                test.world
                        .getServer()
                        .computeOnServer(server -> {
                            var level = server.overworld();
                            var eggs =
                                    level.getEntities(
                                            EntityInit.PLACED_EGG.get(), bounds, Entity::isAlive);
                            require(eggs.size() == 1, "Expected one placed egg");
                            // A lying egg points anywhere. The camera waits in the north-east.
                            eggs.getFirst().setYRot(Direction.getYRot(Direction.NORTH));
                            EggTestSupport.sureEgg(eggs.getFirst()).completeHatchNow();
                            var animals =
                                    level.getEntities(
                                            EntityInit.TRICERATOPS.get(),
                                            bounds,
                                            Dinosaur::isAlive);
                            require(animals.size() == 1, "Expected one hatched Triceratops");
                            var animal = animals.getFirst();
                            animal.setNoAi(true);
                            animal.setGrowthFraction(0.5);
                            return animal.getUUID();
                        });
        test.context.waitFor(client -> client.level.getEntity(id) instanceof Dinosaur);
        test.context.runOnClient(client -> {
            var animal = (Dinosaur) client.level.getEntity(id);
            var look = animal.getDinoData().lookChoices();
            require(
                    look.hornSet().equals(genome.lookChoices().hornSet())
                            && look.hornColour().equals(genome.lookChoices().hornColour()),
                    "The hatchling lost the selected horn set");
        });
        test.fixture.hold(ItemStack.EMPTY);
        // The shell hides the hatchling until it goes.
        test.context.waitTicks(EggOpening.LIFE_TICKS + 1);
        test.fixture.command(
                "execute at "
                        + id
                        + " anchored eyes run tp @p ~2 ~ ~-3 facing entity "
                        + id
                        + " eyes");
        test.fixture.sync();
        test.world.getConnection().waitForChunksRender();
        ClientGameTestScreenshots.requireEntityInView(test.context, id, "f15b_horns_hatched");
        checkHatchedHorns(test, id, genome.lookChoices().hornSet().orElseThrow());
        test.fixture.capture("f15b_horns_hatched");
    }

    /**
     * Waits for the skin of the hatched animal, and checks its horns. One hatch in ten gives them
     * yellow tips.
     */
    private static void checkHatchedHorns(Playtest test, UUID id, String expected) {
        test.context.waitFor(client -> BakedSkins.finishedSkinOf(hatched(client, id)) != null);
        test.context.runOnClient(client -> {
            Dinosaur animal = hatched(client, id);
            requireHorns(
                    SkinBaker.get().keyOf(BakedSkins.finishedSkinOf(animal)),
                    expected,
                    HornLook.yellowTips(animal.getDinoData()),
                    "The hatched animal");
        });
    }

    private static Dinosaur hatched(Minecraft client, UUID id) {
        return (Dinosaur) client.level.getEntity(id);
    }
}
