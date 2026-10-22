package com.nightshift.game;

import com.nightshift.game.people.Customer;
import com.nightshift.game.people.Player;
import com.nightshift.game.people.Stocker;
import com.nightshift.game.people.Visitor;
import com.nightshift.game.people.Walker;
import com.nightshift.game.res.Art;
import com.nightshift.game.res.Lang;
import com.nightshift.game.res.Sounds;
import com.nightshift.game.story.Scene;
import com.nightshift.game.story.Story;
import com.nightshift.game.world.ColdRoom;
import com.nightshift.game.world.Fixture;
import com.nightshift.game.world.MainRoom;
import com.nightshift.game.world.Product;
import com.nightshift.game.world.Room;
import com.nightshift.game.world.Upgrade;
import com.nightshift.game.world.Warehouse;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import static com.nightshift.game.world.MainRoom.*;
import static com.nightshift.game.world.Room.*;

/** The rules of a night shift: the cashier, the customers, the money and the rooms they move between. */
public class Shop {
    public static final int SHIFT_START_HOUR = 22, SHIFT_HOURS = 8;   //смена
    // 1 час ≈ 14 секунд: было 25, потом ночь стала короче в 1.5 раза, потом игра ещё в 1.2 раза быстрее
    private static final float SECONDS_PER_HOUR = 25f / 1.5f / 1.2f;
    private static final int MAX_CUSTOMERS = 6;        // более 6 покупателей одновременно
    //машина с товаром: приезжает в 02:00, выгружает коробки и уезжает. clock считает часы от начала смены (22:00),
    //поэтому 02:00 — это 4. TRUCK_STAY — сколько игровых часов машину видно, пока Гена выгружает (15 минут)
    private static final float TRUCK_ARRIVES = (24 + 2 - SHIFT_START_HOUR) % 24, TRUCK_STAY = 0.25f;
    public static final int TRUCK_CAPACITY = 12;       // сколько коробок помещается в машину (было 6)
    private static final int COFFEE_PRICE = 3;         // чашка кофе
    private static final float YAWN_EVERY = 4f;        // как часто сонный герой зевает (секунды)
    private static final float VISITOR_CHANCE = 0.15f; // шанс, что вместо обычного покупателя придёт особый гость
    //беспорядок: шанс уронить товар, сколько пятен может быть сразу и насколько быстрее злится очередь из-за каждого
    private static final float SPILL_CHANCE = 0.08f, SPILL_IMPATIENCE = 0.25f;
    private static final int MAX_SPILLS = 4;
    //грузчик: сколько получает за ночь, сколько возится у стеллажа и у полки, где ждёт работу (на складе, у двери)
    public static final int HELPER_WAGE = 10;           // было 15: при $15 помощник съедал половину выручки первых ночей
    // возится на 30% быстрее, чем раньше (было 0.6 и 1.2 секунды)
    private static final float STOCKER_TAKE_TIME = 0.6f / 1.3f, STOCKER_UNPACK_TIME = 1.2f / 1.3f;
    private static final int STOCKER_REST_COL = Warehouse.DOOR_COL - 1, STOCKER_REST_ROW = Warehouse.DOOR_ROW - 1;

    // Золотой цвет — для заработанных денег, красный — для плохих новостей, белый — для информации.
    public static final Color GOOD = Color.valueOf("f5d76e"), BAD = Color.valueOf("ff7b6b"), INFO = Color.WHITE;



    //фазы игры: заставка, идет смена, итоги ночи; FINISHED — сюжет закончился, пора в главное меню;
    //NOTE — после заставки записка от владельца: он привёз заказанные по телефону полки
    // CLOSED — смена кончилась, покупатели ушли: можно ходить, прибраться и разложить товар, пока не нажмут Enter
    public enum Phase { TITLE, NOTE, SHIFT, CLOSED, SUMMARY, FINISHED }


    //всплывающие надписи
    public static final class Floater {
        public static final float LIFE = 1.4f;    // живет 1.4 секунды
        private final String text;
        private final Color color;
        private final Room room;          // надпись видна только в своей комнате
        private final float x;
        private float y, age;

        Floater(String text, Color color, Room room, float x, float y) {
            this.text = text;
            this.color = color;
            this.room = room;
            this.x = x;
            this.y = y;
        }

        public Room getRoom() {
            return room;
        }

        public String getText() {
            return text;
        }

        public Color getColor() {
            return color;
        }

        public float getX() {
            return x;
        }

        public float getY() {
            return y;
        }

        public float getAge() {
            return age;
        }
    }

    /** Something a customer dropped: lies on a tile until the cashier cleans it up. */
    public static final class Spill {
        private final Room room;
        private final int tx, ty;
        private final boolean story;      // лужу положил сюжет: за ней что-то найдётся

        Spill(Room room, int tx, int ty) {
            this(room, tx, ty, false);
        }

        Spill(Room room, int tx, int ty, boolean story) {
            this.room = room;
            this.tx = tx;
            this.ty = ty;
            this.story = story;
        }

        public Room getRoom() {
            return room;
        }

        public float px() {
            return tx * T;
        }

        public float py() {
            return ty * T;
        }
    }

    /** A talk with a special guest at the register: first the guest speaks, then the cashier answers, then the guest replies. */
    public static final class Dialogue {
        private final Customer guest;
        private Visitor.Choice chosen;         // null, пока игрок не выбрал ответ

        Dialogue(Customer guest) {
            this.guest = guest;
        }

        public Customer getGuest() {
            return guest;
        }

        public Visitor getVisitor() {
            return guest.getVisitor();
        }

        /** The cashier's answer, or null while they are still choosing. */
        public Visitor.Choice getChosen() {
            return chosen;
        }
    }

    private final Art art;                                          //картинка
    private final Sounds sounds;                                    //звуки
    private final Controls controls;                                //клавиатура и сенсорный экран
    private final Preferences save;                                 //сохранение игры
    private final MainRoom mainRoom;                                 //торговый зал (покупатели ходят только тут)
    private final ColdRoom coldRoom;                                 //холодильный отдел
    private final Warehouse warehouse;                               //склад (сюда ходит только герой)
    private Room current;                                            //комната, где сейчас герой
    private boolean coldRoomOpen;                                    //куплена ли холодильная комната
    private final Array<Product> cargo = new Array<>();              //коробки, которые машина уже выгрузила: лежат и ждут героя
    private final Array<Product> incoming = new Array<>();           //коробки, которые машина везёт сегодня (приедут в 02:00)
    private final Array<Product> order = new Array<>();              //заказ: эти коробки привезут следующей ночью
    private boolean truckHere;                                       //выгруженные коробки лежат у ворот (или у входа) — их можно брать
    private float truckGone = -1;                                    //до какого часа смены видно саму машину (пока выгружает)
    private final Player player;                                     //главный герой
    private final Array<Customer> customers = new Array<>();         //покупатели
    private final Array<Customer> queue = new Array<>();            //очередь
    private final Array<Floater> floaters = new Array<>();           //надписи
    private final Array<Spill> spills = new Array<>();               //беспорядок на полу
    private final Array<Visitor> metTonight = new Array<>();         //особые гости, которые уже приходили этой ночью
    private Dialogue dialogue;                                       //разговор с гостем; пока он идёт, игра стоит
    private Stocker stocker;                                         //нанятый грузчик, или null
    private final Story story;                                       //сюжет «Последний покупатель», или null в обычной игре
    private final Array<Upgrade> lockedUpgrades = new Array<>();     //квадратики товаров, которых в сюжете ещё не завезли
    private float frozen;                                            //сколько ещё секунд герой не может двигаться
    private int unloadedTonight;                                     //сколько коробок вынесено из машины этой ночью
    //полки, заказанные по телефону: владелец ставит их к следующей ночи и оставляет записку
    private final Array<Product> orderedShelves = new Array<>();
    private final Array<Product> deliveredShelves = new Array<>();
    //цена полки берётся из Upgrade (там все цены улучшений), сам квадратик на карту не ставится
    private final Upgrade shelfPrice = new Upgrade(Upgrade.Kind.SHELF, null, -1, -1);
    //и цена помощника тоже: его теперь нанимают звонком владельцу, а не квадратиком на складе
    private final Upgrade helperPrice = new Upgrade(Upgrade.Kind.HELPER, null, -1, -1);
    //первая ночь: владелец водит героя по магазину. Пока он водит, смена не идёт (часы стоят, покупателей нет)
    private Customer guide;                                          //владелец, или null, когда экскурсии нет
    private Room guideRoom;                                          //куда он идёт
    private int guideTx, guideTy;
    private Runnable guideReached;                                   //что будет, когда герой к нему подойдёт

    //начнем с заставки)
    private Phase phase = Phase.TITLE;
    private float clock;
    private int night = 1, money = 40, served, lost, earned, wagePaid;   // старт $40 (было 30): первая ночь приносит всего ~$15

    //промт внизу
    private String prompt = "";
    private float spawnTimer = 2f;      //каждые 2 секунды покупатель
    private float yawnTimer;            //до следующего зевка сонного героя

    public Shop(Art art, Sounds sounds, Controls controls, Preferences save) {
        this(art, sounds, controls, save, false);
    }

    /** storyMode: the night shifts of the story "The last customer" instead of the ordinary game. */
    public Shop(Art art, Sounds sounds, Controls controls, Preferences save, boolean storyMode) {
        this.art = art;
        this.sounds = sounds;
        this.controls = controls;
        this.save = save;
        mainRoom = new MainRoom(art);
        coldRoom = new ColdRoom(art);
        warehouse = new Warehouse(art);
        current = mainRoom;

        //двери: проём в этой комнате (колонка, верхний ряд, ширина, высота), куда ведёт и где там окажешься.
        //Подключаем здесь, а не в комнатах: комната не знает про другие комнаты, а Shop знает про все
        mainRoom.addDoor(COLD_DOOR_COL, PASSAGE_TOP_ROW, 1, 2, coldRoom, 1, PASSAGE_TOP_ROW);
        coldRoom.addDoor(0, PASSAGE_TOP_ROW, 1, 2, mainRoom, COLD_DOOR_COL - 1, PASSAGE_TOP_ROW);
        mainRoom.addDoor(WAREHOUSE_DOOR_COL, WAREHOUSE_DOOR_ROW, 2, 1, warehouse, Warehouse.DOOR_COL, Warehouse.DOOR_ROW - 1);
        warehouse.addDoor(Warehouse.DOOR_COL, Warehouse.DOOR_ROW, 2, 1, mainRoom, WAREHOUSE_DOOR_COL, WAREHOUSE_DOOR_ROW + 1);

        //в первую ночь машины нет: товар только тот, что на полках и стеллажах. Доставку заказываешь сам
        refreshOrderSpots();

        //создаем игрока
        player = new Player(art.cashier, tileX(CASHIER_COL), tileY(ty(CASHIER_ROW)));

        story = storyMode ? new Story(this) : null;
        mainRoom.getLocker().setHidden(story == null);      // шкафчик с вещами героя есть только в сюжете
    }

    // ---------------------------------------------------------------- read-only access for drawing

    /** The room the cashier is in, which is the one on screen. */
    public Room getCurrentRoom() {
        return current;
    }

    public MainRoom getMainRoom() {
        return mainRoom;
    }

    public ColdRoom getColdRoom() {
        return coldRoom;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public boolean isTruckHere() {
        return truckHere;
    }

    /** The truck stands at the warehouse gate (always, except the first nights of the story). */
    public boolean truckAtGate() {
        return truckHere && (story == null || !story.frontDelivery());
    }

    /** The first nights of the story: the back door stays shut, and the truck stops at the front entrance. */
    public boolean truckAtFront() {
        return truckHere && story != null && story.frontDelivery();
    }

    /** The story of this game, or null in the ordinary game. */
    public Story getStory() {
        return story;
    }

    public Art getArt() {
        return art;
    }

    /** The boxes still in tonight's truck, the next one to unload first. */
    public Array<Product> getCargo() {
        return cargo;
    }

    /** How many boxes are ordered for the next night. */
    public int getOrderSize() {
        return order.size;
    }

    /** The truck itself is still standing there, unloading (a short while after 02:00). Then only its boxes are left. */
    public boolean truckVisible() {
        return clock < truckGone;
    }

    /** How many boxes of this product are ordered for the next night. */
    public int orderedCount(Product product) {
        int count = 0;
        for (Product p : order) if (p == product) count++;
        return count;
    }

    /** The boxes the truck brings tonight (empty once it has come). */
    public Array<Product> getIncoming() {
        return incoming;
    }

    public Player getPlayer() {
        return player;
    }

    public Array<Customer> getCustomers() {
        return customers;
    }

    public Array<Floater> getFloaters() {
        return floaters;
    }

    public Phase getPhase() {
        return phase;
    }

    public int getNight() {
        return night;
    }

    public int getMoney() {
        return money;
    }

    public int getServed() {
        return served;
    }

    public int getLost() {
        return lost;
    }

    public int getEarned() {
        return earned;
    }

    public String getPrompt() {
        return prompt;
    }

    public Array<Spill> getSpills() {
        return spills;
    }

    /** The talk going on at the register, or null. */
    public Dialogue getDialogue() {
        return dialogue;
    }

    /** The hired stocker carrying boxes to the shelves, or null if there is none. */
    public Stocker getStocker() {
        return stocker;
    }

    /** What the stocker was paid at the end of the night that just ended (0 without a stocker). */
    public int getWagePaid() {
        return wagePaid;
    }

    /** Hours since the shift started at 22:00: 0 at 22:00, 8 at 06:00. */
    public float getClock() {
        return clock;
    }

    /** Moves the cashier into another room, standing on the given tile. */
    void enter(Room room, int tx, int ty) {
        current = room;
        player.setPosition(tileX(tx), tileY(ty));
    }

    // ---------------------------------------------------------------- rooms

    /** Chilled goods are in the cold room, everything else on the sales floor. */
    private Room roomFor(Product product) {
        return product.isChilled() ? coldRoom : mainRoom;
    }

    /** Customers only ask for products they can actually reach: the room is open and has a shelf for it. */
    private boolean onSale(Product product) {
        if (!stocked(product)) return false;
        Room room = roomFor(product);
        if (room == coldRoom && !coldRoomOpen) return false;
        return room.shelfFor(product) != null;
    }

    /** In the story the owner brings new goods night by night; in the ordinary game everything is there from the start. */
    private boolean stocked(Product product) {
        return story == null || story.carries(product);
    }

    /**
     * Shows only the goods the shop carries tonight. The rest is hidden, not removed: the save remembers shelves
     * and racks by their order in the room, so they all have to stay in place.
     */
    private void applyAssortment() {
        // в сюжете холодильную комнату открывает владелец (ночь 5), покупать её не нужно: квадратика нет вовсе.
        // Раньше он прятался только до ночи 5, а после загрузки сохранения с ночи 5+ оставался на месте
        if (story != null) {
            for (int i = mainRoom.upgrades.size - 1; i >= 0; i--) {
                if (mainRoom.upgrades.get(i).getKind() == Upgrade.Kind.COLD_ROOM) mainRoom.upgrades.removeIndex(i);
            }
            for (int i = lockedUpgrades.size - 1; i >= 0; i--) {
                if (lockedUpgrades.get(i).getKind() == Upgrade.Kind.COLD_ROOM) lockedUpgrades.removeIndex(i);
            }
            if (!coldRoomOpen && stocked(Product.MILK)) unlockColdRoom();
        }
        for (Room room : new Room[]{mainRoom, coldRoom, warehouse}) {
            for (Fixture f : room.getFixtures()) {
                if (f.getProduct() != null && (f.getKind() == Fixture.Kind.SHELF || f.getKind() == Fixture.Kind.RACK)) {
                    f.setHidden(!stocked(f.getProduct()));
                }
            }
            // квадратики улучшений и заказа для незавезённых товаров откладываем в сторону, завезли — возвращаем
            for (int i = room.upgrades.size - 1; i >= 0; i--) {
                Upgrade u = room.upgrades.get(i);
                if (u.getProduct() != null && !stocked(u.getProduct())) {
                    room.upgrades.removeIndex(i);
                    lockedUpgrades.add(u);
                }
            }
        }
        for (int i = lockedUpgrades.size - 1; i >= 0; i--) {
            Upgrade u = lockedUpgrades.get(i);
            if (!stocked(u.getProduct())) continue;
            lockedUpgrades.removeIndex(i);
            if (u.getKind() == Upgrade.Kind.COLD_ROOM) {
                if (!coldRoomOpen) mainRoom.add(u);         // сюда доходит только обычная игра: в сюжете квадратика нет
            } else if (u.getKind() == Upgrade.Kind.FRIDGE) {
                coldRoom.add(u);
            } else {
                warehouse.add(u);
            }
        }
        refreshOrderSpots();
    }

    // ---------------------------------------------------------------- game loop

    public void  update(float delta) {

        //обновление надписи
        for (int i = floaters.size - 1; i >= 0; i--) {
            Floater f = floaters.get(i);
            f.age += delta;
            f.y += 12 * delta;                  //поднимается надпись со скоростью 12 пикселей в секунду
            if (f.age > Floater.LIFE) floaters.removeIndex(i);
        }

        // идёт сцена сюжета — мир ждёт, пока игрок её дочитает (нажатия обрабатывает экран сцены)
        if (story != null && story.isBusy()) return;
        if (phase == Phase.FINISHED) return;

        //что делаем во время паузы
        if (phase == Phase.TITLE) {
            if (controls.confirm()) phase = deliveredShelves.isEmpty() ? Phase.SHIFT : Phase.NOTE;
            return;
        }
        if (phase == Phase.NOTE) {
            if (controls.confirm()) {
                deliveredShelves.clear();               // прочитали записку — больше её не показываем
                phase = Phase.SHIFT;
            }
            return;
        }
        if (phase == Phase.SUMMARY) {
            if (controls.confirm()) {
                // в сюжете после итогов — мысли героя, а потом следующая ночь или концовка
                if (story != null) story.nightOver();
                else startNextNight();
            }
            return;
        }
        // идёт разговор с гостем — весь мир ждёт, пока игрок ответит (ответы обрабатывает экран диалога)
        if (dialogue != null) return;
        // владелец показывает магазин — смена ещё не началась
        if (guide != null) {
            updateTour(delta);
            return;
        }
        // магазин закрыт: часы стоят на 06:00, покупателей нет, бодрость не тратится. Герой и помощник наводят порядок
        if (phase == Phase.CLOSED) {
            updateStocker(delta);
            updatePlayer(delta);
            if (controls.finish()) endNight();
            return;
        }

        clock += delta / secondsPerHour();
        if (story != null) story.update(clock);
        updateTruck();
        updateEnergy(delta);
        updateStocker(delta);
        //перемещение героя
        updatePlayer(delta);

        //отслеживаем время до окончания смены
        if (clock < SHIFT_HOURS && customers.size < maxCustomers()) {
            spawnTimer -= delta;
            if (spawnTimer <= 0) {
                spawnCustomer();
                spawnTimer = nextSpawnDelay();
            }
        }
        for (int i = customers.size - 1; i >= 0; i--) {
            Customer c = customers.get(i);
            updateCustomer(c, delta);
            if (c.isDone()) customers.removeIndex(i);
        }
        if (clock >= SHIFT_HOURS && customers.isEmpty()) closeShop();
    }

    /** 06:00 and the last customer is gone: the door is locked, and there is time to tidy up before going home. */
    private void closeShop() {
        clock = SHIFT_HOURS;
        phase = Phase.CLOSED;
        say(player, "Смена окончена. Можно прибраться", GOOD);
    }

    public boolean isClosed() {
        return phase == Phase.CLOSED;
    }

    /** The last customer is gone: the stocker gets paid and the night's results are shown. */
    private void endNight() {
        wagePaid = stocker != null ? HELPER_WAGE : 0;
        money -= wagePaid;
        phase = Phase.SUMMARY;
    }

    /** How many real seconds a game hour lasts: longer in the story, so there is time between the scenes. */
    private float secondsPerHour() {
        return story != null ? Story.SECONDS_PER_HOUR : SECONDS_PER_HOUR;
    }

    public void startNextNight() {
        night++;
        clock = 0;
        unloadedTonight = 0;
        frozen = 0;
        served = lost = earned = 0;
        spawnTimer = 2f;
        floaters.clear();
        prompt = "";
        //вчерашний заказ грузят в машину, новый заказ начинается с нуля.
        //Коробки, которые вчера не успели унести, так и лежат на своём месте (cargo не очищаем)
        incoming.clear();
        incoming.addAll(order);
        order.clear();
        truckHere = !cargo.isEmpty();
        truckGone = -1;
        //полки, заказанные по телефону, владелец поставил днём; перед сменой герой найдёт записку
        deliveredShelves.clear();
        for (Product product : orderedShelves) {
            placeShelf(product);
            deliveredShelves.add(product);
        }
        orderedShelves.clear();
        player.setMop(false);               // швабра снова стоит в ведре
        player.restoreEnergy();             // за день герой выспался
        // лужи, которые не вытерли после смены, ждут до следующей ночи. Только сюжетная лужа (ночь 6) пропадает:
        // за ней спрятан регистратор, и находить его можно только в ту ночь
        for (int i = spills.size - 1; i >= 0; i--) if (spills.get(i).story) spills.removeIndex(i);
        metTonight.clear();
        resetStocker();
        enter(mainRoom, CASHIER_COL, ty(CASHIER_ROW));
        phase = story != null ? Phase.TITLE : Phase.SHIFT;      // в сюжете каждая ночь начинается с заставки: дата, акт
        saveGame();                         // автосохранение: в начале каждой ночи
        beginStoryNight();
    }

    /** In the story: what happens tonight, and how much the cashier can sleep with the lies he keeps. */
    public void beginStoryNight() {
        if (story == null) return;
        story.beginNight(night);
        applyAssortment();
        player.setEnergyCap(story.state().energyCap());
        player.restoreEnergy();
    }

    // ---------------------------------------------------------------- energy and coffee

    /** The cashier gets tired as the night goes on; when sleepy, they mumble now and then. */
    private void updateEnergy(float delta) {
        // бодрость кончается за 3 игровых часа: в сюжете час длиннее, значит и тратится она медленнее
        player.tire(delta, SECONDS_PER_HOUR / secondsPerHour());
        if (!player.isSleepy()) {
            yawnTimer = 0;
            return;
        }
        yawnTimer -= delta;
        if (yawnTimer <= 0) {
            say(player, Lang.t(player.getEnergy() == 0 ? "energy.zzz" : "energy.yawn"), BAD);
            yawnTimer = YAWN_EVERY;
        }
    }

    /** Facing the coffee machine: a cup costs money and wakes the cashier up completely. */
    private void useCoffee(boolean use) {
        int energy = Math.round(player.energyShare() * 100);
        if (player.getEnergy() >= player.getEnergyCap()) {
            prompt = Lang.t("coffee.awake");
            return;
        }
        prompt = Lang.t("coffee.prompt", COFFEE_PRICE, energy);
        if (!use) return;
        if (money < COFFEE_PRICE) {
            say(player, Lang.t("money.short"), BAD);
            return;
        }
        money -= COFFEE_PRICE;
        player.restoreEnergy();
        sounds.play(Sounds.Sfx.COFFEE);
        say(player, Lang.t("coffee.drink", COFFEE_PRICE), GOOD);
    }

    // ---------------------------------------------------------------- the night truck

    /**
     * The truck comes at 02:00 if something was ordered: the driver puts the boxes down and drives away at once.
     * The boxes wait there as long as needed — nobody hurries the cashier any more.
     */
    private void updateTruck() {
        if (incoming.isEmpty() || clock < TRUCK_ARRIVES) return;
        cargo.addAll(incoming);
        incoming.clear();
        truckHere = true;
        truckGone = clock + TRUCK_STAY;
        // в сюжете ночи 1–7 служебная дверь заперта: Гена оставляет коробки у входа
        if (truckAtFront()) say(player, "Гена выгрузил коробки у входа и уехал", GOOD);
        else say(player, Lang.t("truck.here"), GOOD);
        sounds.play(Sounds.Sfx.TRUCK);
    }

    /** Facing the gate: takes the next box out of the truck. In the story, without a truck there, it is the back door. */
    private void useDock(boolean use) {
        if (story != null && !truckAtGate()) {
            // с коробкой или шваброй в руках дверь не трогаем: иначе [E] «за коробкой» вдруг открывал разговор у двери с котом
            if (player.getCarrying() != null || player.hasMop()) {
                prompt = "Служебная дверь. Руки заняты";
                return;
            }
            prompt = story.gatePrompt();
            if (use) story.openGate();
            return;
        }
        unload(use);
    }

    /** Takes the next box out of the truck, wherever it stands (at the gate, or at the front door in the story). */
    private void unload(boolean use) {
        if (!truckHere) {
            if (!incoming.isEmpty()) prompt = Lang.t("truck.coming", incoming.size);
            else prompt = Lang.t("truck.none");
            return;
        }
        if (player.getCarrying() != null) {
            prompt = Lang.t("truck.handsFull");
            return;
        }
        if (player.hasMop()) {
            prompt = "Руки заняты шваброй — поставьте её в ведро";
            return;
        }
        prompt = Lang.t("truck.unload", cargo.first().getTitle(), cargo.size);
        if (!use) return;
        player.takeBox(cargo.removeIndex(0));
        sounds.play(Sounds.Sfx.BOX);
        unloadedTonight++;
        if (cargo.isEmpty()) {
            truckHere = false;              // все коробки унесли
            say(player, Lang.t("truck.done"), GOOD);
        }
        if (story != null) story.boxUnloaded(unloadedTonight);
    }

    /** In the first nights of the story the boxes are taken at the front door: is the cashier facing it? */
    private boolean facingFrontDoor() {
        if (current != mainRoom) return false;
        float x = player.getX(), y = player.getY() + 3;
        if (player.getDir() != Walker.DOWN) return false;
        return mainRoom.tile(MathUtils.floor(x / T), MathUtils.floor((y - 10) / T)) == 'D';
    }

    /** Makes sure the truck brings at least this many boxes tonight (night 8 of the story: the driver comes anyway). */
    public void ensureCargo(int boxes) {
        Array<Product> vegetables = new Array<>();
        for (Product p : Product.values()) if (!p.isChilled() && stocked(p)) vegetables.add(p);
        while (incoming.size < boxes) incoming.add(vegetables.random());
    }

    /**
     * Shows a delivery square for every product the shop can sell. Ordering what has no shelf would be money thrown
     * away, so milk and cheese appear once the cold room opens, and ice cream once its fridge is bought.
     * Call again whenever something new goes on sale.
     */
    private void refreshOrderSpots() {
        // в том порядке, в каком товары приходят по сюжету: так ряд квадратиков одинаковый и по ходу игры, и после загрузки
        Array<Product> products = new Array<>(Product.values());
        products.sort((a, b) -> Story.nightOf(a) != Story.nightOf(b)
            ? Integer.compare(Story.nightOf(a), Story.nightOf(b)) : a.compareTo(b));
        for (Product product : products) if (onSale(product)) warehouse.addOrderSpot(product);
    }

    /** A box ordered tonight comes with tomorrow's truck. It is paid now. */
    private void orderBox(Upgrade upgrade) {
        if (order.size >= TRUCK_CAPACITY) {
            say(player, Lang.t("order.full"), BAD);
            return;
        }
        if (!pay(upgrade)) return;
        order.add(upgrade.getProduct());
        say(player, Lang.t("order.done", order.size, TRUCK_CAPACITY), GOOD);
    }

    public int hour() {
        return (SHIFT_START_HOUR + (int) clock) % 24;
    }

    public String timeText() {
        int minutes = (int) (clock * 60) % 60 / 10 * 10;
        return String.format("%02d:%02d", hour(), minutes);
    }

    public boolean closing() {
        return clock >= SHIFT_HOURS;
    }

    /** Busy in the evening, quiet in the dead of night, a small rush before dawn. Later nights get busier. */
    private float nextSpawnDelay() {
        int hour = hour();
        float delay;
        if (hour >= SHIFT_START_HOUR) delay = MathUtils.random(4f, 7f);
        else if (hour < 3) delay = MathUtils.random(6f, 10f);
        else if (hour < 5) delay = MathUtils.random(9f, 13f);
        else delay = MathUtils.random(4f, 7f);
        // первая ночь — людей мало (паузы в 3 раза длиннее), каждая следующая — паузы короче на 0.17, пока не дойдут до 0.9
        return delay * Math.max(0.9f, 3f - 0.17f * (night - 1));
    }

    /** How many shoppers can be in the shop at once: 2 on the first night, one more every two nights, at most 6. */
    private int maxCustomers() {
        return Math.min(MAX_CUSTOMERS, 2 + (night - 1) / 2);
    }

    // ---------------------------------------------------------------- the cashier

    private void updatePlayer(float delta) {
        // герой замер (в сюжете: колокольчик в 02:17) — стоит на месте, пока не пройдёт время
        if (frozen > 0) {
            frozen -= delta;
            player.setMoving(false);
            player.animate(delta);
            prompt = "";
            return;
        }
        // в начале смены к кассе идёт владелец: герой стоит за кассой, пока они не поговорят
        if (story != null && story.waitingForOwner()) {
            player.setMoving(false);
            player.setDir(Walker.UP);
            player.animate(delta);
            prompt = "Виктор Палыч идёт к кассе. Подождите его.";
            return;
        }

        // куда идти — с клавиатуры или с экранного джойстика, Controls уже поправил диагональ
        float vx = controls.moveX(), vy = controls.moveY();

        player.setMoving(vx != 0 || vy != 0);
        if (player.isMoving()) {
            player.face(vx, vy);        //поворот лица

            float speed = Player.SPEED * player.speedFactor();       // сонный герой ходит медленнее
            float nx = player.getX() + vx * speed * delta;
            if (!blocked(nx, player.getY())) player.setPosition(nx, player.getY());         // проверка блокирует передвижение или нет
            float ny = player.getY() + vy * speed * delta;
            if (!blocked(player.getX(), ny)) player.setPosition(player.getX(), ny);
        }
        player.animate(delta);

        // герой зашёл в проём — переходим в ту комнату, куда он ведёт, и встаём на то же место по ту сторону
        int feetX = MathUtils.floor(player.getX() / T), feetY = MathUtils.floor((player.getY() + 3) / T);
        Room.Door door = current.doorAt(feetX, feetY);
        if (door != null) {
            enter(door.getTo(), door.getToTx() + feetX - door.getTx(), door.getToTy() + feetY - door.getTy());
        }

        if (controls.drop() && player.getCarrying() != null) {
            say(player, Lang.t("box.dropped"), BAD);
            player.dropBox();
        }

        //взаимодействие: сначала улучшалка под ногами, потом беспорядок, потом мебель перед героем
        boolean use = controls.use();
        if (!interactUpgrade(use) && !cleanSpill(use)) interact(use);


    }

    //проверка блокирует ли что-то для передвижения
    private boolean blocked(float x, float y) {
        // герой имеет размеры 5 на 6
        return solidAt(x - 5, y) || solidAt(x + 5, y) || solidAt(x - 5, y + 6) || solidAt(x + 5, y + 6);
    }

    private boolean solidAt(float x, float y) {
        //Мы получаем данные в "пиксильных координатах" поэтому делим на 16
        return !current.walkable(MathUtils.floor(x / T), MathUtils.floor(y / T));
    }

    private Fixture facedFixture() {
        float x = player.getX(), y = player.getY() + 3;

        switch (player.getDir()) {
            case Walker.DOWN: y -= 10; break;
            case Walker.UP: y += 12; break;
            case Walker.LEFT: x -= 11; break;
            default: x += 11; break;
        }
        //смотрим что перед героем и возвращаем
        return current.fixtureAt(MathUtils.floor(x / T), MathUtils.floor(y / T));
    }

    // смотрим что перед нами и выполняем действия
    private void interact(boolean use) {
        prompt = "";
        Fixture f = facedFixture();

        // сюжет, ночи 1-7: машина стоит у входа, коробки берут у входной двери
        if (f == null && story != null && story.frontDelivery() && facingFrontDoor()) {
            unload(use);
            return;
        }

        if (f == null) return;
        switch (f.getKind()) {
            case RACK: useRack(f, use); break;
            case DOCK: useDock(use); break;
            case COFFEE: useCoffee(use); break;
            case SHELF: useShelf(f, use); break;
            case COUNTER: useCounter(f, use); break;
            case MOP: useMop(use); break;
            case PHONE: usePhone(use); break;
            case LOCKER: useLocker(use); break;
            default: break;
        }
    }

    /**
     * The cashier's locker by the register (story only): the letter, the flash drive, business cards, the phone.
     * It used to be hidden "under the counter" and nobody guessed it was there; now it is a thing of its own.
     */
    private void useLocker(boolean use) {
        if (story == null) return;
        String hub = story.hubPrompt();
        if (hub == null) {
            prompt = "Шкафчик. Сменная футболка, зонт. Больше ничего";
            return;
        }
        prompt = hub;
        if (use) story.openHub();
    }

    /**
     * Something new lies in the locker (the letter, the flash drive, a card to call) that the cashier hasn't looked at
     * yet: the locker gets a mark. Once he opens it, the mark goes out until something new turns up.
     */
    public boolean lockerHasSomething() {
        return story != null && story.hubHasNews();
    }

    /** The bucket with the mop: take the mop with empty hands, or put it back. */
    private void useMop(boolean use) {
        if (player.hasMop()) {
            prompt = "[E] Поставить швабру в ведро";
            if (use) player.setMop(false);
        } else if (player.getCarrying() != null) {
            prompt = "Швабра. Сначала освободите руки";
        } else {
            prompt = "[E] Взять швабру";
            if (use) {
                player.setMop(true);
                say(player, "Швабра в руках. [E] у лужи — вытереть", INFO);
            }
        }
    }

    /** The phone in the warehouse: a call to the owner (more shelves are ordered this way). */
    private void usePhone(boolean use) {
        if (story == null) {
            prompt = "Телефон";
            return;
        }
        prompt = "[E] Позвонить Виктору Палычу";
        if (use) story.callOwner();
    }

    // ---------------------------------------------------------------- shelves ordered by phone

    /** What one more shelf costs (the price is set in Upgrade). */
    public int shelfPrice() {
        return shelfPrice.getPrice();
    }

    /** One more shelf of this product can be ordered: it is sold here, and its row still has room. */
    public boolean canOrderShelf(Product product) {
        if (product.isChilled() || !stocked(product)) return false;
        int ordered = 0;
        for (Product p : orderedShelves) if (p == product) ordered++;
        return shelfCount(product) - 1 + ordered < mainRoom.extraShelfSlots(product).length;
    }

    /** Orders a shelf for tomorrow and pays for it now; false if there isn't enough money. */
    public boolean orderShelf(Product product) {
        if (!canOrderShelf(product) || !spend(shelfPrice())) return false;
        orderedShelves.add(product);
        sounds.play(Sounds.Sfx.BUY);
        return true;
    }

    /** What hiring the stocker costs once (the price is set in Upgrade); each night they also get HELPER_WAGE. */
    public int helperPrice() {
        return helperPrice.getPrice();
    }

    public int helperWage() {
        return HELPER_WAGE;
    }

    /** The owner can still send a stocker: nobody has been hired yet. */
    public boolean canHireHelper() {
        return stocker == null;
    }

    /** Hires the stocker over the phone, paying now; they turn up in the warehouse right away. False if money is short. */
    public boolean hireHelper() {
        if (!canHireHelper() || !spend(helperPrice())) return false;
        hireStocker();
        sounds.play(Sounds.Sfx.BUY);
        return true;
    }

    /** The shelves the owner put up today, for the note at the start of the night (empty when there is no note). */
    public Array<Product> getDeliveredShelves() {
        return deliveredShelves;
    }

    // ---------------------------------------------------------------- the owner

    /** The owner appears right in front of the register and starts talking at once. */
    public Customer spawnOwner(TextureRegion[][] look, String name, Scene scene) {
        int[] slot = QUEUE[0];
        Customer c = new Customer(look, mainRoom, tileX(slot[0]), tileY(ty(slot[1])));
        c.setStory(name, scene, 0);
        c.setState(Customer.State.QUEUED);
        c.setDir(QUEUE_FACING);
        customers.add(c);
        enter(mainRoom, CASHIER_COL, ty(CASHIER_ROW));      // герой за кассой, лицом к нему
        player.setDir(Walker.UP);
        player.setMoving(false);
        sounds.play(Sounds.Sfx.TALK);
        story.talk(c);
        return c;
    }

    /**
     * The owner walks to a tile (in any room) and waits there. Once the cashier comes up to him, {@code reached} runs
     * (it plays his next words). Until {@link #endTour()} the shift doesn't start.
     */
    public void guide(Customer owner, Room room, int tx, int ty, Runnable reached) {
        guide = owner;
        guideRoom = room;
        guideTx = tx;
        guideTy = ty;
        guideReached = reached;
        owner.setState(Customer.State.GUIDING);
        route(owner, room, tx, ty);
    }

    /** The tour is over: when the owner's last words are read, he goes home and the shift begins. */
    public void endTour() {
        guide = null;
        guideReached = null;
    }

    /** While the owner shows the shop: the cashier walks after him; the clock stands still. */
    private void updateTour(float delta) {
        updatePlayer(delta);
        updateCustomer(guide, delta);
        if (guideReached == null) return;
        boolean there = guide.getRoom() == guideRoom && MathUtils.floor(guide.getX() / T) == guideTx
            && MathUtils.floor(guide.getY() / T) == guideTy && !guide.isMoving();
        boolean near = current == guide.getRoom() && Math.abs(player.getX() - guide.getX()) <= 2.5f * T
            && Math.abs(player.getY() - guide.getY()) <= 2.5f * T;
        if (there && near) {
            Runnable reached = guideReached;
            guideReached = null;
            guide.face(player.getX() - guide.getX(), player.getY() - guide.getY());
            player.face(guide.getX() - player.getX(), guide.getY() - player.getY());
            player.setMoving(false);
            prompt = "";
            sounds.play(Sounds.Sfx.TALK);
            reached.run();
        } else if (prompt.isEmpty()) {
            prompt = "Идите за Виктором Палычем";
        }
    }

    /** If the cashier stands on an upgrade spot, shows its prompt and buys it on E; returns false when on no spot. */
    private boolean interactUpgrade(boolean use) {
        Upgrade found = null;
        for (int i = 0; i < current.upgrades.size; i++) {
            if (isPlayerOnUpgrade(current.upgrades.get(i))) found = current.upgrades.get(i);
        }
        if (found == null) return false;
        // покупка здесь, в логике, а не в рисовании: рисование только показывает, что есть
        if (use) addUpgrade(found);
        return true;
    }


    /** A warehouse rack: take a box with empty hands, or put a full box of the same product back. */
    private void useRack(Fixture rack, boolean use) {
        Product product = rack.getProduct();
        String label = Lang.t("rack.label", product.getTitle(), rack.getStock(), Fixture.RACK_CAPACITY);
        if (player.hasMop()) {
            prompt = label + " — руки заняты шваброй";
            return;
        }
        if (player.getCarrying() == null) {
            if (rack.getStock() == 0) {
                prompt = Lang.t("rack.empty", label);
                return;
            }
            prompt = Lang.t("rack.take", label);
            if (!use) return;
            rack.takeOne();
            player.takeBox(product);
            sounds.play(Sounds.Sfx.BOX);
        } else if (player.getCarrying() != product) {
            prompt = Lang.t("rack.wrong", label);
        } else if (rack.getStock() >= Fixture.RACK_CAPACITY) {
            prompt = Lang.t("rack.full", label);
        } else if (player.getCarryCount() < Product.BOX_SIZE) {
            prompt = Lang.t("rack.partial", label);
        } else {
            prompt = Lang.t("rack.put", label);
            if (!use) return;
            rack.addStock(1);
            player.dropBox();
            sounds.play(Sounds.Sfx.BOX);
        }
    }

    private void useShelf(Fixture shelf, boolean use) {
        Product product = shelf.getProduct();
        String label = Lang.t("shelf.label", product.getTitle(), shelf.getStock(), Fixture.SHELF_CAPACITY);
        if (player.getCarrying() == product && shelf.getStock() < Fixture.SHELF_CAPACITY) {
            prompt = Lang.t("shelf.restock", label);
            if (!use) return;
            int moved = Math.min(Fixture.SHELF_CAPACITY - shelf.getStock(), player.getCarryCount());
            shelf.addStock(moved);
            player.unpack(moved);
            sounds.play(Sounds.Sfx.BOX);
        } else if (player.getCarrying() != null && player.getCarrying() != product) {
            prompt = Lang.t("shelf.wrong", label);
        } else if (shelf.getStock() == 0) {
            prompt = Lang.t("shelf.empty", label);
        } else {
            prompt = label;
        }
    }

    private void useCounter(Fixture counter, boolean use) {
        // пробивать можно только из-за прилавка: герой стоит под кассой и смотрит вверх на неё
        if (!isBehindCounter(counter)) {
            prompt = Lang.t("counter.behind");
            return;
        }
        Customer c = queue.isEmpty() ? null : queue.first();
        if (c == null || c.getState() != Customer.State.QUEUED) {
            // вещи героя (письмо, флешка, визитки) теперь в отдельном шкафчике справа от кассы — см. useLocker
            prompt = Lang.t("counter.nobody");
            return;
        }
        // человек из сюжета: вместо оплаты начинается его сцена
        if (c.getScene() != null) {
            prompt = Lang.t("counter.talk", c.getStoryName());
            if (use) {
                player.setDir(Walker.UP);
                player.setMoving(false);
                c.setDir(Walker.DOWN);
                prompt = "";
                sounds.play(Sounds.Sfx.TALK);
                story.talk(c);
            }
            return;
        }
        // особый гость не просто платит — с ним надо поговорить
        if (c.getVisitor() != null) {
            prompt = Lang.t("counter.talk", c.getVisitor().getName());
            if (use) startDialogue(c);
            return;
        }
        prompt = Lang.t("counter.ring", c.basketSize(), c.total());
        if (use) checkout(c);
    }

    // ---------------------------------------------------------------- talking to special guests

    private void startDialogue(Customer guest) {
        dialogue = new Dialogue(guest);
        player.setDir(Walker.UP);
        player.setMoving(false);
        guest.setDir(Walker.DOWN);
        prompt = "";
        sounds.play(Sounds.Sfx.TALK);
    }

    /** The cashier picks an answer: the guest replies, and what the answer brings happens. */
    public void choose(int index) {
        if (dialogue == null || dialogue.chosen != null) return;
        Visitor.Choice[] choices = dialogue.getVisitor().getChoices();
        if (index < 0 || index >= choices.length) return;
        dialogue.chosen = choices[index];
        if (dialogue.chosen.getEnergy() > 0) player.addEnergy(dialogue.chosen.getEnergy());
        sounds.play(Sounds.Sfx.TALK);
    }

    /** After the reply has been read: the guest pays (plus whatever the answer brought) and leaves. */
    public void closeDialogue() {
        if (dialogue == null || dialogue.chosen == null) return;
        Customer guest = dialogue.guest;
        int tip = dialogue.chosen.getTip();
        dialogue = null;
        ringUp(guest, tip);
    }

    /** The cashier is in the row right below the counter, within its width, and faces up at it. */
    private boolean isBehindCounter(Fixture counter) {
        int feetX = MathUtils.floor(player.getX() / T), feetY = MathUtils.floor((player.getY() + 3) / T);
        boolean below = feetY == counter.getTy() - 1;
        boolean underIt = feetX >= counter.getTx() && feetX < counter.getTx() + counter.getW();
        return below && underIt && player.getDir() == Walker.UP;
    }

    /** An ordinary customer pays: a tip if they didn't have to wait long. */
    private void checkout(Customer c) {
        int tip = c.getPatience() > c.getMaxPatience() * 0.6f ? 1 + c.total() / 5 : 0;
        ringUp(c, tip);
    }

    /** Takes the money for the basket plus the tip (a negative tip is money the cashier spent), and lets the customer go. */
    private void ringUp(Customer c, int tip) {
        int total = c.total(), sum = total + tip;
        money += sum;
        earned += sum;
        if (c.basketSize() > 0) served++;                 // кот ничего не покупает — он не покупатель
        if (tip > 0 && total > 0) say(c, Lang.t("money.tip", total, tip), GOOD);
        else if (sum > 0) say(c, Lang.t("money.plus", sum), GOOD);
        else if (sum < 0) say(c, Lang.t("money.minus", -sum), INFO);
        if (sum > 0) sounds.play(Sounds.Sfx.REGISTER);
        queue.removeValue(c, true);
        refreshQueue();
        leave(c);
    }

    // ---------------------------------------------------------------- the stocker

    /*
     * Грузчик работает по кругу: ищет работу → идёт к стеллажу → берёт коробку → несёт к полке → раскладывает → снова ищет.
     * Работа для него — полка, на которую влезает целая коробка (то есть пустая): тогда ничего не остаётся в руках.
     * Если герой успел заполнить полку раньше, остаток грузчик несёт на другую такую же полку или возвращает коробку на склад.
     */
    private void updateStocker(float delta) {
        Stocker s = stocker;
        if (s == null) return;
        boolean arrived = s.followPath(delta);
        // дошёл до двери, а цель в другой комнате — проходит в следующую комнату и идёт дальше
        if (arrived && s.getRoom() != s.getGoalRoom()) {
            Room.Door door = s.getRoom().doorTo(nextRoomOnWay(s.getRoom(), s.getGoalRoom()));
            s.setRoom(door.getTo());
            s.setPosition(tileX(door.getToTx()), tileY(door.getToTy()));
            walkOn(s);
            return;
        }
        switch (s.getState()) {
            case IDLE:
            case TO_REST:
                // пока отдыхает или идёт отдыхать — всё время поглядывает, не появилась ли работа
                if (findStockerJob(s)) break;
                if (s.getState() == Stocker.State.TO_REST && arrived) s.setState(Stocker.State.IDLE);
                else if (s.getState() == Stocker.State.IDLE && !atRest(s)) {
                    sendStocker(s, warehouse, STOCKER_REST_COL, ty(STOCKER_REST_ROW), Stocker.State.TO_REST);
                }
                break;
            case TO_RACK:
                if (arrived) startStockerWork(s, STOCKER_TAKE_TIME);
                break;
            case TO_SHELF:
                if (arrived) startStockerWork(s, STOCKER_UNPACK_TIME);
                break;
            case TO_FRONT:
                if (arrived) {
                    s.face(0, -1);                                  // лицом к входной двери, она внизу
                    s.setState(Stocker.State.WORKING);
                    s.startTimer(STOCKER_TAKE_TIME);
                }
                break;
            case WORKING:
                if (s.tickTimer(delta)) finishStockerWork(s);
                break;
        }
    }

    /** Looks for something to do; returns true and sends the stocker off if there is something. */
    private boolean findStockerJob(Stocker s) {
        Product carried = s.getCarrying();
        if (carried != null) {
            // в руках остаток — сначала пристроить его
            Fixture shelf = shelfWithRoom(carried, 1);
            if (shelf != null) {
                goToFixture(s, shelf, roomFor(carried), Stocker.State.TO_SHELF);
                return true;
            }
            Fixture rack = rackOf(carried);
            if (s.getCarryCount() == Product.BOX_SIZE && rack != null && rack.getStock() < Fixture.RACK_CAPACITY) {
                goToFixture(s, rack, warehouse, Stocker.State.TO_RACK);   // целая коробка — вернём на стеллаж
                return true;
            }
            return false;                                                   // неполная коробка: ждёт, пока на полке освободится место
        }
        // руки пустые. Машина у входа ждёт только два часа — сначала разгрузить её, полки подождут
        if (truckAtFront() && !cargo.isEmpty()) {
            s.setTarget(null);                                              // без цели-полки: значит, работа у входа
            sendStocker(s, mainRoom, MainRoom.DOOR_COL + 1, ty(MainRoom.DOOR_ROW), Stocker.State.TO_FRONT);
            return true;
        }
        // самая пустая полка, для которой на складе есть коробка
        Fixture best = null;
        for (Product product : Product.values()) {
            Fixture rack = rackOf(product);
            if (rack == null || rack.getStock() == 0) continue;
            Fixture shelf = shelfWithRoom(product, Product.BOX_SIZE);
            if (shelf != null && (best == null || shelf.getStock() < best.getStock())) best = shelf;
        }
        if (best == null) return false;
        goToFixture(s, rackOf(best.getProduct()), warehouse, Stocker.State.TO_RACK);
        return true;
    }

    private void startStockerWork(Stocker s, float time) {
        Fixture f = s.getTarget();
        s.face(f.px() + f.getW() * T / 2f - s.getX(), f.py() + T / 2f - s.getY());
        s.setState(Stocker.State.WORKING);
        s.startTimer(time);
    }

    /** The stocker has stood by the rack or shelf long enough: takes or leaves the box, or unpacks it. */
    private void finishStockerWork(Stocker s) {
        Fixture f = s.getTarget();
        s.setState(Stocker.State.IDLE);
        if (f == null) {
            // стоял у входа: берёт из машины коробку (если машина ещё не уехала) и сразу несёт её на полку или стеллаж
            if (truckAtFront() && !cargo.isEmpty() && s.getCarrying() == null) {
                s.takeBox(cargo.removeIndex(0));
                stockerSound();
                if (cargo.isEmpty()) {
                    truckHere = false;                                      // все коробки от входа унесли
                    say(s, Lang.t("truck.done"), GOOD);
                }
            }
            findStockerJob(s);
            return;
        }
        Product product = f.getProduct();
        if (f.getKind() == Fixture.Kind.RACK) {
            if (s.getCarrying() == product) {                                 // принёс целую коробку обратно
                f.addStock(1);
                s.dropBox();
                stockerSound();
            } else if (s.getCarrying() == null && f.getStock() > 0 && shelfWithRoom(product, 1) != null) {
                f.takeOne();
                s.takeBox(product);
                stockerSound();
            }
        } else if (s.getCarrying() == product) {
            int moved = Math.min(Fixture.SHELF_CAPACITY - f.getStock(), s.getCarryCount());
            f.addStock(moved);
            s.unpack(moved);
            if (moved > 0) stockerSound();
        }
        findStockerJob(s);              // сразу следующее дело: отнести взятую коробку, пристроить остаток или новая полка
    }

    /** The shelf of this product (if it is on sale) with the fewest items and room for at least {@code space} more. */
    private Fixture shelfWithRoom(Product product, int space) {
        if (!onSale(product)) return null;
        Fixture best = null;
        for (Fixture f : roomFor(product).getFixtures()) {
            if (f.getKind() != Fixture.Kind.SHELF || f.getProduct() != product) continue;
            if (Fixture.SHELF_CAPACITY - f.getStock() < space) continue;
            if (best == null || f.getStock() < best.getStock()) best = f;
        }
        return best;
    }

    private Fixture rackOf(Product product) {
        for (Fixture f : warehouse.getFixtures()) if (f.getKind() == Fixture.Kind.RACK && f.getProduct() == product) return f;
        return null;
    }

    private void goToFixture(Stocker s, Fixture f, Room room, Stocker.State state) {
        s.setTarget(f);
        sendStocker(s, room, f.getAccessX(), f.getAccessY(), state);
    }

    private void sendStocker(Stocker s, Room room, int tx, int ty, Stocker.State state) {
        s.setGoal(room, tx, ty);
        s.setState(state);
        walkOn(s);
    }

    /** Sets the path: straight to the goal in this room, or to the door that leads towards it. */
    private void walkOn(Stocker s) {
        Room here = s.getRoom(), goal = s.getGoalRoom();
        if (here == goal) {
            s.setPath(here.findPath(s.getX(), s.getY(), s.getGoalTx(), s.getGoalTy()));
        } else {
            Room.Door door = here.doorTo(nextRoomOnWay(here, goal));
            s.setPath(here.findPath(s.getX(), s.getY(), door.getTx(), door.getTy()));
        }
    }

    /** Every room has a door to the sales floor, so the way from the warehouse to the cold room goes through it. */
    private Room nextRoomOnWay(Room from, Room to) {
        return from.doorTo(to) != null ? to : mainRoom;
    }

    private boolean atRest(Stocker s) {
        return s.getRoom() == warehouse && MathUtils.floor(s.getX() / T) == STOCKER_REST_COL
            && MathUtils.floor(s.getY() / T) == ty(STOCKER_REST_ROW);
    }

    /** The box thump is heard only in the room the cashier is in. */
    private void stockerSound() {
        if (stocker.getRoom() == current) sounds.play(Sounds.Sfx.BOX);
    }

    private void hireStocker() {
        stocker = new Stocker(art.helper, warehouse, tileX(STOCKER_REST_COL), tileY(ty(STOCKER_REST_ROW)));
        for (Upgrade u : warehouse.upgrades) if (u.getKind() == Upgrade.Kind.HELPER) {
            warehouse.upgrades.removeValue(u, true);    // наняли — квадратик пропадает
            break;
        }
    }

    /** A new night: the stocker starts again at the warehouse; a whole box left in their hands goes back on its rack. */
    private void resetStocker() {
        if (stocker == null) return;
        Product carried = stocker.getCarrying();
        Fixture rack = carried != null ? rackOf(carried) : null;
        if (rack != null && stocker.getCarryCount() == Product.BOX_SIZE && rack.getStock() < Fixture.RACK_CAPACITY) rack.addStock(1);
        stocker = new Stocker(art.helper, warehouse, tileX(STOCKER_REST_COL), tileY(ty(STOCKER_REST_ROW)));
    }

    // ---------------------------------------------------------------- mess on the floor

    /** A customer drops what they picked: it breaks and leaves a mess on their tile. */
    private void spill(Customer c) {
        int tx = MathUtils.floor(c.getX() / T), ty = MathUtils.floor((c.getY() + 3) / T);
        for (Spill s : spills) if (s.room == c.getRoom() && s.tx == tx && s.ty == ty) return;
        spills.add(new Spill(c.getRoom(), tx, ty));
        say(c, Lang.t("spill.oops"), BAD);
        sounds.play(Sounds.Sfx.SPLASH);
    }

    /** The mess under the cashier's feet or right in front of them can be cleaned up; returns false if there is none. */
    private boolean cleanSpill(boolean use) {
        int feetX = MathUtils.floor(player.getX() / T), feetY = MathUtils.floor((player.getY() + 3) / T);
        int frontX = feetX, frontY = feetY;
        switch (player.getDir()) {
            case Walker.DOWN: frontY--; break;
            case Walker.UP: frontY++; break;
            case Walker.LEFT: frontX--; break;
            default: frontX++; break;
        }
        for (int i = 0; i < spills.size; i++) {
            Spill s = spills.get(i);
            if (s.room != current) continue;
            if ((s.tx == feetX && s.ty == feetY) || (s.tx == frontX && s.ty == frontY)) {
                // вытереть можно только шваброй — она стоит в ведре в подсобке
                if (!player.hasMop()) {
                    prompt = "Лужа. Нужна швабра — она в подсобке";
                    return true;
                }
                prompt = Lang.t("spill.prompt");
                if (use) {
                    spills.removeIndex(i);
                    say(player, Lang.t("spill.clean"), GOOD);
                    sounds.play(Sounds.Sfx.CLEAN);
                    if (s.story && story != null) story.storySpillCleaned();
                }
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- customers

    private void spawnCustomer() {
        // в сюжете постоянные гости приходят по расписанию, а не случайно
        Visitor visitor = story == null && MathUtils.randomBoolean(VISITOR_CHANCE) ? pickVisitor() : null;
        if (visitor != null) {
            spawnVisitor(visitor);
            return;
        }
        Customer c = new Customer(art.customers.random(), mainRoom, tileX(DOOR_COL), tileY(ty(DOOR_ROW)));
        Array<Product> shoppingList = new Array<>();
        for (Product product : Product.values()) if (onSale(product)) shoppingList.add(product);
        shoppingList.shuffle();
        shoppingList.truncate(MathUtils.random(1, 3));
        c.addWishes(shoppingList);
        customers.add(c);
        nextStep(c);
    }

    /** A special guest who hasn't been here tonight and whose product is on sale, or null if nobody fits. */
    private Visitor pickVisitor() {
        Array<Visitor> candidates = new Array<>();
        for (Visitor v : Visitor.values()) {
            if (metTonight.contains(v, true)) continue;
            if (v.getWants() != null && !onSale(v.getWants())) continue;
            candidates.add(v);
        }
        return candidates.isEmpty() ? null : candidates.random();
    }

    private void spawnVisitor(Visitor visitor) {
        Customer c = new Customer(framesFor(visitor), mainRoom, tileX(DOOR_COL), tileY(ty(DOOR_ROW)));
        c.setVisitor(visitor);
        Array<Product> shoppingList = new Array<>();
        if (visitor.getWants() != null) {
            shoppingList.add(visitor.getWants());
        } else if (visitor.buysSomething()) {
            // берёт одну любую вещь из того, что есть в продаже
            for (Product product : Product.values()) if (onSale(product)) shoppingList.add(product);
            shoppingList.shuffle();
            shoppingList.truncate(1);
        }
        c.addWishes(shoppingList);
        customers.add(c);
        metTonight.add(visitor);
        nextStep(c);
    }

    // ---------------------------------------------------------------- what the story asks the shop to do

    /** A regular (Hobbs, Rita, Sam) comes in with their ordinary talk from the normal game. */
    public void spawnRegular(Visitor visitor) {
        if (visitor.getWants() != null && !onSale(visitor.getWants())) return;
        spawnVisitor(visitor);
    }

    /**
     * A person of the story walks in. They take {@code wish} if it is on sale (Hobbs and his pumpkin) and come
     * to the register; there their scene starts. They never lose patience.
     */
    public Customer spawnStoryGuest(TextureRegion[][] look, String name, Scene scene, int pay, Product wish) {
        Customer c = new Customer(look, mainRoom, tileX(DOOR_COL), tileY(ty(DOOR_ROW)));
        c.setStory(name, scene, pay);
        Array<Product> shoppingList = new Array<>();
        if (wish != null && onSale(wish)) shoppingList.add(wish);
        c.addWishes(shoppingList);
        customers.add(c);
        nextStep(c);
        return c;
    }

    /** The scene with a story guest is over: they pay for what they took and leave. */
    public void guestDone(Customer c, int pay) {
        if (!customers.contains(c, true)) return;
        if (c == guide) return;                         // владелец ещё не всё показал — не уходит
        ringUp(c, pay);
    }

    /** The puddle on the warehouse floor on night 6 of the story: behind it is the old video recorder. */
    public void addStorySpill() {
        spills.add(new Spill(warehouse, 13, ty(5), true));
    }

    /** The bell over the door rings. */
    public void ringBell() {
        sounds.play(Sounds.Sfx.BELL);
    }

    /** The cashier freezes for a moment and can't move. */
    public void freezePlayer(float seconds) {
        frozen = seconds;
    }

    /** Words over the cashier's head. */
    public void sayHero(String text) {
        say(player, text, INFO);
    }

    public void addMoney(int amount) {
        money += amount;
        say(player, Lang.t("money.plus", amount), GOOD);
        sounds.play(Sounds.Sfx.REGISTER);
    }

    /** Pays from the till; false if there isn't enough. */
    public boolean spend(int amount) {
        if (money < amount) return false;
        money -= amount;
        return true;
    }

    /** The story has reached its end: the game goes back to the main menu. */
    public void finishStory() {
        phase = Phase.FINISHED;
    }

    private TextureRegion[][] framesFor(Visitor visitor) {
        switch (visitor) {
            case GRANDPA: return art.grandpa;
            case TAXI_DRIVER: return art.taxiDriver;
            case NURSE: return art.nurse;
            default: return art.cat;
        }
    }

    private void updateCustomer(Customer c, float delta) {
        boolean arrived = c.followPath(delta);
        // дошёл до прохода — переходит в другую комнату и идёт дальше, это ещё не конец пути
        if (arrived && c.isCrossing()) {
            crossPassage(c);
            arrived = false;
        }
        switch (c.getState()) {
            case TO_SHELF:
                if (arrived) {
                    Fixture shelf = c.getTargetShelf();
                    c.face(shelf.px() + shelf.getW() * T / 2f - c.getX(), shelf.py() + T / 2f - c.getY());
                    c.setState(Customer.State.PICKING);
                    c.startTimer(Customer.PICK_TIME);
                }
                break;
            case PICKING:
                if (c.tickTimer(delta)) pickItem(c);
                break;
            case TO_QUEUE:
            case QUEUED:
                if (arrived && c.getState() == Customer.State.TO_QUEUE) {
                    c.setState(Customer.State.QUEUED);
                    c.setDir(QUEUE_FACING);
                    // подошёл к кассе — тихий «дзынь» звонка на прилавке. Только один раз: когда очередь
                    // сдвигается, люди снова «подходят» к своему месту, и без этого звенело бы на каждом шаге
                    if (!c.hasRung()) {
                        c.markRung();
                        sounds.play(Sounds.Sfx.DESK);
                    }
                }
                // владелец не ждёт, пока кассир подойдёт: дошёл до кассы — сам начинает разговор
                if (c.isAutoTalk() && c.getState() == Customer.State.QUEUED && queue.size > 0 && queue.first() == c
                        && story != null && !story.isBusy()) {
                    c.setAutoTalk(false);
                    sounds.play(Sounds.Sfx.TALK);
                    story.talk(c);
                }
                // беспорядок раздражает: каждое пятно на полу — очередь злится на четверть быстрее.
                // гости (Хоббс, Рита, Сэм, кот) не уходят: они ждут, пока кассир подойдёт
                if (!c.isGuest() && c.losePatience(delta * (1 + SPILL_IMPATIENCE * spills.size))) {
                    lost++;
                    say(c, Lang.t("customer.tooSlow"), BAD);
                    queue.removeValue(c, true);
                    refreshQueue();
                    leave(c);
                }
                break;
            case LEAVING:
                if (arrived) c.markDone();
                break;
        }
    }

    private void pickItem(Customer c) {
        Product product = c.wish();
        Fixture shelf = c.getTargetShelf();
        if (shelf.takeOne()) {
            // иногда покупатель роняет товар: он разбивается, на полу остаётся пятно
            if (spills.size < MAX_SPILLS && MathUtils.randomBoolean(SPILL_CHANCE)) spill(c);
            else c.addToBasket(product);
        } else {
            say(c, Lang.t("customer.soldOut", product.getTitle()), BAD);
        }
        c.nextWish();
        nextStep(c);
    }

    /** Sends a customer to the next shelf on their list, or to the register, or home. */
    private void nextStep(Customer c) {
        if (c.hasWishesLeft()) {
            Room room = roomFor(c.wish());
            Fixture shelf = room.shelfFor(c.wish());
            c.setTargetShelf(shelf);
            route(c, room, shelf.getAccessX(), shelf.getAccessY());
            c.setState(Customer.State.TO_SHELF);
        } else if (c.basketSize() == 0 && !c.isGuest()) {
            lost++;
            say(c, Lang.t("customer.sad"), BAD);
            leave(c);
        } else {
            queue.add(c);
            c.resetPatience();
            refreshQueue();
        }
    }

    /** Sends everyone in the queue to their slot; called whenever the queue changes. */
    private void refreshQueue() {
        for (int i = 0; i < queue.size; i++) {
            Customer c = queue.get(i);
            int[] slot = QUEUE[Math.min(i, QUEUE.length - 1)];      // лишние стоят в последней клетке
            route(c, mainRoom, slot[0], ty(slot[1]));
            c.setState(Customer.State.TO_QUEUE);
        }
    }

    private void leave(Customer c) {
        c.setState(Customer.State.LEAVING);
        route(c, mainRoom, DOOR_COL, ty(DOOR_ROW));
    }

    /**
     * Sends a customer to a tile in any room. If it is in another room, they first walk to the door leading there
     * and remember the rest of the trip; {@link #crossPassage} continues it on the other side.
     * Customers only go between rooms with a door straight between them (the sales floor and the cold room).
     */
    private void route(Customer c, Room room, int tx, int ty) {
        Room here = c.getRoom();
        if (here == room) {
            c.stopCrossing();
            c.setPath(room.findPath(c.getX(), c.getY(), tx, ty));
        } else {
            Room.Door door = here.doorTo(room);
            c.planCrossing(room, tx, ty);
            c.setPath(here.findPath(c.getX(), c.getY(), door.getTx(), door.getTy()));
        }
    }

    /** The customer reached the door: they appear just inside the next room and walk on to where they were going. */
    private void crossPassage(Customer c) {
        Room.Door door = c.getRoom().doorTo(c.getNextRoom());
        c.setRoom(door.getTo());
        c.setPosition(tileX(door.getToTx()), tileY(door.getToTy()));
        c.stopCrossing();
        c.setPath(door.getTo().findPath(c.getX(), c.getY(), c.getNextTx(), c.getNextTy()));
    }

    private void say(Walker w, String text, Color color) {
        Room room = w instanceof Customer ? ((Customer) w).getRoom() : current;
        floaters.add(new Floater(text, color, room, w.getX(), w.getY() + 24));
    }

    //проверяет стоит ли герой на улучшалке
     private boolean isPlayerOnUpgrade(Upgrade upgrade){

         float x = player.getX(), y = player.getY() + 3;

         //смотрим что перед героем и возвращаем
         int tx = MathUtils.floor(x / T), ty = MathUtils.floor(y / T);
         if (tx < 0 || ty < 0 || tx >= COLS || ty >= ROWS) return false;
         if(upgrade.getTx() == tx && upgrade.getTy() == ty){
             prompt = upgradePrompt(upgrade);
             return true;
         }
        return false;
     }

    private void addUpgrade(Upgrade upgrade) {
        if(upgrade.getKind() == Upgrade.Kind.SHELF){
            addShelf(upgrade);
        } else if (upgrade.getKind() == Upgrade.Kind.COLD_ROOM) {
            openColdRoom(upgrade);
        } else if (upgrade.getKind() == Upgrade.Kind.FRIDGE) {
            addFridge(upgrade);
        } else if (upgrade.getKind() == Upgrade.Kind.ORDER) {
            orderBox(upgrade);
        } else if (upgrade.getKind() == Upgrade.Kind.HELPER) {
            if (pay(upgrade)) {
                hireStocker();
                say(player, Lang.t("helper.hired", HELPER_WAGE), GOOD);
            }
        }

        mainRoom.findAccessTiles();

    }

    /** The text at the bottom of the screen while the cashier stands on an upgrade. */
    private String upgradePrompt(Upgrade upgrade) {
        switch (upgrade.getKind()) {
            case SHELF: return Lang.t("upgrade.shelf", upgrade.getProduct().getTitle(), shelfCount(upgrade.getProduct()) - 1,
                mainRoom.extraShelfSlots(upgrade.getProduct()).length, upgrade.getPrice());
            case COLD_ROOM: return Lang.t("upgrade.coldRoom", upgrade.getPrice());
            case HELPER: return Lang.t("upgrade.helper", upgrade.getPrice(), HELPER_WAGE);
            case FRIDGE: return Lang.t("upgrade.fridge", upgrade.getProduct().getTitle(), upgrade.getPrice());
            case ORDER: return Lang.t("upgrade.order", upgrade.getProduct().getTitle(), upgrade.getPrice(), order.size, TRUCK_CAPACITY);
            default: return Lang.t("upgrade.other");
        }
    }

    /** Takes the price of an upgrade; returns false (and says so) if there isn't enough money. */
    private boolean pay(Upgrade upgrade) {
        int price = upgrade.getPrice();
        if (money < price) {
            say(player, Lang.t("money.short"), BAD);
            return false;
        }
        money -= price;
        say(player, Lang.t("money.minus", price), INFO);
        sounds.play(Sounds.Sfx.BUY);
        return true;
    }

    private void openColdRoom(Upgrade upgrade) {
        if (!pay(upgrade)) return;
        unlockColdRoom();
        say(player, Lang.t("coldRoom.open"), GOOD);
    }

    /** Opens the cold room for good: when bought, and when a saved game where it was bought is loaded. */
    private void unlockColdRoom() {
        for (Upgrade u : mainRoom.upgrades) if (u.getKind() == Upgrade.Kind.COLD_ROOM) {
            mainRoom.upgrades.removeValue(u, true);     // купили — квадратик пропадает
            break;
        }
        mainRoom.openPassage();                         // C -> P: дверь открылась, через неё можно ходить
        coldRoomOpen = true;
        refreshOrderSpots();                            // молоко и сыр теперь можно заказывать
    }

    private void addFridge(Upgrade upgrade) {
        if (!pay(upgrade)) return;
        coldRoom.upgrades.removeValue(upgrade, true);
        // холодильник встаёт прямо за квадратиком: на ряд выше (row - 1), квадратик посередине (tx - 1 .. tx + 1)
        int spotRow = ty(upgrade.getTy());
        coldRoom.fridge(upgrade.getProduct(), upgrade.getTx() - 1, spotRow - 1, 0);
        coldRoom.findAccessTiles();
        refreshOrderSpots();                            // новый товар (мороженое) — появляется и его доставка
        say(player, Lang.t("fridge.new"), GOOD);
    }

    // ---------------------------------------------------------------- extra shelves in the sales floor

    /** How many shelves of this product stand in the sales floor, the first one included. */
    private int shelfCount(Product product) {
        int count = 0;
        for (Fixture f : mainRoom.getFixtures()) {
            if (f.getKind() == Fixture.Kind.SHELF && f.getProduct() == product) count++;
        }
        return count;
    }

    /** Buys the next (empty) extra shelf for the upgrade's product; after the last one the spot disappears. */
    private void addShelf(Upgrade upgrade) {
        Product product = upgrade.getProduct();
        int[][] slots = mainRoom.extraShelfSlots(product);
        // сколько уже куплено считаем прямо по полкам на карте: первая полка стоит с самого начала
        int bought = shelfCount(product) - 1;
        if (bought >= slots.length) return;

        int col = slots[bought][0], row = slots[bought][1];
        // проверяем место до оплаты: вдруг там уже что-то стоит
        for (int tx = col; tx < col + 3; tx++) {
            if (!mainRoom.walkable(tx, ty(row))) {
                say(player, Lang.t("shelf.noRoom"), BAD);
                return;
            }
        }
        if (!pay(upgrade)) return;

        placeShelf(product);
        say(player, Lang.t("shelf.new", bought + 1, slots.length), GOOD);
    }

    /** Puts the next (empty) extra shelf of a product in its row; after the last one its upgrade square disappears. */
    private void placeShelf(Product product) {
        int[][] slots = mainRoom.extraShelfSlots(product);
        int bought = shelfCount(product) - 1;
        if (bought >= slots.length) return;
        mainRoom.shelf(product, slots[bought][0], slots[bought][1], 0);   // новая полка пустая — её нужно заполнить
        mainRoom.findAccessTiles();
        // купили последнюю — квадратик пропадает (он стоит на складе, а полка — в зале)
        if (bought + 1 == slots.length) {
            for (Upgrade u : warehouse.upgrades) if (u.getKind() == Upgrade.Kind.SHELF && u.getProduct() == product) {
                warehouse.upgrades.removeValue(u, true);
                break;
            }
        }
    }

    // ---------------------------------------------------------------- saving and loading

    /*
     * Игра сохраняется в начале каждой ночи: деньги, номер ночи, что куплено, сколько товара на полках и стеллажах,
     * и что везёт сегодняшняя машина. Preferences — это маленький файл «ключ = значение»: на компьютере он лежит
     * в домашней папке, на телефоне — в памяти приложения. Покупателей посреди ночи не сохраняем: ночь начнётся заново.
     */

    /** Writes the state of the shop at the start of the night. */
    public void saveGame() {
        save.putInteger("night", night);
        save.putInteger("money", money);
        save.putBoolean("coldRoom", coldRoomOpen);
        save.putBoolean("helper", stocker != null);
        save.putString("cargo", productNames(cargo));
        save.putString("incoming", productNames(incoming));
        save.putString("extraShelves", productNames(extraShelves()));
        save.putString("mainStock", stocks(mainRoom, Fixture.Kind.SHELF));
        save.putString("coldStock", stocks(coldRoom, Fixture.Kind.SHELF));
        save.putString("racks", stocks(warehouse, Fixture.Kind.RACK));
        if (story != null) story.save(save);
        save.flush();
    }

    /** Puts everything back as it was saved, ready to start that night. */
    public void loadGame() {
        night = save.getInteger("night", 1);
        money = save.getInteger("money", money);
        if (save.getBoolean("coldRoom", false)) unlockColdRoom();
        if (save.getBoolean("helper", false)) hireStocker();
        // докупленные полки ставим в том же порядке, в каком их покупали — тогда и запасы ложатся на свои места
        for (Product product : products(save.getString("extraShelves", ""))) placeShelf(product);
        setStocks(mainRoom, Fixture.Kind.SHELF, save.getString("mainStock", ""));
        setStocks(coldRoom, Fixture.Kind.SHELF, save.getString("coldStock", ""));
        setStocks(warehouse, Fixture.Kind.RACK, save.getString("racks", ""));
        cargo.clear();
        incoming.clear();
        // старые сохранения: раньше в "cargo" лежало то, что машина везёт, а "incoming" не было
        if (save.contains("incoming")) {
            cargo.addAll(products(save.getString("cargo", "")));
            incoming.addAll(products(save.getString("incoming", "")));
        } else {
            incoming.addAll(products(save.getString("cargo", "")));
        }
        truckHere = !cargo.isEmpty();
        if (story != null) story.load(save);
    }

    /** Whether there is a saved game to continue. */
    public static boolean hasSave(Preferences save) {
        return save.contains("night");
    }

    /** The extra shelves of the sales floor, in the order they were bought (the first shelf of each product is not one). */
    private Array<Product> extraShelves() {
        Array<Product> seen = new Array<>(), extras = new Array<>();
        for (Fixture f : mainRoom.getFixtures()) {
            if (f.getKind() != Fixture.Kind.SHELF) continue;
            if (seen.contains(f.getProduct(), true)) extras.add(f.getProduct());
            else seen.add(f.getProduct());
        }
        return extras;
    }

    /** "4,0,6" — how much each fixture of that kind holds, in the order they stand in the room. */
    private static String stocks(Room room, Fixture.Kind kind) {
        StringBuilder text = new StringBuilder();
        for (Fixture f : room.getFixtures()) {
            if (f.getKind() != kind) continue;
            if (text.length() > 0) text.append(',');
            text.append(f.getStock());
        }
        return text.toString();
    }

    private static void setStocks(Room room, Fixture.Kind kind, String text) {
        if (text.isEmpty()) return;
        String[] values = text.split(",");
        int i = 0;
        for (Fixture f : room.getFixtures()) {
            if (f.getKind() != kind || i >= values.length) continue;
            f.setStock(Integer.parseInt(values[i++]));
        }
    }

    /** "CARROT,MILK" — products by their enum names. */
    private static String productNames(Array<Product> products) {
        StringBuilder text = new StringBuilder();
        for (Product product : products) {
            if (text.length() > 0) text.append(',');
            text.append(product.name());
        }
        return text.toString();
    }

    private static Array<Product> products(String text) {
        Array<Product> products = new Array<>();
        if (text.isEmpty()) return products;
        for (String name : text.split(",")) products.add(Product.valueOf(name));
        return products;
    }

}
