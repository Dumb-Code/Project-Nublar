package net.dumbcode.projectnublar.client.vehicle;

import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.TyreMark;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * One square of a tyre mark. It lies flat on the ground, shows its part of the print and fades in
 * 10 seconds, or sooner when a crowd of vehicles needs its room. When the block under it goes, it
 * goes too.
 */
class TyreMarkParticle extends VehicleParticle {
    /** The most squares of all vehicles that live at a time. */
    static final ParticleLimit LIMIT = new ParticleLimit(4096);

    /** How long a mark shows, in ticks. */
    static final int LIFE_TICKS = 200;

    private static final Optional<ParticleLimit> LIMITED = Optional.of(LIMIT);

    /**
     * The pictures: one per tread in the black of the tyre, in the order of the ids of {@code
     * Tread}, and then one per tread in white, which takes the colour of the ground.
     */
    private static final int BLACK_PICTURES = Tread.values().length;

    private static final int LAST_PICTURE = 2 * BLACK_PICTURES - 1;

    /** A mark begins with 80 % opacity, in the colours of its picture. */
    private static final int COLOUR = 0xCCFFFFFF;

    /**
     * The game does not draw a pixel with less than 10 % opacity. That is this share of the opacity
     * at birth, so a mark that ended lower would be gone before its time.
     */
    private static final float LAST_SHARE = 0.125F;

    /** A mark looks for its block once in so many ticks. */
    private static final int LOOK_TICKS = 10;

    /** The block ends where the mark lies when its top is as near as this, in blocks. */
    private static final double SAME_HEIGHT = 0.02;

    /**
     * The marks are drawn before the shadows, the light on the road and the smoke, and with no
     * depth of their own: so all of those show over a mark, and marks that cross do not flicker.
     * This is the game's only way to draw a see-through particle with no depth.
     */
    private static final Layer LAYER =
            new Layer(
                    false, TextureAtlas.LOCATION_PARTICLES, RenderPipelines.WEATHER_NO_DEPTH_WRITE);

    private final Quaternionf turn;
    private final float aheadOnPicture;
    private final float behindOnPicture;

    /** The block that it lies on, and the height of the top of that block in the world. */
    private final BlockPos ground;

    private final double groundTop;

    /** In which of the ticks it looks, so that not all marks look in the same one. */
    private final int lookTick;

    /** The room that it shares with all other squares, and its number there. */
    private TyreMarkRule.@Nullable Room room;

    private long number;

    TyreMarkParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            TyreMark options,
            TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite, COLOUR, TyreMarkRule.width(options.tread()), LIFE_TICKS);
        turn = turnTo(options.yaw());
        // The print goes up the picture: it begins at the lower side.
        aheadOnPicture = 1.0F - options.printEnd();
        behindOnPicture = 1.0F - options.printStart();
        groundTop = y - TyreMarkRule.HEIGHT;
        ground = BlockPos.containing(x, groundTop - SAME_HEIGHT, z);
        lookTick = random.nextInt(LOOK_TICKS);
    }

    /**
     * Returns the turn that lays a picture on the ground with its face up and its upper side ahead.
     *
     * @param yaw where ahead is, in degrees as an entity's yaw
     */
    static Quaternionf turnTo(float yaw) {
        return new Quaternionf()
                .rotationY((float) Math.toRadians(180.0 - yaw))
                .rotateX((float) (-Math.PI / 2.0));
    }

    /**
     * Takes the colour of the ground, on sand, snow and mud.
     *
     * @param blocks the blocks of the level
     * @return whether it did; then it needs its white picture
     */
    boolean takeColour(BlockGetter blocks) {
        BlockState state = blocks.getBlockState(ground);
        if (!TyreMarkRule.isLoose(GroundKind.of(state))) {
            return false;
        }
        int colour = TyreMarkRule.looseColour(state.getMapColor(blocks, ground).col);
        setColor(ARGB.redFloat(colour), ARGB.greenFloat(colour), ARGB.blueFloat(colour));
        return true;
    }

    /** Takes its place among the squares of all vehicles. Without it the square is alone. */
    void takeRoom(TyreMarkRule.Room shared) {
        room = shared;
        number = shared.add();
    }

    private float pushedOut() {
        return room == null ? 0.0F : room.pushedOut(number);
    }

    /** A mark lies still. */
    @Override
    public void tick() {
        if (age++ >= lifetime
                || pushedOut() >= 1.0F
                || (age % LOOK_TICKS == lookTick && !hasGround(level))) {
            remove();
        }
    }

    /**
     * Returns whether the block under the mark still ends where the mark lies.
     *
     * @param blocks the blocks of the level
     */
    boolean hasGround(BlockGetter blocks) {
        double top = TyreMarkRule.top(blocks.getBlockState(ground), blocks, ground, x, z);
        return Math.abs(top - groundTop) <= SAME_HEIGHT;
    }

    /**
     * A mark gets weaker by the same step in each tick, down to the last that still shows. One that
     * has to make room does so with each new square.
     */
    @Override
    protected float fade(float life) {
        return 1.0F - (1.0F - LAST_SHARE) * Math.max(life, pushedOut());
    }

    @Override
    protected void draw(QuadParticleRenderState state, Camera camera, float partialTick) {
        extractRotatedQuad(state, camera, turn, partialTick);
    }

    @Override
    protected float getV0() {
        return sprite.getV(aheadOnPicture);
    }

    @Override
    protected float getV1() {
        return sprite.getV(behindOnPicture);
    }

    @Override
    protected Layer getLayer() {
        return LAYER;
    }

    @Override
    public Optional<ParticleLimit> getParticleLimit() {
        return LIMITED;
    }

    /**
     * Makes the squares of tyre marks.
     *
     * @param sprites the prints: the black ones in the order of the ids of {@code Tread}, then the
     *     white ones
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<TyreMark> {
        /** Binds the pictures. */
        Provider {
            Objects.requireNonNull(sprites, "sprites");
        }

        @Override
        public TyreMarkParticle createParticle(
                TyreMark options,
                ClientLevel level,
                double x,
                double y,
                double z,
                double speedX,
                double speedY,
                double speedZ,
                RandomSource random) {
            // The game picks a picture by an age: 0 is the first one and 3 of 3 the last one.
            int black = options.tread().id();
            TyreMarkParticle mark =
                    new TyreMarkParticle(level, x, y, z, options, sprites.get(black, LAST_PICTURE));
            if (mark.takeColour(level)) {
                mark.setSprite(sprites.get(BLACK_PICTURES + black, LAST_PICTURE));
            }
            return mark;
        }
    }
}
