package net.dumbcode.projectnublar.client.printer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual.EggLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.printer.rule.PrinterFrame;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

/** The pose and item models of one printer view. Client render thread only. */
final class EggOnPlatform {
    private static final float PIXELS_PER_BLOCK = 16F;
    private static final float CENTRE_X_PX = 8F;
    private static final float PLATFORM_Y_PX = 3.5F;

    private static final Quaternionfc EAST = new Quaternionf().rotationY((float) (-Math.PI / 2));
    private static final Quaternionfc SOUTH = new Quaternionf().rotationY((float) Math.PI);
    private static final Quaternionfc WEST = new Quaternionf().rotationY((float) (Math.PI / 2));

    final PrinterFrame frame = new PrinterFrame();
    private final CutEgg cut = new CutEgg();
    private final LastStack<SpeciesProjection, ItemStack> stacks;
    private @Nullable GhostEgg ghost;
    private @Nullable SpeciesProjection species;
    private float modelHeightPx = EggModels.heightPx(EggModels.NORMAL);
    private Drawing drawing = Drawing.NONE;
    private boolean prepared;

    EggOnPlatform() {
        this(EggOnPlatform::printedStack);
    }

    EggOnPlatform(Function<SpeciesProjection, ItemStack> create) {
        stacks = new LastStack<>(create);
    }

    void sample(EggPrinterBlockEntity machine, long gameTime, float partialTick) {
        var type = machine.eggSpecies();
        SpeciesProjection next = type == null ? null : Dinosaur.speciesProjection(type);
        if (next != species) {
            species = next;
            modelHeightPx = EggModels.heightPx(model(species));
        }
        frame.set(
                machine.platformBlend(),
                machine.needleBlend(),
                machine.lidBlend(),
                machine.clock(EggPrinterMachine.PRINT_TASK),
                machine.eggShow(),
                modelHeightPx,
                species == null ? SpeciesData.Look.DEFAULT_EGG_SCALE : species.eggScale(),
                gameTime,
                partialTick);
        beginFrame(machine.isAssembled());
    }

    void beginFrame(boolean assembled) {
        drawing = drawing(frame, assembled);
        prepared = false;
    }

    static Drawing drawing(PrinterFrame frame, boolean assembled) {
        // The idle ghost is 10 px high. A cancelled print must make room for it first.
        if (frame.egg == EggShow.GHOST && frame.dropPx < 0) {
            return Drawing.NONE;
        }
        return drawing(frame.egg, frame.eggCutPx, assembled);
    }

    enum Drawing {
        NONE,
        GHOST,
        PRINTED
    }

    static Drawing drawing(EggShow kind, float cutPx, boolean assembled) {
        if (!assembled) {
            return Drawing.NONE;
        }
        return switch (kind) {
            case NONE -> Drawing.NONE;
            case GHOST -> Drawing.GHOST;
            case PRINTING, READY -> cutPx > 0 ? Drawing.PRINTED : Drawing.NONE;
        };
    }

    static float baseYPx(float dropPx) {
        return PLATFORM_Y_PX - dropPx;
    }

    private static Identifier model(@Nullable SpeciesProjection species) {
        return species == null ? EggModels.NORMAL : species.resolvedEggModel();
    }

    private static ItemStack printedStack(@Nullable SpeciesProjection species) {
        int tint = species == null ? LayerColour.MAX_RGB : species.eggTint();
        return EggVisual.stack(new EggLook(model(species), tint, true, 0, false));
    }

    /** The first call from egg submission or the bone update cuts the egg for this frame. */
    PrinterFrame prepare(ItemModelResolver resolver) {
        if (prepared) {
            return frame;
        }
        if (frame.egg == EggShow.PRINTING || drawing == Drawing.PRINTED) {
            ItemStack stack = stacks.forSpecies(species);
            if (stack.isEmpty()) {
                drawing = Drawing.NONE;
            } else {
                cut.resolve(resolver, stack, null);
                cutAndPose(cut, frame);
            }
        }
        prepared = true;
        return frame;
    }

    static void cutAndPose(CutEgg cut, PrinterFrame frame) {
        cut.cutAt(frame.eggCutPx);
        frame.setReach(cut.widthPx(), cut.depthPx());
    }

    /**
     * Submits this frame's egg.
     *
     * @param ghostOrder the order of the ghost, below the order of the glass
     */
    void submitInside(
            ItemModelResolver resolver,
            PoseStack poses,
            SubmitNodeCollector tasks,
            int ghostOrder,
            int light) {
        prepare(resolver);
        if (drawing == Drawing.NONE) {
            return;
        }
        poses.pushPose();
        try {
            if (drawing == Drawing.GHOST) {
                submitGhost(resolver, poses, tasks, ghostOrder, light, frame.dropPx);
                return;
            }
            place(poses, cut.fullBounds(), frame.dropPx, frame.eggScale);
            cut.submit(poses, tasks, light);
        } finally {
            poses.popPose();
        }
    }

    void submitAtRest(
            ItemModelResolver resolver,
            Direction facing,
            PoseStack poses,
            SubmitNodeCollector tasks,
            int ghostOrder,
            int light) {
        poses.pushPose();
        try {
            facePrinter(poses, facing);
            submitGhost(resolver, poses, tasks, ghostOrder, light, 0);
        } finally {
            poses.popPose();
        }
    }

    static void facePrinter(PoseStack poses, Direction facing) {
        // Match GeoBlockRenderer's preRenderPass and horizontal facing.
        poses.translate(0.5, 0, 0.5);
        switch (facing) {
            case NORTH -> {}
            case EAST -> poses.mulPose(EAST);
            case SOUTH -> poses.mulPose(SOUTH);
            case WEST -> poses.mulPose(WEST);
            case UP, DOWN -> throw new IllegalArgumentException("Vertical printer " + facing);
        }
    }

    private void submitGhost(
            ItemModelResolver resolver,
            PoseStack poses,
            SubmitNodeCollector tasks,
            int ghostOrder,
            int light,
            float dropPx) {
        if (ghost == null) {
            ghost = GhostEgg.resolve(resolver);
        }
        // The ghost is already the size of the platform model, independent of species.
        place(poses, ghost.bounds(), dropPx, 1);
        ghost.submit(poses, tasks.order(ghostOrder), light);
    }

    static void place(PoseStack poses, AABB bounds, float dropPx, float scale) {
        // The pass faces the front. GeckoLib mirrors model X. The stamp already faces north.
        poses.translate(-CENTRE_X_PX / PIXELS_PER_BLOCK, baseYPx(dropPx) / PIXELS_PER_BLOCK, 0);
        poses.scale(scale, scale, scale);
        poses.translate(
                -(bounds.minX + bounds.maxX) / 2, -bounds.minY, -(bounds.minZ + bounds.maxZ) / 2);
    }

    /**
     * The last printed stack. A new projection after a species sync can change its model or tint.
     *
     * @param <S> the species key, compared by identity
     * @param <T> the stack to reuse
     */
    static final class LastStack<S, T> {
        private final Function<S, T> create;
        private @Nullable S species;
        private @Nullable T stack;

        LastStack(Function<S, T> create) {
            this.create = create;
        }

        T forSpecies(@Nullable S next) {
            if (stack == null || species != next) {
                stack = create.apply(next);
                species = next;
            }
            return stack;
        }
    }
}
