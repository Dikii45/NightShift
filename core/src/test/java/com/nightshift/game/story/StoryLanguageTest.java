package com.nightshift.game.story;

import com.nightshift.game.Headless;
import com.nightshift.game.res.Lang;
import com.nightshift.game.res.Lang.Language;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The three languages of the game (Russian, English, Turkish) really work.
 * The story is written in Russian right in the code; assets/i18n/story_en.txt and story_tr.txt hold its translation.
 * If someone changes a Russian line in the code and forgets the translation, these tests say which line it is.
 */
class StoryLanguageTest {

    @BeforeAll
    static void startLibGdx() {
        Headless.start();
    }

    @AfterEach
    void backToRussian() {
        Lang.use(Language.RU);                  // остальные тесты написаны под русский
    }

    /** Every Russian line in the game's code has a translation in every language. */
    @Test
    void everyRussianLineInTheCodeIsTranslated() throws IOException {
        Set<String> lines = russianLinesInCode();
        assertTrue(lines.size() > 800, "found only " + lines.size() + " lines - is the code where the test looks?");
        for (Language language : new Language[]{Language.EN, Language.TR}) {
            Lang.use(language);
            List<String> missing = new ArrayList<>();
            for (String line : lines) if (hasRussian(Lang.story(line))) missing.add(line);
            assertTrue(missing.isEmpty(), language + ": no translation for " + missing.size() + " lines:\n" + String.join("\n", missing));
        }
    }

    /** A whole story played in English and in Turkish: not one Russian letter on the screen. */
    @Test
    void theStoryPlaysWithoutRussianInEnglishAndTurkish() throws Exception {
        for (Language language : new Language[]{Language.EN, Language.TR}) {
            Lang.use(language);
            List<String> russian = new ArrayList<>();
            for (long seed = 1; seed <= 6; seed++) {
                PlaythroughTest.Run run = PlaythroughTest.play(seed, Integer.MAX_VALUE);
                for (String text : run.shown) if (hasRussian(text)) russian.add(text);
            }
            assertTrue(russian.isEmpty(), language + ": Russian on the screen:\n" + String.join("\n", russian));
        }
    }

    /** On a computer set to Russian, English used to come out Russian: libGDX fell back to the system's language. */
    @Test
    @SuppressWarnings("deprecation")          // new Locale("ru"): так же, как в самой игре (Lang.use)
    void englishIsEnglishOnARussianComputer() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("ru"));
            Lang.use(Language.EN);
            assertEquals("New game", Lang.t("menu.new"));
            Lang.use(Language.TR);
            assertEquals("Yeni oyun", Lang.t("menu.new"));
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void everyLanguageHasItsOwnTitle() {
        Set<String> titles = new LinkedHashSet<>();
        for (Language language : Language.values()) {
            Lang.use(language);
            titles.add(Lang.t("menu.title"));
        }
        assertEquals(Language.values().length, titles.size(), titles.toString());
    }

    /** Like Yandex Games: players whose language the game lacks get Russian (be, kk, uk, uz) or English (the rest). */
    @Test
    void aPlayerWithAnotherLanguageGetsRussianOrEnglish() {
        assertEquals(Language.RU, Language.forPlayer("ru"));
        assertEquals(Language.TR, Language.forPlayer("tr"));
        assertEquals(Language.EN, Language.forPlayer("en"));
        assertEquals(Language.RU, Language.forPlayer("kk"));
        assertEquals(Language.RU, Language.forPlayer("be"));
        assertEquals(Language.RU, Language.forPlayer("uk"));
        assertEquals(Language.RU, Language.forPlayer("uz"));
        assertEquals(Language.EN, Language.forPlayer("de"));
        assertEquals(Language.EN, Language.forPlayer(null));
    }

    @Test
    void numbersAreFilledIn() {
        Lang.use(Language.EN);
        assertEquals("Night 3 · November 6", Lang.story("Ночь {0} · {1} ноября", 3, 6));
        Lang.use(Language.RU);
        assertEquals("Ночь 3 · 6 ноября", Lang.story("Ночь {0} · {1} ноября", 3, 6));
        assertNotEquals(Lang.story("Пломбир"), Lang.story("Рыжий кот"));
    }

    // ---------------------------------------------------------------- finding the Russian lines in the code

    /** Every line of every string in the game's code that has Russian letters ("a" + "b" glued, texts split by \n). */
    private static Set<String> russianLinesInCode() throws IOException {
        Path code = Paths.get("../core/src/main/java");          // тесты запускаются из папки assets
        Set<String> lines = new LinkedHashSet<>();
        List<Path> files;
        try (Stream<Path> all = Files.walk(code)) {
            files = all.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        for (Path file : files) {
            if (file.getFileName().toString().equals("Lang.java")) continue;      // названия языков и примеры в комментариях
            String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            for (String literal : literals(source)) {
                for (String line : literal.split("\n", -1)) if (hasRussian(line)) lines.add(line);
            }
        }
        return lines;
    }

    /** The string literals of a Java file, skipping comments; "a" + "b" become one string. */
    private static List<String> literals(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder current = null;
        int afterLast = -1, i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '/' && s.startsWith("//", i)) {
                while (i < s.length() && s.charAt(i) != '\n') i++;
            } else if (c == '/' && s.startsWith("/*", i)) {
                i = s.indexOf("*/", i + 2) + 2;
            } else if (c == '\'') {
                i += s.charAt(i + 1) == '\\' ? 4 : 3;               // 'x' или '\n'
            } else if (c == '"') {
                int start = i++;
                StringBuilder text = new StringBuilder();
                while (s.charAt(i) != '"') {
                    char d = s.charAt(i++);
                    if (d == '\\') {
                        char e = s.charAt(i++);
                        text.append(e == 'n' ? '\n' : e);
                    } else {
                        text.append(d);
                    }
                }
                i++;
                boolean glued = current != null && s.substring(afterLast, start).trim().equals("+");
                if (glued) {
                    current.append(text);
                } else {
                    if (current != null) out.add(current.toString());
                    current = text;
                }
                afterLast = i;
            } else {
                i++;
            }
        }
        if (current != null) out.add(current.toString());
        return out;
    }

    private static boolean hasRussian(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 'А' && c <= 'я') || c == 'Ё' || c == 'ё') return true;
        }
        return false;
    }
}
