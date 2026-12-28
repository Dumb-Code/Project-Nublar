package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.ghost.GhostTextures;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Drawing;
import net.dumbcode.projectnublar.client.vehicle.VehicleBonesTest.Pass;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePartItem.Part;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which part a player sees see-through, in which colour, and that the ghost pass draws it only. */
class GhostPartTest {
    private static final VehicleSpec JEEP = VehicleSpec.JEEP;
    private static final VehicleSpec TRUCK = VehicleSpec.TRUCK;
    private static final int BODY = VehicleBonesTest.BODY;
    private static final int NONE = -1;
    private static final int TRUCK_CAB = 7;
    private static final int TRUCK_DECK = 8;
    private static final int CAB_WITH_NO_DOOR = 0b11_1111_1111;
    private static final int ORANGE = 0xFF891C;
    private static final int RED = 0xFF5555;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
        for (String name : List.of("jeep_roll_bar", "truck_fmtv")) {
            GhostTextures.withNoGame(texture(name), ORANGE);
            GhostTextures.withNoGame(texture(name), RED);
        }
    }

    private static Identifier texture(String name) {
        return Constants.modLoc("textures/entity/vehicle/" + name + ".png");
    }

    @Test
    void noGhostWithAnEmptyHand() {
        assertEquals(NONE, next(JEEP, BODY, null, 1.7, 1.0));
        assertEquals(NONE, next(TRUCK, BODY, null, 0.0, 0.0));
    }

    @Test
    void theGhostIsTheWheelNearestToTheAim() {
        assertEquals(1, next(JEEP, BODY, Part.WHEEL, 1.5, 0.9), "front left");
        assertEquals(2, next(JEEP, BODY, Part.WHEEL, -1.5, 0.9), "rear left");
        assertEquals(3, next(JEEP, BODY, Part.WHEEL, 1.5, -0.9), "front right");
        assertEquals(4, next(JEEP, BODY, Part.WHEEL, -1.5, -0.9), "rear right");
        assertEquals(5, next(TRUCK, BODY, Part.WHEEL, -6.2, -1.8), "middle right");

        int frontLeftIsOn = BODY | 1 << 1;
        assertEquals(3, next(JEEP, frontLeftIsOn, Part.WHEEL, 1.5, 0.9));
    }

    /** The way from the Jeep to a wheel, in the world: at yaw 90 the nose points to -x. */
    @Test
    void theGhostWheelIsTheAimedOneWhereverTheVehicleLooks() {
        assertEquals(1, aimedWheel(-1.69, 1.08, 90.0F), "front left");
        assertEquals(2, aimedWheel(1.69, 1.08, 90.0F), "rear left");
        assertEquals(3, aimedWheel(-1.69, -1.08, 90.0F), "front right");
        assertEquals(4, aimedWheel(1.69, -1.08, 90.0F), "rear right");

        assertEquals(1, aimedWheel(0.090, 2.004, 30.0F), "front left");
        assertEquals(2, aimedWheel(1.780, -0.924, 30.0F), "rear left");
        assertEquals(3, aimedWheel(-1.780, 0.924, 30.0F), "front right");
        assertEquals(4, aimedWheel(-0.090, -2.004, 30.0F), "rear right");
    }

    private static int aimedWheel(double x, double z, float yaw) {
        return GhostPart.next(JEEP, BODY, Part.WHEEL, new Vec3(x, 1.0, z), yaw);
    }

    /** Looks from a vehicle at yaw 0: its nose points to +z, and its left side is +x. */
    private static int next(
            VehicleSpec spec, int parts, @Nullable Part held, double forward, double left) {
        return GhostPart.next(spec, parts, held, new Vec3(left, 1.0, forward), 0.0F);
    }

    /** Sneak with the Wrench takes a part off, and the wheel in the other hand gets no turn. */
    @Test
    void noGhostFromTheOtherHandWhileTheWrenchTakesAPartOff() {
        assertNull(GhostPart.firstToGoOn(null, true, Part.WHEEL, false));
        assertEquals(Part.WHEEL, GhostPart.firstToGoOn(null, false, Part.WHEEL, false));
        assertEquals(Part.CAB, GhostPart.firstToGoOn(Part.CAB, false, Part.WHEEL, false));
        assertNull(GhostPart.firstToGoOn(null, false, null, false));
    }

    /**
     * A main hand with no part gets in, dyes the Jeep or changes its roof, so the off hand has no
     * turn. A door in the main hand goes on.
     */
    @Test
    void aDoorInTheOffHandHasNoGhostOnACompleteVehicle() {
        boolean complete = JEEP.isComplete(JEEP.requiredParts());
        Part door = Part.JEEP_DOOR;
        assertNull(GhostPart.firstToGoOn(null, false, door, complete));
        assertEquals(door, GhostPart.firstToGoOn(door, false, null, complete));
        boolean noSeats = JEEP.isComplete(0b1_1111);
        assertEquals(door, GhostPart.firstToGoOn(null, false, door, noSeats));
    }

    @Test
    void noGhostForSeatsWhileAWheelIsMissing() {
        assertEquals(NONE, next(JEEP, BODY, Part.SEATS, 0.0, 0.0));
        assertEquals(NONE, next(JEEP, 0b0_1111, Part.SEATS, 0.0, 0.0));
        assertEquals(5, next(JEEP, 0b1_1111, Part.SEATS, 0.0, 0.0));
    }

    @Test
    void aCabInTheHandShowsTheGhostCabWithItsChildren() throws IOException {
        assertEquals(TRUCK_CAB, next(TRUCK, BODY, Part.CAB, -8.0, 1.0));
        assertEquals(NONE, next(JEEP, BODY, Part.CAB, 0.0, 0.0), "a Jeep has no cab");

        assertEquals(
                VehicleBonesTest.CAB,
                ghost(new Drawing(VehicleKind.TRUCK, "truck_fmtv"), BODY, TRUCK_CAB));
    }

    @Test
    void aPartOutOfOrderHasNoGhost() {
        assertEquals(NONE, next(TRUCK, BODY, Part.SEATS, 0.0, 0.0), "no cab yet");
        assertEquals(NONE, next(TRUCK, BODY, Part.TRUCK_DOOR, 0.0, 1.8), "no cab yet");
        assertEquals(NONE, next(JEEP, BODY, Part.SEATS, 0.0, 0.0), "no wheel yet");
    }

    @Test
    void theSeatsHaveAGhost() throws IOException {
        assertEquals(5, next(JEEP, 0b1_1111, Part.SEATS, 0.0, 0.0));
        assertEquals(9, next(TRUCK, BODY | 1 << TRUCK_CAB, Part.SEATS, 0.0, 0.0));
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        assertEquals(
                List.of(pass("jeep_roll_bar", ORANGE)),
                jeep.passes(layer(jeep), frame(0b1_1111, 5)));
    }

    /**
     * A cab under a low ceiling is still the next part, so it shows, in red. {@code
     * VehicleBuild.hasRoomFor} gives the answer to the click and to the ghost, and the GameTest
     * {@code aCabDoesNotGoOnUnderALowBeam} asks it in a level.
     */
    @Test
    void theGhostIsRedWhereTheClickWouldSayNoRoom() throws IOException {
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        EntityRenderState frame = frame(BODY, TRUCK_CAB);
        frame.addGeckolibData(VehicleRenderKeys.GHOST_BLOCKED, true);
        assertEquals(List.of(pass("truck_fmtv", RED)), truck.passes(layer(truck), frame));

        frame.addGeckolibData(VehicleRenderKeys.GHOST_BLOCKED, false);
        assertEquals(List.of(pass("truck_fmtv", ORANGE)), truck.passes(layer(truck), frame));
    }

    /** The doors hang on the cab in the model, but the click with a cab puts none on. */
    @Test
    void theGhostOfTheCabShowsNoDoor() throws IOException {
        Set<String> shown = ghost(new Drawing(VehicleKind.TRUCK, "truck_fmtv"), BODY, TRUCK_CAB);
        assertTrue(shown.contains("cab"));
        assertFalse(shown.contains("door_left") || shown.contains("door_right"), shown.toString());
    }

    @Test
    void theGhostSeatsShowWithTheBackrestAndTheGhostDeckAlone() throws IOException {
        assertEquals(
                Set.of("seats", "backrest_driver"),
                ghost(new Drawing(VehicleKind.JEEP, "jeep_open"), 0b1_1111, 5));
        assertEquals(
                Set.of("deck"),
                ghost(new Drawing(VehicleKind.TRUCK, "truck_fmtv"), BODY, TRUCK_DECK));
    }

    @Test
    void noGhostOnACompleteVehicle() throws IOException {
        for (Part part : Part.values()) {
            assertEquals(NONE, next(JEEP, JEEP.allParts(), part, 1.5, 0.9), part.name());
            assertEquals(NONE, next(TRUCK, TRUCK.allParts(), part, 0.0, 0.0), part.name());
        }

        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        assertEquals(List.of(), jeep.passes(layer(jeep), frame(JEEP.allParts(), NONE)));
    }

    /** With a door on the aimed side, the click puts the other one on, and the ghost says so. */
    @Test
    void aDoorItemShowsTheDoorOfTheAimedSide() throws IOException {
        assertEquals(6, next(JEEP, BODY, Part.JEEP_DOOR, -0.3, 1.0), "left");
        assertEquals(7, next(JEEP, BODY, Part.JEEP_DOOR, -0.3, -1.0), "right");
        assertEquals(7, next(JEEP, BODY | 1 << 6, Part.JEEP_DOOR, -0.3, 1.0), "left is on");
        assertEquals(6, next(JEEP, BODY | 1 << 7, Part.JEEP_DOOR, -0.3, -1.0), "right is on");
        assertEquals(10, next(TRUCK, CAB_WITH_NO_DOOR, Part.TRUCK_DOOR, 0.0, 1.8), "left");
        assertEquals(11, next(TRUCK, CAB_WITH_NO_DOOR, Part.TRUCK_DOOR, 0.0, -1.8), "right");
        assertEquals(NONE, next(TRUCK, BODY, Part.TRUCK_DOOR, 0.0, 1.8), "no cab yet");

        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_soft_top");
        assertEquals(Set.of("door_left"), ghost(jeep, BODY, 6));
        assertEquals(Set.of("door_right"), ghost(jeep, BODY, 7));
        // The door hangs on the cab, which is no ghost.
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        assertEquals(Set.of("door_left"), ghost(truck, CAB_WITH_NO_DOOR, 10));
        assertEquals(Set.of("door_right"), ghost(truck, CAB_WITH_NO_DOOR, 11));
    }

    @Test
    void aJeepDoorShowsNoGhostOnATruck() {
        assertEquals(NONE, next(TRUCK, CAB_WITH_NO_DOOR, Part.JEEP_DOOR, 0.0, 1.8));
        assertEquals(NONE, next(JEEP, BODY, Part.TRUCK_DOOR, -0.3, 1.0));
    }

    @Test
    void theGhostPassShowsOnlyTheGhostBoneAlthoughTheMainPassHidesIt() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        int parts = BODY | 1 << 1;
        EntityRenderState frame = frame(parts, 2);

        assertFalse(jeep.draw(frame).contains("wheel_rear_left"));
        assertEquals(Set.of("wheel_rear_left"), ghost(jeep, parts, 2));
        assertFalse(jeep.draw(frame).contains("wheel_rear_left"), "no trace of the ghost pass");
        assertTrue(jeep.draw(frame).contains("wheel_front_left"));

        // The hidden parent of the parts of the truck does not hide the ghost either.
        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        assertFalse(truck.draw(frame(BODY, TRUCK_DECK)).contains("deck"));
        assertEquals(Set.of("deck"), ghost(truck, BODY, TRUCK_DECK));
    }

    @Test
    void theGhostIsDrawnOnceInOrangeAtHalfOpacity() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_roll_bar");
        assertEquals(
                List.of(pass("jeep_roll_bar", ORANGE)), jeep.passes(layer(jeep), frame(BODY, 3)));
    }

    /** The mixed texture has the colour. It is drawn in white, and 50 % of 255 is 127. */
    private static Pass pass(String name, int colourRgb) {
        Identifier mixed = GhostTextures.withNoGame(texture(name), colourRgb);
        return new Pass(RenderTypes.entityTranslucent(mixed), 0x7FFFFFFF);
    }

    @Test
    void aGhostWheelStandsOnTheGroundAlsoUnderABodyThatRestsLow() throws IOException {
        Drawing jeep = new Drawing(VehicleKind.JEEP, "jeep_soft_top");
        ghost(jeep, BODY, 1);
        assertWheel(1.69, 1.08, 0.55, jeep.place("wheel_front_left", 0, 0, 0));
        ghost(jeep, BODY | 1 << 1, 4);
        assertWheel(-1.69, -1.08, 0.55, jeep.place("wheel_rear_right", 0, 0, 0));

        Drawing truck = new Drawing(VehicleKind.TRUCK, "truck_fmtv");
        ghost(truck, BODY, 3);
        assertWheel(-7.82, 1.37, 0.66, truck.place("wheel_rear_left", 0, 0, 0));
    }

    private static void assertWheel(double forward, double left, double up, Vector3f place) {
        assertEquals(forward, place.z, 0.02, "forward");
        assertEquals(left, place.x, 0.02, "left");
        assertEquals(up, place.y, 0.02, "up");
    }

    /** Draws the ghost pass and returns the names of the bones that show in it. */
    private static Set<String> ghost(Drawing drawing, int parts, int part) {
        return drawing.drawLayer(layer(drawing), frame(parts, part));
    }

    private static GhostPartLayer layer(Drawing drawing) {
        return new GhostPartLayer(drawing.renderer, VehicleBones.of(drawing.kind));
    }

    private static EntityRenderState frame(int parts, int ghost) {
        EntityRenderState frame = VehicleBonesTest.frame(parts);
        frame.addGeckolibData(VehicleRenderKeys.GHOST_PART, ghost);
        return frame;
    }
}
