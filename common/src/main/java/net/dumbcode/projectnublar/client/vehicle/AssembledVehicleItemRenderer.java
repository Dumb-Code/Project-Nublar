package net.dumbcode.projectnublar.client.vehicle;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import net.dumbcode.projectnublar.client.renderer.CubeMeshes;
import net.dumbcode.projectnublar.entity.vehicle.VehicleBodyItem;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Draws the item of a finished vehicle: the model and the texture of its variation, at rest and
 * with every part on. The vehicle is one block long and its middle is the middle of the item; the
 * model {@code item/finished_vehicle} turns it and sizes it for the slot and the hand.
 *
 * <p>Client render thread only.
 */
final class AssembledVehicleItemRenderer extends GeoItemRenderer<VehicleBodyItem> {
    private static final float ITEM_MIDDLE = 0.5F;

    private final State state = new State();

    /** The middle of the vehicle, in blocks of the model file. */
    private final Vector3f middle;

    /** Makes the vehicle one block long. */
    private final float size;

    /** The model whose cubes {@link #cubes} holds; the game makes a new one when it reloads. */
    private @Nullable BakedGeoModel drawn;

    private CubeMeshes cubes = new CubeMeshes();

    private AssembledVehicleItemRenderer(VehicleBodyItem item) {
        super(new Model(item));
        VehicleSpec spec = item.kind().spec();
        middle =
                VehicleBones.of(item.kind())
                        .inFile(
                                (spec.nose() + spec.tail()) / 2.0,
                                0.0,
                                spec.height(item.variation()) / 2.0,
                                new Vector3f());
        size = (float) (spec.scale() / spec.length());
    }

    /**
     * Returns what GeckoLib asks for the renderer of an item.
     *
     * @param item the item of a finished vehicle
     */
    static GeoRenderProvider provider(VehicleBodyItem item) {
        return new GeoRenderProvider() {
            private @Nullable AssembledVehicleItemRenderer renderer;

            @Override
            public GeoItemRenderer<?> getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new AssembledVehicleItemRenderer(item);
                }
                return renderer;
            }
        };
    }

    /**
     * Returns the same object each time. The game keeps the picture of a slot while the render
     * state equals the one before; with a new state it would draw the whole model in every frame.
     * All icons of this item look the same, and each draw takes its light when it is submitted.
     */
    @Override
    public GeoRenderState createRenderState(VehicleBodyItem item, RenderData data) {
        return state;
    }

    /** The scale of the pass is 1 here, so the move to the middle of the item is in blocks. */
    @Override
    public void adjustRenderPose(RenderPassInfo<GeoRenderState> pass) {
        PoseStack poses = pass.poseStack();
        poses.translate(ITEM_MIDDLE, ITEM_MIDDLE, ITEM_MIDDLE);
        poses.scale(size, size, size);
        poses.translate(-middle.x, -middle.y, -middle.z);
    }

    /** Draws the cubes as {@link VehicleRenderer} does: GeckoLib's own way takes longer. */
    @Override
    public void submitRenderTasks(
            RenderPassInfo<GeoRenderState> pass,
            OrderedSubmitNodeCollector tasks,
            @Nullable RenderType type) {
        if (type == null || pass.model().isMissingno()) {
            super.submitRenderTasks(pass, tasks, type);
            return;
        }
        if (pass.model() != drawn) {
            drawn = pass.model();
            cubes = new CubeMeshes();
        }
        cubes.submit(pass, tasks, type);
    }

    /** Equal to itself only. GeckoLib's own state compares its values, and one is the time. */
    private static final class State implements GeoRenderState {
        private final Map<DataTicket<?>, Object> data = new Reference2ObjectOpenHashMap<>();

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return data;
        }
    }

    /** The files of one variation. */
    private static final class Model extends GeoModel<VehicleBodyItem> {
        private final Identifier model;
        private final Identifier texture;

        private Model(VehicleBodyItem item) {
            int index = item.variation() - 1;
            model = VehicleGeoModel.models(item.kind()).get(index);
            texture = VehicleGeoModel.textures(item.kind(), "").get(index);
        }

        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            return model;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            return texture;
        }

        /** GeckoLib asks for an id. No vehicle has a clip, so nothing loads it. */
        @Override
        public Identifier getAnimationResource(VehicleBodyItem item) {
            return model;
        }
    }
}
