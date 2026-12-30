package net.dumbcode.projectnublar.machine;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.PlacementCells;
import net.dumbcode.projectnublar.machine.rule.PlacementCells.Cell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The item of one machine part. Part 0 places the machine: a use on the top face of a block puts
 * the master and every part cell above it, if every cell is free. Any other part goes on when used
 * on any cell of its machine, once the parts that it needs are placed; else the use fails and
 * names, above the hotbar, the part to place next on the way to this one.
 * <p>
 * Each part that goes on plays the block's place sound (D470) and gives the machine its own paint:
 * a red part on a blue machine stays red. In creative mode the stack keeps its count.
 */
public class MachinePartItem extends Item {
    /** The paint on a painted part of a machine ({@link MachinePart#painted}) or a generator. */
    public static final DataComponentType<DyeColor> BODY_DYE = dyeComponent();
    /** The colour of an Egg Printer Body window or an Incubator Lid. */
    public static final DataComponentType<DyeColor> GLASS_DYE = dyeComponent();

    /** The {@code PARTS} value of a machine that only its base part (part 0) placed. */
    private static final int BASE_ONLY = 1;

    /** Set and called on the client thread only. */
    private static Consumer<List<Cell>> clientBlocked = cells -> {};

    private final Supplier<MachineBlock> machine;
    private final int part;

    /**
     * Makes the item of one part.
     *
     * @param properties the item properties, with the item's registry key
     * @param machine    gives the machine's master block once it is registered
     * @param part       the part's index in the definition, from 0
     * @throws IllegalArgumentException when {@code part} is below 0
     */
    public MachinePartItem(Properties properties, Supplier<MachineBlock> machine, int part) {
        super(properties);
        if (part < 0) {
            throw new IllegalArgumentException("part index " + part + " is below 0");
        }
        this.machine = Objects.requireNonNull(machine, "machine");
        this.part = part;
    }

    private static DataComponentType<DyeColor> dyeComponent() {
        return DataComponentType.<DyeColor>builder().persistent(DyeColor.CODEC)
                .networkSynchronized(DyeColor.STREAM_CODEC).build();
    }

    /** Sets the client listener for the cells of a machine that did not fit. */
    public static void setClientBlockedListener(Consumer<List<Cell>> listener) {
        clientBlocked = Objects.requireNonNull(listener);
    }

    /** Returns the master block of this part's machine. */
    public MachineBlock machine() {
        return this.machine.get();
    }

    /** Returns the part's index in the machine's definition; 0 is the base, which places it. */
    public int part() {
        return this.part;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (this.part != 0) {
            return addPart(context);
        }
        return placeMachine(context, machine(), BASE_ONLY,
                masterPos -> finishBase(context, masterPos));
    }

    private void finishBase(UseOnContext context, BlockPos masterPos) {
        if (context.getLevel().getBlockEntity(masterPos) instanceof MachineBlockEntity owner) {
            applyDyes(owner, context.getItemInHand());
        }
        context.getItemInHand().consume(1, context.getPlayer());
    }

    /**
     * Gives this part of the machine the colours of the stack. The base gives its paint to every
     * part: the others are not placed yet, and each brings its own, so a machine of one colour
     * keeps one colour in its save.
     */
    private void applyDyes(MachineBlockEntity owner, ItemStack stack) {
        MachineDefinition definition = machine().definition();
        MachineDye dye = owner.dye();
        if (definition.parts().get(this.part).painted()) {
            DyeColor paint = stack.get(BODY_DYE);
            dye = this.part == 0 ? dye.withBodyOfAll(paint) : dye.withBody(this.part, paint);
        }
        if (this.part == definition.glassPart()) {
            dye = dye.with(MachineDye.Zone.GLASS, stack.get(GLASS_DYE));
        }
        if (!dye.equals(owner.dye())) {
            owner.setDye(dye);
            owner.markSyncDirty();
            owner.setChanged();
        }
    }

    /**
     * Where a machine goes, and whether it fits there.
     *
     * @param master the master cell
     * @param state  the state of the master
     * @param cells  every cell, the master first
     * @param shape  the collision shape of the placed parts, in the world
     * @param fits   true when every cell is free and no entity stands in the shape
     */
    public record Placement(BlockPos master, BlockState state, List<Cell> cells, VoxelShape shape,
            boolean fits) {}

    /**
     * Returns where a use of the base part on a top face would put its machine, and whether it
     * fits. It changes nothing, on either side.
     */
    public Placement basePlacement(UseOnContext context) {
        return placement(context, machine(), BASE_ONLY);
    }

    /** Returns {@link #basePlacement} for a machine that a use places with these parts at once. */
    static Placement placement(UseOnContext context, MachineBlock master, int partsMask) {
        BlockPlaceContext place = new BlockPlaceContext(context);
        Level level = context.getLevel();
        BlockPos masterPos = place.getClickedPos();
        Direction facing = place.getHorizontalDirection().getOpposite();
        BlockState masterState = master.defaultBlockState()
                .setValue(MachineBlock.FACING, facing)
                .setValue(MachineBlock.PARTS, partsMask);
        List<Cell> cells = PlacementCells.check(master.definition().cellCount(),
                cell -> master.cellPos(masterPos, facing, cell),
                (cell, pos) -> PlacementCells.isFree(level, pos));
        VoxelShape shape = masterState.getCollisionShape(level, masterPos, collisionContext(context))
                .move(masterPos);
        return new Placement(masterPos, masterState, cells, shape,
                PlacementCells.canPlace(cells, shape, whole -> level.isUnobstructed(null, whole)));
    }

    /** Marks the cells that are in the way of a build that did not fit. Call on the client only. */
    public static void markBlocked(List<Cell> cells) {
        clientBlocked.accept(cells);
    }

    /**
     * Places the master and the part cells of a machine, as {@code MultiBlockItem.placeBlock}
     * places a multiblock: only on a top face, and only when every cell can be replaced. The
     * machine faces the player. On the server it plays the block's place sound and then calls
     * {@code placed}. The client marks blocked cells on failure. The base and creative machine
     * items ({@link AssembledMachineItem}) place a machine through here.
     *
     * @param context   the item's use
     * @param master    the machine's master block
     * @param partsMask the master's {@code PARTS} value, with bit 0 set
     * @param placed    gets the master cell, on the server, once every cell stands
     * @return {@code FAIL} when the machine does not fit; else {@code SUCCESS}
     */
    static InteractionResult placeMachine(UseOnContext context, MachineBlock master,
            int partsMask, Consumer<BlockPos> placed) {
        if (context.getClickedFace() != Direction.UP) {
            return InteractionResult.FAIL;
        }
        Level level = context.getLevel();
        Placement placement = placement(context, master, partsMask);
        List<Cell> cells = placement.cells();
        if (!placement.fits()) {
            if (level.isClientSide()) {
                markBlocked(PlacementCells.blocked(level, cells, placement.shape()));
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            BlockPos masterPos = placement.master();
            BlockState masterState = placement.state();
            // The master first: a part cell placed before it would find no master and leave.
            level.setBlock(masterPos, masterState, Block.UPDATE_ALL_IMMEDIATE);
            BlockState cellState = master.registration().partBlock().get().defaultBlockState()
                    .setValue(MachinePartBlock.FACING, masterState.getValue(MachineBlock.FACING));
            for (int cell = 1; cell < cells.size(); cell++) {
                level.setBlock(cells.get(cell).pos(),
                        cellState.setValue(MachinePartBlock.CELL, cell),
                        Block.UPDATE_ALL_IMMEDIATE);
            }
            playPlaceSound(level, masterPos, masterState);
            level.gameEvent(GameEvent.BLOCK_PLACE, masterPos,
                    GameEvent.Context.of(context.getPlayer(), masterState));
            placed.accept(masterPos);
        }
        return InteractionResult.SUCCESS;
    }

    private static CollisionContext collisionContext(UseOnContext context) {
        Player player = context.getPlayer();
        return player == null
                ? CollisionContext.empty()
                : CollisionContext.placementContext(player);
    }

    /** Plays the block's place sound to every player, with vanilla {@code BlockItem}'s volume. */
    static void playPlaceSound(Level level, BlockPos pos, BlockState state) {
        SoundType sound = state.getSoundType();
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
    }

    /**
     * Adds this part to the machine of the used cell, when the part is not placed yet, every part
     * that it needs is, and no entity stands in the space that the part fills
     * ({@link MachineBlock#isUnobstructed}). The part that finishes the machine clears the
     * player's "Add the &lt;part&gt; first" message ({@link MachineBlock#clearPartFirst}).
     */
    private InteractionResult addPart(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        BlockPos masterPos = MachineBlock.findMaster(level, clicked, level.getBlockState(clicked));
        MachineBlock master = machine();
        if (masterPos == null) {
            return InteractionResult.PASS;
        }
        BlockState masterState = level.getBlockState(masterPos);
        if (masterState.getBlock() != master) {
            return InteractionResult.PASS;
        }
        int placed = masterState.getValue(MachineBlock.PARTS);
        int next = master.nextToward(placed, this.part);
        if (next != this.part) {
            Player player = context.getPlayer();
            if (next != MachineAssembly.NO_PART && player != null && !level.isClientSide()) {
                player.sendOverlayMessage(master.partFirstMessage(placed, this.part));
            }
            return InteractionResult.FAIL;
        }
        int withPart = placed | (1 << this.part);
        if (!master.isUnobstructed(level, masterPos, masterState, withPart)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            level.setBlock(masterPos, masterState.setValue(MachineBlock.PARTS, withPart),
                    Block.UPDATE_ALL);
            if (level.getBlockEntity(masterPos) instanceof MachineBlockEntity machineEntity) {
                applyDyes(machineEntity, context.getItemInHand());
                machineEntity.playPlaceSound();
            }
            context.getItemInHand().consume(1, context.getPlayer());
            if (MachineAssembly.isComplete(withPart, master.definition().parts().size())) {
                MachineBlock.clearPartFirst(context.getPlayer());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
