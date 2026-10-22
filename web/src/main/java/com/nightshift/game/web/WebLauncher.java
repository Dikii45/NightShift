package com.nightshift.game.web;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.nightshift.game.NightShiftGame;

/** Starts the game in a browser (Yandex Games). TeaVM turns this and the whole game into JavaScript. */
public class WebLauncher {
    public static void main(String[] args) {
        WebApplicationConfiguration config = new WebApplicationConfiguration("canvas");
        // 0 — холст на всё окно браузера: Яндекс сам решает, какого размера окно с игрой
        config.width = 0;
        config.height = 0;
        // FreeType в браузере — отдельный скрипт, его надо загрузить до того, как игра сделает шрифт
        config.preloadListener = assetLoader -> assetLoader.loadScript("freetype.js");
        // сохранения лежат в localStorage браузера под ключами "pref:nightshift:..." — yandex.js копирует
        // именно их в облако Яндекса и обратно (иначе прогресс пропал бы при очистке браузера или на другом устройстве)
        config.storagePrefix = "nightshift";
        config.shouldEncodePreference = false;
        new WebApplication(new NightShiftGame(new YandexPlatform()), config);
    }
}
