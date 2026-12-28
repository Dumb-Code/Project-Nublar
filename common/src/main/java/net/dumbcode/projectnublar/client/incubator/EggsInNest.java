package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_SCALE;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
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
import net.dumbcode.projectnublar.incubator.rule.ArmGeometry;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.LidLift;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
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

    /** The last ticks of each turn, in which the claw closes on the egg, turns it and lets go. */
    private static final int HOLD_TICKS = ArmTimeline.GRIP + ArmTimeline.SPIN + ArmTimeline.RELEASE;

    /** The ticks before the claw closes, in the first and in each next turn of a chain. */
    private static final int FIRST_GRIP = ArmTimeline.FIRST_TURN_TICKS - HOLD_TICKS;

    private static final int NEXT_GRIP = ArmTimeline.CHAIN_TURN_TICKS - HOLD_TICKS;

    /** The ticks in which an egg comes to rest before the grip, and rocks again after it. */
    private static final int EASE_TICKS = 10;

    /** How near two wrist points are that are the same but for rounding. */
    private static final float SAME_POINT_PX = 0.01F;

    private final ArmFrame arm = new ArmFrame();
    private final ArmBones bones = new ArmBones();
    private final PlacedEgg[] eggs = new PlacedEgg[EGG_PLACES];
    private float lidPx;

    /** False while the arm stands in the rest pose of the model, which needs no turned bone. */
    private boolean armIsOut;

    EggsInNest() {
        for (int place = 0; place < EGG_PLACES; place++) {
            eggs[place] = new PlacedEgg(EggVisual::stack);
        }
    }

    /**
     * Works out the lid, the arm and the eggs of this frame from the synced values. While the
     * Incubator waits for its line, all of them stand, and only an open screen moves the lid.
     */
    void sample(IncubatorBlockEntity machine, long now, float partOfNow, boolean moving) {
        long gameTime = machine.poseTime(now);
        float partialTick = machine.poseHeldAt() == AwayMember.NO_CLOCK ? partOfNow : 0;
        ArmEvent event = machine.armEvent();
        if (moving) {
            samplePose(event, machine.lid(), gameTime, partialTick);
            long lidTime = machine.lidTime(now);
            lidPx = machine.lid().heightPx(lidTime, lidTime == now ? partOfNow : 0);
        }

        boolean assembled = machine.isAssembled();
        for (int place = 0; place < EGG_PLACES; place++) {
            EggSpot spot = machine.eggSpot(place);
            Drawing drawing = drawing(machine.eggKind(place), spot != null, assembled);
            if (drawing == Drawing.NOTHING) {
                eggs[place].hide();
                continue;
            }
            var type = machine.eggSpecies(place);
            eggs[place].show(
                    drawing,
                    spot,
                    type == null ? null : Dinosaur.speciesProjection(type),
                    machine.hasPlainShell(place));
            eggs[place].pose(
                    event,
                    place,
                    machine.eggSpin(place),
                    moving && machine.clock(place).running(),
                    seed(machine.getBlockPos(), place),
                    gameTime,
                    partialTick,
                    moving);
        }
    }

    /** Works out the lid of this frame, and the arm while it is not at rest. */
    void samplePose(ArmEvent event, LidLift lid, long gameTime, float partialTick) {
        lidPx = lid.heightPx(gameTime, partialTick);
        // No sync tells a client that a return is over.
        armIsOut =
                switch (event.kind()) {
                    case REST -> false;
                    case TURN -> true;
                    case RETURN -> !ArmTimeline.over(event, gameTime);
                };
        if (armIsOut) {
            ArmTimeline.pose(event, gameTime, partialTick, arm);
            bones.set(arm);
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

    /** Returns the spin in the claw, on the way back to rest after a drag, or at rest. */
    static float spin(
            ArmEvent event, int place, float storedSpin, long gameTime, float partialTick) {
        if (event.place() != place) {
            return storedSpin;
        }
        if (event.kind() == ArmEvent.Kind.TURN) {
            return ArmTimeline.eggSpin(event, gameTime, partialTick);
        }
        return event.movedEgg()
                ? ArmTimeline.returnSpin(event, storedSpin, gameTime, partialTick)
                : storedSpin;
    }

    /**
     * Returns how freely an egg can rock, from 0 to 1. It comes to rest before the claw closes on
     * it, stays at rest until the claw has let go, and is free again a moment later.
     */
    static float freedom(
            ArmEvent event, int place, EggSpot spot, long gameTime, float partialTick) {
        if (event.kind() == ArmEvent.Kind.REST) {
            return 1;
        }
        float ticks = gameTime - event.startGameTime() + partialTick;
        float freeTicks;
        if (event.kind() == ArmEvent.Kind.TURN && event.place() == place) {
            freeTicks = (event.chainStep() == 1 ? FIRST_GRIP : NEXT_GRIP) - ticks;
        } else if (event.movedEgg() && event.place() == place) {
            // A drag changes the grip point. Keep the egg still until it has settled.
            freeTicks = ticks - (ArmTimeline.RETURN_TICKS - EASE_TICKS);
        } else if (startsAtGrip(event, spot)) {
            freeTicks = ticks;
        } else {
            return 1;
        }
        return (float) Mth.smoothstep(Math.clamp(freeTicks / EASE_TICKS, 0F, 1F));
    }

    /**
     * Returns whether the claw starts a move at the grip point of an egg, as {@link ArmSolver#grip}
     * gives it: it has let go of this egg just now. The next turn of a chain names only its own
     * egg.
     */
    private static boolean startsAtGrip(ArmEvent event, EggSpot spot) {
        float along =
                EggShapes.lengthPx(spot.shape()) - ArmGeometry.GRIP_DEPTH_PX + ArmGeometry.HAND_PX;
        float offX = event.from().x() - (spot.x() + spot.dirX() * along);
        float offZ = event.from().z() - (spot.z() + spot.dirZ() * along);
        return Math.abs(offX) < SAME_POINT_PX && Math.abs(offZ) < SAME_POINT_PX;
    }

    /** Returns the lean of an egg that rocks now and then while it lies free and incubates. */
    static float wobble(
            ArmEvent event,
            int place,
            EggSpot spot,
            boolean clockRuns,
            long seed,
            long gameTime,
            float partialTick) {
        if (!clockRuns) {
            return 0;
        }
        float degrees =
                EggVisual.wobbleDegrees(
                        seed,
                        gameTime,
                        partialTick,
                        NublarConfig.eggWobbleMinSeconds() * SharedConstants.TICKS_PER_SECOND,
                        NublarConfig.eggWobbleMaxSeconds() * SharedConstants.TICKS_PER_SECOND,
                        NublarConfig.eggWobbleDegrees());
        return degrees * freedom(event, place, spot, gameTime, partialTick);
    }

    /** Returns the number that gives each egg its own times to rock. */
    static long seed(BlockPos master, int place) {
        return master.asLong() * EGG_PLACES + place;
    }

    /**
     * Returns the look of an egg. The model is always the one of the spot, which the claw closes on
     * and the fit rule knows, also when the species has another model by now. The species gives the
     * tint; a client that does not know it draws white. A plain shell has no stamp.
     */
    static EggLook look(
            Drawing drawing, @Nullable SpeciesProjection species, int shape, boolean plain) {
        int tint = species == null ? LayerColour.MAX_RGB : species.eggTint();
        return new EggLook(modelOf(shape), tint, !plain, drawing.crackStage, false);
    }

    private static Identifier modelOf(int shape) {
        for (Identifier model : EggModels.all()) {
            if (EggShapes.byModelPath(model.getPath()) == shape) {
                return model;
            }
        }
        return EggModels.NORMAL;
    }

    /** Lifts the lid with its glass and its lamp, and turns the arm. */
    void poseBones(BoneSnapshots snapshots) {
        if (lidPx != 0) {
            BoneSnapshot lid = snapshots.get("cover").orElse(null);
            if (lid != null) {
                lid.setTranslateY(lidPx);
            }
        }
        if (armIsOut) {
            bones.turn(snapshots);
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
            egg.submit(resolver, poses, tasks, light);
        }
    }

    /**
     * Moves the pose from the machine to an egg in the nest: the egg's base centre is at 0, its
     * long axis is +y, and a block of the egg item is {@code EGG_SCALE} of a block.
     *
     * @param lean the lean and height at this tick
     * @param spinDegrees the turn about the long axis, in the sense of the claw's roll
     * @param wobbleDegrees the lean along the pickup direction on top of the egg's own
     * @param scratch gets the turn of the egg
     */
    static void place(
            PoseStack poses,
            EggSpot spot,
            ArmTimeline.EggLean lean,
            float spinDegrees,
            float wobbleDegrees,
            Quaternionf scratch) {
        // GeckoLib mirrors the x of the model. So the side of the lean changes, and so does the
        // sense of the spin.
        poses.translate(
                -spot.x() / PIXELS_PER_BLOCK,
                lean.baseY() / PIXELS_PER_BLOCK,
                spot.z() / PIXELS_PER_BLOCK);

        // The egg's x axis stays level, as in the fit rule, so its lowest edge lies on the tray.
        scratch.rotationY(lean.sideRadians())
                .rotateX(lean.tiltRadians() + wobbleDegrees * Mth.DEG_TO_RAD)
                .rotateY(-spinDegrees * Mth.DEG_TO_RAD);
        poses.mulPose(scratch);
        poses.scale(EGG_SCALE, EGG_SCALE, EGG_SCALE);
    }

    /** One place of the nest: the egg of this frame and the item model of the last egg there. */
    static final class PlacedEgg {
        private final Function<EggLook, ItemStack> stacks;
        private final ItemStackRenderState item = new ItemStackRenderState();
        private final Quaternionf turn = new Quaternionf();
        private final ArmTimeline.EggLean lean = new ArmTimeline.EggLean();

        /** Null for a place that draws nothing. */
        private @Nullable EggSpot spot;

        private Drawing drawing = Drawing.NOTHING;
        private @Nullable SpeciesProjection species;
        private boolean plain;
        private float spin;
        private float wobble;

        // What the item model was made for.
        private Drawing itemDrawing = Drawing.NOTHING;
        private @Nullable SpeciesProjection itemSpecies;
        private int itemShape;
        private boolean itemPlain;

        PlacedEgg(Function<EggLook, ItemStack> stacks) {
            this.stacks = stacks;
        }

        void hide() {
            spot = null;
        }

        void show(
                Drawing newDrawing,
                EggSpot newSpot,
                @Nullable SpeciesProjection newSpecies,
                boolean newPlain) {
            drawing = newDrawing;
            spot = newSpot;
            species = newSpecies;
            plain = newPlain;
        }

        void pose(
                ArmEvent event,
                int place,
                float storedSpin,
                boolean clockRuns,
                long seed,
                long gameTime,
                float partialTick,
                boolean moving) {
            if (spot == null) {
                return;
            }
            ArmEvent shown = moving ? event : ArmEvent.AT_REST;
            lean.set(spot, shown, place, gameTime, partialTick);
            spin = spin(shown, place, storedSpin, gameTime, partialTick);
            wobble =
                    moving ? wobble(event, place, spot, clockRuns, seed, gameTime, partialTick) : 0;
        }

        void submit(
                ItemModelResolver resolver, PoseStack poses, SubmitNodeCollector tasks, int light) {
            if (spot == null) {
                return;
            }
            resolve(resolver, spot.shape());
            AABB bounds = item.getModelBoundingBox();
            poses.pushPose();
            try {
                place(poses, spot, lean, spin, wobble, turn);
                poses.translate(
                        -(bounds.minX + bounds.maxX) / 2,
                        -bounds.minY,
                        -(bounds.minZ + bounds.maxZ) / 2);
                // The shell, stamp and cracks all use cutout sprites. The solid item pass
                // draws them before the glass, independent of the collector's order.
                item.submit(poses, tasks, light, OverlayTexture.NO_OVERLAY, 0);
            } finally {
                poses.popPose();
            }
        }

        /**
         * Makes the item model again when the look changes. A new projection after a species sync
         * can change the tint.
         */
        private void resolve(ItemModelResolver resolver, int shape) {
            if (itemDrawing == drawing
                    && itemSpecies == species
                    && itemShape == shape
                    && itemPlain == plain) {
                return;
            }
            ItemStack stack = stacks.apply(look(drawing, species, shape, plain));
            resolver.updateForTopItem(item, stack, ItemDisplayContext.NONE, null, null, 0);
            itemDrawing = drawing;
            itemSpecies = species;
            itemShape = shape;
            itemPlain = plain;
        }
    }
}
