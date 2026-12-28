package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest.hasEdit;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Locale;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.5 P6. Three checked genome edits reach a dinosaur hatched from an incubated egg.
 *
 * <p>{@code f15_p6_tinted_preview} shows a Brachiosaurus with the applied Base tint in the Edit
 * preview. The finished skin that it draws has its Base layer in the picked colour.
 *
 * <p>{@code f15_p6_hatched} shows the hatched Brachiosaurus from the side, head to tail in frame
 * and roughly half the picture height, with its male crest and applied Base tint visible.
 */
public final class EditToHatchClientGameTest implements FabricClientGameTest {
    static final VariantLayer BASE_LAYER = VariantLayer.ownSet("base");
    private static final int CLONES = 3;
    private static final int SPEED_EDIT = 30;

    /** The movement attribute of an adult Brachiosaurus, which walks 1.3 blocks per second. */
    private static final double ADULT_SPEED = 0.171_785;

    /**
     * The ground speed of a hatchling against an adult; it rises with the square of the attribute.
     */
    private static final double HATCHLING_SPEED_SHARE = 0.6;

    private static final double SPEED_TOLERANCE = 1.0e-6;
    private static final BlockPos EGG_FLOOR = new BlockPos(7, -61, -3);
    private static final String HATCHED_PICTURE = "f15_p6_hatched";
    private static final int CAMERA_SETTLE_TICKS = 5;
    private static final float SIDE_ANGLE = 90.0F;
    private static final float SIDE_ANGLE_TOLERANCE = 5.0F;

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
                test.check(frame ->
                        require(
                                EditPreviewClientGameTest.baseColour(frame) == LayerTint.NONE,
                                "The skin of the preview has a Base colour before the pick"));
                applyBaseColour(test);
                var genome = test.serverGenome();
                require(
                        genome.editCount() == CLONES && genome.sourceDrive().isPresent(),
                        "The three edits must use all three slots and name their source drive");
                LayerColour picked = genome.layerColours().get(BASE_LAYER);
                test.check(frame -> {
                    var median = SpeciesRegistry.projection(base).medianOf(BASE_LAYER, Gender.MALE);
                    int wanted = LayerTint.pack(picked, median, true);
                    require(
                            wanted != LayerTint.NONE
                                    && EditPreviewClientGameTest.baseColour(frame) == wanted,
                            "The skin of the preview has not the picked Base colour " + picked);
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
        UUID id =
                test.world
                        .getServer()
                        .computeOnServer(server -> {
                            var placed =
                                    server.overworld()
                                            .getEntities(
                                                    EntityInit.PLACED_EGG.get(),
                                                    bounds,
                                                    Entity::isAlive);
                            require(placed.size() == 1, "Expected one placed egg");
                            // A lying egg points anywhere, and its hatchling needs room there.
                            placed.getFirst().setYRot(Direction.getYRot(Direction.NORTH));
                            var ready = EggTestSupport.sureEgg(placed.getFirst());
                            require(
                                    ready.completeHatchNow() == HatchResult.HATCHED,
                                    "The edited egg did not hatch");
                            var animals =
                                    server.overworld().getEntities(base, bounds, Dinosaur::isAlive);
                            require(
                                    animals.size() == 1,
                                    "The incubated egg must hatch one dinosaur");
                            var animal = animals.getFirst();
                            checkHatch(animal, genome);
                            animal.setNoAi(true);
                            animal.setDeltaMovement(Vec3.ZERO);
                            return animal.getUUID();
                        });
        test.context.waitFor(client ->
                client.level.getEntities(base, bounds, Dinosaur::isAlive).stream()
                        .anyMatch(Dinosaur::isMale));
        captureHatched(test, id);
    }

    private static void captureHatched(Playtest test, UUID id) {
        test.fixture.hold(ItemStack.EMPTY);
        // The shell hides the hatchling until it goes.
        test.context.waitTicks(EggOpening.LIFE_TICKS + CAMERA_SETTLE_TICKS);
        HatchView view = test.context.computeOnClient(client -> sideView(client, id));
        double eyeHeight =
                test.world
                        .getServer()
                        .computeOnServer(server -> {
                            var player = test.world.getConnection().getServerPlayer();
                            player.getAbilities().flying = true;
                            player.onUpdateAbilities();
                            return player.getEyeY() - player.getY();
                        });
        Vec3 eye = view.eye();
        test.fixture.command(
                String.format(
                        Locale.ROOT,
                        "tp @p %.3f %.3f %.3f %.3f 0",
                        eye.x,
                        eye.y - eyeHeight,
                        eye.z,
                        view.yaw()));
        test.fixture.sync();
        test.world.getConnection().waitForChunksRender();
        test.context.waitTicks(CAMERA_SETTLE_TICKS);
        test.context.runOnClient(client -> {
            float angle =
                    Mth.degreesDifferenceAbs(
                            client.player.getYRot(), hatchedAnimal(client, id).yBodyRot);
            require(
                    Math.abs(angle - SIDE_ANGLE) <= SIDE_ANGLE_TOLERANCE,
                    "The hatchling is " + angle + " degrees from the camera heading");
        });
        ClientGameTestScreenshots.requireEntityInView(test.context, id, HATCHED_PICTURE);
        test.fixture.capture(HATCHED_PICTURE);
    }

    private static HatchView sideView(Minecraft client, UUID id) {
        Dinosaur animal = hatchedAnimal(client, id);
        double height = animal.modelBounds().height() * animal.scaleFactor();
        double halfFov = Math.toRadians(client.options.fov().get() / 2.0);
        // At this distance a level view is two model heights tall at the animal.
        double distance = height / Math.tan(halfFov);
        float bodyYaw = animal.yBodyRot;
        double bodyRadians = Math.toRadians(bodyYaw);
        Vec3 flank = new Vec3(Math.cos(bodyRadians), 0.0, Math.sin(bodyRadians));
        // Prefer the flank to the east, so the Sequencer to the west stays behind the animal.
        float side = flank.x < 0.0 ? -1.0F : 1.0F;
        Vec3 centre = animal.position().add(0.0, height / 2.0, 0.0);
        return new HatchView(centre.add(flank.scale(side * distance)), bodyYaw + side * SIDE_ANGLE);
    }

    private static Dinosaur hatchedAnimal(Minecraft client, UUID id) {
        if (!(client.level.getEntity(id) instanceof Dinosaur animal)) {
            throw new IllegalStateException("Missing the hatched animal " + id);
        }
        return animal;
    }

    private static void checkHatch(Dinosaur animal, DinoData edited) {
        require(animal.getGrowthStage() == 1, "Expected a baby after the edit");
        DinoData hatched = animal.getDinoData();
        Double roll = hatched.variation().statFactors().get(GeneInit.SPEED.get());
        require(
                roll != null && hasEdit(hatched, GeneInit.SPEED.get(), SPEED_EDIT),
                "The hatch lost the speed edit or its rolled factor");
        // The animal has not ticked, so it has the speed of a birth.
        double expected = ADULT_SPEED * Math.sqrt(HATCHLING_SPEED_SHARE * 1.30 * roll);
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

    private record HatchView(Vec3 eye, float yaw) {}
}
