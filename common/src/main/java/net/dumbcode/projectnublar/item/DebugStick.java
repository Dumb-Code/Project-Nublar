package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.HatchTrace;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.Dominance;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdTimings;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The lead's in-game probe. Its combos (none hurts the animal):
 * <ul>
 *   <li><b>Use on a dinosaur</b> (stick in the main hand): its most urgent need and its
 *       activity above the hotbar, and the info dump in chat and the log. Only a creative player or
 *       a player with permission level 2 gets them, and nobody else sees them.</li>
 *   <li><b>Sneak-use on a dinosaur</b> (main hand): the herd travel spacing toggle (tight everywhere, or open in the open).</li>
 *   <li><b>Use on a dinosaur with the stick in the off hand</b>, main hand empty, sneaking or not: the herd
 *       debug visuals of that animal's herd on or off ({@code HerdDebugVisuals}; "Herd visuals: on/off").
 *       The off hand is only tried after the empty main hand passes, so the main-hand combos do not fire.</li>
 *   <li><b>Sneak-use in the air</b>: the dinosaur colour layers off and on (client, frame-rate measuring).</li>
 * </ul>
 */
public class DebugStick extends Item {

    /** The line above the hotbar; its arguments are the names of the need and of the activity. */
    public static final String STATUS_KEY = "debug.projectnublar.status";

    public DebugStick(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        if (interactionTarget instanceof Dinosaur dinosaur && usedHand == InteractionHand.OFF_HAND) {
            // Off-hand use on a dinosaur: switch its herd's debug visuals. Consumed on both sides.
            if (!dinosaur.level().isClientSide()) {
                DinoGroup group = GroupManager.groupOf(dinosaur);
                if (group == null) {
                    player.sendOverlayMessage(Component.literal("Herd visuals: no herd"));
                } else {
                    group.setDebugVisuals(!group.debugVisuals());
                    player.sendOverlayMessage(Component.literal("Herd visuals: " + (group.debugVisuals() ? "on" : "off")));
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (interactionTarget instanceof Dinosaur dinosaur && player.isShiftKeyDown()) {
            // Sneak-use on a dinosaur: switch the herd travel spacing. Consumed on both sides, so the
            // sneak-use in the air (colour layers) does not also fire.
            if (!dinosaur.level().isClientSide()) {
                DebugFlags.fixedTravelSpacing = !DebugFlags.fixedTravelSpacing;
                player.sendOverlayMessage(Component.literal("Herd travel spacing: "
                        + (DebugFlags.fixedTravelSpacing ? "tight everywhere (comparing)" : "open in the open, tight when tight")));
            }
            return InteractionResult.SUCCESS;
        }
        if(interactionTarget instanceof Dinosaur dinosaur) {
            if (!dinosaur.level().isClientSide() && mayRead(player)) {
                ServerLevel level = (ServerLevel) dinosaur.level();
                player.sendOverlayMessage(statusLine(dinosaur));
                List<String> lines = new ArrayList<>();
                lines.add(dinosaur.getName().getString() + " #" + dinosaur.getId() + " at " + dinosaur.blockPosition().toShortString());
                DinoGroup group = GroupManager.groupOf(dinosaur);
                if (group == null) {
                    lines.add("Group: none");
                } else {
                    Dinosaur leader = GroupManager.leaderOf(group, level);
                    lines.add("Group: " + group.size() + " members, leader: " + (dinosaur.isGroupLeader() ? "yes" : "no")
                            + ", dominance: " + String.format("%.3f", Dominance.of(dinosaur))
                            + (leader == null || leader == dinosaur ? "" : ", leader #" + leader.getId()
                            + " at " + String.format("%.1f", dinosaur.distanceTo(leader)) + " blocks"));
                    lines.add(group.describe(dinosaur.getUUID()));
                    if (leader == dinosaur) {
                        lines.add(group.describeSchedule(level.getGameTime()));
                    }
                }
                // A leash restricts the animal to 5 blocks round the holder; journeys cannot leave a restriction.
                lines.add("Leashed: " + dinosaur.isLeashed() + ", restriction: " + (dinosaur.hasHome()
                        ? "centre " + dinosaur.getHomePosition().toShortString() + ", radius " + dinosaur.getHomeRadius()
                        : "none"));
                addMovementDebug(dinosaur, level, lines);
                lines.add(String.format("Herd AI: average %.3f ms/tick, worst %.3f ms (last %d ticks with herd work)",
                        HerdTimings.averageMillis(), HerdTimings.worstMillis(), 600));
                lines.add("Health: " + dinosaur.getHealth() + ", hunger: " + DinoNeedsUtils.getCurrentHunger(dinosaur)
                        + ", thirst: " + DinoNeedsUtils.getCurrentThirst(dinosaur)
                        + ", stamina: " + DinoNeedsUtils.getCurrentStamina(dinosaur));
                // Why an animal eats, hunts or does not: the flags the eating and hunting behaviours start on.
                lines.add("Hungry flag: " + DinoNeedsUtils.isHungry(dinosaur)
                        + ", hunting: " + BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.HUNTING.get())
                        + ", next hunger tick in " + dinosaur.ticksToNextHungerTick() + " ticks");
                lines.add(riskBehaviourLine(dinosaur));
                lines.add(lookLine(dinosaur));

                for (String line : lines) {
                    player.sendSystemMessage(Component.literal(line));
                    Constants.LOG.info("[debug stick] {}", line);
                }
            }
        }
        return super.interactLivingEntity(stack, player, interactionTarget, usedHand);
    }

    /** Whether a use on an animal tells this player anything. */
    private static boolean mayRead(Player player) {
        return player.isCreative()
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /** The need and the activity from the two synced bytes, as a client has them too. */
    private static Component statusLine(Dinosaur dinosaur) {
        return Component.translatable(STATUS_KEY,
                UrgentNeed.textOf(dinosaur.getEntityData().get(Dinosaur.URGENT_NEED)),
                DinoActivity.textOf(dinosaur.getEntityData().get(Dinosaur.ACTIVITY)));
    }

    /**
     * Returns the info dump's line that names the odd behaviour that the animal hatched with
     * (F1.5): {@code Risk behaviour: loner}, or {@code none}.
     *
     * @param dinosaur the animal
     * @return the line
     */
    public static String riskBehaviourLine(Dinosaur dinosaur) {
        return "Risk behaviour: " + dinosaur.riskBehaviour().getSerializedName();
    }

    /**
     * Returns the info dump's line that names the skin set that the animal wears, its pigment copies
     * and its pigment look, with its vitiligo as far as it has spread now
     * ({@link HatchTrace#lookText}).
     *
     * @param dinosaur the animal
     * @return the line
     */
    public static String lookLine(Dinosaur dinosaur) {
        DinoData genome = dinosaur.getDinoData();
        int vitiligoStep = genome.variation().pigmentLook().vitiligoStep(GrowthClock.now(dinosaur.level()));
        return "Look: " + HatchTrace.lookText(dinosaur.skinSet().id(), genome, vitiligoStep);
    }

    /**
     * Sneak and use in the air: while the layers are off, every dinosaur draws its base layer alone, to measure what
     * the finished skins cost.
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }
        if (level.isClientSide()) {
            DebugFlags.skipDinoColourLayers = !DebugFlags.skipDinoColourLayers;
            player.sendOverlayMessage(Component.literal("Dinosaur skins: "
                    + (DebugFlags.skipDinoColourLayers ? "base layer only (measuring)" : "all layers")));
        }
        return InteractionResult.SUCCESS;
    }

    /** What the brain and navigation are doing, to find out why an animal stands still. */
    private static void addMovementDebug(Dinosaur dinosaur, ServerLevel level, List<String> lines) {
        Brain<?> brain = dinosaur.getBrain();
        lines.add("Running: " + brain.getRunningBehaviors().stream()
                .map(behaviour -> behaviour.getClass().getSimpleName()).collect(Collectors.joining(", ")));

        WalkTarget walkTarget = brain.getMemory(MemoryModuleType.WALK_TARGET).orElse(null);
        lines.add(walkTarget == null ? "Walk target: none"
                : "Walk target: " + walkTarget.getTarget().currentBlockPosition().toShortString()
                + " (close enough " + walkTarget.getCloseEnoughDist() + ", speed " + walkTarget.getSpeedModifier() + ")");

        Path path = dinosaur.getNavigation().getPath();
        lines.add(path == null ? "Path: none"
                : "Path: " + path.getNextNodeIndex() + "/" + path.getNodeCount() + " nodes, reaches target: " + path.canReach()
                + ", ends at " + path.getTarget().toShortString() + ", navigation done: " + dinosaur.getNavigation().isDone());

        lines.add("Can't reach walk target since: " + brain.getMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
                .map(tick -> (level.getGameTime() - tick) + " ticks").orElse("-"));

        lines.add("Idle: " + dinosaur.isIdle() + " (eating " + dinosaur.isEating() + ", drinking " + dinosaur.isDrinking()
                + ", resting " + dinosaur.isResting() + ", sitting " + dinosaur.isSitting()
                + ", roaring " + dinosaur.isRoaring() + ", attacking " + dinosaur.isAttacking() + ")");
    }

    @Override
    public Component getName(ItemStack pStack) {
        return Component.literal("Dev Debug Stick");
    }
}
