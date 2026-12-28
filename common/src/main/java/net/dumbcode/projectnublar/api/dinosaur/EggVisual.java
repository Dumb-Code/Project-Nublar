package net.dumbcode.projectnublar.api.dinosaur;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.levelgen.RandomSupport;

/** Shared egg item appearances and the Incubator's stateless wobble. */
public final class EggVisual {
    private static final int WOBBLE_TICKS = 20;

    private EggVisual() {
        throw new AssertionError("No EggVisual instances");
    }

    /**
     * The visible parts of one egg, independent of its genome. Immutable.
     *
     * @param eggModel the species' resolved model id
     * @param tintRgb the shell tint as 0xRRGGBB
     * @param printed whether the shell bears the printer stamp
     * @param crackStage the crack overlay, zero for an intact shell
     * @param broken whether to show the broken shell
     */
    public record EggLook(
            Identifier eggModel, int tintRgb, boolean printed, int crackStage, boolean broken) {
        /** Requires a resolved model. */
        public EggLook {
            Objects.requireNonNull(eggModel, "eggModel");
        }
    }

    /**
     * Returns whether the shell of this egg item has no printer stamp. An egg with no mark was
     * printed.
     */
    public static boolean hasPlainShell(ItemStack egg) {
        return egg.getOrDefault(DataComponentInit.PLAIN_SHELL.get(), false);
    }

    /** Returns the item definition for this shell shape. */
    public static Identifier itemModel(EggLook look) {
        return EggModels.itemModel(look.eggModel());
    }

    /** Returns the crack stage, stamp and broken flags, and tint in item definition order. */
    public static CustomModelData modelData(EggLook look) {
        return new CustomModelData(
                List.of((float) look.crackStage()),
                List.of(look.printed(), look.broken()),
                List.of(),
                List.of(look.tintRgb()));
    }

    /** Creates a rendering stack without a genome after item registration. */
    public static ItemStack stack(EggLook look) {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        stack.set(DataComponents.ITEM_MODEL, itemModel(look));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, modelData(look));
        return stack;
    }

    /** Keeps the egg tint but lets the particle pick only the shell sprite. */
    public static ItemStack shellStack(SpeciesData.EggAppearance appearance) {
        Identifier model = appearance.resolvedEggModel();
        ItemStack stack = stack(new EggLook(model, appearance.eggTint(), false, 0, false));
        stack.set(DataComponents.ITEM_MODEL, EggModels.shellItemModel(model));
        return stack;
    }

    /**
     * Creates a genome-free stack for a tinted fragment of the stage two shell.
     *
     * @param eggModel the species' resolved model id
     * @param piece the index of the fragment
     * @param tintRgb the shell tint as 0xRRGGBB
     * @param printed whether the fragment bears its part of the printer stamp
     * @throws IllegalArgumentException if the model is unknown
     * @throws IndexOutOfBoundsException if the piece is outside the model
     */
    public static ItemStack pieceStack(
            Identifier eggModel, int piece, int tintRgb, boolean printed) {
        Identifier model = EggOpening.pieceItemModel(eggModel, piece);
        ItemStack stack =
                stack(new EggLook(eggModel, tintRgb, printed, EggTimeline.STAGES - 1, false));
        stack.set(DataComponents.ITEM_MODEL, model);
        return stack;
    }

    /**
     * Returns one sine cycle per window. The two interval limits may be in either order. Each
     * configured interval is at least one second, so the whole cycle fits in its window.
     *
     * @throws IllegalArgumentException if either interval is nonpositive
     */
    public static float wobbleDegrees(
            long eggSeed,
            long gameTime,
            float partialTick,
            int minTicks,
            int maxTicks,
            float degrees) {
        if (minTicks <= 0 || maxTicks <= 0) {
            throw new IllegalArgumentException(
                    "Invalid wobble intervals " + minTicks + ", " + maxTicks);
        }
        long windowTicks = ((long) minTicks + maxTicks) / 2;
        int offsetLimit = Math.abs(maxTicks - minTicks) / 2;
        long window = Math.floorDiv(gameTime, windowTicks);
        // Take one SplitMix64 draw at this window without allocating a generator per frame.
        long draw = RandomSupport.mixStafford13(eggSeed + window * RandomSupport.GOLDEN_RATIO_64);
        int offset = Math.floorMod(draw, offsetLimit + 1);
        float ticks = Math.floorMod(gameTime, windowTicks) - offset + partialTick;
        if (ticks < 0 || ticks >= WOBBLE_TICKS) {
            return 0F;
        }
        return (float) (degrees * Math.sin(Math.TAU * ticks / WOBBLE_TICKS));
    }
}
