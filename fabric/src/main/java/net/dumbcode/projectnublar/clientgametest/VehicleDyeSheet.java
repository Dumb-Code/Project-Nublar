package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint.Zone;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The pictures of the wheels, the soft top and the doors in their dyes (F1.15 V17), for {@link
 * VehicleBuildClientGameTest}.
 *
 * <ul>
 *   <li>{@code f115_dye_seven_zones}: a Jeep with the soft top from before its left front corner.
 *       The body is light blue, the stripes yellow, the lettering magenta, the canvas purple, the
 *       doors white, and the rims and hubs of the wheels orange. The seats behind the windows are
 *       lime. The tyres are black and the windows clear.
 *   <li>{@code f115_dye_sheet}: 17 pictures of one place, four in a line, in the order of {@code
 *       f115_dye_sheet.txt}: no dye, then the 16 dyes. At the left a Jeep with the soft top, at the
 *       right the cab of a truck, and low in the middle three item frames with a wheel, a door of
 *       the Jeep and a door of the truck. In each picture the rims and hubs of the Jeep, its canvas
 *       and its doors, the doors of the truck and the paint of the three items have the one dye.
 *       The sand coloured body, the red stripes, the tyres and the rest of the truck keep their
 *       colours. Every dye differs from the one before it, and the shading shows also in black and
 *       in white.
 * </ul>
 */
final class VehicleDyeSheet {
    /** The variation of the Jeep whose roof is canvas. */
    private static final int SOFT_TOP = 2;

    /** The dye of each zone in the first picture. */
    private static final List<DyeColor> SEVEN =
            List.of(
                    DyeColor.LIGHT_BLUE,
                    DyeColor.YELLOW,
                    DyeColor.MAGENTA,
                    DyeColor.LIME,
                    DyeColor.ORANGE,
                    DyeColor.PURPLE,
                    DyeColor.WHITE);

    private static final List<Supplier<Item>> ITEMS =
            List.of(VehicleInit.WHEEL, VehicleInit.JEEP_DOOR, VehicleInit.TRUCK_DOOR);

    private static final Vec3 JEEP = new Vec3(-14.5, VehicleScene.GROUND_Y, 47);
    private static final Vec3 TRUCK = new Vec3(-5.5, VehicleScene.GROUND_Y, 46);

    /** The first item frame. The others hang to the east of it, on a wall one block high. */
    private static final BlockPos FRAME = new BlockPos(-11, VehicleScene.GROUND_Y, 53);

    private static final Vec3 EYE = new Vec3(-9.5, VehicleScene.GROUND_Y + 3.4, 58);
    private static final Vec3 TARGET = new Vec3(-9.5, VehicleScene.GROUND_Y + 1, 46);

    private static final int COLUMNS = 4;
    private static final int SYNC_LIMIT_TICKS = 60;

    private VehicleDyeSheet() {
        throw new AssertionError("No instances");
    }

    /** Takes both pictures on the free stone at low x and high z. */
    static void take(VehicleScene scene) {
        UUID jeep = scene.place(VehicleKind.JEEP, JEEP, 23, SOFT_TOP);
        UUID truck = scene.place(VehicleKind.TRUCK, TRUCK, 65, 1);
        sevenZones(new VehicleWorkshop(scene, jeep));

        scene.box(
                Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY).defaultBlockState(),
                FRAME.getX(),
                FRAME.getY(),
                FRAME.getZ() - 1,
                FRAME.getX() + ITEMS.size() - 1,
                FRAME.getY(),
                FRAME.getZ() - 1);
        scene.watch(EYE, TARGET);
        scene.settle();
        FrameSheet sheet =
                new FrameSheet(COLUMNS, VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
        for (DyeColor dye : PictureSheet.DYE_ORDER) {
            int doors = VehiclePaint.with(0, Zone.DOORS, dye);
            int all =
                    VehiclePaint.with(
                            VehiclePaint.with(doors, Zone.WHEELS, dye), Zone.SOFT_TOP, dye);
            scene.change(level -> {
                VehicleScene.vehicle(level, jeep).setPaint(all);
                VehicleScene.vehicle(level, truck).setPaint(doors);
                hang(level, dye);
            });
            scene.until(
                    "the client shows " + PictureSheet.dyeName(dye),
                    SYNC_LIMIT_TICKS,
                    client ->
                            VehicleScene.vehicle(client.level, jeep).paint() == all
                                    && VehicleScene.vehicle(client.level, truck).paint() == doors
                                    && hangs(client.level, dye));
            scene.picture(sheet);
        }
        sheet.save("f115_dye_sheet");
        PictureSheet.notes(
                VehicleScene.pictureFile("f115_dye_sheet.png"),
                "f115_dye_sheet",
                PictureSheet.DYE_ORDER.stream().map(PictureSheet::dyeName).toList());

        scene.change(level -> frames(level).forEach(Entity::discard));
        scene.ownView(CameraType.FIRST_PERSON);
        scene.discard(jeep);
        scene.discard(truck);
    }

    /** Gives each zone a dye of its own, and checks that each is one pass in its colour. */
    private static void sevenZones(VehicleWorkshop jeep) {
        VehicleScene scene = jeep.scene;
        int paint = 0;
        for (Zone zone : Zone.values()) {
            paint = VehiclePaint.with(paint, zone, SEVEN.get(zone.ordinal()));
        }
        int seven = paint;
        scene.change(level -> VehicleScene.vehicle(level, jeep.id).setPaint(seven));
        scene.until(
                "the client has seven colours",
                SYNC_LIMIT_TICKS,
                client -> VehicleScene.vehicle(client.level, jeep.id).paint() == seven);
        DrawnVehicle drawn = jeep.drawn();
        for (Zone zone : Zone.values()) {
            jeep.checkColour(
                    drawn,
                    "jeep_soft_top_dye_" + zone.name().toLowerCase(Locale.ROOT) + ".png",
                    MachineDyeTint.bodyTint(SEVEN.get(zone.ordinal()), false, 1.0F));
        }
        jeep.pictureFromFront("f115_dye_seven_zones");
    }

    /** Hangs the three items up in one dye, in place of those that hang there. */
    private static void hang(ServerLevel level, @Nullable DyeColor dye) {
        frames(level).forEach(Entity::discard);
        for (int item = 0; item < ITEMS.size(); item++) {
            ItemFrame frame = new ItemFrame(level, FRAME.east(item), Direction.SOUTH);
            frame.setItem(stack(item, dye), false);
            require(level.addFreshEntity(frame), "No item frame for item " + item);
        }
    }

    /** Returns whether the three items hang there in this dye, and no others. */
    private static boolean hangs(Level level, @Nullable DyeColor dye) {
        List<ItemFrame> frames = frames(level);
        for (int item = 0; item < ITEMS.size(); item++) {
            ItemStack wanted = stack(item, dye);
            if (frames.stream().noneMatch(frame -> ItemStack.matches(frame.getItem(), wanted))) {
                return false;
            }
        }
        return frames.size() == ITEMS.size();
    }

    private static List<ItemFrame> frames(Level level) {
        return level.getEntitiesOfClass(ItemFrame.class, new AABB(FRAME).inflate(ITEMS.size()));
    }

    private static ItemStack stack(int item, @Nullable DyeColor dye) {
        ItemStack stack = new ItemStack(ITEMS.get(item).get());
        stack.set(DataComponentInit.BODY_DYE.get(), dye);
        return stack;
    }
}
