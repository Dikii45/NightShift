package com.nightshift.game;

/** Goods sold in the shop. The ordinal is also the index of the product's icon in {@link Art#icons}. */
public enum Product {
    CARROT("Carrots", 2, false),
    TOMATO("Tomatoes", 3, false),
    CABBAGE("Cabbage", 4, false),
    PUMPKIN("Pumpkins", 6, false),
    APPLE("Apples", 2, false),
    // холодные товары: лежат в холодильниках холодильной комнаты
    MILK("Milk", 3, true),
    CHEESE("Cheese", 5, true),
    ICE_CREAM("Ice cream", 7, true);

    /** How many items a box from the back room holds. */
    public static final int BOX_SIZE = 6;

    private final String title;
    private final int price;
    /** Kept in the fridges of the cold room rather than on the shelves of the sales floor. */
    private final boolean chilled;

    Product(String title, int price, boolean chilled) {
        this.title = title;
        this.price = price;
        this.chilled = chilled;
    }

    public boolean isChilled() {
        return chilled;
    }

    public String getTitle() {
        return title;
    }

    public int getPrice() {
        return price;
    }

    /** A box costs half of what its contents sell for. */
    public int boxCost() {
        return price * BOX_SIZE / 2;
    }
}
