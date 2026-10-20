package com.nightshift.game.people;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Someone who walks around the shop. The position is at the character's feet. */
public class Walker {

    public static final int DOWN = 0, UP = 1, LEFT = 2, RIGHT = 3;          //Анимация поворота верх, вниз, право, влево
    private static final int[] WALK_CYCLE = {1, 0, 2, 0};

    private final TextureRegion[][] frames;
    private float x, y;
    private int dir = DOWN;
    private boolean moving;
    private float animTime;

    public Walker(TextureRegion[][] frames, float x, float y) {
        this.frames = frames;
        this.x = x;
        this.y = y;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public int getDir() {
        return dir;
    }

    public boolean isMoving() {
        return moving;
    }

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void setDir(int dir) {
        this.dir = dir;
    }

    public void setMoving(boolean moving) {
        this.moving = moving;
    }

    public void animate(float delta) {
        animTime = moving ? animTime + delta : 0;
    }

    //куда повернуто лицо
    public void face(float dx, float dy) {
        if (Math.abs(dx) > Math.abs(dy)) dir = dx < 0 ? LEFT : RIGHT;
        else if (dy != 0) dir = dy < 0 ? DOWN : UP;
    }

    //таймер бега
    public TextureRegion frame() {
        int frame = moving ? WALK_CYCLE[(int) (animTime * 8) % WALK_CYCLE.length] : 0;
        return frames[dir][frame];
    }
}
