package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_SCALE;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggTimeline;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual.EggLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * What one Incubator in view shows inside: the pose of its lid and arm, and the eggs in the nest.
 * Each frame works out every pose again from the game time. Only the item models of the eggs stay,
 * until an egg changes its look. Client render thread only.
 */
final class EggsInNest {
    private static final float PIXELS_PER_BLOCK = 16F;

    private final ArmFrame arm = new ArmFrame();
    private final ArmBones bones = new ArmBones();
    private final PlacedEgg[] eggs = new PlacedEgg[EGG_PLACES];
    private final Quaternionf turn = new Quaternionf();
    private float lidPx;

    EggsInNest() {
        for (int place = 0; place < EGG_PLACES; place++) {
            eggs[place] = new PlacedEgg();
        }
    }

    /** Works out the lid, the arm and the eggs of this frame from the synced values. */
    void sample(IncubatorBlockEntity machine, long gameTime, float partialTick) {
        ArmEvent event = machine.armEvent();
        ArmTimeline.pose(event, gameTime, partialTick, arm);
        bones.set(arm);
        lidPx = machine.lid().heightPx(gameTime, partialTick);

        boolean assembled = machine.isAssembled();
        int minTicks = NublarConfig.eggWobbleMinSeconds() * SharedConstants.TICKS_PER_SECOND;
        int maxTicks = NublarConfig.eggWobbleMaxSeconds() * SharedConstants.TICKS_PER_SECOND;
        float peak = NublarConfig.eggWobbleDegrees();
        long seed = machine.getBlockPos().asLong() * EGG_PLACES;
        for (int place = 0; place < EGG_PLACES; place++) {
            PlacedEgg egg = eggs[place];
            egg.spot = machine.eggSpot(place);
            egg.drawing = drawing(machine.eggKind(place), egg.spot != null, assembled);
            if (egg.drawing == Drawing.NOTHING) {
                continue;
            }
            var type = machine.eggSpecies(place);
            egg.species = type == null ? null : Dinosaur.speciesProjection(type);
            egg.spin = spin(event, place, machine.eggSpin(place), gameTime, partialTick);
            egg.wobble =
                    wobble(
                            machine.clock(place).running(),
                            seed + place,
                            gameTime,
                            partialTick,
                            minTicks,
                            maxTicks,
                            peak);
        }
    }

    /** What a place of the nest draws, with the crack stage of its egg. */
    enum Drawing {
        NOTHING(0),
        WHOLE(0),
        CRACKED(EggTimeline.STAGES - 1);

        final int crackStage;

        Drawing(int crackStage) {
            this.crackStage = crackStage;
        }
    }

    static Drawing drawing(EggKind kind, boolean hasSpot, boolean assembled) {
        if (!hasSpot || !assembled) {
            return Drawing.NOTHING;
        }
        return switch (kind) {
            case NONE -> Drawing.NOTHING;
            case INCUBATING, READY -> Drawing.WHOLE;
            case DEAD -> Drawing.CRACKED;
        };
    }

    /** Returns the turn of an egg about its long axis: with the claw while the arm turns it. */
    static float spin(
            ArmEvent event, int place, float storedSpin, long gameTime, float partialTick) {
        boolean inTheClaw = event.kind() == ArmEvent.Kind.TURN && event.place() == place;
        return inTheClaw ? ArmTimeline.eggSpin(event, gameTime, partialTick) : storedSpin;
    }

    /** Returns the lean of an egg that rocks now and then while its incubation runs. */
    static float wobble(
            boolean clockRuns,
            long seed,
            long gameTime,
            float partialTick,
            int minTicks,
            int maxTicks,
            float peakDegrees) {
        return clockRuns
                ? EggVisual.wobbleDegrees(
                        seed, gameTime, partialTick, minTicks, maxTicks, peakDegrees)
                : 0;
    }

    private static ItemStack stack(Drawing drawing, @Nullable SpeciesProjection species) {
        Identifier model =
                species == null ? EggModels.NORMAL : EggModels.orDefault(species.eggModel());
        int tint = species == null ? LayerColour.MAX_RGB : species.eggTint();
        return EggVisual.stack(new EggLook(model, tint, true, drawing.crackStage, false));
    }

    /** Lifts the lid with its glass and its lamp, and turns the arm. */
    void poseBones(BoneSnapshots snapshots) {
        liftLid(snapshots, lidPx);
        bones.turn(snapshots);
    }

    static void liftLid(BoneSnapshots snapshots, float heightPx) {
        if (heightPx == 0) {
            return;
        }
        BoneSnapshot lid = snapshots.get("cover").orElse(null);
        if (lid != null) {
            lid.setTranslateY(heightPx);
        }
    }

    /**
     * Submits this frame's eggs.
     *
     * @param poses the pose of the machine: the middle of the master cell's floor, turned to the
     *     facing
     */
    void submit(ItemModelResolver resolver, PoseStack poses, SubmitNodeCollector tasks, int light) {
        for (PlacedEgg egg : eggs) {
            if (egg.drawing == Drawing.NOTHING || egg.spot == null) {
                continue;
            }
            egg.resolve(resolver);
            AABB bounds = egg.item.getModelBoundingBox();
            poses.pushPose();
            try {
                place(poses, egg.spot, egg.spin, egg.wobble, turn);
                poses.translate(
                        -(bounds.minX + bounds.maxX) / 2,
                        -bounds.minY,
                        -(bounds.minZ + bounds.maxZ) / 2);
                egg.item.submit(poses, tasks, light, OverlayTexture.NO_OVERLAY, 0);
            } finally {
                poses.popPose();
            }
        }
    }

    /**
     * Moves the pose from the machine to an egg in the nest: the egg's base centre is at 0, its
     * long axis is +y, and a block of the egg item is {@code EGG_SCALE} of a block.
     *
     * @param spinDegrees the turn about the long axis, in the sense of the claw's roll
     * @param wobbleDegrees the lean along the pickup direction on top of the egg's own
     * @param scratch gets the turn of the egg
     */
    static void place(
            PoseStack poses,
            EggSpot spot,
            float spinDegrees,
            float wobbleDegrees,
            Quaternionf scratch) {
        // GeckoLib mirrors the x of the model. So the side of the lean changes, and so does the
        // sense of the spin.
        poses.translate(
                -spot.x() / PIXELS_PER_BLOCK,
                ArmSolver.baseY(spot) / PIXELS_PER_BLOCK,
                spot.z() / PIXELS_PER_BLOCK);
        double side = Math.atan2(-spot.dirX(), spot.dirZ());
        double lean = Math.atan2(Math.hypot(spot.dirX(), spot.dirZ()), spot.dirY());

        // The egg's x axis stays level, as in the fit rule, so its lowest edge lies on the tray.
        scratch.rotationY((float) side)
                .rotateX((float) lean + wobbleDegrees * Mth.DEG_TO_RAD)
                .rotateY(-spinDegrees * Mth.DEG_TO_RAD);
        poses.mulPose(scratch);
        poses.scale(EGG_SCALE, EGG_SCALE, EGG_SCALE);
    }

    /** One place of the nest: the values of this frame and the item model of its last egg. */
    private static final class PlacedEgg {
        private final LastStack<SpeciesProjection, ItemStack> stacks =
                new LastStack<>(EggsInNest::stack);
        private final ItemStackRenderState item = new ItemStackRenderState();
        private @Nullable ItemStack resolved;
        private Drawing drawing = Drawing.NOTHING;
        private @Nullable EggSpot spot;
        private @Nullable SpeciesProjection species;
        private float spin;
        private float wobble;

        private void resolve(ItemModelResolver resolver) {
            ItemStack stack = stacks.of(drawing, species);
            if (stack != resolved) {
                resolver.updateForTopItem(item, stack, ItemDisplayContext.NONE, null, null, 0);
                resolved = stack;
            }
        }
    }

    /**
     * The stack of the last egg that a place showed. A new projection after a species sync can
     * change its model or its tint.
     *
     * @param <S> the species key, compared by identity
     * @param <T> the stack to reuse
     */
    static final class LastStack<S, T> {
        private final BiFunction<Drawing, @Nullable S, T> create;
        private Drawing drawing = Drawing.NOTHING;
        private @Nullable S species;
        private @Nullable T stack;

        LastStack(BiFunction<Drawing, @Nullable S, T> create) {
            this.create = create;
        }

        T of(Drawing nextDrawing, @Nullable S nextSpecies) {
            if (stack == null || drawing != nextDrawing || species != nextSpecies) {
                stack = create.apply(nextDrawing, nextSpecies);
                drawing = nextDrawing;
                species = nextSpecies;
            }
            return stack;
        }
    }
}
