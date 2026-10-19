package com.nightshift.game;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** A solid piece of furniture occupying a rectangle of tiles. Tile rows count upwards from the bottom of the map. */
public class Fixture {
    public enum Kind { SHELF, CRATE, COUNTER, DECOR }

    public static final int SHELF_CAPACITY = 6;

    private final Kind kind;
    private final int tx, ty, w, h;
    /** What a shelf displays or a back-room crate sells; null for other kinds. */
    private final Product product;
    private final TextureRegion texture;
    private int stock;               // количество товара
    /** Tile customers stand on to use this fixture. */
    private int accessX, accessY;

    public Fixture(Kind kind, int tx, int ty, int w, int h, Product product, TextureRegion texture) {
        this.kind = kind;
        this.tx = tx;
        this.ty = ty;
        this.w = w;
        this.h = h;
        this.product = product;
        this.texture = texture;
    }

    public Kind getKind() {
        return kind;
    }

    public int getTx() {
        return tx;
    }

    public int getTy() {
        return ty;
    }

    public int getW() {
        return w;
    }

    public int getH() {
        return h;
    }

    public Product getProduct() {
        return product;
    }

    public TextureRegion getTexture() {
        return texture;
    }

    public int getStock() {
        return stock;
    }

    void addStock(int amount) {
        stock += amount;
    }

    /** Takes one item off the shelf; returns false if the shelf was empty. */
    boolean takeOne() {
        if (stock == 0) return false;
        stock--;
        return true;
    }

    public int getAccessX() {
        return accessX;
    }

    public int getAccessY() {
        return accessY;
    }

    void setAccess(int x, int y) {
        accessX = x;
        accessY = y;
    }

    public float px() {
        return tx * Shop.T;
    }

    public float py() {
        return ty * Shop.T;
    }
}
