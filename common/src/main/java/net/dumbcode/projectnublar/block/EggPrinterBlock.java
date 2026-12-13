package net.dumbcode.projectnublar.block;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.client.ModShapes;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.item.ComputerChipItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

public class EggPrinterBlock extends MultiEntityBlock {
    /** Codec of this block type: the properties plus the multiblock size. */
    public static final MapCodec<EggPrinterBlock> CODEC = multiBlockCodec(EggPrinterBlock::new);

    public EggPrinterBlock(Properties properties, int rows, int columns, int depth) {
        super(properties, rows, columns, depth);
    }

    @Override
    protected MapCodec<EggPrinterBlock> codec() {
        return CODEC;
    }

    /** Installs one new upgrade, returning a replaced chip, or opens the printer as usual. */
    @Override
    protected InteractionResult useItemOn(ItemStack pStack, BlockState pState, Level pLevel,
            BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        if (pLevel.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = pLevel.getBlockEntity(MultiBlock.getCorePos(pState, pPos));
        if (blockEntity instanceof EggPrinterBlockEntity printer) {
            if (pStack.is(ItemInit.LEVELING_SENSOR.get()) && printer.getSensor().isEmpty()) {
                printer.setSensor(pStack);
                pStack.shrink(1);
                return InteractionResult.CONSUME;
            }
            if (pStack.getItem() instanceof ComputerChipItem chip) {
                ItemStack oldChip = printer.getChip();
                if (!oldChip.is(chip)) {
                    if (!oldChip.isEmpty()) {
                        popResource(pLevel, pPos, oldChip);
                    }
                    printer.setChip(pStack);
                    pStack.shrink(1);
                    return InteractionResult.CONSUME;
                }
            }
        }
        return super.useItemOn(pStack, pState, pLevel, pPos, pPlayer, pHand, pHit);
    }

    @Override
    public VoxelShape getShapeForDirection(Direction direction) {
        return switch (direction) {
            case SOUTH -> ModShapes.EGG_PRINTER_SOUTH;
            case EAST -> ModShapes.EGG_PRINTER_EAST;
            case WEST -> ModShapes.EGG_PRINTER_WEST;
            default -> ModShapes.EGG_PRINTER_NORTH;
        };
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new EggPrinterBlockEntity(blockPos, blockState);
    }

    @Override
    protected Function<BlockState, VoxelShape> getShapeForEachState(Function<BlockState, VoxelShape> pShapeGetter) {
        return super.getShapeForEachState(pShapeGetter);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return createTickerHelper(blockEntityType, BlockInit.EGG_PRINTER_BLOCK_ENTITY.get(), (world, pos, pState, be) -> be.tick(world, pos, pState, be));
    }
}
