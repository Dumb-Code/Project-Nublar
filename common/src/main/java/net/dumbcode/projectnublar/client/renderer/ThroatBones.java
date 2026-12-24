package net.dumbcode.projectnublar.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.animation.IdleSway;
import org.jetbrains.annotations.Nullable;

/**
 * The bones of one model that code turns on top of its clip, and the throat bones that must turn
 * with them. Else a neck that code turns shows a gap at the throat.
 *
 * <p>In most models {@code throat3} does not hang on {@code neck3} but on the throat bone before
 * it. A clip keys both. But a turn that code adds to {@code neck3} would leave the throat behind.
 * So it goes to {@code throat3} too, on top of what the clip gives that bone. A throat bone
 * somewhere below its neck bone moves with it anyway, and gets nothing.
 *
 * <p>Immutable: one object serves every animal that draws the model.
 */
final class ThroatBones {
    private static final String NECK = "neck";
    private static final String THROAT = "throat";

    /** The bones of the breathing sway that the model has. */
    private final List<Sway> swaying;

    /** The neck bones whose throat bone hangs elsewhere, and that throat bone. */
    private final List<Pair> pairs;

    private ThroatBones(List<Sway> swaying, List<Pair> pairs) {
        this.swaying = List.copyOf(swaying);
        this.pairs = List.copyOf(pairs);
    }

    /**
     * Finds the bones of a model by their names. A pair is {@code neck} and {@code throat} with the
     * same number.
     *
     * @param model a loaded model
     */
    static ThroatBones of(BakedGeoModel model) {
        Map<String, GeoBone> bones = model.boneLookup().get();
        List<Sway> swaying = new ArrayList<>();
        for (int i = 0; i < IdleSway.BONE_COUNT; i++) {
            GeoBone bone = bones.get(IdleSway.bone(i));
            if (bone != null) {
                swaying.add(new Sway(bone, i));
            }
        }

        List<Pair> pairs = new ArrayList<>();
        for (GeoBone neck : bones.values()) {
            String number = numberOf(neck.name());
            GeoBone throat = number == null ? null : bones.get(THROAT + number);
            if (throat != null && !isBelow(throat, neck)) {
                pairs.add(new Pair(neck, throat));
            }
        }
        return new ThroatBones(swaying, pairs);
    }

    /** The number of a neck bone as it is written, or null for any other bone. */
    private static @Nullable String numberOf(String bone) {
        if (!bone.startsWith(NECK) || bone.length() == NECK.length()) {
            return null;
        }
        String number = bone.substring(NECK.length());
        return number.chars().allMatch(Character::isDigit) ? number : null;
    }

    private static boolean isBelow(GeoBone bone, GeoBone ancestor) {
        for (GeoBone next = bone.parent(); next != null; next = next.parent()) {
            if (next == ancestor) {
                return true;
            }
        }
        return false;
    }

    /**
     * Adds the breathing sway ({@link IdleSway}) to the pose of an animal. GeckoLib turns the
     * rotation of a clip file into model space by negating x and y, so the angles are negated here
     * to match the clips. No allocation of its own.
     *
     * @param snapshots the pose of the animal in this frame
     * @param seconds the time of the animation
     * @param strength the part of the sway that shows, 0 to 1
     */
    void sway(BoneSnapshots snapshots, double seconds, float strength) {
        for (int i = 0; i < this.swaying.size(); i++) {
            Sway sway = this.swaying.get(i);
            double pitch = Math.toRadians(IdleSway.pitchDegrees(sway.index, seconds));
            double yaw = Math.toRadians(IdleSway.yawDegrees(sway.index, seconds));
            turn(snapshots, sway.bone, (float) -pitch * strength, (float) -yaw * strength);
        }
    }

    /**
     * Turns a bone by code, on top of the pose of its clip. The throat bone beside a neck bone gets
     * the same turn. No allocation of its own.
     *
     * @param snapshots the pose of the animal in this frame
     * @param bone any bone of the model
     * @param pitch the turn round the x axis of the model, in radians
     * @param yaw the turn round the y axis of the model, in radians
     */
    void turn(BoneSnapshots snapshots, GeoBone bone, float pitch, float yaw) {
        add(snapshots.get(bone), pitch, yaw);
        for (int i = 0; i < this.pairs.size(); i++) {
            Pair pair = this.pairs.get(i);
            if (pair.neck == bone) {
                add(snapshots.get(pair.throat), pitch, yaw);
            }
        }
    }

    private static void add(BoneSnapshot pose, float pitch, float yaw) {
        pose.setRotX(pose.getRotX() + pitch);
        pose.setRotY(pose.getRotY() + yaw);
    }

    /** A bone that sways, and its number in {@link IdleSway}. */
    private record Sway(GeoBone bone, int index) {}

    /** A neck bone, and the throat bone that turns with it. */
    private record Pair(GeoBone neck, GeoBone throat) {}
}
