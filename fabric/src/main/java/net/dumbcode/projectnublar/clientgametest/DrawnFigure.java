package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * What the game draws of a player on or in a vehicle, and of the driver's own arms on the steering
 * wheel: the corners of each limb. The renderers of the game draw once more, into this collector.
 * Every place is one on the vehicle: ahead, left and up of the vehicle's place. Client thread only.
 */
final class DrawnFigure extends SubmitNodeStorage {
    private final Vec3 origin;
    private final float yaw;
    private final List<Limb> limbs = new ArrayList<>();

    /** The arms that a vehicle draws by itself. */
    private int looseArms;

    private DrawnFigure(Vec3 origin, float yaw) {
        this.origin = origin;
        this.yaw = yaw;
    }

    /**
     * One part of the model of a player.
     *
     * @param name its name in the model, as {@code left_arm}; a sleeve belongs to its arm
     * @param corners its corners on the vehicle
     */
    record Limb(String name, List<VehicleSpec.Point> corners) {}

    /**
     * Draws a player as the others see him.
     *
     * @param player a player of the client's level, who rides the vehicle or stands on it
     * @param car the vehicle
     * @param partialTick the part of the running tick, 0 to 1
     */
    static DrawnFigure of(Minecraft client, Player player, VehicleEntity car, float partialTick) {
        var dispatcher = client.getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.extractEntity(player, partialTick);
        Vec3 origin = VehicleRun.inWorld(car, new VehicleSpec.Point(0, 0, 0), partialTick);
        DrawnFigure drawn = new DrawnFigure(origin, car.getYRot(partialTick));
        dispatcher.submit(
                state,
                client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState,
                state.x - origin.x,
                state.y - origin.y,
                state.z - origin.z,
                new PoseStack(),
                drawn);
        require(!drawn.limbs.isEmpty(), "The game draws nothing of " + player.getPlainTextName());
        return drawn;
    }

    /** Returns how many arms the vehicle draws on its steering wheel. */
    static int armsOnTheWheel(Minecraft client, VehicleEntity car) {
        var dispatcher = client.getEntityRenderDispatcher();
        DrawnFigure drawn = new DrawnFigure(car.position(), car.getYRot());
        dispatcher.submit(
                dispatcher.extractEntity(car, VehicleRun.END_OF_TICK),
                client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState,
                0,
                0,
                0,
                new PoseStack(),
                drawn);
        return drawn.looseArms;
    }

    /** Returns the largest value of the corners of all limbs whose name passes. */
    double most(Predicate<String> name, ToDoubleFunction<VehicleSpec.Point> value) {
        double most = Double.NEGATIVE_INFINITY;
        for (Limb limb : this.limbs) {
            if (name.test(limb.name)) {
                for (VehicleSpec.Point corner : limb.corners) {
                    most = Math.max(most, value.applyAsDouble(corner));
                }
            }
        }
        require(Double.isFinite(most), "The figure has no such limb: " + names());
        return most;
    }

    /** Returns the smallest value of the corners of all limbs whose name passes. */
    double least(Predicate<String> name, ToDoubleFunction<VehicleSpec.Point> value) {
        return -most(name, corner -> -value.applyAsDouble(corner));
    }

    /** Returns the names of all limbs. */
    List<String> names() {
        return this.limbs.stream().map(Limb::name).distinct().toList();
    }

    private void keep(Model<?> model, PoseStack poses) {
        model.root()
                .visit(
                        poses,
                        (pose, path, index, cube) -> {
                            List<VehicleSpec.Point> corners = new ArrayList<>();
                            for (ModelPart.Polygon side : cube.polygons) {
                                for (ModelPart.Vertex corner : side.vertices()) {
                                    Vector3f place =
                                            pose.pose()
                                                    .transformPosition(
                                                            corner.worldX(),
                                                            corner.worldY(),
                                                            corner.worldZ(),
                                                            new Vector3f());
                                    corners.add(
                                            new VehicleSpec.Point(
                                                    VehicleSpec.forwardOf(
                                                            place.x, place.z, this.yaw),
                                                    VehicleSpec.leftOf(place.x, place.z, this.yaw),
                                                    place.y));
                                }
                            }
                            this.limbs.add(
                                    new Limb(
                                            path.startsWith("/") ? path.substring(1) : path,
                                            corners));
                        });
    }

    @Override
    public SubmitNodeCollection order(int order) {
        return new Recorder(this);
    }

    /** Keeps the models of players; the game draws nothing of it. */
    private static final class Recorder extends SubmitNodeCollection {
        private final DrawnFigure drawn;

        Recorder(DrawnFigure drawn) {
            this.drawn = drawn;
        }

        @Override
        @SuppressWarnings("checkstyle:parameternumber")
        public <S> void submitModel(
                Model<? super S> model,
                S state,
                PoseStack poses,
                RenderType type,
                int light,
                int overlay,
                int tint,
                @Nullable TextureAtlasSprite sprite,
                int outline,
                ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
            if (model instanceof PlayerModel) {
                // The game sets the pose when it draws, so here it is that of the last player.
                model.setupAnim(state);
                this.drawn.keep(model, poses);
            } else if (model instanceof Model.Simple) {
                this.drawn.looseArms++;
            }
        }
    }
}
