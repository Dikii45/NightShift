package com.nightshift.game.res;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.I18NBundle;

import java.util.Locale;

/**
 * The texts of the game in the chosen language. Code never holds a sentence itself: it asks for one by its key,
 * {@code Lang.t("coffee.prompt", 3, 40)}, and gets it in the player's language with the numbers filled in.
 * The texts are in assets/i18n: strings.properties (English, also used when a translation lacks a line)
 * and strings_ru.properties, strings_de.properties and so on.
 */
public final class Lang {

    /** The languages of the game, each with its name written in that language, as people look for it in a menu. */
    public enum Language {
        EN("en", "English"), RU("ru", "Русский"), ES("es", "Español"), PT("pt", "Português"), DE("de", "Deutsch"),
        FR("fr", "Français"), ZH("zh", "中文"), JA("ja", "日本語"), KO("ko", "한국어"), TR("tr", "Türkçe");

        private final String code, title;

        Language(String code, String title) {
            this.code = code;
            this.title = title;
        }

        public String getCode() {
            return code;
        }

        public String getTitle() {
            return title;
        }

        /** The language after this one in the menu, round and round. */
        public Language next() {
            return values()[(ordinal() + 1) % values().length];
        }

        /** The language with this code ("ru"), or null. */
        public static Language byCode(String code) {
            for (Language language : values()) if (language.code.equals(code)) return language;
            return null;
        }
    }

    private static I18NBundle bundle;
    private static Language current = Language.EN;

    private Lang() {
    }

    /** Loads the texts of a language. Missing lines fall back to English. */
    public static void use(Language language) {
        // простой формат: только {0}, {1}... Иначе апостроф во французском "l'entrepôt" ломал бы строку
        I18NBundle.setSimpleFormatter(true);
        // new Locale("ru"), а не Locale.forLanguageTag: в браузерной сборке (TeaVM) второго нет. Коды у нас простые
        @SuppressWarnings("deprecation")
        Locale locale = new Locale(language.code);
        bundle = I18NBundle.createBundle(Gdx.files.internal("i18n/strings"), locale, "UTF-8");
        current = language;
    }

    public static Language current() {
        return current;
    }

    /** The phone's or computer's own language, if the game has it; otherwise English. */
    public static Language fromSystem() {
        Language language = Language.byCode(Locale.getDefault().getLanguage());
        return language != null ? language : Language.EN;
    }

    /** The text with this key, with {0}, {1}... replaced by the arguments. */
    public static String t(String key, Object... args) {
        return bundle.format(key, args);
    }
}
