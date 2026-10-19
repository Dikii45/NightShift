package com.nightshift.game;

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
        "#..............#########",
        "#......................#",
        "#......................C",    // C — закрытая дверь в холодильную комнату, открывается улучшением
        "#......................C",
        "#......................#",
        "#......................#",
        "#......................#",
        "###########DD###########",
    };

    public static final int DOOR_COL = 11;
    static final int DOOR_ROW = 13;
    //касса: левый край прилавка и его ряд. Всё остальное ниже считается от них — двигай кассу только здесь
    static final int COUNTER_COL = 14, COUNTER_ROW = 11, COUNTER_WIDTH = 5;
    //середина прилавка: здесь стоит касса, напротив неё — первый в очереди и кассир
    static final int COUNTER_MIDDLE = COUNTER_COL + COUNTER_WIDTH / 2;
    //очередь: над прилавком (ряд COUNTER_ROW - 1), первый — напротив кассы, остальные вдоль прилавка влево
    static final int[][] QUEUE = queueAlongCounter(5);
    //куда смотрят покупатели в очереди — на прилавок, он ниже них
    static final int QUEUE_FACING = Walker.DOWN;
    //где стоит кассир — под прилавком напротив кассы; пробить товар можно только из-под прилавка, глядя вверх
    static final int CASHIER_COL = COUNTER_MIDDLE, CASHIER_ROW = COUNTER_ROW + 1;

    /** Queue slots {column, row}: the first one faces the register, the next ones line up to the left above the counter. */
    private static int[][] queueAlongCounter(int length) {
        int[][] slots = new int[length][];
        for (int i = 0; i < length; i++) slots[i] = new int[]{COUNTER_MIDDLE - i, COUNTER_ROW - 1};
        return slots;
    }

    /*
     * Планировка (ряды сверху вниз, как в shelf()):
     *
     *         0         1         2
     *         012345678901234567890123
     *  ряд 3  #рМММММММММ.р#.ящики.р#   М — морковь, у стены
     *  ряд 5  #.ПППППППП.................  П — помидоры
     *  ряд 6  #...............квадратики#   улучшалки полок на складе
     *  ряд 7  #.ККККККККК.....#########   К — капуста; стена склада
     *  ряд 9  #.ТТТТТТТТТ..............C   Т — тыква (C — дверь в холодильную комнату)
     *  ряд 10 #...........очередь←.....C   покупатели ждут над кассой
     *  ряд 11 #.ЯЯЯЯЯЯЯЯЯ...=касса=....#   Я — яблоки
     *  ряд 12 #...............кассир...#   кассир стоит под кассой
     *  ряд 13 #ццц.....коврик........ццц#
     *         ###########DD###########
     *
     * р — растение, ц — цветы. Колонки 11-12 — главный проход от входной двери наверх. Отделы — ровные ряды по 3 полки
     * (стартовая + 2 улучшения), все начинаются с колонки 2, между рядами — проходы.
     */

    public MainRoom(Art art) {
        super(art, MAP, 23, 22);         // проход в правой стене (колонка 23), заходим на колонку 22
        //заполняем полочки с продуктами: у каждого товара свой ряд, здесь первая полка ряда
        shelf(Product.CARROT, 2, 3);      // у верхней стены
        shelf(Product.TOMATO, 2, 5);
        shelf(Product.CABBAGE, 2, 7);
        shelf(Product.PUMPKIN, 2, 9);
        shelf(Product.APPLE, 2, 11);

        add(new Upgrade(Upgrade.Kind.SHELF, Product.CARROT, 22, ty(6)));
        // улучшалки полок для остальных товаров — в ряд на складе рядом с морковной
        add(new Upgrade(Upgrade.Kind.SHELF, Product.TOMATO, 21, ty(6)));
        add(new Upgrade(Upgrade.Kind.SHELF, Product.CABBAGE, 20, ty(6)));
        add(new Upgrade(Upgrade.Kind.SHELF, Product.PUMPKIN, 19, ty(6)));
        add(new Upgrade(Upgrade.Kind.SHELF, Product.APPLE, 18, ty(6)));

        // улучшение у закрытой двери: открывает холодильную комнату
        add(new Upgrade(Upgrade.Kind.COLD_ROOM, Product.MILK, 22, ty(PASSAGE_BOTTOM_ROW)));


        //ставим кассу: покупатели подходят сверху, кассир стоит снизу
        add(new Fixture(Fixture.Kind.COUNTER, COUNTER_COL, ty(COUNTER_ROW), COUNTER_WIDTH, 1, null, art.counter));

        //ящики на складе под фрукты (холодные товары лежат в ящиках холодильной комнаты)
        int crateCol = 17;
        for (Product product : Product.values()) {
            if (product.isChilled()) continue;
            add(new Fixture(Fixture.Kind.CRATE, crateCol++, ty(3), 1, 1, product, art.crate));
        }

        //украшения: растения по краям верхнего ряда, цветы по обе стороны от входа
        decor(art.plant, 1, 3);
        decor(art.plant, 14, 3);
        decor(art.plant, 22, 3);
        for (int col = 1; col <= 3; col++) decor(art.flowers, col, 13);
        for (int col = 20; col <= 22; col++) decor(art.flowers, col, 13);

        //добавляем на стены украшения
        decal(art.rug, 10 * T + 8, ty(13) * T);  // коврик у входной двери, ровно по её середине
        decal(art.calendar, 4 * T + 2, ty(2) * T + 8);
        decal(art.clock, 9 * T + 2, ty(2) * T + 10);

        //
        findAccessTiles();
    }

    /**
     * Where the extra shelves of a product go, in the order they are bought: {column, row}, like in shelf().
     * Each product has its own row and at most 2 extra shelves, which continue the row to the right.
     */
    int[][] extraShelfSlots(Product product) {
        switch (product) {
            case CARROT:  return new int[][]{{5, 3}, {8, 3}};
            case TOMATO:  return new int[][]{{5, 5}, {8, 5}};
            case CABBAGE: return new int[][]{{5, 7}, {8, 7}};
            case PUMPKIN: return new int[][]{{5, 9}, {8, 9}};
            case APPLE:   return new int[][]{{5, 11}, {8, 11}};
            default:      return new int[0][];                 // холодные товары стоят в холодильниках
        }
    }
}
