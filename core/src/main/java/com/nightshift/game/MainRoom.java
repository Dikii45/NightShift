package com.nightshift.game;

import static com.nightshift.game.Shop.*;

/** The sales floor with the register, plus the back room with the crates. Customers come in through its door. */
public class MainRoom extends Room {

    private static final String[] MAP = {
        "########################",
        "#wwwwwwwwwwwwww#wwwwwww#",
        "#wwwwwwwwwwwwww#wwwwwww#",
        "#..............#.......#",
        "#......................#",
        "#......................#",
        "#......................#",
        "#......................#",
        "#..............#########",
        "#......................#",
        "#......................C",    // C — закрытая дверь в холодильную комнату, открывается улучшением
        "#......................C",
        "#......................#",
        "#......................#",
        "###########DD###########",
    };

    public static final int DOOR_COL = 11;
    static final int DOOR_ROW = 13;
    static final int QUEUE_COL = 8, QUEUE_FIRST_ROW = 9, QUEUE_SLOTS = 5;    //очередь

    public MainRoom(Art art) {
        super(art, MAP, 23, 22);         // проход в правой стене (колонка 23), заходим на колонку 22
        //заполняем полочки с продуктами
        shelf(Product.CARROT, 1, 3);
        shelf(Product.TOMATO, 1, 5);
        shelf(Product.CABBAGE, 2, 10);
        shelf(Product.PUMPKIN, 15, 9);
        shelf(Product.APPLE, 19, 9);

        add(new Upgrade(Upgrade.Kind.SHELF, Product.CARROT, 22, ty(7)));

        // улучшение у закрытой двери: открывает холодильную комнату
        add(new Upgrade(Upgrade.Kind.COLD_ROOM, Product.MILK, 22, ty(PASSAGE_BOTTOM_ROW)));


        //ставим кассу
        add(new Fixture(Fixture.Kind.COUNTER, 6, ty(8), 5, 1, null, art.counter));

        //ящики на складе под фрукты (холодные товары лежат в ящиках холодильной комнаты)
        int crateCol = 17;
        for (Product product : Product.values()) {
            if (product.isChilled()) continue;
            add(new Fixture(Fixture.Kind.CRATE, crateCol++, ty(3), 1, 1, product, art.crate));
        }

        //украшения
        decor(art.plant, 14, 3);
        decor(art.plant, 22, 3);
        decor(art.plant, 1, 13);



        for (int col = 20; col <= 22; col++) decor(art.flowers, col, 13);

        //добавляем на стены украшения
        decal(art.rug, 3 * T, ty(13) * T);
        decal(art.calendar, 4 * T + 2, ty(2) * T + 8);
        decal(art.clock, 9 * T + 2, ty(2) * T + 10);

        //
        findAccessTiles();
    }
}
