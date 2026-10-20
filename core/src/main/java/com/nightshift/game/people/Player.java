package com.nightshift.game.people;

import com.nightshift.game.world.Product;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** The shopkeeper. */
public class Player extends Walker {
    public static final float SPEED = 72f;
    /** Energy goes from full to empty in this many seconds of real time: 75 s is 3 game hours (an hour is 25 s). */
    public static final float MAX_ENERGY = 100f, ENERGY_DRAIN = MAX_ENERGY / 75f;
    /** Below this share of energy the cashier gets sleepy and slows down; at zero they walk at SLEEPY_SPEED of full speed. */
    public static final float SLEEPY = 0.3f, SLEEPY_SPEED = 0.5f;

    /** Product in the box the player is carrying, or null when empty-handed. */
    private Product carrying;
    private int carryCount;
    private float energy = MAX_ENERGY;           // бодрость: тратится со временем, восстанавливается кофе

    public Player(TextureRegion[][] frames, float x, float y) {
        super(frames, x, y);
    }

    public Product getCarrying() {
        return carrying;
    }

    public int getCarryCount() {
        return carryCount;
    }

    public float getEnergy() {
        return energy;
    }

    /** Energy from 0 (asleep on their feet) to 1 (wide awake). */
    public float energyShare() {
        return energy / MAX_ENERGY;
    }

    /** The night wears the cashier out. */
    public void tire(float delta) {
        energy = Math.max(0, energy - ENERGY_DRAIN * delta);
    }

    /** A cup of coffee, or a good day's sleep: full energy again. */
    public void restoreEnergy() {
        energy = MAX_ENERGY;
    }

    /** A small pick-me-up, like a kind word or a purring cat. */
    public void addEnergy(float amount) {
        energy = Math.min(MAX_ENERGY, energy + amount);
    }

    public boolean isSleepy() {
        return energyShare() < SLEEPY;
    }

    /**
     * How fast the cashier walks compared to full speed: 1 while awake, then slower and slower
     * as energy drops below SLEEPY, down to SLEEPY_SPEED at zero.
     */
    public float speedFactor() {
        if (!isSleepy()) return 1f;
        return SLEEPY_SPEED + (1f - SLEEPY_SPEED) * energyShare() / SLEEPY;
    }

    /** Picks up a full box of the given product. */
    public void takeBox(Product product) {
        carrying = product;
        carryCount = Product.BOX_SIZE;
    }

    /** Empties the player's hands. */
    public void dropBox() {
        carrying = null;
        carryCount = 0;
    }

    /** Takes items out of the box; an empty box disappears. */
    public void unpack(int count) {
        carryCount -= count;
        if (carryCount == 0) carrying = null;
    }
}
