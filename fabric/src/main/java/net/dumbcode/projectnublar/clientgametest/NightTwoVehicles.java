package net.dumbcode.projectnublar.clientgametest;

import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.BodyLight;
import net.dumbcode.projectnublar.client.vehicle.HeadlightField;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/**
 * The lights key of one Jeep and the other Jeep 8 blocks ahead of it, at night (F1.15, V1, PT35).
 * For each press the log gets what the client knows and draws of both. The key must change neither
 * the lamps nor the light on the body of the other one.
 */
final class NightTwoVehicles {
    private static final double BLOCKS_APART = 8.0;

    private final VehicleScene scene;

    NightTwoVehicles(VehicleScene scene) {
        this.scene = scene;
    }

    /**
     * What the client has of a vehicle.
     *
     * @param id the entity id
     * @param lights whether its synced bit of the lights is set
     * @param headLamps how strongly its headlight faces are drawn, 0 to 1
     * @param tailLamps the same for its rear lamps
     * @param ranked whether it is one of the vehicles that light the road
     * @param glow the least light on it while it has the real light, else 0
     * @param blockLight the block light that it is drawn with
     */
    private record Look(
            int id,
            boolean lights,
            double headLamps,
            double tailLamps,
            boolean ranked,
            int glow,
            int blockLight) {
        static Look at(Minecraft client, UUID vehicle) {
            VehicleEntity car = VehicleScene.vehicle(client.level, vehicle);
            DrawnLight drawn = new DrawnLight(DrawnVehicle.of(client, car, 1));
            EntityRenderState state = client.getEntityRenderDispatcher().extractEntity(car, 1);
            return new Look(
                    car.getId(),
                    car.flag(VehicleEntity.LIGHTS),
                    drawn.lamp("_lamps_head"),
                    drawn.lamp("_lamps_tail"),
                    HeadlightField.ranked(car),
                    HeadlightField.glow(car),
                    LightCoordsUtil.block(state.lightCoords));
        }

        /** Returns whether a player sees the same lamps and the same body. */
        boolean looksLike(Look other) {
            return lights == other.lights
                    && headLamps == other.headLamps
                    && tailLamps == other.tailLamps
                    && blockLight == other.blockLight;
        }
    }

    /** The other Jeep is empty first, and then a guest drives it. */
    void run() {
        NightVehicle own =
                NightVehicle.lit(scene, VehicleKind.JEEP, NightRoads.FLAT_X, NightRoads.START_Z);
        // The other Jeep is seen first with no beam on it.
        press(own.id, false);
        Vec3 at =
                new Vec3(
                        NightRoads.FLAT_X,
                        VehicleScene.GROUND_Y,
                        NightRoads.START_Z + BLOCKS_APART);
        UUID other = scene.place(VehicleKind.JEEP, at, 0, 1);
        scene.context.waitTicks(10);
        withBothSettings(own.id, other, "empty");
        scene.seat(other, 0, scene.guest("OtherDriver", at.add(6, 0, 0)));
        NightRoads.awaitLights(scene, other, true);
        withBothSettings(own.id, other, "with a driver");
    }

    private void withBothSettings(UUID own, UUID other, String who) {
        for (int cars : new int[] {4, 1}) {
            try (Restore _ = scene.setting("headlight_cars", cars)) {
                scene.context.waitTicks(10);
                String what = "the other Jeep " + who + ", headlight_cars " + cars;
                boolean isSame = pressTwice(own, other, what + ", rule on");
                // With one car in the setting the light goes on to the other driver: its limit.
                boolean lightGoesOver = cars == 1 && scene.onClient(other, NightTwoVehicles::isLit);
                scene.check(isSame || lightGoesOver, "the lights key changes " + what);
                scene.context.runOnClient(client -> BodyLight.switchOffForTests(true));
                try {
                    pressTwice(own, other, what + ", rule off");
                } finally {
                    scene.context.runOnClient(client -> BodyLight.switchOffForTests(false));
                }
            }
        }
    }

    private static boolean isLit(VehicleEntity vehicle) {
        return vehicle.flag(VehicleEntity.LIGHTS);
    }

    /** Switches the own lights on and off, and returns whether the other Jeep looks the same. */
    private boolean pressTwice(UUID own, UUID other, String what) {
        Look before = log(own, other, what + ", own lights off");
        press(own, true);
        Look lit = log(own, other, what + ", own lights on");
        press(own, false);
        Look after = log(own, other, what + ", own lights off again");
        return before.looksLike(lit) && before.looksLike(after);
    }

    private void press(UUID own, boolean areOnThen) {
        scene.context.getInput().pressKey(VehicleKeys.LIGHTS);
        NightRoads.awaitLights(scene, own, areOnThen);
    }

    private Look log(UUID own, UUID other, String what) {
        int cells = NightRoads.lightBlocks(scene, -10, 50).size();
        Look mine = look(own);
        Look others = look(other);
        Constants.LOG.info(
                "{}, two Jeeps, {}: {} cells; own {}; other {}",
                NightDriverView.LOG_NAME,
                what,
                cells,
                mine,
                others);
        return others;
    }

    private Look look(UUID vehicle) {
        return scene.context.computeOnClient(client -> Look.at(client, vehicle));
    }
}
