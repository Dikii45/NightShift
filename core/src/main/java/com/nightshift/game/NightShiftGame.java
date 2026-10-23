package com.nightshift.game;

import com.nightshift.game.people.Customer;
import com.nightshift.game.people.Player;
import com.nightshift.game.people.Stocker;
import com.nightshift.game.people.Visitor;
import com.nightshift.game.people.Walker;
import com.nightshift.game.res.Art;
import com.nightshift.game.res.Lang;
import com.nightshift.game.res.Sounds;
import com.nightshift.game.story.Scene;
import com.nightshift.game.story.Story;
import com.nightshift.game.world.Fixture;
import com.nightshift.game.world.MainRoom;
import com.nightshift.game.world.Product;
import com.nightshift.game.world.Room;
import com.nightshift.game.world.Upgrade;
import com.nightshift.game.world.Warehouse;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms.
 * Draws the shop and the HUD, and runs the screens around the game: the menu, the pause and the talks with guests.
 */
public class NightShiftGame extends ApplicationAdapter {
    private static final int T = Room.T;
    private static final Color GREEN = Color.valueOf("7bd36b"), YELLOW = Color.valueOf("f2c94c"),
        RED = Color.valueOf("e5533d");
    /** How close the camera comes during a talk at the register: 0.45 is about twice as close. */
    private static final float TALK_ZOOM = 0.45f;

    /** The buttons of the main menu and the pause menu. */
    private enum MenuItem { CONTINUE, NEW_GAME, STORY_CONTINUE, STORY_NEW, SOUND, LANGUAGE, EXIT, RESUME, MAIN_MENU }

    /** Where the game runs: a computer, or Yandex Games in a browser (see Platform). */
    private final Platform platform;
    /** An ad between nights is on screen: the game waits. */
    private boolean adPlaying;
    // что мы последний раз сообщили платформе: играет ли игрок и какая ночь (0 — в меню)
    private boolean wasPlaying;
    private int lastNight;

    /** On a computer: no platform tricks. */
    public NightShiftGame() {
        this(new Platform() {
        });
    }

    public NightShiftGame(Platform platform) {
        this.platform = platform;
    }

    private SpriteBatch batch;
    private Art art;
    private Sounds sounds;
    private Controls controls;
    /** The game being played, or null while in the main menu. */
    private Shop shop;
    /** A shop that is never played: it is only drawn behind the main menu. */
    private Shop backdrop;
    /** The shop on screen this frame: the game, or the backdrop behind the menu. */
    private Shop world;
    /** settings — звук и язык; savePrefs — обычная игра; storyPrefs — сюжет (свой файл, чтобы игры не мешали друг другу). */
    private Preferences savePrefs, settings, storyPrefs;
    /** The shop is drawn at a small fixed resolution and scaled up, which keeps pixels crisp. */
    private Viewport worldView;
    /** Text is drawn in real screen pixels. */
    private Viewport hudView;
    private BitmapFont font;
    /** Makes letters from the font file as they are needed; kept alive while the font is used. */
    private FreeTypeFontGenerator fontGenerator;
    private final GlyphLayout layout = new GlyphLayout();
    private final Array<Walker> walkers = new Array<>();
    private final Vector2 tmp = new Vector2();
    private final Rectangle rect = new Rectangle();
    private float ui = 1;
    /**
     * How many times the 16-pixel font is enlarged. Only whole numbers, so every font pixel stays a sharp square:
     * 1 on a 720p window, 2 on a 1080p phone.
     */
    private float fs = 1;
    /** The width of the widest menu label, so every button fits its text in any language. */
    private float menuTextWidth;

    // меню и пауза
    private boolean paused, confirmNew, confirmStory;
    private int menuIndex, choiceIndex;
    private final Array<MenuItem> menu = new Array<>();


    //для мигания улучшалки (пока что логичнее всего сюда засунуть)
    private float glowTime;
    private static final int[] PULSE = {0, 1, 2, 3, 2, 1};

    @Override
    public void create() {
        batch = new SpriteBatch();
        art = new Art();
        controls = new Controls(platform.touchScreen());
        // настройки (звук) и сохранение — разные файлы: «Новая игра» стирает сохранение, но не настройки
        settings = Gdx.app.getPreferences("nightshift-settings");
        savePrefs = Gdx.app.getPreferences("nightshift-save");
        storyPrefs = Gdx.app.getPreferences("nightshift-story");
        sounds = new Sounds(settings.getBoolean("sound", true));
        // язык: выбранный раньше в меню; при первом запуске — язык игрока на Яндексе, а если его нет — язык системы.
        // Языка игрока нет в игре — как на Яндексе: Беларусь, Казахстан, Украина, Узбекистан — русский, остальные — английский
        Lang.Language language = Lang.Language.byCode(settings.getString("language", ""));
        if (language == null && platform.language() != null) language = Lang.Language.forPlayer(platform.language());
        Lang.use(language != null ? language : Lang.fromSystem());
        backdrop = new Shop(art, sounds, controls, savePrefs);
        worldView = new FitViewport(Room.COLS * T, Room.ROWS * T);
        hudView = new ScreenViewport();
        font = createFont();
        Gdx.input.setCatchKey(Input.Keys.BACK, true);       // кнопка «Назад» на Android — пауза, а не выход из игры
        platform.gameReady();                               // всё загружено: Яндекс убирает свою полоску загрузки
    }

    /**
     * The pixel font GNU Unifont: it has Latin, Cyrillic, Chinese, Japanese and Korean letters.
     * The file holds tens of thousands of letters, so they are not all made at once: "incremental" makes
     * each letter the first time it is drawn. Size 16 is the font's own pixel size; "mono" keeps the pixels sharp.
     */
    private BitmapFont createFont() {
        fontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/unifont.otf"));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 16;
        parameter.mono = true;
        parameter.incremental = true;
        parameter.minFilter = Texture.TextureFilter.Nearest;
        parameter.magFilter = Texture.TextureFilter.Nearest;
        BitmapFont generated = fontGenerator.generateFont(parameter);
        generated.setUseIntegerPositions(true);
        return generated;
    }

    @Override
    public void resize(int width, int height) {
        worldView.update(width, height, true);
        hudView.update(width, height, true);
        ui = Math.max(1, Math.round(height / 360f));
        fs = Math.max(1, Math.round(ui * 0.6f));
    }

    /** The phone went to the background, or the browser tab was hidden: pause the night and keep quiet. */
    @Override
    public void pause() {
        if (shop != null) paused = true;
        sounds.suspend();
    }

    /** Back on screen: the music goes on (the night stays on pause until the player resumes it). */
    @Override
    public void resume() {
        if (!adPlaying) sounds.unsuspend();
    }

    //главная магия) каждые 60 кадров вызывается этот метод
    @Override
    public void render() {
        float delta = Math.min(Gdx.graphics.getDeltaTime(), 1 / 20f);
        controls.update(hudView, ui);
        sounds.update(delta);                               // музыка: плавный переход между треками

        // идёт реклама между ночами: игра стоит, только рисуем последний кадр
        if (adPlaying) {
            controls.consume();
            draw(delta);
            return;
        }

        // сначала экраны поверх игры: меню, пауза, разговор. Потом — сама игра, если она не стоит
        if (shop == null || paused) {
            updateMenu();
        } else if (controls.pause()) {
            paused = true;
            menuIndex = 0;
            controls.consume();
            sounds.play(Sounds.Sfx.CLICK);
        } else if (shop.getStory() != null && shop.getStory().isBusy()) {
            updateStory(delta);
        } else if (shop.getDialogue() != null) {
            updateDialogue();
        }
        if (shop != null && !paused) shop.update(delta);
        // сюжет дошёл до конца: сохранение сюжета больше не нужно, возвращаемся в главное меню
        if (shop != null && shop.getPhase() == Shop.Phase.FINISHED) {
            storyPrefs.clear();
            storyPrefs.flush();
            platform.saved();
            shop = null;
            menuIndex = 0;
        }
        watchPlatform();
        draw(delta);
    }

    /**
     * Tells the platform what is going on: whether the player is playing right now, and when a new night begins.
     * A new night means the game has just saved itself, and it is a good moment for a short ad break:
     * the previous night is over, the next one hasn't started yet (its title screen is on).
     */
    private void watchPlatform() {
        boolean playing = shop != null && !paused;
        if (playing != wasPlaying) {
            wasPlaying = playing;
            platform.gameplay(playing);
        }
        int night = shop != null ? shop.getNight() : 0;
        if (night != lastNight) {
            boolean nextNight = lastNight != 0 && night == lastNight + 1;
            lastNight = night;
            if (nextNight) {
                platform.saved();
                adPlaying = true;
                sounds.suspend();
                platform.gameplay(false);
                platform.adBreak(() -> {
                    adPlaying = false;
                    sounds.unsuspend();
                    wasPlaying = false;             // на следующем кадре снова скажем платформе, что играем
                });
            }
        }
    }

    private void draw(float delta) {
        world = shop != null ? shop : backdrop;
        updateCamera(delta);

        ScreenUtils.clear(0.08f, 0.06f, 0.06f, 1f);
        worldView.apply();
        batch.setProjectionMatrix(worldView.getCamera().combined);
        batch.begin();
        drawWorld();
        batch.end();

        hudView.apply();
        batch.setProjectionMatrix(hudView.getCamera().combined);
        batch.begin();
        drawHud();
        batch.end();
    }

    // ---------------------------------------------------------------- menu

    private void buildMenu() {
        menu.clear();
        if (shop == null) {
            // в игре остался только сюжет; обычный режим (CONTINUE / NEW_GAME) из меню убран, но код startGame не удалён
            if (Shop.hasSave(storyPrefs)) menu.add(MenuItem.STORY_CONTINUE);
            menu.add(MenuItem.STORY_NEW);
            menu.add(MenuItem.SOUND);
            menu.add(MenuItem.LANGUAGE);
            // на телефоне из игры выходят кнопкой «Домой», а в браузере (Яндекс Игры) кнопка «Выход» запрещена
            if (!controls.touchScreen && platform.canExit()) menu.add(MenuItem.EXIT);
        } else {
            menu.add(MenuItem.RESUME);
            menu.add(MenuItem.SOUND);
            menu.add(MenuItem.LANGUAGE);
            menu.add(MenuItem.MAIN_MENU);
        }
        menuIndex = MathUtils.clamp(menuIndex, 0, menu.size - 1);
        font.getData().setScale(fs);
        menuTextWidth = 0;
        for (MenuItem item : menu) {
            layout.setText(font, label(item));
            menuTextWidth = Math.max(menuTextWidth, layout.width);
        }
    }

    private String label(MenuItem item) {
        switch (item) {
            case CONTINUE: return Lang.t("menu.continue", savePrefs.getInteger("night", 1));
            case NEW_GAME: return Lang.t(confirmNew ? "menu.newConfirm" : "menu.new");
            // режим один, поэтому кнопки — обычные «Продолжить» и «Новая игра» (они переведены на все языки)
            case STORY_CONTINUE: return Lang.t("menu.continue", storyPrefs.getInteger("night", 1));
            case STORY_NEW: return Lang.t(confirmStory ? "menu.newConfirm" : "menu.new");
            case SOUND: return Lang.t(sounds.isEnabled() ? "menu.soundOn" : "menu.soundOff");
            case LANGUAGE: return Lang.t("menu.language", Lang.current().getTitle());
            case EXIT: return Lang.t("menu.exit");
            case RESUME: return Lang.t("menu.resume");
            default: return Lang.t("menu.main");
        }
    }

    private void updateMenu() {
        buildMenu();
        if (controls.pause()) {
            if (shop != null) activate(MenuItem.RESUME);     // ещё раз Esc / «Назад» — вернуться в игру
            else if (platform.canExit()) Gdx.app.exit();
            return;
        }
        if (controls.menuUp()) menuIndex = (menuIndex + menu.size - 1) % menu.size;
        if (controls.menuDown()) menuIndex = (menuIndex + 1) % menu.size;
        Vector2 tap = controls.tap();
        if (tap != null) {
            for (int i = 0; i < menu.size; i++) {
                if (menuButton(i).contains(tap)) {
                    menuIndex = i;
                    activate(menu.get(i));
                    return;
                }
            }
        } else if (controls.confirm()) {
            activate(menu.get(menuIndex));
        }
    }

    private void activate(MenuItem item) {
        sounds.play(Sounds.Sfx.CLICK);
        switch (item) {
            case CONTINUE:
                startGame(false);
                break;
            case NEW_GAME:
                // сохранение есть — сначала переспрашиваем, чтобы случайно не стереть прогресс
                if (Shop.hasSave(savePrefs) && !confirmNew) confirmNew = true;
                else startGame(true);
                break;
            case STORY_CONTINUE:
                startStory(false);
                break;
            case STORY_NEW:
                if (Shop.hasSave(storyPrefs) && !confirmStory) confirmStory = true;
                else startStory(true);
                break;
            case SOUND:
                sounds.setEnabled(!sounds.isEnabled());
                settings.putBoolean("sound", sounds.isEnabled());
                settings.flush();
                platform.saved();
                break;
            case LANGUAGE:
                // следующий язык по кругу; все тексты сразу берутся из нового файла, перезапускать игру не нужно
                Lang.use(Lang.current().next());
                settings.putString("language", Lang.current().getCode());
                settings.flush();
                platform.saved();
                break;
            case EXIT:
                Gdx.app.exit();
                break;
            case RESUME:
                paused = false;
                break;
            case MAIN_MENU:
                // прогресс сохранён в начале ночи, поэтому эту ночь потом придётся начать заново
                shop = null;
                paused = false;
                menuIndex = 0;
                break;
        }
        controls.consume();
    }

    private void startGame(boolean fresh) {
        shop = new Shop(art, sounds, controls, savePrefs);
        if (fresh) {
            savePrefs.clear();
            shop.saveGame();
        } else {
            shop.loadGame();
        }
        confirmNew = false;
        paused = false;
        menuIndex = 0;
    }

    /** The story "The last customer": the same shop, its own save, and the story on top. */
    private void startStory(boolean fresh) {
        shop = new Shop(art, sounds, controls, storyPrefs, true);
        if (fresh) {
            storyPrefs.clear();
            shop.saveGame();
        } else {
            shop.loadGame();
        }
        shop.beginStoryNight();
        confirmStory = false;
        confirmNew = false;
        paused = false;
        menuIndex = 0;
        choiceIndex = 0;
    }

    /** Where menu button number i is on screen. */
    private Rectangle menuButton(int i) {
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight();
        // кнопки занимают место от середины экрана до низа; если их много — каждая чуть ниже, чтобы все влезли
        float top = h / 2 + 36 * ui, bottom = 30 * ui;
        float slot = Math.min(38 * ui, (top - bottom) / Math.max(1, menu.size)), bh = slot - 6 * ui;
        float bw = Math.min(w - 20 * ui, Math.max(300 * ui, menuTextWidth + 40 * ui));     // шире, если текст длинный
        return rect.set(w / 2 - bw / 2, top - (i + 1) * slot + 3 * ui, bw, bh);
    }

    // ---------------------------------------------------------------- talking to a guest

    private void updateDialogue() {
        Shop.Dialogue talk = shop.getDialogue();
        if (talk.getChosen() == null) {
            int count = talk.getVisitor().getChoices().length;
            for (int i = 0; i < count; i++) if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) choose(i);
            if (controls.menuUp()) choiceIndex = (choiceIndex + count - 1) % count;
            if (controls.menuDown()) choiceIndex = (choiceIndex + 1) % count;
            Vector2 tap = controls.tap();
            if (tap != null) {
                for (int i = 0; i < count; i++) if (choiceButton(i, count).contains(tap)) choose(i);
            } else if (controls.confirm()) {
                choose(choiceIndex);
            }
        } else if (controls.confirm() || controls.use()) {
            // гость ответил — платит и уходит; нажатие «съедаем», чтобы касса не пробила следующего тем же нажатием
            shop.closeDialogue();
            controls.consume();
        }
    }

    private void choose(int index) {
        shop.choose(index);
        choiceIndex = 0;
        controls.consume();
    }

    // ---------------------------------------------------------------- a scene of the story

    /** Where the answers of the story scene were drawn last frame: taps are checked against them. */
    private final Array<Rectangle> storyButtons = new Array<>();
    private static final Color NARRATION = Color.valueOf("d8cfc0");

    /** A line of the story: "go on" with E or a tap; or pick an answer (number keys, arrows + E, or a tap). */

    private void updateStory(float delta) {
        Story story = shop.getStory();
        story.tick(delta);                                  // выбор с таймером (звонок 112) делается сам
        if (!story.isBusy()) return;
        int count = story.getChoices().size;
        if (count > 0) {
            choiceIndex = MathUtils.clamp(choiceIndex, 0, count - 1);
            for (int i = 0; i < Math.min(count, 9); i++) {
                if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                    pickStory(i);
                    return;
                }
            }
            if (controls.menuUp()) choiceIndex = (choiceIndex + count - 1) % count;
            if (controls.menuDown()) choiceIndex = (choiceIndex + 1) % count;
            Vector2 tap = controls.tap();
            if (tap != null) {
                for (int i = 0; i < Math.min(count, storyButtons.size); i++) {
                    if (storyButtons.get(i).contains(tap)) {
                        pickStory(i);
                        return;
                    }
                }
            } else if (controls.confirm()) {
                pickStory(choiceIndex);
            }
        } else if (controls.confirm() || controls.use()) {
            story.advance();
            choiceIndex = 0;
            controls.consume();
        }
    }

    private void pickStory(int index) {
        shop.getStory().choose(index);
        choiceIndex = 0;
        sounds.play(Sounds.Sfx.CLICK);
        controls.consume();
    }

    private float measure(String s, float width) {
        layout.setText(font, s, Color.WHITE, width, Align.left, true);
        return layout.height;
    }

    private float choiceHeight(String label, float width) {
        return Math.max(22 * ui, measure(label, width - 16 * ui) + 10 * ui);
    }

    private float choicesHeight(Array<Scene.Choice> choices, float width) {
        float total = 0;
        for (int i = 0; i < choices.size; i++) total += choiceHeight((i + 1) + ". " + choices.get(i).getText(), width) + 4 * ui;
        return total;
    }

    /** The answers, one under another from {@code top} down; long ones wrap. Remembers where they are for taps. */
    private void drawChoices(Array<Scene.Choice> choices, float x, float top, float width) {
        while (storyButtons.size < choices.size) storyButtons.add(new Rectangle());
        float y = top;
        for (int i = 0; i < choices.size; i++) {
            String label = (i + 1) + ". " + choices.get(i).getText();
            float bh = choiceHeight(label, width), textH = measure(label, width - 16 * ui);
            storyButtons.get(i).set(x, y - bh, width, bh);
            boolean selected = i == choiceIndex && !controls.touchScreen;
            batch.setColor(selected ? 0.45f : 0.22f, selected ? 0.33f : 0.17f, selected ? 0.12f : 0.12f, 1f);
            batch.draw(art.pixel, x, y - bh, width, bh);
            batch.setColor(Color.WHITE);
            wrapped(label, x + 8 * ui, y - (bh - textH) / 2, width - 16 * ui, selected ? Shop.GOOD : Color.WHITE);
            y -= bh + 4 * ui;
        }
    }

    private void drawStory(Story story) {
        Scene.Node node = story.getNode();
        if (node == null) return;
        Array<Scene.Choice> choices = story.getChoices();
        String speaker = node.getSpeaker(), echo = story.getEcho(), text = node.getText();
        Color color = speaker == null ? NARRATION : Color.WHITE;
        String hint = Lang.t(controls.touchScreen ? "talk.tap" : "talk.key");
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight(), pad = 8 * ui;

        if (story.getScene().getMode() == Scene.Mode.SCREEN) {
            // свой тёмный экран: мысли, письмо, телефон, воспоминание, концовка
            batch.setColor(0.03f, 0.025f, 0.03f, 0.94f);
            batch.draw(art.pixel, 0, 0, w, h);
            batch.setColor(Color.WHITE);
            // письмо Михаила — не строчками на тёмном экране, а белым листом с чернилами
            if (Lang.story(Story.LETTER_FROM).equals(speaker) && choices.size == 0) {
                drawLetter(text, hint);
                return;
            }
            float colW = Math.min(w - 40 * ui, 640 * ui), x = w / 2 - colW / 2;
            float total = (speaker != null ? 24 * ui : 0) + (echo != null ? measure(echo, colW) + 12 * ui : 0)
                + measure(text, colW) + 18 * ui + (choices.size > 0 ? choicesHeight(choices, colW) : 20 * ui);
            float y = Math.min(h - 30 * ui, h / 2 + total / 2);       // блок по центру, но не выше края экрана
            if (speaker != null) {
                text(speaker, x, y, Shop.GOOD, Align.left);
                y -= 24 * ui;
            }
            if (echo != null) y -= wrapped(Lang.t("talk.you", echo), x, y, colW, Color.GRAY) + 12 * ui;
            y -= wrapped(text, x, y, colW, color) + 18 * ui;
            if (choices.size > 0) drawChoices(choices, x, y, colW);
            else text(hint, w / 2, Math.max(20 * ui, y - 10 * ui), Color.GRAY, Align.center);
            return;
        }

        // разговор у кассы: окно внизу экрана, слева портрет гостя
        Customer guest = story.getGuest();
        float bx = pad, bw = w - 2 * pad;
        float textX = bx + (guest != null ? 80 * ui : 14 * ui), textW = bx + bw - textX - 10 * ui;
        float content = 30 * ui + (echo != null ? measure(echo, textW) + 10 * ui : 0) + measure(text, textW) + 12 * ui
            + (choices.size > 0 ? choicesHeight(choices, textW) : 22 * ui) + 10 * ui;
        float bh = Math.min(h - 40 * ui, Math.max(150 * ui, content));
        batch.setColor(0.1f, 0.07f, 0.06f, 1f);
        batch.draw(art.pixel, bx, pad, bw, bh);
        batch.setColor(Shop.GOOD);
        batch.draw(art.pixel, bx, pad + bh - 2 * ui, bw, 2 * ui);
        batch.setColor(Color.WHITE);
        if (guest != null) drawPortrait(guest, bx, pad + bh);
        float y = pad + bh - 10 * ui;
        if (speaker != null) text(speaker, textX, y, Shop.GOOD, Align.left);
        y -= 22 * ui;
        if (echo != null) y -= wrapped(Lang.t("talk.you", echo), textX, y, textW, Color.LIGHT_GRAY) + 10 * ui;
        y -= wrapped(text, textX, y, textW, color) + 12 * ui;
        if (choices.size > 0) drawChoices(choices, textX, y, textW);
        else text(hint, bx + bw - 10 * ui, pad + 18 * ui, Color.GRAY, Align.right);
    }

    /** The dialogue box: along the bottom of the screen, under the zoomed-in register. */
    private Rectangle dialogueBox() {
        float w = hudView.getWorldWidth(), pad = 8 * ui;
        return rect.set(pad, pad, w - 2 * pad, 172 * ui);
    }

    /** Where answer number i is: stacked at the bottom of the dialogue box, the first one on top. */
    private Rectangle choiceButton(int i, int count) {
        Rectangle box = dialogueBox();
        float x = box.x + 80 * ui, bw = box.width - 90 * ui, bh = 22 * ui;
        return rect.set(x, box.y + 8 * ui + (count - 1 - i) * (bh + 3 * ui), bw, bh);
    }

    /** During a talk the camera slides in to the register; afterwards it slides back to the whole room. */
    private void updateCamera(float delta) {
        OrthographicCamera camera = (OrthographicCamera) worldView.getCamera();
        float zoom = 1, x = Room.COLS * T / 2f, y = Room.ROWS * T / 2f;
        Shop.Dialogue talk = shop != null ? shop.getDialogue() : null;
        // с кем говорим у кассы: особый гость или человек из сюжета
        Customer guest = talk != null ? talk.getGuest() : null;
        Story story = shop != null ? shop.getStory() : null;
        if (guest == null && story != null && story.isBusy() && story.getScene().getMode() == Scene.Mode.TALK) {
            guest = story.getGuest();
        }
        if (guest != null) {
            Player player = shop.getPlayer();
            zoom = TALK_ZOOM;
            x = (player.getX() + guest.getX()) / 2;
            // камера чуть ниже героев: снизу экрана окно диалога, а герои должны быть видны над ним
            y = (player.getY() + guest.getY()) / 2 - Room.ROWS * T * zoom * 0.18f;
        }
        float k = Math.min(1, delta * 6);                   // плавно: каждый кадр проходим часть оставшегося пути
        camera.zoom += (zoom - camera.zoom) * k;
        camera.position.x += (x - camera.position.x) * k;
        camera.position.y += (y - camera.position.y) * k;
        camera.update();
    }

    // ---------------------------------------------------------------- world

    // рисуем ту комнату, где сейчас герой
    private void drawWorld() {
        Room room = world.getCurrentRoom();

        for (int ty = 0; ty < Room.ROWS; ty++) {
            for (int tx = 0; tx < Room.COLS; tx++) {
                TextureRegion region;
                switch (room.tile(tx, ty)) {
                    case 'w':
                        region = room.tile(tx, ty - 1) == 'w' ? room.getWallUpper() : room.getWallLower();
                        break;
                    case '#':
                        region = art.wallTop;
                        break;
                    case 'C':
                        region = art.coldDoor;          // закрытая дверь в холодильную комнату
                        break;
                    case 'o':
                        region = art.asphalt;           // улица за воротами склада
                        break;
                    default:
                        region = room.getFloor();       // у каждой комнаты свой пол
                        break;
                }
                // рисуем пол
                batch.draw(region, tx * T, ty * T);
            }
        }

        //рисуем двери (картинка двери шириной в две клетки, рисуем её у левой клетки "DD")
        for (int ty = 0; ty < Room.ROWS; ty++) {
            for (int tx = 0; tx < Room.COLS; tx++) {
                if (room.tile(tx, ty) == 'D' && room.tile(tx - 1, ty) != 'D') batch.draw(art.door, tx * T, ty * T);
                // проём на склад: под ним пол — значит он в верхней стене, рисуем дверь в рост; иначе он в нижней стене
                if (room.tile(tx, ty) == 'W' && room.tile(tx - 1, ty) != 'W') {
                    batch.draw(room.tile(tx, ty - 1) == '.' ? art.backDoor : art.doorway, tx * T, ty * T);
                }
            }
        }

        if (room == world.getMainRoom()) drawWindow();

        for (Room.Decal decal : room.getDecals()) batch.draw(decal.getRegion(), decal.getX(), decal.getY());

        // беспорядок на полу
        for (Shop.Spill spill : world.getSpills()) if (spill.getRoom() == room) batch.draw(art.puddle, spill.px(), spill.py());

        //рисуем квадратики(улучшалки)
        drawUpgradeSpot(room);



        //рисуем мебель
        for (Fixture f : room.getFixtures()) {
            if (f.isHidden()) continue;                     // сюжет: этот товар владелец ещё не завёз
            if (f.getKind() == Fixture.Kind.DOCK) {
                drawDock(f);
                continue;
            }
            // швабра у героя — в углу стоит пустое ведро
            boolean mopTaken = f.getKind() == Fixture.Kind.MOP && world.getPlayer().hasMop();
            batch.draw(mopTaken ? art.bucket : f.getTexture(), f.px(), f.py());

            if (f.getKind() == Fixture.Kind.SHELF) {
                for (int i = 0; i < f.getStock(); i++) batch.draw(icon(f.getProduct()), f.px() + 3 + i * 7, f.py() + 5);
                // табличка на столбике слева от ряда полок: видно, что здесь лежит, даже когда полка пустая.
                // докупленные полки стоят вплотную правее первой — у них слева полка, и таблички нет
                Fixture left = room.fixtureAt(f.getTx() - 1, f.getTy());
                if (left == null || left.getKind() != Fixture.Kind.SHELF) {
                    float signX = f.px() - T + 2, signY = f.py();      // табличка 13 пикселей — по середине клетки
                    batch.draw(art.shelfSign, signX, signY);
                    batch.draw(icon(f.getProduct()), signX + 2, signY + 5);
                }
            } else if (f.getKind() == Fixture.Kind.RACK) {
                batch.draw(icon(f.getProduct()), f.px() + 2, f.py() + 4);        // табличка: чей это стеллаж
                for (int i = 0; i < f.getStock(); i++) drawBox(f.getProduct(), f.px() + 13 + i * 11, f.py() + 2);
            } else if (f.getKind() == Fixture.Kind.DECOR && f.getProduct() != null) {
                batch.draw(icon(f.getProduct()), f.px() + 2, f.py() + 4);        // коробка с надписью (сюжет: «Тыквы»)
            }

        }

        // в шкафчике у кассы что-то есть (письмо, флешка, визитка) — над ним покачивается жёлтый «!»
        if (room == world.getMainRoom() && world.lockerHasSomething()) {
            Fixture locker = world.getMainRoom().getLocker();
            float bob = MathUtils.sin(glowTime * 4) * 1.5f, x = locker.px() + 7, y = locker.py() + 19 + bob;
            batch.setColor(0.1f, 0.07f, 0.06f, 1f);                 // тёмная обводка, чтобы «!» был виден на любом полу
            batch.draw(art.pixel, x - 1, y + 2, 4, 8);
            batch.draw(art.pixel, x - 1, y - 1, 4, 4);
            batch.setColor(YELLOW);
            batch.draw(art.pixel, x, y + 3, 2, 6);
            batch.draw(art.pixel, x, y, 2, 2);
            batch.setColor(Color.WHITE);
        }

        // сюжет: ночи 1-7 машина стоит у входа — её коробки видны в дверях
        if (room == world.getMainRoom() && world.truckAtFront()) {
            Array<Product> cargo = world.getCargo();
            for (int i = 0; i < Math.min(cargo.size, 2); i++) drawBox(cargo.get(i), (MainRoom.DOOR_COL + i) * T + 2, 2);
        }
        // сюжет: рыжий кот сидит на улице у служебной двери склада
        Story story = world.getStory();
        if (story != null && room == world.getWarehouse() && story.catAtDoor() && !world.truckAtGate()) {
            batch.draw(art.cat[Walker.LEFT][0], 21 * T + 2, 7 * T);
        }

        walkers.clear();
        if (shop != null) walkers.add(world.getPlayer());                                 // в меню героя за фоном не видно
        if (world.getStocker() != null && world.getStocker().getRoom() == room) walkers.add(world.getStocker());
        for (Customer c : world.getCustomers()) if (c.getRoom() == room) walkers.add(c);     // только покупатели этой комнаты
        walkers.sort((a, b) -> Float.compare(b.getY(), a.getY()));                                            //сортируем по y
        for (Walker w : walkers) batch.draw(art.shadow, Math.round(w.getX()) - 6, Math.round(w.getY()) - 3);          //рисуем тени
        for (Walker w : walkers) drawWalker(w);

        // шторка из полосок в открытом проходе — поверх персонажей, будто они проходят сквозь неё
        for (int ty = 0; ty < Room.ROWS; ty++) {
            for (int tx = 0; tx < Room.COLS; tx++) {
                if (room.tile(tx, ty) == 'P') batch.draw(art.strips, tx * T, ty * T);
            }
        }

    }

    /**
     * The shop window: the sky behind the glass goes from evening blue to deep night with stars and the moon,
     * and towards 06:00 to a warm sunrise. The colors are keyframes by the hour, blended in between.
     */
    private static final float[] SKY_HOURS = {0, 2, 6, 7, 8};                 // 22:00, 00:00, 04:00, 05:00, 06:00
    private static final Color[] SKY_TOP = {Color.valueOf("23285a"), Color.valueOf("080b20"), Color.valueOf("080b20"),
        Color.valueOf("34407a"), Color.valueOf("74a8e0")};
    private static final Color[] SKY_LOW = {Color.valueOf("4a3a6a"), Color.valueOf("141632"), Color.valueOf("141632"),
        Color.valueOf("e08a5a"), Color.valueOf("f5d08a")};
    private static final int[][] STARS = {{4, 18}, {9, 13}, {14, 20}, {24, 16}, {29, 21}, {33, 12}, {6, 9}, {27, 9}};
    private final Color skyTop = new Color(), skyLow = new Color(), band = new Color();

    private void drawWindow() {
        float clock = MathUtils.clamp(world.getClock(), 0, 8);
        sky(clock, SKY_TOP, skyTop);
        sky(clock, SKY_LOW, skyLow);
        float x = MainRoom.WINDOW_X, y = MainRoom.WINDOW_Y, glassY = y + 3, glassH = 21;
        int bands = 7;
        for (int b = 0; b < bands; b++) {                   // небо — полосками от горизонта (низ) к зениту (верх)
            batch.setColor(band.set(skyLow).lerp(skyTop, b / (bands - 1f)));
            batch.draw(art.pixel, x + 2, glassY + glassH * b / bands, 36, glassH / bands + 1);
        }
        float night = MathUtils.clamp(1 - (clock - 6) / 1.5f, 0, 1);      // к 06:00 звёзды и луна гаснут
        batch.setColor(1, 1, 0.9f, night);
        for (int[] star : STARS) batch.draw(art.pixel, x + 2 + star[0], glassY + star[1], 1, 1);
        batch.setColor(1, 0.97f, 0.8f, night);
        batch.draw(art.disc, x + 4 + 26 * clock / 8, glassY + 12 + 4 * MathUtils.sin(clock / 8 * MathUtils.PI), 5, 5);
        batch.setColor(Color.WHITE);
        batch.draw(art.windowFrame, x, y);
    }

    private static void sky(float clock, Color[] keys, Color out) {
        for (int i = 0; i < SKY_HOURS.length - 1; i++) {
            if (clock <= SKY_HOURS[i + 1]) {
                float t = (clock - SKY_HOURS[i]) / (SKY_HOURS[i + 1] - SKY_HOURS[i]);
                out.set(keys[i]).lerp(keys[i + 1], t);
                return;
            }
        }
        out.set(keys[keys.length - 1]);
    }

    private void drawUpgradeSpot(Room room) {


        glowTime += Gdx.graphics.getDeltaTime();
        int frame = PULSE[(int) (glowTime * 6) % PULSE.length];


        for (Upgrade upgrade : room.upgrades) {
            float x = upgrade.px();
            float y = upgrade.py();

            //рисуем центральную картинку
            if (upgrade.getProduct() != null) batch.draw(icon(upgrade.getProduct()), x + 4, y + 3);

            // мигает, если хватает денег (нажатие E обрабатывает Shop.interactUpgrade)
            if (world.getMoney() >= upgrade.getPrice()) {
                batch.draw(art.hireSpot[frame], x, y);
            } else {
                batch.draw(art.hireSpot[0], x, y);
            }

            // значок в углу: грузовик — это заказ доставки, «+» — улучшение
            if (upgrade.getKind() == Upgrade.Kind.ORDER) batch.draw(art.truckBadge, x + 7, y + 9);
            else batch.draw(art.plus, x + 9, y + 9);

        }

    }

    /** The warehouse gate: closed, or open with the truck behind it and its next boxes in the doorway. */
    private void drawDock(Fixture gate) {
        if (!world.truckAtGate()) {
            batch.draw(art.gateClosed, gate.px(), gate.py());
            return;
        }
        batch.draw(art.gateOpen, gate.px(), gate.py());
        // машина стоит за воротами, только пока выгружает; потом уезжает, а коробки остаются в проёме
        if (world.truckVisible()) batch.draw(art.truck, gate.px() + T, gate.py());
        Array<Product> cargo = world.getCargo();
        for (int i = 0; i < Math.min(cargo.size, gate.getH()); i++) drawBox(cargo.get(i), gate.px() + 2, gate.py() + 2 + i * T);
    }

    /** A box with the icon of what is inside; (x, y) is the bottom-left corner of the box. */
    private void drawBox(Product product, float x, float y) {
        batch.draw(art.box, x, y);
        batch.draw(icon(product), x + 2, y + 4);
    }

    private void drawWalker(Walker w) {
        int x = Math.round(w.getX()), y = Math.round(w.getY()), top = y + 19;
        batch.draw(w.frame(), x - Art.CHAR_W / 2, y - 1);
        if (w instanceof Player) {
            Player p = (Player) w;
            if (p.getCarrying() != null) drawBox(p.getCarrying(), x - 6, top - 1);
            if (p.hasMop()) batch.draw(art.mopHeld, x + 3, y - 2);     // швабра в руке, тряпкой к полу
        } else if (w instanceof Stocker) {                   // грузчик несёт коробку над головой, как герой
            Stocker s = (Stocker) w;
            if (s.getCarrying() != null) drawBox(s.getCarrying(), x - 6, top - 1);
        } else if (w instanceof Customer) {
            Customer c = (Customer) w;
            Customer.State state = c.getState();
            if (state == Customer.State.TO_SHELF || state == Customer.State.PICKING) {
                batch.draw(art.bubble, x - 6, top);
                batch.draw(icon(c.wish()), x - 4, top + 2);
            } else if ((state == Customer.State.TO_QUEUE || state == Customer.State.QUEUED) && !c.isGuest()) {
                // полоска терпения — только у обычных покупателей: гости ждут сколько угодно
                float left = Math.max(0, c.getPatience() / c.getMaxPatience());
                batch.setColor(0.1f, 0.07f, 0.06f, 1f);
                batch.draw(art.pixel, x - 7, top + 1, 14, 4);
                batch.setColor(left > 0.5f ? GREEN : left > 0.25f ? YELLOW : RED);
                batch.draw(art.pixel, x - 6, top + 2, 12 * left, 2);
                batch.setColor(Color.WHITE);
            }
        }
    }

    private TextureRegion icon(Product product) {
        return art.icons[product.ordinal()];
    }

    // ---------------------------------------------------------------- HUD

    private void drawHud() {
        font.getData().setScale(fs);
        if (shop == null) {
            drawMainMenu();
            return;
        }
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight(), pad = 8 * ui;
        Shop.Dialogue talk = shop.getDialogue();
        Story story = shop.getStory();
        boolean scene = story != null && story.isBusy();

        panel(0, h - 26 * ui, w, 26 * ui);
        text(Lang.t("hud.night", shop.getNight()) + "    " + shop.timeText(), pad, h - pad, Color.WHITE, Align.left);
        text("$" + shop.getMoney(), w - pad, h - pad, Shop.GOOD, Align.right);
        drawEnergy(w - pad, h - 26 * ui - pad);

        boolean closed = shop.isClosed();
        if ((shop.getPhase() == Shop.Phase.SHIFT || closed) && talk == null && !scene) {
            if (closed) drawClosed(w, h, pad);
            else if (shop.closing()) text(Lang.t("hud.closing"), w / 2, h - pad, Shop.BAD, Align.center);
            // машина уже уехала, коробки лежат и ждут: сколько их осталось. Времени больше нет — никто не торопит
            if (shop.truckAtFront()) {
                // сюжет, ночи 1-7: служебная дверь заперта, коробки стоят у входа
                text(Lang.story("Коробки у входа: {0}", shop.getCargo().size), w / 2, h - 26 * ui - pad, Shop.GOOD, Align.center);
            } else if (shop.isTruckHere()) {
                text(Lang.t("hud.truck", shop.getCargo().size), w / 2, h - 26 * ui - pad, Shop.GOOD, Align.center);
            }
            // на телефоне подсказка выше: внизу экрана джойстик и кнопки
            float y = controls.touchScreen ? 150 * ui : 14 * ui;
            Player player = shop.getPlayer();
            if (player.getCarrying() != null) {
                text(Lang.t("hud.carrying", player.getCarrying().getTitle(), player.getCarryCount()),
                    w / 2, y + 22 * ui, Color.LIGHT_GRAY, Align.center);
            } else if (player.hasMop()) {
                text(Lang.story("В руках: швабра"), w / 2, y + 22 * ui, Color.LIGHT_GRAY, Align.center);
            }
            String prompt = Lang.story(shop.getPrompt());          // подсказки сюжета написаны по-русски
            if (!prompt.isEmpty()) {
                // длинная подсказка (в некоторых языках) переносится на вторую строку, а не уходит за край экрана
                float maxWidth = w - 260 * ui;
                layout.setText(font, prompt, Color.WHITE, maxWidth, Align.center, true);
                panel(w / 2 - layout.width / 2 - pad, y - layout.height - pad / 2, layout.width + pad * 2, layout.height + pad);
                centeredBlock(prompt, w / 2, y, maxWidth, Color.WHITE);
            }
            if (controls.touchScreen && !paused) drawTouchControls();
        }

        if ((shop.getPhase() == Shop.Phase.SHIFT || closed) && talk == null && !scene) {
            drawOrderNote();
        }

        for (Shop.Floater f : shop.getFloaters()) {
            if (f.getRoom() != shop.getCurrentRoom()) continue;      // надписи из другой комнаты не показываем
            worldView.project(tmp.set(f.getX(), f.getY()));
            Color color = f.getColor().cpy();
            color.a = 1f - f.getAge() / Shop.Floater.LIFE;
            text(Lang.story(f.getText()), tmp.x, tmp.y, color, Align.center);
        }

        if (talk != null) drawDialogue(talk);

        boolean touch = controls.touchScreen;
        if (shop.getPhase() == Shop.Phase.TITLE && story != null) {
            // сюжет: дата и акт; в первую ночь — ещё и кнопки. Как работать, рассказывает владелец в начале смены
            if (shop.getNight() == 1) {
                overlay(story.title(), story.subtitle(), "", Lang.t("title.line1"),
                    "", Lang.t(touch ? "title.touch" : "title.keys"), "", Lang.t(touch ? "start.tap" : "start.key"));
            } else {
                overlay(story.title(), story.subtitle(), "", Lang.t(touch ? "start.tap" : "start.key"));
            }
        } else if (shop.getPhase() == Shop.Phase.NOTE) {
            drawNote(shop.getDeliveredShelves());
        } else if (shop.getPhase() == Shop.Phase.TITLE) {
            overlay(Lang.t("title.heading", shop.getNight()),
                Lang.t("title.line1"),
                Lang.t("title.line2"),
                Lang.t("title.line3"),
                Lang.t("title.line4"),
                Lang.t("title.line5"),
                "",
                Lang.t(touch ? "title.touch" : "title.keys"),
                "",
                Lang.t(touch ? "start.tap" : "start.key"));
        } else if (shop.getPhase() == Shop.Phase.SUMMARY) {
            overlay(Lang.t("summary.title", shop.getNight()),
                Lang.t("summary.served", shop.getServed()),
                Lang.t("summary.lost", shop.getLost()),
                Lang.t("summary.earned", shop.getEarned()),
                shop.getWagePaid() > 0 ? Lang.t("summary.wage", shop.getWagePaid()) : "",
                Lang.t("summary.cash", shop.getMoney()),
                Lang.t("summary.order", shop.getOrderSize(), Shop.TRUCK_CAPACITY),
                "",
                Lang.t(touch ? "next.tap" : "next.key"));
        }

        if (scene) drawStory(story);
        if (paused) drawMenu(Lang.t("menu.paused"), Lang.t("menu.saved"));
    }

    /** The shop is closed after the shift: what can be done now, and the button that ends the night. */
    private void drawClosed(float w, float h, float pad) {
        text(Lang.story("Смена окончена. Магазин закрыт"), w / 2, h - pad, Shop.GOOD, Align.center);
        text(Lang.story("Можно вытереть лужи, разложить товар и заказать на завтра"), w / 2, h - 92 * ui, Color.LIGHT_GRAY, Align.center);
        Rectangle b = controls.getFinishButton();
        batch.setColor(0.1f, 0.07f, 0.06f, 0.9f);
        batch.draw(art.pixel, b.x, b.y, b.width, b.height);
        batch.setColor(Shop.GOOD);
        batch.draw(art.pixel, b.x, b.y, b.width, ui);
        batch.draw(art.pixel, b.x, b.y + b.height - ui, b.width, ui);
        batch.draw(art.pixel, b.x, b.y, ui, b.height);
        batch.draw(art.pixel, b.x + b.width - ui, b.y, ui, b.height);
        batch.setColor(Color.WHITE);
        String label = Lang.story(controls.touchScreen ? "Закончить смену" : "[Enter] Закончить смену");
        text(label, b.x + b.width / 2, middle(b.y, b.height), Color.WHITE, Align.center);
    }

    private void drawMainMenu() {
        drawMenu(Lang.t("menu.title"), Lang.t("menu.subtitle"));          // название игры — как в каталоге Яндекса на этом языке
        float w = hudView.getWorldWidth();
        text(Lang.t("menu.saved"), w / 2, 20 * ui, Color.GRAY, Align.center);
    }

    /** A dark screen with a title and the menu buttons; the selected one is highlighted. */
    private void drawMenu(String title, String subtitle) {
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight();
        batch.setColor(0, 0, 0, 0.65f);
        batch.draw(art.pixel, 0, 0, w, h);
        batch.setColor(Color.WHITE);
        font.getData().setScale(fs * 4);
        text(title, w / 2, h / 2 + 120 * ui, Shop.GOOD, Align.center);
        font.getData().setScale(fs);
        text(subtitle, w / 2, h / 2 + 62 * ui, Color.LIGHT_GRAY, Align.center);

        buildMenu();
        for (int i = 0; i < menu.size; i++) {
            Rectangle b = menuButton(i);
            boolean selected = i == menuIndex;
            batch.setColor(selected ? 0.45f : 0.12f, selected ? 0.33f : 0.09f, selected ? 0.12f : 0.07f, 0.9f);
            batch.draw(art.pixel, b.x, b.y, b.width, b.height);
            batch.setColor(Color.WHITE);
            text(label(menu.get(i)), b.x + b.width / 2, middle(b.y, b.height), selected ? Shop.GOOD : Color.WHITE, Align.center);
        }
    }

    /** The talk at the register: the guest's portrait and words, then the cashier's answers to pick from. */
    private void drawDialogue(Shop.Dialogue talk) {
        Visitor visitor = talk.getVisitor();
        Rectangle box = dialogueBox();
        float bx = box.x, by = box.y, bw = box.width, bh = box.height;
        batch.setColor(0.1f, 0.07f, 0.06f, 1f);
        batch.draw(art.pixel, bx, by, bw, bh);
        batch.setColor(Shop.GOOD);
        batch.draw(art.pixel, bx, by + bh - 2 * ui, bw, 2 * ui);
        batch.setColor(Color.WHITE);

        // портрет: кадр гостя «лицом к нам», увеличенный в 3 раза
        drawPortrait(talk.getGuest(), bx, by + bh);

        float textX = bx + 80 * ui, textW = bw - 90 * ui, top = by + bh - 10 * ui;
        text(visitor.getName(), textX, top, Shop.GOOD, Align.left);
        Visitor.Choice chosen = talk.getChosen();
        if (chosen == null) {
            wrapped(visitor.getGreeting(), textX, top - 22 * ui, textW, Color.WHITE);
            Visitor.Choice[] choices = visitor.getChoices();
            for (int i = 0; i < choices.length; i++) {
                Rectangle b = choiceButton(i, choices.length);
                boolean selected = i == choiceIndex && !controls.touchScreen;
                batch.setColor(selected ? 0.45f : 0.22f, selected ? 0.33f : 0.17f, selected ? 0.12f : 0.12f, 1f);
                batch.draw(art.pixel, b.x, b.y, b.width, b.height);
                batch.setColor(Color.WHITE);
                text((i + 1) + ". " + choices[i].getAnswer(), b.x + 8 * ui, middle(b.y, b.height),
                    selected ? Shop.GOOD : Color.WHITE, Align.left);
            }
        } else {
            float answerHeight = wrapped(Lang.t("talk.you", chosen.getAnswer()), textX, top - 22 * ui, textW, Color.LIGHT_GRAY);
            wrapped(chosen.getReply(), textX, top - 22 * ui - answerHeight - 12 * ui, textW, Color.WHITE);
            String outcome = "";
            if (chosen.getTip() > 0) outcome += Lang.t("talk.tip", chosen.getTip()) + "   ";
            if (chosen.getTip() < 0) outcome += Lang.t("talk.cost", -chosen.getTip()) + "   ";
            if (chosen.getEnergy() > 0) outcome += Lang.t("talk.energy", Math.round(chosen.getEnergy()));
            text(outcome, textX, by + 40 * ui, Shop.GOOD, Align.left);
            text(Lang.t(controls.touchScreen ? "talk.tap" : "talk.key"), bx + bw - 10 * ui, by + 18 * ui,
                Color.GRAY, Align.right);
        }
    }

    /** On a phone: the stick on the left, the "use" and "drop" buttons on the right, a pause button at the top. */
    private void drawTouchControls() {
        Vector2 stick = controls.getStick(), knob = controls.getKnob();
        float r = controls.getStickRadius();
        disc(stick.x, stick.y, r, 1, 1, 1, 0.15f);
        disc(knob.x, knob.y, r * 0.45f, 1, 1, 1, controls.isStickHeld() ? 0.55f : 0.35f);

        Vector2 use = controls.getUseButton();
        disc(use.x, use.y, controls.getUseRadius(), 0.96f, 0.84f, 0.43f, controls.isUseHeld() ? 0.75f : 0.45f);
        text("E", use.x, middle(use.y, 0), Color.WHITE, Align.center);
        Vector2 drop = controls.getDropButton();
        disc(drop.x, drop.y, controls.getDropRadius(), 1, 1, 1, 0.3f);
        text("Q", drop.x, middle(drop.y, 0), Color.WHITE, Align.center);
        Vector2 pause = controls.getPauseButton();
        disc(pause.x, pause.y, controls.getPauseRadius(), 0, 0, 0, 0.5f);
        text("II", pause.x, middle(pause.y, 0), Color.WHITE, Align.center);
        batch.setColor(Color.WHITE);
    }

    private void disc(float cx, float cy, float radius, float r, float g, float b, float a) {
        batch.setColor(r, g, b, a);
        batch.draw(art.disc, cx - radius, cy - radius, radius * 2, radius * 2);
    }

    /** The cashier's energy under the money: a bar that turns yellow, then red, as they get sleepy. (right, top) is its corner. */
    private void drawEnergy(float right, float top) {
        float share = shop.getPlayer().energyShare();
        float barW = 60 * ui, barH = 6 * ui, x = right - barW, y = top - barH;
        layout.setText(font, Lang.t("hud.energy"));                            // слово на разных языках разной длины
        float labelW = layout.width + 10 * ui;
        panel(x - labelW - 4 * ui, y - 5 * ui, barW + labelW + 9 * ui, barH + 10 * ui);   // тёмная плашка, чтобы читалось на стене
        batch.setColor(0.1f, 0.07f, 0.06f, 0.85f);
        batch.draw(art.pixel, x - ui, y - ui, barW + 2 * ui, barH + 2 * ui);
        batch.setColor(share > 0.5f ? GREEN : share > Player.SLEEPY ? YELLOW : RED);
        batch.draw(art.pixel, x, y, barW * share, barH);
        batch.setColor(Color.WHITE);
        text(Lang.t("hud.energy"), x - 6 * ui, middle(y, barH), Color.WHITE, Align.right);
    }

    /** A dark screen with a big title and lines under it; long lines wrap, and the whole block is centered. */
    private void overlay(String title, String... lines) {
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight(), maxWidth = w - 60 * ui;
        batch.setColor(0, 0, 0, 0.7f);
        batch.draw(art.pixel, 0, 0, w, h);
        batch.setColor(Color.WHITE);

        // сначала меряем высоту всех строк с переносами, чтобы поставить блок ровно по центру экрана
        float gap = font.getLineHeight() * 0.3f, total = 0;
        for (String line : lines) {
            layout.setText(font, line.isEmpty() ? " " : line, Color.WHITE, maxWidth, Align.center, true);
            total += layout.height + gap;
        }
        font.getData().setScale(fs * 2);
        float titleHeight = font.getLineHeight() * 1.5f;
        float y = h / 2 + (total + titleHeight) / 2;
        text(title, w / 2, y, Shop.GOOD, Align.center);
        font.getData().setScale(fs);
        y -= titleHeight;
        for (String line : lines) {
            if (line.isEmpty()) {
                y -= font.getLineHeight() + gap;
                continue;
            }
            y -= centeredBlock(line, w / 2, y, maxWidth, Color.WHITE) + gap;
        }
    }

    private static final Color NAME_COLOR = Color.valueOf("f3ead2");

    /**
     * The portrait of the one at the register, 3 times bigger, with their name under it in small letters.
     * The name stays there for the whole talk, also on lines where nobody speaks ("He silently takes a coffee").
     */
    private void drawPortrait(Customer guest, float bx, float top) {
        float scale = 3 * ui, portraitY = top - 20 * scale - 14 * ui;
        batch.draw(guest.frame(), bx + 14 * ui, portraitY, Art.CHAR_W * scale, Art.CHAR_H * scale);
        String name = Lang.story(guest.getDisplayName());
        if (name == null) return;
        float fontScale = font.getScaleX();
        font.getData().setScale(Math.max(0.6f, fontScale * 0.7f));
        // колонка под портретом шириной 70: длинное имя («Бабушка из соседнего дома») переносится на вторую строку
        centeredBlock(name, bx + 14 * ui + Art.CHAR_W * scale / 2, portraitY - 4 * ui, 70 * ui, NAME_COLOR);
        font.getData().setScale(fontScale);
    }

    /**
     * A paper note pinned above the delivery sign in the warehouse: what the truck brings tonight
     * and what is already ordered for tomorrow, product by product.
     */
    private void drawOrderNote() {
        if (shop.getCurrentRoom() != shop.getWarehouse()) return;
        float scale = font.getScaleX();
        font.getData().setScale(Math.max(0.6f, scale * 0.75f));

        // строки записки: заголовок (без значка) или «значок товара + название × сколько»
        noteLines.clear();
        noteIcons.clear();
        Array<Product> incoming = shop.getIncoming();
        if (incoming.size > 0) {
            noteLine(Lang.t("note.incoming"), null);
            for (Product p : Product.values()) {
                int n = 0;
                for (Product q : incoming) if (q == p) n++;
                if (n > 0) noteLine(p.getTitle() + " × " + n, p);
            }
        }
        noteLine(Lang.t("note.order", shop.getOrderSize(), Shop.TRUCK_CAPACITY), null);
        boolean any = false;
        for (Product p : Product.values()) {
            int n = shop.orderedCount(p);
            if (n == 0) continue;
            noteLine(p.getTitle() + " × " + n, p);
            any = true;
        }
        if (!any) noteLine(Lang.t("note.empty"), null);

        float lh = font.getLineHeight() * 1.1f, capH = font.getCapHeight(), iconSize = capH + 4 * ui, pad = 8 * ui;
        float textW = 0;
        for (int i = 0; i < noteLines.size; i++) {
            layout.setText(font, noteLines.get(i));
            textW = Math.max(textW, layout.width + (noteIcons.get(i) != null ? iconSize + 4 * ui : 0));
        }
        float pw = textW + 2 * pad, ph = noteLines.size * lh + 2 * pad;
        // низ записки — над табличкой с грузовиком (она стоит левее первого квадратика заказа)
        worldView.project(tmp.set((Warehouse.ORDER_COL - 1) * Room.T, (Room.ty(Warehouse.ORDER_ROW) + 1) * Room.T + 3));
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight();
        float px = MathUtils.clamp(tmp.x, 4 * ui, w - pw - 4 * ui), py = MathUtils.clamp(tmp.y, 4 * ui, h - 40 * ui - ph);

        batch.setColor(0, 0, 0, 0.35f);                                     // тень под бумажкой
        batch.draw(art.pixel, px + 3 * ui, py - 3 * ui, pw, ph);
        batch.setColor(PAPER_EDGE);
        batch.draw(art.pixel, px - ui, py - ui, pw + 2 * ui, ph + 2 * ui);
        batch.setColor(PAPER);
        batch.draw(art.pixel, px, py, pw, ph);
        batch.setColor(RED);                                                // красная кнопка-гвоздик сверху
        batch.draw(art.pixel, px + pw / 2 - 2 * ui, py + ph - 4 * ui, 4 * ui, 4 * ui);
        batch.setColor(Color.WHITE);

        float y = py + ph - pad;
        for (int i = 0; i < noteLines.size; i++) {
            Product p = noteIcons.get(i);
            float x = px + pad;
            if (p != null) {
                batch.draw(icon(p), x, y - capH - 2 * ui, iconSize, iconSize);
                x += iconSize + 4 * ui;
            }
            font.setColor(INK);
            font.draw(batch, noteLines.get(i), x, y);
            y -= lh;
        }
        font.getData().setScale(scale);
    }

    private final Array<String> noteLines = new Array<>();
    private final Array<Product> noteIcons = new Array<>();

    private void noteLine(String text, Product icon) {
        noteLines.add(text);
        noteIcons.add(icon);
    }

    // записка владельца: бумага в линейку, красное поле слева, полоска скотча сверху, синие «чернила»
    private static final Color PAPER = Color.valueOf("f7f0dc"), PAPER_EDGE = Color.valueOf("d9cba8"),
        RULE = Color.valueOf("bcd3e6"), MARGIN = Color.valueOf("e39a9a"), INK = Color.valueOf("2c3e7a"),
        TAPE = new Color(0.96f, 0.88f, 0.6f, 0.85f);

    /** The owner's note at the start of the night: he has put up the shelves ordered by phone. */
    private void drawNote(Array<Product> shelves) {
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight();
        batch.setColor(0, 0, 0, 0.7f);
        batch.draw(art.pixel, 0, 0, w, h);

        // полки одного товара — одной строкой: «морковь ×2»
        Array<Product> kinds = new Array<>();
        for (Product p : shelves) if (!kinds.contains(p, true)) kinds.add(p);
        Array<String> before = Array.with("Привет!", "Привёз полки, поставил в зал:");
        Array<String> after = Array.with("Товар на них разложи сам.", "Удачной смены!", "Если что — звони.");

        float lh = font.getLineHeight() * 1.25f, capH = font.getCapHeight();
        float pw = Math.min(w - 40 * ui, 330 * ui), lines = before.size + kinds.size + after.size + 1.5f;
        float ph = 34 * ui + lines * lh + 16 * ui;
        float px = w / 2 - pw / 2, py = Math.max(40 * ui, h / 2 - ph / 2 + 10 * ui), top = py + ph;

        batch.setColor(0, 0, 0, 0.4f);                                      // тень под бумагой
        batch.draw(art.pixel, px + 5 * ui, py - 5 * ui, pw, ph);
        batch.setColor(PAPER_EDGE);
        batch.draw(art.pixel, px - ui, py - ui, pw + 2 * ui, ph + 2 * ui);
        batch.setColor(PAPER);
        batch.draw(art.pixel, px, py, pw, ph);

        float textX = px + 32 * ui, y = top - 30 * ui;
        int rows = (int) lines;
        batch.setColor(RULE);                                               // линейки под каждой строкой
        for (int i = 0; i < rows; i++) batch.draw(art.pixel, px + 6 * ui, y - i * lh - capH - 0.3f * lh, pw - 12 * ui, ui);
        batch.setColor(MARGIN);                                             // красное поле, как в тетради
        batch.draw(art.pixel, px + 24 * ui, py, ui, ph);
        batch.setColor(TAPE);                                               // скотч чуть наискосок
        batch.draw(art.pixel, w / 2 - 34 * ui, top - 8 * ui, 34 * ui, 8 * ui, 68 * ui, 16 * ui, 1, 1, -4);
        batch.setColor(Color.WHITE);

        font.setColor(INK);
        for (String line : before) {
            font.draw(batch, Lang.story(line), textX, y);
            y -= lh;
        }
        float iconSize = capH + 6 * ui;
        for (Product p : kinds) {
            int count = 0;
            for (Product s : shelves) if (s == p) count++;
            batch.draw(icon(p), textX + 8 * ui, y - capH - 3 * ui, iconSize, iconSize);
            font.setColor(INK);
            font.draw(batch, p.getTitle().toLowerCase() + (count > 1 ? " ×" + count : ""), textX + 14 * ui + iconSize, y);
            y -= lh;
        }
        for (String line : after) {
            font.draw(batch, Lang.story(line), textX, y);
            y -= lh;
        }
        String sign = Lang.story("В. П.");
        layout.setText(font, sign);                                     // подпись справа, с росчерком
        float signX = px + pw - 30 * ui - layout.width;
        font.draw(batch, sign, signX, y - 0.3f * lh);
        batch.setColor(INK);
        batch.draw(art.pixel, signX - 6 * ui, y - 0.3f * lh - capH - 4 * ui, layout.width + 14 * ui, ui);
        batch.setColor(Color.WHITE);

        text(Lang.t(controls.touchScreen ? "start.tap" : "start.key"), w / 2, py - 16 * ui, Color.LIGHT_GRAY, Align.center);
    }

    // письмо Михаила: белый лист, сложенный втрое, тёмно-синие чернила и круглое пятно от стаканчика кофе
    private static final Color LETTER_PAPER = Color.valueOf("fbfaf5"), LETTER_EDGE = Color.valueOf("d8d4c8"),
        LETTER_FOLD = new Color(0.55f, 0.52f, 0.45f, 0.18f), LETTER_INK = Color.valueOf("1f2d5c"),
        COFFEE_RING = new Color(0.55f, 0.35f, 0.18f, 0.22f);

    /** Mikhail's letter as a sheet of paper. A long text makes the letters smaller so that the sheet fits the screen. */
    private void drawLetter(String text, String hint) {
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight();
        float pw = Math.min(w - 30 * ui, 540 * ui), margin = 24 * ui, textW = pw - 2 * margin;

        // если текст не влезает по высоте — временно уменьшаем шрифт, после листа вернём как было
        float scaleX = font.getScaleX(), scaleY = font.getScaleY();
        float room = h - 2 * margin - 70 * ui;
        layout.setText(font, text, LETTER_INK, textW, Align.left, true);
        if (layout.height > room) {
            float k = Math.max(0.6f, room / layout.height);
            font.getData().setScale(scaleX * k, scaleY * k);
            layout.setText(font, text, LETTER_INK, textW, Align.left, true);
        }

        float ph = layout.height + 2 * margin;
        float px = w / 2 - pw / 2, py = Math.max(36 * ui, h / 2 - ph / 2 + 12 * ui), top = py + ph;

        batch.setColor(0, 0, 0, 0.45f);                                     // тень под листом
        batch.draw(art.pixel, px + 6 * ui, py - 6 * ui, pw, ph);
        batch.setColor(LETTER_EDGE);                                        // тонкий край бумаги
        batch.draw(art.pixel, px - ui, py - ui, pw + 2 * ui, ph + 2 * ui);
        batch.setColor(LETTER_PAPER);
        batch.draw(art.pixel, px, py, pw, ph);
        batch.setColor(LETTER_FOLD);                                        // письмо было сложено втрое: два сгиба
        batch.draw(art.pixel, px, py + ph / 3, pw, ui);
        batch.draw(art.pixel, px, py + ph * 2 / 3, pw, ui);
        // пятно от стаканчика: кольцо из маленьких квадратиков в правом верхнем углу
        batch.setColor(COFFEE_RING);
        float cx = px + pw - 34 * ui, cy = top - 30 * ui, r = 17 * ui;
        for (int i = 0; i < 48; i++) {
            float a = i * MathUtils.PI2 / 48, thick = (i % 7 == 0 ? 3.5f : 2.5f) * ui;  // кольцо неровное, как настоящее
            batch.draw(art.pixel, cx + MathUtils.cos(a) * r - thick / 2, cy + MathUtils.sin(a) * r - thick / 2, thick, thick);
        }
        batch.setColor(Color.WHITE);

        font.draw(batch, layout, px + margin, top - margin);
        font.getData().setScale(scaleX, scaleY);

        text(hint, w / 2, py - 14 * ui, Color.GRAY, Align.center);
    }

    /** Where to put the top of one line of text so that it sits in the middle of a box from y to y + height. */
    private float middle(float y, float height) {
        return y + height / 2 + font.getCapHeight() / 2;
    }

    /** Centered text that wraps to fit {@code width}; returns how tall it came out. */
    private float centeredBlock(String s, float centerX, float top, float width, Color color) {
        float x = centerX - width / 2, shadow = font.getScaleX();
        font.setColor(0, 0, 0, color.a * 0.8f);
        font.draw(batch, s, x + shadow, top - shadow, width, Align.center, true);
        font.setColor(color);
        layout.setText(font, s, color, width, Align.center, true);
        font.draw(batch, layout, x, top);
        return layout.height;
    }

    private void panel(float x, float y, float w, float h) {
        batch.setColor(0, 0, 0, 0.55f);
        batch.draw(art.pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    private void text(String s, float x, float y, Color color, int align) {
        layout.setText(font, s);
        if (align == Align.center) x -= layout.width / 2;
        else if (align == Align.right) x -= layout.width;
        // тень сдвинута ровно на один «пиксель» шрифта: при большем сдвиге иероглифы сливаются в кашу
        float shadow = font.getScaleX();
        font.setColor(0, 0, 0, color.a * 0.8f);
        font.draw(batch, s, x + shadow, y - shadow);
        font.setColor(color);
        font.draw(batch, s, x, y);
    }

    /** Text that breaks into lines to fit {@code width}; returns how tall it came out. */
    private float wrapped(String s, float x, float y, float width, Color color) {
        float shadow = font.getScaleX();
        font.setColor(0, 0, 0, 0.8f);
        font.draw(batch, s, x + shadow, y - shadow, width, Align.left, true);
        font.setColor(color);
        layout.setText(font, s, color, width, Align.left, true);
        font.draw(batch, layout, x, y);
        return layout.height;
    }




    @Override
    public void dispose() {
        batch.dispose();
        art.dispose();
        sounds.dispose();
        font.dispose();
        fontGenerator.dispose();
    }
}
