package com.nightshift.game;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Everything the player can press, from the keyboard or from the touch screen, gathered in one place.
 * The game asks "move where? use? drop?" and does not care whether it was a key or a finger.
 * On a phone there is a stick on the left and buttons on the right; positions are in HUD pixels.
 */
public class Controls {
    /** True on phones and tablets: then the on-screen stick and buttons are shown and used. */
    public final boolean touchScreen;
    private static final int MAX_FINGERS = 5;
    private static final float DEAD_ZONE = 0.2f;

    private float moveX, moveY;
    private boolean use, drop, pause, confirm, menuUp, menuDown;
    private Vector2 tap;                              // где коснулись экрана в этом кадре (или кликнули мышью), иначе null
    // «закончить смену» после закрытия магазина: Enter или кнопка вверху справа (на телефоне Enter нет)
    private boolean finish;
    private final Rectangle finishButton = new Rectangle();
    private final Vector2 tapPos = new Vector2(), finger = new Vector2();

    // экранное управление: где стоят джойстик и кнопки (пересчитывается под размер экрана)
    private final Vector2 stick = new Vector2(), knob = new Vector2(), useButton = new Vector2(),
        dropButton = new Vector2(), pauseButton = new Vector2();
    private float stickRadius, useRadius, dropRadius, pauseRadius;
    private boolean useHeld, dropHeld, pauseHeld, stickHeld;

    /**
     * @param touch what the platform knows about the device (Yandex Games: phone or computer), or null to guess:
     *              a phone app is touch, a computer is not, and in a browser — whether the screen is a touch screen
     */
    public Controls(Boolean touch) {
        if (touch != null) {
            touchScreen = touch;
            return;
        }
        Application.ApplicationType type = Gdx.app.getType();
        touchScreen = type == Application.ApplicationType.Android || type == Application.ApplicationType.iOS
            || (type == Application.ApplicationType.WebGL && Gdx.input.isPeripheralAvailable(Input.Peripheral.MultitouchScreen));
    }

    /** Reads the keys and fingers of this frame. Call once per frame, before the game uses the answers. */
    void update(Viewport hud, float ui) {
        float w = hud.getWorldWidth(), h = hud.getWorldHeight();
        moveX = moveY = 0;
        if (key(Input.Keys.A, Input.Keys.LEFT)) moveX -= 1;
        if (key(Input.Keys.D, Input.Keys.RIGHT)) moveX += 1;
        if (key(Input.Keys.W, Input.Keys.UP)) moveY += 1;
        if (key(Input.Keys.S, Input.Keys.DOWN)) moveY -= 1;
        use = justPressed(Input.Keys.E) || justPressed(Input.Keys.SPACE);
        drop = justPressed(Input.Keys.Q);
        pause = justPressed(Input.Keys.ESCAPE) || justPressed(Input.Keys.BACK);
        confirm = justPressed(Input.Keys.ENTER) || justPressed(Input.Keys.SPACE) || justPressed(Input.Keys.E);
        menuUp = justPressed(Input.Keys.W) || justPressed(Input.Keys.UP);
        menuDown = justPressed(Input.Keys.S) || justPressed(Input.Keys.DOWN);

        tap = null;
        if (Gdx.input.justTouched()) {
            tap = hud.unproject(tapPos.set(Gdx.input.getX(), Gdx.input.getY()));
            confirm = true;
        }

        // расставляем экранные кнопки: джойстик слева внизу, «использовать» справа внизу, «бросить» левее неё
        stickRadius = 46 * ui;
        stick.set(30 * ui + stickRadius, 30 * ui + stickRadius);
        useRadius = 34 * ui;
        useButton.set(w - 30 * ui - useRadius, 40 * ui + useRadius);
        dropRadius = 24 * ui;
        dropButton.set(useButton.x - useRadius - 24 * ui - dropRadius, 24 * ui + dropRadius);
        pauseRadius = 16 * ui;
        pauseButton.set(8 * ui + pauseRadius, h - 34 * ui - pauseRadius);
        finishButton.set(w - 8 * ui - 150 * ui, h - 54 * ui - 28 * ui, 150 * ui, 28 * ui);   // под полоской бодрости
        finish = justPressed(Input.Keys.ENTER) || (tap != null && finishButton.contains(tap));
        if (touchScreen) readTouch(hud, w);

        // по диагонали не быстрее, чем прямо: длину вектора движения ограничиваем единицей
        float length = (float) Math.sqrt(moveX * moveX + moveY * moveY);
        if (length > 1) {
            moveX /= length;
            moveY /= length;
        }
    }

    private void readTouch(Viewport hud, float w) {
        boolean useNow = false, dropNow = false, pauseNow = false;
        stickHeld = false;
        knob.set(stick);
        for (int i = 0; i < MAX_FINGERS; i++) {
            if (!Gdx.input.isTouched(i)) continue;
            hud.unproject(finger.set(Gdx.input.getX(i), Gdx.input.getY(i)));
            if (finger.dst(useButton) < useRadius * 1.2f) useNow = true;
            else if (finger.dst(dropButton) < dropRadius * 1.3f) dropNow = true;
            else if (finger.dst(pauseButton) < pauseRadius * 1.5f) pauseNow = true;
            else if (finger.x < w / 2) {
                // палец на левой половине экрана — это джойстик: насколько и куда отклонили от центра
                stickHeld = true;
                float dx = (finger.x - stick.x) / stickRadius, dy = (finger.y - stick.y) / stickRadius;
                float length = (float) Math.sqrt(dx * dx + dy * dy);
                if (length > 1) {
                    dx /= length;
                    dy /= length;
                }
                knob.set(stick.x + dx * stickRadius, stick.y + dy * stickRadius);
                if (length > DEAD_ZONE) {
                    moveX = dx;
                    moveY = dy;
                }
            }
        }
        // «нажал» — только в тот кадр, когда палец коснулся кнопки, а не пока держит
        if (useNow && !useHeld) use = true;
        if (dropNow && !dropHeld) drop = true;
        if (pauseNow && !pauseHeld) pause = true;
        useHeld = useNow;
        dropHeld = dropNow;
        pauseHeld = pauseNow;
    }

    /** Forgets this frame's presses, so one tap or key press is not used twice (e.g. closing a menu and then using). */
    void consume() {
        use = drop = pause = confirm = menuUp = menuDown = finish = false;
        tap = null;
    }

    private static boolean key(int key, int alternative) {
        return Gdx.input.isKeyPressed(key) || Gdx.input.isKeyPressed(alternative);
    }

    private static boolean justPressed(int key) {
        return Gdx.input.isKeyJustPressed(key);
    }

    // ---------------------------------------------------------------- what was pressed

    /** Where to walk: x and y from -1 to 1. */
    public float moveX() {
        return moveX;
    }

    public float moveY() {
        return moveY;
    }

    /** E / Space / the round "E" button. */
    public boolean use() {
        return use;
    }

    /** Q / the "Q" button. */
    public boolean drop() {
        return drop;
    }

    /** Esc / the Android back button / the pause button. */
    public boolean pause() {
        return pause;
    }

    /** Enter / Space / E, or a tap anywhere: "go on". */
    public boolean confirm() {
        return confirm;
    }

    public boolean menuUp() {
        return menuUp;
    }

    public boolean menuDown() {
        return menuDown;
    }

    /** Enter, or a tap on the "finish the shift" button: the shop is tidied up, the night can end. */
    public boolean finish() {
        return finish;
    }

    /** Where the "finish the shift" button is drawn (HUD pixels). */
    public Rectangle getFinishButton() {
        return finishButton;
    }

    /** Where the screen was tapped (or clicked) this frame in HUD pixels, or null. */
    public Vector2 tap() {
        return tap;
    }

    // ---------------------------------------------------------------- for drawing the on-screen controls

    public Vector2 getStick() {
        return stick;
    }

    public Vector2 getKnob() {
        return knob;
    }

    public float getStickRadius() {
        return stickRadius;
    }

    public boolean isStickHeld() {
        return stickHeld;
    }

    public Vector2 getUseButton() {
        return useButton;
    }

    public float getUseRadius() {
        return useRadius;
    }

    public boolean isUseHeld() {
        return useHeld;
    }

    public Vector2 getDropButton() {
        return dropButton;
    }

    public float getDropRadius() {
        return dropRadius;
    }

    public Vector2 getPauseButton() {
        return pauseButton;
    }

    public float getPauseRadius() {
        return pauseRadius;
    }
}
