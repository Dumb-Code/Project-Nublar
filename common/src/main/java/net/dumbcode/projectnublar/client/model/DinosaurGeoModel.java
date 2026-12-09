package net.dumbcode.projectnublar.client.model;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The model of every dinosaur species: model and animations from the species id, and the texture of the base pass per
 * gender ({@link DinosaurRenderer#MALE}): the gender's plain base layer,
 * {@code textures/entity/<species>/<male|female>/base.png}. The colour layers draw on top of it, so with the layers off
 * an animal shows its base layer alone. The Velociraptor's {@code base.png} is still a whole painted skin: the art
 * team's raptor layers sit on another UV layout and wait to be fitted to the model. The always-on breathing sway (fix
 * P12a) is added by {@code DinosaurRenderer} in the bone pass.
 *
 * <p>A species can give its males their own model and animation file (the Tyrannosaurus rex: the "ember" model). The
 * male animation file must hold the same clips with the same lengths as the species file, because the clip lengths and
 * the list of clips are read from the species file for both genders ({@code DinoAnimationLengths},
 * {@code DinoAnimationAvailability}).
 */
public class DinosaurGeoModel extends DefaultedEntityGeoModel<Dinosaur> {
    private final Identifier maleBase;
    private final Identifier femaleBase;
    /** The model and animation file of the males, or {@code null} when both genders use the species files. */
    @Nullable
    private final DefaultedEntityGeoModel<Dinosaur> maleFiles;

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
        this.maleBase = baseTexture(assetSubpath, "male");
        this.femaleBase = baseTexture(assetSubpath, "female");
        this.maleFiles = maleAssetSubpath == null ? null : new DefaultedEntityGeoModel<>(maleAssetSubpath);
    }

    private static Identifier baseTexture(Identifier species, String gender) {
        return Identifier.fromNamespaceAndPath(species.getNamespace(),
                "textures/entity/" + species.getPath() + "/" + gender + "/base.png");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        if (maleFiles != null && renderState.getGeckolibData(DinosaurRenderer.MALE)) {
            return maleFiles.getModelResource(renderState);
        }
        return super.getModelResource(renderState);
    }

    @Override
    public Identifier getAnimationResource(Dinosaur animatable) {
        if (maleFiles != null && animatable.isMale()) {
            return maleFiles.getAnimationResource(animatable);
        }
        return super.getAnimationResource(animatable);
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(DinosaurRenderer.MALE) ? maleBase : femaleBase;
    }
}
