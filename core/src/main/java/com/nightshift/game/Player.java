package com.nightshift.game;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** The shopkeeper. */
public class Player extends Walker {
    public static final float SPEED = 72f;

    /** Product in the box the player is carrying, or null when empty-handed. */
    private Product carrying;
    private int carryCount;

    public Player(TextureRegion[][] frames, float x, float y) {
        super(frames, x, y);
    }

    public Product getCarrying() {
        return carrying;
    }

    public int getCarryCount() {
        return carryCount;
    }

    /** Picks up a full box of the given product. */
    void takeBox(Product product) {
        carrying = product;
        carryCount = Product.BOX_SIZE;
    }

    /** Empties the player's hands. */
    void dropBox() {
        carrying = null;
        carryCount = 0;
    }

    /** Takes items out of the box; an empty box disappears. */
    void unpack(int count) {
        carryCount -= count;
        if (carryCount == 0) carrying = null;
    }
}
