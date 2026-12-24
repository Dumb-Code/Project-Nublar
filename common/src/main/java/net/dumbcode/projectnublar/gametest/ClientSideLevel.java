package net.dumbcode.projectnublar.gametest;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.entity.EntityLookup;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.LevelTickAccess;
import org.jetbrains.annotations.Nullable;

/**
 * A client's view of a server level, for the one test that needs an animal on a client: it says
 * that it is a client, reads the world from the server level, and shows, plays and changes nothing.
 * It holds no entities.
 */
final class ClientSideLevel extends Level {
    private final ServerLevel server;
    private final LevelEntityGetter<Entity> noEntities =
            new LevelEntityGetterAdapter<>(
                    new EntityLookup<>(),
                    new EntitySectionStorage<>(Entity.class, chunk -> Visibility.HIDDEN));

    ClientSideLevel(ServerLevel server) {
        super(
                (WritableLevelData) server.getLevelData(),
                server.dimension(),
                server.registryAccess(),
                server.dimensionTypeRegistration(),
                true,
                false,
                0L,
                0);
        this.server = server;
    }

    @Override
    public void sendBlockUpdated(
            BlockPos pos, BlockState old, BlockState current, int updateFlags) {}

    @Override
    public void playSeededSound(
            @Nullable Entity except,
            double x,
            double y,
            double z,
            Holder<SoundEvent> sound,
            SoundSource source,
            float volume,
            float pitch,
            long seed) {}

    @Override
    public void playSeededSound(
            @Nullable Entity except,
            Entity sourceEntity,
            Holder<SoundEvent> sound,
            SoundSource source,
            float volume,
            float pitch,
            long seed) {}

    @Override
    public void explode(
            @Nullable Entity source,
            @Nullable DamageSource damageSource,
            @Nullable ExplosionDamageCalculator damageCalculator,
            double x,
            double y,
            double z,
            float r,
            boolean fire,
            Level.ExplosionInteraction interactionType,
            ParticleOptions smallExplosionParticles,
            ParticleOptions largeExplosionParticles,
            WeightedList<ExplosionParticleInfo> blockParticles,
            Holder<SoundEvent> explosionSound) {}

    @Override
    public void setRespawnData(LevelData.RespawnData respawnData) {}

    @Override
    public void destroyBlockProgress(int id, BlockPos blockPos, int progress) {}

    @Override
    public void levelEvent(@Nullable Entity source, int type, BlockPos pos, int data) {}

    @Override
    public void gameEvent(Holder<GameEvent> gameEvent, Vec3 position, GameEvent.Context context) {}

    @Override
    public String gatherChunkSourceStats() {
        return this.server.gatherChunkSourceStats();
    }

    @Override
    public LevelData.RespawnData getRespawnData() {
        return this.server.getRespawnData();
    }

    @Override
    public @Nullable Entity getEntity(int id) {
        return this.server.getEntity(id);
    }

    /** Raw, because the element type of vanilla is another one on NeoForge. */
    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public Collection dragonParts() {
        return List.of();
    }

    @Override
    public TickRateManager tickRateManager() {
        return this.server.tickRateManager();
    }

    @Override
    public @Nullable MapItemSavedData getMapData(MapId id) {
        return this.server.getMapData(id);
    }

    @Override
    public Scoreboard getScoreboard() {
        return this.server.getScoreboard();
    }

    @Override
    public RecipeAccess recipeAccess() {
        return this.server.recipeAccess();
    }

    @Override
    protected LevelEntityGetter<Entity> getEntities() {
        return this.noEntities;
    }

    @Override
    public ClockManager clockManager() {
        return this.server.clockManager();
    }

    @Override
    public EnvironmentAttributeSystem environmentAttributes() {
        return this.server.environmentAttributes();
    }

    @Override
    public PotionBrewing potionBrewing() {
        return this.server.potionBrewing();
    }

    @Override
    public FuelValues fuelValues() {
        return this.server.fuelValues();
    }

    @Override
    public ChunkSource getChunkSource() {
        return this.server.getChunkSource();
    }

    @Override
    public Holder<Biome> getUncachedNoiseBiome(int quartX, int quartY, int quartZ) {
        return this.server.getUncachedNoiseBiome(quartX, quartY, quartZ);
    }

    @Override
    public int getSeaLevel() {
        return this.server.getSeaLevel();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.server.enabledFeatures();
    }

    @Override
    public List<? extends Player> players() {
        return this.server.players();
    }

    @Override
    public LevelTickAccess<Block> getBlockTicks() {
        return this.server.getBlockTicks();
    }

    @Override
    public LevelTickAccess<Fluid> getFluidTicks() {
        return this.server.getFluidTicks();
    }

    @Override
    public WorldBorder getWorldBorder() {
        return this.server.getWorldBorder();
    }
}
