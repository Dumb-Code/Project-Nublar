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
 * The GameTest cable ({@code projectnublar:gametest_cable}): a GameTest-only block that stands in
 * for an energy cable of another mod. No run may use another mod's cable (D472), so the GameTests
 * prove the loaders' energy interface with this block: it moves energy only through each loader's
 * energy lookup, as a cable of another mod does (plan decision 15; the "M0.P2 GameTest-only cable
 * block" of the backlog was never built). Its block entity ({@link TestCableBlockEntity}) does the
 * work on the server. It is no power network member, has no model, no item and no loot, and is in
 * no creative tab.
 */
public final class TestCableBlock extends BaseEntityBlock {
    private static final MapCodec<TestCableBlock> CODEC = simpleCodec(TestCableBlock::new);

    /**
     * Makes the block.
     *
     * @param properties the block properties, with the block's registry key
     */
    public TestCableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<TestCableBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TestCableBlockEntity(pos, state);
    }

    /** Returns the cable's transfer on the server; nothing on the client. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? null
                : createTickerHelper(
                        type,
                        PowerTestInit.CABLE_BLOCK_ENTITY.get(),
                        TestCableBlockEntity::serverTick);
    }
}
