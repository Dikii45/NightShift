package com.nightshift.game.people;

import com.nightshift.game.story.Scene;
import com.nightshift.game.world.Fixture;
import com.nightshift.game.world.Product;
import com.nightshift.game.world.Room;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

/** A shopper: walks to the shelves on their list, queues at the counter, pays and leaves. */
public class Customer extends Walker {
    // GUIDING — владелец в первую ночь водит героя по магазину: идёт куда надо и ждёт там героя
    public enum State { TO_SHELF, PICKING, TO_QUEUE, QUEUED, LEAVING, GUIDING }

    public static final float SPEED = 40f, PICK_TIME = 0.8f, PATIENCE = 30f;

    private final Array<Product> wishes = new Array<>();
    private final Array<Product> basket = new Array<>();
    private int wishIndex;
    private State state = State.TO_SHELF;
    private float timer, patience = PATIENCE, maxPatience = PATIENCE;
    /** Who this is if it is a special guest with a dialogue, or null for an ordinary shopper. */
    private Visitor visitor;
    // человек из сюжета: его сцена, как его называть и сколько он платит
    private Scene scene;
    private String storyName;
    private int storyPay;
    /** Starts the talk on their own as soon as they reach the register (the owner), instead of waiting for E. */
    private boolean autoTalk;
    private boolean done, rung;
    private final Array<Vector2> path = new Array<>();
    /** The shelf the customer chose for the current wish; picked once so it doesn't change on the way. */
    private Fixture targetShelf;
    /** The room the customer is in right now. */
    private Room room;
    /** True while walking to the door; once through it, the customer heads for (nextTx, nextTy) in nextRoom. */
    private boolean crossing;
    private Room nextRoom;
    private int nextTx, nextTy;

    public Customer(TextureRegion[][] frames, Room room, float x, float y) {
        super(frames, x, y);
        this.room = room;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public boolean isCrossing() {
        return crossing;
    }

    public Room getNextRoom() {
        return nextRoom;
    }

    public int getNextTx() {
        return nextTx;
    }

    public int getNextTy() {
        return nextTy;
    }

    /** Remembers where to go after walking through the door into another room. */
    public void planCrossing(Room room, int tx, int ty) {
        crossing = true;
        nextRoom = room;
        nextTx = tx;
        nextTy = ty;
    }

    public void stopCrossing() {
        crossing = false;
    }

    public Fixture getTargetShelf() {
        return targetShelf;
    }

    public void setTargetShelf(Fixture shelf) {
        targetShelf = shelf;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public float getPatience() {
        return patience;
    }

    /** How long this customer is willing to wait in the queue; special guests have their own temper. */
    public float getMaxPatience() {
        return maxPatience;
    }

    public Visitor getVisitor() {
        return visitor;
    }

    /** Makes this customer a special guest. Guests never run out of patience: they wait until the cashier comes. */
    public void setVisitor(Visitor visitor) {
        this.visitor = visitor;
    }

    /** The story scene played when the cashier serves this customer, or null for anyone else. */
    public Scene getScene() {
        return scene;
    }

    /** Makes this customer a person of the story: at the register, instead of paying, they start a scene. */
    public void setStory(String name, Scene scene, int pay) {
        this.storyName = name;
        this.scene = scene;
        this.storyPay = pay;
    }

    /** Who this is, as the prompt at the register calls them ("Artyom", "A man in a coat"...). */
    public String getStoryName() {
        return storyName;
    }

    /** The name under their portrait in a talk: a person of the story or a special guest; null for an ordinary shopper. */
    public String getDisplayName() {
        if (storyName != null) return storyName;
        if (visitor != null) return visitor.getName();
        return null;
    }

    /** What a story guest pays for what they take (coffee, water...); the scene may change it. */
    public int getStoryPay() {
        return storyPay;
    }

    public void setStoryPay(int pay) {
        storyPay = pay;
    }

    /** The desk bell has already rung for this customer (it rings once, when they first reach the queue). */
    public boolean hasRung() {
        return rung;
    }

    public void markRung() {
        rung = true;
    }

    public boolean isAutoTalk() {
        return autoTalk;
    }

    public void setAutoTalk(boolean autoTalk) {
        this.autoTalk = autoTalk;
    }

    /** Special guests and people of the story don't run out of patience and always come to the register. */
    public boolean isGuest() {
        return visitor != null || scene != null;
    }

    /** True once the customer has walked out of the door. */
    public boolean isDone() {
        return done;
    }

    public void markDone() {
        done = true;
    }

    public void addWishes(Array<Product> products) {
        wishes.addAll(products);
    }

    /** The product the customer is going for right now. */
    public Product wish() {
        return wishes.get(wishIndex);
    }

    public boolean hasWishesLeft() {
        return wishIndex < wishes.size;
    }

    public void nextWish() {
        wishIndex++;
    }

    public void addToBasket(Product product) {
        basket.add(product);
    }

    public int basketSize() {
        return basket.size;
    }

    public int total() {
        int sum = 0;
        for (Product product : basket) sum += product.getPrice();
        return sum;
    }

    public void startTimer(float seconds) {
        timer = seconds;
    }

    /** Counts the timer down; returns true once it has run out. */
    public boolean tickTimer(float delta) {
        timer -= delta;
        return timer <= 0;
    }

    public void resetPatience() {
        patience = maxPatience;
    }

    /** Patience drains while waiting; returns true once it has run out. */
    public boolean losePatience(float delta) {
        patience -= delta;
        return patience <= 0;
    }

    public void setPath(Array<Vector2> newPath) {
        path.clear();
        path.addAll(newPath);
    }

    /** Walks along the current path; returns true once there is nowhere left to go. */
    public boolean followPath(float delta) {
        if (path.isEmpty()) {
            setMoving(false);
            animate(delta);
            return true;
        }
        Vector2 target = path.first();
        float dx = target.x - getX(), dy = target.y - getY();
        float dist = (float) Math.sqrt(dx * dx + dy * dy), step = SPEED * delta;
        if (dist <= step) {
            setPosition(target.x, target.y);
            path.removeIndex(0);
        } else {
            setPosition(getX() + dx / dist * step, getY() + dy / dist * step);
        }
        if (dist > 0) face(dx, dy);
        setMoving(true);
        animate(delta);
        return false;
    }
}
