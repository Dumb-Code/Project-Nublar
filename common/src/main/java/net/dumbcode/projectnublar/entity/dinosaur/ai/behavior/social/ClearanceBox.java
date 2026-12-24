package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Map;

/**
 * The width that herd spacing counts for a body ({@link HerdSpacing#spacingBoxWidth}: the calf
 * distance and the tight threshold), from the old herd box: per species, from the model size. Width
 * = max(hitbox width, model cross width x growth scale) + {@link #SIDE_MARGIN} per side; height =
 * max(hitbox height, model top x growth scale) + {@link #TOP_MARGIN}, where a size ratio above 1
 * never raises the model top above what the hitbox needs ({@link #of}); both rounded up to
 * {@link #QUANTUM}. Gallimimus (body box 1.2 x 2.6, model 0.69 x 2.53): 1.25 x 3.0. No block test
 * uses this box (F2.2): {@link BodyFit} tests the animal's own movement box.
 * <p>
 * {@link #MODEL_SIZES} comes from {@code tools/clearance/measure_models.py} (adult models, render
 * scale applied, size gene 0). {@link #growthScale} scales them by the animal's size ratio, which
 * the hitbox and the drawn model follow too. Pure.
 */
final class ClearanceBox {

    /**
     * Margin beside the body: none (lead decision, playtest 2 fix P8a). The hitbox is the physical
     * body.
     */
    static final double SIDE_MARGIN = 0D;
    static final double TOP_MARGIN = 0.25D;
    static final double QUANTUM = 0.25D;

    /** An adult model's size in blocks: extent across the body (x) and highest point above the feet. */
    record ModelSize(double width, double top) {
    }

    /** Per species (entity id path): adult model size. Regenerate with tools/clearance/measure_models.py. */
    static final Map<String, ModelSize> MODEL_SIZES = Map.ofEntries(
            Map.entry("brachiosaurus", new ModelSize(2.18D, 12.30D)),
            Map.entry("dilophosaurus", new ModelSize(0.83D, 2.90D)),
            Map.entry("gallimimus", new ModelSize(0.69D, 2.53D)),
            Map.entry("triceratops", new ModelSize(2.24D, 3.83D)),
            Map.entry("tyrannosaurus_rex", new ModelSize(1.38D, 3.42D)),
            Map.entry("velociraptor", new ModelSize(0.53D, 1.48D)));

    private final double width;
    private final double height;

    ClearanceBox(double width, double height) {
        this.width = roundUp(width);
        this.height = roundUp(height);
    }

    /**
     * The box of an animal of {@code species} (entity id path) with this hitbox in use and size ratio. The
     * ratio holds the growth and the size gene. The size gene never raises the box above what the hitbox needs
     * (playtest 2 fix P8a): a ratio above 1 raises the model top at most to the hitbox height or to the model
     * top at ratio 1, whichever is taller. A ratio below 1 shrinks the model top, down to the hitbox.
     */
    static ClearanceBox of(String species, double hitboxWidth, double hitboxHeight, double sizeRatio) {
        ModelSize model = MODEL_SIZES.get(species);
        double scale = growthScale(sizeRatio);
        double bodyWidth = model == null ? hitboxWidth : Math.max(hitboxWidth, model.width() * scale);
        double bodyTop = hitboxHeight;
        if (model != null) {
            double topCap = Math.max(hitboxHeight, model.top() * Math.min(scale, 1D));
            bodyTop = Math.max(hitboxHeight, Math.min(model.top() * scale, topCap));
        }
        return new ClearanceBox(bodyWidth + 2D * SIDE_MARGIN, bodyTop + TOP_MARGIN);
    }

    /** The scale of the adult model: the size ratio, or 1 while it is NaN (before the first growth pass). */
    static double growthScale(double sizeRatio) {
        return Double.isNaN(sizeRatio) ? 1D : sizeRatio;
    }

    double width() {
        return this.width;
    }

    double height() {
        return this.height;
    }

    private static double roundUp(double value) {
        return Math.ceil(value / QUANTUM - 1.0E-9D) * QUANTUM;
    }
}
