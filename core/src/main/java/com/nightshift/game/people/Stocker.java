package com.nightshift.game.people;

import com.nightshift.game.world.Fixture;
import com.nightshift.game.world.Product;
import com.nightshift.game.world.Room;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

/**
 * The hired stocker: carries boxes from the warehouse racks to the shelves, so the cashier can stay at the register.
 * Here is only how they walk and what they hold; what to fetch and where to take it is decided by {@link Shop}.
 */
public class Stocker extends Walker {
    // TO_FRONT — идёт к входной двери за коробкой из машины (в первые ночи сюжета машина стоит у входа)
    public enum State { IDLE, TO_RACK, TO_SHELF, TO_REST, TO_FRONT, WORKING }

    public static final float SPEED = 34f * 1.3f;   // ≈ 44: на 30% быстрее, чем было, но медленнее героя (72) — коробка тяжёлая

    private State state = State.IDLE;
    private Room room;
    private final Array<Vector2> path = new Array<>();
    /** Where the stocker is going in the end; may be in another room, then they first walk through doors. */
    private Room goalRoom;
    private int goalTx, goalTy;
    private Fixture target;                         // стеллаж или полка, к которой идёт
    private Product carrying;
    private int carryCount;
    private float timer;

    public Stocker(TextureRegion[][] frames, Room room, float x, float y) {
        super(frames, x, y);
        this.room = room;
        goalRoom = room;                            // пока цели нет — «цель» здесь же, никуда через двери не идёт
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public Fixture getTarget() {
        return target;
    }

    public void setTarget(Fixture target) {
        this.target = target;
    }

    public Product getCarrying() {
        return carrying;
    }

    public int getCarryCount() {
        return carryCount;
    }

    public void takeBox(Product product) {
        carrying = product;
        carryCount = Product.BOX_SIZE;
    }

    /** Puts some items on a shelf; the box is gone once it is empty. */
    public void unpack(int count) {
        carryCount -= count;
        if (carryCount <= 0) {
            carrying = null;
            carryCount = 0;
        }
    }

    public void dropBox() {
        carrying = null;
        carryCount = 0;
    }

    public Room getGoalRoom() {
        return goalRoom;
    }

    public int getGoalTx() {
        return goalTx;
    }

    public int getGoalTy() {
        return goalTy;
    }

    public void setGoal(Room room, int tx, int ty) {
        goalRoom = room;
        goalTx = tx;
        goalTy = ty;
    }

    public void setPath(Array<Vector2> newPath) {
        path.clear();
        path.addAll(newPath);
    }

    public void startTimer(float seconds) {
        timer = seconds;
    }

    /** Counts the timer down; returns true when it has run out. */
    public boolean tickTimer(float delta) {
        timer -= delta;
        return timer <= 0;
    }

    /** Walks along the current path; returns true once there is nowhere left to go. */
    public boolean followPath(float delta) {
        if (path.isEmpty()) {
            setMoving(false);
            animate(delta);
            return true;
        }
        Vector2 next = path.first();
        float dx = next.x - getX(), dy = next.y - getY();
        float dist = (float) Math.sqrt(dx * dx + dy * dy), step = SPEED * delta;
        if (dist <= step) {
            setPosition(next.x, next.y);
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
