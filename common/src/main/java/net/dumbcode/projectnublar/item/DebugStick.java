package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.HatchTrace;
import net.dumbcode.projectnublar.api.dinosaur.UrgentNeed;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecord;
import net.dumbcode.projectnublar.entity.dinosaur.RoomRecords;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.RungChange;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * The lead's in-game probe. Its combos (none hurts the animal):
 * <ul>
 *   <li><b>Use on a dinosaur</b>: its activity and its most urgent need above the hotbar, and the
 *       info dump in chat and the log.</li>
 *   <li><b>Sneak-use on a dinosaur</b>: one effect of its genes on its behaviour above the hotbar,
 *       and with each more use the next one.</li>
 *   <li><b>Sneak-use in the air</b>: the dinosaur colour layers off and on (client, frame-rate measuring).</li>
 * </ul>
 * Only a creative player or a player with permission level 2 gets what it says of an animal, and
 * nobody else sees it.
 */
public class DebugStick extends Item {

    /** The line above the hotbar; its arguments are the names of the activity and of the need. */
    public static final String STATUS_KEY = "debug.projectnublar.status";

    /** A need in {@link #STATUS_KEY}; its arguments are the name of the need and that of its band. */
    public static final String NEED_KEY = "debug.projectnublar.status.need";

    /**
     * The last change of the activity. Its arguments are the names of the old and the new one, the cause, and the
     * seconds since then.
     */
    public static final String CHANGE_KEY = "debug.projectnublar.change";

    /** {@link #CHANGE_KEY} for an animal that has had one activity only. */
    public static final String NO_CHANGE_KEY = "debug.projectnublar.change.none";

    /** A cause that names something; its arguments are the cause and the name. */
    public static final String SUBJECT_KEY = "debug.projectnublar.change.subject";

    private static final String BAND_KEY = "debug.projectnublar.band.";
    private static final String GATE_KEY = "debug.projectnublar.gate.";
    private static final int TICKS_PER_SECOND = 20;

    /**
     * The path in the info dump. Its arguments are the number of the next node, the number of nodes, whether the path
     * reaches its target, whether the walk is over, the last node, the target, and the blocks between these two.
     */
    public static final String PATH_KEY = "debug.projectnublar.path";

    /** The last corner that the body cut; its arguments are the node of the path and the age in ticks. */
    public static final String CUT_CORNER_KEY = "debug.projectnublar.cut_corner";

    /** No corner was cut in the last 200 ticks. */
    public static final String NO_CUT_CORNER_KEY = "debug.projectnublar.no_cut_corner";

    /**
     * The measured ground of the animal. Its arguments are how the measure ended, the floor cells, all cells, the
     * version and the age in ticks.
     */
    public static final String ROOM_KEY = "debug.projectnublar.room";

    /** {@link #ROOM_KEY} for ground that has changed since. */
    public static final String ROOM_STALE_KEY = "debug.projectnublar.room.stale";

    /** The ground of the animal is not measured. The click asks for one measure. */
    public static final String NO_ROOM_KEY = "debug.projectnublar.room.none";

    public DebugStick(Properties properties) {
        super(properties);
    }

    /** Returns the key of the name of an end of a measure in {@link #ROOM_KEY}. */
    public static String roomKey(RoomRecord.Result result) {
        return switch (result) {
            case COMPLETE -> ROOM_KEY + ".enclosed";
            case OPEN -> ROOM_KEY + ".cap_reached";
            case UNKNOWN -> ROOM_KEY + ".unavailable";
        };
    }

    /** Returns the key of the name of a band in {@link #NEED_KEY}. */
    public static String bandKey(NeedBands.Band band) {
        return BAND_KEY + band.name().toLowerCase(Locale.ROOT);
    }

    /**
     * Returns the key of the cause of a change.
     *
     * @param rung the activity whose gate is the cause
     * @param hasOpened whether the gate opened; else it went away
     */
    public static String causeKey(DinoActivity rung, boolean hasOpened) {
        return GATE_KEY + rung.name().toLowerCase(Locale.ROOT) + (hasOpened ? ".due" : ".over");
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        if(interactionTarget instanceof Dinosaur dinosaur) {
            if (dinosaur.level() instanceof ServerLevel && player.isShiftKeyDown() && mayRead(player)) {
                player.sendOverlayMessage(dinosaur.nextTuningLine());
            } else if (dinosaur.level() instanceof ServerLevel level && mayRead(player)) {
                player.sendOverlayMessage(statusLine(dinosaur));
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal(dinosaur.getName().getString() + " #" + dinosaur.getId() + " at " + dinosaur.blockPosition().toShortString()));
                // A leash restricts the animal to 5 blocks round the holder.
                lines.add(Component.literal("Leashed: " + dinosaur.isLeashed() + ", restriction: " + (dinosaur.hasHome()
                        ? "centre " + dinosaur.getHomePosition().toShortString() + ", radius " + dinosaur.getHomeRadius()
                        : "none")));
                lines.add(changeLine(dinosaur, level));
                addMovementDebug(dinosaur, level, lines);
                lines.add(Component.literal("Health: " + dinosaur.getHealth() + ", hunger: " + DinoNeedsUtils.getCurrentHunger(dinosaur)
                        + ", thirst: " + DinoNeedsUtils.getCurrentThirst(dinosaur)
                        + ", stamina: " + DinoNeedsUtils.getCurrentStamina(dinosaur)));
                // Why an animal eats, hunts or does not: the flags the eating and hunting behaviours start on.
                lines.add(Component.literal("Hungry flag: " + DinoNeedsUtils.isHungry(dinosaur)
                        + ", hunting: " + BrainUtil.hasMemory(dinosaur, MemoryModuleTypeInit.HUNTING.get())
                        + ", next hunger tick in " + dinosaur.ticksToNextHungerTick() + " ticks"));
                lines.add(Component.literal(riskBehaviourLine(dinosaur)));
                lines.add(Component.literal(lookLine(dinosaur)));

                for (Component line : lines) {
                    player.sendSystemMessage(line);
                    Constants.LOG.info("[debug stick] {}", line.getString());
                }
            }
            if (player.isShiftKeyDown()) {
                // Consumed on both sides, so the sneak-use in the air (colour layers) does not also fire.
                return InteractionResult.SUCCESS;
            }
        }
        return super.interactLivingEntity(stack, player, interactionTarget, usedHand);
    }

    /** Whether a use on an animal tells this player anything. */
    private static boolean mayRead(Player player) {
        return player.isCreative()
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /** The activity and the need from the two synced bytes, as a client has them too, and the band of that need. */
    private static Component statusLine(Dinosaur dinosaur) {
        byte need = dinosaur.getEntityData().get(Dinosaur.URGENT_NEED);
        NeedBands.Band band = bandOf(dinosaur, UrgentNeed.byId(need));
        Component needText = UrgentNeed.textOf(need);
        return Component.translatable(STATUS_KEY,
                DinoActivity.textOf(dinosaur.getEntityData().get(Dinosaur.ACTIVITY)),
                band == null ? needText
                        : Component.translatable(NEED_KEY, needText, Component.translatable(bandKey(band))));
    }

    private static @Nullable NeedBands.Band bandOf(Dinosaur dinosaur, UrgentNeed need) {
        return switch (need) {
            case NONE -> null;
            case HUNGER -> dinosaur.hungerBand();
            case THIRST -> dinosaur.thirstBand();
            case REST -> dinosaur.staminaBand();
        };
    }

    /** What the animal did before, what it does since then, why it changed, and when. */
    private static Component changeLine(Dinosaur dinosaur, ServerLevel level) {
        RungChange change = dinosaur.lastChange();
        if (change == null) {
            return Component.translatable(NO_CHANGE_KEY);
        }
        Component cause = Component.translatable(causeKey(change.gate(), change.hasOpened()));
        if (change.subject() != null) {
            cause = Component.translatable(SUBJECT_KEY, cause, change.subject().text());
        }
        return Component.translatable(CHANGE_KEY,
                Component.translatable(change.from().translationKey()),
                Component.translatable(change.to().translationKey()),
                cause, (level.getGameTime() - change.gameTime()) / TICKS_PER_SECOND);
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
    private static void addMovementDebug(Dinosaur dinosaur, ServerLevel level, List<Component> lines) {
        Brain<?> brain = dinosaur.getBrain();
        lines.add(Component.literal("Running: " + brain.getRunningBehaviors().stream()
                .map(behaviour -> behaviour.getClass().getSimpleName()).collect(Collectors.joining(", "))));

        WalkTarget walkTarget = brain.getMemory(MemoryModuleType.WALK_TARGET).orElse(null);
        lines.add(Component.literal(walkTarget == null ? "Walk target: none"
                : "Walk target: " + walkTarget.getTarget().currentBlockPosition().toShortString()
                + " (close enough " + walkTarget.getCloseEnoughDist() + ", speed " + walkTarget.getSpeedModifier() + ")"));

        Path path = dinosaur.getNavigation().getPath();
        lines.add(path == null ? Component.literal("Path: none") : pathLine(path, dinosaur.getNavigation().isDone()));
        lines.add(cutCornerLine(dinosaur));

        lines.add(Component.literal("Can't reach walk target since: " + brain.getMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
                .map(tick -> (level.getGameTime() - tick) + " ticks").orElse("-")));

        lines.add(Component.literal("Idle: " + dinosaur.isIdle() + " (eating " + dinosaur.isEating() + ", drinking " + dinosaur.isDrinking()
                + ", resting " + dinosaur.isResting() + ", sitting " + dinosaur.isSitting()
                + ", roaring " + dinosaur.isRoaring() + ", attacking " + dinosaur.isAttacking() + ")"));
        lines.add(roomLine(dinosaur, level));
    }

    /** The path in use: how far the animal is on it, and where it really ends beside the target it was asked for. */
    private static Component pathLine(Path path, boolean isDone) {
        Node end = path.getEndNode();
        return Component.translatable(PATH_KEY, path.getNextNodeIndex(), path.getNodeCount(), path.canReach(), isDone,
                end == null ? "-" : end.asBlockPos().toShortString(), path.getTarget().toShortString(),
                String.format(Locale.ROOT, "%.1f", path.getDistToTarget()));
    }

    private static Component cutCornerLine(Dinosaur dinosaur) {
        SearchControl walk = SearchControl.of(dinosaur);
        BlockPos corner = walk == null ? null : walk.lastCutCorner();
        return corner == null
                ? Component.translatable(NO_CUT_CORNER_KEY)
                : Component.translatable(CUT_CORNER_KEY, corner.toShortString(), walk.ticksSinceCutCorner());
    }

    /**
     * What is known of the animal's ground. With no measure of it the click asks for one, which is done some ticks
     * later; more clicks before that ask for none.
     */
    private static Component roomLine(Dinosaur dinosaur, ServerLevel level) {
        RoomRecord room = RoomRecords.recordFor(dinosaur);
        return room == null
                ? Component.translatable(NO_ROOM_KEY)
                : Component.translatable(room.stale() ? ROOM_STALE_KEY : ROOM_KEY,
                        Component.translatable(roomKey(room.result())), withThousands(room.floorCells()),
                        withThousands(room.cells()), room.version(), withThousands(level.getGameTime() - room.measuredAt()));
    }

    private static String withThousands(long number) {
        return String.format(Locale.ROOT, "%,d", number);
    }

    @Override
    public Component getName(ItemStack pStack) {
        return Component.literal("Dev Debug Stick");
    }
}
