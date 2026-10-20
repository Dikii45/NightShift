package com.nightshift.game.world;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** A solid piece of furniture occupying a rectangle of tiles. Tile rows count upwards from the bottom of the map. */
public class Fixture {
    // RACK — стеллаж на складе (хранит коробки), DOCK — ворота склада, куда подъезжает машина, COFFEE — кофемашина
    public enum Kind { SHELF, RACK, DOCK, COUNTER, COFFEE, DECOR }

    public static final int SHELF_CAPACITY = 6;
    /** How many boxes fit on a warehouse rack. */
    public static final int RACK_CAPACITY = 3;

    private final Kind kind;
    private final int tx, ty, w, h;
    /** What a shelf displays or a rack stores; null for other kinds. */
    private final Product product;
    private final TextureRegion texture;
    private int stock;               // количество товара на полке или коробок на стеллаже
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

    public void addStock(int amount) {
        stock += amount;
    }

    /** Used when a saved game is loaded. */
    public void setStock(int stock) {
        this.stock = stock;
    }

    /** Takes one item off the shelf; returns false if the shelf was empty. */
    public boolean takeOne() {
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
        return tx * Room.T;
    }

    public float py() {
        return ty * Room.T;
    }
}
