package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.client.ghost.GhostTint;
import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** One vehicle that a player builds, dyes and enters with real clicks, for the first scene. */
final class VehicleWorkshop {
    static final int AIM_LIMIT_TICKS = 20;

    private static final int DOOR_LIMIT_TICKS = 40;

    /** The drawn model and the ground differ by no more than this many blocks. */
    static final double GROUND_TOLERANCE = 0.08;

    /** The render type of a see-through part, and of nothing else on a vehicle by day. */
    private static final String GHOST = "RenderType[entity_translucent:";

    /** See-through parts have 50 % opacity. */
    private static final int GHOST_ALPHA = ARGB.alpha(ARGB.white(GhostTint.ALPHA));

    /** In the name of the texture of a see-through part that a click puts on. */
    private static final String ORANGE = "/ghost_ff891c/";

    /** In the name of the texture of a see-through part that has no room. */
    private static final String RED = "/ghost_ff5555/";

    final VehicleScene scene;
    final UUID id;
    private final VehicleSpec spec;

    VehicleWorkshop(VehicleScene scene, UUID id) {
        this.scene = scene;
        this.id = id;
        this.spec = scene.onClient(id, VehicleEntity::spec);
    }

    /**
     * Puts a new body down with a real click on the ground 2.5 blocks ahead, and checks where it
     * stands.
     */
    static VehicleWorkshop place(
            VehicleScene scene, VehicleKind kind, ItemStack body, Vec3 feet, float yaw) {
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        Vec3 click = feet.add(ahead.scale(2.5));
        scene.ownView(CameraType.FIRST_PERSON);
        scene.input.put(Map.of(0, body));
        scene.stand(feet, click);
        scene.until(
                "the crosshair is on the ground",
                AIM_LIMIT_TICKS,
                client ->
                        client.hitResult instanceof BlockHitResult hit
                                && hit.getType() == HitResult.Type.BLOCK
                                && hit.getDirection() == Direction.UP);
        Vec3 aimed =
                scene.context.computeOnClient(
                        client -> ((BlockHitResult) client.hitResult).getLocation());
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        scene.input.sync();

        UUID id =
                scene.world
                        .getServer()
                        .computeOnServer(server -> {
                            List<Entity> found = new ArrayList<>();
                            for (Entity entity : server.overworld().getAllEntities()) {
                                if (entity.getType() == kind.entityType()) {
                                    found.add(entity);
                                }
                            }
                            require(
                                    found.size() == 1,
                                    "The click made " + found.size() + " of " + kind);
                            return found.getFirst().getUUID();
                        });
        scene.await(id);
        VehicleWorkshop made = new VehicleWorkshop(scene, id);
        made.checkPlace(aimed, ahead, yaw);
        return made;
    }

    private void checkPlace(Vec3 click, Vec3 ahead, float playerYaw) {
        boolean looksAway = scene.onClient(id, car -> car.kind() == VehicleKind.JEEP);
        double nearEnd = looksAway ? 3.09 : 1.63;
        Vec3 wanted = click.add(ahead.scale(nearEnd));
        Vec3 place = scene.onServer(id, Entity::position);
        scene.check(
                place.distanceTo(wanted) < 0.05,
                "The new body stands at " + place + ", not at " + wanted);
        float yaw = scene.onServer(id, Entity::getYRot);
        float wantedYaw = looksAway ? playerYaw : playerYaw + 180;
        scene.check(
                Mth.degreesDifferenceAbs(yaw, wantedYaw) < 1,
                "The new body has the yaw " + yaw + ", not " + wantedYaw);
        scene.check(parts() == 1, "A new body has the parts " + parts());
        scene.check(!touchesPlayer(0), "The player stands in the new body");
    }

    /** Returns whether a solid piece meets the player's box, made larger by this much. */
    boolean touchesPlayer(double larger) {
        return scene.onClient(
                id,
                car -> {
                    Player player = Minecraft.getInstance().player;
                    AABB box = player.getBoundingBox().inflate(larger);
                    int pieces = car.spec().sections().size();
                    for (int index = 0; index < pieces; index++) {
                        VehicleSectionEntity piece = car.section(index);
                        require(piece != null, "The client lacks piece " + index);
                        if (piece.getBoundingBox().intersects(box)) {
                            return true;
                        }
                    }
                    return false;
                });
    }

    /** Returns how far to the left of the vehicle's middle the player stands. */
    double playerLeft() {
        return scene.onClient(
                id,
                car -> {
                    Vec3 way = Minecraft.getInstance().player.position().subtract(car.position());
                    return VehicleSpec.leftOf(way.x, way.z, car.getYRot());
                });
    }

    // ---- What it has ----

    /** Returns the parts, after a check that both sides have the same. */
    int parts() {
        int server = scene.onServer(id, VehicleEntity::parts);
        int client = scene.onClient(id, VehicleEntity::parts);
        require(server == client, "The server has the parts " + server + ", not " + client);
        return server;
    }

    void checkFinished() {
        scene.check(
                parts() == spec.allParts() && scene.onClient(id, VehicleEntity::isComplete),
                "The finished vehicle has the parts " + parts());
        checkOnGround("the finished vehicle");
    }

    void checkPaint(int wanted, String when) {
        int server = scene.onServer(id, VehicleEntity::paint);
        int client = scene.onClient(id, VehicleEntity::paint);
        scene.check(
                server == wanted && client == wanted,
                "The paint "
                        + when
                        + " is "
                        + server
                        + " on the server and "
                        + client
                        + " on the client, not "
                        + wanted);
    }

    void checkRoof(int variation, String texture) {
        int server = scene.onServer(id, VehicleEntity::variation);
        int client = scene.onClient(id, VehicleEntity::variation);
        String drawn = drawn().model().type().toString();
        scene.check(
                server == variation && client == variation && drawn.contains(texture),
                "Roof " + server + ", " + client + " in place of " + variation + ": " + drawn);
    }

    // ---- What is drawn ----

    DrawnVehicle drawn() {
        return scene.drawn(id);
    }

    double top() {
        Pass model = drawn().model();
        double top = Double.NEGATIVE_INFINITY;
        for (int corner = 0; corner < model.size(); corner++) {
            top = Math.max(top, model.up(corner));
        }
        return top;
    }

    void checkOnGround(String what) {
        double lowest = lowest(drawn().model());
        scene.check(
                Math.abs(lowest) < GROUND_TOLERANCE,
                "The lowest corner of " + what + " is " + lowest + " blocks above the ground");
    }

    private static double lowest(Pass pass) {
        double lowest = Double.POSITIVE_INFINITY;
        for (int corner = 0; corner < pass.size(); corner++) {
            lowest = Math.min(lowest, pass.up(corner));
        }
        return lowest;
    }

    /** Returns how far the drawn model reaches to the left and to the right. */
    double[] sides() {
        Pass model = drawn().model();
        double[] sides = {0, 0};
        for (int corner = 0; corner < model.size(); corner++) {
            sides[0] = Math.max(sides[0], model.left(corner));
            sides[1] = Math.max(sides[1], -model.left(corner));
        }
        return sides;
    }

    /**
     * Waits until exactly these doors stand open. A door takes 4 ticks to open, stays open for 17
     * and closes in 4.
     *
     * @param shut how far the model reaches with shut doors, from {@link #sides}
     */
    void awaitDoors(double[] shut, boolean left, boolean right) {
        double[] now = sides();
        for (int tick = 0; tick < DOOR_LIMIT_TICKS && !doorsAre(shut, now, left, right); ) {
            scene.context.waitTick();
            now = sides();
            tick++;
        }
        scene.check(
                doorsAre(shut, now, left, right),
                "The doors stand out by "
                        + (now[0] - shut[0])
                        + " on the left and "
                        + (now[1] - shut[1])
                        + " on the right; open must be: left "
                        + left
                        + ", right "
                        + right);
    }

    private static boolean doorsAre(double[] shut, double[] now, boolean left, boolean right) {
        return doorIs(now[0] - shut[0], left) && doorIs(now[1] - shut[1], right);
    }

    /**
     * Fully open, the left door stands out by 0.60 over the mirrors and the right one by 0.56; a
     * shut one is flush.
     */
    private static boolean doorIs(double outward, boolean open) {
        return open ? outward > 0.5 : Math.abs(outward) < 0.05;
    }

    void checkColour(DrawnVehicle drawn, String mask, int argb) {
        List<Pass> passes = drawn.passes(mask);
        scene.check(
                passes.size() == 1
                        && passes.getFirst().size() > 0
                        && passes.getFirst().colour(0) == argb,
                mask
                        + " is drawn "
                        + passes.size()
                        + " times, not once in "
                        + Integer.toHexString(argb));
    }

    // ---- What the player does ----

    void hold(ItemStack stack) {
        scene.input.put(Map.of(0, stack));
    }

    /** Stands beside the vehicle at the height of the ground and aims at a point of it. */
    private void aim(VehicleSpec.Point target, double standLeft) {
        scene.ownView(CameraType.FIRST_PERSON);
        scene.stand(scene.point(id, target.forward(), standLeft, 0), at(target));
        awaitAim();
    }

    /** Waits until the crosshair is on the solid body. */
    void awaitAim() {
        scene.until(
                "the crosshair is on the vehicle",
                AIM_LIMIT_TICKS,
                client ->
                        client.hitResult instanceof EntityHitResult hit
                                && hit.getEntity() instanceof VehicleSectionEntity piece
                                && piece.parent() == VehicleScene.vehicle(client.level, id));
    }

    /** Uses an item on a point of the vehicle with the real mouse button. */
    void click(ItemStack stack, VehicleSpec.Point target, double standLeft) {
        hold(stack);
        aim(target, standLeft);
        press();
    }

    private void press() {
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        scene.input.sync();
    }

    /** Dyes the body with a click on its side behind the rear wheel, where no other zone is. */
    void dyeSide(Item dye) {
        click(new ItemStack(dye), new VehicleSpec.Point(-2.45, 1.04, 1.4), 3.4);
    }

    void clickWrench() {
        click(new ItemStack(VehicleInit.WRENCH.get()), new VehicleSpec.Point(-1.0, 1.05, 1.0), 3.4);
    }

    /**
     * Puts a door on with a click at its own side. It shows see-through on that side first.
     *
     * @param item the door of this kind of vehicle
     * @param left whether it is the left door
     * @param door a point of the left door
     * @param shot a picture of the see-through door, or null
     */
    void addDoor(Item item, boolean left, VehicleSpec.Point door, @Nullable Shot shot) {
        int side = left ? 1 : -1;
        VehicleSpec.Point target =
                new VehicleSpec.Point(door.forward(), side * door.left(), door.up());
        Pass ghost = add(item, target, spec.doorBit(left), shot);
        double outward = side * mean(ghost, 1);
        scene.check(
                Math.abs(mean(ghost, 0) - door.forward()) < 0.5
                        && Math.abs(outward - door.left()) < 0.4,
                "The see-through door of the "
                        + (left ? "left" : "right")
                        + " side stands at "
                        + mean(ghost, 0)
                        + " ahead and "
                        + mean(ghost, 1)
                        + " left");
    }

    void addWheel(int wheel, double aimUp, @Nullable Shot shot) {
        double forward = spec.wheelForward()[wheel];
        double left = spec.wheelLeft()[wheel];
        VehicleSpec.Point target =
                new VehicleSpec.Point(forward, left + Math.signum(left) * 0.2, aimUp);
        Pass ghost = add(VehicleInit.WHEEL.get(), target, 1 + wheel, shot);
        scene.check(
                Math.abs(mean(ghost, 0) - forward) < 0.1 && Math.abs(mean(ghost, 1) - left) < 0.25,
                "The see-through wheel "
                        + wheel
                        + " stands at "
                        + mean(ghost, 0)
                        + " ahead and "
                        + mean(ghost, 1)
                        + " left");
        scene.check(
                Math.abs(lowest(ghost)) < GROUND_TOLERANCE,
                "The see-through wheel stands " + lowest(ghost) + " above the ground");
    }

    /**
     * Puts a part on: it shows see-through first and is drawn solid after the click.
     *
     * @param item the part
     * @param target where he aims, on the side where he stands
     * @param bit the bit that the click must add to the parts
     * @param shot a picture of the see-through part, or null
     * @return the see-through part
     */
    Pass add(Item item, VehicleSpec.Point target, int bit, @Nullable Shot shot) {
        int partsBefore = parts();
        double standLeft = Math.signum(target.left()) * 3.9;
        hold(ItemStack.EMPTY);
        aim(target, standLeft);
        scene.context.waitTicks(2);
        DrawnVehicle before = drawn();
        scene.check(before.corners(GHOST) == 0, "A part shows with an empty hand");

        hold(new ItemStack(item));
        scene.context.waitTicks(1);
        DrawnVehicle offered = drawn();
        Pass ghost = checkGhost(offered, item + " for bit " + bit, ORANGE);
        if (shot != null) {
            take(shot, target, ORANGE);
            aim(target, standLeft);
        }
        press();
        scene.check(
                parts() == (partsBefore | 1 << bit),
                item + " made the parts " + parts() + " of " + partsBefore + ", bit " + bit);

        hold(ItemStack.EMPTY);
        scene.context.waitTicks(2);
        DrawnVehicle after = drawn();
        scene.check(after.corners(GHOST) == 0, "A part still shows after the click");
        int added = after.model().size() - before.model().size();
        scene.check(
                added == ghost.size() && before.model().size() == offered.model().size(),
                item
                        + " added "
                        + added
                        + " corners to the model; the see-through part has "
                        + ghost.size());
        // The first wheel lifts the whole body too, and that has its own check.
        boolean bodyRises = partsBefore == 1;
        checkSamePlace(before.model(), after.model(), ghost, bodyRises, item.toString());
        return ghost;
    }

    /**
     * Holds a part that has no room: it shows see-through in red, and the click puts nothing on.
     *
     * @param item the part
     * @param target where he aims, on the side where he stands
     * @param shot a picture of the see-through part
     */
    void refuse(Item item, VehicleSpec.Point target, Shot shot) {
        int partsBefore = parts();
        hold(new ItemStack(item));
        aim(target, Math.signum(target.left()) * 3.9);
        scene.context.waitTicks(2);
        checkGhost(drawn(), item + " with no room", RED);
        take(shot, target, RED);
        aim(target, Math.signum(target.left()) * 3.9);
        press();
        scene.check(parts() == partsBefore, item + " went on with no room: " + parts());
    }

    /**
     * The solid part stands where the see-through one stood. The model lists its corners bone by
     * bone, so the new ones are found through the sum of all corners.
     */
    private void checkSamePlace(
            Pass before, Pass after, Pass ghost, boolean bodyRises, String what) {
        int added = after.size() - before.size();
        double ahead = (sum(after, 0) - sum(before, 0)) / added - mean(ghost, 0);
        double left = (sum(after, 1) - sum(before, 1)) / added - mean(ghost, 1);
        double up = (sum(after, 2) - sum(before, 2)) / added - mean(ghost, 2);
        scene.check(
                Math.abs(ahead) < 0.05
                        && Math.abs(left) < 0.05
                        && (bodyRises || Math.abs(up) < 0.05),
                what
                        + " is solid at another place than see-through (ahead, left, up): "
                        + new Vec3(ahead, left, up));
    }

    /** A see-through part shows only while he aims, so he looks from there with a long reach. */
    private void take(Shot shot, VehicleSpec.Point target, String colour) {
        longReach(scene, true);
        scene.hover(at(shot.eye()), at(target));
        awaitAim();
        scene.context.waitTicks(2);
        checkGhost(drawn(), shot.name(), colour);
        scene.picture(shot.name());
        longReach(scene, false);
    }

    private Vec3 at(VehicleSpec.Point point) {
        return scene.point(id, point.forward(), point.left(), point.up());
    }

    /** Requires one see-through part, in {@link #ORANGE} or {@link #RED}, and returns it. */
    private Pass checkGhost(DrawnVehicle drawn, String what, String colour) {
        List<Pass> ghosts = drawn.passes(GHOST);
        require(
                ghosts.size() == 1 && ghosts.getFirst().size() > 0,
                ghosts.size() + " see-through parts for " + what);
        Pass ghost = ghosts.getFirst();
        scene.check(
                ARGB.alpha(ghost.colour(0)) == GHOST_ALPHA,
                what + " shows with the opacity " + ARGB.alpha(ghost.colour(0)));
        scene.check(ghost.type().toString().contains(colour), what + " shows as " + ghost);
        return ghost;
    }

    /**
     * As {@link #checkGhost(DrawnVehicle, String, String)}, orange, with the place of its middle.
     */
    void checkGhost(DrawnVehicle drawn, String what, double forward, double left) {
        Pass ghost = checkGhost(drawn, what, ORANGE);
        scene.check(
                Math.abs(mean(ghost, 0) - forward) < 0.1 && Math.abs(mean(ghost, 1) - left) < 0.25,
                what + " shows at " + mean(ghost, 0) + ", " + mean(ghost, 1));
    }

    // ---- The pictures ----

    void pictureFromFront(String name) {
        hold(ItemStack.EMPTY);
        boolean isJeep = spec == VehicleSpec.JEEP;
        scene.watch(
                isJeep ? scene.point(id, 4.4, 4.4, 3.4) : scene.point(id, 7.4, 8.4, 5.2),
                isJeep ? scene.point(id, 0, 0, 0.9) : scene.point(id, -3.6, 0, 1.3));
        // The far ground is in these pictures too.
        scene.settle();
        scene.picture(name);
        scene.ownView(CameraType.FIRST_PERSON);
    }

    /**
     * Looks under the vehicle from the side: the game lays its round shadow on the stone, and the
     * same moment with the option "Entity Shadows" off has none.
     */
    void checkShadow(String name) {
        scene.watch(scene.point(id, 0, 6.5, 0.9), scene.point(id, 0, 0, 0.6));
        scene.context.waitTicks(3);
        int[][] seen = new int[2][];
        int[] pieces = new int[2];
        List<CompletableFuture<Void>> open = new ArrayList<>();
        scene.context.runOnClient(client -> {
            VehicleEntity car = VehicleScene.vehicle(client.level, id);
            var option = client.options.entityShadows();
            boolean before = option.get();
            try {
                for (int with = 1; with >= 0; with--) {
                    int slot = with;
                    option.set(with == 1);
                    open.add(
                            VehicleScene.shoot(client, 1, image -> seen[slot] = image.getPixels()));
                    pieces[slot] = DrawnVehicle.of(client, car, 1).shadowPieces();
                }
            } finally {
                option.set(before);
            }
        });
        scene.finish(open);
        scene.picture(name);
        scene.ownView(CameraType.FIRST_PERSON);

        int darker = 0;
        for (int i = 0; i < seen[0].length; i++) {
            if (ARGB.green(seen[0][i]) - ARGB.green(seen[1][i]) >= 4) {
                darker++;
            }
        }
        scene.check(
                pieces[1] > 0 && pieces[0] == 0,
                name + ": " + pieces[1] + " pieces of shadow, and " + pieces[0] + " with none");
        scene.check(darker >= 300, name + ": the shadow darkens " + darker + " pixels");
    }

    /** The middle of a picture is far from the vehicle, and a see-through part needs an aim. */
    static void longReach(VehicleScene scene, boolean isLong) {
        scene.input.command(
                "attribute "
                        + scene.playerName()
                        + " minecraft:entity_interaction_range base "
                        + (isLong ? "set 16" : "reset"));
    }

    /** Returns the mean of the corners of a pass: 0 = ahead, 1 = left, 2 = up. */
    static double mean(Pass pass, int axis) {
        return sum(pass, axis) / pass.size();
    }

    private static double sum(Pass pass, int axis) {
        double sum = 0;
        for (int corner = 0; corner < pass.size(); corner++) {
            sum +=
                    switch (axis) {
                        case 0 -> pass.forward(corner);
                        case 1 -> pass.left(corner);
                        default -> pass.up(corner);
                    };
        }
        return sum;
    }

    /**
     * A picture that the player takes with his own eyes.
     *
     * @param name the name of the picture
     * @param eye where his eyes are, from the vehicle
     */
    record Shot(String name, VehicleSpec.Point eye) {
        /**
         * Makes a picture of a wheel from its own side, 1 for the left one and -1 for the right.
         */
        static Shot besideWheel(String name, double forward, int side) {
            return new Shot(
                    name, new VehicleSpec.Point(forward + Math.signum(forward), 5.6 * side, 2.6));
        }
    }
}
