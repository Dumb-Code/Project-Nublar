package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest.hasEdit;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * F1.5 P6. Three checked genome edits reach a dinosaur hatched from an incubated egg.
 *
 * <p>{@code f15_p6_tinted_preview} shows a Brachiosaurus with the applied Base tint in the Edit
 * preview.
 *
 * <p>{@code f15_p6_hatched} shows the hatched Brachiosaurus in the world with its male crest and
 * the same Base tint.
 */
public final class EditToHatchClientGameTest implements FabricClientGameTest {
    static final VariantLayer BASE_LAYER = VariantLayer.ownSet("base");
    private static final int CLONES = 3;
    private static final int SPEED_EDIT = 30;
    private static final double SPEED_TOLERANCE = 1.0e-6;
    private static final BlockPos EGG_FLOOR = new BlockPos(7, -61, -3);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                var base = EntityInit.BRACHIOSAURUS.get();
                var speed = GeneInit.SPEED.get();
                DriveData drive = Playtest.sample(colourDrive(), base, 1.0);
                for (EntityType<?> donor : GeneTable.current().donors(speed)) {
                    drive = Playtest.sample(drive, donor, 1.0);
                }
                for (int clone = 0; clone < CLONES; clone++) {
                    drive = drive.withHatch(base);
                }
                test.place(drive, Playtest.genome(base));
                checkDrive(test, base);
                test.openEdit();
                test.named("Advanced");
                test.gene(speed);
                test.maximiseNumber();
                test.syncGenome(genome -> hasEdit(genome, speed, SPEED_EDIT));
                test.escape();
                test.chooseMale();
                test.escape();
                Integer before =
                        context.computeOnClient(
                                client -> EditPreviewClientGameTest.tint(Playtest.frame(client)));
                applyBaseColour(test);
                var genome = test.serverGenome();
                require(
                        genome.editCount() == CLONES && genome.sourceDrive().isPresent(),
                        "The three edits must use all three slots and name their source drive");
                test.check(frame -> {
                    Integer after = EditPreviewClientGameTest.tint(frame);
                    require(
                            after != null && !after.equals(before),
                            "The preview tint did not change");
                });
                test.capture("f15_p6_tinted_preview");
                hatch(test, genome, base);
            }
        }
    }

    static DriveData colourDrive() {
        JsonArray colours = new JsonArray();
        DriveData.GENE_COLOURS.forEach(colour -> colours.add(colour.getSerializedName()));
        JsonObject encoded = new JsonObject();
        encoded.add("fish_colours", colours);
        return DriveData.CODEC
                .parse(JsonOps.INSTANCE, encoded)
                .getOrThrow()
                .withId(UUID.randomUUID());
    }

    static void applyBaseColour(Playtest test) {
        test.gene(GeneInit.COLOR.get());
        var wheel = test.box("ColourWheel");
        test.click(wheel.left() + 3 * wheel.width() / 4, wheel.top() + wheel.height() / 2);
        test.check(frame -> require(frame.hasText("Unapplied changes"), "The wheel made no try"));
        require(test.serverGenome().layerColours().isEmpty(), "The wheel sent colour before Apply");
        test.named("Apply");
        test.syncGenome(genome -> genome.layerColours().containsKey(BASE_LAYER));
        test.escape();
    }

    private static void checkDrive(Playtest test, EntityType<?> base) {
        test.world
                .getServer()
                .runOnServer(server -> {
                    var machine =
                            (SequencerBlockEntity)
                                    server.overworld().getBlockEntity(Fixture.MASTER);
                    var drive = DriveData.fromStack(machine.getItem(SequencerMachine.SLOT_STORAGE));
                    require(
                            drive.cloneCount(base) == CLONES,
                            "The drive must start with three clones");
                });
    }

    private static void hatch(Playtest test, DinoData genome, EntityType<? extends Dinosaur> base) {
        test.close();
        ItemStack egg = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(egg);
        test.fixture.hold(egg);
        var bounds = new AABB(EGG_FLOOR).inflate(3);
        test.world
                .getServer()
                .runOnServer(server ->
                        require(
                                server.overworld()
                                        .getEntities(base, bounds, Dinosaur::isAlive)
                                        .isEmpty(),
                                "A dinosaur was present before the egg was used"));
        test.fixture.use(EGG_FLOOR, Direction.UP);
        test.world
                .getServer()
                .runOnServer(server -> {
                    var animals = server.overworld().getEntities(base, bounds, Dinosaur::isAlive);
                    require(animals.size() == 1, "The incubated egg must hatch one dinosaur");
                    checkHatch(animals.getFirst(), genome);
                    animals.getFirst().setNoAi(true);
                });
        test.fixture.command("tp @p 7.5 -60 -14 facing 7.5 -57 -2.5");
        test.fixture.sync();
        test.context.waitFor(client ->
                client.level.getEntities(base, bounds, Dinosaur::isAlive).stream()
                        .anyMatch(Dinosaur::isMale));
        test.fixture.capture("f15_p6_hatched");
    }

    private static void checkHatch(Dinosaur animal, DinoData edited) {
        DinoData hatched = animal.getDinoData();
        Double roll = hatched.variation().statFactors().get(GeneInit.SPEED.get());
        require(
                roll != null && hasEdit(hatched, GeneInit.SPEED.get(), SPEED_EDIT),
                "The hatch lost the speed edit or its rolled factor");
        double expected = Dinosaur.BASE_MOVEMENT_SPEED * 1.30 * roll;
        double actual = animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        require(
                Math.abs(actual - expected) < SPEED_TOLERANCE,
                "Hatched speed was " + actual + ", expected " + expected);
        require(
                hatched.isGenderRolled() && hatched.gender() == Gender.MALE && animal.isMale(),
                "The sure Male edit did not reach the hatch");
        var colour = edited.layerColours().get(BASE_LAYER);
        require(
                colour.equals(hatched.layerColours().get(BASE_LAYER))
                        && animal.layerColor(0, null) == colour.argb(),
                "The Base layer colour did not reach the hatched animal");
    }
}
