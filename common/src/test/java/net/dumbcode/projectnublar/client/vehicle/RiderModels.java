package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.constant.dataticket.DataTicket;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Player models in the pose in which the game draws a rider of a vehicle. */
public final class RiderModels {
    private RiderModels() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the model of a rider with the pose of {@link RiderPose}.
     *
     * @param left his seat, in blocks to the left of the middle of the vehicle
     * @param handsAreFree false while he uses an item
     * @param ageInTicks his age, which moves his breath
     * @param slim whether his skin has slim arms
     */
    public static PlayerModel onSeat(
            double left, boolean handsAreFree, float ageInTicks, boolean slim) {
        AvatarRenderState state = sitting();
        state.ageInTicks = ageInTicks;
        RiderPose.write(state, new BodyMotion().pose(1.0F), 0.6F, left, handsAreFree);
        PlayerModel model = posedByTheGame(state, slim);
        RiderPose.poseLimbs(model, state);
        return model;
    }

    /** Returns a model with the pose that the game alone gives it. */
    static PlayerModel posedByTheGame(AvatarRenderState state, boolean slim) {
        PlayerModel model =
                new PlayerModel(
                        LayerDefinition.create(
                                        PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64)
                                .bakeRoot(),
                        slim);
        model.setupAnim(state);
        return model;
    }

    /** Returns the state of a player who sits, at the age of 0. */
    static AvatarRenderState sitting() {
        AvatarRenderState state = new Rider();
        state.isPassenger = true;
        return state;
    }

    /** The game supplies this map through a mixin. Common tests have no mixins. */
    private static final class Rider extends AvatarRenderState {
        private final Map<DataTicket<?>, Object> data = new HashMap<>();

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return data;
        }
    }
}
