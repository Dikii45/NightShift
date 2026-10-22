package com.nightshift.game.world;


public class Upgrade {

    // SHELF и HELPER — только цены (полку и помощника заказывают по телефону), COLD_ROOM — открыть холодильную
    // комнату (квадратик есть только в обычной игре), ORDER — заказать коробку на завтра
    public enum Kind { SHELF, HELPER, COLD_ROOM, ORDER }

    /*
     * Цены из расчёта баланса (симуляция 13 ночей сюжета):
     * полка $20 — примерно одна за ночь с 2-й по 8-ю; помощник $50 (+$10 за ночь) — по карману к ночам 4–7,
     * как раз когда народу становится много; холодильная комната $40 — только в обычной игре.
     */
    private int shelfPrice = 20;
    private int helperPrice = 50;
    private int coldRoomPrice = 40;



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

    /** What this upgrade costs, whatever kind it is. */
    public int getPrice() {
        switch (kind) {
            case HELPER: return helperPrice;
            case COLD_ROOM: return coldRoomPrice;
            case ORDER: return product.boxCost();       // заказ стоит столько же, сколько коробка товара
            default: return shelfPrice;
        }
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

}
