package com.nightshift.game.world;


public class Upgrade {

    // COLD_ROOM — открыть холодильную комнату, FRIDGE — поставить холодильник, ORDER — заказать коробку на завтра
    public enum Kind { SHELF, COUNTER, HELPER, COLD_ROOM, FRIDGE, ORDER}

    private int shelfPrice = 2;
    private int counterPrice = 90;
    private int helperPrice = 5;
    private int coldRoomPrice = 2;
    private int fridgePrice = 2;

    /*
     * ВРЕМЕННО: true — тестовые цены выше (всё почти даром, удобно проверять).
     * Перед выпуском поставить false — тогда работают цены из расчёта баланса (симуляция 13 ночей сюжета):
     * полка $20 — примерно одна за ночь с 2-й по 8-ю; помощник $50 (+$10 за ночь) — по карману к ночам 4–7,
     * как раз когда народу становится много; холодильная комната $40 и холодильник $30 — только в обычной игре.
     */
    private static final boolean TEST_PRICES = true;
    private static final int RELEASE_SHELF = 20, RELEASE_HELPER = 50, RELEASE_COLD_ROOM = 40, RELEASE_FRIDGE = 30;

    {
        if (!TEST_PRICES) {
            shelfPrice = RELEASE_SHELF;
            helperPrice = RELEASE_HELPER;
            coldRoomPrice = RELEASE_COLD_ROOM;
            fridgePrice = RELEASE_FRIDGE;
        }
    }



    private Product product = null;


    private int tx, ty;
    private final Kind kind;



    public Upgrade(Kind kind, Product product, int tx, int ty) {
        if(product != null) this.product = product;
        this.kind = kind;
        this.tx = tx;
        this.ty = ty;
    }

    public Kind getKind(){
        return kind;
    }

    public float px() {
        return tx * Room.T;
    }

    public float py() {
        return ty * Room.T;
    }

    public int getShelfPrice(){
        return shelfPrice;
    }

    /** What this upgrade costs, whatever kind it is. */
    public int getPrice() {
        switch (kind) {
            case COUNTER: return counterPrice;
            case HELPER: return helperPrice;
            case COLD_ROOM: return coldRoomPrice;
            case FRIDGE: return fridgePrice;
            case ORDER: return product.boxCost();       // заказ стоит столько же, сколько коробка товара
            default: return shelfPrice;
        }
    }

    public void setTxTy(int tx, int ty){
        this.tx = tx;
        this.ty = ty;
    }

    public void setTx(int tx) {
        this.tx = tx;
    }

    public int getTx() {
        return tx;
    }

    public int getTy() {
        return ty;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

}
