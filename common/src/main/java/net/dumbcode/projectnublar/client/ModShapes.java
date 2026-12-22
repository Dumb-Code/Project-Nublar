package net.dumbcode.projectnublar.client;

import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ModShapes {

    public static final VoxelShape INCUBATOR_NORTH = makeIncubatorNorth();
    public static final VoxelShape INCUBATOR_EAST = makeIncubatorEast();
    public static final VoxelShape INCUBATOR_SOUTH = makeIncubatorSouth();
    public static final VoxelShape INCUBATOR_WEST = makeIncubatorWest();


    public static VoxelShape makeIncubatorNorth(){
        VoxelShape shape = Shapes.empty();
        shape = Shapes.join(shape, Shapes.box(-1.0625, 1.1875, -0.125, 0.1875, 1.5625, 1.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-1, 1.5625, -0.0625, 0.125, 1.8125, 1.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.75, 1.8125, 0.1875, -0.125, 1.9375, 0.8125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-1.125, 1.15625, 0, -1.0625, 1.21875, 0.21875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-1.125, 1.15625, 0.78125, -1.0625, 1.21875, 1), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.9375, 0, -0.0625, 0.0625, 0.0625, 1.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.875, 0, 0.0625, 0, 0.3125, 0.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.84375, 0.3125, 0.09375, -0.03125, 0.9375, 0.90625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.8125, 0.3125, 0.125, -0.0625, 0.9375, 0.875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.875, 0.9375, 0.0625, 0, 1.0625, 0.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-1.0625, 1.0625, -0.125, 0.1875, 1.1875, 1.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-1.0625, 1.420768125, 0.22680812499999997, -0.0625, 1.545768125, 0.228370625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.9375, 1.589665625, 0.16748874999999996, 0.0625, 1.714665625, 0.16905125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.931981875, 1.33818375, 0.5696925, 0.06801812500000004, 1.46318375, 0.571255), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.4375, 1.33818375, 0.5696925, 0.5625, 1.46318375, 0.571255), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.6875, 1.27563, 0.7227475, -0.1875, 1.40063, 0.72431), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.96875, 1.01183375, -0.31629125, -0.71875, 1.07433375, -0.06629125000000002), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.6875, 1.27563, 0.7227475, -0.1875, 1.40063, 0.72431), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.9375, 1.07433375, -0.28504125, -0.75, 1.13683375, -0.09754125000000002), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.6875, 1.27563, 0.7227475, -0.1875, 1.40063, 0.72431), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.6875, 1.27563, 0.7227475, -0.1875, 1.40063, 0.72431), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0, 0.0625, 0.34375, 0.8125, 0.25, 0.65625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.0625, 0, 0.28125, 0.875, 0.0625, 0.71875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.5, 0.25, 0.34375, 0.8125, 1.125, 0.65625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.5625, 0.6875, 0.21875, 0.75, 0.75, 0.34375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.5, 0.68036375, 0.23900187500000003, 0.8125, 1.0553637500000002, 0.30150187500000003), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.4375, 0.8125, 0.3453125, 0.5, 1.125, 0.6546875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.5625, 1.125, 0.40625, 0.75, 1.1875, 0.59375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.15625, 1.18972875, 0.002348125000000034, 1, 1.93972875, 1.0023481250000001), BooleanOp.OR);

        return shape;
    }
    public static VoxelShape makeIncubatorEast(){
        VoxelShape shape = Shapes.empty();
        shape = Shapes.join(shape, Shapes.box(-0.125, 1.1875, -1.0625, 1.125, 1.5625, 0.1875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.0625, 1.5625, -1, 1.0625, 1.8125, 0.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.1875, 1.8125, -0.75, 0.8125, 1.9375, -0.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.78125, 1.15625, -1.125, 1, 1.21875, -1.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0, 1.15625, -1.125, 0.21875, 1.21875, -1.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.0625, 0, -0.9375, 1.0625, 0.0625, 0.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.0625, 0, -0.875, 0.9375, 0.3125, 0), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.09375, 0.3125, -0.84375, 0.90625, 0.9375, -0.03125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.125, 0.3125, -0.8125, 0.875, 0.9375, -0.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.0625, 0.9375, -0.875, 0.9375, 1.0625, 0), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.125, 1.0625, -1.0625, 1.125, 1.1875, 0.1875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.7716293750000001, 1.420768125, -1.0625, 0.773191875, 1.545768125, -0.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.83094875, 1.589665625, -0.9375, 0.83251125, 1.714665625, 0.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.428745, 1.33818375, -0.931981875, 0.4303075, 1.46318375, 0.06801812500000004), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.428745, 1.33818375, -0.4375, 0.4303075, 1.46318375, 0.5625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.27569, 1.27563, -0.6875, 0.2772525, 1.40063, -0.1875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.06629125, 1.01183375, -0.96875, 1.31629125, 1.07433375, -0.71875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.27569, 1.27563, -0.6875, 0.2772525, 1.40063, -0.1875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.09754125, 1.07433375, -0.9375, 1.28504125, 1.13683375, -0.75), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.27569, 1.27563, -0.6875, 0.2772525, 1.40063, -0.1875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.27569, 1.27563, -0.6875, 0.2772525, 1.40063, -0.1875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.34375, 0.0625, 0, 0.65625, 0.25, 0.8125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.28125, 0, 0.0625, 0.71875, 0.0625, 0.875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.34375, 0.25, 0.5, 0.65625, 1.125, 0.8125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.65625, 0.6875, 0.5625, 0.78125, 0.75, 0.75), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.698498125, 0.68036375, 0.5, 0.760998125, 1.0553637500000002, 0.8125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.3453125, 0.8125, -0.4375, 0.6546875, 1.125, 0.5), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.40625, 1.125, 0.5625, 0.59375, 1.1875, 0.75), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.002348125000000034, 1.18972875, 0.15625, 0.997651875, 1.93972875, 1), BooleanOp.OR);

        return shape;
    }
    public static VoxelShape makeIncubatorSouth(){
        VoxelShape shape = Shapes.empty();
        shape = Shapes.join(shape, Shapes.box(0.8125, 1.1875, -0.125, 2.0625, 1.5625, 1.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.875, 1.5625, -0.0625, 2, 1.8125, 1.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.125, 1.8125, 0.1875, 1.75, 1.9375, 0.8125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(2.0625, 1.15625, 0.78125, 2.125, 1.21875, 1), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(2.0625, 1.15625, 0, 2.125, 1.21875, 0.21875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.9375, 0, -0.0625, 1.9375, 0.0625, 1.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1, 0, 0.0625, 1.875, 0.3125, 0.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.03125, 0.3125, 0.09375, 1.84375, 0.9375, 0.90625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.0625, 0.3125, 0.125, 1.8125, 0.9375, 0.875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1, 0.9375, 0.0625, 1.875, 1.0625, 0.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.8125, 1.0625, -0.125, 2.0625, 1.1875, 1.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.0625, 1.420768125, 0.7716293750000001, 2.0625, 1.545768125, 0.773191875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.9375, 1.589665625, 0.83094875, 1.9375, 1.714665625, 0.83251125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.931981875, 1.33818375, 0.428745, 1.931981875, 1.46318375, 0.4303075), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.4375, 1.33818375, 0.428745, 1.4375, 1.46318375, 0.4303075), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.1875, 1.27563, 0.27569, 1.6875, 1.40063, 0.2772525), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.71875, 1.01183375, 1.06629125, 1.96875, 1.07433375, 1.31629125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.1875, 1.27563, 0.27569, 1.6875, 1.40063, 0.2772525), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.75, 1.07433375, 1.09754125, 1.9375, 1.13683375, 1.28504125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.1875, 1.27563, 0.27569, 1.6875, 1.40063, 0.2772525), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(1.1875, 1.27563, 0.27569, 1.6875, 1.40063, 0.2772525), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.1875, 0.0625, 0.34375, 1, 0.25, 0.65625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.125, 0, 0.28125, 0.9375, 0.0625, 0.71875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.1875, 0.25, 0.34375, 0.5, 1.125, 0.65625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.25, 0.6875, 0.65625, 0.4375, 0.75, 0.78125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.1875, 0.68036375, 0.698498125, 0.5, 1.0553637500000002, 0.760998125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.5, 0.8125, 0.3453125, 1.4375, 1.125, 0.6546875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.25, 1.125, 0.40625, 0.4375, 1.1875, 0.59375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0, 1.18972875, -0.002348125000000034, 0.84375, 1.93972875, 0.997651875), BooleanOp.OR);

        return shape;
    }
    public static VoxelShape makeIncubatorWest(){
        VoxelShape shape = Shapes.empty();
        shape = Shapes.join(shape, Shapes.box(-0.125, 1.1875, 0.8125, 1.125, 1.5625, 2.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.0625, 1.5625, 0.875, 1.0625, 1.8125, 2), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.1875, 1.8125, 1.125, 0.8125, 1.9375, 1.75), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0, 1.15625, 2.0625, 0.21875, 1.21875, 2.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.78125, 1.15625, 2.0625, 1, 1.21875, 2.125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.0625, 0, 0.9375, 1.0625, 0.0625, 1.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.0625, 0, 1, 0.9375, 0.3125, 1.875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.09375, 0.3125, 1.03125, 0.90625, 0.9375, 1.84375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.125, 0.3125, 1.0625, 0.875, 0.9375, 1.8125), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.0625, 0.9375, 1, 0.9375, 1.0625, 1.875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.125, 1.0625, 0.8125, 1.125, 1.1875, 2.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.22680812499999997, 1.420768125, 1.0625, 0.228370625, 1.545768125, 2.0625), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.16748874999999996, 1.589665625, 0.9375, 0.16905125, 1.714665625, 1.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.5696925, 1.33818375, 0.931981875, 0.571255, 1.46318375, 1.931981875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.5696925, 1.33818375, 0.4375, 0.571255, 1.46318375, 1.4375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.7227475, 1.27563, 1.1875, 0.72431, 1.40063, 1.6875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.31629125, 1.01183375, 1.71875, -0.06629125000000002, 1.07433375, 1.96875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.7227475, 1.27563, 1.1875, 0.72431, 1.40063, 1.6875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(-0.28504125, 1.07433375, 1.75, -0.09754125000000002, 1.13683375, 1.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.7227475, 1.27563, 1.1875, 0.72431, 1.40063, 1.6875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.7227475, 1.27563, 1.1875, 0.72431, 1.40063, 1.6875), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.34375, 0.0625, 0.1875, 0.65625, 0.25, 1), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.28125, 0, 0.125, 0.71875, 0.0625, 0.9375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.34375, 0.25, 0.1875, 0.65625, 1.125, 0.5), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.21875, 0.6875, 0.25, 0.34375, 0.75, 0.4375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.23900187500000003, 0.68036375, 0.1875, 0.30150187500000003, 1.0553637500000002, 0.5), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.3453125, 0.8125, 0.5, 0.6546875, 1.125, 1.4375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.40625, 1.125, 0.25, 0.59375, 1.1875, 0.4375), BooleanOp.OR);
        shape = Shapes.join(shape, Shapes.box(0.002348125000000034, 1.18972875, 0, 1.0023481250000001, 1.93972875, 0.84375), BooleanOp.OR);

        return shape;
    }
}
