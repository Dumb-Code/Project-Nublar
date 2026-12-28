package net.dumbcode.projectnublar.item;

import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.item.EggTooltip.EggKind;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * An incubated lab egg. A use on the top of a block places it there on its side, and a use while
 * sneaking stands it upright.
 */
public class IncubatedEggItem extends DNADataItem {
    private static final float HALF_TURN = 180.0F;

    /** Creates the registered egg item. */
    public IncubatedEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getHand() != InteractionHand.MAIN_HAND
                || context.getClickedFace() != Direction.UP) {
            return InteractionResult.FAIL;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = context.getItemInHand();
        boolean standing = context.isSecondaryUseActive();
        BlockPos clicked = context.getClickedPos();
        // An egg may drop onto a slab or a path. A standing one starts on it: a fall would tip it.
        double top = standing ? Mth.clamp(level.getBlockFloorHeight(clicked), 0, 1) : 1;
        Vec3 position = Vec3.atBottomCenterOf(clicked).add(0, top, 0);
        float yaw =
                standing
                        ? Mth.wrapDegrees(context.getRotation()) + HALF_TURN
                        : PlacedEggEntity.randomYaw(level);
        UUID id = UUID.randomUUID();
        UUID placerId = placerId(level, context.getPlayer());
        if (PlacedEggEntity.place(level, position, held, id, yaw, placerId, standing).isEmpty()) {
            return InteractionResult.FAIL;
        }
        held.shrink(1);
        return InteractionResult.CONSUME;
    }

    /**
     * The id of the player who uses the egg. Null for a machine: the player that a machine of
     * another mod acts as is not on the server's player list, also when it has a real player's id.
     */
    private static @Nullable UUID placerId(ServerLevel level, @Nullable Player user) {
        if (user == null) {
            return null;
        }
        UUID id = user.getUUID();
        return level.getServer().getPlayerList().getPlayer(id) == user ? id : null;
    }

    @Override
    public Component getName(ItemStack stack) {
        return EggTooltip.name(stack, getDescriptionId());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltips, TooltipFlag flag) {
        EggTooltip.append(stack, tooltips, EggKind.INCUBATED);
    }
}
