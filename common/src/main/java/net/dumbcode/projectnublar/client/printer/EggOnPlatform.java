package net.dumbcode.projectnublar.client.printer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual.EggLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.printer.rule.PrinterFrame;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** The pose and item models of one printer view. Client render thread only. */
final class EggOnPlatform {
    private static final float PIXELS_PER_BLOCK = 16F;
    private static final float CENTRE_X_PX = 8F;
    private static final float PLATFORM_Y_PX = 3.5F;

    final PrinterFrame frame = new PrinterFrame();
    private final CutEgg cut = new CutEgg();
    private final LastStack<SpeciesProjection, ItemStack> stacks =
            new LastStack<>(EggOnPlatform::printedStack);
    private @Nullable ItemStackRenderState ghost;
    private @Nullable SpeciesProjection species;
    private float modelHeightPx = EggModels.heightPx(EggModels.NORMAL);
    private Drawing drawing = Drawing.NONE;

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
                gameTime,
                partialTick);
        boolean animated =
                machine.getBlockState().getValueOrElse(MachineBlock.ANIMATED, Boolean.FALSE);
        drawing = drawing(frame.egg, frame.eggCutPx, machine.isAssembled(), animated);
    }

    enum Drawing {
        NONE,
        GHOST,
        PRINTED
    }

    static Drawing drawing(EggShow kind, float cutPx, boolean assembled, boolean animated) {
        if (!assembled) {
            return Drawing.NONE;
        }
        return switch (kind) {
            case NONE -> Drawing.NONE;
            case GHOST -> animated ? Drawing.GHOST : Drawing.NONE;
            case PRINTING, READY -> cutPx > 0 ? Drawing.PRINTED : Drawing.NONE;
        };
    }

    static float baseYPx(float dropPx) {
        return PLATFORM_Y_PX - dropPx;
    }

    private static Identifier model(@Nullable SpeciesProjection species) {
        return species == null ? EggModels.NORMAL : EggModels.orDefault(species.eggModel());
    }

    private static ItemStack printedStack(@Nullable SpeciesProjection species) {
        int tint = species == null ? LayerColour.MAX_RGB : species.eggTint();
        return EggVisual.stack(new EggLook(model(species), tint, true, 0, false));
    }

    void submit(ItemModelResolver resolver, PoseStack poses, SubmitNodeCollector tasks, int light) {
        if (drawing == Drawing.NONE) {
            return;
        }
        AABB bounds;
        if (drawing == Drawing.PRINTED) {
            ItemStack stack = stacks.forSpecies(species);
            if (stack.isEmpty()) {
                return;
            }
            // Resolve checks stack identity. The collector keeps the cut lists until it draws.
            cut.resolve(resolver, stack, null);
            cut.cutAt(frame.eggCutPx);
            bounds = cut.fullBounds();
        } else {
            if (ghost == null) {
                ghost = resolveGhost(resolver);
            }
            bounds = ghost.getModelBoundingBox();
        }

        poses.pushPose();
        try {
            place(poses, bounds);
            if (drawing == Drawing.PRINTED) {
                cut.submit(poses, tasks, light);
            } else {
                ghost.submit(poses, tasks, light, OverlayTexture.NO_OVERLAY, 0);
            }
        } finally {
            poses.popPose();
        }
    }

    private static ItemStackRenderState resolveGhost(ItemModelResolver resolver) {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        stack.set(DataComponents.ITEM_MODEL, Constants.modLoc("egg_printer_ghost_egg"));
        ItemStackRenderState state = new ItemStackRenderState();
        resolver.updateForTopItem(state, stack, ItemDisplayContext.NONE, null, null, 0);
        return state;
    }

    private void place(PoseStack poses, AABB bounds) {
        // The pass faces the front. GeckoLib mirrors model X. The stamp already faces north.
        poses.translate(
                -CENTRE_X_PX / PIXELS_PER_BLOCK, baseYPx(frame.dropPx) / PIXELS_PER_BLOCK, 0);
        poses.scale(frame.eggScale, frame.eggScale, frame.eggScale);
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
