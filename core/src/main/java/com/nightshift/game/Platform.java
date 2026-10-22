package com.nightshift.game;

/**
 * What differs between where the game runs: on a computer (the Windows build) or on Yandex Games in a browser.
 * The game itself only asks these questions; each launcher passes its own answers.
 * On a computer nothing special happens, so every method has a "do nothing" default.
 */
public interface Platform {

    /** The game may close itself (an "Exit" button in the menu). Yandex Games forbids it in the browser. */
    default boolean canExit() {
        return true;
    }

    /** True on a phone or tablet (show the on-screen stick), false on a computer, null if the platform doesn't know. */
    default Boolean touchScreen() {
        return null;
    }

    /** The player's language code from the platform ("ru", "en", "tr"...), or null to decide by the system. */
    default String language() {
        return null;
    }

    /** Everything is loaded and the menu is on screen (Yandex: LoadingAPI.ready, the loading bar goes away). */
    default void gameReady() {
    }

    /** The player is playing now (true) or is in a menu or a pause (false). Yandex counts play time with this. */
    default void gameplay(boolean playing) {
    }

    /**
     * A short ad break between two nights. {@code then} runs when it is over (at once if there is no ad);
     * until then the game waits and keeps quiet.
     */
    default void adBreak(Runnable then) {
        then.run();
    }

    /** The game has just written its save; a platform with cloud saves sends it there too. */
    default void saved() {
    }
}
