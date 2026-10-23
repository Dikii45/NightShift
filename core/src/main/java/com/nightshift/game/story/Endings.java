package com.nightshift.game.story;

import com.badlogic.gdx.utils.Array;
import com.nightshift.game.res.Lang;

import static com.nightshift.game.story.Nights.*;
import static com.nightshift.game.story.StoryState.Clue.*;
import static com.nightshift.game.story.StoryState.Stat.*;
import static com.nightshift.game.story.StoryState.Where;

/**
 * The 11 endings: which one comes (docs/STORY.md, section 5), its last scenes,
 * and the short epilogue about what became of everyone.
 */
class Endings {

    enum Ending {
        A("Как он хотел"), B("Правда"), C("Явка"), D("Половина правды"), E("Аноним"), F("Доказательства"),
        G("Пустая смена"), H("Чужая вина"), I("Тьма"), J("Цена"), K("Бегство");

        final String title;

        Ending(String title) {
            this.title = title;
        }
    }

    private final Story story;
    private final StoryState s;

    Endings(Story story) {
        this.story = story;
        this.s = story.state();
    }

    // ---------------------------------------------------------------- which ending

    /** After the cashier blamed Alice: she can defend herself, or she can't. */
    static Ending accused(StoryState s) {
        boolean defended = s.get(ALICE_TRUST) >= 3 || s.where(LETTER) != Where.DESTROYED || s.evidence() >= 6;
        return defended ? Ending.H : Ending.I;
    }

    /** What is already decided by what the cashier did (fled, confessed, blamed Alice), or null. */
    private Ending decided() {
        if (s.has("FLED")) return Ending.K;
        if (s.confessedTo("orlov")) return Ending.C;
        if (s.has("ALICE_DEADLINE") && !s.confessedTo("artem")) {
            s.set("C_ALICE");                       // Алиса дала два дня — и рассказала сама
            return Ending.C;
        }
        if (s.confessedTo("artem")) {
            if (s.has("DRIVE_FINAL") && s.has("LETTER_READ_BY_ARTEM") && s.get(ARTEM_TRUST) >= 4) return Ending.A;
            if (s.where(DRIVE) == Where.GIVEN || s.where(DRIVE) == Where.ANON) return Ending.B;
            return Ending.D;
        }
        if (s.has("ACCUSED_ALICE")) return accused(s);
        return null;
    }

    /** The ending that comes once this night is over, or null if the story goes on. */
    Ending afterNight(int night) {
        if (night == 12) {
            Ending e = decided();
            if (e != null) return e;
            return s.evidence() >= 6 ? Ending.F : null;             // улик сразу хватило — финал без 13-й ночи
        }
        if (night >= Story.LAST_NIGHT) {
            Ending e = decided();
            if (e != null) return e;
            if (s.evidence() >= 6) return Ending.F;
            if (s.where(DRIVE) == Where.SOLD) return Ending.J;
            if (s.where(DRIVE) == Where.ANON) return Ending.E;
            return Ending.G;
        }
        return null;
    }

    // ---------------------------------------------------------------- the last scenes

    Array<Scene> scenes(Ending e) {
        Array<Scene> scenes = new Array<>();
        switch (e) {
            case A: scenes.add(a()); break;
            case B: scenes.add(b()); break;
            case C: scenes.add(c()); break;
            case D: scenes.add(d()); break;
            case E: scenes.add(anonymous()); break;
            case F: scenes.add(f()); break;
            case G: scenes.add(g()); break;
            case H: scenes.add(h()); break;
            case I: scenes.add(i()); break;
            case J: scenes.add(j()); break;
            default: scenes.add(k()); break;
        }
        scenes.add(epilogue(e));
        return scenes;
    }

    private Scene a() {
        Scene scene = Scene.screen("end_a")
            .text("Касса закрыта. На двери табличка: «Перерыв 15 минут».")
            .text("Вы с Артёмом идёте по Заводской к отделению. Идёт дождь — как тогда. Вы идёте рядом и молчите.")
            .text("У дверей отделения Артём останавливается.")
            .say("Артём", "— Он писал, что вдвоём вам поверят.")
            .say("Артём", "— Я не могу тебя простить. Не сейчас. Может, никогда.")
            .say("Артём", "— Но я не хочу, чтобы то, ради чего он пришёл к тебе, пропало.")
            .text("Вы заходите вместе.")
            .text("Магазин. Табличка «Перерыв 15 минут» висит до утра. У служебной двери пусто: кот ушёл за вами.");
        if (s.has("SHOWED_VIDEO")) scene.text("Он так и не смог произнести это вслух. Вместо него говорила запись.");
        return scene.text("«Он хотел, чтобы вы пошли вдвоём. Вы пошли. Слишком поздно — но вдвоём».");
    }

    private Scene b() {
        Scene scene = Scene.screen("end_b");
        if (s.has("B_LATE")) {
            scene.text("Артём звонит в полицию. Журналы у Орлова уже есть — вы отправили их без имени. Теперь у них есть и имя.");
        } else {
            scene.text("Артём звонит в полицию. Орлов приезжает через двадцать минут. Вы сами кладёте флешку ему в руку.");
        }
        scene.text("Потом — пустой магазин. Артём у кассы. Нетронутый стакан кофе.")
            .say("Артём", "— Я хотел узнать, кто его убил. Не думал, что услышу это от тебя.");
        if (s.has("B_LATE")) scene.say("Артём", "— Ты дал им журналы — и оставил себе пандус. Ты всё время выбирал, какую половину правды отдать.");
        if (s.has("SHOWED_VIDEO")) scene.text("Он так и не смог произнести это вслух. Вместо него говорила запись.");
        return scene.text("«Некоторые поступки нельзя исправить. Но правду всё ещё можно рассказать».");
    }

    private Scene c() {
        Scene scene = Scene.screen("end_c");
        if (s.has("C_ALICE")) {
            scene.text("Вы так и не сказали Артёму. Через два дня Алиса сказала сама.")
                .text("Утром у магазина останавливается машина Орлова.");
        } else {
            if (s.has("C_LATE")) scene.text("Последняя ночь. До рассвета несколько часов. Вы всё-таки набрали номер с визитки.");
            scene.text("Орлов слушает признание прямо в магазине, на ящике у кассы. Белова записывает.");
            if (s.holds(DRIVE)) {
                scene.text("Вы отдаёте флешку.").does(st -> st.put(DRIVE, Where.GIVEN));
            }
        }
        scene.text("Следующая ночь. 02:17. Колокольчик. Артём заходит.")
            .text("За кассой — новый кассир. Молодой парень в наушниках.")
            .say("Артём", "— Кофе. Без сахара.")
            .say("Новый кассир", "— Пакет нужен?")
            .say("Артём", "— …Нет.")
            .text("Артём стоит у кассы, смотрит на служебную дверь и уходит.");
        return scene.text(s.has("C_ALICE")
            ? "«Он дал себе два дня. Правда не стала ждать»."
            : "«Он сказал правду. Только не тому, кто приходил её услышать».");
    }

    private Scene d() {
        Scene scene = Scene.screen("end_d")
            .text("Вы признаётесь. Вас задерживают.")
            .text("Но журналов нет. Дело об аварии на «Север-12» остаётся закрытым. По документам виноват Михаил.")
            .text("Алиса у здания суда. В руках у неё распечатка письма Михаила.")
            .say(ALICE, "— Ты признался, что убил его. Хорошо. А то, ради чего он умер, — ты тоже убил.");
        if (s.where(DRIVE) == Where.SOLD) scene.text("Из машины выходит Гаврилов. Кивает Алисе. Она не кивает в ответ.");
        return scene.text("«Он рассказал, как Михаил умер. Но не дал узнать, за что Михаил жил».");
    }

    private Scene anonymous() {
        return Scene.screen("end_e")
            .text("Радио в магазине: «…задержан заместитель директора „Север-12“… дело о гибели слесаря Рябова пересмотрено… "
                + "инженер Михаил Соколов, ранее обвинявшийся в халатности, посмертно оправдан…»")
            .text("02:17. Артём заходит. Впервые за много ночей он улыбается.")
            .say("Артём", "— Слышал? Кто-то прислал журналы. Мишино имя чистое.")
            .say("Артём", "— Хотел бы я знать, кто это был. Обнял бы.")
            .say("Артём", "— Кофе. Без сахара. Как обычно.")
            .text("Вы пробиваете кофе.")
                .choice("[Сказать: «Это был я»]", "tell", all(st -> st.confess("artem"), flag("E_TOLD")))
                .choice("[Промолчать]", "quiet")
            .node("tell").say(YOU, "— Это был я. Журналы. И пандус. Тоже я.")
                .text("Артём ставит стакан на прилавок.")
                .say("Артём", "— Ты дал им журналы — и оставил себе пандус. Ты всё время выбирал, какую половину правды отдать.")
                .text("«Некоторые поступки нельзя исправить. Но правду всё ещё можно рассказать».")
            .node("quiet").say(YOU, "— Пакет нужен?")
                .say("Артём", "— Нет, спасибо.")
                .text("«Он вернул Михаилу честное имя. Своё оставил себе».");
    }

    private Scene f() {
        Array<String> table = new Array<>();                 // что лежит на прилавке — через запятую
        table.add(Lang.story("чек на 02:17"));
        if (s.where(DVR) == Where.GIVEN) table.add(Lang.story("кадры с камеры"));
        if (s.where(PHONE) == Where.GIVEN) table.add(Lang.story("распечатку звонка: «02:34. Сто двенадцать. Четыре секунды»"));
        if (s.where(StoryState.Clue.RITA) == Where.GIVEN) table.add(Lang.story("показания Риты"));
        if (s.where(DRIVE) == Where.GIVEN) table.add(Lang.story("флешку из коробки из-под тыкв"));
        if (s.where(LETTER) == Where.GIVEN) table.add(Lang.story("письмо Михаила"));
        Scene scene = Scene.screen("end_f")
            .text(Lang.story("Орлов и Белова в магазине. Орлов выкладывает на прилавок всё, что у них есть: {0}.", table.toString(", ")));
        if (s.has("PARTIAL")) scene.say(ORLOV, "— Брату вы рассказали половину. Мы знаем вторую.");
        if (s.where(PHONE) == Where.GIVEN) {
            scene.say(ORLOV, "— Вы набрали скорую. И сбросили. Я двадцать лет на этой работе, и вот это — самое страшное, что я видел в деле. Не толчок. Вот эти четыре секунды.");
        } else {
            scene.say(ORLOV, "— Вы ушли внутрь и оставили его на пандусе. До утра.");
        }
        return scene.say(ORLOV, "— У вас есть возможность рассказать всё самому.")
                .choice("«Я хочу дать показания».", "testify", st -> {
                    st.set("TESTIFIED");
                    if (st.holds(DRIVE)) st.put(DRIVE, Where.GIVEN);
                })
                .choice("«Мне нечего добавить».", "nothing")
            .node("testify").text("Вы рассказываете. Всё, по порядку. Орлов не перебивает.").then("last")
            .node("nothing").text("Белова защёлкивает наручники. Аккуратно, почти бережно.").then("last")
            .node("last").text("Пустая касса. Выключенные холодильники. На двери табличка «Закрыто». Кот сидит у служебной двери.")
                .text("«Можно скрывать правду. Но нельзя выбирать, какие следы она оставит».");
    }

    private Scene g() {
        Scene scene = Scene.screen("end_g");
        if (s.has("ARTEM_KNOWS")) scene.text("Артём знает. Но доказать ничего не может.");
        scene.text("Артём перестаёт приходить. Сначала один пропущенный день. Потом неделя. Потом месяц.")
            .text("Магазин работает. Касса считает. Холодильники гудят.")
            .text("02:17. Дверь не открывается.");
        if (s.where(DRIVE) == Where.FOUND) scene.text("Вы снимаете с верхнего стеллажа коробку из-под тыкв. Смотрите в неё. Ставите обратно.");
        return scene.text("«Я думал, если он перестанет приходить, станет легче.\n"
                + "Я сохранил работу. Полиция больше не спрашивает.\n"
                + "И всё равно каждую ночь в 02:17 я смотрю на дверь.\n"
                + "Наверное, я жду, что он вернётся. Чтобы я наконец смог ответить».")
            .text("«Он больше никогда не приходил».");
    }

    private Scene h() {
        Scene scene = Scene.screen("end_h")
            .text("Через три дня Алиса приходит в магазин. С распечаткой письма Михаила.")
            .say(ALICE, "— Михаил просил не делать из тебя чудовище. А ты решил сделать чудовищем меня.")
            .say(ALICE, "— Ты боишься не того, что узнают про Михаила. Ты боишься, что узнают, каким ты стал после.");
        if (s.evidence() >= 4) scene.text("Вечером приходит Орлов.").say(ORLOV, "— Нам нужно поговорить. Не о госпоже Лавровой.");
        return scene.text("«Чужая вина не делает тебя невиновным».");
    }

    private Scene i() {
        return Scene.screen("end_i")
            .text("Алису вызывают на допрос. Потом ещё раз. Её отстраняют от работы. По Заводской ходят слухи.")
            .text("Через месяц. 02:17. Артём заходит и берёт кофе без сахара.")
            .say("Артём", "— Алису задержали. Говорят, она скрывала, что Миша шёл к кому-то с документами. Я бы сам не догадался.")
            .say("Артём", "— Спасибо тебе. Правда. Ты единственный, кто мне тогда помог.")
            .text("Он протягивает руку через прилавок.")
                .choice("[Пожать руку]", "shake")
            .node("shake").text("Артём уходит. Кот у служебной двери встаёт и уходит в темноту. Больше он не возвращается.")
                .text("«Ему поверили. Это и было наказанием».");
    }

    private Scene j() {
        return Scene.screen("end_j")
            .text("Деньги в кассе. Вы покупаете всё: новые полки, холодильники, грузчика. Магазин становится лучшим на Заводской.")
            .text("Радио: «…заместитель директора „Север-12“ Олег Гаврилов назначен директором предприятия…»")
            .text("02:17. Колокольчик. Никого. Ветер.")
            .text("«Конверт в марте. В ноябре — толще.\n"
                + "Михаил хотел, чтобы я перестал помогать им лгать.\n"
                + "Я не перестал. Я просто стал дороже».")
            .text("«У каждого есть цена. Он узнал свою дважды».");
    }

    private Scene k() {
        Scene scene = Scene.screen("end_k")
            .text("Вы стоите на пандусе под дождём. Снимаете жилет.")
            .text("Уходите в темноту по той же дороге, по которой в ту ночь ушёл Михаил. Только в другую сторону.");
        if (s.get(CAT_FED) >= 7) scene.text("Кот идёт за вами до конца пандуса. И останавливается на краю, как будто дальше нельзя.");
        scene.text("02:17. Колокольчик. Артём заходит в пустой магазин. Касса открыта. Тихо играет музыка.");
        if (s.has("DRIVE_LEFT")) {
            return scene.does(st -> st.put(DRIVE, Where.GIVEN))
                .text("На прилавке лежит флешка. На ней маркером: «Михаил». Артём берёт её.")
                .text("«Он оставил правду. Себя он забрал».");
        }
        return scene.text("Артём стоит у пустой кассы. Берёт кофе, кладёт деньги на прилавок и садится ждать.")
            .text("«Он ждал до утра. Никто не пришёл».");
    }

    // ---------------------------------------------------------------- what became of everyone

    private Scene epilogue(Ending e) {
        return Scene.screen("epilogue").go(st -> {
            story.play(epilogueNow(e));          // собираем в последний момент: финальная сцена могла что-то поменять
            return Scene.END;
        });
    }

    private Scene epilogueNow(Ending e) {
        boolean truthOut = e == Ending.A || e == Ending.B || e == Ending.C || e == Ending.D || e == Ending.F || s.has("E_TOLD");
        Array<String> lines = new Array<>();

        Where drive = s.where(DRIVE);
        if (drive == Where.GIVEN || drive == Where.ANON) {
            lines.add("«Север-12»: Гаврилов арестован. Дело Павла Рябова пересмотрено. Михаил Соколов посмертно оправдан.");
            if (s.where(GAV_TAPE) == Where.POCKET && (e == Ending.A || e == Ending.B || e == Ending.C || s.has("TESTIFIED"))) {
                lines.add("Запись разговора в магазине стала ключевой уликой.");
            }
        } else if (drive == Where.DESTROYED || drive == Where.SOLD) {
            lines.add("«Север-12»: дело Павла Рябова закрыто. Виновным признан инженер М. Соколов.");
        }

        String cat = s.has("READ_LETTER") ? "Пломбир" : "Рыжий кот";
        int artem = s.get(ARTEM_TRUST), rita = s.get(RITA_TRUST);
        if (e == Ending.I) {
            lines.add(Lang.story("{0} ушёл в темноту и больше не вернулся.", Lang.story(cat)));
        } else if (artem <= 0 && rita <= 0 && !s.confessedTo("sam")) {
            lines.add(Lang.story("{0} остаётся сидеть у служебной двери. Новый кассир его не кормит.", Lang.story(cat)));
        } else if (artem >= rita) {
            lines.add(Lang.story("{0} теперь живёт у Артёма. Спит на подоконнике и смотрит на улицу.", Lang.story(cat)));
        } else {
            lines.add(Lang.story("{0} теперь ездит с Ритой. Сидит на переднем сиденье и не любит пассажиров.", Lang.story(cat)));
        }

        if (s.has("LIE_RITA") && truthOut) {
            lines.add("Рита получила штраф за ложные показания. Она больше не останавливается на Заводской.");
        }
        if (s.has("HOBBS_STORY")) {
            lines.add("Мистер Хоббс купил тыкву в последний раз в декабре. Марта сказала, что в ту ночь он наконец уснул спокойно.");
        }
        if (s.confessedTo("sam") && truthOut) {
            lines.add("Сэм пришла на суд. Села в последний ряд и ушла до приговора.");
        }
        if (truthOut || s.has("ARTEM_KNOWS")) {
            lines.add("Артём рассказал матери. Не всё. Только то, что Михаил хотел поступить правильно.");
        }

        Scene scene = Scene.screen("epilogue_now");
        for (String line : lines) scene.text(line);
        String title = e == Ending.E && s.has("E_TOLD") ? Lang.story("{0} (поздно)", Lang.story(Ending.B.title)) : Lang.story(e.title);
        return scene.say("Конец", Lang.story("Концовка «{0}».", title) + "\n\n"
            + Lang.story("Смена окончена. Спасибо, что отработали «Ночную смену» до конца."));
    }
}
