package net.dumbcode.projectnublar.block;

import static net.minecraft.world.level.block.PipeBlock.DOWN;
import static net.minecraft.world.level.block.PipeBlock.EAST;
import static net.minecraft.world.level.block.PipeBlock.NORTH;
import static net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;
import static net.minecraft.world.level.block.PipeBlock.SOUTH;
import static net.minecraft.world.level.block.PipeBlock.UP;
import static net.minecraft.world.level.block.PipeBlock.WEST;

import com.google.common.collect.Maps;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.dumbcode.projectnublar.block.entity.ConduitBlockEntity;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Power Cable and Gold Power Cable share the same thin cable shape. Conduits and generators are
 * the conductors of a power network; a conduit carries power to the machines and the other energy
 * blocks next to it.
 *
 * <p>Its shape is a core and one arm per connected side, {@value #THICKNESS_PIXELS} px across. The
 * six connection properties follow the neighbours: an arm shows toward a block that {@link
 * PowerHooks#connects} names (another conduit, a generator, a machine cell or another energy block
 * of the mod). The network itself follows the blocks in the world, not the arms.
 *
 * <p>On each side one more property, {@link #GENERATOR_BY_DIRECTION}, extends an arm into the inset
 * body of a Basic Generator (D555). A plain arm meets an Advanced Generator socket at the block
 * face. The conduit's shape stays inside its own block.
 *
 * <p>It uses vanilla's pipe properties ({@code PipeBlock.NORTH} and the others) but not {@code
 * PipeBlock} itself: that class builds one shape for each of its states, and the generator
 * properties would make that 4,096 shapes. This block builds the 64 shapes of the six arms once,
 * through vanilla's shape cache that leaves the generator properties out, as vanilla's walls and
 * fences leave out {@code waterlogged}. The shapes and the skylight rule are those of {@code
 * PipeBlock}.
 *
 * <p>It has no ticker and no storage, and it offers nothing to a loader's energy lookup. Its block
 * entity ({@link ConduitBlockEntity}) only tells the power networks when it loads or leaves. When
 * an arm toward a neighbour that is not a conductor appears or goes on the server, the conduit also
 * notes the neighbour's position at the networks, because a neighbour without a block entity hook
 * (a feeder, a fence post, an old machine) may have come or gone.
 */
public final class ConduitBlock extends Block implements EntityBlock {
    /**
     * The conduit's thickness in pixels (decision 22: a start value that a playtest may change; the
     * F1.4b playtest kept it, D555).
     */
    public static final float THICKNESS_PIXELS = 4.0F;

    /** True while the north arm points at a Basic Generator. */
    public static final BooleanProperty GENERATOR_NORTH = BooleanProperty.create("generator_north");

    /** True while the east arm points at a Basic Generator. */
    public static final BooleanProperty GENERATOR_EAST = BooleanProperty.create("generator_east");

    /** True while the south arm points at a Basic Generator. */
    public static final BooleanProperty GENERATOR_SOUTH = BooleanProperty.create("generator_south");

    /** True while the west arm points at a Basic Generator. */
    public static final BooleanProperty GENERATOR_WEST = BooleanProperty.create("generator_west");

    /** True while the upward arm points at a Basic Generator. */
    public static final BooleanProperty GENERATOR_UP = BooleanProperty.create("generator_up");

    /** True while the downward arm points at a Basic Generator. */
    public static final BooleanProperty GENERATOR_DOWN = BooleanProperty.create("generator_down");

    /** The generator property of each side. */
    public static final Map<Direction, BooleanProperty> GENERATOR_BY_DIRECTION =
            Maps.immutableEnumMap(
                    Map.of(
                            Direction.NORTH, GENERATOR_NORTH,
                            Direction.EAST, GENERATOR_EAST,
                            Direction.SOUTH, GENERATOR_SOUTH,
                            Direction.WEST, GENERATOR_WEST,
                            Direction.UP, GENERATOR_UP,
                            Direction.DOWN, GENERATOR_DOWN));

    private static final MapCodec<ConduitBlock> CODEC =
            RecordCodecBuilder.mapCodec(builder ->
                    builder.group(
                                    propertiesCodec(),
                                    Tier.CODEC.fieldOf("tier").forGetter(ConduitBlock::tier))
                            .apply(builder, ConduitBlock::new));
    private static final Direction[] DIRECTIONS = Direction.values();

    private final Tier tier;
    private final Function<BlockState, VoxelShape> shapes;

    /**
     * Makes the conduit block with no arm.
     *
     * @param properties the block properties, with the block's registry key
     * @param tier the material of the cable
     * @throws NullPointerException if {@code tier} is null
     */
    public ConduitBlock(Properties properties, Tier tier) {
        super(properties);
        this.tier = Objects.requireNonNull(tier, "tier");
        this.shapes = makeShapes();
        this.registerDefaultState(
                this.stateDefinition
                        .any()
                        .setValue(NORTH, false)
                        .setValue(EAST, false)
                        .setValue(SOUTH, false)
                        .setValue(WEST, false)
                        .setValue(UP, false)
                        .setValue(DOWN, false)
                        .setValue(GENERATOR_NORTH, false)
                        .setValue(GENERATOR_EAST, false)
                        .setValue(GENERATOR_SOUTH, false)
                        .setValue(GENERATOR_WEST, false)
                        .setValue(GENERATOR_UP, false)
                        .setValue(GENERATOR_DOWN, false));
    }

    /**
     * Builds the core and arm shapes as {@code PipeBlock} does, once per set of arms: the generator
     * properties change only the model.
     */
    private Function<BlockState, VoxelShape> makeShapes() {
        VoxelShape core = Block.cube(THICKNESS_PIXELS);
        Map<Direction, VoxelShape> arms = Shapes.rotateAll(Block.boxZ(THICKNESS_PIXELS, 0.0, 8.0));
        return getShapeForEachState(
                state -> {
                    VoxelShape shape = core;
                    for (Map.Entry<Direction, BooleanProperty> arm :
                            PROPERTY_BY_DIRECTION.entrySet()) {
                        if (state.getValue(arm.getValue())) {
                            shape = Shapes.or(arms.get(arm.getKey()), shape);
                        }
                    }
                    return shape;
                },
                GENERATOR_NORTH,
                GENERATOR_EAST,
                GENERATOR_SOUTH,
                GENERATOR_WEST,
                GENERATOR_UP,
                GENERATOR_DOWN);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected MapCodec<ConduitBlock> codec() {
        return CODEC;
    }

    /** Returns the material of this conduit. */
    public Tier tier() {
        return tier;
    }

    /**
     * Upgrades copper to gold in place, keeping every arm and generator extension. The old and new
     * block entities notify the network manager. Other pairings leave placement to the item.
     */
    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (tier != Tier.COPPER
                || !(stack.getItem() instanceof BlockItem item)
                || !(item.getBlock() instanceof ConduitBlock replacement)
                || replacement.tier != Tier.GOLD) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!player.mayBuild()) {
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            BlockState upgraded = replacement.withPropertiesOf(state);
            if (!server.setBlockAndUpdate(pos, upgraded)) {
                return InteractionResult.FAIL;
            }
            // Only the server performs the swap, so the sound must include the player who clicked.
            SoundType sound = upgraded.getSoundType();
            server.playSound(
                    null,
                    pos,
                    sound.getPlaceSound(),
                    SoundSource.BLOCKS,
                    (sound.getVolume() + 1.0F) / 2.0F,
                    sound.getPitch() * 0.8F);
            server.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, upgraded));
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(1);
                ItemStack copper = new ItemStack(this);
                if (!player.getInventory().add(copper)) {
                    player.spawnAtLocation(server, copper);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return turn(state, Mirror.NONE, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return turn(state, mirror, Rotation.NONE);
    }

    // Jigsaw pieces can omit shape updates. Move both properties from the original state.
    static BlockState turn(BlockState state, Mirror mirror, Rotation rotation) {
        if (mirror == Mirror.NONE && rotation == Rotation.NONE) {
            return state;
        }
        BlockState turned = state;
        for (Direction side : DIRECTIONS) {
            Direction target = rotation.rotate(mirror.mirror(side));
            if (target != side) {
                turned =
                        turned.setValue(
                                        PROPERTY_BY_DIRECTION.get(target),
                                        state.getValue(PROPERTY_BY_DIRECTION.get(side)))
                                .setValue(
                                        GENERATOR_BY_DIRECTION.get(target),
                                        state.getValue(GENERATOR_BY_DIRECTION.get(side)));
            }
        }
        return turned;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
        builder.add(
                GENERATOR_NORTH,
                GENERATOR_EAST,
                GENERATOR_SOUTH,
                GENERATOR_WEST,
                GENERATOR_UP,
                GENERATOR_DOWN);
    }

    /**
     * Returns the conduit with an arm toward each neighbour that it connects to. A neighbour in a
     * chunk that is not loaded gets no arm, so placing a conduit never loads a chunk.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState();
        for (Direction side : DIRECTIONS) {
            BlockPos neighbour = pos.relative(side);
            if (level.isLoaded(neighbour)) {
                BlockState neighbourState = level.getBlockState(neighbour);
                state = withArm(state, side, level, neighbour, neighbourState);
            }
        }
        return state;
    }

    /**
     * Sets the arm toward the changed neighbour. On the server it also notes a neighbour that is no
     * conductor at the power networks when the arm changed or the neighbour connects (it may be
     * another endpoint block than before); the networks check it against their contacts. A
     * conductor that comes or goes runs its own block entity hook.
     */
    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess ticks,
            BlockPos pos,
            Direction directionToNeighbour,
            BlockPos neighbourPos,
            BlockState neighbourState,
            RandomSource random) {
        BlockState updated =
                withArm(state, directionToNeighbour, level, neighbourPos, neighbourState);
        boolean connected = updated.getValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour));
        if ((connected || updated != state)
                && !isConductor(neighbourState)
                && level instanceof Level world) {
            PowerHooks.memberChanged(world, neighbourPos);
        }
        return updated;
    }

    /**
     * Returns the state with the arm toward {@code side} set for this neighbour: an arm when the
     * neighbour connects, and the extension only for a Basic Generator.
     */
    private static BlockState withArm(
            BlockState state,
            Direction side,
            LevelReader level,
            BlockPos neighbour,
            BlockState neighbourState) {
        boolean connected =
                PowerHooks.connects(level, neighbour, neighbourState, side.getOpposite());
        return state.setValue(PROPERTY_BY_DIRECTION.get(side), connected)
                .setValue(
                        GENERATOR_BY_DIRECTION.get(side),
                        connected && needsExtendedArm(neighbourState));
    }

    private static boolean needsExtendedArm(BlockState state) {
        return state.getBlock() instanceof GeneratorBlock generator
                && generator.kind() == GeneratorBlock.Kind.BASIC;
    }

    /**
     * Returns true for a cable or a complete generator. An unfinished generator is off the grid.
     *
     * @param state any block state
     */
    public static boolean isConductor(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof AdvancedGeneratorBlock) {
            return AdvancedGeneratorBlock.isComplete(state);
        }
        return block instanceof ConduitBlock || block instanceof GeneratorBlock;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConduitBlockEntity(pos, state);
    }

    /** The conduit materials and their per-block loss settings. */
    public enum Tier implements StringRepresentable {
        COPPER("copper"),
        GOLD("gold");

        private static final Codec<Tier> CODEC = StringRepresentable.fromEnum(Tier::values);

        private final String serializedName;
        private final String lossKey;

        Tier(String serializedName) {
            this.serializedName = serializedName;
            this.lossKey = "power.conduit_loss." + serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        /** Returns the common config key for the loss of one block of this tier. */
        public String lossKey() {
            return lossKey;
        }
    }
}
