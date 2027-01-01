package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;

/**
 * Registers every custom {@link MemoryModuleType} used by the dinosaur brains (SmartBrainLib).
 *
 * <p>The registered id strings are save-data contracts and must never change.
 */
public class MemoryModuleTypeInit {
    public static final DeferredRegister<MemoryModuleType<?>> MEMORIES =
            DeferredRegister.create(Constants.MODID, Registries.MEMORY_MODULE_TYPE);

    // Feeding and drinking.
    public static final DeferredSupplier<MemoryModuleType<Integer>> MEAL_COUNTER =
            MEMORIES.register("meal_counter", () -> new MemoryModuleType<>(Optional.empty()));

    // Turf wars.
    public static final DeferredSupplier<MemoryModuleType<Byte>> INITIATED_TURF_WAR =
            MEMORIES.register("initiate_turf_war", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Integer>> TURF_WAR_MEMBER =
            MEMORIES.register("turf_war_entity_id", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Integer>> TURF_WAR_OUTCOME =
            MEMORIES.register("turf_war_outcome_id", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Dinosaur>> SOCIAL_TARGET =
            MEMORIES.register("social_dino_entity", () -> new MemoryModuleType<>(Optional.empty()));

    // Need-state flags.
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_HUNGRY =
            MEMORIES.register("is_dino_hungry", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_DRINKING =
            MEMORIES.register("is_dino_drinking", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_STARVING =
            MEMORIES.register("is_dino_starving", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_DEHYDRATED =
            MEMORIES.register("is_dino_dehydrated", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_EXHAUSTED =
            MEMORIES.register("is_dino_exhausted", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_THIRSTY =
            MEMORIES.register("is_dino_thirsty", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_TIRED =
            MEMORIES.register("is_dino_tired", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_RESTING =
            MEMORIES.register("is_dino_resting", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_SITTING =
            MEMORIES.register("is_dino_sitting", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> GETTING_UP =
            MEMORIES.register("is_dino_rising", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_EATING =
            MEMORIES.register("is_dino_eating", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> IS_ROARING =
            MEMORIES.register("is_dino_roaring", () -> new MemoryModuleType<>(Optional.empty()));

    // Resource discovery and hunting.
    public static final DeferredSupplier<MemoryModuleType<BlockPos>> HAS_FOUND_WATER =
            MEMORIES.register("found_water_source", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<BlockPos>> HAS_FOUND_FEEDER =
            MEMORIES.register( "found_feeder", ()-> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> HUNTING =
            MEMORIES.register("is_dino_hunting", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> WANTS_TO_BREAK_FENCE =
            MEMORIES.register("wants_to_break_fence", () -> new MemoryModuleType<>(Optional.empty()));

    // The gates of the activity ladder. Present: the rung may run. None has a codec, so none is saved.
    public static final DeferredSupplier<MemoryModuleType<Boolean>> AVOID_DUE =
            MEMORIES.register("avoid_due", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> HUNT_DUE =
            MEMORIES.register("hunt_due", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> FEED_DUE =
            MEMORIES.register("feed_due", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> REST_DUE =
            MEMORIES.register("rest_due", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> HERD_TRAVEL_DUE =
            MEMORIES.register("herd_travel_due", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> BREED_DUE =
            MEMORIES.register("breed_due", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Boolean>> SOCIAL_DUE =
            MEMORIES.register("social_due", () -> new MemoryModuleType<>(Optional.empty()));

    // TODO(DEAD): pre-existing note in the original source asked to remove this memory.
    public static final DeferredSupplier<MemoryModuleType<Boolean>> BRAIN_OVERRIDE =
            MEMORIES.register("is_brain_overridden", () -> new MemoryModuleType<>(Optional.empty()));

    // Breeding and offspring.
    public static final DeferredSupplier<MemoryModuleType<UUID>> MATE_UUID =
            MEMORIES.register("dino_mate_id", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<Dinosaur>> MATE =
            MEMORIES.register("dino_mate", () -> new MemoryModuleType<>(Optional.empty()));
    public static final DeferredSupplier<MemoryModuleType<List<Dinosaur>>> NEAREST_DINOSAURS =
            MEMORIES.register("dino_nearby_peers", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredSupplier<MemoryModuleType<Map<Player, Integer>>> PLAYER_REPUTATION =
            MEMORIES.register("player_reputation", () -> new MemoryModuleType<>(Optional.empty()));

    public static void loadClass() {
        MEMORIES.register();
    }
}
