package net.dumbcode.projectnublar.client.model;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.BoneMask;
import net.dumbcode.projectnublar.client.renderer.mask.EyeshineMask;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What each dinosaur draws over its skin: the eyes that shine in the dark, the marks that glow, and
 * the closed eyelids. Each is one texture with the few bones that show it.
 *
 * <ul>
 *   <li>The eyeshine is made by code from the eyes that the animal wears, in the colour of its
 *       species. It never reads the skin on the screen, so it is the same before and after the skin
 *       is baked.
 *   <li>The glow marks are a file: {@code
 *       textures/entity/<species>/glow/<model>_<sex>_glowmask.png}. A model with no such file has
 *       no glow marks, and nothing asks for the texture.
 *   <li>The eyelids are the file of the eyelid row of the skin set. When the player picked the
 *       colour of another skin set for them, code makes the same lids in that colour.
 * </ul>
 *
 * <p>A pass is made when an animal first asks for it, and kept. So an animal that asks in each
 * frame makes no object and looks for no file. At most one mask is made in a frame, because each
 * takes some milliseconds: when a herd comes into view, the others draw with none until their turn.
 * Render thread only.
 */
public final class GlowMasks {
    private static final String EYES = "eyes";
    private static final String EYELIDS = "eyelids";
    private static final String SKIN_FOLDER = "textures/entity/";
    private static final String PICTURE = ".png";

    /** Where the texture manager has the eyeshine textures. No name of a mask ends in "_e". */
    private static final String EYESHINE_FOLDER = "dino_eyeshine/";

    /** Where it has the eyelids in the colour of another skin set. */
    private static final String EYELIDS_FOLDER = "dino_eyelids/";

    /** What a texel of a glow mask must not be: it draws as black in full light. */
    private static final int OPAQUE_BLACK = 0xFF000000;

    private static final long NEVER = Long.MIN_VALUE;

    private static final GlowMasks INSTANCE = new GlowMasks(new RunningGame());

    private final Game game;

    /** The passes of each skin that asked, by its checked files. */
    private final Map<SkinFiles.Resolved, Skin> skins = new IdentityHashMap<>();

    /** The frame that made the last mask, of any kind. */
    private long lastMadeFrame = NEVER;

    /**
     * Creates the masks, with none made.
     *
     * @param game what they read of the game, and where the textures go
     */
    GlowMasks(Game game) {
        this.game = game;
    }

    /**
     * One masked pass over the body of an animal. Immutable; one object serves every animal with
     * the same skin files.
     *
     * @param texture the texture that the pass draws
     * @param bones the bones that show it; a {@linkplain BoneMask#isBad() bad} mask draws the whole
     *     model
     */
    public record Pass(Identifier texture, BoneMask bones) {
        /** Checks that both parts are there. */
        public Pass {
            Objects.requireNonNull(texture, "texture");
            Objects.requireNonNull(bones, "bones");
        }
    }

    /** What the masks read of the game, and where their textures go. */
    interface Game {
        /** Returns the painted texels of a layer file; null while it is not read. */
        @Nullable
        SparseLayer layer(Identifier file);

        /** Returns the cube faces of a model for a skin of a size in texels. */
        ModelSurface surface(Identifier model, int skinSize);

        /**
         * Reads a file of the loaded resource packs.
         *
         * @return the picture, or null when no pack has the file
         * @throws IOException if the file is no picture
         */
        @Nullable
        Picture read(Identifier file) throws IOException;

        /** Returns the pigment table of a species, or null when it has none. */
        @Nullable
        PigmentTable pigments(Identifier species);

        /** Gives the texture manager a picture under a name, in place of the one before. */
        void upload(Identifier name, Picture picture);

        /** Frees the texture of a name, if there is one. */
        void release(Identifier name);
    }

    /** The texels of a picture as ARGB, row by row. */
    static final class Picture {
        final int[] argb;
        final int width;
        final int height;

        Picture(int[] argb, int width, int height) {
            this.argb = argb;
            this.width = width;
            this.height = height;
        }

        /** Lays the texels of a layer on a clear picture. */
        private static Picture of(SparseLayer layer) {
            int[] argb = new int[layer.width() * layer.height()];
            for (int i = 0; i < layer.size(); i++) {
                argb[layer.index(i)] = layer.argb(i);
            }
            return new Picture(argb, layer.width(), layer.height());
        }

        /** Clears every opaque black texel, and returns whether there was one. */
        private boolean clearBlack() {
            boolean found = false;
            for (int i = 0; i < this.argb.length; i++) {
                if (this.argb[i] == OPAQUE_BLACK) {
                    this.argb[i] = 0;
                    found = true;
                }
            }
            return found;
        }

        private Occupancy occupancy() {
            return Occupancy.of(this.argb, this.width, this.height);
        }
    }

    /**
     * Returns the pass of the shining eyes of an animal. It does not ask whether the eyes shine
     * now: in light, at rest and in death the caller leaves the pass out.
     *
     * @param animal an animal of the world or of a screen
     * @return the pass, the same object each time; null when the eyes of the species never shine,
     *     and until its layer files are read and its mask is made
     */
    public static @Nullable Pass eyeshine(Dinosaur animal) {
        return INSTANCE.eyeshine(INSTANCE.skinOf(animal));
    }

    /**
     * Returns the pass of the marks that glow on the body of an animal, by day and by night.
     *
     * @param animal an animal of the world or of a screen
     * @return the pass, the same object each time; null when its model has no glow mask file, and
     *     until its mask is made
     */
    public static @Nullable Pass glowMarks(Dinosaur animal) {
        return INSTANCE.glowMarks(INSTANCE.skinOf(animal));
    }

    /**
     * Returns the pass of the closed eyelids of an animal: those of the skin set that it wears, in
     * the colour that the player picked. It does not ask whether the eyes are closed now: the
     * caller leaves the pass out for an animal that is awake, and for one that shows a pigment
     * condition, which has its closed eyes in its skin.
     *
     * @param animal an animal of the world or of a screen
     * @return the pass, the same object each time; null when its skin set has no eyelid row, and
     *     until its layer files are read and its mask is made
     */
    public static @Nullable Pass eyelids(Dinosaur animal) {
        String colours = eyelidColoursOf(animal.getDinoData(), animal.skinSet().id());
        return INSTANCE.eyelids(INSTANCE.skinOf(animal), colours);
    }

    /**
     * Returns the id of the skin set that the eyelids of an animal have their colour from: the pick
     * of the player, else the set that the animal wears. It makes no object.
     */
    static String eyelidColoursOf(DinoData genome, String wornSet) {
        LayerPicks picks = genome.lookChoices().phenotype().layers().orElse(null);
        return picks == null ? wornSet : picks.fixedLayers().getOrDefault(EYELIDS, wornSet);
    }

    /**
     * Forgets the masks of one species and frees their textures. The next animal that asks makes
     * them again, from the species and the files of that time.
     *
     * @param species the species' entity type id
     */
    public static void forget(Identifier species) {
        INSTANCE.forgetSpecies(species);
    }

    /**
     * Forgets every mask and every model surface, and frees the textures. Call it after GeckoLib
     * loaded its models again, and when the client leaves a level or a server.
     */
    public static void reload() {
        INSTANCE.forgetAll();
        ModelSurfaces.reload();
    }

    private Skin skinOf(Dinosaur animal) {
        Identifier species = EntityType.getKey(animal.getType());
        Gender sex = animal.getDinoData().gender();
        SkinFiles.Resolved files = SkinFiles.of(species, animal.skinSet().id(), sex);
        Skin skin = find(files);
        if (skin == null) {
            // The model that the skin is painted for, as SkinLooks draws it.
            Identifier model = files.model() == null ? animal.modelOfSpecies() : files.model();
            SpeciesProjection projection = Dinosaur.speciesProjection(animal.getType());
            String set = animal.skinSet().id();
            skin = add(new Skin(species, set, sex, files, model, shineOf(projection)));
        }
        return skin;
    }

    private static SpeciesData.@Nullable Eyeshine shineOf(@Nullable SpeciesProjection species) {
        return Optional.ofNullable(species)
                .map(SpeciesProjection::skins)
                .flatMap(SkinData::eyeshine)
                .orElse(null);
    }

    /** Keeps a skin until its species is forgotten, and returns it. */
    Skin add(Skin skin) {
        this.skins.put(skin.files, skin);
        return skin;
    }

    /** Returns the kept skin with these files, or null. */
    @Nullable
    Skin find(SkinFiles.Resolved files) {
        return this.skins.get(files);
    }

    /** Does the work of {@link #eyeshine(Dinosaur)}. */
    @Nullable
    Pass eyeshine(Skin skin) {
        if (skin.eyeshine.isOpen) {
            makeEyeshine(skin);
        }
        return skin.eyeshine.pass;
    }

    /** Does the work of {@link #glowMarks(Dinosaur)}. */
    @Nullable
    Pass glowMarks(Skin skin) {
        if (skin.glowMarks.isOpen && !isMaskMadeInThisFrame()) {
            skin.glowMarks.close(glowMarksOf(skin));
        }
        return skin.glowMarks.pass;
    }

    /**
     * Does the work of {@link #eyelids(Dinosaur)}.
     *
     * @param colours the id of the skin set that gives the lids their colour
     */
    @Nullable
    Pass eyelids(Skin skin, String colours) {
        Answer eyelids = skin.eyelids.computeIfAbsent(colours, _ -> new Answer());
        if (eyelids.isOpen) {
            makeEyelids(skin, colours, eyelids);
        }
        return eyelids.pass;
    }

    /** Does the work of {@link #forget}. */
    void forgetSpecies(Identifier species) {
        Iterator<Skin> all = this.skins.values().iterator();
        while (all.hasNext()) {
            Skin skin = all.next();
            if (skin.species.equals(species)) {
                skin.textures.forEach(this.game::release);
                all.remove();
            }
        }
    }

    /** Does the work of {@link #reload} for the masks. */
    void forgetAll() {
        this.skins.values().forEach(skin -> skin.textures.forEach(this.game::release));
        this.skins.clear();
    }

    private boolean isMaskMadeInThisFrame() {
        return this.lastMadeFrame == FrameCount.now();
    }

    /** Notes that this frame makes a mask, so that every other one waits for the next frame. */
    private void startMask() {
        this.lastMadeFrame = FrameCount.now();
    }

    /** Makes the eyeshine, or leaves it open while a layer is not read or it is not its turn. */
    private void makeEyeshine(Skin skin) {
        Identifier eyesFile = skin.file(EYES);
        if (skin.shine == null || eyesFile == null) {
            skin.eyeshine.close(null);
            return;
        }
        Identifier baseFile = skin.file(BaseSpecies.BASE_LAYER);
        SparseLayer eyes = this.game.layer(eyesFile);
        SparseLayer base = this.game.layer(baseFile);
        if (eyes == null || base == null) {
            return;
        }

        int size = base.width();
        boolean isFitting = base.height() == size && eyes.width() == size && eyes.height() == size;
        if (!isFitting) {
            // The words of the bake, which leaves the same layer out: one line for both.
            RenderNotices.once(RenderNotices.Reason.LAYER_SIZE, "on " + baseFile);
            skin.eyeshine.close(null);
            return;
        }
        if (isMaskMadeInThisFrame()) {
            return;
        }
        startMask();
        ModelSurface surface = this.game.surface(skin.model, size);
        EyeshineMask mask =
                EyeshineMask.eyeshine(eyes, surface, skin.shine.colour(), skin.shine.pupil());
        Identifier name = eyeshineName(skin.model, eyesFile);
        this.game.upload(name, Picture.of(mask.texels()));
        skin.textures.add(name);
        skin.eyeshine.close(new Pass(name, BoneMask.ofBones(surface, mask.bones())));
    }

    /** A name for each model and eyes file: the game keeps a render type for each name for good. */
    private static Identifier eyeshineName(Identifier model, Identifier eyesFile) {
        return eyesFile.withPath(EYESHINE_FOLDER + model.getPath() + "/" + nameOf(eyesFile));
    }

    /** The path of a layer file, without the folder of all skins and the ending. */
    private static String nameOf(Identifier file) {
        String path = file.getPath();
        return path.substring(SKIN_FOLDER.length(), path.length() - PICTURE.length());
    }

    private @Nullable Pass glowMarksOf(Skin skin) {
        Identifier file = glowFile(skin);
        Picture picture;
        try {
            picture = this.game.read(file);
        } catch (IOException e) {
            Constants.LOG.error("Cannot read the glow mask {}", file, e);
            return null;
        }
        if (picture == null) {
            return null;
        }

        startMask();
        skin.textures.add(file);
        ModelSurface surface = this.game.surface(skin.model, ModelSurfaces.SKIN_SIZE);
        if (picture.clearBlack()) {
            // A pass over the whole model says the same in the log, so this is one line for both.
            RenderNotices.once(RenderNotices.Reason.BAD_MASK, file.getPath());
            this.game.upload(file, picture);
            return new Pass(file, BoneMask.ofBones(surface, Set.of()));
        }
        return new Pass(file, BoneMask.scan(surface, picture.occupancy()));
    }

    private static Identifier glowFile(Skin skin) {
        return skin.species.withPath(
                "%s%s/glow/%s_%s_glowmask%s"
                        .formatted(
                                SKIN_FOLDER,
                                skin.species.getPath(),
                                skin.model.getPath(),
                                skin.sex.getSerializedName(),
                                PICTURE));
    }

    /**
     * Makes the eyelids, or leaves them open while their file is not read or it is not their turn.
     */
    private void makeEyelids(Skin skin, String colours, Answer eyelids) {
        Identifier file = skin.file(EYELIDS);
        if (file == null) {
            eyelids.close(null);
            return;
        }
        SparseLayer lids = this.game.layer(file);
        if (lids != null && !isMaskMadeInThisFrame()) {
            startMask();
            // The pass has the cutout type, so a texel that is too faint for the layer never shows.
            ModelSurface surface = this.game.surface(skin.model, ModelSurfaces.SKIN_SIZE);
            BoneMask bones = BoneMask.scan(surface, Picture.of(lids).occupancy());
            eyelids.close(new Pass(eyelidTexture(skin, file, lids, colours), bones));
        }
    }

    /**
     * Returns the texture of the lids: their file, or the same lids in the colour that they have in
     * another skin set. The rule is that of a detail layer in a baked skin ({@link SkinLooks}): the
     * file of the worn set gives the shape, and a set with no lids of its own changes nothing.
     */
    private Identifier eyelidTexture(Skin skin, Identifier file, SparseLayer lids, String colours) {
        Identifier source = eyelidFileOf(skin, colours);
        // The files of a species are read together, so one that is not here cannot be read.
        SparseLayer named = source == null || source.equals(file) ? null : this.game.layer(source);
        int movesTo = named == null ? BakeLayer.NO_MOVE : LookSources.middleOf(named);
        if (movesTo == BakeLayer.NO_MOVE) {
            return file;
        }

        SparseLayer coloured =
                LookSources.moved(
                        lids,
                        EYELIDS,
                        movesTo,
                        pigmentsOf(skin, skin.set, file),
                        pigmentsOf(skin, colours, source));
        Identifier name = file.withPath(EYELIDS_FOLDER + nameOf(file) + "/" + nameOf(source));
        this.game.upload(name, Picture.of(coloured));
        skin.textures.add(name);
        return name;
    }

    /** The eyelid file of a skin set for its own model, or null; for a broken set the base one. */
    private static @Nullable Identifier eyelidFileOf(Skin skin, String set) {
        SkinFiles.Resolved files = SkinFiles.of(skin.species, set, skin.sex);
        return files.file(EYELIDS, files.model());
    }

    /**
     * The entry of the pigment table that describes the paints of an eyelid file, or null for none.
     * An animal of a broken skin set has the file of the base set, so it has that entry too.
     */
    private PigmentTable.@Nullable Skin pigmentsOf(Skin skin, String set, Identifier file) {
        PigmentTable table = this.game.pigments(skin.species);
        if (table == null) {
            return null;
        }
        boolean isOfBase = file.equals(eyelidFileOf(skin, SkinSets.BASE));
        return table.skin(isOfBase ? SkinSets.BASE : set, skin.sex).orElse(null);
    }

    /** The passes of the animals of one species, skin set and sex. */
    static final class Skin {
        private final Identifier species;
        private final String set;
        private final Gender sex;
        private final SkinFiles.Resolved files;
        private final Identifier model;
        private final SpeciesData.@Nullable Eyeshine shine;

        private final Answer eyeshine = new Answer();
        private final Answer glowMarks = new Answer();

        /** The eyelids by the id of the skin set that gives them their colour. */
        private final Map<String, Answer> eyelids = new HashMap<>();

        /** The names of the textures that go with this skin. */
        private final List<Identifier> textures = new ArrayList<>();

        /**
         * Creates a skin with no pass made.
         *
         * @param species the species' entity type id
         * @param set the id of the skin set
         * @param sex the sex
         * @param files the checked files of the skin set
         * @param model the model that the animals draw
         * @param shine the eyeshine of the species, or null
         */
        Skin(
                Identifier species,
                String set,
                Gender sex,
                SkinFiles.Resolved files,
                Identifier model,
                SpeciesData.@Nullable Eyeshine shine) {
            this.species = species;
            this.set = set;
            this.sex = sex;
            this.files = files;
            this.model = model;
            this.shine = shine;
        }

        /** The file of a layer of this skin for its own model, or null when it has no such row. */
        private @Nullable Identifier file(String layer) {
            return this.files.file(layer, this.files.model());
        }
    }

    /** One pass of a skin. It is open until it is known whether there is one. */
    private static final class Answer {
        private boolean isOpen = true;
        private @Nullable Pass pass;

        private void close(@Nullable Pass answer) {
            this.pass = answer;
            this.isOpen = false;
        }
    }

    /** The running client. */
    private static final class RunningGame implements Game {
        @Override
        public @Nullable SparseLayer layer(Identifier file) {
            return SkinBaker.get().sources().get(file);
        }

        @Override
        public ModelSurface surface(Identifier model, int skinSize) {
            return ModelSurfaces.of(model, skinSize);
        }

        @Override
        public @Nullable Picture read(Identifier file) throws IOException {
            SkinBaker.get().countLookup();
            Optional<Resource> resource =
                    Minecraft.getInstance().getResourceManager().getResource(file);
            if (resource.isEmpty()) {
                return null;
            }
            try (InputStream stream = resource.get().open();
                    NativeImage image = NativeImage.read(stream)) {
                return new Picture(image.getPixels(), image.getWidth(), image.getHeight());
            }
        }

        @Override
        public @Nullable PigmentTable pigments(Identifier species) {
            return PigmentTables.of(species);
        }

        @Override
        public void upload(Identifier name, Picture picture) {
            // The texture has the texels on the graphics card, so the image can go at once.
            try (NativeImage image = new NativeImage(picture.width, picture.height, true)) {
                for (int i = 0; i < picture.argb.length; i++) {
                    if (picture.argb[i] != 0) {
                        image.setPixel(i % picture.width, i / picture.width, picture.argb[i]);
                    }
                }
                textures().register(name, new DynamicTexture(name::toString, image));
            }
        }

        @Override
        public void release(Identifier name) {
            textures().release(name);
        }

        private static TextureManager textures() {
            return Minecraft.getInstance().getTextureManager();
        }
    }
}
