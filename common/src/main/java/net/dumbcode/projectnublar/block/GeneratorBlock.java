package net.dumbcode.projectnublar.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.machine.rule.DyeUse;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Basic and Creative Generators and the base for the Advanced Generator ({@link Kind}). The
 * block entity ({@link GeneratorBlockEntity}) makes and holds the energy. A generator with
 * several cells identifies its core through {@link #isSource}.
 *
 * <p>Only the Basic Generator has {@link #LIT}, {@link #FACING} and {@link #DYED}. It faces
 * the player who placed it and gives light {@link #LIT_LIGHT} while it burns fuel. The block
 * entity changes the model when the fire starts or stops, or the frame gains or loses paint.
 * The Creative Generator has none of these properties and gives no light.
 *
 * <p>A Basic or Advanced Generator takes a dye or wet sponge before any switch, pump or screen.
 * A sneaking player with empty hands switches the generator on or off and opens nothing.
 * With an item in either hand, the game gives a sneaking use to the item and never reaches
 * the block ({@code ServerPlayerGameMode.useItemOn}).
 */
public class GeneratorBlock extends BaseEntityBlock {
    /** Codec of this block type: the properties plus the kind. */
    public static final MapCodec<GeneratorBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    propertiesCodec(),
                    Kind.CODEC.fieldOf("kind").forGetter(GeneratorBlock::kind))
            .apply(i, GeneratorBlock::new));
    /** True while a Basic Generator burns fuel; only the Basic Generator has it. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** True only for a Basic Generator with paint on its frame. */
    public static final BooleanProperty DYED = BooleanProperty.create("dyed");
    /** The side that faces the player who placed a Basic Generator; only it has the property. */
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    /** The light level of a burning Basic Generator, as a lit furnace's (spec F1.11). */
    public static final int LIT_LIGHT = 13;

    private static final Map<Direction, VoxelShape> basicShapes =
            Shapes.rotateHorizontal(Block.box(1, 0, 3.5, 15, 10.7, 12.5));

    private final Kind kind;

    /**
     * Makes a generator block of one kind. A Basic Generator gets {@link #LIT}, {@link #DYED}
     * and {@link #FACING}. It starts plain, unlit and facing north. Its model fills less than its
     * cell, so it hides no neighbour's face and lets light through.
     *
     * @param properties the block properties
     * @param kind which generator this is
     * @throws NullPointerException if {@code kind} is null
     */
    public GeneratorBlock(Properties properties, Kind kind) {
        // Set before super(): the Block constructor calls createBlockStateDefinition, which
        // reads it (a Java 25 constructor prologue).
        this.kind = Objects.requireNonNull(kind, "kind");
        super(kind == Kind.BASIC
                ? properties.lightLevel(GeneratorBlock::lightLevel).noOcclusion()
                : properties);
        if (kind == Kind.BASIC) {
            registerDefaultState(this.stateDefinition.any()
                    .setValue(FACING, Direction.NORTH)
                    .setValue(LIT, false)
                    .setValue(DYED, false));
        }
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Vanilla uses this same shape for collision. The Creative Generator fills its block.
        return kind == Kind.BASIC ? basicShape(state.getValue(FACING)) : Shapes.block();
    }

    static VoxelShape basicShape(Direction facing) {
        return basicShapes.get(facing);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected MapCodec<? extends GeneratorBlock> codec() {
        return CODEC;
    }

    /** Returns which generator this block is. */
    public Kind kind() {
        return this.kind;
    }

    /**
     * Returns whether this cell owns the generator's power source. A generator with several cells
     * overrides this to return true only at its core.
     *
     * @param state the state of this generator cell
     */
    public boolean isSource(BlockState state) {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        if (this.kind == Kind.BASIC) {
            builder.add(FACING, LIT, DYED);
        }
    }

    /** Returns a Basic Generator's state facing the placer; a Creative Generator's default. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        return this.kind == Kind.BASIC
                ? state.setValue(FACING, context.getHorizontalDirection().getOpposite())
                : state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.hasProperty(FACING)
                ? state.setValue(FACING, rotation.rotate(state.getValue(FACING)))
                : state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.hasProperty(FACING)
                ? state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                : state;
    }

    private static boolean takesDye(Kind kind) {
        return kind == Kind.BASIC || kind == Kind.ADVANCED;
    }

    /**
     * Returns the loaded generator that owns the paint on this cell, or null if absent.
     *
     * @implSpec Looks at the clicked cell. A multi-cell generator resolves its core instead.
     */
    protected @Nullable GeneratorBlockEntity dyeOwner(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof GeneratorBlockEntity owner ? owner : null;
    }

    /**
     * Returns true when a click with this stack ends here, because the generator takes it as a dye
     * or a wet sponge. The click of a player who sneaks with an item never reaches the block.
     *
     * @param stack the stack in the hand that clicks
     * @param level the level of the clicked cell
     * @param pos the clicked cell
     * @param state the state of the clicked cell
     * @implSpec Checks {@link #dyeOwner} on both sides.
     */
    public final boolean takesAsDye(ItemStack stack, Level level, BlockPos pos, BlockState state) {
        return dyeTaker(stack, level, pos, state) != null;
    }

    private @Nullable GeneratorBlockEntity dyeTaker(
            ItemStack stack, Level level, BlockPos pos, BlockState state) {
        return takesDye(this.kind) && DyeUse.isTool(stack) ? dyeOwner(level, pos, state) : null;
    }

    /**
     * Ends a dye or wet sponge use on a loaded generator even if the colour cannot change.
     *
     * @implSpec Checks {@link #dyeOwner} on both sides. Without an owner, lets
     *     {@link #useWithoutItem} handle the cell.
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        GeneratorBlockEntity owner = dyeTaker(stack, level, pos, state);
        if (owner == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            owner.useDye(player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * On the server, switches the generator on or off when the player sneaks (the game brings a
     * sneaking player here only with empty hands), else opens its screen.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator) {
                generator.setSwitchedOn(!generator.isSwitchedOn());
            }
        } else {
            this.openContainer(level, pos, player);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Returns true when a click of a player who does not sneak leaves this generator alone and goes
     * on to a held item that starts a new build. This generator opens its screen instead.
     *
     * @param player the player, with an item that starts a build in the hand that clicks
     * @param state the state of the clicked cell
     */
    public boolean passesFirstPiece(Player player, BlockState state) {
        return false;
    }

    protected void openContainer(Level pLevel, BlockPos pPos, Player pPlayer) {
        BlockEntity blockentity = pLevel.getBlockEntity(pPos);
        if (blockentity instanceof BaseContainerBlockEntity) {
            pPlayer.openMenu((MenuProvider) blockentity);
            //todo: add stat
//            pPlayer.awardStat(getOpenState());
        }
    }
    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.MODEL;
    }

    /**
     * On the server, notes a changed neighbour that is no conductor at the power networks: a
     * generator has no arms to compare, so it notes each such change, and the networks check it
     * against their contacts. So an endpoint block placed or broken next to the generator joins or
     * leaves its network. The generator also checks for outside cables on its next tick.
     * A conductor that comes or goes runs its own block entity hook.
     */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos,
            BlockState neighbourState, RandomSource random) {
        if (!ConduitBlock.isConductor(neighbourState) && level instanceof ServerLevel server) {
            PowerHooks.memberChanged(server, neighbourPos);
            LevelChunk chunk = server.getChunkSource().getChunkNow(
                    SectionPos.blockToSectionCoord(pos.getX()),
                    SectionPos.blockToSectionCoord(pos.getZ()));
            if (chunk != null
                    && chunk.getBlockEntity(pos) instanceof GeneratorBlockEntity generator) {
                generator.outsideNeighbourChanged();
            }
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos,
                neighbourState, random);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new GeneratorBlockEntity(pPos, pState);
    }
    /**
     * Returns the generator tick on the server; nothing on the client, which shows the synced
     * burning flag and energy only.
     */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
        if (pLevel.isClientSide()) {
            return null;
        }
        return createTickerHelper(pBlockEntityType, pBlockEntityType, (level, pos, state, be) -> ((GeneratorBlockEntity)be).tick(level, pos, state, (GeneratorBlockEntity)be));
    }

    /** Returns the light of a Basic Generator's state: {@link #LIT_LIGHT} while lit, else 0. */
    private static int lightLevel(BlockState state) {
        return state.getValue(LIT) ? LIT_LIGHT : 0;
    }

    /** Which generator a {@link GeneratorBlock} is. */
    public enum Kind implements StringRepresentable {
        /** The Basic Generator: burns furnace fuel, faces the placer and gives light while lit. */
        BASIC("basic"),
        /** The Creative Generator: full every tick; no facing and no light. */
        CREATIVE("creative"),
        /** The Advanced Generator has one source and fifteen other conducting cells. */
        ADVANCED("advanced");

        /** The codec of a kind, by its name. */
        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final String serializedName;

        Kind(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return this.serializedName;
        }
    }
}
