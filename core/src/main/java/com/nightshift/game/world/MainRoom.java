package com.nightshift.game.world;

import com.nightshift.game.people.Walker;
import com.nightshift.game.res.Art;

/** The sales floor with the register, plus the back room with the door to the warehouse. Customers come in through its door. */
public class MainRoom extends Room {

    private static final String[] MAP = {
        "########################",
        "#wwwwwwwwwwwwww#wwwwwww#",
        "#wwwwwwwwwwwwww#wwWWwww#",    // W — проём на склад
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
    public static final int DOOR_ROW = 13;
    //проём на склад в верхней стене подсобки: колонки 18-19, ряд 2 (W на карте)
    public static final int WAREHOUSE_DOOR_COL = 18, WAREHOUSE_DOOR_ROW = 2;
    //дверь в холодильную комнату в правой стене (C на карте), ряды PASSAGE_TOP_ROW..PASSAGE_BOTTOM_ROW
    public static final int COLD_DOOR_COL = 23;
    //большая кофемашина: в подсобке у правой стены, под растением. COFFEE_ROW — её верхняя клетка, высота 2 клетки
    static final int COFFEE_COL = 22, COFFEE_ROW = 4, COFFEE_HEIGHT = 2;
    //швабра: левый верхний угол подсобки
    static final int MOP_COL = 16, MOP_ROW = 3;
    //окно в верхней стене (колонки 11-13): за ним небо меняется от ночи к рассвету. Здесь — левый нижний угол рамки в пикселях
    public static final float WINDOW_X = 11 * T, WINDOW_Y = ty(2) * T + 5;
    //касса: левый край прилавка и его ряд. Всё остальное ниже считается от них — двигай кассу только здесь
    static final int COUNTER_COL = 14, COUNTER_ROW = 11, COUNTER_WIDTH = 5;
    //середина прилавка: здесь стоит касса, напротив неё — первый в очереди и кассир
    static final int COUNTER_MIDDLE = COUNTER_COL + COUNTER_WIDTH / 2;
    //очередь: над прилавком (ряд COUNTER_ROW - 1), первый — напротив кассы, остальные вдоль прилавка влево
    public static final int[][] QUEUE = queueAlongCounter(5);
    //куда смотрят покупатели в очереди — на прилавок, он ниже них
    public static final int QUEUE_FACING = Walker.DOWN;
    //где стоит кассир — под прилавком напротив кассы; пробить товар можно только из-под прилавка, глядя вверх
    public static final int CASHIER_COL = COUNTER_MIDDLE, CASHIER_ROW = COUNTER_ROW + 1;
    //шкафчик кассира: справа от прилавка, через одну клетку. Подходишь снизу, из-за кассы, и смотришь вверх
    static final int LOCKER_COL = COUNTER_COL + COUNTER_WIDTH + 1, LOCKER_ROW = COUNTER_ROW;

    private final Fixture locker;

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
     *  ряд 2  #wwwwwwwwwwwwww#wwWWwww#   W — проём на склад (улучшалки полок — там)
     *  ряд 3  #рМММММММММ.р#........р#   М — морковь, у стены
     *  ряды 4-5, колонка 22 — большая кофемашина у правой стены подсобки
     *  ряд 5  #.ПППППППП.................  П — помидоры
     *  ряд 7  #.ККККККККК.....#########   К — капуста; стена подсобки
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
        super(art, MAP);                 // двери в другие комнаты подключает Shop — он знает про все комнаты
        //заполняем полочки с продуктами: у каждого товара свой ряд, здесь первая полка ряда
        shelf(Product.CARROT, 2, 3);      // у верхней стены
        shelf(Product.TOMATO, 2, 5);
        shelf(Product.CABBAGE, 2, 7);
        shelf(Product.PUMPKIN, 2, 9);
        shelf(Product.APPLE, 2, 11);

        // улучшалки полок стоят на складе (Warehouse), а полки появляются здесь

        // улучшение у закрытой двери: открывает холодильную комнату
        add(new Upgrade(Upgrade.Kind.COLD_ROOM, Product.MILK, 22, ty(11)));


        //ставим кассу: покупатели подходят сверху, кассир стоит снизу
        add(new Fixture(Fixture.Kind.COUNTER, COUNTER_COL, ty(COUNTER_ROW), COUNTER_WIDTH, 1, null, art.counter));
        //шкафчик с вещами кассира (нужен только в сюжете: в обычной игре Shop его прячет)
        locker = new Fixture(Fixture.Kind.LOCKER, LOCKER_COL, ty(LOCKER_ROW), 1, 1, null, art.locker);
        add(locker);

        //украшения: растения по краям верхнего ряда, цветы по обе стороны от входа
        // в колонке 1 слева от полок стоят таблички с товаром, поэтому растения в левом углу нет
        decor(art.plant, 14, 3);
        decor(art.plant, 22, 3);

        //кофемашина в подсобке, у правой стены: подходишь слева, смотришь вправо и пьёшь кофе.
        //ty() считает снизу, поэтому левая нижняя клетка — это нижний ряд машины (COFFEE_ROW + COFFEE_HEIGHT - 1)
        add(new Fixture(Fixture.Kind.COFFEE, COFFEE_COL, ty(COFFEE_ROW + COFFEE_HEIGHT - 1), 1, COFFEE_HEIGHT, null, art.coffeeMachine));
        //швабра в ведре: в левом верхнем углу подсобки, подходишь снизу. Без неё лужу не вытереть
        add(new Fixture(Fixture.Kind.MOP, MOP_COL, ty(MOP_ROW), 1, 1, null, art.mopStand));
        for (int col = 1; col <= 3; col++) decor(art.flowers, col, 13);
        for (int col = 20; col <= 22; col++) decor(art.flowers, col, 13);

        //добавляем на стены украшения
        decal(art.rug, 10 * T + 8, ty(13) * T);  // коврик у входной двери, ровно по её середине
        decal(art.calendar, 4 * T + 2, ty(2) * T + 8);
        decal(art.clock, 9 * T + 2, ty(2) * T + 10);
        //
        findAccessTiles();
    }

    /** The cashier's locker next to the register. */
    public Fixture getLocker() {
        return locker;
    }

    /**
     * Where the extra shelves of a product go, in the order they are bought: {column, row}, like in shelf().
     * Each product has its own row and at most 2 extra shelves, which continue the row to the right.
     */
    public int[][] extraShelfSlots(Product product) {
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
