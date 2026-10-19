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
    private Room current;                                            //комната, где сейчас герой
    private boolean coldRoomOpen;                                    //куплена ли холодильная комната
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

    public Shop(Art art) {
        this.art = art;
        mainRoom = new MainRoom(art);
        coldRoom = new ColdRoom(art);
        current = mainRoom;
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

    /** Where the passage of a room leads. There are only two rooms, so it is always the other one. */
    private Room other(Room room) {
        return room == mainRoom ? coldRoom : mainRoom;
    }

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
        phase = Phase.SHIFT;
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

            float nx = player.getX() + vx * Player.SPEED * delta;
            if (!blocked(nx, player.getY())) player.setPosition(nx, player.getY());         // проверка блокирует передвижение или нет
            float ny = player.getY() + vy * Player.SPEED * delta;
            if (!blocked(player.getX(), ny)) player.setPosition(player.getX(), ny);
        }
        player.animate(delta);

        // герой зашёл в проход — переходим в другую комнату и встаём сразу за проходом, в том же ряду
        int feetX = MathUtils.floor(player.getX() / T), feetY = MathUtils.floor((player.getY() + 3) / T);
        if (current.tile(feetX, feetY) == 'P') {
            Room next = other(current);
            enter(next, next.getEntryCol(), feetY);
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
            case CRATE: useCrate(f, use); break;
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


    private void useCrate(Fixture crate, boolean use) {
        Product product = crate.getProduct();
        int cost = product.boxCost();
        if (player.getCarrying() == null) {
            prompt = "[E] Buy a box of " + product.getTitle() + " for $" + cost;
            if (!use) return;
            if (money < cost) {
                say(player, "Not enough money", BAD);
                return;
            }
            money -= cost;
            player.takeBox(product);
            say(player, "-$" + cost, INFO);
        } else if (player.getCarrying() == product && player.getCarryCount() == Product.BOX_SIZE) {
            prompt = "[E] Return the box (+$" + cost + ")";
            if (!use) return;
            money += cost;
            player.dropBox();
            say(player, "+$" + cost, INFO);
        } else {
            prompt = "Your hands are full - [Q] drops the box";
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
            prompt = label + " - empty! Bring a box from " + (product.isChilled() ? "the crates here" : "the back room");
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
     * Sends a customer to a tile in any room. If it is in the other room, they first walk to the passage
     * and remember the rest of the trip; {@link #crossPassage} continues it on the other side.
     */
    private void route(Customer c, Room room, int tx, int ty) {
        Room here = c.getRoom();
        if (here == room) {
            c.stopCrossing();
            c.setPath(room.findPath(c.getX(), c.getY(), tx, ty));
        } else {
            c.planCrossing(tx, ty);
            c.setPath(here.findPath(c.getX(), c.getY(), here.getPassageCol(), ty(Room.PASSAGE_BOTTOM_ROW)));
        }
    }

    /** The customer reached the passage: they appear just inside the other room and walk on to where they were going. */
    private void crossPassage(Customer c) {
        Room next = other(c.getRoom());
        c.setRoom(next);
        c.setPosition(tileX(next.getEntryCol()), tileY(ty(Room.PASSAGE_BOTTOM_ROW)));
        c.stopCrossing();
        c.setPath(next.findPath(c.getX(), c.getY(), c.getNextTx(), c.getNextTy()));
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
        say(player, "Cold room is open!", GOOD);
    }

    private void addFridge(Upgrade upgrade) {
        if (!pay(upgrade)) return;
        coldRoom.upgrades.removeValue(upgrade, true);
        // холодильник встаёт прямо за квадратиком: на ряд выше (row - 1), квадратик посередине (tx - 1 .. tx + 1)
        int spotRow = ty(upgrade.getTy());
        coldRoom.fridge(upgrade.getProduct(), upgrade.getTx() - 1, spotRow - 1, 0);
        coldRoom.findAccessTiles();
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
        // купили последнюю — квадратик пропадает
        if (bought + 1 == slots.length) mainRoom.upgrades.removeValue(upgrade, true);
    }

}
