package net.dumbcode.projectnublar.block.entity;

import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.blay09.mods.balm.world.EmptyContainer;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.item.GeneratorPartItem;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.rule.AddedSave;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** A conducting cell with no local inventory, energy or tick. Game thread only. */
public final class AdvancedGeneratorPartBlockEntity extends BlockEntity
        implements BalmContainerProvider, BalmEnergyStorageProvider, HoverInfoProvider {
    private static final String HANDOVER = "handover";
    private static final MapCodec<CompoundTag> WHOLE_SAVE =
            MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private final @Nullable Direction socketFace;
    private final EnergyStorage socket;
    private CompoundTag added = new CompoundTag();
    private @Nullable AdvancedGeneratorBlockEntity ownerAtRemoval;

    /** Creates a part whose state identifies its core. */
    public AdvancedGeneratorPartBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.ADVANCED_GENERATOR_PART_BLOCK_ENTITY.get(), pos, state);
        socketFace =
                AdvancedGeneratorCells.socketFace(
                        state.getValue(AdvancedGeneratorBlock.FACING),
                        state.getValue(AdvancedGeneratorBlock.CELL));
        socket = socketFace == null ? SocketEnergy.EMPTY : new SocketEnergy(this::socketBuffer);
    }

    private @Nullable AdvancedGeneratorBlockEntity core() {
        return level == null
                ? null
                : AdvancedGeneratorBlock.findCore(level, worldPosition, getBlockState());
    }

    @Override
    @SuppressWarnings("deprecation") // Only the map reader can keep unknown root keys.
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        if (input.getInt("burn_ticks_left").isPresent()) {
            // The data belong to the old core, including its own projectnublar compound.
            added = new CompoundTag();
            added.put(HANDOVER, input.read(WHOLE_SAVE).orElseThrow().copy());
        } else {
            added = AddedSave.load(input);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        AddedSave.save(output, added);
    }

    @Nullable
    CompoundTag handover() {
        return added.get(HANDOVER) instanceof CompoundTag data ? data : null;
    }

    void clearHandover() {
        added.remove(HANDOVER);
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        ownerAtRemoval = core();
        if (ownerAtRemoval != null && handover() != null) {
            ownerAtRemoval.takeHandover();
        }
        super.preRemoveSideEffects(pos, state);
    }

    /** Returns the live core, or the core at removal for a player's later loot query. */
    public @Nullable AdvancedGeneratorBlockEntity ownerForDrops() {
        var owner = core();
        return owner != null ? owner : ownerAtRemoval;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        PowerHooks.memberChanged(level, worldPosition);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        PowerHooks.memberChanged(level, worldPosition);
    }

    @Override
    public Container getContainer() {
        var owner = core();
        return owner == null ? EmptyContainer.INSTANCE : owner;
    }

    @Override
    public EnergyStorage getEnergyStorage() {
        return SocketEnergy.EMPTY;
    }

    @Override
    public EnergyStorage getEnergyStorage(Direction side) {
        return side == socketFace ? socket : SocketEnergy.EMPTY;
    }

    private @Nullable EnergyStorage socketBuffer() {
        var owner = core();
        return owner != null && AdvancedGeneratorBlock.isComplete(owner.getBlockState())
                ? owner.buffer()
                : null;
    }

    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime) {
        addHoverLines(lines, gameTime, MachineAssembly.NO_PART);
    }

    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime, int heldPart) {
        var owner = core();
        if (owner != null) {
            owner.addHoverLines(lines, gameTime, heldPart);
        }
    }

    @Override
    public int heldPart(Player viewer) {
        return GeneratorPartItem.heldPart(viewer);
    }

    @Override
    public long hoverLinesKey(long gameTime) {
        var owner = core();
        return owner == null ? Long.MIN_VALUE : owner.hoverLinesKey(gameTime);
    }
}
