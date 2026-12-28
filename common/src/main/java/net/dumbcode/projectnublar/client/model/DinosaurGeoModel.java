package net.dumbcode.projectnublar.client.model;

import com.geckolib.cache.animation.Animation;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The model of every dinosaur species. An animal draws the model that its skin is painted for
 * ({@link DinosaurRenderer#MODEL}): the one of its skin set, else the one of its species, which can be another one
 * for the males (the Tyrannosaurus rex: the "ember" model). It draws one texture ({@link DinosaurRenderer#TEXTURE}),
 * its finished skin. The always-on breathing sway (fix P12a) is added by {@code DinosaurRenderer} in the bone pass.
 *
 * <p>The clips come from the animation file of {@link Dinosaur#drawnModel()}, as the list of clips and their lengths do
 * ({@code DinoAnimationAvailability}, {@code DinoAnimationLengths}), so an animal plays only clips that its file has.
 * One clip is made from the file: the walk from its end, for an animal that steps back ({@link Dinosaur#madeClip}).
 * Render thread only.
 */
public class DinosaurGeoModel extends DefaultedEntityGeoModel<Dinosaur> {
    /** The files of each model that an animal of the species drew, by the name of the model. */
    private final Map<Identifier, Files> filesByModel = new HashMap<>();

    /** The model of the species {@code assetSubpath} ({@code projectnublar:<species id>}). */
    public DinosaurGeoModel(Identifier assetSubpath) {
        this(assetSubpath, null);
    }

    /**
     * The model of the species {@code assetSubpath} whose males use the model and animation file
     * {@code maleAssetSubpath} ({@code null}: the species files, as the females).
     */
    public DinosaurGeoModel(Identifier assetSubpath, @Nullable Identifier maleAssetSubpath) {
        super(assetSubpath);
        filesOf(assetSubpath);
        if (maleAssetSubpath != null) {
            filesOf(maleAssetSubpath);
        }
    }

    /** The files of a model. The paths are made once, because each animal asks in each frame. */
    private Files filesOf(Identifier model) {
        Files files = this.filesByModel.get(model);
        if (files == null) {
            files = new Files(buildFormattedModelPath(model), buildFormattedAnimationPath(model));
            this.filesByModel.put(model, files);
        }
        return files;
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return filesOf(renderState.getGeckolibData(DinosaurRenderer.MODEL)).model();
    }

    @Override
    public Identifier getAnimationResource(Dinosaur animatable) {
        return filesOf(animatable.drawnModel()).animation();
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(DinosaurRenderer.TEXTURE);
    }

    /** Returns a clip that the mod makes from the file of the model, or one of the file itself. */
    @Override
    public @Nullable Animation getBakedAnimation(Dinosaur animatable, String name) {
        Animation made = animatable.madeClip(name);
        return made == null ? super.getBakedAnimation(animatable, name) : made;
    }

    /**
     * The files of one model.
     *
     * @param model     the path of the geometry
     * @param animation the path of the clips
     */
    private record Files(Identifier model, Identifier animation) {
    }
}
