package net.dumbcode.projectnublar.client.vehicle;

import java.util.function.Function;
import net.dumbcode.projectnublar.entity.vehicle.VehicleClientHooks;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;

/**
 * The client set-up of the vehicles. Each loader's client entry point calls {@link #init}, {@link
 * #registerRenderers} and {@link #registerParticles} once, and {@link #clientTick} at the end of
 * each client tick.
 */
public final class VehicleClientInit {
    private VehicleClientInit() {
        throw new AssertionError("No instances");
    }

    /** How a loader registers a particle that draws sprites. A method reference fits it. */
    public interface ParticleRegistrar {
        /**
         * Registers one particle.
         *
         * @param type the particle type
         * @param provider makes the particle's provider from its sprites
         * @param <T> the options of the particle
         */
        <T extends ParticleOptions> void register(
                ParticleType<T> type, Function<SpriteSet, ParticleProvider<T>> provider);
    }

    /** Joins the vehicles to this client. Call it once, on the client thread or before it runs. */
    public static void init() {
        VehicleClientHooks.tick = VehicleClientInit::vehicleTick;
        VehicleClientHooks.entityEvent = VehicleClientInit::entityEvent;
        VehicleClientHooks.localRides = VehicleClientInit::localRides;
        VehicleClientHooks.localHeld = VehicleKeys::held;
        VehicleClientHooks.body = RiderPose::bodyPoint;
        VehicleClientHooks.isDrawnOn = DeckPlaces::isDrawnOn;
        VehicleClientHooks.endUsePress = VehicleClientInit::endUsePress;
        VehicleClientHooks.icon = AssembledVehicleItemRenderer::provider;
        VehicleCorrectionPayload.setHandler(VehicleClientInit::corrected);
        DeckRiderPayload.setHandler(DeckPlaces::take);
        DeckPlaces.init();
    }

    /** With the option "Toggle" each press turns the key round, so a second one ends the first. */
    private static void endUsePress() {
        Options options = Minecraft.getInstance().options;
        if (options.keyUse.isDown()) {
            options.keyUse.setDown(options.toggleUse().get());
        }
    }

    /** Registers the renderers. A section is never drawn: its vehicle is. */
    public static void registerRenderers() {
        EntityRenderers.register(
                VehicleInit.JEEP.get(), context -> new VehicleRenderer(context, VehicleKind.JEEP));
        // The type is named, because the truck's own class would not fit the shared renderer.
        EntityRenderers.<VehicleEntity>register(
                VehicleInit.TRUCK.get(),
                context -> new VehicleRenderer(context, VehicleKind.TRUCK));
        EntityRenderers.register(VehicleInit.SECTION.get(), NoopRenderer::new);
    }

    /**
     * Registers the smoke, the sparks, the wind lines and the tyre marks.
     *
     * @param registrar the loader's way to register one
     */
    public static void registerParticles(ParticleRegistrar registrar) {
        registrar.register(VehicleInit.SMOKE.get(), SmokeParticle.Provider::new);
        registrar.register(VehicleInit.SPARK.get(), SparkParticle.Provider::new);
        registrar.register(VehicleInit.WIND_LINE.get(), WindLineParticle.Provider::new);
        registrar.register(VehicleInit.TYRE_MARK.get(), TyreMarkParticle.Provider::new);
    }

    /** Runs at the end of each client tick. */
    public static void clientTick() {
        VehicleKeys.clientTick();
        AimPick.tick();
        DeckRide.tick();
        GhostPart.tick();
        HeadlightField.tick();
        GroundLight.clientTick();
        VehicleView.tick();
    }

    /**
     * Runs at the end of a vehicle's client tick.
     *
     * @param vehicle the vehicle
     */
    public static void vehicleTick(VehicleEntity vehicle) {
        VehicleClientState.of(vehicle).tick(vehicle);
        AimPick.seen(vehicle);
        DeckRide.seen(vehicle);
        HeadlightField.seen(vehicle);
    }

    /**
     * Passes an event of a vehicle on to its looks and sounds. A landing of the car that the local
     * player drives is left out: his own car state has told his client already.
     *
     * @param vehicle the vehicle
     * @param id {@link VehicleEntity#EVENT_LANDING} or one of the three beside it
     */
    public static void entityEvent(VehicleEntity vehicle, byte id) {
        boolean landing =
                id == VehicleEntity.EVENT_LANDING || id == VehicleEntity.EVENT_BAD_LANDING;
        if (!landing || !vehicle.isLocalInstanceAuthoritative()) {
            VehicleClientState.of(vehicle).event(vehicle, id);
        }
    }

    /**
     * Puts the car of the local driver back to the place that the server names, and stops it. When
     * he drives that car no more, the server moves it in the usual way and nothing happens here.
     *
     * @param payload the server's place, yaw and pitch
     */
    public static void corrected(VehicleCorrectionPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null
                || !(level.getEntity(payload.vehicleId()) instanceof VehicleEntity vehicle)
                || !vehicle.isLocalInstanceAuthoritative()) {
            return;
        }
        vehicle.getInterpolation().cancel();
        vehicle.absSnapTo(payload.x(), payload.y(), payload.z(), payload.yaw(), payload.pitch());
        vehicle.placeSections();
        VehicleDrive.corrected(vehicle);
    }

    private static boolean localRides(VehicleEntity vehicle) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.getVehicle() == vehicle;
    }
}
