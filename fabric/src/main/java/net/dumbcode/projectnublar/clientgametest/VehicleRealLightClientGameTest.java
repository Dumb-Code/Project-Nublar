package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.clientgametest.DrawnLight.Spot;
import net.dumbcode.projectnublar.clientgametest.DrawnVehicle.Pass;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F4.3, scene 3, second of three: the real light of the headlights on the road, on a wall and on an
 * animal, and what a wall and a hill do to both lights. {@link VehicleNightClientGameTest} has the
 * look of the lamps and of the open road, and says what every picture with light on the road must
 * not show.
 *
 * <p>Every picture is taken at night and exists twice, with {@code jeep} and with {@code truck}:
 *
 * <ul>
 *   <li>{@code f43_night_jeep_wall_above}, {@code _wall_driver}: a stone wall 8 blocks ahead, seen
 *       from above and from the driver's seat. The road before it and the wall itself are lit; the
 *       dashboard may hide the road from the driver. Behind the wall the road is as dark as beside
 *       the light: no soft light and no steps of the game's own light. (From above, the wall hides
 *       the first 7 blocks behind it.) A weaker light on the top of the wall is right.
 *   <li>{@code f43_night_jeep_half_wall_above}: only the left half of the wall stands, and the real
 *       light is off. At the right the soft light runs on past the wall; behind the wall, on the
 *       left, the road is dark. Farther behind it the edge of the light may step over to the left
 *       by one or two blocks: that is known and right.
 *   <li>{@code f43_night_jeep_wall_near}: from behind and to the left, the vehicle stands 2 blocks
 *       before the wall. The wall right ahead of the lamps is clearly lit.
 *   <li>{@code f43_night_jeep_hill_side}: the vehicle stands at the right, and a hill of steps lies
 *       across the road. The slope that faces the vehicle is lit softly, weaker toward its top. The
 *       other slope and the road behind the hill, at the left, are as dark as the land beside the
 *       light: no bright patch at the foot. A very faint trace on the highest step of the other
 *       slope is right.
 * </ul>
 *
 * <p>The code reads the block light of the client: on the road, across the border of a chunk
 * section, before a wall, behind it, behind a hill and at the eyes of a cow, with each setting and
 * after the driver and the vehicle are gone. It also takes light blocks away as a server can, and
 * requires that none is left behind in the end. A spectator gets the light of the vehicle that is
 * nearest to the player whose eyes he looks through.
 */
public final class VehicleRealLightClientGameTest implements FabricClientGameTest {
    /** The real light alone lights a place with 8 or more, under the soft light with 5 or more. */
    private static final int LIT = 8;

    private static final int LIT_UNDER_SOFT = 5;

    /** The light engine of the client is through within a few ticks. */
    private static final int SETTLE_TICKS = 20;

    private static final int HEAL_TICKS = 10;
    private static final int GROUND = VehicleScene.GROUND_Y;
    private static final Vec3 START = new Vec3(NightRoads.FLAT_X, GROUND, NightRoads.START_Z);

    /** The place at the middle of the wall road, one block up, at a row of blocks. */
    private static BlockPos onTheWallRoad(int z) {
        return new BlockPos((int) NightRoads.WALL_X, GROUND + 1, z);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world);
                Restore _ = scene.setting("headlight_real_light", true);
                Restore _ = scene.setting("headlight_soft_light", true)) {
            scene.stand(new Vec3(-8, GROUND, 0), new Vec3(0, GROUND, 0));
            NightRoads.flat(scene);
            NightRoads.wall(scene);
            NightRoads.bank(scene);
            scene.input.command("time set midnight");
            for (VehicleKind kind : VehicleKind.values()) {
                RealLight real = new RealLight(scene, kind);
                real.part("the light on the road and on a cow", real::onTheRoad);
                real.part("the light after the vehicle has passed", real::driveAway);
                real.part("the light before a wall", real::beforeTheWall);
                real.part("the pictures of the wall", real::wall);
                real.part("the wall 2 blocks ahead", real::nearWall);
                real.part("the dark side of a hill", real::behindAHill);
            }
            RealLight jeep = new RealLight(scene, VehicleKind.JEEP);
            jeep.part("cells that the game takes away", jeep::heal);
            jeep.part("no light is left behind", jeep::leaveNothing);
            jeep.part("the eyes of another player", jeep::throughOtherEyes);
            scene.report();
        }
    }

    /** What the server can send to a player. */
    @FunctionalInterface
    private interface Message {
        Packet<ClientGamePacketListener> of(ServerLevel level);
    }

    /** One kind of vehicle and the block light that the client has of it. */
    private static final class RealLight {
        private final VehicleScene scene;
        private final VehicleKind kind;
        private final String name;

        RealLight(VehicleScene scene, VehicleKind kind) {
            this.scene = scene;
            this.kind = kind;
            this.name = NightVehicle.name(kind);
        }

        void part(String what, Runnable steps) {
            NightRoads.part(scene, name + ": " + what, steps);
        }

        // ---- The light at the places ahead ----

        /** Returns the places on the flat road that must be lit. The vehicle stands at z 0.5. */
        private static Map<String, BlockPos> roadPlaces() {
            Map<String, BlockPos> places = new LinkedHashMap<>();
            places.put("above the road 10 blocks ahead", new BlockPos(0, GROUND, 10));
            // The chunk sections meet between z 15 and z 16.
            places.put("across the border of a chunk section", new BlockPos(0, GROUND + 1, 16));
            return places;
        }

        void onTheRoad() {
            // Beside the middle, ten blocks ahead, so its eyes are in no cell of the light.
            UUID cow = NightRoads.animal(scene, EntityTypes.COW, new Vec3(1.5, GROUND, 10.5), 180);
            Map<String, BlockPos> places = roadPlaces();
            places.put(
                    "at the eyes of the cow",
                    scene.context.computeOnClient(client ->
                            BlockPos.containing(client.level.getEntity(cow).getEyePosition())));
            stand(START, places, Map.of());
        }

        void beforeTheWall() {
            // The second and the third light of the Jeep would stand behind the wall.
            Map<String, BlockPos> behind =
                    Map.of(
                            "2 blocks behind the wall", onTheWallRoad(NightRoads.WALL_Z + 2),
                            "8 blocks behind the wall", onTheWallRoad(NightRoads.WALL_Z + 8));
            stand(
                    new Vec3(NightRoads.WALL_X, GROUND, NightRoads.START_Z),
                    Map.of("before the wall", onTheWallRoad(NightRoads.WALL_Z - 1)),
                    behind);
        }

        /**
         * A vehicle stands with its lights on: with each setting, then with no driver, then gone.
         *
         * @param places the places that must be lit
         * @param behindTheWall the places that must stay as they are; empty where no wall stands
         */
        private void stand(
                Vec3 at, Map<String, BlockPos> places, Map<String, BlockPos> behindTheWall) {
            scene.stand(at.add(6, 0, 0), at);
            scene.settle();
            Map<String, Integer> dark = read(places);
            scene.check(
                    dark.values().stream().allMatch(light -> light < LIT_UNDER_SOFT),
                    "The road is not dark before the vehicle comes: " + dark);
            Map<String, Integer> darkBehind = read(behindTheWall);

            try (Restore _ = scene.setting("headlight_real_light", true);
                    Restore _ = scene.setting("headlight_soft_light", false)) {
                UUID id = NightVehicle.lit(scene, kind, at).id;
                awaitLit(places, LIT, "the real light alone");
                checkBehind(behindTheWall, darkBehind, "the real light alone");
                try (Restore _ = scene.setting("headlight_soft_light", true)) {
                    scene.context.waitTicks(SETTLE_TICKS);
                    awaitLit(places, LIT_UNDER_SOFT, "the real light under the soft one");
                    checkBehind(behindTheWall, darkBehind, "the real light under the soft one");
                }
                try (Restore _ = scene.setting("headlight_real_light", false)) {
                    awaitDark(places, dark, "with the setting off");
                    scene.context.waitTicks(SETTLE_TICKS);
                    scene.check(
                            scene.onClient(id, car -> car.flag(VehicleEntity.LIGHTS)),
                            "The lights went off by themselves");
                    awaitDark(places, dark, "with the setting still off");
                }
                awaitLit(places, LIT, "the real light, on again");
                scene.getOut();
                awaitDark(places, dark, "after the driver got out");
                scene.seat(id, 0);
                NightRoads.awaitLights(scene, id, true);
                awaitLit(places, LIT, "the next drive");
                scene.discard(id);
                awaitDark(places, dark, "after the vehicle is gone");
            }
            checkNoLightBlocks("after the vehicle is gone");
        }

        /** Behind a wall there is no light block, and the light there is as before. */
        private void checkBehind(
                Map<String, BlockPos> places, Map<String, Integer> dark, String when) {
            if (places.isEmpty()) {
                return;
            }
            // Longer than a light needs to get over the wall.
            scene.context.waitTicks(5);
            Map<String, Integer> now = read(places);
            scene.check(
                    now.equals(dark),
                    name + ", " + when + ": behind the wall is " + now + ", not " + dark);
            List<BlockPos> before = NightRoads.lightBlocks(scene, -10, NightRoads.WALL_Z - 1);
            List<BlockPos> behind = NightRoads.lightBlocks(scene, NightRoads.WALL_Z, 40);
            scene.check(
                    before.size() == 1 && behind.isEmpty(),
                    name
                            + ", "
                            + when
                            + ": light before the wall "
                            + before
                            + ", behind "
                            + behind);
        }

        /** A vehicle drives over the lit places and away: they are dark again. */
        void driveAway() {
            Map<String, BlockPos> places = roadPlaces();
            scene.stand(START.add(6, 0, 0), START);
            scene.settle();
            Map<String, Integer> dark = read(places);
            try (Restore _ = scene.setting("headlight_real_light", true);
                    Restore _ = scene.setting("headlight_soft_light", false)) {
                UUID id = NightVehicle.lit(scene, kind, START).id;
                awaitLit(places, LIT, "before the drive");
                scene.hold(VehicleKeys.GAS);
                scene.until(
                        "the vehicle has passed",
                        400,
                        client -> VehicleScene.vehicle(client.level, id).getZ() > 45);
                awaitDark(places, dark, "after the vehicle has passed");
                scene.check(
                        !NightRoads.lightBlocks(scene, 20, 90).isEmpty(),
                        "The driven vehicle has no light ahead of it");
            }
        }

        private Map<String, Integer> read(Map<String, BlockPos> places) {
            Map<String, Integer> light = new LinkedHashMap<>();
            places.forEach((place, pos) -> light.put(place, light(pos)));
            return light;
        }

        /** Returns the block light of a cell on the client. */
        private int light(BlockPos pos) {
            return scene.context.computeOnClient(client -> light(client, pos));
        }

        private static int light(Minecraft client, BlockPos pos) {
            return client.level.getBrightness(LightLayer.BLOCK, pos);
        }

        private void awaitLit(Map<String, BlockPos> places, int least, String when) {
            Map<String, Integer> now = read(places);
            for (int tick = 0; tick < SETTLE_TICKS && !isLit(now, least); tick++) {
                scene.context.waitTick();
                now = read(places);
            }
            scene.check(
                    isLit(now, least),
                    name + ", " + when + ": the light is " + now + ", not " + least + " or more");
        }

        private static boolean isLit(Map<String, Integer> light, int least) {
            return light.values().stream().allMatch(value -> value >= least);
        }

        private void awaitDark(
                Map<String, BlockPos> places, Map<String, Integer> dark, String when) {
            Map<String, Integer> now = read(places);
            for (int tick = 0; tick < SETTLE_TICKS && !now.equals(dark); tick++) {
                scene.context.waitTick();
                now = read(places);
            }
            scene.check(
                    now.equals(dark),
                    name + ", " + when + ": the light is " + now + ", not " + dark);
        }

        private void checkNoLightBlocks(String when) {
            List<BlockPos> left = List.of();
            for (int tick = 0; tick < SETTLE_TICKS; tick++) {
                left = NightRoads.lightBlocks(scene, -40, 120);
                if (left.isEmpty()) {
                    return;
                }
                scene.context.waitTick();
            }
            scene.check(false, "Light blocks are left " + when + ": " + left);
        }

        // ---- The wall ----

        /** Both lights are on, as a player has them. */
        void wall() {
            NightVehicle car = NightVehicle.lit(scene, kind, NightRoads.WALL_X, NightRoads.START_Z);
            Pass pool = car.checkedPool("wall");
            double wall = NightRoads.WALL_Z + 0.5 - NightRoads.START_Z;
            car.checkSpot(pool, wall - 2, 0, 0, "before the wall");
            for (int left = -3; left <= 3; left += 3) {
                Spot behind = car.spot(pool, wall + 4, left);
                scene.check(
                        behind == null || behind.alpha() == 0,
                        name + ": the soft light goes through the wall: " + behind);
            }
            car.pictureFromAbove("wall_above", 0);
            car.pictureFromDriver("wall_driver", 5);
            halfWall(car, wall);
        }

        /** Takes the right half of the wall away: the light is not mirrored. */
        private void halfWall(NightVehicle car, double wall) {
            NightRoads.setWall(scene, Blocks.AIR.defaultBlockState(), 0);
            try (Restore _ = scene.setting("headlight_real_light", false)) {
                // A parked vehicle looks at the ground once per second.
                scene.context.waitTicks(30);
                Pass pool = car.checkedPool("half a wall");
                Spot left = car.spot(pool, wall + 4, 4);
                Spot right = car.spot(pool, wall + 4, -4);
                scene.check(
                        (left == null || left.alpha() == 0) && right != null && right.alpha() > 0.1,
                        name
                                + ": behind the left half of a wall the light is "
                                + left
                                + ", and beside it "
                                + right);
                car.pictureFromAbove("half_wall_above", 0);
            } finally {
                NightRoads.setWall(scene, Blocks.STONE.defaultBlockState(), 0);
            }
        }

        /** Every light but the nearest would stand in the wall or behind it, and that one too. */
        void nearWall() {
            Map<String, BlockPos> places =
                    Map.of("before the near wall", onTheWallRoad(NightRoads.WALL_Z - 1));
            // Nearer to the wall a little light comes over its top.
            Map<String, BlockPos> behind =
                    Map.of("8 blocks behind the near wall", onTheWallRoad(NightRoads.WALL_Z + 8));
            double z = NightRoads.WALL_Z - 2 - kind.spec().nose();
            scene.stand(
                    new Vec3(NightRoads.WALL_X + 6, GROUND, z),
                    new Vec3(NightRoads.WALL_X, GROUND, z));
            scene.settle();
            Map<String, Integer> dark = read(behind);
            NightVehicle car;
            try (Restore _ = scene.setting("headlight_soft_light", false)) {
                car = NightVehicle.lit(scene, kind, NightRoads.WALL_X, z);
                awaitLit(places, LIT, "2 blocks before a wall");
                checkBehind(behind, dark, "2 blocks before a wall");
            }
            scene.context.waitTicks(SETTLE_TICKS);
            awaitLit(places, LIT_UNDER_SOFT, "2 blocks before a wall, under the soft light");
            car.picture(car.point(-2, 6, 4.5), car.point(car.spec.nose() + 2, 0, 1.5), "wall_near");
        }

        /**
         * A wall is dark behind it because it is one high step. A hill has steps of one block, and
         * each of them alone is a part of the road.
         */
        void behindAHill() {
            int x = (int) NightRoads.BANK_X;
            Map<String, BlockPos> behind =
                    Map.of(
                            "2 blocks behind the hill", new BlockPos(x, GROUND + 1, 24),
                            "8 blocks behind the hill", new BlockPos(x, GROUND + 1, 30));
            Vec3 at = new Vec3(NightRoads.BANK_X, GROUND, NightRoads.START_Z);
            scene.stand(at.add(6, 0, 0), at);
            scene.settle();
            Map<String, Integer> dark = read(behind);

            NightVehicle car = NightVehicle.lit(scene, kind, at);
            // A parked vehicle looks at the ground once per second.
            scene.context.waitTicks(30);
            Pass pool = car.checkedPool("hill");
            // Without light here the dark places behind the hill would say nothing.
            car.checkSpot(pool, 9, 0, 0, "on the road before the hill");
            car.checkSpot(pool, NightRoads.BANK_Z, 0, 1, "on the first step of the hill");
            checkUnlit(car, pool, 20, 0);
            for (int forward : new int[] {23, 26, 30}) {
                for (int left = -3; left <= 3; left += 3) {
                    checkUnlit(car, pool, forward, left);
                }
            }

            Map<String, Integer> now = read(behind);
            scene.check(
                    now.equals(dark),
                    name + ": the real light behind a hill is " + now + ", not " + dark);
            List<BlockPos> cells = NightRoads.lightBlocks(scene, 18, 40);
            scene.check(cells.isEmpty(), name + " has light blocks behind a hill: " + cells);
            car.picture(car.point(22, 16, 14), car.point(18, 0, 1), "hill_side");
        }

        /** Requires at most a tenth of the full soft light at a place. */
        private void checkUnlit(NightVehicle car, Pass pool, double forward, double left) {
            Spot spot = car.spot(pool, forward, left);
            scene.check(
                    spot == null || spot.alpha() <= 0.03,
                    name
                            + ": behind a hill, "
                            + forward
                            + " blocks ahead and "
                            + left
                            + " to the left, the soft light is "
                            + spot);
        }

        // ---- The light blocks ----

        /** The server sends a block, wipes the light of a section and puts a real block there. */
        void heal() {
            try (Restore _ = scene.setting("headlight_real_light", true);
                    Restore _ = scene.setting("headlight_soft_light", false)) {
                UUID id = NightVehicle.lit(scene, kind, START).id;
                scene.context.waitTicks(SETTLE_TICKS);
                List<BlockPos> cells = NightRoads.lightBlocks(scene, -10, 40);
                require(cells.size() == 3, "One vehicle has the light blocks " + cells);
                BlockPos cell = cells.get(1);
                BlockPos beside = cell.north();
                int bright = light(beside);
                require(bright >= LIT, "Beside a light block the light is " + bright);

                checkBack(
                        "a light block that the server overwrites with air",
                        beside,
                        bright,
                        level ->
                                new ClientboundBlockUpdatePacket(
                                        cell, Blocks.AIR.defaultBlockState()));
                checkBack(
                        "the light beside a light block, wiped by the server",
                        beside,
                        bright,
                        level ->
                                new ClientboundLightUpdatePacket(
                                        ChunkPos.containing(cell),
                                        level.getLightEngine(),
                                        null,
                                        null));

                setOnServer(cell, Blocks.STONE.defaultBlockState());
                scene.check(
                        scene.context.computeOnClient(
                                        client -> client.level.getBlockState(cell).is(Blocks.STONE))
                                && serverHas(cell, Blocks.STONE),
                        "A light block took the place of a block that the server put there");
                setOnServer(cell, Blocks.AIR.defaultBlockState());

                // The server's own light block can be the same as that of the headlights.
                BlockState same = blockOnClient(cell);
                require(same.is(Blocks.LIGHT), "The light block is not back, there is " + same);
                setOnServer(cell, same);
                scene.getOut();
                scene.discard(id);
                scene.context.waitTicks(2 * HEAL_TICKS);
                BlockState left = blockOnClient(cell);
                scene.check(
                        left == same,
                        "The vehicle took a light block of the server along, there is " + left);
                setOnServer(cell, Blocks.AIR.defaultBlockState());
            }
            checkNoLightBlocks("after the server changed them");
        }

        private BlockState blockOnClient(BlockPos pos) {
            return scene.context.computeOnClient(client -> client.level.getBlockState(pos));
        }

        private void setOnServer(BlockPos pos, BlockState block) {
            scene.change(level -> level.setBlock(pos, block, Block.UPDATE_CLIENTS));
            scene.context.waitTicks(2 * HEAL_TICKS);
        }

        private boolean serverHas(BlockPos pos, Block block) {
            return scene.world
                    .getServer()
                    .computeOnServer(server -> server.overworld().getBlockState(pos).is(block));
        }

        /**
         * Gives the client a packet that takes light away and requires that the light is back
         * within ten ticks. The client takes the packet here and not from the connection: so the
         * check sees the damage before the mod can mend it.
         */
        private void checkBack(String what, BlockPos place, int bright, Message message) {
            Packet<ClientGamePacketListener> packet =
                    scene.world
                            .getServer()
                            .computeOnServer(server -> message.of(server.overworld()));
            int damaged =
                    scene.context.computeOnClient(client -> {
                        packet.handle(client.getConnection());
                        client.level.update();
                        return light(client, place);
                    });
            require(damaged < bright, what + ": the packet took no light away, it is " + damaged);
            int ticks = 0;
            while (light(place) != bright && ticks <= HEAL_TICKS) {
                scene.context.waitTick();
                ticks++;
            }
            scene.check(
                    ticks <= HEAL_TICKS,
                    what + ": the light is " + light(place) + " after 10 ticks");
        }

        /** The player goes away and comes back, and the lit vehicle is taken apart. */
        void leaveNothing() {
            try (Restore _ = scene.setting("headlight_real_light", true)) {
                UUID id = NightRoads.place(scene, kind, START);
                VehicleGuest driver = scene.guest("Nightdriver", scene.point(id, 0, 6, 0));
                scene.seat(id, 0, driver);
                NightRoads.awaitLights(scene, id, true);
                checkOneVehicle("beside the vehicle");

                scene.stand(START.add(-VehicleScene.FORGET_BLOCKS, 0, 0), START);
                scene.until(
                        "the client forgets the vehicle",
                        200,
                        client -> client.level.getEntity(id) == null);
                comeBack(id);
                checkOneVehicle("after the player was away");

                scene.travel(Level.END, new Vec3(0, 100, 0), new Vec3(5, 100, 0));
                scene.context.waitTicks(SETTLE_TICKS);
                comeBack(id);
                checkOneVehicle("after a trip to the End");

                takeApart(id, driver);
            }
            checkNoLightBlocks("after the vehicle was taken apart");
        }

        /**
         * Only one vehicle may have light. The player stays beside the first Jeep, but looks
         * through the eyes of the driver of the second one, 40 blocks away: his client learns
         * nothing else when a spectator does so.
         */
        void throughOtherEyes() {
            try (Restore _ = scene.setting("headlight_real_light", true);
                    Restore _ = scene.setting("headlight_cars", 1)) {
                UUID watched = litWithGuest("Faraway", START.add(0, 0, 40));
                litWithGuest("Nearby", START);
                checkWhoIsLit(3, 0, "with his own eyes");

                scene.context.runOnClient(client ->
                        client.setCameraEntity(
                                VehicleScene.vehicle(client.level, watched).driver()));
                checkWhoIsLit(0, 3, "through the eyes of the other driver");

                scene.ownView(CameraType.FIRST_PERSON);
                checkWhoIsLit(3, 0, "with his own eyes again");
            }
        }

        private UUID litWithGuest(String driver, Vec3 at) {
            UUID id = NightRoads.place(scene, kind, at);
            scene.seat(id, 0, scene.guest(driver, scene.point(id, 0, 6, 0)));
            NightRoads.awaitLights(scene, id, true);
            return id;
        }

        /** Checks the light blocks ahead of the vehicle beside the player and of the far one. */
        private void checkWhoIsLit(int near, int far, String when) {
            scene.context.waitTicks(SETTLE_TICKS);
            List<BlockPos> ofTheNearOne = NightRoads.lightBlocks(scene, -10, 30);
            List<BlockPos> ofTheFarOne = NightRoads.lightBlocks(scene, 31, 90);
            scene.check(
                    ofTheNearOne.size() == near && ofTheFarOne.size() == far,
                    "He looks "
                            + when
                            + ": the near vehicle has the light "
                            + ofTheNearOne
                            + ", the far one "
                            + ofTheFarOne);
        }

        private void comeBack(UUID id) {
            scene.stand(START.add(6, 0, 0), START);
            scene.settle();
            scene.await(id);
            scene.context.waitTicks(SETTLE_TICKS);
        }

        private void checkOneVehicle(String when) {
            List<BlockPos> cells = NightRoads.lightBlocks(scene, -40, 90);
            scene.check(cells.size() == 3, "One vehicle, " + when + ", has the light " + cells);
        }

        /** One hit of a player in creative mode takes a vehicle apart once it is parked. */
        private void takeApart(UUID id, VehicleGuest driver) {
            scene.gameMode(GameType.CREATIVE);
            scene.stand(scene.point(id, 0, 3, 0), scene.point(id, 0, 1, 1));
            scene.until(
                    "the crosshair is on the vehicle",
                    SETTLE_TICKS,
                    client ->
                            client.hitResult instanceof EntityHitResult hit
                                    && hit.getEntity() instanceof VehicleSectionEntity);
            scene.change(level -> driver.stopRiding());
            // A vehicle that does not stand still yet takes no hit.
            scene.context.waitTicks(SETTLE_TICKS);
            scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            scene.until(
                    "the vehicle is gone",
                    SETTLE_TICKS,
                    client -> client.level.getEntity(id) == null);
        }
    }
}
