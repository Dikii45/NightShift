package com.nightshift.game.web;

import com.nightshift.game.Platform;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * The game's questions answered by Yandex Games. The Java side only calls the small JavaScript object
 * window.nsYandex from yandex.js (next to index.html): it talks to the Yandex Games SDK.
 * Opened outside Yandex (for example, a local test in a browser) the SDK isn't there, and every call
 * quietly does nothing — the game just runs.
 */
final class YandexPlatform implements Platform {

    @Override
    public boolean canExit() {
        return false;                                   // кнопки «Выход» в браузере быть не должно
    }

    @Override
    public Boolean touchScreen() {
        int mobile = deviceType();
        return mobile < 0 ? null : mobile == 1;
    }

    @Override
    public String language() {
        return lang();
    }

    @Override
    public void gameReady() {
        ready();
    }

    @Override
    public void gameplay(boolean playing) {
        setGameplay(playing);
    }

    @Override
    public void adBreak(Runnable then) {
        showAd(then::run);
    }

    @Override
    public void saved() {
        saveToCloud();
    }

    /** A JavaScript function the ad calls when it is closed (or failed to show). */
    @JSFunctor
    interface Done extends JSObject {
        void done();
    }

    @JSBody(script = "return window.nsYandex ? window.nsYandex.deviceType() : -1;")
    private static native int deviceType();

    @JSBody(script = "return window.nsYandex ? window.nsYandex.lang() : null;")
    private static native String lang();

    @JSBody(script = "if (window.nsYandex) window.nsYandex.ready();")
    private static native void ready();

    @JSBody(params = "playing", script = "if (window.nsYandex) window.nsYandex.gameplay(playing);")
    private static native void setGameplay(boolean playing);

    @JSBody(params = "done", script = "if (window.nsYandex) window.nsYandex.adBreak(done); else done();")
    private static native void showAd(Done done);

    @JSBody(script = "if (window.nsYandex) window.nsYandex.save();")
    private static native void saveToCloud();
}
