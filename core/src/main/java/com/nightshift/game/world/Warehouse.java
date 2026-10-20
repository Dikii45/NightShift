package com.nightshift.game.world;

import com.nightshift.game.res.Art;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * The warehouse above the back room: racks with boxes of every product, the gate where the night truck
 * backs up, and the squares where boxes are ordered for the next night.
 */
public class Warehouse extends Room {

    /*Карта
     * # — стена;  w — стена с кирпичом;  . — бетонный пол;
     * W — проём вниз, в подсобку торгового зала;
     * o — улица: здесь, за воротами, встаёт машина.
     * */
    private static final String[] MAP = {
        "#####################ooo",
        "#wwwwwwwwwwwwwwwwwww#ooo",
        "#wwwwwwwwwwwwwwwwwww#ooo",
        "#...................#ooo",
        "#...................#ooo",
        "#...................#ooo",
        "#...................#ooo",    // ряды 6-8, колонка 20 — ворота, за ними машина
        "#...................#ooo",
        "#...................#ooo",
        "#...................#ooo",
        "#...................#ooo",
        "#...................#ooo",
        "#...................#ooo",
        "#...................#ooo",
        "##################WW#ooo",    // W — проём в подсобку
    };

    //проём в нижней стене: колонки 18-19, ряд 14 (W на карте)
    public static final int DOOR_COL = 18, DOOR_ROW = 14;
    //ворота в правой стене: колонка 20, ряды 6-8. Машина стоит за ними, на улице
    static final int GATE_COL = 20, GATE_ROW = 6, GATE_HEIGHT = 3;

    /*
     * Планировка (ряды сверху вниз):
     *
     *         0         1         2
     *         012345678901234567890123
     *  ряд 2  #...+...............#ooo   + — вывеска «улучшения»
     *  ряд 3  #.уууууп..МММ.ППП...#ooo   у — улучшалки полок зала, п — нанять помощника; стеллажи: морковь, помидоры
     *  ряд 5  #.........ККК.ТТТ...#ooo   капуста, тыква
     *  ряд 6-8#...................Вooo   В — ворота, за ними машина
     *  ряд 9  #.........ЯЯЯ.МОЛ...#ooo   яблоки, молоко
     *  ряд 11 #.........СЫР.МОР...#ooo   сыр, мороженое
     *  ряд 12 #Дквадратики........#ooo   Д — табличка доставки; заказ коробок на завтра, по одному на товар
     *         ##################WW#ooo
     *
     * Стеллажи стоят близко к воротам: на разгрузку машины всего 30 игровых минут.
     */

    private final Fixture dock;

    public Warehouse(Art art) {
        super(art, MAP);

        //стеллажи: по одному на товар. На овощных с начала игры одна коробка, холодные пустые — холодильной комнаты ещё нет
        rack(Product.CARROT, 10, 3, 1);
        rack(Product.TOMATO, 14, 3, 1);
        rack(Product.CABBAGE, 10, 5, 1);
        rack(Product.PUMPKIN, 14, 5, 1);
        rack(Product.APPLE, 10, 9, 1);
        rack(Product.MILK, 14, 9, 0);
        rack(Product.CHEESE, 10, 11, 0);
        rack(Product.ICE_CREAM, 14, 11, 0);

        //ворота: стоят в стене, игрок подходит к ним слева и берёт коробки из машины
        dock = new Fixture(Fixture.Kind.DOCK, GATE_COL, ty(GATE_ROW + GATE_HEIGHT - 1), 1, GATE_HEIGHT, null, art.gateClosed);
        add(dock);

        //улучшалки полок торгового зала: в верхнем левом углу, под вывеской «улучшения». Сама полка появится в зале
        add(new Upgrade(Upgrade.Kind.SHELF, Product.CARROT, 2, ty(3)));
        add(new Upgrade(Upgrade.Kind.SHELF, Product.TOMATO, 3, ty(3)));
        add(new Upgrade(Upgrade.Kind.SHELF, Product.CABBAGE, 4, ty(3)));
        add(new Upgrade(Upgrade.Kind.SHELF, Product.PUMPKIN, 5, ty(3)));
        add(new Upgrade(Upgrade.Kind.SHELF, Product.APPLE, 6, ty(3)));
        decal(art.upgradeSign, 4 * T + 8 - 13, ty(2) * T + 6);     // вывеска ровно над серединой ряда квадратиков
        //нанять грузчика: он сам носит коробки со стеллажей на пустые полки
        add(new Upgrade(Upgrade.Kind.HELPER, null, 7, ty(3)));

        //доставка: табличка с грузовиком, правее неё — квадратики заказа (их ставит Shop, когда товар можно продавать)
        decor(art.deliverySign, ORDER_COL - 1, ORDER_ROW);

        findAccessTiles();
    }

    //ряд квадратиков заказа: у каждого товара своё место (колонка ORDER_COL + номер товара), так ряд не перескакивает
    static final int ORDER_COL = 2, ORDER_ROW = 12;

    /** Puts the delivery square of a product, unless it is already there. */
    public void addOrderSpot(Product product) {
        for (Upgrade u : upgrades) if (u.getKind() == Upgrade.Kind.ORDER && u.getProduct() == product) return;
        add(new Upgrade(Upgrade.Kind.ORDER, product, ORDER_COL + product.ordinal(), ty(ORDER_ROW)));
    }

    /** The gate the truck backs up to. */
    public Fixture getDock() {
        return dock;
    }

    @Override
    public TextureRegion getFloor() {
        return art.warehouseFloor;
    }

    @Override
    public TextureRegion getWallUpper() {
        return art.warehouseWallUpper;
    }

    @Override
    public TextureRegion getWallLower() {
        return art.warehouseWallLower;
    }
}
