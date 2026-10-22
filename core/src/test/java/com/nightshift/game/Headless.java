package com.nightshift.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.nightshift.game.res.Art;
import com.nightshift.game.res.Lang;
import com.nightshift.game.res.Sounds;

import java.lang.reflect.Proxy;

/**
 * libGDX without a window: files, sound and timing work, and the "video card" is a stub that answers
 * every call with zero. That is enough to draw the game's pictures into memory and to play the shop
 * night after night inside a test.
 */
public final class Headless {
    private static Art art;
    private static Sounds sounds;

    private Headless() {
    }

    public static synchronized void start() {
        if (art != null) return;
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 1;                    // пустой цикл приложения нам не нужен — пусть почти спит
        new HeadlessApplication(new ApplicationAdapter() {
        }, config);
        // «видеокарта», которая на всё отвечает нулём: текстуры создаются, но никуда не рисуются
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[]{GL20.class},
            (proxy, method, args) -> zero(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Lang.use(Lang.Language.RU);
        art = new Art();
        sounds = new Sounds(false);                     // звук выключен: в тестах он ни к чему
    }

    private static Object zero(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == float.class) return 0f;
        if (type == long.class) return 0L;
        if (type == double.class) return 0d;
        if (type == String.class) return "";
        return null;
    }

    public static Art art() {
        return art;
    }

    public static Sounds sounds() {
        return sounds;
    }
}
