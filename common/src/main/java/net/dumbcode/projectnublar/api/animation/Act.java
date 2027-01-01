package net.dumbcode.projectnublar.api.animation;

import java.util.List;

/**
 * The looks and the small acts of a standing animal. Each one has its key in {@code
 * behaviour.idle.act_chances} of a species file, and the names of its clips. An animal whose model
 * has none of the clips has no clip for the act. Immutable.
 */
public enum Act {
    /** A look to the left. */
    LOOK_LEFT("", "lookleft"),
    /** A look to the right. */
    LOOK_RIGHT("", "lookright"),
    /** A look to both sides. */
    LOOK_AROUND("look_around", "lookaround"),
    /** A sniff with the head up. */
    SNIFF_AIR("sniff_air", "sniffair", "sniffair_2"),
    /** A sniff at the ground. */
    SNIFF_GROUND("sniff_ground", "sniffground"),
    /** A sneeze. */
    SNEEZE("sneeze", "sneeze"),
    /** A shake of the head. */
    SHAKE_HEAD("shake_head", "shakehead", "headshake", "head_shake"),
    /** A shake of the whole body. */
    SHAKE_BODY("shake_body", "shakebody"),
    /** A yawn. */
    YAWN("yawn", "yawn"),
    /** A scratch. */
    SCRATCH("scratch", "scratch", "scratch_2"),
    /** The second way to stand. */
    SECOND_POSE("second_pose", "idle2"),
    /** A tap with the large claw. */
    CLAW_TAP("claw_tap", "claw_tap"),
    /** A peek past the left side of what hides somebody. */
    PEEK_LEFT("peek", "peek_left"),
    /** A peek past the right side of what hides somebody. */
    PEEK_RIGHT("peek", "peek_right"),
    /** A curious tilt of the head. */
    HEAD_TILT("head_tilt", "head_tilt", "curious"),
    /** A snort, as a warning. */
    SNORT("snort", "snort"),
    /** The way up from four legs to two. */
    TWO_LEGS("two_legs", "quadruped_to_stand"),
    /** A call to its own kind. */
    GREET("greet", "speak", "speak_2", "speak2");

    private final String key;
    private final List<String> clips;

    Act(String key, String... clips) {
        this.key = key;
        this.clips = List.of(clips);
    }

    /**
     * Returns the key of this act in {@code act_chances}. Both peeks share one. A look to one side
     * has none and returns the empty text: {@code looks.chance} is its chance.
     */
    public String key() {
        return this.key;
    }

    /**
     * Returns the names of the clips of this act, in the order in which a model is asked for them;
     * unmodifiable.
     */
    public List<String> clips() {
        return this.clips;
    }

    /** The side of the animal to which an act goes. */
    public enum Side {
        /** The left side. */
        LEFT,
        /** The right side. */
        RIGHT,
        /** Both sides, in one act. */
        BOTH;

        /** Returns the opposite side; {@link #BOTH} has none and returns itself. */
        public Side other() {
            return switch (this) {
                case LEFT -> RIGHT;
                case RIGHT -> LEFT;
                case BOTH -> BOTH;
            };
        }
    }
}
