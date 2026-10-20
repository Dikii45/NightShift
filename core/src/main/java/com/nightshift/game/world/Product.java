package com.nightshift.game.world;

import com.nightshift.game.res.Art;
import com.nightshift.game.res.Lang;

import java.util.Locale;

/** Goods sold in the shop. The ordinal is also the index of the product's icon in {@link Art#icons}. */
public enum Product {
    CARROT(2, false),
    TOMATO(3, false),
    CABBAGE(4, false),
    PUMPKIN(6, false),
    APPLE(2, false),
    // холодные товары: лежат в холодильниках холодильной комнаты
    MILK(3, true),
    CHEESE(5, true),
    ICE_CREAM(7, true);

    /** How many items a box from the back room holds. */
    public static final int BOX_SIZE = 6;

    private final int price;
    /** Kept in the fridges of the cold room rather than on the shelves of the sales floor. */
    private final boolean chilled;

    Product(int price, boolean chilled) {
        this.price = price;
        this.chilled = chilled;
    }

    public boolean isChilled() {
        return chilled;
    }

    /** The name in the player's language, e.g. "Carrots" or "Морковь" (the key is product.carrot). */
    public String getTitle() {
        // Locale.ROOT: на турецком телефоне "ICE_CREAM".toLowerCase() дал бы "ıce_cream" с турецкой «ı» без точки
        return Lang.t("product." + name().toLowerCase(Locale.ROOT));
    }

    public int getPrice() {
        return price;
    }

    /** A box costs half of what its contents sell for. */
    public int boxCost() {
        return price * BOX_SIZE / 2;
    }
}
