package com.nightshift.game.story;

import com.nightshift.game.AutoControls;
import com.nightshift.game.Headless;
import com.nightshift.game.MapPreferences;
import com.nightshift.game.Shop;
import com.nightshift.game.people.Walker;
import com.nightshift.game.world.Fixture;
import com.nightshift.game.world.Product;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Plays the whole story many times without a window, like a player who stands behind the register,
 * serves everyone and answers at random; now and then they go to the back door, the phone or the locker.
 * Checks that every playthrough reaches an ending, that no scene leads to a node it doesn't have,
 * and that a saved night loads back the same.
 */
class PlaythroughTest {
    private static final float STEP = 1 / 20f;          // 20 кадров в секунду
    private static final int MAX_STEPS = 600_000;       // 13 ночей — примерно 50 тысяч кадров; это запас

    @BeforeAll
    static void startLibGdx() {
        Headless.start();
    }

    /** What one playthrough went through. */
    static final class Run {
        final Shop shop;
        final MapPreferences save = new MapPreferences();
        final Set<String> scenes = new LinkedHashSet<>();
        final List<String> brokenLinks = new ArrayList<>();
        /** Every text the screen showed during scenes: lines, names, choices (StoryLanguageTest looks here). */
        final Set<String> shown = new LinkedHashSet<>();

        Run() {
            shop = new Shop(Headless.art(), Headless.sounds(), new AutoControls(), save, true);
        }

        String ending() {
            for (String id : scenes) if (id.startsWith("end_")) return id.substring(4).toUpperCase();
            return null;
        }
    }

    @Test
    void everyRandomPlaythroughReachesAnEnding() throws Exception {
        Map<String, Integer> endings = new TreeMap<>();
        Set<String> allScenes = new LinkedHashSet<>();
        for (long seed = 1; seed <= 40; seed++) {
            Run run = play(seed, Integer.MAX_VALUE);
            assertTrue(run.brokenLinks.isEmpty(), "seed " + seed + ": " + run.brokenLinks);
            assertEquals(Shop.Phase.FINISHED, run.shop.getPhase(), "seed " + seed + " got stuck on night " + run.shop.getNight());
            String ending = run.ending();
            assertTrue(ending != null, "seed " + seed + " finished without an ending scene");
            endings.merge(ending, 1, Integer::sum);
            allScenes.addAll(run.scenes);
        }
        // не проверка, а сводка: видно, до каких концовок дошёл случайный игрок и сколько сцен он увидел
        System.out.println("Endings reached: " + endings + ", different scenes played: " + allScenes.size());
    }

    @Test
    void aSavedNightLoadsBackTheSame() throws Exception {
        Run run = play(7, 4);                           // доиграли до начала 4-й ночи: в этот момент игра сохранилась
        assertEquals(4, run.shop.getNight());

        Shop loaded = new Shop(Headless.art(), Headless.sounds(), new AutoControls(), run.save, true);
        loaded.loadGame();
        loaded.beginStoryNight();

        Shop shop = run.shop;
        assertEquals(shop.getNight(), loaded.getNight());
        assertEquals(shop.getMoney(), loaded.getMoney());
        assertEquals(names(shop.getCargo()), names(loaded.getCargo()), "boxes waiting to be carried");
        assertEquals(names(shop.getIncoming()), names(loaded.getIncoming()), "boxes the truck brings");
        assertEquals(stocks(shop), stocks(loaded), "goods on shelves and boxes on racks");
        StoryState a = shop.getStory().state(), b = loaded.getStory().state();
        for (StoryState.Stat stat : StoryState.Stat.values()) assertEquals(a.get(stat), b.get(stat), stat.name());
        for (StoryState.Clue clue : StoryState.Clue.values()) assertEquals(a.where(clue), b.where(clue), clue.name());
    }

    // ---------------------------------------------------------------- the player

    /** Plays with this seed until the story is over, or until night {@code untilNight} begins. */
    static Run play(long seed, int untilNight) throws Exception {
        MathUtils.random.setSeed(seed);                 // покупатели, гости — всё случайное в игре повторяется
        Random choices = new Random(seed);
        Run run = new Run();
        Shop shop = run.shop;
        shop.saveGame();                                // как «Новая игра» в меню
        shop.beginStoryNight();
        Story story = shop.getStory();

        for (int step = 0; step < MAX_STEPS; step++) {
            if (shop.getPhase() == Shop.Phase.FINISHED) return run;
            if (shop.getNight() >= untilNight && shop.getPhase() == Shop.Phase.TITLE) return run;

            if (story.isBusy()) {
                Scene scene = story.getScene();
                if (run.scenes.add(scene.getId())) checkLinks(scene, run.brokenLinks);
                remember(story, run.shown);
                story.tick(STEP);
                if (!story.isBusy()) continue;
                Array<Scene.Choice> open = story.getChoices();
                if (open.size > 0) story.choose(choices.nextInt(open.size));
                else story.advance();
                continue;
            }
            if (shop.getDialogue() != null) {           // постоянный гость у кассы: ответить и отпустить
                if (shop.getDialogue().getChosen() == null) shop.choose(choices.nextInt(3));
                else shop.closeDialogue();
                continue;
            }
            followTheOwner(shop);
            if (shop.getPhase() == Shop.Phase.SHIFT && choices.nextInt(500) == 0) {
                // иногда игрок отходит от кассы: задняя дверь с котом, телефон владельцу, шкафчик
                switch (choices.nextInt(3)) {
                    // в ночи 12–13 у двери можно сбежать (концовка K): случайный игрок делал это слишком часто,
                    // и до других концовок почти не доходил. Поэтому в последние ночи к двери не ходим
                    case 0: if (shop.getNight() < 12) story.openGate(); break;
                    case 1: story.callOwner(); break;
                    default: if (story.hubPrompt() != null) story.openHub(); break;
                }
                continue;
            }
            shop.getPlayer().setDir(Walker.UP);         // стоит за кассой лицом к ней и жмёт E
            shop.update(STEP);
        }
        fail("seed " + seed + ": the story didn't end in " + MAX_STEPS + " frames (night " + shop.getNight() + ")");
        return run;
    }

    /** What the screen shows right now in the scene: who speaks, the line, the answer, the choices, the guest's name. */
    private static void remember(Story story, Set<String> shown) {
        Scene.Node node = story.getNode();
        if (node == null) return;
        if (node.getSpeaker() != null) shown.add(node.getSpeaker());
        if (node.getText() != null) shown.add(node.getText());
        if (story.getEcho() != null) shown.add(story.getEcho());
        for (Scene.Choice c : story.getChoices()) shown.add(c.getText());
        if (story.getGuest() != null && story.getGuest().getDisplayName() != null) {
            shown.add(com.nightshift.game.res.Lang.story(story.getGuest().getDisplayName()));
        }
    }

    /**
     * Night 1: the owner shows the shop and waits until the cashier comes up to him. The test player never walks,
     * so he "comes up" at once: the owner's next words start right away.
     */
    private static void followTheOwner(Shop shop) throws Exception {
        Field field = Shop.class.getDeclaredField("guideReached");
        field.setAccessible(true);
        Runnable reached = (Runnable) field.get(shop);
        if (reached == null) return;
        field.set(shop, null);
        reached.run();
    }

    /** Every "go to" of every node and choice leads to a node that exists (or ends the scene). */
    private static void checkLinks(Scene scene, List<String> broken) {
        for (Scene.Node node : scene.nodes()) {
            String next = node.getNext();
            if (next != null && !next.equals(Scene.END) && !scene.has(next)) {
                broken.add(scene.getId() + ": node " + node.getId() + " -> " + next);
            }
            for (Scene.Choice choice : node.getChoices()) {
                String to = choice.getNext();
                if (to == null || (!to.equals(Scene.END) && !scene.has(to))) {
                    broken.add(scene.getId() + ": choice «" + choice.getText() + "» -> " + to);
                }
            }
        }
    }

    // ---------------------------------------------------------------- comparing two shops

    private static String names(Array<Product> products) {
        StringBuilder text = new StringBuilder();
        for (Product p : products) text.append(p.name()).append(' ');
        return text.toString();
    }

    private static String stocks(Shop shop) {
        StringBuilder text = new StringBuilder();
        for (Fixture f : shop.getMainRoom().getFixtures()) if (f.getKind() == Fixture.Kind.SHELF) text.append(f.getStock()).append(',');
        text.append(" | ");
        for (Fixture f : shop.getColdRoom().getFixtures()) if (f.getKind() == Fixture.Kind.SHELF) text.append(f.getStock()).append(',');
        text.append(" | ");
        for (Fixture f : shop.getWarehouse().getFixtures()) if (f.getKind() == Fixture.Kind.RACK) text.append(f.getStock()).append(',');
        return text.toString();
    }
}
