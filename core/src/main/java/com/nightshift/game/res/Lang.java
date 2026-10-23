package com.nightshift.game.res;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.I18NBundle;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;

import java.util.Locale;

/**
 * The texts of the game in the chosen language. There are two kinds of them.
 *
 * Menus and hints are asked for by a key, {@code Lang.t("coffee.prompt", 3, 40)}, and come from assets/i18n:
 * strings.properties (English, also used when a translation lacks a line), strings_ru.properties, strings_tr.properties.
 *
 * The story is written in Russian right in the code (story/Nights.java and others): so it reads like a script.
 * {@link #story(String)} turns a Russian line into the player's language with assets/i18n/story_en.txt and story_tr.txt,
 * where every Russian line is followed by its translation.
 */
public final class Lang {

    /**
     * The languages of the game, each with its name written in that language, as people look for it in a menu.
     * Yandex Games recommends exactly these three: Russian, English and Turkish.
     */
    public enum Language {
        RU("ru", "Русский"), EN("en", "English"), TR("tr", "Türkçe");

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

        /**
         * The language for a player whose own language is {@code code}. If the game doesn't have it, the same rule
         * as Yandex Games: Belarusian, Kazakh, Ukrainian and Uzbek players get Russian, everyone else English.
         */
        public static Language forPlayer(String code) {
            if (code == null) return EN;
            Language language = byCode(code);
            if (language != null) return language;
            if (code.equals("be") || code.equals("kk") || code.equals("uk") || code.equals("uz")) return RU;
            return EN;
        }
    }

    private static I18NBundle bundle;
    private static Language current = Language.EN;
    /** Russian line of the story → the same line in the current language. Empty for Russian. */
    private static final ObjectMap<String, String> storyLines = new ObjectMap<>();
    /** Story lines that had no translation (the tests look here). */
    private static final ObjectSet<String> missing = new ObjectSet<>();

    private Lang() {
    }

    /** Loads the texts of a language. Missing lines fall back to English. */
    public static void use(Language language) {
        // простой формат: только {0}, {1}... Иначе апостроф в "l'entrepôt" или в турецком "Gena'nın" ломал бы строку
        I18NBundle.setSimpleFormatter(true);
        // new Locale("ru"), а не Locale.forLanguageTag: в браузерной сборке (TeaVM) второго нет. Коды у нас простые
        @SuppressWarnings("deprecation")
        Locale locale = new Locale(language.code);
        // английский — это основной файл strings.properties, отдельного strings_en нет. Если просить Locale("en"),
        // libGDX не находит strings_en и берёт язык компьютера: на русской Windows выходил русский. ROOT — сразу основной файл
        if (language == Language.EN) locale = Locale.ROOT;
        bundle = I18NBundle.createBundle(Gdx.files.internal("i18n/strings"), locale, "UTF-8");
        current = language;
        loadStory(language);
    }

    public static Language current() {
        return current;
    }

    /** The phone's or computer's own language (see {@link Language#forPlayer}). */
    public static Language fromSystem() {
        return Language.forPlayer(Locale.getDefault().getLanguage());
    }

    /** The text with this key, with {0}, {1}... replaced by the arguments. */
    public static String t(String key, Object... args) {
        return bundle.format(key, args);
    }

    // ---------------------------------------------------------------- the story

    /**
     * story_en.txt: a Russian line, the next line is its translation, then an empty line. Lines starting with # are notes.
     * A text of several lines (thoughts at the end of a night, the letter) is translated line by line.
     */
    private static void loadStory(Language language) {
        storyLines.clear();
        missing.clear();
        if (language == Language.RU) return;
        FileHandle file = Gdx.files.internal("i18n/story_" + language.code + ".txt");
        if (!file.exists()) return;
        String russian = null;
        for (String line : lines(file.readString("UTF-8"))) {
            if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
            if (line.isEmpty()) {
                russian = null;
            } else if (russian == null) {
                if (!line.startsWith("#")) russian = line;
            } else {
                storyLines.put(russian, line);
                russian = null;
            }
        }
        Gdx.app.log("NightShift", "story in " + language.code + ": " + storyLines.size + " lines");
    }

    /** A line of the story in the player's language. Text without Russian letters (numbers, "…") stays as it is. */
    public static String story(String text) {
        if (text == null || current == Language.RU || !hasRussian(text)) return text;
        String done = storyLines.get(text);
        if (done != null) return done;
        if (text.indexOf('\n') >= 0) {
            // несколько строк — переводим каждую отдельно
            Array<String> lines = lines(text);
            StringBuilder all = new StringBuilder();
            for (int i = 0; i < lines.size; i++) {
                if (i > 0) all.append('\n');
                all.append(story(lines.get(i)));
            }
            return all.toString();
        }
        missing.add(text);
        return text;
    }

    /** A story line with numbers or names in it: "Полка — ${0}" → "A shelf is ${0}" → "A shelf is $20". */
    public static String story(String template, Object... args) {
        String text = story(template);
        for (int i = 0; i < args.length; i++) text = text.replace("{" + i + "}", String.valueOf(args[i]));
        return text;
    }

    /** Story lines asked for in this language that have no translation yet. */
    public static ObjectSet<String> missingStory() {
        return missing;
    }

    /** The text cut at every '\n' (empty lines too). Without split(): it takes a regex, and the browser build doesn't need one. */
    private static Array<String> lines(String text) {
        Array<String> lines = new Array<>();
        int from = 0;
        while (true) {
            int end = text.indexOf('\n', from);
            if (end < 0) break;
            lines.add(text.substring(from, end));
            from = end + 1;
        }
        lines.add(text.substring(from));
        return lines;
    }

    private static boolean hasRussian(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 'А' && c <= 'я') || c == 'Ё' || c == 'ё') return true;
        }
        return false;
    }
}
