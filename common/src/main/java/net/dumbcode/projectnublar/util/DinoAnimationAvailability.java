package net.dumbcode.projectnublar.util;

import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.entity.dinosaur.animation.ReversedClip;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animation.RawAnimation;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Tells whether the animation file of a model defines a given animation.
 *
 * <p>Why: the animation predicates ({@code DinoAnimator}) ask for "dead", "getup", "eat1", "drink" and "roar" on
 * every frame, but not every file defines them. When GeckoLib cannot find a name it prints "Unable to find animation"
 * to stdout (no logger level silences it) and retries on the next frame, so the log grows by hundreds of thousands
 * of lines. The predicate now asks this class first and does not request a missing animation.
 *
 * <p>A clip that moves no bone counts as missing: three clips of the Triceratops file are empty. A
 * clip with bones and no length is a real one, such as the idle of the Gallimimus, which is a
 * formula.
 *
 * <p>Render path (fix P10): each action state has an {@link AnimationChoice} candidate list. {@link #available}
 * gives the candidate indices the model's file has, cached per model and state, and {@link #raw} one shared
 * {@link RawAnimation} per candidate. They allocate nothing after the first lookup for a
 * (model, state) pair; that lookup, and one log line when the file has none of the candidates
 * ({@link RenderNotices}), are the only slow steps.
 *
 * <p>Client safety: {@link GeckoLibResources#getBakedAnimations()} is empty on a dedicated server, and it is empty on the
 * client until the first resource load ends. In both cases the answer is "available" and is not cached, so the
 * behaviour matches the old code until real data exists. A resource reload (F3+T) replaces the {@link BakedAnimations}
 * instance, which invalidates the cached answers for that model.
 *
 * <p>Client only: {@link #available} runs on the client (render) thread. Server code must not
 * use this class: it reads the client's GeckoLib cache. The server reads animation lengths with
 * {@link DinoAnimationLengths}.
 *
 * <p>A model is named by the files that the animal draws ({@code Dinosaur.drawnModel}), such as
 * {@code projectnublar:velociraptor}. Its animation file is found by the same rule {@code DefaultedEntityGeoModel}
 * uses: the file {@code assets/<namespace>/geckolib/animations/entity/<path>.animation.json}, which GeckoLib caches
 * under the key {@code <namespace>:entity/<path>}. A model with no such file is treated as "available".
 */
public final class DinoAnimationAvailability {
    private static final Map<Identifier, ModelFile> MODELS = new HashMap<>();
    private static final AnimationChoice[] CHOICES = AnimationChoice.values();
    /** One shared animation per candidate: {@code RAW[choice][candidate]}. */
    private static final RawAnimation[][] RAW = new RawAnimation[CHOICES.length][];
    /** Every candidate index, per choice: the answer while the file is not loaded. */
    private static final int[][] ALL = new int[CHOICES.length][];

    static {
        for (AnimationChoice choice : CHOICES) {
            RawAnimation[] raws = new RawAnimation[choice.size()];
            int[] all = new int[choice.size()];
            for (int i = 0; i < raws.length; i++) {
                raws[i] = build(choice.loop(), choice.name(i));
                all[i] = i;
            }
            RAW[choice.ordinal()] = raws;
            ALL[choice.ordinal()] = all;
        }
    }

    private DinoAnimationAvailability() {}

    /** Per-model cache. The cached answers are only valid while {@code baked} is the current file instance. */
    private static final class ModelFile {
        final Identifier file;
        BakedAnimations baked;
        /** Client: available candidate indices per choice, {@code null} until looked up. */
        final int[][] indices = new int[CHOICES.length][];
        /** Client: the walk of the file from its end, {@code null} until an animal steps back. */
        @Nullable Animation walkBack;

        ModelFile(Identifier file) {
            this.file = file;
        }
    }

    /**
     * The candidate indices of {@code choice} the file of {@code model} has, in candidate order (every index while the
     * file is not loaded). Client thread. The returned array is shared: do not change it.
     */
    public static int[] available(Identifier model, AnimationChoice choice) {
        return available(model, choice, DinoAnimationAvailability::loadedFile);
    }

    /**
     * {@link #available(Identifier, AnimationChoice)} with the loaded files given: a unit test has no GeckoLib files.
     *
     * @param loadedFiles the loaded file of a GeckoLib key, or {@code null} while there is none
     */
    static int[] available(Identifier model, AnimationChoice choice,
            Function<Identifier, @Nullable BakedAnimations> loadedFiles) {
        ModelFile file = fileOf(model);
        BakedAnimations baked = current(file, loadedFiles);
        if (baked == null) {
            return ALL[choice.ordinal()];
        }
        int[] known = file.indices[choice.ordinal()];
        if (known == null) {
            known = inFile(baked, choice);
            file.indices[choice.ordinal()] = known;
            if (known.length == 0) {
                RenderNotices.once(RenderNotices.Reason.MISSING_CLIP, choice + " in " + file.file);
            }
        }
        return known;
    }

    /**
     * The candidate indices of {@code choice} with a clip in this file that moves a bone, in
     * candidate order.
     */
    public static int[] inFile(BakedAnimations file, AnimationChoice choice) {
        return choice.availableIndices(name -> {
            Animation clip = file.getAnimation(name);
            return clip != null && clip.boneAnimations().length > 0;
        });
    }

    /**
     * The animation file of {@code model} that GeckoLib has loaded, or {@code null} while there is none: another
     * object after each resource reload, also for a file that did not change. Client thread.
     */
    public static @Nullable BakedAnimations loadedFileOf(Identifier model) {
        return loadedFile(fileOf(model).file);
    }

    /**
     * Returns a clip that the mod makes from the file of {@code model}: {@link ReversedClip#WALK_BACK}. It is made once
     * for each loaded file, for all animals. Client thread.
     *
     * @return the clip, or {@code null} for any other name, or when the file has no walk
     */
    public static @Nullable Animation madeClip(Identifier model, String name) {
        return madeClip(model, name, DinoAnimationAvailability::loadedFile);
    }

    /** {@link #madeClip(Identifier, String)} with the loaded files given, as for {@link #available}. */
    static @Nullable Animation madeClip(Identifier model, String name,
            Function<Identifier, @Nullable BakedAnimations> loadedFiles) {
        if (!name.equals(ReversedClip.WALK_BACK)) {
            return null;
        }
        ModelFile file = fileOf(model);
        BakedAnimations baked = current(file, loadedFiles);
        if (file.walkBack == null && baked != null) {
            Animation walk = baked.getAnimation(AnimationChoice.WALK.name(0));
            file.walkBack = walk == null ? null : ReversedClip.of(walk, name);
        }
        return file.walkBack;
    }

    /** The shared animation for one candidate of {@code choice}. */
    public static RawAnimation raw(AnimationChoice choice, int candidate) {
        return RAW[choice.ordinal()][candidate];
    }

    private static ModelFile fileOf(Identifier model) {
        ModelFile file = MODELS.get(model);
        if (file == null) {
            file = new ModelFile(Identifier.fromNamespaceAndPath(model.getNamespace(), "entity/" + model.getPath()));
            MODELS.put(model, file);
        }
        return file;
    }

    private static @Nullable BakedAnimations loadedFile(Identifier file) {
        return GeckoLibResources.getBakedAnimations().cache().get(file);
    }

    /** The model's loaded file, or {@code null}; a new file instance (a reload) clears the cached answers. */
    private static @Nullable BakedAnimations current(ModelFile file,
            Function<Identifier, @Nullable BakedAnimations> loadedFiles) {
        BakedAnimations baked = loadedFiles.apply(file.file);
        if (baked != null && baked != file.baked) {
            file.baked = baked;
            Arrays.fill(file.indices, null);
            file.walkBack = null;
        }
        return baked;
    }

    private static RawAnimation build(AnimationChoice.Loop loop, String name) {
        return switch (loop) {
            case LOOP -> RawAnimation.begin().thenLoop(name);
            case FILE -> RawAnimation.begin().thenPlay(name);
            case HOLD -> RawAnimation.begin().thenPlayAndHold(name);
        };
    }
}
