package net.dumbcode.projectnublar.clientgametest;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.vehicle.BodyLight;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.client.vehicle.VehicleView;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLights;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the driver sees at top speed with his lights on (F1.15, V1). Nothing in his view may flicker
 * because the real light of the headlights jumps on ahead of him: that can harm a player. Each
 * sheet has 20 views in a row, 60 in a second. For each sheet the code measures how much the mean
 * brightness of a few fixed patches changes from view to view, and writes it to the log.
 *
 * <p>The limit of a patch: with the real light it changes by at most 2 points more than without it.
 */
final class NightDriverView {
    /** Every line of the log that the result is read from starts with this. */
    static final String LOG_NAME = "Headlight gate";

    private static final int VIEWS = 20;
    private static final int FRAMES_PER_TICK = 3;

    /** The views have settled after so many ticks at top speed. */
    private static final int SETTLE_TICKS = 25;

    /** After a switch the cells of the headlights are laid or gone within five ticks. */
    private static final int SWITCH_TICKS = 10;

    /** The largest difference to the sheet without the real light, as a share of the mean. */
    private static final double LIMIT = 0.02;

    /** The patches are found for this view, in degrees. */
    private static final int FIELD_OF_VIEW = 70;

    /** The other Jeep drives this far ahead, in blocks: no slipstream comes from there. */
    private static final double CONVOY_BLOCKS = 12.0;

    /** The cars start this far back on the flat road: all sheets fit in before its kerb. */
    private static final double BEHIND_START = 25.0;

    private static final double START = NightRoads.START_Z - BEHIND_START;

    /** The farthest patch and the farthest light of the headlights lie nearer than this. */
    private static final double VIEW_BLOCKS = 30.0;

    private static final int CUT_WIDTH = 840;
    private static final int CUT_HEIGHT = 480;

    private final VehicleScene scene;
    private final VehicleKind kind;
    private final String name;

    NightDriverView(VehicleScene scene, VehicleKind kind) {
        this.scene = scene;
        this.kind = kind;
        this.name = NightVehicle.name(kind);
    }

    /** What a patch shows. The first ones are drawn with the light on the vehicle. */
    private enum Patch {
        /** The stand on the hood of the Jeep. The driver of the truck does not see its nose. */
        HOOD(30, 12),
        DASHBOARD(120, 50),
        /** The left arm, just behind the hand. */
        HAND(30, 60),
        /** The road where the driver sees its brightest part, over the hood. */
        LAMP_GLOW(80, 12),
        ROAD_NEAR(70, 10),
        ROAD_FAR(60, 8),
        /** The spare wheel at the tail of the Jeep ahead. */
        CAR_AHEAD(44, 44),
        /** The white block on the head of its driver, between the bars of the roof. */
        RIDER_AHEAD(12, 10);

        private final int width;
        private final int height;

        Patch(int width, int height) {
            this.width = width;
            this.height = height;
        }

        private boolean isOnVehicle() {
            return this == HOOD || this == DASHBOARD || this == HAND;
        }

        private String logName() {
            return name().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
    }

    /** What the driver sees of the Jeep ahead, in the frame of that one. */
    private static final Map<Patch, VehicleSpec.Point> AHEAD =
            Map.of(
                    Patch.CAR_AHEAD, new VehicleSpec.Point(-3.09, 0.0, 1.25),
                    Patch.RIDER_AHEAD, new VehicleSpec.Point(-0.43, 0.57, 2.24));

    /** The middle of each patch on the own vehicle and on the road, in its frame. */
    private Map<Patch, VehicleSpec.Point> places() {
        double lamps = kind.spec().headlight().forward();
        Map<Patch, VehicleSpec.Point> places = new EnumMap<>(Patch.class);
        switch (kind) {
            case JEEP -> {
                places.put(Patch.HOOD, new VehicleSpec.Point(1.23, 0.47, 1.89));
                places.put(Patch.DASHBOARD, new VehicleSpec.Point(0.18, -0.51, 1.81));
                places.put(Patch.HAND, new VehicleSpec.Point(-0.20, 0.77, 1.78));
            }
            case TRUCK -> {
                places.put(Patch.DASHBOARD, new VehicleSpec.Point(0.72, -0.36, 2.67));
                places.put(Patch.HAND, new VehicleSpec.Point(0.24, 0.94, 2.83));
            }
        }
        places.put(Patch.LAMP_GLOW, new VehicleSpec.Point(lamps + 11.0, 0.0, 0.0));
        places.put(Patch.ROAD_NEAR, new VehicleSpec.Point(lamps + 14.0, 0.0, 0.0));
        places.put(Patch.ROAD_FAR, new VehicleSpec.Point(lamps + 22.0, 0.0, 0.0));
        return places;
    }

    // ---- The sheets ----

    /**
     * Drives once at top speed and draws the view with the real light, with it and with the rule of
     * {@link BodyLight} switched off, and without the real light.
     */
    void sheets() {
        try (Restore _ = scene.setting("view_shake", false);
                Restore _ = scene.fieldOfView(FIELD_OF_VIEW)) {
            NightVehicle car = NightVehicle.lit(scene, kind, NightRoads.FLAT_X, START);
            lookFromTheSeat();
            scene.hold(VehicleKeys.GAS);
            scene.rollAt(car.id, topSpeed());
            scene.context.waitTicks(SETTLE_TICKS);

            scene.check(
                    scene.context.computeOnClient(client -> VehicleView.wheelMode()),
                    name + ": the driver does not look over the steering wheel");
            Map<Patch, int[]> patches = findPatches(car, places(), "patches");
            Sheet with = sheet(car, patches, null, "real_light_on");
            Sheet noRule;
            try (Restore _ = ruleOff()) {
                scene.context.waitTicks(1);
                noRule = sheet(car, patches, null, "real_light_on_rule_off");
            }
            Sheet without;
            try (Restore _ = scene.setting("headlight_real_light", false)) {
                scene.context.waitTicks(SWITCH_TICKS);
                without = sheet(car, patches, null, "real_light_off");
            }
            checkSpeed(car);
            judge(patches.keySet(), with, noRule, without);
        }
    }

    /** Drives behind another Jeep whose lights are off. Its driver has put them out by hand. */
    void behindADarkJeep() {
        convoy(
                "convoy",
                () -> {
                    UUID ahead = placeGuest("Ahead", 0.0, CONVOY_BLOCKS);
                    scene.change(level -> VehicleLights.toggle(VehicleScene.vehicle(level, ahead)));
                    NightRoads.awaitLights(scene, ahead, false);
                    return List.of(ahead);
                });
    }

    /**
     * Drives in a group of three Jeeps with their lights on. The nearest two have the real light:
     * the own one and one that drives beside and behind it, out of view. The one ahead has none and
     * drives in the light of the own one.
     */
    void behindAThirdLitJeep() {
        convoy(
                "three_lit",
                () -> {
                    UUID second = placeGuest("Second", 4.0, -8.0);
                    UUID ahead = placeGuest("Third", 0.0, CONVOY_BLOCKS);
                    int cells = NightRoads.lightBlocks(scene, -60, 40).size();
                    int ofThird = NightRoads.lightBlocks(scene, (int) START + 23, 40).size();
                    scene.check(
                            cells == 6 && ofThird == 0,
                            name
                                    + ": "
                                    + cells
                                    + " cells, "
                                    + ofThird
                                    + " of them of the third Jeep");
                    return List.of(ahead, second);
                });
    }

    /**
     * Drives behind another Jeep, with the real light and without it. The road ahead is hidden, so
     * the other Jeep, its driver and the own one are measured.
     *
     * @param what the name of the sheets
     * @param placer places the other Jeeps, each with a guest at its wheel; the first is the one
     *     ahead
     */
    private void convoy(String what, Supplier<List<UUID>> placer) {
        try (Restore _ = scene.setting("view_shake", false);
                Restore _ = scene.setting("slipstream_view", false);
                Restore _ = scene.setting("slipstream_lines", false);
                Restore _ = scene.fieldOfView(FIELD_OF_VIEW)) {
            NightVehicle car = NightVehicle.lit(scene, kind, NightRoads.FLAT_X, START);
            List<UUID> others = placer.get();
            UUID ahead = others.getFirst();
            lookFromTheSeat();
            scene.hold(VehicleKeys.GAS);
            for (UUID other : others) {
                scene.guestKeys(other, CarInput.GAS);
                scene.rollAt(other, topSpeed());
            }
            scene.rollAt(car.id, topSpeed());
            scene.context.waitTicks(SETTLE_TICKS);

            Map<Patch, VehicleSpec.Point> places = places();
            places.keySet().removeIf(patch -> !patch.isOnVehicle());
            Map<Patch, int[]> patches = findPatches(car, places, what + "_patches");
            logGap(car, ahead);
            Sheet with = sheet(car, patches, ahead, what);
            Sheet without;
            try (Restore _ = scene.setting("headlight_real_light", false)) {
                scene.context.waitTicks(SWITCH_TICKS);
                without = sheet(car, patches, ahead, what + "_real_light_off");
            }
            logGap(car, ahead);
            checkSpeed(car);
            boolean allHold = true;
            for (Patch patch : with.spreads.keySet()) {
                allHold &= holds(what, patch, with, without);
            }
            String result = allHold ? "every patch holds" : "a patch is over its limit";
            Constants.LOG.info("{}, {}: RESULT of {}: {}", LOG_NAME, name, what, result);
        }
    }

    /**
     * Places another Jeep with a guest at its wheel, and waits until its lights are on.
     *
     * @param guest the name of the guest
     * @param left blocks to the left of the own vehicle
     * @param ahead blocks ahead of it
     */
    private UUID placeGuest(String guest, double left, double ahead) {
        Vec3 at = new Vec3(NightRoads.FLAT_X + left, VehicleScene.GROUND_Y, START + ahead);
        UUID id = scene.place(kind, at, 0, 1);
        VehicleGuest driver = scene.guest(guest + name, at.add(6, 0, 0));
        // His head alone is too dark to measure at night.
        scene.change(
                level -> driver.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.SNOW_BLOCK)));
        scene.seat(id, 0, driver);
        NightRoads.awaitLights(scene, id, true);
        return id;
    }

    private void lookFromTheSeat() {
        scene.ownView(CameraType.FIRST_PERSON);
        // Where the view comes to rest by itself while he drives.
        scene.turnView(0, kind == VehicleKind.TRUCK ? 8.4F : 5.7F);
    }

    private double topSpeed() {
        return kind == VehicleKind.JEEP ? 28 : 20;
    }

    private void checkSpeed(NightVehicle car) {
        double speed = scene.onClient(car.id, vehicle -> vehicle.car().speed);
        scene.check(speed > 0.95 * topSpeed(), name + ": at the end it drives with " + speed);
        double z = scene.onClient(car.id, VehicleEntity::getZ);
        scene.check(
                z + VIEW_BLOCKS < NightSpeed.KERB_Z,
                name + ": the last sheet shows the kerb, from z " + z);
    }

    private void logGap(NightVehicle car, UUID ahead) {
        double gap =
                scene.context.computeOnClient(client ->
                        VehicleScene.vehicle(client.level, ahead).getZ()
                                - VehicleScene.vehicle(client.level, car.id).getZ());
        Constants.LOG.info("{}, {}: the other Jeep is {} blocks ahead", LOG_NAME, name, gap);
        scene.check(
                gap > 9 && gap < 18, name + ": the other Jeep is " + gap + " blocks ahead, not 12");
    }

    private Restore ruleOff() {
        scene.context.runOnClient(client -> BodyLight.switchOffForTests(true));
        return () -> scene.context.runOnClient(client -> BodyLight.switchOffForTests(false));
    }

    /**
     * Draws 20 views in a row, puts them on a sheet and measures each patch in each of them.
     *
     * @param ahead the other Jeep, or null
     */
    private Sheet sheet(
            NightVehicle car, Map<Patch, int[]> patches, @Nullable UUID ahead, String what) {
        FrameSheet pictures = new FrameSheet(4, CUT_WIDTH, CUT_HEIGHT);
        pictures.aim(VehicleScene.PICTURE_WIDTH / 2 + 100, VehicleScene.PICTURE_HEIGHT / 2 + 110);
        Map<Patch, double[]> means = new EnumMap<>(Patch.class);
        patches.keySet().forEach(patch -> means.put(patch, new double[VIEWS]));
        if (ahead != null) {
            AHEAD.keySet().forEach(patch -> means.put(patch, new double[VIEWS]));
        }
        List<CompletableFuture<Void>> open = new ArrayList<>();
        scene.frames(
                null,
                VIEWS,
                FRAMES_PER_TICK,
                (client, frame, partialTick) -> {
                    Consumer<NativeImage> toSheet = pictures.next();
                    Map<Patch, int[]> inView = new EnumMap<>(patches);
                    open.add(
                            VehicleScene.shoot(
                                    client,
                                    partialTick,
                                    image -> {
                                        toSheet.accept(image);
                                        int[] pixels = image.getPixels();
                                        inView.forEach((patch, places) ->
                                                means.get(patch)[frame] = mean(pixels, places));
                                    }));
                    if (ahead != null) {
                        // The camera has just drawn, and the picture is read only later.
                        AHEAD.forEach((patch, point) ->
                                inView.put(
                                        patch,
                                        window(patch, pixelOf(client, ahead, point, partialTick))));
                    }
                });
        scene.finish(open);
        pictures.save(car.file("driver_" + what));
        Sheet sheet = new Sheet(new EnumMap<>(Patch.class));
        means.forEach((patch, values) -> {
            double spread = spread(values);
            sheet.spreads.put(patch, spread);
            Constants.LOG.info(
                    "{}, {}, sheet {}, {}: spread {} %, means {}",
                    LOG_NAME,
                    name,
                    what,
                    patch.logName(),
                    percent(spread),
                    Arrays.toString(
                            Arrays.stream(values)
                                    .map(mean -> Math.rint(10 * mean) / 10)
                                    .toArray()));
        });
        return sheet;
    }

    /** The spread of each patch on one sheet, as a share of its mean. */
    private record Sheet(Map<Patch, Double> spreads) {}

    // ---- The patches ----

    /**
     * Finds the pixels of each patch, and saves a picture that shows them. The patches on the
     * vehicle take only pixels that change with the light on the vehicle: the rule of {@link
     * BodyLight} is switched on and off within one moment for that.
     */
    private Map<Patch, int[]> findPatches(
            NightVehicle car, Map<Patch, VehicleSpec.Point> places, String picture) {
        int[][] seen = new int[2][];
        Map<Patch, int[]> middles = new EnumMap<>(Patch.class);
        List<CompletableFuture<Void>> open = new ArrayList<>();
        scene.context.runOnClient(client -> {
            open.add(VehicleScene.shoot(client, 1, image -> seen[0] = image.getPixels()));
            places.forEach((patch, at) -> middles.put(patch, pixelOf(client, car.id, at, 1)));
            BodyLight.switchOffForTests(true);
            try {
                open.add(VehicleScene.shoot(client, 1, image -> seen[1] = image.getPixels()));
            } finally {
                BodyLight.switchOffForTests(false);
            }
        });
        scene.finish(open);
        Map<Patch, int[]> patches = new EnumMap<>(Patch.class);
        middles.forEach((patch, middle) -> {
            int[] all = window(patch, middle);
            int[] onVehicle =
                    Arrays.stream(all).filter(pixel -> seen[0][pixel] != seen[1][pixel]).toArray();
            Constants.LOG.info(
                    "{}, {}: patch {} at pixel {}, {}: {} of {} pixels have the vehicle's light",
                    LOG_NAME,
                    name,
                    patch.logName(),
                    middle[0],
                    middle[1],
                    onVehicle.length,
                    all.length);
            boolean isRight =
                    patch.isOnVehicle()
                            ? onVehicle.length >= all.length / 4
                            : all.length > 0 && onVehicle.length <= all.length / 50;
            scene.check(isRight, name + ": the patch " + patch.logName() + " is misplaced");
            patches.put(patch, patch.isOnVehicle() ? onVehicle : all);
        });
        savePatches(car.file("driver_" + picture), seen[0], patches);
        return patches;
    }

    /** Marks the pixels of every patch, each second one, so that the picture still shows them. */
    private static void savePatches(String file, int[] pixels, Map<Patch, int[]> patches) {
        int[] marked = pixels.clone();
        for (int[] patch : patches.values()) {
            for (int pixel : patch) {
                if ((pixel + pixel / VehicleScene.PICTURE_WIDTH) % 2 == 0) {
                    marked[pixel] = 0xFFFF00FF;
                }
            }
        }
        FrameSheet sheet =
                new FrameSheet(1, VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        sheet.add(marked);
        sheet.save(file);
    }

    /** Returns the pixel of a point of a vehicle in the frame that was drawn last. */
    private static int[] pixelOf(
            Minecraft client, UUID id, VehicleSpec.Point point, float partialTick) {
        VehicleEntity vehicle = VehicleScene.vehicle(client.level, id);
        float yaw = vehicle.getYRot(partialTick);
        Vec3 place =
                vehicle.getPosition(partialTick)
                        .add(
                                VehicleSpec.offsetX(point.forward(), point.left(), yaw),
                                point.up(),
                                VehicleSpec.offsetZ(point.forward(), point.left(), yaw));
        Vec3 onScreen = client.gameRenderer.projectPointToScreen(place);
        return new int[] {
            NightSpeed.pixel(onScreen.x, VehicleScene.PICTURE_WIDTH),
            NightSpeed.pixel(-onScreen.y, VehicleScene.PICTURE_HEIGHT)
        };
    }

    /** Returns the pixels of a patch around its middle, as places in the list of all pixels. */
    private static int[] window(Patch patch, int[] middle) {
        int left = Math.max(middle[0] - patch.width / 2, 0);
        int right = Math.min(middle[0] + patch.width / 2, VehicleScene.PICTURE_WIDTH);
        int top = Math.max(middle[1] - patch.height / 2, 0);
        int bottom = Math.min(middle[1] + patch.height / 2, VehicleScene.PICTURE_HEIGHT);
        int[] pixels = new int[Math.max(right - left, 0) * Math.max(bottom - top, 0)];
        int next = 0;
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                pixels[next++] = y * VehicleScene.PICTURE_WIDTH + x;
            }
        }
        return pixels;
    }

    /** Returns the mean brightness of some pixels, 0 to 255. */
    private static double mean(int[] picture, int[] places) {
        double sum = 0;
        for (int place : places) {
            int colour = picture[place];
            sum +=
                    0.2126 * (colour >> 16 & 0xFF)
                            + 0.7152 * (colour >> 8 & 0xFF)
                            + 0.0722 * (colour & 0xFF);
        }
        return places.length == 0 ? 0 : sum / places.length;
    }

    /** Returns the largest difference between two views, as a share of the mean of all views. */
    private static double spread(double[] means) {
        double mean = Arrays.stream(means).average().orElse(0);
        double most = Arrays.stream(means).max().orElse(0);
        double least = Arrays.stream(means).min().orElse(0);
        return mean == 0 ? 0 : (most - least) / mean;
    }

    // ---- The result ----

    private boolean holds(String sheet, Patch patch, Sheet with, Sheet without) {
        double limit = without.spreads.get(patch) + LIMIT;
        boolean holds = with.spreads.get(patch) <= limit;
        String text =
                name
                        + ", "
                        + sheet
                        + ", "
                        + patch.logName()
                        + ": "
                        + percent(with.spreads.get(patch))
                        + " %, limit "
                        + percent(limit)
                        + " %";
        Constants.LOG.info("{}, {}: {}", LOG_NAME, text, holds ? "holds" : "IS OVER ITS LIMIT");
        scene.check(holds, "the view flickers: " + text);
        return holds;
    }

    /** Writes which of the four results of the plan this vehicle has. */
    private void judge(Iterable<Patch> patches, Sheet with, Sheet noRule, Sheet without) {
        boolean bodyHolds = true;
        boolean roadHolds = true;
        boolean bodyHeldWithNoRule = true;
        boolean allHeldWithNoRule = true;
        for (Patch patch : patches) {
            boolean holds = holds("real_light_on", patch, with, without);
            boolean heldWithNoRule =
                    noRule.spreads.get(patch) <= without.spreads.get(patch) + LIMIT;
            allHeldWithNoRule &= heldWithNoRule;
            if (patch.isOnVehicle()) {
                bodyHolds &= holds;
                bodyHeldWithNoRule &= heldWithNoRule;
            } else {
                roadHolds &= holds;
            }
        }
        List<String> results = new ArrayList<>();
        if (bodyHolds && roadHolds && !bodyHeldWithNoRule) {
            results.add("(i) every patch holds, and the vehicle did not hold without the rule");
        }
        if (!bodyHolds) {
            results.add("(ii) the vehicle itself is over its limit with the rule on");
        }
        if (!roadHolds) {
            results.add("(iii) the road is over its limit");
        }
        if (allHeldWithNoRule) {
            results.add("(iv) every patch holds also without the rule");
        }
        if (results.isEmpty()) {
            results.add("none of the four: without the rule only the road is over its limit");
        }
        Constants.LOG.info("{}, {}: RESULT {}", LOG_NAME, name, String.join("; ", results));
    }

    private static String percent(double share) {
        return String.format(Locale.ROOT, "%.1f", 100 * share);
    }
}
