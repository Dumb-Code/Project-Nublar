package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The generator that a player builds from five parts, its outline and its cables (F1.14 scene S7;
 * P11, P17 and P43).
 *
 * <ul>
 *   <li>{@code f114_parts_1} to {@code f114_parts_5}, each with {@code _left} and {@code _right}:
 *       the generator after each part, seen from behind on its left and on its right. First only
 *       the flat green base; then the closed shell with its hatch and two sockets, and dark
 *       openings where the doors are missing; then the red warning panel (left) and the drawers
 *       (right) of the Power Rack; then the red wiring (left) and the pump with its buttons (right)
 *       of the Breaker Unit. These four have no light. In the fifth the displays on the end glow:
 *       it runs. {@code _beside} has the approved view on the left.
 *   <li>{@code f114_parts_breaker_first_left} and {@code _right}: the Breaker Unit is on before the
 *       Power Rack, whose two openings are still dark and empty.
 *   <li>{@code f114_generator_outline_<side>}: the thin outline from each of the four sides, and
 *       {@code f114_generator_outline_other_cell} with the crosshair on another block of the
 *       generator. In each it goes round the whole model, close to the hull, and in the last it is
 *       the same as in the picture from the east.
 *   <li>{@code f114_cable_left_socket} and {@code f114_cable_right_socket}: the thin arm of a cable
 *       ends on the socket. No gap shows between them, and the arm does not go into the frame of
 *       the socket. {@code f114_cable_short_end}: a cable at the end of the generator is a plain
 *       cube with no arm. {@code f114_cable_basic}: the arm goes on under the edge of the Basic
 *       Generator's block and reaches its casing.
 *   <li>{@code f114_generator_items}: the five parts in the first five slots of the hotbar, each a
 *       small picture of its own cubes: the base, the shell, the drawers, the panel with the
 *       warning band and the displays.
 *   <li>{@code f114_basic_outline}: the outline of the Basic Generator lies close to its casing and
 *       not on the edges of its block.
 * </ul>
 */
public final class AdvancedGeneratorBuildClientGameTest implements FabricClientGameTest {
    private static final BlockPos FIRST = new BlockPos(4, -60, 0);
    private static final BlockPos SECOND = new BlockPos(14, -60, 0);
    private static final BlockPos BASIC = new BlockPos(22, -60, 0);
    private static final Direction FACING = Direction.SOUTH;

    private static final int[] USUAL_ORDER = {
        AdvancedGeneratorParts.CHASSIS,
        AdvancedGeneratorParts.HOUSING,
        AdvancedGeneratorParts.POWER_RACK,
        AdvancedGeneratorParts.BREAKER_UNIT,
        AdvancedGeneratorParts.CONTROL_CONSOLE
    };
    private static final int[] BREAKER_FIRST = {
        AdvancedGeneratorParts.CHASSIS,
        AdvancedGeneratorParts.HOUSING,
        AdvancedGeneratorParts.BREAKER_UNIT,
        AdvancedGeneratorParts.POWER_RACK,
        AdvancedGeneratorParts.CONTROL_CONSOLE
    };

    /** The step of the other order whose look the usual order never has. */
    private static final int OTHER_LOOK_STEP = 3;

    /**
     * A place in the model, in its units, that only one part reaches, by the index of the part from
     * the Housing on.
     */
    private static final List<AABB> PART_PLACES =
            List.of(
                    new AABB(-10, 32.5, -23, 10, 33.5, -9),
                    new AABB(-15.9, 14, -18, -14.6, 30, -3),
                    new AABB(-15.9, 14, 4, -14.6, 30, 19),
                    new AABB(-9, 12, 25.2, 9, 30, 27.2));

    /** The front plane of the left socket, and the space of the cable just outside it. */
    private static final AABB LEFT_SOCKET_FACE = new AABB(-16.05, 4, 4, -15.95, 12, 12);

    private static final AABB LEFT_CABLE_SPACE = new AABB(-24, 4, 4, -16.1, 12, 12);
    private static final AABB RIGHT_SOCKET_FACE = new AABB(15.95, 4, 4, 16.05, 12, 12);
    private static final AABB RIGHT_CABLE_SPACE = new AABB(16.1, 4, 4, 24, 12, 12);

    /** The low edge of the Chassis at the end with the displays, in model units. */
    private static final Vec3 CHASSIS_END = new Vec3(-8, 2, 27);

    /** From the generator to a camera behind it, on its left and on its right. */
    private static final Vec3 FROM_LEFT = new Vec3(1, 0.8, -0.9);

    private static final Vec3 FROM_RIGHT = new Vec3(-1, 0.8, -0.9);

    private static final WindowSize PARTS_WINDOW = new WindowSize(820, 660, 2);
    private static final String APPROVED =
            "build/concept/generator-parts/advanced-generator-five-parts.png";
    private static final int APPROVED_COLUMN = 410;
    private static final int APPROVED_HEIGHT = 330;
    private static final int APPROVED_LEFT_VIEW_TOP = 112;
    private static final int APPROVED_RIGHT_VIEW_TOP = 455;

    private static final int COAL = 8;
    private static final int SYNC_TIMEOUT_TICKS = 100;
    private static final double SHAPE_SLACK = 1.0e-4;
    private static final double PIXEL = 1 / 16.0;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = site.scene.processor.window(PARTS_WINDOW);
                    Restore _ = site.scene.narrowView()) {
                buildInUsualOrder(site);
                buildBreakerFirst(site);
                cables(site);
            }
            outlines(site);
            basicOutline(site);
            itemsInSlots(site);
        }
    }

    // The parts (P11).

    private static void buildInUsualOrder(Site site) {
        int placed = 0;
        for (int step = 1; step <= USUAL_ORDER.length; step++) {
            placed = addPart(site, FIRST, placed, USUAL_ORDER[step - 1]);
            if (step == 1) {
                requireFlatOutline(site);
            }
            if (step == USUAL_ORDER.length) {
                run(site);
            }
            picture(site, FIRST, "f114_parts_" + step, step);
        }
    }

    private static void buildBreakerFirst(Site site) {
        int placed = 0;
        for (int step = 1; step <= BREAKER_FIRST.length; step++) {
            placed = addPart(site, SECOND, placed, BREAKER_FIRST[step - 1]);
            if (step == OTHER_LOOK_STEP) {
                picture(site, SECOND, "f114_parts_breaker_first", 0);
            }
        }
        require(placed == AdvancedGeneratorParts.FULL_MASK, "The second generator is not finished");
    }

    /** Clicks one part on as a player does, checks what shows and returns the placed parts. */
    private static int addPart(Site site, BlockPos core, int placed, int part) {
        PlayerInput input = site.scene.input;
        Item item = ItemInit.ADVANCED_GENERATOR_PARTS.get(part).get();
        input.gameMode(GameType.CREATIVE);
        input.give(Map.of(0, new ItemStack(item)));
        input.select(0);
        Vec3 feet = Vec3.atBottomCenterOf(core).add(0, 0, -2.5);
        if (part == AdvancedGeneratorParts.CHASSIS) {
            // The player looks south, so the plain front of the generator points south.
            input.useOn(feet, core.below(), Direction.UP);
        } else {
            Set<BlockPos> cells = cells(core);
            Vec3 target =
                    AdvancedGeneratorCells.toWorld(
                            core, FACING, CHASSIS_END.x, CHASSIS_END.y, CHASSIS_END.z);
            input.useAt(feet, target, hit -> cells.contains(hit.getBlockPos()));
        }
        int now = placed | 1 << part;
        site.context.waitFor(client -> hasParts(client, core, now), SYNC_TIMEOUT_TICKS);
        site.context.runOnClient(client -> checkLook(client, core, now));
        return now;
    }

    private static Set<BlockPos> cells(BlockPos core) {
        Set<BlockPos> cells = new HashSet<>();
        for (int cell = 0; cell < AdvancedGeneratorCells.CELLS; cell++) {
            cells.add(AdvancedGeneratorCells.cellPos(core, FACING, cell));
        }
        return cells;
    }

    private static boolean hasParts(Minecraft client, BlockPos core, int parts) {
        for (int cell = 0; cell < AdvancedGeneratorCells.CELLS; cell++) {
            BlockState state =
                    client.level.getBlockState(AdvancedGeneratorCells.cellPos(core, FACING, cell));
            if (!(state.getBlock() instanceof AdvancedGeneratorBlock)
                    || state.getValue(AdvancedGeneratorBlock.FACING) != FACING
                    || state.getValue(AdvancedGeneratorBlock.CELL) != cell
                    || state.getValue(AdvancedGeneratorBlock.PARTS) != parts) {
                return false;
            }
        }
        return client.level.getBlockEntity(core) != null;
    }

    /** Requires that exactly the placed parts are drawn, in the dark texture and with no glow. */
    private static void checkLook(Minecraft client, BlockPos core, int parts) {
        DrawnMachine drawn = DrawnMachine.of(client, core);
        for (int part = AdvancedGeneratorParts.HOUSING;
                part < AdvancedGeneratorParts.COUNT;
                part++) {
            boolean shows = drawn.hasFaceIn(modelBox(PART_PLACES.get(part - 1)));
            require(
                    shows == ((parts & 1 << part) != 0),
                    "With the parts " + parts + " the part " + part + " shows: " + shows);
        }
        require(
                drawn.passes("_dark.png") > 0 && drawn.passes("_glow") == 0,
                "The generator with the parts " + parts + " is not dark");
    }

    /** Turns a box in model units into blocks from the corner of the core's block. */
    private static AABB modelBox(AABB box) {
        return new AABB(
                AdvancedGeneratorCells.toWorld(BlockPos.ZERO, FACING, box.minX, box.minY, box.minZ),
                AdvancedGeneratorCells.toWorld(
                        BlockPos.ZERO, FACING, box.maxX, box.maxY, box.maxZ));
    }

    /** Starts the finished generator. Its glow proves that the checks for the dark can fail. */
    private static void run(Site site) {
        AdvancedGeneratorFixtures generator = site.fixture(FIRST);
        site.server(level -> generator.fuel(COAL));
        site.start(generator);
        site.waitAge(FIRST, Site.RUNNING_AGE);
        site.context.runOnClient(client -> {
            DrawnMachine drawn = DrawnMachine.of(client, FIRST);
            require(
                    drawn.passes("_dark.png") == 0 && drawn.passes("_glow") > 0,
                    "The finished generator runs and shows no light");
        });
    }

    /** Saves the two views, and beside the approved ones when the step has them. */
    private static void picture(Site site, BlockPos core, String name, int step) {
        site.scene.input.gameMode(GameType.SPECTATOR);
        AABB box = Site.footprints(FACING, core);
        site.look(box, FROM_LEFT);
        Path left = site.still(name + "_left");
        site.look(box, FROM_RIGHT);
        Path right = site.still(name + "_right");
        if (step > 0) {
            beside(left, name + "_left_beside", step, APPROVED_LEFT_VIEW_TOP);
            beside(right, name + "_right_beside", step, APPROVED_RIGHT_VIEW_TOP);
        }
    }

    private static void beside(Path picture, String name, int step, int top) {
        for (Path folder = picture.toAbsolutePath().normalize().getParent();
                folder != null;
                folder = folder.getParent()) {
            Path file = folder.resolve(APPROVED);
            if (Files.isRegularFile(file)) {
                BufferedImage approved =
                        Pictures.read(file)
                                .getSubimage(
                                        (step - 1) * APPROVED_COLUMN,
                                        top,
                                        APPROVED_COLUMN,
                                        APPROVED_HEIGHT);
                PictureSheet.beside(picture, name, approved, Pictures.read(picture));
                return;
            }
        }
        // The build folder is not in the repository.
        Constants.LOG.warn("No {} above {}: compare the picture by hand", APPROVED, picture);
    }

    // The outlines (P11 and P43).

    /** The bare Chassis: the outline is as low as the base. */
    private static void requireFlatOutline(Site site) {
        site.context.runOnClient(client -> {
            AABB outline = outline(client, FIRST);
            require(
                    Math.abs(outline.getYsize() - 4 * PIXEL) < SHAPE_SLACK,
                    "The outline of the bare Chassis is " + outline);
        });
    }

    /** Returns the box round the shape that the game draws the outline of, in the world. */
    private static AABB outline(Minecraft client, BlockPos pos) {
        return client.level.getBlockState(pos).getShape(client.level, pos).bounds().move(pos);
    }

    private static void outlines(Site site) {
        site.scene.input.gameMode(GameType.CREATIVE);
        site.scene.input.give(Map.of());
        AABB footprint = Site.footprints(FACING, FIRST);
        Vec3 centre = footprint.getCenter().add(0, 0.1, 0);
        Map<Direction, Target> targets = new HashMap<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            targets.put(side, aimAt(site, footprint, side, centre));
            site.scene.processor.capture("f114_generator_outline_" + side.getName());
        }
        Target other = aimAt(site, footprint, Direction.EAST, centre.add(0, -0.7, 1.2));
        site.scene.processor.capture("f114_generator_outline_other_cell");
        Target east = targets.get(Direction.EAST);
        require(!other.cell().equals(east.cell()), "Both crosshairs are on " + other.cell());
        for (Target target : targets.values()) {
            requireSame(target.outline(), east.outline());
        }
        requireSame(other.outline(), east.outline());
        requireSame(
                east.outline(),
                AdvancedGeneratorCells.outline(AdvancedGeneratorParts.FULL_MASK, FACING, 0)
                        .bounds()
                        .move(FIRST));
    }

    /**
     * The block under the crosshair.
     *
     * @param cell its place
     * @param outline the box round its outline, in the world
     */
    private record Target(BlockPos cell, AABB outline) {}

    private static Target aimAt(Site site, AABB footprint, Direction side, Vec3 inside) {
        double half =
                (side.getAxis() == Direction.Axis.X ? footprint.getXsize() : footprint.getZsize())
                        / 2;
        Vec3 target = inside.relative(side, half - 0.2);
        Vec3 stand = inside.relative(side, half + 2.2);
        Set<BlockPos> cells = cells(FIRST);
        site.scene.input.aim(
                new Vec3(stand.x, FIRST.getY(), stand.z),
                target,
                hit -> cells.contains(hit.getBlockPos()));
        site.world.getConnection().waitForChunksRender();
        return site.context.computeOnClient(client -> {
            BlockPos cell = ((BlockHitResult) client.hitResult).getBlockPos().immutable();
            return new Target(cell, outline(client, cell));
        });
    }

    private static void requireSame(AABB first, AABB second) {
        require(
                first.getMinPosition().distanceTo(second.getMinPosition()) < SHAPE_SLACK
                        && first.getMaxPosition().distanceTo(second.getMaxPosition()) < SHAPE_SLACK,
                "Two outlines of one generator differ: " + first + " and " + second);
    }

    private static void basicOutline(Site site) {
        site.scene.input.aim(
                Vec3.atBottomCenterOf(BASIC).add(-1, 0, -2),
                Vec3.atCenterOf(BASIC).add(0, -0.2, 0),
                hit -> hit.getBlockPos().equals(BASIC));
        site.context.runOnClient(client -> {
            BlockState state = client.level.getBlockState(BASIC);
            boolean along = state.getValue(GeneratorBlock.FACING).getAxis() == Direction.Axis.Z;
            AABB box = state.getShape(client.level, BASIC).bounds();
            double width = along ? box.getXsize() : box.getZsize();
            double depth = along ? box.getZsize() : box.getXsize();
            require(
                    Math.abs(width - 14 * PIXEL) < SHAPE_SLACK
                            && Math.abs(depth - 9 * PIXEL) < SHAPE_SLACK
                            && box.minY == 0
                            && Math.abs(box.maxY - 10.7 * PIXEL) < SHAPE_SLACK,
                    "The outline of the Basic Generator is " + box);
        });
        site.scene.processor.capture("f114_basic_outline");
    }

    // The cables (P17).

    private static void cables(Site site) {
        site.scene.input.gameMode(GameType.SPECTATOR);
        var scene = site.scene.processor.scene;
        Direction left =
                AdvancedGeneratorCells.socketFace(FACING, AdvancedGeneratorCells.PORT_LEFT_CELL);
        BlockPos leftCable = Site.socket(SECOND, FACING, AdvancedGeneratorCells.PORT_LEFT_CELL);
        BlockPos rightCable = Site.socket(SECOND, FACING, AdvancedGeneratorCells.PORT_RIGHT_CELL);
        BlockPos endCable = SECOND.relative(FACING.getOpposite());
        BlockPos basicCable = BASIC.west();
        scene.place(BASIC, BlockInit.BASIC_GENERATOR.get());
        for (BlockPos cable : List.of(leftCable, rightCable, endCable, basicCable)) {
            scene.place(cable, BlockInit.POWER_CONDUIT.get());
        }
        requireArm(site, leftCable, left.getOpposite(), true, false);
        requireArm(site, rightCable, left, true, false);
        requireArm(site, endCable, FACING, false, false);
        requireArm(site, basicCable, Direction.EAST, true, true);
        // The plain arm of a cable ends on the face of its block, which is the plane of the socket.
        site.context.runOnClient(client -> {
            DrawnMachine drawn = DrawnMachine.of(client, SECOND);
            require(
                    drawn.hasFaceIn(modelBox(LEFT_SOCKET_FACE))
                            && drawn.hasFaceIn(modelBox(RIGHT_SOCKET_FACE)),
                    "A socket ends before the face of its block, so there is a gap to the cable");
            require(
                    !drawn.hasFaceIn(modelBox(LEFT_CABLE_SPACE))
                            && !drawn.hasFaceIn(modelBox(RIGHT_CABLE_SPACE)),
                    "A socket goes into the block of the cable");
        });
        joint(site, leftCable, left.getOpposite(), "f114_cable_left_socket");
        joint(site, rightCable, left, "f114_cable_right_socket");
        joint(site, endCable, FACING, "f114_cable_short_end");
        joint(site, basicCable, Direction.EAST, "f114_cable_basic");
    }

    /** Requires the arm toward a generator, plain or extended, and no other arm. */
    private static void requireArm(
            Site site, BlockPos cable, Direction toward, boolean arm, boolean extended) {
        site.context.waitFor(
                client -> client.level.getBlockState(cable).getBlock() instanceof ConduitBlock);
        site.context.runOnClient(client -> {
            BlockState state = client.level.getBlockState(cable);
            for (Direction side : Direction.values()) {
                boolean here = side == toward;
                require(
                        state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)) == (here && arm)
                                && state.getValue(ConduitBlock.GENERATOR_BY_DIRECTION.get(side))
                                        == (here && extended),
                        "Wrong arm " + side + " of the cable at " + cable + ": " + state);
            }
        });
    }

    /** Takes a picture of the joint between a cable and the block beside it, from the side. */
    private static void joint(Site site, BlockPos cable, Direction toward, String name) {
        Vec3 middle = Vec3.atCenterOf(cable).relative(toward, 0.5);
        Vec3 from =
                Vec3.ZERO
                        .relative(toward.getClockWise(), 1)
                        .relative(toward.getOpposite(), 0.7)
                        .add(0, 0.5, 0);
        site.look(AABB.ofSize(middle, 1.1, 0.8, 1.1), from);
        site.still(name);
    }

    // The items.

    private static void itemsInSlots(Site site) {
        PlayerInput input = site.scene.input;
        Map<Integer, ItemStack> stacks = new HashMap<>();
        for (int part = 0; part < AdvancedGeneratorParts.COUNT; part++) {
            stacks.put(part, new ItemStack(ItemInit.ADVANCED_GENERATOR_PARTS.get(part).get()));
        }
        input.gameMode(GameType.SURVIVAL);
        input.give(stacks);
        site.context.runOnClient(client -> {
            Set<Object> looks = new HashSet<>();
            List<String> names = new ArrayList<>();
            for (ItemStack stack : stacks.values()) {
                var quads = ItemQuads.of(client, stack);
                require(
                        !quads.isEmpty()
                                && ItemQuads.sprites(quads).stream()
                                        .noneMatch(id -> id.getPath().contains("missingno")),
                        "No picture of " + stack);
                looks.add(quads);
                names.add(stack.getHoverName().getString());
            }
            require(
                    looks.size() == AdvancedGeneratorParts.COUNT,
                    "Two of the five parts have the same picture");
            require(
                    new HashSet<>(names).size() == AdvancedGeneratorParts.COUNT
                            && names.stream().noneMatch(name -> name.contains("projectnublar")),
                    "A part has no name of its own: " + names);
        });
        try (Restore _ = site.scene.processor.window(ProcessorScene.LARGE_ICONS)) {
            input.openInventory();
            input.parkMouse();
            site.scene.processor.capture("f114_generator_items");
            input.closeScreen();
        }
    }
}
