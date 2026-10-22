package com.nightshift.game.story;

import com.nightshift.game.Shop;
import com.nightshift.game.people.Customer;
import com.nightshift.game.world.Product;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.Array;

/**
 * The story mode on top of an ordinary night shift (docs/STORY.md).
 * The shop works as always; the story only adds things to it at set times of the night: a guest walks in,
 * the phone rings, a note lies on the register. When something is to be said, a {@link Scene} plays,
 * and while it plays the night waits.
 *
 * Here is the machinery: the timetable of the night, the scene being played and the scenes waiting their turn.
 * What happens on which night is written in {@link Nights}, the endings in {@link Endings}.
 */
public class Story {
    public static final int LAST_NIGHT = 13;
    /** In the story mode an hour is longer than in the free game, so there is time to work between the scenes (≈22 s). */
    public static final float SECONDS_PER_HOUR = 40f / 1.5f / 1.2f;      // ≈ 22 с: время идёт в 1.2 раза быстрее
    /** Who "says" the lines of Mikhail's letter. The screen draws these lines on a sheet of white paper. */
    public static final String LETTER_FROM = "Письмо Михаила";

    /** Something that happens at a set time of the night. */
    private static final class Event {
        final float clock;            // часы от начала смены: 0 — это 22:00, 4.28 — это 02:17
        final Runnable action;
        boolean done;

        Event(float clock, Runnable action) {
            this.clock = clock;
            this.action = action;
        }
    }

    /** A scene waiting for its turn, with the guest it is played with (or null). */
    private static final class Pending {
        final Scene scene;
        final Customer guest;

        Pending(Scene scene, Customer guest) {
            this.scene = scene;
            this.guest = guest;
        }
    }

    private final Shop shop;
    private final StoryState state = new StoryState();
    private final Nights nights;
    private final Endings endings;
    private int night = 1;

    private final Array<Event> events = new Array<>();
    private final Array<Pending> waiting = new Array<>();
    /** What to do once every waiting scene has been played (start the next night, show the end...). */
    private Runnable afterScenes;

    // сцена, которая идёт сейчас
    private Scene scene;
    private Scene.Node node;
    private Customer guest;
    private int guestPay;
    private String echo;                    // ответ героя, показывается над следующей репликой
    private float nodeTime;
    private final Array<Scene.Choice> open = new Array<>();

    private boolean ownerComing;            // владелец придёт в начале смены: до конца разговора с ним герой стоит у кассы
    private Endings.Ending ending;          // концовка, которая наступит, как только доиграет текущая сцена
    private boolean finishing;

    public Story(Shop shop) {
        this.shop = shop;
        nights = new Nights(this);
        endings = new Endings(this);
    }

    public StoryState state() {
        return state;
    }

    Shop shop() {
        return shop;
    }

    public int night() {
        return night;
    }

    Nights nights() {
        return nights;
    }

    // ---------------------------------------------------------------- the night

    /** Sets up the night: what happens tonight and when. Called when the night starts (also after loading). */
    public void beginNight(int number) {
        night = number;
        events.clear();
        state.clear("FED_TONIGHT");
        state.clear("SHOO_TONIGHT");
        state.clear("CALLED_TONIGHT");
        ownerComing = false;
        nights.plan(number);
    }

    /** Tonight starts with the owner's talk (Nights.plan calls this). */
    void expectOwner() {
        ownerComing = true;
    }

    /** The owner hasn't finished talking yet: the cashier can't leave the register. */
    public boolean waitingForOwner() {
        return ownerComing;
    }

    /** Puts something on tonight's timetable: "02:17" means 02:17 of this night. */
    void at(String time, Runnable action) {
        events.add(new Event(clockOf(time), action));
    }

    /** "02:17" as hours since 22:00. */
    static float clockOf(String time) {
        int h = Integer.parseInt(time.substring(0, 2)), m = Integer.parseInt(time.substring(3, 5));
        return ((h - Shop.SHIFT_START_HOUR + 24) % 24) + m / 60f;
    }

    /** Called every frame of the shift: whatever is due by now happens. */
    public void update(float clock) {
        for (int i = 0; i < events.size; i++) {
            Event e = events.get(i);
            if (!e.done && clock >= e.clock) {
                e.done = true;
                e.action.run();
            }
        }
    }

    /** The summary of the night has been read: the night's last thoughts, then the next night or the end. */
    public void nightOver() {
        for (Scene s : nights.nightEnd(night)) play(s);
        then(() -> {
            Endings.Ending e = endings.afterNight(night);
            if (e != null) startEnding(e);
            else shop.startNextNight();
        });
    }

    // ---------------------------------------------------------------- playing scenes

    public boolean isBusy() {
        return scene != null;
    }

    /** Plays a scene now, or as soon as the one playing now is over. */
    void play(Scene s) {
        play(s, null, 0);
    }

    void play(Scene s, Customer with, int pay) {
        waiting.add(new Pending(s, with));
        if (with != null) with.setStoryPay(pay);
        if (scene == null) next();
    }

    /** The cashier pressed E at the register in front of a story guest: their scene starts. */
    public void talk(Customer c) {
        play(c.getScene(), c, c.getStoryPay());
    }

    /** Runs {@code action} once all the scenes waiting now have been played. */
    void then(Runnable action) {
        afterScenes = action;
        if (scene == null && waiting.isEmpty()) runAfter();
    }

    private void runAfter() {
        Runnable action = afterScenes;
        afterScenes = null;
        if (action != null) action.run();
    }

    private void next() {
        if (waiting.isEmpty()) {
            runAfter();
            return;
        }
        Pending p = waiting.removeIndex(0);
        scene = p.scene;
        guest = p.guest;
        guestPay = guest != null ? guest.getStoryPay() : 0;
        echo = null;
        enter(scene.getFirst());
    }

    /** Goes to a node: does what it does, skips nodes without words, stops at the first line to show. */
    private void enter(String id) {
        while (true) {
            if (id == null || id.equals(Scene.END)) {
                finishScene();
                return;
            }
            Scene.Node n = scene.get(id);
            if (n.getAction() != null) n.getAction().apply(state);
            if (n.getRoute() != null) {
                id = n.getRoute().next(state);
                continue;
            }
            if (n.getText() == null && n.getChoices().size == 0) {
                id = n.getNext();
                continue;
            }
            node = n;
            nodeTime = 0;
            open.clear();
            for (Scene.Choice c : n.getChoices()) if (c.isOpen(state)) open.add(c);
            if (n.getChoices().size > 0 && open.isEmpty()) {
                id = n.getNext();                  // все варианты закрыты — идём дальше, как будто их не было
                continue;
            }
            return;
        }
    }

    private void finishScene() {
        Customer done = guest;
        if (scene.getId().startsWith("owner")) ownerComing = false;     // поговорили — герой снова свободен
        scene = null;
        node = null;
        guest = null;
        echo = null;
        open.clear();
        // закрыли шкафчик (и дочитали письмо из него): то, что герой сам там сделал, — не новость для «!»
        if (inHub) {
            hubSeen = nights.hubKey();
            if (waiting.isEmpty()) inHub = false;
        }
        if (done != null) shop.guestDone(done, guestPay);
        if (ending != null && !finishing) {
            Endings.Ending e = ending;
            ending = null;
            startEnding(e);
            return;
        }
        next();
    }

    /** The scenes of an ending, then back to the menu. Anything else that was waiting is dropped. */
    private void startEnding(Endings.Ending e) {
        finishing = true;
        waiting.clear();
        afterScenes = null;
        for (Scene s : endings.scenes(e)) waiting.add(new Pending(s, null));
        afterScenes = shop::finishStory;
        if (scene == null) next();
    }

    /** The story is decided right now: the ending starts as soon as the current scene is over. */
    void endNow(Endings.Ending e) {
        ending = e;
    }

    // ---------------------------------------------------------------- what the screen shows and the player picks

    public Scene getScene() {
        return scene;
    }

    public Scene.Node getNode() {
        return node;
    }

    /** The guest the cashier is talking to, or null. */
    public Customer getGuest() {
        return guest;
    }

    /** The cashier's last answer, shown above the reply to it; null when there is none. */
    public String getEcho() {
        return echo;
    }

    /** The choices that are open right now (empty when the line just needs "go on"). */
    public Array<Scene.Choice> getChoices() {
        return open;
    }

    public void choose(int index) {
        if (node == null || index < 0 || index >= open.size) return;
        Scene.Choice c = open.get(index);
        echo = c.getText().startsWith("[") ? null : c.getText();
        c.apply(state);
        enter(c.getNext());
    }

    /** "Go on": the next line. */
    public void advance() {
        if (node == null || open.size > 0) return;
        echo = null;
        enter(node.getNext());
    }

    /** A choice with a time limit makes itself when time runs out (the call to 112 in the flashback). */
    public void tick(float delta) {
        if (node == null || node.getTimeout() <= 0) return;
        nodeTime += delta;
        if (nodeTime >= node.getTimeout()) choose(Math.min(node.getTimeoutChoice(), open.size - 1));
    }

    /** Changes what the guest pays for this talk (a tip, or nothing if they leave without buying). */
    void setPay(int pay) {
        guestPay = pay;
    }

    void addPay(int amount) {
        guestPay += amount;
    }

    // ---------------------------------------------------------------- things in the shop

    /** Nights 1-7: the back door stays shut, and the truck stops at the front entrance. */
    public boolean frontDelivery() {
        return night < 8;
    }

    /** The cat sits outside the back door, unless it was chased off tonight. */
    public boolean catAtDoor() {
        return !state.has("SHOO_TONIGHT") && !state.has("FLED");
    }

    /** E at the back door, when no truck is unloading there. */
    public void openGate() {
        play(nights.gate());
    }

    /** E at the phone in the warehouse: a call to the owner. */
    public void callOwner() {
        play(nights.phoneOwner());
    }

    public String gatePrompt() {
        return frontDelivery() ? "[E] Служебная дверь (заперта)" : "[E] Служебная дверь";
    }

    /**
     * The first night is a training night with only carrots and tomatoes. Then the owner brings new goods
     * and says so at the start of the shift: pumpkins on night 2 (Hobbs comes for one), apples on 3 (Sam takes them),
     * cabbage on 4, and from night 5 the cold room can be opened (milk, cheese).
     */
    public boolean carries(Product product) {
        return night >= nightOf(product);
    }

    /** The night a product first comes to the shop. */
    public static int nightOf(Product product) {
        switch (product) {
            case CARROT:
            case TOMATO: return 1;
            case PUMPKIN: return 2;
            case APPLE: return 3;
            case CABBAGE: return 4;
            case MILK: return 5;            // холодильную комнату открывает владелец: сначала молоко,
            case CHEESE: return 6;          // на следующую ночь — сыр
            default: return 7;              // мороженое (его холодильника пока нет)
        }
    }

    /** Under the counter: the detective's card, the phone and the locker. Null when there is nothing to do there. */
    public String hubPrompt() {
        return nights.hubHasSomething() ? "[E] Открыть шкафчик: письмо, визитки, телефон" : null;
    }

    public void openHub() {
        hubSeen = nights.hubKey();          // заглянули — всё, что там лежит, уже видели
        inHub = true;
        play(nights.hub());
    }

    /** What the locker held the last time the cashier looked inside (see Nights.hubKey). */
    private String hubSeen = "";
    /** The locker is open (with the letter read from it, if any): what the cashier does there doesn't count as news. */
    private boolean inHub;

    /** Something new is in the locker since the last look: the "!" over it is shown. */
    public boolean hubHasNews() {
        return nights.hubHasSomething() && !nights.hubKey().equals(hubSeen);
    }

    /** The cashier has carried another box out of the truck tonight. */
    public void boxUnloaded(int count) {
        nights.boxUnloaded(count);
    }

    /** A puddle that the story put there has been wiped up. */
    public void storySpillCleaned() {
        nights.dvrFound();
    }

    /** Big title of the night's start screen and the line under it. */
    public String title() {
        return "Ночь " + night + " · " + (3 + night) + " ноября";
    }

    public String subtitle() {
        if (night <= 5) return "Акт I. Обычные ночи";
        if (night <= 9) return "Акт II. Трещины";
        return "Акт III. Решения";
    }

    // ---------------------------------------------------------------- saving

    public void save(Preferences save) {
        state.save(save);
        save.putString("hubSeen", hubSeen);
    }

    public void load(Preferences save) {
        state.load(save);
        hubSeen = save.getString("hubSeen", "");
    }
}
