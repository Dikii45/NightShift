package com.nightshift.game.world;


public class Upgrade {

    // COLD_ROOM — открыть холодильную комнату, FRIDGE — поставить холодильник, ORDER — заказать коробку на завтра
    public enum Kind { SHELF, COUNTER, HELPER, COLD_ROOM, FRIDGE, ORDER}

    private int shelfPrice = 2;
    private int counterPrice = 90;
    private int helperPrice = 100;
    private int coldRoomPrice = 2;
    private int fridgePrice = 2;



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
