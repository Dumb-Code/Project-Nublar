package net.dumbcode.projectnublar.entity.dinosaur;

/**
 * The need values of one animal (F2.1): its bars and the scores beside them. They are the server's
 * only: no client reads them, so they are no synced values of {@link Dinosaur}, and a client's
 * object keeps the start values. What a client shows of the needs is one byte ({@link
 * Dinosaur#URGENT_NEED}).
 *
 * <p>{@link net.dumbcode.projectnublar.util.DinoNeedsUtils} holds the rules of the needs, and
 * {@link Dinosaur} saves each value under its own key. Game-thread only.
 */
public final class NeedState {
    private static final float START_VALUE = 100.0F;
    private static final float START_SIZE = 1.0F;

    private float hunger = START_VALUE;
    private float thirst = START_VALUE;
    private float stamina = START_VALUE;
    private float social = START_VALUE;
    private float aggression = START_VALUE;
    private float fertility = START_VALUE;
    private float domesticity = START_VALUE;
    private float size = START_SIZE;
    private float intelligence = START_VALUE;
    private float vision = START_VALUE;
    private float immunity = START_VALUE;
    private float tamingScore = START_VALUE;

    /** Returns the hunger bar; 0 is starving. */
    public float getHunger() {
        return this.hunger;
    }

    /** Sets the hunger bar. */
    public void setHunger(float hunger) {
        this.hunger = hunger;
    }

    /** Returns the thirst bar; 0 is dehydrated. */
    public float getThirst() {
        return this.thirst;
    }

    /** Sets the thirst bar. */
    public void setThirst(float thirst) {
        this.thirst = thirst;
    }

    /** Returns the stamina bar; 0 is exhausted. */
    public float getStamina() {
        return this.stamina;
    }

    /** Sets the stamina bar. */
    public void setStamina(float stamina) {
        this.stamina = stamina;
    }

    /** Returns the social bar. */
    public float getSocial() {
        return this.social;
    }

    /** Sets the social bar. */
    public void setSocial(float social) {
        this.social = social;
    }

    /** Returns the aggression score, which follows the aggression attribute. */
    public float getAggression() {
        return this.aggression;
    }

    /** Sets the aggression score. */
    public void setAggression(float aggression) {
        this.aggression = aggression;
    }

    /** Returns the saved fertility value. No rule reads it yet. */
    public float getFertility() {
        return this.fertility;
    }

    /** Sets the saved fertility value. */
    public void setFertility(float fertility) {
        this.fertility = fertility;
    }

    /** Returns the saved domesticity value. No rule reads it yet. */
    public float getDomesticity() {
        return this.domesticity;
    }

    /** Sets the saved domesticity value. */
    public void setDomesticity(float domesticity) {
        this.domesticity = domesticity;
    }

    /** Returns the saved size value of the old saves; the body's size is {@link BodyMass}'s. */
    public float getSize() {
        return this.size;
    }

    /** Sets the saved size value of the old saves. */
    public void setSize(float size) {
        this.size = size;
    }

    /** Returns the saved intelligence value. No rule reads it yet. */
    public float getIntelligence() {
        return this.intelligence;
    }

    /** Sets the saved intelligence value. */
    public void setIntelligence(float intelligence) {
        this.intelligence = intelligence;
    }

    /** Returns the saved vision value. No rule reads it yet. */
    public float getVision() {
        return this.vision;
    }

    /** Sets the saved vision value. */
    public void setVision(float vision) {
        this.vision = vision;
    }

    /** Returns the saved immunity value. No rule reads it yet. */
    public float getImmunity() {
        return this.immunity;
    }

    /** Sets the saved immunity value. */
    public void setImmunity(float immunity) {
        this.immunity = immunity;
    }

    /** Returns the saved trust threshold for taming. No rule reads it yet. */
    public float getTamingScore() {
        return this.tamingScore;
    }

    /** Sets the saved trust threshold for taming. */
    public void setTamingScore(float tamingScore) {
        this.tamingScore = tamingScore;
    }
}
