package com.nightshift.game.world;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** A solid piece of furniture occupying a rectangle of tiles. Tile rows count upwards from the bottom of the map. */
public class Fixture {
    // RACK — стеллаж на складе (хранит коробки), DOCK — ворота склада, куда подъезжает машина, COFFEE — кофемашина,
    // MOP — швабра в ведре (без неё лужу не вытереть), PHONE — телефон на складе: звонить владельцу
    // LOCKER — шкафчик кассира у кассы (сюжет: письмо, флешка, визитки, телефон)
    public enum Kind { SHELF, RACK, DOCK, COUNTER, COFFEE, DECOR, MOP, PHONE, LOCKER }

    public static final int SHELF_CAPACITY = 6;
    /** How many boxes fit on a warehouse rack. */
    public static final int RACK_CAPACITY = 3;

    private final Kind kind;
    private final int tx, ty, w, h;
    /** What a shelf displays or a rack stores; null for other kinds. */
    private final Product product;
    private final TextureRegion texture;
    private int stock;               // количество товара на полке или коробок на стеллаже
    /** Not in the shop yet (the story adds goods night by night): not drawn, not in the way, not usable. */
    private boolean hidden;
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

    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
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
