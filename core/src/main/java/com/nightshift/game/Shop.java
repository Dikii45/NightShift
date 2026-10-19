package com.nightshift.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import static com.nightshift.game.MainRoom.*;
import static com.nightshift.game.Room.*;

/** The rules of a night shift: the cashier, the customers, the money and the rooms they move between. */
public class Shop {
    public static final int SHIFT_START_HOUR = 22, SHIFT_HOURS = 8;   //смена
    private static final float SECONDS_PER_HOUR = 25f;        // 1-час 25 минут
    private static final int MAX_CUSTOMERS = 6;        // более 6 покупателей одновременно
    //машина с товаром: приезжает в 02:00 и ждёт полчаса. clock считает часы от начала смены (22:00), поэтому 02:00 — это 4
    private static final float TRUCK_ARRIVES = (24 + 2 - SHIFT_START_HOUR) % 24, TRUCK_WAIT = 0.5f;
    public static final int TRUCK_CAPACITY = 6;        // сколько коробок помещается в машину
    private static final int COFFEE_PRICE = 3;         // чашка кофе
    private static final float YAWN_EVERY = 4f;        // как часто сонный герой зевает (секунды)

    // Золотой цвет — для заработанных денег, красный — для плохих новостей, белый — для информации.
    public static final Color GOOD = Color.valueOf("f5d76e"), BAD = Color.valueOf("ff7b6b"), INFO = Color.WHITE;



    //3 фазы игры, заставка, идет смена, итоги ночи
    public enum Phase { TITLE, SHIFT, SUMMARY }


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

    private final Art art;                                          //картинка
    private final MainRoom mainRoom;                                 //торговый зал (покупатели ходят только тут)
    private final ColdRoom coldRoom;                                 //холодильный отдел
    private final Warehouse warehouse;                               //склад (сюда ходит только герой)
    private Room current;                                            //комната, где сейчас герой
    private boolean coldRoomOpen;                                    //куплена ли холодильная комната
    private final Array<Product> cargo = new Array<>();              //коробки в машине этой ночи
    private final Array<Product> order = new Array<>();              //заказ: эти коробки привезут следующей ночью
    private boolean truckHere;                                       //машина стоит у ворот склада
    private final Player player;                                     //главный герой
    private final Array<Customer> customers = new Array<>();         //покупатели
    private final Array<Customer> queue = new Array<>();            //очередь
    private final Array<Floater> floaters = new Array<>();           //надписи

    //начнем с заставки)
    private Phase phase = Phase.TITLE;
    private float clock;
    private int night = 1, money = 30, served, lost, earned;

    //промт внизу
    private String prompt = "";
    private float spawnTimer = 2f;      //каждые 2 секунды покупатель
    private float yawnTimer;            //до следующего зевка сонного героя

    public Shop(Art art) {
        this.art = art;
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

    /** The boxes still in tonight's truck, the next one to unload first. */
    public Array<Product> getCargo() {
        return cargo;
    }

    /** How many boxes are ordered for the next night. */
    public int getOrderSize() {
        return order.size;
    }

    /** Game minutes until the truck drives away. */
    public int truckMinutesLeft() {
        return (int) Math.ceil((TRUCK_ARRIVES + TRUCK_WAIT - clock) * 60);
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
        Room room = roomFor(product);
        if (room == coldRoom && !coldRoomOpen) return false;
        return room.shelfFor(product) != null;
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

        //что делаем во время паузы
        boolean confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (phase == Phase.TITLE) {
            if (confirm) phase = Phase.SHIFT;
            return;
        }
        if (phase == Phase.SUMMARY) {
            if (confirm) startNextNight();
            return;
        }

        clock += delta / SECONDS_PER_HOUR;
        updateTruck();
        updateEnergy(delta);
        //перемещение героя
        updatePlayer(delta);

        //отслеживаем время до окончания смены
        if (clock < SHIFT_HOURS && customers.size < MAX_CUSTOMERS) {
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
        if (clock >= SHIFT_HOURS && customers.isEmpty()) phase = Phase.SUMMARY;
    }

    private void startNextNight() {
        night++;
        clock = 0;
        served = lost = earned = 0;
        spawnTimer = 2f;
        floaters.clear();
        prompt = "";
        //вчерашний заказ грузят в машину, новый заказ начинается с нуля
        cargo.clear();
        cargo.addAll(order);
        order.clear();
        truckHere = false;
        player.restoreEnergy();             // за день герой выспался
        phase = Phase.SHIFT;
    }

    // ---------------------------------------------------------------- energy and coffee

    /** The cashier gets tired as the night goes on; when sleepy, they mumble now and then. */
    private void updateEnergy(float delta) {
        player.tire(delta);
        if (!player.isSleepy()) {
            yawnTimer = 0;
            return;
        }
        yawnTimer -= delta;
        if (yawnTimer <= 0) {
            say(player, player.getEnergy() == 0 ? "Zzz... need coffee" : "*yawn*", BAD);
            yawnTimer = YAWN_EVERY;
        }
    }

    /** Facing the coffee machine: a cup costs money and wakes the cashier up completely. */
    private void useCoffee(boolean use) {
        int energy = Math.round(player.energyShare() * 100);
        if (player.getEnergy() >= Player.MAX_ENERGY) {
            prompt = "Coffee machine - you are wide awake";
            return;
        }
        prompt = "[E] Coffee - $" + COFFEE_PRICE + " (energy " + energy + "%)";
        if (!use) return;
        if (money < COFFEE_PRICE) {
            say(player, "Not enough money", BAD);
            return;
        }
        money -= COFFEE_PRICE;
        player.restoreEnergy();
        say(player, "-$" + COFFEE_PRICE + " Ahh, coffee!", GOOD);
    }

    // ---------------------------------------------------------------- the night truck

    /** The truck comes at 02:00 if something was ordered, and drives away after half an hour, unloaded or not. */
    private void updateTruck() {
        if (!truckHere && !cargo.isEmpty() && clock >= TRUCK_ARRIVES && clock < TRUCK_ARRIVES + TRUCK_WAIT) {
            truckHere = true;
            say(player, "The truck is here!", GOOD);
        }
        if (truckHere && clock >= TRUCK_ARRIVES + TRUCK_WAIT) {
            // не успели — машина уезжает вместе с оставшимися коробками, деньги за них пропали
            say(player, "The truck left with " + cargo.size + (cargo.size == 1 ? " box" : " boxes"), BAD);
            cargo.clear();
            truckHere = false;
        }
    }

    /** Facing the gate: takes the next box out of the truck. */
    private void useDock(boolean use) {
        if (!truckHere) {
            if (!cargo.isEmpty() && clock < TRUCK_ARRIVES) prompt = "A truck with " + cargo.size + " boxes comes at 02:00";
            else prompt = "No truck tonight - order a delivery on the truck squares";
            return;
        }
        if (player.getCarrying() != null) {
            prompt = "Your hands are full - put the box on its rack";
            return;
        }
        prompt = "[E] Unload a box of " + cargo.first().getTitle() + " (" + cargo.size + " left)";
        if (!use) return;
        player.takeBox(cargo.removeIndex(0));
        if (cargo.isEmpty()) {
            truckHere = false;              // всё разгрузили — машина уезжает довольная
            say(player, "Truck unloaded!", GOOD);
        }
    }

    /**
     * Shows a delivery square for every product the shop can sell. Ordering what has no shelf would be money thrown
     * away, so milk and cheese appear once the cold room opens, and ice cream once its fridge is bought.
     * Call again whenever something new goes on sale.
     */
    private void refreshOrderSpots() {
        for (Product product : Product.values()) if (onSale(product)) warehouse.addOrderSpot(product);
    }

    /** A box ordered tonight comes with tomorrow's truck. It is paid now. */
    private void orderBox(Upgrade upgrade) {
        if (order.size >= TRUCK_CAPACITY) {
            say(player, "The truck is full", BAD);
            return;
        }
        if (!pay(upgrade)) return;
        order.add(upgrade.getProduct());
        say(player, "Ordered (" + order.size + "/" + TRUCK_CAPACITY + ")", GOOD);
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
        return delay * Math.max(0.6f, 1f - 0.08f * (night - 1));
    }

    // ---------------------------------------------------------------- the cashier

    private void updatePlayer(float delta) {

        float vx = 0, vy = 0;
        if (pressed(Input.Keys.A, Input.Keys.LEFT)) vx -= 1;
        if (pressed(Input.Keys.D, Input.Keys.RIGHT)) vx += 1;
        if (pressed(Input.Keys.W, Input.Keys.UP)) vy += 1;
        if (pressed(Input.Keys.S, Input.Keys.DOWN)) vy -= 1;

        //поправка на диагональ
        if (vx != 0 && vy != 0) {
            vx *= 0.7071f;
            vy *= 0.7071f;
        }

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

        if (Gdx.input.isKeyJustPressed(Input.Keys.Q) && player.getCarrying() != null) {
            say(player, "Box dropped", BAD);
            player.dropBox();
        }

        //взаимодействие: сначала улучшалка под ногами, если её нет — мебель перед героем
        boolean use = Gdx.input.isKeyJustPressed(Input.Keys.E) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (!interactUpgrade(use)) interact(use);


    }

    private static boolean pressed(int key, int alternative) {
        return Gdx.input.isKeyPressed(key) || Gdx.input.isKeyPressed(alternative);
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

    // берем вещи в руки
    private void interact(boolean use) {
        prompt = "";
        Fixture f = facedFixture();
        if (f == null) return;
        switch (f.getKind()) {
            case RACK: useRack(f, use); break;
            case DOCK: useDock(use); break;
            case COFFEE: useCoffee(use); break;
            case SHELF: useShelf(f, use); break;
            case COUNTER: useCounter(f, use); break;
            default: break;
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
        String label = product.getTitle() + " boxes " + rack.getStock() + "/" + Fixture.RACK_CAPACITY;
        if (player.getCarrying() == null) {
            if (rack.getStock() == 0) {
                prompt = label + " - empty, order more";
                return;
            }
            prompt = "[E] Take a box - " + label;
            if (!use) return;
            rack.takeOne();
            player.takeBox(product);
        } else if (player.getCarrying() != product) {
            prompt = label + " - wrong box";
        } else if (rack.getStock() >= Fixture.RACK_CAPACITY) {
            prompt = label + " - the rack is full";
        } else if (player.getCarryCount() < Product.BOX_SIZE) {
            prompt = label + " - only full boxes go on the rack";
        } else {
            prompt = "[E] Put the box away - " + label;
            if (!use) return;
            rack.addStock(1);
            player.dropBox();
        }
    }

    private void useShelf(Fixture shelf, boolean use) {
        Product product = shelf.getProduct();
        String label = product.getTitle() + " " + shelf.getStock() + "/" + Fixture.SHELF_CAPACITY;
        if (player.getCarrying() == product && shelf.getStock() < Fixture.SHELF_CAPACITY) {
            prompt = "[E] Restock " + label;
            if (!use) return;
            int moved = Math.min(Fixture.SHELF_CAPACITY - shelf.getStock(), player.getCarryCount());
            shelf.addStock(moved);
            player.unpack(moved);
        } else if (player.getCarrying() != null && player.getCarrying() != product) {
            prompt = label + " - wrong box";
        } else if (shelf.getStock() == 0) {
            prompt = label + " - empty! Bring a box from the warehouse";
        } else {
            prompt = label;
        }
    }

    private void useCounter(Fixture counter, boolean use) {
        // пробивать можно только из-за прилавка: герой стоит под кассой и смотрит вверх на неё
        if (!isBehindCounter(counter)) {
            prompt = "Go behind the counter to ring up";
            return;
        }
        Customer c = queue.isEmpty() ? null : queue.first();
        if (c == null || c.getState() != Customer.State.QUEUED) {
            prompt = "Nobody at the register";
            return;
        }
        prompt = "[E] Ring up " + c.basketSize() + (c.basketSize() == 1 ? " item" : " items") + " - $" + c.total();
        if (use) checkout(c);
    }

    /** The cashier is in the row right below the counter, within its width, and faces up at it. */
    private boolean isBehindCounter(Fixture counter) {
        int feetX = MathUtils.floor(player.getX() / T), feetY = MathUtils.floor((player.getY() + 3) / T);
        boolean below = feetY == counter.getTy() - 1;
        boolean underIt = feetX >= counter.getTx() && feetX < counter.getTx() + counter.getW();
        return below && underIt && player.getDir() == Walker.UP;
    }

    private void checkout(Customer c) {
        int total = c.total();
        int tip = c.getPatience() > Customer.PATIENCE * 0.6f ? 1 + total / 5 : 0;
        money += total + tip;
        earned += total + tip;
        served++;
        say(c, tip > 0 ? "+$" + total + " (tip $" + tip + ")" : "+$" + total, GOOD);
        queue.removeValue(c, true);
        refreshQueue();
        leave(c);
    }

    // ---------------------------------------------------------------- customers

    private void spawnCustomer() {
        Customer c = new Customer(art.customers.random(), mainRoom, tileX(DOOR_COL), tileY(ty(DOOR_ROW)));
        Array<Product> shoppingList = new Array<>();
        for (Product product : Product.values()) if (onSale(product)) shoppingList.add(product);
        shoppingList.shuffle();
        shoppingList.truncate(MathUtils.random(1, 3));
        c.addWishes(shoppingList);
        customers.add(c);
        nextStep(c);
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
                }
                if (c.losePatience(delta)) {
                    lost++;
                    say(c, "Too slow!", BAD);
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
            c.addToBasket(product);
        } else {
            say(c, "No " + product.getTitle().toLowerCase() + "?", BAD);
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
        } else if (c.basketSize() == 0) {
            lost++;
            say(c, ":(", BAD);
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
        }

        mainRoom.findAccessTiles();

    }

    /** The text at the bottom of the screen while the cashier stands on an upgrade. */
    private String upgradePrompt(Upgrade upgrade) {
        switch (upgrade.getKind()) {
            case SHELF: return "[E] Extra shelf for " + upgrade.getProduct().getTitle()
                + " (" + (shelfCount(upgrade.getProduct()) - 1) + "/" + mainRoom.extraShelfSlots(upgrade.getProduct()).length
                + ") - $" + upgrade.getPrice();
            case COLD_ROOM: return "[E] Open the cold room - $" + upgrade.getPrice();
            case FRIDGE: return "[E] New fridge for " + upgrade.getProduct().getTitle() + " - $" + upgrade.getPrice();
            case ORDER: return "[E] Delivery: order a box of " + upgrade.getProduct().getTitle() + " for tomorrow - $" + upgrade.getPrice()
                + " (truck " + order.size + "/" + TRUCK_CAPACITY + ")";
            default: return "[E] Upgrade";
        }
    }

    /** Takes the price of an upgrade; returns false (and says so) if there isn't enough money. */
    private boolean pay(Upgrade upgrade) {
        int price = upgrade.getPrice();
        if (money < price) {
            say(player, "Not enough money", BAD);
            return false;
        }
        money -= price;
        say(player, "-$" + price, INFO);
        return true;
    }

    private void openColdRoom(Upgrade upgrade) {
        if (!pay(upgrade)) return;
        mainRoom.upgrades.removeValue(upgrade, true);   // купили — квадратик пропадает
        mainRoom.openPassage();                         // C -> P: дверь открылась, через неё можно ходить
        coldRoomOpen = true;
        refreshOrderSpots();                            // молоко и сыр теперь можно заказывать
        say(player, "Cold room is open!", GOOD);
    }

    private void addFridge(Upgrade upgrade) {
        if (!pay(upgrade)) return;
        coldRoom.upgrades.removeValue(upgrade, true);
        // холодильник встаёт прямо за квадратиком: на ряд выше (row - 1), квадратик посередине (tx - 1 .. tx + 1)
        int spotRow = ty(upgrade.getTy());
        coldRoom.fridge(upgrade.getProduct(), upgrade.getTx() - 1, spotRow - 1, 0);
        coldRoom.findAccessTiles();
        refreshOrderSpots();                            // новый товар (мороженое) — появляется и его доставка
        say(player, "New fridge!", GOOD);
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
                say(player, "No room for another shelf", BAD);
                return;
            }
        }
        if (!pay(upgrade)) return;

        mainRoom.shelf(product, col, row, 0);           // новая полка пустая — её нужно заполнить
        mainRoom.findAccessTiles();
        say(player, "New shelf! (" + (bought + 1) + "/" + slots.length + ")", GOOD);
        // купили последнюю — квадратик пропадает (он стоит на складе, а полка — в зале)
        if (bought + 1 == slots.length) warehouse.upgrades.removeValue(upgrade, true);
    }

}
