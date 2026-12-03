package net.dumbcode.projectnublar.gametest.power;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The GameTest consumer ({@code projectnublar:gametest_consumer}): a GameTest-only block that a
 * power network feeds by rated draw, as an F3.2 fence post will be fed (D270). Its block entity
 * ({@link TestConsumerBlockEntity}) holds the buffer and drains it on the server. It has no model,
 * no item and no loot.
 */
public final class TestConsumerBlock extends BaseEntityBlock {
    private static final MapCodec<TestConsumerBlock> CODEC = simpleCodec(TestConsumerBlock::new);

    /**
     * Makes the block.
     *
     * @param properties the block properties, with the block's registry key
     */
    public TestConsumerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<TestConsumerBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TestConsumerBlockEntity(pos, state);
    }

    /** Returns the drain on the server; nothing on the client. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? null
                : createTickerHelper(
                        type,
                        PowerTestInit.CONSUMER_BLOCK_ENTITY.get(),
                        TestConsumerBlockEntity::serverTick);
    }
}
