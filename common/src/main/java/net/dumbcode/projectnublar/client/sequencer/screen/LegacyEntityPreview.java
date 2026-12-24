package net.dumbcode.projectnublar.client.sequencer.screen;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The preview animals of the Sequencer screen: one object for the info card of the Sequence tab and
 * one for the preview of the Edit tab. A dinosaur breathes and plays its main idle clip. A vanilla
 * animal and the player stand still, and with reduced motion a dinosaur does too.
 *
 * <p>No tick reaches an animal of a screen, so the screen counts the age of its dinosaur ({@link
 * #age}). An object shows one dinosaur at a time, and each new one starts at age 0. Client thread
 * only.
 */
final class LegacyEntityPreview {
    private static final String PREVIEW_UUID_NAME = Constants.MODID + ":preview/";

    /** The partial tick of an entity that stands still: at 1 GeckoLib moves no clip on. */
    private static final float STILL = 1.0F;

    /** The largest partial tick of an entity that moves. */
    private static final float LAST_PARTIAL_TICK = Math.nextDown(STILL);

    private final BakeCache.Room room;
    private final Game game;

    /** The age of the dinosaur that this object made last, in ticks. */
    private double ageTicks;

    /** Creates the preview animals of the info card. */
    LegacyEntityPreview() {
        this(BakeCache.Room.PRIORITY, new RunningGame());
    }

    /**
     * Creates the preview animals of a part of the screen.
     *
     * @param room where the skins of its dinosaurs go ({@code DrawnSkin.showInScreen})
     * @param game makes and draws the animals
     */
    LegacyEntityPreview(BakeCache.Room room, Game game) {
        this.room = Objects.requireNonNull(room, "room");
        this.game = Objects.requireNonNull(game, "game");
    }

    /** What the previews need of the game. A test gives its own. */
    interface Game {
        /** Makes an entity in the client level, or returns null when its type is off there. */
        @Nullable
        Entity make(EntityType<?> type);

        /** Returns a new render state of an entity, as its renderer extracts it. */
        EntityRenderState extract(LivingEntity entity, float partialTick);

        /** Returns the texture that a dinosaur draws in this frame, and asks for its skin. */
        Identifier skinOf(Dinosaur animal);

        /** Returns what the server sent of the species of a dinosaur, or null for none. */
        @Nullable
        SpeciesProjection speciesOf(Dinosaur animal);
    }

    /**
     * Creates a preview entity in the client level. Like 1.20.1 {@code EntityType.create(Level)},
     * only the type's feature flags are checked: 26.2's {@code create(Level, EntitySpawnReason)}
     * would also refuse a monster on Peaceful.
     *
     * <p>The preview gets the id -1, as vanilla's spawner display entity does ({@code
     * BaseSpawner.SET_DISPLAY_ENTITY_ID}). A 26.2 entity takes its id from {@code
     * Level.getNextEntityId()}, which is 0 on the client (only the server hands out ids), and
     * {@code getId()} throws on 0. The renderer reads the id of every living entity it draws.
     *
     * <p>It also gets the one UUID of its type ({@link #previewUuid}). The constructor gives each
     * entity a random UUID, and a look that comes from the UUID, such as the horns of a Triceratops
     * with no pick, would change each time the screen makes the animal again.
     */
    @Nullable
    Entity createPreview(EntityType<?> type) {
        this.ageTicks = 0;
        Entity entity = this.game.make(type);
        if (entity != null) {
            entity.setId(-1);
            entity.setUUID(previewUuid(EntityType.getKey(type)));
        }
        if (entity instanceof Dinosaur dinosaur) {
            dinosaur.drawnSkin().showInScreen(this.room);
        }
        return entity;
    }

    /**
     * Gives a preview dinosaur a genome to show. It stands there as an adult of average size of the
     * sex that the genome shows, so the female Dilophosaurus is larger than the male, as in the
     * world. A client does not know the height range of a species: where it cuts the average size
     * of a sex, the animal of the world is held to it and the one here is not.
     *
     * @param animal an animal of {@link #createPreview}
     * @param genome a genome from before the hatch, which does not change
     */
    void setGenome(Dinosaur animal, DinoData genome) {
        animal.setDinoData(PreviewSubject.withAverageSize(genome, this.game.speciesOf(animal)));
    }

    /**
     * Makes the dinosaur older by the time of a frame, so that its clip moves on. With reduced
     * motion its age stands still. Call it once per frame, before {@link #renderState}.
     *
     * @param stepSeconds the time since the last frame in seconds
     */
    void age(double stepSeconds) {
        if (!MotionSettings.reducedMotion()) {
            this.ageTicks += stepSeconds * AnimationChoice.TICKS_PER_SECOND;
        }
    }

    /**
     * Returns the UUID of every preview animal of a type: the same one at each call, in each world
     * and after a restart of the game.
     *
     * @param type the id of the entity type
     */
    static UUID previewUuid(Identifier type) {
        return UUID.nameUUIDFromBytes((PREVIEW_UUID_NAME + type).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Adds a group of entities to this frame. {@code GuiGraphicsExtractor} has no public method for
     * a mod's picture-in-picture state, but a screen extracts into the game's one GUI render state
     * ({@code Minecraft} gives {@code gameRenderState().guiRenderState} to {@code Gui}, which
     * builds the screen's extractor on it), and {@code graphics.entity} adds its state there the
     * same way.
     */
    void extractEntityGroup(GuiEntityGroupRenderState group) {
        Minecraft.getInstance()
                .gameRenderer
                .gameRenderState()
                .guiRenderState
                .addPicturesInPictureState(group);
    }

    /**
     * The entity's render state as 1.20.1 drew screen entities: no shadow, no outline, full light.
     * A fish is in water, so it stands upright. A dinosaur is in the pose of its age; after a
     * change of its model its clip starts again.
     */
    EntityRenderState renderState(LivingEntity entity) {
        if (entity instanceof Dinosaur dinosaur) {
            dinosaur.restartClipsIfModelChanged();
        }
        boolean moves = entity instanceof Dinosaur && !MotionSettings.reducedMotion();
        EntityRenderState renderState = this.game.extract(entity, moves ? setAge(entity) : STILL);
        renderState.shadowPieces.clear();
        renderState.outlineColor = 0;
        renderState.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        showAsInWater(renderState, entity instanceof AbstractFish);
        return renderState;
    }

    /** Gives an animal the whole ticks of its age, and returns the part of a tick that is left. */
    private float setAge(LivingEntity animal) {
        int wholeTicks = (int) this.ageTicks;
        animal.tickCount = wholeTicks;
        // The last part of a tick can round up to 1, which would hold the clip for this frame.
        return Math.min((float) (this.ageTicks - wholeTicks), LAST_PARTIAL_TICK);
    }

    /**
     * Returns the texture that a dinosaur draws in this frame. The card asks for it while it shows
     * a picture of an earlier frame, so that the skin stays loaded and a new one is seen.
     */
    Identifier skinOf(Dinosaur animal) {
        return this.game.skinOf(animal);
    }

    /**
     * Shows a fish as in water: vanilla's fish renderers lay a fish on its side out of it, and a
     * preview entity is in no water. Any other animal keeps its state.
     *
     * @param state the animal's render state
     * @param fish true for a fish
     */
    static void showAsInWater(EntityRenderState state, boolean fish) {
        if (fish && state instanceof LivingEntityRenderState living) {
            living.isInWater = true;
        }
    }

    /** The running client. */
    static final class RunningGame implements Game {
        @Override
        public @Nullable Entity make(EntityType<?> type) {
            Level level = Minecraft.getInstance().level;
            return type.isEnabled(level.enabledFeatures())
                    ? type.create(level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true))
                    : null;
        }

        @Override
        public EntityRenderState extract(LivingEntity entity, float partialTick) {
            return Minecraft.getInstance()
                    .getEntityRenderDispatcher()
                    .getRenderer(entity)
                    .createRenderState(entity, partialTick);
        }

        @Override
        public Identifier skinOf(Dinosaur animal) {
            return SkinLooks.skinOf(animal, FrameCount.now());
        }

        @Override
        public @Nullable SpeciesProjection speciesOf(Dinosaur animal) {
            return Dinosaur.speciesProjection(animal.getType());
        }
    }
}
