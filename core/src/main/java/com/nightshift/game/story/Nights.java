package com.nightshift.game.story;

import com.nightshift.game.Shop;
import com.nightshift.game.people.Customer;
import com.nightshift.game.people.Visitor;
import com.nightshift.game.res.Art;
import com.nightshift.game.res.Lang;
import com.nightshift.game.world.Product;
import com.nightshift.game.world.Room;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import static com.nightshift.game.story.StoryState.Clue.*;
import static com.nightshift.game.story.StoryState.Stat.*;
import static com.nightshift.game.story.StoryState.Where;

/**
 * What happens on each of the 13 nights: who comes and when, what they say, what the cashier can answer,
 * and the thoughts at the end of the night. The words follow docs/STORY.md.
 *
 * Scenes are made at the moment they start (inside the timetable), not when the night is planned:
 * then they already know everything that happened before them tonight.
 */
class Nights {
    // кто говорит: эти имена видны в окне разговора над репликой
    static final String YOU = "Вы", ORLOV = "Орлов", BELOVA = "Белова", ALICE = "Алиса", GAVRILOV = "Гаврилов",
        HOBBS = "Мистер Хоббс", RITA = "Рита", SAM = "Сэм", VIKTOR = "Виктор Палыч", GENA = "Гена",
        MIKHAIL = "Михаил", CAT = "Кот", WIFE = "Жена Виктора Палыча";
    /** Michael's brother pays for his coffee without sugar. */
    private static final int COFFEE = 3;

    private final Story story;
    private final StoryState s;

    Nights(Story story) {
        this.story = story;
        this.s = story.state();
    }

    private Shop shop() {
        return story.shop();
    }

    private Art art() {
        return shop().getArt();
    }

    /** Until he says his name, Artyom is just a man in a work jacket. */
    private String artem() {
        return s.has("ARTEM_NAMED") ? "Артём" : "Мужчина";
    }

    private String catName() {
        return s.has("READ_LETTER") ? "Пломбир" : "кот";
    }

    // ---------------------------------------------------------------- small helpers for writing scenes

    static Scene.Effect add(StoryState.Stat stat, int amount) {
        return st -> st.add(stat, amount);
    }

    static Scene.Effect flag(String name) {
        return st -> st.set(name);
    }

    static Scene.Effect all(Scene.Effect... effects) {
        return st -> {
            for (Scene.Effect e : effects) e.apply(st);
        };
    }

    private static Scene.Check atLeast(StoryState.Stat stat, int value) {
        return st -> st.get(stat) >= value;
    }

    private static Scene.Check atMost(StoryState.Stat stat, int value) {
        return st -> st.get(stat) <= value;
    }

    private static Scene.Check has(String name) {
        return st -> st.has(name);
    }

    /** A story guest walks in through the front door, queues, and the scene starts when the cashier serves them. */
    private void guest(TextureRegion[][] look, String label, Scene scene, int pay) {
        shop().spawnStoryGuest(look, label, scene, pay, null);
    }

    /** One of the regulars with their ordinary talk from the normal game (Hobbs, Rita, Sam). */
    private void regular(Visitor visitor) {
        shop().spawnRegular(visitor);
    }

    /** Thoughts at the end of the night: a dark screen, the fridges humming. */
    private static Scene monologue(String id, String text) {
        return Scene.screen(id).text(text);
    }

    /** Виктор Палыч, пока он в магазине (в первую ночь он водит героя по магазину). */
    private Customer viktor;
    /** Сколько раз за эту ночь звонили владельцу просто так (для шутки в phoneOwner). */
    private int emptyCalls;

    /** Makes a scene at the moment it starts (java.util.function.Supplier is missing on old Androids, minSdk 21). */
    private interface Later {
        Scene make();
    }

    /** At the start of the shift the owner is already standing at the register and starts talking at once. */
    private void owner(Scene scene) {
        viktor = shop().spawnOwner(art().owner, VIKTOR, scene);
    }

    /** The owner walks to a tile ({@code row} counted like in the room maps) and waits; the cashier comes up — next words. */
    private void walkTo(Room room, int col, int row, Later next) {
        Customer owner = viktor;
        shop().guide(owner, room, col, Room.ty(row), () -> story.play(next.make(), owner, 0));
    }

    // ---------------------------------------------------------------- the owner at the start of the shift

    /*
     * Виктор Палыч приходит в начале смены в ночи 1-6 и 8. Первая ночь — обучение и разговор о ключах от задней двери.
     * Дальше каждый раз он привозит новый товар (см. Story.nightOf) и рассказывает что-нибудь о нём.
     * После октября ночных покупателей стало меньше, и он вернул поставщику почти весь товар — поэтому всё начинается
     * с моркови и помидоров.
     */
    private Scene ownerTalk(int night) {
        switch (night) {
            case 1: return ownerFirstNight();
            case 2: return Scene.talk("owner2")
                .say(VIKTOR, "— Тыквы привёз. Полка в зале — четвёртая сверху, стеллаж на складе. Табличку я повесил.")
                .say(VIKTOR, "— Хоббс без них ко мне неделю ходил, спрашивал. Его Марта печёт пироги на весь подъезд.")
                .say(VIKTOR, "— Самая большая тыква в мире весила больше тонны. Наши поменьше, не надорвёшься.")
                .say(VIKTOR, "— Не забывай заказывать: квадратики с грузовиком на складе. Что не закажешь — того завтра не будет.");
            case 3: return Scene.talk("owner3")
                .say(VIKTOR, "— Яблоки. Антоновка, кислая, самое то. Полка в самом низу.")
                .say(VIKTOR, "— Их держат отдельно: от яблок соседние овощи быстрее портятся.")
                .say(VIKTOR, "— Медсестра из больницы спрашивала. Говорит, после смены хочется сладкого, а конфеты — это уже совсем грустно.")
                .say(VIKTOR, "— Видал, народ возвращается? Каждую ночь всё больше. Один не управишься — звони, Серёгу пришлю.");
            case 4: return Scene.talk("owner4")
                .say(VIKTOR, "— Капусту привёз. Третья полка сверху.")
                .say(VIKTOR, "— Из одного кочана выходит кастрюля щей на неделю. Мать нас так всю зиму кормила.")
                .say(VIKTOR, "— И ещё… Может зайти человек из полиции. Про октябрь. Отвечай, что знаешь. Нам проблемы не нужны.")
                    .choice("«А что я знаю? Ничего»", "nothing")
                    .choice("[Промолчать]", "silent")
                .node("nothing").say(VIKTOR, "— Вот так и отвечай.")
                .node("silent").text("Виктор Палыч смотрит на вас дольше обычного. Потом застёгивает куртку.");
            case 5: return Scene.talk("owner5")
                .say(VIKTOR, "— Холодильную комнату открыл. Дверь справа, за кассой. Компрессор гудит — значит, живой.")
                .say(VIKTOR, "— Пока только молоко. Холодильник с сыром завтра включу, посмотрим сначала, как пойдёт.")
                .say(VIKTOR, "— Коробки с молоком — на складе, на своём стеллаже. Заказывать — там же, квадратик с грузовиком.")
                .say(VIKTOR, "— Молоко ночью, кстати, берут чаще, чем днём. Таксисты, медсёстры. И те, у кого дома младенец не спит.");
            case 6: return Scene.talk("owner6")
                .say(VIKTOR, "— Сыр. Холодильник в холодной комнате включил, второй слева.")
                .say(VIKTOR, "— Российский, обычный. Ночью его берут на бутерброды: сторожа, пожарные, водители.")
                .say(VIKTOR, "— Всё, я поехал. Не мёрзни там.");
            case 8: return ownerKeys();
            default: return null;
        }
    }

    /*
     * Первая ночь — обучение. Виктор Палыч стоит у кассы и сам водит героя по магазину: касса → полки → кофемашина →
     * швабра → склад и заказ → задняя дверь (разговор о ключах) → телефон. На каждой остановке он ждёт, пока герой
     * подойдёт, и рассказывает, что здесь делают. Пока он водит, смена не идёт: часы стоят, покупателей нет.
     */
    private Scene ownerFirstNight() {
        return Scene.talk("owner1")
            .say(VIKTOR, "— Пришёл? Хорошо. Первая смена — покажу, что тут где.")
            .say(VIKTOR, "— Это касса. Встал покупатель в очередь — стоишь здесь, снизу, и пробиваешь: [E]. Долго ждать не будут, развернутся и уйдут.")
            .say(VIKTOR, "— Справа от кассы — твой шкафчик. Свои вещи держи там, а не под прилавком. Будет там что-то — подойдёшь, [E].")
            .say(VIKTOR, "— Пошли, покажу товар. Иди за мной.")
                .does(st -> walkTo(shop().getMainRoom(), 6, 4, this::tourGoods));     // проход между морковью и помидорами
    }

    private Scene tourGoods() {
        return Scene.talk("owner1_goods")
            .say(VIKTOR, "— После октября ночью народу — кот наплакал. Я почти весь товар вернул поставщику. Пока торгуем морковкой и помидорами.")
            .say(VIKTOR, "— Слева от каждого ряда табличка: что где лежит. Полка пустеет — неси со склада коробку, у полки [E] — раскладываешь.")
            .say(VIKTOR, "— Пойдёт торговля — буду завозить обратно. Теперь подсобка, справа.")
                .does(st -> walkTo(shop().getMainRoom(), 20, 5, this::tourCoffee));   // перед кофемашиной
    }

    private Scene tourCoffee() {
        return Scene.talk("owner1_coffee")
            .say(VIKTOR, "— Кофемашина. Спать захочешь — подходишь, [E]. Чашка — три доллара из кассы.")
            .say(VIKTOR, "— Сонный ходишь как муха осенью, а люди в очереди ждать не любят.")
            .say(VIKTOR, "— И ещё одна вещь, тут рядом.")
                .does(st -> walkTo(shop().getMainRoom(), 17, 4, this::tourMop));      // рядом со шваброй
    }

    private Scene tourMop() {
        return Scene.talk("owner1_mop")
            .say(VIKTOR, "— Швабра. Покупатели иногда роняют — то сок, то помидор.")
            .say(VIKTOR, "— Подходишь к ведру, [E] — берёшь швабру. У лужи [E] — вытираешь. Пока на полу грязно, люди в очереди злятся быстрее.")
            .say(VIKTOR, "— Со шваброй в руках коробку не возьмёшь, так что ставь её обратно в ведро. Пошли на склад — проход наверху.")
                .does(st -> walkTo(shop().getWarehouse(), 6, 11, this::tourOrder));   // над квадратиками заказа
    }

    private Scene tourOrder() {
        return Scene.talk("owner1_order")
            .say(VIKTOR, "— Склад. На стеллажах коробки. Подходишь, [E] — берёшь, несёшь в зал.")
            .say(VIKTOR, "— Внизу квадратики с грузовиком — это заказ. Встал на квадратик, [E] — коробка на завтра. Деньги сразу из кассы.")
            .say(VIKTOR, "— Машина приходит в два ночи. Гена выгрузит коробки и уедет, дальше таскаешь сам. Что не закажешь — того завтра не будет.")
            .say(VIKTOR, "— Что уже заказал — написано на бумажке над табличкой с грузовиком.")
            .say(VIKTOR, "— Теперь задняя дверь.")
                .does(st -> walkTo(shop().getWarehouse(), 18, 7, this::tourDoor));    // у ворот
    }

    private Scene tourDoor() {
        return Scene.talk("owner1_door")
            .say(VIKTOR, "— Задняя дверь. Машина обычно встаёт здесь: Гена подаёт коробки, ты носишь на стеллажи.")
            .text("Виктор Палыч дёргает ручку. Заперто.")
            .say(VIKTOR, "— А ключи где? Связка на гвоздике у двери висела.")
                .choice("«Потерял. Простите»", "lost", flag("KEYS_LIE"))
                .choice("«Они у меня. Просто… пусть дверь побудет закрытой»", "kept", flag("KEYS_KEPT"))
            .node("lost").say(VIKTOR, "— Потерял он… Ладно. Пока не сделаю дубликат, машина встаёт у главного входа. Коробки таскаешь через весь зал.")
                .then("sign")
            .node("kept").say(VIKTOR, "— Это ещё что за новости?")
                .text("Он смотрит на вас. Вы смотрите в пол.")
                .say(VIKTOR, "— …Ладно. Мне без разницы, как ты таскаешь. Хочешь через зал — таскай через зал. Только чтоб к шести всё стояло на полках.")
                .then("sign")
            .node("sign").text("Виктор Палыч пишет маркером на картонке «НЕ ОТКРЫВАТЬ. ГРУЗИМ С ПЕРЕДНЕГО ВХОДА» и вешает её на дверь.")
                .say(VIKTOR, "— Да, кстати. Как мне звонить — покажу.")
                .does(st -> walkTo(shop().getWarehouse(), 4, 4, this::tourPhone));    // рядом с телефоном
    }

    private Scene tourPhone() {
        return Scene.talk("owner1_phone")
            .say(VIKTOR, "— Телефон. Подходишь, [E] — и ты звонишь мне. Номер там один, не перепутаешь.")
            .say(VIKTOR, Lang.story("— Полок мало станет — звони. Привезу к следующей ночи и сам поставлю, тебе только разложить. Полка — ${0}, из кассы.",
                shop().shelfPrice()))
            .say(VIKTOR, "— Народу пока мало. Потом, глядишь, разойдётся — перестанешь успевать, тоже звони. Пришлю помощника, будет коробки таскать.")
            .say(VIKTOR, "— А просто так не звони. Я ночью сплю.")
            .say(VIKTOR, "— Всё, я домой. Будет что — звони.")
                .does(st -> shop().endTour());          // дочитали — он уходит, и смена начинается
    }

    /**
     * E at the phone: a call to the owner. More shelves are ordered here (they come the next night),
     * and here the stocker is hired (he comes at once). Calling for nothing again and again makes Viktor more and more cross.
     */
    Scene phoneOwner() {
        Scene call = Scene.screen("phone_owner")
            .text("Длинные гудки. Потом щелчок.")
            .say(VIKTOR, "— Да. Слушаю.");
        for (Product product : Product.values()) {
            if (product.isChilled()) continue;                      // холодные товары стоят в холодильниках, не на полках
            call.choiceIf(st -> shop().canOrderShelf(product),
                Lang.story("«Нужна ещё полка: {0}» (${1})", product.getTitle().toLowerCase(), shop().shelfPrice()), "shelf_" + product.name());
        }
        call.choiceIf(st -> shop().canHireHelper(),
            Lang.story("«Не успеваю. Нужен помощник» (${0}, потом ${1} за ночь)", shop().helperPrice(), shop().helperWage()), "helper");
        call.choice("«Ничего. Проверял, работает ли»", "nothing");
        for (Product product : Product.values()) {
            if (product.isChilled()) continue;
            call.node("shelf_" + product.name()).go(st -> shop().orderShelf(product) ? "ok" : "broke");
        }
        return call
            .node("ok").say(VIKTOR, "— Понял. Завтра привезу и поставлю. Ты только товар разложи.")
            .node("helper").go(st -> shop().hireHelper() ? "helper_ok" : "broke")
            .node("helper_ok").say(VIKTOR, "— Ладно. Серёгу пришлю, племянника. Он тут рядом живёт — через пять минут будет на складе.")
                .say(VIKTOR, Lang.story("— Сам носит коробки со склада на пустые полки. В конце смены платишь ему ${0} из кассы. Не обижай парня.",
                    shop().helperWage()))
            .node("broke").say(VIKTOR, "— А в кассе на это есть? Наберётся — звони.")
            // пустые звонки: с каждым разом Виктор Палыч злится сильнее (счётчик сбрасывается каждую ночь)
            .node("nothing").go(st -> "prank" + Math.min(++emptyCalls, 7))
            .node("prank1").say(VIKTOR, "— Работает. Не балуйся.")
            .node("prank2").say(VIKTOR, "— Опять ты? Работает, говорю. Иди работай.")
            .node("prank3").say(VIKTOR, "— …Ты на часы смотрел? Я сплю.")
                .say(VIKTOR, "— Ещё раз позвонишь просто так — я тебе тоже буду звонить. В шесть утра. Каждый день.")
            .node("prank4").text("Трубку берёт женщина.")
                .say(WIFE, "— Алло?.. Из магазина, что ли? Витя спит. Он сказал: если опять позвонишь — передать тебе одно слово.")
                .choice("«Какое?»", "word")
                .choice("[Положить трубку]", Scene.END)
            .node("word").say(WIFE, "— «Уволю». Спокойной ночи, молодой человек.")
            .node("prank5").text("Гудки. Долгие. Потом щелчок.")
                .say(VIKTOR, "— Отдел жалоб на продавцов. Ваш продавец звонит начальству по ночам без причины? Нажмите один.")
                .text("Пауза.")
                .say(VIKTOR, "— Это я, балда. Испугался? Всё, последнее предупреждение.")
            .node("prank6").text("Гудки. Потом автоответчик, голосом Виктора Палыча:")
                .say(VIKTOR, "— Вы позвонили Виктору Палычу. Если ты из магазина и тебе ничего не надо — положи трубку. Если надо — тоже положи и подумай ещё раз.")
            .node("prank7").text("Гудки. Никто не берёт.")
                .text("Кажется, телефон у Виктора Палыча теперь стоит на беззвучном.");
    }

    /** Night 8: the driver won't unload at the front any more, and the back door has to be opened. */
    private Scene ownerKeys() {
        return Scene.talk("owner8")
            .go(st -> st.has("KEYS_KEPT") ? "kept" : "lost")
            // ключ владелец отдаёт не герою, а водителю: Гена сам откроет заднюю дверь, когда приедет
            .node("lost").say(VIKTOR, "— Сделал ключ от задней двери. Новый.")
                .say(VIKTOR, "— Тебе не дам. Отдал Гене — у водителя целее будет. А то ты и этот потеряешь.")
                .then("gena")
            .node("kept").say(VIKTOR, "— Сделал ещё один ключ от задней. Отдал Гене — пусть у водителя будет, раз у тебя свой «теряется».")
                .text("Он смотрит на вас. Табличку «НЕ ОТКРЫВАТЬ» он уже снял.")
                .then("gena")
            .node("gena").say(VIKTOR, "— Гена сегодня с переднего разгружаться не будет: машины у входа, ему не развернуться. Сам откроет заднюю и выгрузит.")
                .choice("«Хорошо»", "bye")
                .choice("[Молча кивнуть]", "bye")
            .node("bye").say(VIKTOR, "— Ну и всё. Не кисни.");
    }

    // ---------------------------------------------------------------- the timetable of each night

    void plan(int night) {
        emptyCalls = 0;
        Scene talk = ownerTalk(night);
        if (talk != null) {
            story.expectOwner();                // герой ждёт его у кассы
            story.at("22:00", () -> owner(talk));
        }
        switch (night) {
            case 1:
                // первая ночь — обучение. Каждую ночь заходит один новый человек, и больше он не приходит:
                // так лица не повторяются. Первым — мистер Хоббс, и тыкв для него ещё нет
                story.at("23:40", () -> passerby(art().grandpa, HOBBS, n1Hobbs(), 0, Product.CARROT));
                // грузовик уехал — водитель Гена заходит за кофе. Первый намёк на то, что случилось у пандуса
                story.at("04:15", () -> guest(art().customers.get(0), "Водитель в жилетке", n1Gena(), COFFEE));
                break;
            case 2:
                story.at("23:10", () -> passerby(art().doctor, "Врач со скорой", doctor(), COFFEE, null));
                story.at("02:17", this::bellNobody);
                story.at("02:40", () -> guest(art().taxiDriver, RITA, n2Rita(), COFFEE));
                break;
            case 3:
                story.at("22:40", () -> regular(Visitor.NURSE));
                story.at("02:10", () -> guest(art().artem, "Небритый мужчина", n3Artem(), 6));
                break;
            case 4:
                story.at("22:30", () -> passerby(art().cabbie, "Таксист Валера", cabbie(), COFFEE, null));
                story.at("23:25", () -> guest(art().orlov, "Мужчина в гражданском", n4Orlov(), 1));
                artemVisit("02:10");
                if (s.has("RITA_SMOKE")) story.at("03:30", () -> guest(art().taxiDriver, RITA, ritaSmoke(), COFFEE));
                break;
            case 5:
                story.at("22:35", () -> guest(art().alice, "Женщина с папкой", n5Alice(), 4));
                story.at("23:40", () -> passerby(art().student, "Студентка", student(), 0, Product.TOMATO));
                artemVisit("02:10");
                story.at("04:05", () -> guest(art().nurse, SAM, n5Sam(), 4));
                break;
            case 6:
                shop().addStorySpill();                                    // лужа на складе: за ней найдётся регистратор
                story.at("22:25", () -> shopHobbs(n6Hobbs()));
                story.at("00:30", () -> passerby(art().courier, "Курьер", courier(), 0, Product.CARROT));
                story.at("02:10", () -> {
                    if (artemComes()) guest(art().artem, artem(), n6Artem(), COFFEE);
                });
                break;
            case 7:
                story.at("22:05", () -> story.play(n7Note()));
                story.at("22:50", () -> shopHobbs(hobbsSausage()));
                story.at("00:25", this::n7Police);
                artemVisit("02:10");
                story.at("03:30", () -> passerby(art().fisherman, "Рыбак", fisherman(), 0, Product.APPLE));
                break;
            case 8:
                shop().ensureCargo(5);                                     // в эту ночь машина приходит всегда
                if (s.get(ALICE_TRUST) >= 2) story.at("23:00", () -> guest(art().alice, ALICE, aliceShort(), 4));
                if (s.get(SUSPICION) >= 3) story.at("23:30", () -> guest(art().orlov, ORLOV, orlovShort(), 3));
                story.at("02:00", () -> story.play(n8Gena()));
                artemVisit("02:10");
                story.at("04:30", () -> passerby(art().firefighter, "Пожарный", firefighter(), 0, Product.CHEESE));
                break;
            case 9:
                if (s.has("ALICE_KEPT_LETTER")) s.set("LETTER_READ_BY_ARTEM");   // письмо дошло до Артёма без вас
                if (s.has("DVR_WIPED")) story.at("22:05", () -> story.play(n9BelovaCall()));
                story.at("23:20", () -> passerby(art().granny, "Бабушка из соседнего дома", granny(), 0, Product.MILK));
                story.at("01:10", () -> guest(art().gavrilov, "Мужчина в дорогом пальто", n9Gavrilov(), 0));
                story.at("02:10", () -> {
                    if (artemComes()) guest(art().artem, artem(), n9Artem(), COFFEE);
                });
                break;
            case 10:
                story.at("22:05", () -> guest(art().alice, ALICE, n10Alice(), 2));
                story.at("00:40", () -> passerby(art().musician, "Музыкант с гитарой", musician(), 0, Product.APPLE));
                story.at("02:10", () -> {
                    if (artemComes()) guest(art().artem, artem(), n10Artem(), COFFEE);
                });
                break;
            case 11:
                if (s.has("HOBBS_OPEN")) story.at("22:30", () -> shopHobbs(n11Hobbs()));
                story.at("23:30", () -> guest(art().nurse, SAM, n11Sam(), 4));
                story.at("01:20", () -> guest(art().taxiDriver, RITA, n11Rita(), COFFEE));
                artemVisit("02:10");
                if (s.get(CAT_FED) >= 5) story.at("03:00", () -> guest(art().cat, "Кот", n11Cat(), 0));
                story.at("04:30", () -> passerby(art().dad, "Молодой папа", dad(), 0, Product.MILK));
                break;
            case 12:
                story.at("23:00", () -> passerby(art().sweeper, "Дворник", sweeper(), 0, Product.CABBAGE));
                if (s.where(StoryState.Clue.RITA) == Where.GIVEN) {
                    story.at("01:20", () -> guest(art().taxiDriver, RITA, ritaTold(), COFFEE));
                }
                if (!s.has("FINAL_DONE")) story.at("02:10", () -> guest(art().artem, artem(), finalTalk(), 0));
                break;
            case 13:
                if (s.evidence() >= 4) story.at("01:00", () -> story.play(n13Search()));
                story.at("02:17", this::n13Door);
                story.at("03:00", () -> {
                    if (s.holds(DRIVE) && s.has("GAV_OFFER")) story.play(gavrilovCall(true));
                });
                break;
            default:
                break;
        }
    }

    /** Thoughts and anything else that comes after the night's summary. */
    Array<Scene> nightEnd(int night) {
        Array<Scene> scenes = new Array<>();
        switch (night) {
            case 1:
                scenes.add(monologue("m1", "«Нормальная смена. Морковка, помидоры, мистер Хоббс без своей тыквы.\n"
                    + "Виктор Палыч спрашивал про ключи.\n"
                    + "Гена спрашивал, слышал ли я что-нибудь.\n"
                    + "Я ничего не слышал. Дождь. Музыка.\n"
                    + "Кот опять сидел у задней двери.\n"
                    + "Не понимаю, что ему там надо. Там ничего нет. Просто пандус и бетон.\n"
                    + "Просто бетон»."));
                break;
            case 2:
                scenes.add(monologue("m2", "«Три недели. Она помнит, что было три недели назад.\n"
                    + "Я не помню, что ел вчера.\n"
                    + "Нет. Я помню. Я всё помню. Просто не надо об этом думать.\n"
                    + "Кофе. Полки. Касса. Домой»."));
                break;
            case 3:
                if (s.has("N3_LIED")) {
                    scenes.add(monologue("m3", "«Камеры не работают. Хорошо звучит. Коротко.\n"
                        + "Он даже ни в чём меня не обвинял.\n"
                        + "Тогда почему у меня до сих пор трясутся руки?»"));
                } else if (s.has("N3_ASKED")) {
                    scenes.add(monologue("m3", "«Кофе без сахара. Михаил тоже всегда брал без сахара.\n"
                        + "Откуда я это знаю?\n"
                        + "Неважно. Я кассир. Я помню, кто что берёт. Это работа»."));
                } else if (s.has("N3_SILENT")) {
                    scenes.add(monologue("m3", "«Он смотрел на меня, как будто я должен что-то сказать.\n"
                        + "Я ничего не должен. Я пробил кофе. Всё»."));
                } else {
                    scenes.add(monologue("m3", "«Сколько хранятся записи? Я сказал — не знаю.\n"
                        + "Это правда. Я правда не знаю.\n"
                        + "Странно, как легко говорить правду, когда она ничего не стоит»."));
                }
                break;
            case 4:
                scenes.add(monologue("m4", "«Четырнадцатое октября. Он сказал дату вслух, и я снова там.\n"
                    + "Дождь. Пандус. Нет.\n"
                    + "Касса. Полки. Касса»."));
                break;
            case 5:
                if (s.where(LETTER) == Where.POCKET && !s.has("READ_LETTER")) scenes.add(letter());
                scenes.add(Scene.screen("m5").go(st -> st.has("READ_LETTER") ? "read" : "unread")
                    .node("read").text("«Пломбир.\nЕго зовут Пломбир.\nОн не меня ждёт у той двери».")
                    .node("unread").text("«Я весь вечер чувствую в кармане чужой конверт.\nКлючи потеряны.\nЕсть вещи, которые не читают на работе»."));
                break;
            case 6:
                scenes.add(Scene.screen("m6").go(st -> st.has("TOOK_DVR") ? "took" : "left")
                    .node("took").text("«Он записывал. Все эти недели он стоял за коробками и помнил.\nКак и я».")
                    .node("left").text("«Лужа на складе. Холодильник опять течёт.\nЯ вытер и не стал заглядывать за стеллаж.\nНекоторые вещи лучше не находить»."));
                break;
            case 7:
                // регистратор, которого герой не брал, Виктор Палыч нашёл сам — утром его забрала полиция
                if (s.where(DVR) == Where.UNKNOWN || s.where(DVR) == Where.FOUND) s.put(DVR, Where.GIVEN);
                scenes.add(monologue("m7", "«Он больше не спрашивает напрямую. Это хуже.\n"
                    + "Когда человек спрашивает — понятно, чего он хочет.\n"
                    + "А когда он покупает кофе и смотрит на дверь склада…»"));
                break;
            case 8:
                if (!s.has("FLASHBACK_DONE")) scenes.add(flashback(false));
                scenes.add(n8Thoughts());
                break;
            case 9:
                scenes.add(monologue("m9", "«Конверт в марте. Сколько сегодня?\n"
                    + "Интересно, у меня есть цена? Или я её уже назвал, тогда, в марте?»"));
                break;
            case 10:
                if (s.where(DRIVE) == Where.ANON) {
                    scenes.add(monologue("m10", "«Пусть они узнают про март. Про Гаврилова. Про Пашу.\n"
                        + "А про пандус — не надо.\n"
                        + "Это ведь тоже правда. Просто половина»."));
                } else {
                    scenes.add(monologue("m10", "«Конверты. Раньше письмо можно было не отправить.\n"
                        + "А я всё ещё ношу с собой то, что так и не отправил»."));
                }
                break;
            case 11:
                // Рита сделала то, что решила; если подозрение велико — Орлов запросил распечатку звонков
                if (s.has("RITA_TELLS")) s.put(StoryState.Clue.RITA, Where.GIVEN);
                if (s.get(SUSPICION) >= 6) s.put(PHONE, Where.GIVEN);
                scenes.add(monologue("m11", "«Завтра он придёт. Я знаю, что придёт.\n"
                    + "Я каждую ночь репетировал, что скажу. Ни один вариант не заканчивается хорошо.\n"
                    + "Может быть, это и есть ответ»."));
                break;
            case 12:
                scenes.add(monologue("m12", "«Ещё одна смена. Последняя — или нет, я не знаю.\n"
                    + "Я жду то ли стука в дверь, то ли тишины.\n"
                    + "Не знаю, что из этого страшнее»."));
                break;
            default:
                break;
        }
        return scenes;
    }

    // ---------------------------------------------------------------- night 1-2: ordinary nights

    private void bellNobody() {
        shop().ringBell();
        shop().freezePlayer(2f);                    // герой замирает: управление не слушается две секунды
        shop().sayHero("…");
    }

    /*
     * Ночь 1, 04:15. Гена — водитель, который возит товар. Грузовик разгрузился, и он зашёл за кофе.
     * Это он три недели назад утром нашёл Михаила у пандуса. Игрок с первой ночи узнаёт, что за складом кто-то погиб,
     * и видит, что герою об этом говорить не хочется. Кто погиб и что было на самом деле, Гена не знает.
     */
    private Scene n1Gena() {
        return Scene.talk("n1_gena")
            .text("Заходит мужик в оранжевой жилетке. От него пахнет соляркой и мокрым асфальтом.")
            .say(GENA, "— Кофе. Покрепче. Мне ещё хлеб по точкам развозить.")
            .text("Он долго греет руки о стаканчик. Смотрит не на вас, а в сторону склада.")
            .say(GENA, "— Ты как вообще? Держишься?")
                .choice("«А что со мной?»", "what")
                .choice("«Нормально»", "fine")
                .choice("[Молча пробить кофе]", "silent")
            .node("what").say(GENA, "— Ну как что… Парень же. У вас за складом, на пандусе. Я его утром нашёл, когда хлеб привёз.")
                .then("story")
            .node("fine").say(GENA, "— Ну-ну. А я вот не очень. Три недели прошло, а глаза закрою — пандус этот ваш.")
                .then("story")
            .node("silent").text("Гена пожимает плечами.")
                .say(GENA, "— Понимаю. Я тоже про это говорить не хочу. А всё равно говорю.")
                .then("story")
            .node("story").say(GENA, "— Лежал под дождём. Без шапки. Глаза открыты, а не видит ничего.")
                .say(GENA, "— Я скорую вызвал, держал его за руку. Холодный был, как бетон.")
                .say(GENA, "— Врачи сказали — упал, головой ударился. Темно, скользко. Бывает.")
                .text("Он поднимает на вас глаза.")
                .say(GENA, "— Ты ж тут всю ночь был. Ничего не слышал?")
                .choice("«Нет. Ничего»", "nothing", flag("N1_GENA_NOTHING"))
                .choice("«Дождь шумел. Музыка играла»", "rain")
                .choice("«Я не хочу об этом говорить»", "nottalk")
            .node("nothing").say(GENA, "— Ну да. Тут и днём-то за холодильниками ничего не слыхать.")
                .then("bye")
            .node("rain").say(GENA, "— Во-во. Ливень был — я дворники на полную включал.")
                .then("bye")
            .node("nottalk").say(GENA, "— Ладно. Извини. Не моё дело.")
                .then("bye")
            .node("bye").text("Гена допивает кофе в два глотка. В дверях оборачивается.")
                .say(GENA, "— И это… Кота того подкорми, у задней двери. Он с той ночи оттуда не уходит.");
    }

    private Scene n2Rita() {
        return Scene.talk("n2_rita")
            .text("Рита берёт кофе. Сегодня она не торопится к машине.")
            .say(RITA, "— Слушай, а ты тогда, недели три назад… Ты был мокрый, как мышь. Я ещё подумала — кассир под дождём курил, что ли?")
                .choice("«Да, курить выходил».", "smoke", flag("RITA_SMOKE"))
                .choice("«Не помню такого».", "forgot", add(RITA_TRUST, -1))
                .choice("«Крыша на складе течёт. Чинил».", "roof", all(add(RITA_TRUST, 1), flag("RITA_ROOF")))
                .choice("[Промолчать]", "silent")
            .node("smoke").say(RITA, "— Бросай. Вредно.")
            .node("forgot").text("Рита щурится.").say(RITA, "— Ну-ну.")
            .node("roof").say(RITA, "— Хозяйственный! Ладно, побежала. Счётчик тикает.")
            .node("silent").text("Рита пожимает плечами.").say(RITA, "— Ладно, побежала. Счётчик тикает.");
    }

    private Scene ritaSmoke() {
        return Scene.talk("rita_smoke")
            .say(RITA, "— Слушай, а ты ж не куришь. Я тебе полгода зажигалку протягиваю — ты всегда отмахиваешься.")
            .text("Пауза.")
            .say(RITA, "— Ладно. Не моё дело.")
            .does(add(RITA_TRUST, -1));
    }

    // ---------------------------------------------------------------- night 3: 02:17

    private Scene n3Artem() {
        String man = "Мужчина";
        return Scene.talk("n3_artem")
            .text("Небритый мужчина берёт кофе без сахара и бутерброд. На кассе он смотрит не на вас, а на камеру над прилавком.")
            .say(man, "— Камеры у вас работают?")
                .choice("«Работают. А что?»", "works", flag("N3_WORKS"))
                .choice("«Давно не работают».", "broken", all(flag("LIE_CAMERA"), flag("N3_LIED")))
                .choice("«А кого вы ищете?»", "who", all(add(ARTEM_TRUST, 1), add(CONSCIENCE, 1), flag("N3_ASKED")))
                .choice("[Молча пробить покупки]", "silent", all(add(ARTEM_TRUST, -1), flag("N3_SILENT")))
            .node("works").say(man, "— А записи долго хранятся?")
                .say(YOU, "— Не знаю. Зависит от системы.")
                .text("Он кивает и уходит.")
            .node("broken").say(man, "— Совсем?")
                .say(YOU, "— Да.")
                .say(man, "— Не повезло.")
                .text("Он уходит.")
            .node("silent").text("Он смотрит на вас дольше, чем нужно. Потом уходит.")
            .node("who").say(man, "— Почему вы решили, что я кого-то ищу?")
                .say(YOU, "— Про камеры просто так не спрашивают.")
                .text("Он кладёт на прилавок мятый чек — промокший и высохший.")
                .does(flag("ARTEM_NAMED"))
                .say("Артём", "— Это нашли в кармане у моего брата. Ваш магазин. Два семнадцать. Кофе без сахара.")
                .say("Артём", "— Это последнее, что он купил в своей жизни.")
                .say("Артём", "— Меня Артём зовут. Вы не помните его? Михаил. Высокий, в сером пальто.")
                    .choice("«Не уверен. Много людей».", "unsure")
                    .choice("«Кажется, помню. Он заходил иногда».", "remember", all(add(ARTEM_TRUST, 1), add(CONSCIENCE, 1)))
                    .choice("«Нет. Никогда не видел».", "never", flag("LIE_NOT_KNOW"))
            .node("unsure").text("Он забирает чек и уходит.")
            .node("remember").say("Артём", "— Если вспомните ещё что-то — я обычно не сплю.")
            .node("never").text("Он забирает чек. Медленно, как будто тот может порваться.");
    }

    // ---------------------------------------------------------------- night 4: the detective

    private Scene n4Orlov() {
        return Scene.talk("n4_orlov")
            .text("Мужчина в гражданском берёт бутылку воды. Кладёт на прилавок фотографию. На ней — Михаил.")
            .say(ORLOV, "— Детектив Орлов. Вы знаете этого человека?")
                .choice("«Нет. Никогда не видел».", "no", all(flag("LIE_NOT_KNOW"), add(SUSPICION, 1)))
                .choice("«Возможно, заходил. Не помню точно».", "maybe")
                .choiceIf(atLeast(CONSCIENCE, 1), "«Да. Он приходил в ту ночь».", "yes", add(CONSCIENCE, 2))
                .choice("«Я уже говорил хозяину, что ничего не слышал».", "heard", add(SUSPICION, 1))
            .node("no").go(st -> st.has("N3_ASKED") ? "brother" : "card")
            .node("brother").say(ORLOV, "— Странно. Его брат говорит, он бывал тут часто.")
                .does(add(SUSPICION, 1))
                .then("card")
            .node("maybe").say(ORLOV, "— Вы работали в ночь на четырнадцатое октября?")
                .choice("«Возможно. График меняется».", "card")
                .choice("«Нет, был выходной».", "dayoff", flag("LIE_NOT_ON_SHIFT"))
                .choice("«Да, работал».", "worked", add(CONSCIENCE, 1))
            .node("dayoff").say(ORLOV, "— Хорошо. Проверим.").then("card")
            .node("worked").say(ORLOV, "— Спасибо. Это уже что-то.").then("card")
            .node("yes").say(ORLOV, "— Хорошо. Это важно.")
                .say(YOU, "— Он выглядел нормально.")
                .say(ORLOV, "— То есть вы его помните?")
                .text("Вы замолкаете.")
                .does(all(add(SUSPICION, 1), flag("WITNESS")))
                .then("card")
            .node("heard").say(ORLOV, "— Не слышали — чего? Я вас ещё ни о чём не спросил.").then("card")
            .node("card").text("Орлов кладёт на прилавок визитку.")
                .does(flag("CARD"))
                .say(ORLOV, "— Если что-то вспомните. В любое время.")
                .text("Визитка теперь лежит в вашем шкафчике справа от кассы. Подойдите к нему — [E].");
    }

    // ---------------------------------------------------------------- Artyom at 02:17, ordinary nights

    /** From night 3 on Artyom comes every night at 02:17, unless the cashier has pushed him too far away. */
    private boolean artemComes() {
        return s.get(ARTEM_TRUST) > -3;
    }

    /** Artyom's visit on a night without a scene of his own: a short line, or silence. */
    private void artemVisit(String time) {
        story.at(time, () -> {
            if (artemComes()) guest(art().artem, artem(), artemShort(), COFFEE);
        });
    }

    private static final String[] ARTEM_LINES = {
        "— Миша мог полчаса спорить из-за ерунды, а потом позвонить в три ночи спросить, как дела.",
        "— Он боялся темноты. В детстве. Потом пошёл в ночные инженеры. Назло, наверное.",
        "— Кота за вашим магазином знаете? Рыжий. Брат его кормил. Я тоже начал."
    };

    private Scene artemShort() {
        Scene scene = Scene.talk("artem_short");
        if (s.get(ARTEM_TRUST) <= 0) {
            scene.text("Он молча берёт кофе без сахара. Деньги кладёт на прилавок, не в руку.");
        } else {
            String line = null;
            if (s.get(ARTEM_TRUST) >= 2) {
                for (int i = 0; i < ARTEM_LINES.length; i++) {
                    if (s.has("ARTEM_LINE_" + i)) continue;
                    s.set("ARTEM_LINE_" + i);                   // каждую историю Артём рассказывает один раз
                    line = ARTEM_LINES[i];
                    break;
                }
            }
            scene.text(Lang.story("{0} берёт кофе без сахара.", Lang.story(artem())));
            if (line != null) scene.say(artem(), line);
            else scene.text("Сегодня он молчит.");
        }
        return withLetter(scene);
    }

    /** At any of Artyom's visits on nights 5-11, the letter in the pocket can be given to him. */
    private Scene withLetter(Scene scene) {
        return scene.then("pay")
            .node("pay").go(st -> st.where(LETTER) == Where.POCKET ? "payMenu" : Scene.END)
            .node("payMenu").text("Конверт от Алисы всё ещё у вас в кармане.")
                .choice("[Пробить кофе]", Scene.END)
                .choice("[Отдать письмо]", "letter")
            .node("letter").text("Вы кладёте конверт на прилавок.")
                .say(YOU, "— Это вам. От Алисы. Она просила передать.")
                .does(all(add(ARTEM_TRUST, 2), add(CONSCIENCE, 1), flag("LETTER_READ_BY_ARTEM"), st -> st.put(LETTER, Where.ARTEM)))
                .text("Он узнаёт почерк. Долго держит конверт, не открывая.")
                .say("Артём", "— Спасибо.");
    }

    // ---------------------------------------------------------------- night 5: the letter

    private Scene n5Alice() {
        return Scene.talk("n5_alice")
            .text("Женщина с папкой документов берёт воду и шоколадку. И не торопится уходить.")
            .say("Женщина", "— Вы знали Михаила Соколова?")
            .say(YOU, "— Почему все спрашивают меня об одном и том же?")
            .say("Женщина", "— Потому что он часто здесь бывал. Меня зовут Алиса. Я работала с ним.")
            .does(flag("ARTEM_NAMED"))
            .text("Она кладёт на прилавок конверт.")
            .say(ALICE, "— Это письмо его брату. Артём не хочет со мной говорить. Но он ходит к вам каждую ночь — я видела его машину. Это последнее место, где был Миша. Если он придёт…")
                .choice("«Хорошо. Передам».", "yes", all(add(ALICE_TRUST, 1), flag("ALICE_GAVE_LETTER"), st -> st.put(LETTER, Where.POCKET)))
                .choice("«Почему вы сами не отдадите?»", "why", all(add(ALICE_TRUST, 1), flag("ALICE_GAVE_LETTER"), flag("ALICE_GUILT"), st -> st.put(LETTER, Where.POCKET)))
                .choice("«Я не вмешиваюсь в чужие дела».", "no", all(add(ALICE_TRUST, -1), flag("ALICE_KEPT_LETTER")))
            .node("yes").say(ALICE, "— Спасибо.")
            .node("why").say(ALICE, "— Потому что это я помогла ему достать то, из-за чего…")
                .text("Пауза.")
                .say(ALICE, "— Неважно. Передайте.")
            .node("no").text("Алиса забирает конверт.")
                .say(ALICE, "— Михаил тоже так говорил. Пока чужие дела не стали его.");
    }

    private Scene n5Sam() {
        return Scene.talk("n5_sam")
            .say(SAM, "— Можно шоколадку? Две. Тяжёлая ночь.")
            .say(SAM, "— Знаете, у нас три недели назад был парень. Его нашли утром где-то здесь, на Заводской. Упал, ударился. Мы с ним возились до девяти утра.")
            .say(SAM, "— Врач потом сказал: если бы привезли на пару часов раньше… Даже на час.")
            .text("Пауза.")
            .say(SAM, "— Простите. Не знаю, зачем я вам это рассказываю.")
                .choice("«Вы не виноваты».", "fault")
                .choice("«Его кто-то видел? Перед этим?»", "seen", add(CONSCIENCE, 1))
                .choice("«Возьмите конфету. За счёт заведения».", "candy", all(add(CONSCIENCE, -1), st -> story.addPay(6)))
            .node("fault").say(SAM, "— Я знаю. Но кто-то же виноват.")
            .node("seen").say(SAM, "— Полиция говорит — никто.")
            .node("candy").say(SAM, "— Вы ангел. Сдачи не надо.");
    }

    /*
     * Письмо Михаила брату. Он написал его в сентябре и отдал Алисе: «если что — передай Артёму».
     * В нём то, что игрок узнает только потом: Артём в ту ночь не взял трубку (он сам скажет об этом в ночь 6), Алиса винит себя.
     * Кто тот «человек, который слышал», письмо не говорит: по нему Артём ищет сотрудника «Севера», а не кассира.
     */
    private static final String LETTER_TEXT = "«Артём.\n"
        + "Если ты это читаешь — значит, Алиса всё-таки отдала. Значит, я не вернулся.\n"
        + "Я нашёл оригинальные записи. Паша Рябов погиб не из-за меня и не из-за датчиков. Сигнализацию выключили по приказу. "
        + "В журнале записано, чьему.\n"
        + "Но эти записи могут разрушить жизнь ещё одного человека. Он ничего не сделал — он просто слышал. "
        + "А потом испугался и взял их деньги. Я тоже испугался.\n"
        + "Я хочу встретиться с ним и попросить пойти со мной в полицию. Вдвоём нам поверят.\n"
        + "В ту ночь, когда пойду к нему, я тебе позвоню. Возьми трубку, ладно? Хоть раз.\n"
        + "Если я не вернусь — не делай из него чудовище, пока не узнаешь, что произошло.\n"
        + "Михаил.\n"
        + "P.S. Алиса ни в чём не виновата. Это я её уговорил. Скажи ей, она не поверит, если скажу я.\n"
        + "P.P.S. Покорми кота за магазином на Заводской. Он рыжий, наглый, его зовут Пломбир».";

    /** Reading the letter for the first time: the cat gets his name, and the conscience wakes a little. Re-reading changes nothing. */
    private static Scene.Effect readLetter() {
        return st -> {
            if (st.has("READ_LETTER")) return;
            st.set("READ_LETTER");
            st.add(CONSCIENCE, 1);
        };
    }

    /** The envelope from Alice: read it, or not tonight. */
    private Scene letter() {
        return Scene.screen("letter")
            .text("Конверт от Алисы. «Артёму». Почерк ровный, инженерный.")
                .choice("[Прочитать]", "read")
                .choice("[Не читать]", "later")
            .node("later").text("Вы убираете конверт в карман. Не сегодня.")
            .node("read").does(readLetter())
                .say(Story.LETTER_FROM, LETTER_TEXT)
                .text("Вы складываете лист. В углу — круглое пятно от стаканчика. Кофе. Он писал это здесь, у вашей кассы.");
    }

    /** The letter taken out of the pocket or the locker and read right away (again, if it was read before). */
    private Scene letterPage() {
        return Scene.screen("letter_page")
            .text("Вы достаёте конверт. Бумага помялась на сгибах, уголок размок и высох.")
                .does(readLetter())
            .say(Story.LETTER_FROM, LETTER_TEXT)
            .text("Круглое пятно от стаканчика в углу листа. Кофе без сахара.");
    }

    // ---------------------------------------------------------------- night 6: Hobbs and the back room

    /** Hobbs with a scene of his own: he still buys his pumpkin. */
    private void shopHobbs(Scene scene) {
        shop().spawnStoryGuest(art().grandpa, HOBBS, scene, 0, Product.PUMPKIN);
    }

    // ---------------------------------------------------------------- passers-by: a new face every night, each only once

    /*
     * Раньше одни и те же гости (дедушка, таксистка, медсестра) заходили почти каждую ночь со своим обычным разговором.
     * Теперь каждую ночь заходит один новый человек из района — и больше не возвращается. Он берёт {@code wish}
     * (если этот товар сейчас продаётся), у кассы немного говорит, платит за покупку и {@code pay} сверху.
     * Сюжет они не двигают: это просто люди, ради которых магазин открыт ночью.
     */
    private void passerby(TextureRegion[][] look, String name, Scene scene, int pay, Product wish) {
        shop().spawnStoryGuest(look, name, scene, pay, wish);
    }

    /** Leaves a little more money on the counter (or less, when negative: the cashier treats them). */
    private Scene.Effect tip(int amount) {
        return st -> story.addPay(amount);
    }

    /** The cashier cheers up a bit. */
    private Scene.Effect cheer(float energy) {
        return st -> shop().getPlayer().addEnergy(energy);
    }

    /** Night 1: Hobbs wants his pumpkin, but the owner gave all the pumpkins back to the supplier. */
    private Scene n1Hobbs() {
        return Scene.talk("n1_hobbs")
            .say(HOBBS, "— Добрый вечер, дорогуша! Одну тыкву, как всегда.")
            .text("Вы смотрите на полки. Тыкв нет. Морковь, помидоры — и всё.")
            .say(HOBBS, "— Как это нет? Моя Марта без тыквы пирог не испечёт. А без пирога она меня домой не пустит.")
                .choice("«Хозяин обещал завезти. Может, завтра»", "soon", tip(1))
                .choice("«Возьмите морковку. Морковный пирог — тоже пирог»", "carrot", tip(2))
                .choice("«Нет — значит нет»", "no")
            .node("soon").say(HOBBS, "— Завтра так завтра. Передам Марте, пусть пока тесто не ставит.")
            .node("carrot").say(HOBBS, "— Хо-хо! Морковный… Марта скажет, что я старый дурак. И будет права. Давай морковку.")
            .node("no").say(HOBBS, "— Хм. Вечно молодёжь торопится.");
    }

    /** Night 2. */
    private Scene doctor() {
        String who = "Врач";
        return Scene.talk("pass_doctor")
            .say(who, "— Кофе. Самый крепкий, какой есть. Третий вызов за ночь, и все — бабушки с давлением.")
            .say(who, "— Вы тоже по ночам не спите, да? Совет от врача: днём — плотные шторы, а телефон — в другую комнату.")
                .choice("«Спасибо, доктор. Попробую»", "advice", cheer(25))
                .choice("«А вы сами так делаете?»", "self", tip(1))
                .choice("[Просто пробить кофе]", "quiet")
            .node("advice").say(who, "— Никто не пробует. Но сказать я обязан.")
            .node("self").text("Врач смеётся — устало, в кулак.")
                .say(who, "— Я? Я сплю в машине между вызовами. Не повторяйте за мной.")
            .node("quiet").say(who, "— Спасибо. Тихой вам смены.");
    }

    /** Night 4: a cab driver, Rita's colleague. */
    private Scene cabbie() {
        String who = "Валера";
        return Scene.talk("pass_cabbie")
            .say(who, "— Здорово! Ритка говорит, у вас тут кофе нормальный и кассир не спит. Проверим.")
            .say(who, "— Я днём таксую, а ночью… ночью тоже таксую. Ипотека, брат.")
                .choice("«Держитесь. Кофе за мой счёт»", "free", tip(-COFFEE))
                .choice("«Рита сюда всех возит?»", "rita")
                .choice("«Ваш кофе. Следующий!»", "next")
            .node("free").say(who, "— Вот это сервис! Я тебе клиентов привезу, честное таксистское.")
            .node("rita").say(who, "— Рита-то? Она тут каждую ночь. Говорит, после октября здесь тихо стало. Как в библиотеке.")
            .node("next").say(who, "— Понял, не дурак. Работаем.");
    }

    /** Night 5. */
    private Scene student() {
        String who = "Студентка";
        return Scene.talk("pass_student")
            .say(who, "— Здравствуйте… У вас есть что-нибудь, от чего не уснуть? Экзамен в девять, а я на сорок седьмом билете из восьмидесяти.")
                .choice("«Помидор. Витамины, говорят, помогают»", "tomato", tip(1))
                .choice("«Задайте мне вопрос из билета»", "ticket", tip(2))
                .choice("«Идите спать. Утро вечера мудренее»", "sleep")
            .node("tomato").say(who, "— Помидор от сна… Ладно. Хуже уже не будет.")
            .node("ticket").say(who, "— Э-э… «Причины упадка Римской империи»?")
                .text("Вы честно пытаетесь вспомнить. Получается что-то про варваров и налоги.")
                .say(who, "— Ого. Это лучше, чем у меня в конспекте!")
            .node("sleep").say(who, "— Не могу. Если усну — проснусь к обеду. Но спасибо.");
    }

    /** Night 6. */
    private Scene courier() {
        String who = "Курьер";
        return Scene.talk("pass_courier")
            .say(who, "— Здрасьте! Я на минутку, у меня заказ остывает. Морковку возьму — буду грызть по дороге, как заяц.")
            .say(who, "— Сорок второй заказ за смену. Ноги уже не мои.")
                .choice("«Сорок второй? Да вы герой»", "hero", tip(1))
                .choice("«Аккуратнее, там дождь»", "rain", tip(1))
                .choice("[Молча пробить]", "go")
            .node("hero").say(who, "— Скажите это моей коленке.")
            .node("rain").say(who, "— Знаю. Вчера на светофоре чуть не улетел. Спасибо!")
            .node("go").say(who, "— Всё, полетел!");
    }

    /** Night 7. */
    private Scene fisherman() {
        String who = "Рыбак";
        return Scene.talk("pass_fisherman")
            .say(who, "— Доброй ночи. На рыбалку еду — к пяти утра надо быть на озере. Возьму яблок в дорогу.")
            .say(who, "— Жена говорит: ненормальный. А я говорю: рыба ночью тоже не спит, значит, и мне можно.")
                .choice("«Ни хвоста ни чешуи!»", "luck", tip(2))
                .choice("«Возьмите меня с собой»", "take", cheer(20))
                .choice("«Холодно же сейчас»", "cold")
            .node("luck").say(who, "— К чёрту! Спасибо, сынок.")
            .node("take").text("Рыбак смеётся.")
                .say(who, "— В шесть сменишься — приезжай. Озеро за мостом. Тишина такая, что слышно, как туман ложится.")
            .node("cold").say(who, "— Холодно. Зато думать ни о чём не надо. Только поплавок и ты.");
    }

    /** Night 8: the words about calling too late land hard on the cashier. */
    private Scene firefighter() {
        String who = "Пожарный";
        return Scene.talk("pass_firefighter")
            .say(who, "— Вечер добрый. Я из части, что за углом. Ребятам на бутерброды — сыра возьму.")
            .say(who, "— Ночь сегодня тихая. Тьфу-тьфу. Тихая ночь у нас — самая лучшая.")
                .choice("«Пусть так и будет»", "quiet", tip(2))
                .choice("«А что у вас было самое страшное?»", "worst")
                .choice("[Пробить сыр]", "plain")
            .node("quiet").say(who, "— Вот и я говорю.")
            .node("worst").say(who, "— Самое страшное — не огонь. Самое страшное — когда звонят поздно. Пять минут бы раньше — и всё было бы по-другому.")
                .text("Он берёт сыр и уходит. Вы ещё долго смотрите на дверь.")
            .node("plain").say(who, "— Спасибо. Не скучай тут.");
    }

    /** Night 9. */
    private Scene granny() {
        String who = "Бабушка";
        return Scene.talk("pass_granny")
            .say(who, "— Ой, сынок, не спится мне. Старость. Дай-ка молочка — внуку утром кашу сварю.")
            .say(who, "— Ты тут каждую ночь сидишь? Бледный какой. Ешь хоть что-нибудь?")
                .choice("«Ем, бабушка. Иногда»", "eat", cheer(40))
                .choice("«Не до еды сейчас»", "busy")
                .choice("«Спокойной ночи, бабушка»", "bye", tip(1))
            .node("eat").text("Бабушка достаёт из сумки пирожок в салфетке и кладёт на прилавок.")
                .say(who, "— С капустой. Сама пекла. И не спорь.")
            .node("busy").say(who, "— Всем не до еды. А потом — в больницу. Ты смотри мне.")
            .node("bye").say(who, "— И тебе, сынок. Хотя какая у тебя ночь…");
    }

    /** Night 10. */
    private Scene musician() {
        String who = "Музыкант";
        return Scene.talk("pass_musician")
            .say(who, "— Привет. Только с концерта. Играли в баре на Заводской: пришло семь человек, трое из них — бармены.")
            .say(who, "— Хочешь, сыграю? Бесплатно. Ну, почти: за яблоко.")
                .choice("«Сыграйте»", "play", all(cheer(30), tip(-Product.APPLE.getPrice())))
                .choice("«Семь человек — это уже публика»", "fans", tip(2))
                .choice("«Здесь нельзя играть»", "no")
            .node("play").text("Он садится на ящик у двери и тихо играет что-то медленное. Холодильники гудят в такт.")
                .say(who, "— Это про ночь. Названия пока нет. Может, «Касса номер один»?")
            .node("fans").say(who, "— Вот! Вот так и надо думать. Запишу в песню.")
            .node("no").say(who, "— Понял. Тишина — тоже музыка. Только скучная.");
    }

    /** Night 11. */
    private Scene dad() {
        String who = "Папа";
        return Scene.talk("pass_dad")
            .say(who, "— Тсс… Простите. Он только уснул в машине, я на минуту. Молоко — и что-нибудь, чтобы самому не уснуть за рулём.")
            .say(who, "— Третью ночь катаю его по району. Только в машине и спит.")
                .choice("«Скоро пройдёт. Говорят, к году легче»", "soon")
                .choice("[Пробить молоко беззвучно, двумя пальцами]", "quiet", tip(1))
                .choice("«Подождите. Вот, возьмите кофе. За мой счёт»", "coffee", st -> shop().spend(COFFEE))
            .node("soon").say(who, "— Говорят. Я уже никому не верю. Но спасибо.")
            .node("quiet").text("Он благодарно кивает и уходит на цыпочках, хотя ребёнок спит в машине.")
            .node("coffee").say(who, "— Спасибо. Серьёзно, спасибо. Вы не представляете.");
    }

    /** Night 12. */
    private Scene sweeper() {
        String who = "Дворник";
        return Scene.talk("pass_sweeper")
            .say(who, "— Доброй ночи. Я с улицы, двор мету. Листья, будь они неладны: метёшь, а они опять.")
            .say(who, "— Кот ваш рыжий у задней двери — я его не гоняю. Пусть сидит. Каждому нужно место, где ждать.")
                .choice("«Он ждёт хозяина»", "owner")
                .choice("«Спасибо, что не гоняете»", "thanks", tip(1))
                .choice("[Пробить и промолчать]", "quiet")
            .node("owner").say(who, "— Знаю. Все знают. Только никто не говорит.")
            .node("thanks").say(who, "— Да я и сам, бывает, жду. Весну.")
            .node("quiet").say(who, "— Ну, бывай.");
    }

    private Scene n6Hobbs() {
        return Scene.talk("n6_hobbs")
            .text("Мистер Хоббс берёт тыкву. Сегодня он не торопится.")
            .say(HOBBS, "— Михаила-то нашего жалко. Он мне тыквы до машины носил, у меня спина.")
            .say(HOBBS, "— А до этого — тридцать лет на «Севере». Я, дорогуша, этот завод знаю, когда он ещё «Красной насосной» был. Гаврилова знаю. Тот ещё в девяностые… Ну да ладно.")
            .say(HOBBS, "— А кот этот рыжий — Мишкин. Каждую ночь ему сосиску выносил. Вот он и сидит. Ждёт.")
            .does(flag("HOBBS_MET"))
                .choice("«Что Гаврилов?»", "gav", flag("HOBBS_GAVRILOV"))
                .choice("«Мне надо работать».", "work")
                .choiceIf(atLeast(CONSCIENCE, 2), "«Вы когда-нибудь молчали о чём-то, о чём надо было сказать?»", "silent", flag("HOBBS_OPEN"))
            .node("gav").say(HOBBS, "— Гаврилов подписывал все приказы по технике безопасности. Всегда. И в марте тоже, дорогуша. Я-то знаю, кто там что подписывает.")
            .node("work").say(HOBBS, "— Вечно молодёжь…")
                .text("Знакомые слова. Только сегодня он не улыбается.")
            .node("silent").text("Хоббс долго молчит.")
                .say(HOBBS, "— Марта знает. Больше никто.")
                .text("Он забирает тыкву и уходит, не попрощавшись.");
    }

    private Scene n6Artem() {
        Scene scene = Scene.talk("n6_artem")
            .text(Lang.story("{0} берёт кофе. Сегодня он не уходит сразу.", Lang.story(artem())))
            .does(flag("ARTEM_NAMED"))
            .say("Артём", "— Мама думает, Миша уехал. В командировку. Я не смог ей сказать.")
            .say("Артём", "— В ту ночь он мне звонил. В два с чем-то. Я видел, что он звонит, — и не взял. Устал. Думал, утром перезвоню.")
            .say("Артём", "— Утром мне позвонили из больницы.")
                .choice("«Вы не могли знать».", "a", add(ARTEM_TRUST, 2))
                .choice("«Он рассчитывал на вас».", "b", flag("ARTEM_RELIED"))
                .choice("«Вы ищете виноватого, чтобы не винить себя».", "c", add(ARTEM_TRUST, -2))
                .choiceIf(atLeast(CONSCIENCE, 3), "«Той ночью он был не один».", "d",
                    all(add(CONSCIENCE, 1), add(ARTEM_TRUST, 1), flag("NOT_ALONE")))
            .node("a").say("Артём", "— Спасибо. Я никому этого не говорил.").then("pay")
            .node("b").text("Артём долго молчит.").say("Артём", "— Да. Именно на это.").then("pay")
            .node("c").text("Артём уходит, не забрав сдачу.")
            .node("d").say("Артём", "— Что?")
                .say(YOU, "— Так… Хочется думать, что в последнюю ночь рядом кто-то был.")
                .text("Артём смотрит на вас. Запоминает.")
                .then("pay");
        return withLetter(scene);
    }

    /** Wiping the puddle on night 6: behind the rack is the old video recorder. */
    void dvrFound() {
        story.play(Scene.screen("dvr")
            .text("Лужа натекла за стеллаж. Вы отодвигаете коробки — и видите старый видеорегистратор. На нём мигает зелёная лампочка.")
            .text("Его забыли отключить, когда ставили новые камеры. Всё это время он писал.")
                .choice("[Взять]", "take", all(flag("TOOK_DVR"), st -> st.put(DVR, Where.POCKET)))
                .choice("[Оставить]", "leave", st -> st.put(DVR, Where.FOUND))
            .node("take").text("Регистратор тяжёлый и тёплый. Вы прячете его в свой шкафчик у кассы.")
            .node("leave").text("Вы задвигаете коробки обратно."));
    }

    // ---------------------------------------------------------------- night 7: contradictions

    private Scene hobbsSausage() {
        return Scene.talk("hobbs_sausage")
            .say(HOBBS, "— Сосиски для кота берёшь? Правильно. Кто-то же должен.");
    }

    private Scene n7Note() {
        return Scene.screen("n7_note")
            .text("На кассе записка.")
            .say(VIKTOR, "«Полиция просит старый регистратор за 14 октября. Он где-то на складе. Найди и оставь у кассы — утром заберут. В.П.»")
            .go(st -> st.where(DVR) == Where.POCKET ? "has" : "none")
            .node("none").text("Регистратор… Тот, что за стеллажом. Утром Виктор Палыч найдёт его сам.")
            .node("has").text("Регистратор у вас, в шкафчике. До утра ещё далеко.")
                .choice("[Подключить к компьютеру в подсобке и посмотреть]", "view")
                .choice("[Не смотреть]", "decide")
            .node("view").does(flag("SAW_DVR"))
                .text("Зернистая картинка. Камера над кассой. 14 октября.")
                .text("02:17 — Михаил у кассы. Серое пальто.")
                .text("02:19 — вы открываете дверь склада. Михаил идёт за вами.")
                .text("02:39 — вы возвращаетесь. Один. Вытираете лицо рукавом.")
                .text("Больше на записи ничего нет.")
                .then("decide")
            .node("decide").text("Что делать с регистратором?")
                .choice("[Оставить у кассы как есть]", "given", all(add(CONSCIENCE, 1), st -> st.put(DVR, Where.GIVEN)))
                .choice("[Стереть 14 октября и оставить у кассы]", "wiped", all(add(CONSCIENCE, -2), flag("DVR_WIPED"), st -> st.put(DVR, Where.DESTROYED)))
                .choice("[Сказать, что не нашёл, и спрятать]", "hidden", all(add(CONSCIENCE, -1), st -> st.put(DVR, Where.HIDDEN)))
                .choice("[Разбить и выбросить]", "broken", all(add(CONSCIENCE, -2), add(SUSPICION, 1), st -> st.put(DVR, Where.DESTROYED)))
                .choiceIf(has("SAW_DVR"), "[Скопировать запись на телефон, а регистратор оставить у кассы]", "copy",
                    all(flag("DVR_COPY"), st -> st.put(DVR, Where.GIVEN)))
            .node("given").text("Регистратор стоит у кассы. Утром его заберут.")
            .node("wiped").text("Четырнадцатое октября. Удалить? Да. Пустота на месте двадцати минут.")
            .node("hidden").text("Вы убираете регистратор поглубже в шкафчик.")
            .node("broken").text("Корпус трескается с первого удара. Утром Виктор Палыч будет кричать: «Как это — нет? Он же был!»")
            .node("copy").text("Видео копируется на телефон. Сорок секунд. Вы смотрите на полоску загрузки и не дышите.");
    }

    private void n7Police() {
        guest(art().orlov, ORLOV, n7Orlov(), COFFEE);          // Орлов первый в очереди, Белова — за ним
        shop().spawnStoryGuest(art().belova, BELOVA, Scene.talk("belova_quiet").text("Белова молча смотрит на дверь склада."), 0, null);
    }

    private Scene n7Orlov() {
        Array<String[]> caught = new Array<>();
        if (s.has("LIE_CAMERA")) caught.add(new String[]{ORLOV, "— Вы говорили, что камеры не работают. Брат Соколова нам рассказал. А они работают."});
        if (s.has("LIE_NOT_ON_SHIFT")) caught.add(new String[]{ORLOV, "— В графике Виктора Павловича вы стоите на ту ночь."});
        if (s.has("RITA_ROOF")) caught.add(new String[]{BELOVA, "— Мы заглянули на ваш склад. Крыша сухая."});

        Scene scene = Scene.talk("n7_orlov").text("Орлов и Белова. Орлов берёт кофе. Белова не берёт ничего.");
        if (caught.isEmpty()) {
            return scene.text("Белова смотрит на служебную дверь.").say(ORLOV, "— Хорошей смены.");
        }
        for (String[] line : caught) {
            scene.say(line[0], line[1]).does(all(add(CONTRADICTIONS, 1), add(SUSPICION, 1)));
        }
        return scene.text("Они ждут ответа.")
                .choice("«Я продавец, не техник. Не помню».", "dunno", add(SUSPICION, 2))
                .choice("«Наверное, я перепутал».", "mixed", all(add(SUSPICION, 1), add(CONSCIENCE, 1)))
                .choiceIf(atLeast(CONSCIENCE, 2), "«Михаил приходил. Он позвал меня выйти. Мы поговорили, и он ушёл».", "half",
                    all(add(CONSCIENCE, 1), add(SUSPICION, 1), flag("HALF_TRUTH")))
            .node("dunno").say(ORLOV, "— Надеюсь, в следующий раз ваши ответы будут точнее.")
            .node("mixed").say(ORLOV, "— Бывает.").text("Белова смотрит на дверь склада.")
            .node("half").say(ORLOV, "— Куда ушёл?")
                .say(YOU, "— …Я не смотрел.")
                .say(ORLOV, "— Это первый ответ за сегодня, который похож на правду. Почти.");
    }

    // ---------------------------------------------------------------- night 8: the ramp

    private Scene aliceShort() {
        return Scene.talk("alice_short")
            .say(ALICE, "— Миша говорил: самое страшное — не не сказать правду. Самое страшное — сказать её слишком поздно.");
    }

    private Scene orlovShort() {
        return Scene.talk("orlov_short")
            .say(ORLOV, "— Мне тоже иногда хочется найти работу, где от меня ничего не зависит.")
            .say(ORLOV, "— Люди думают, молчание ничего не меняет. Иногда это самое громкое признание.");
    }

    private Scene n8Gena() {
        return Scene.screen("n8_gena")
            .text("Сигналит грузовик. Но не у входа — у служебной двери.")
            .text("Скрежет ключа в замке. Гена открывает служебную дверь сам — новым ключом Виктора Палыча.")
            .say(GENA, "— Там машины, мне не развернуться. Хорошо хоть Палыч ключ дал, а то бы ты опять «потерял».")
            .text("Служебная дверь открыта впервые за три недели. Идёт дождь. Кот сидит на пандусе — на одном и том же месте.")
            .text("Гена ставит коробки у ворот склада, хлопает дверью кабины и уезжает.");
    }

    /** The fifth box out of the truck on night 8 brings back the night of 14 October. */
    void boxUnloaded(int count) {
        if (story.night() == 8 && count >= 5 && !s.has("FLASHBACK_DONE")) story.play(flashback(true));
    }

    private Scene flashback(boolean onRamp) {
        return Scene.screen("flashback")
            .does(flag("FLASHBACK_DONE"))
            .text("Некоторые воспоминания не возвращаются. Они никуда не уходили.")
            .text("14 октября. 02:21. Пандус. Дождь.")
            .say(MIKHAIL, "— Здесь оригинальные журналы. Всё. Кто приказал, кто выполнил, во сколько.")
            .say(YOU, "— Я же сказал — не хочу в этом участвовать.")
            .say(MIKHAIL, "— Ты уже участвуешь. С марта.")
            .say(YOU, "— Я просто продал ему сигареты.")
            .say(MIKHAIL, "— А я просто выключил сигнализацию. По приказу. А потом Пашу хоронили в закрытом гробу.")
            .say(MIKHAIL, "— Завтра я иду в полицию. Журналов мало — скажут, что я их подделал. Мне нужен свидетель. Ты слышал его звонок. Вдвоём нам поверят.")
            .say(YOU, "— Я взял у них деньги, Миш. Я отдал им запись с камеры. Ты знаешь, как это будет выглядеть?")
            .say(MIKHAIL, "— Знаю. Поэтому тебе и надо прийти самому. Пока не поздно.")
            .text("Прошлое не изменится. Но что вы признаёте себе — решаете вы.")
                .choice("«Я пойду с тобой».", "with", add(CONSCIENCE, 1))
                .choice("«Меня посадят. Ты этого не понимаешь».", "prison")
                .choice("«Отдай мне. Я сам решу».", "give", add(CONSCIENCE, -1))
            .node("with").text("Михаил улыбается и протягивает флешку. Вы тянетесь за ней — и хватаете его за руку.")
                .say(YOU, "— А если я передумаю?")
                .then("fight")
            .node("prison").say(MIKHAIL, "— Я понимаю. Я тоже рискую.")
                .text("Михаил прячет флешку в карман. Вы хватаете его за руку.")
                .then("fight")
            .node("give").say(MIKHAIL, "— Ты в марте уже решил сам. Я думал, ты передумал.")
                .text("Михаил разворачивается к двери. Вы хватаете его за плечо.")
                .then("fight")
            .node("fight").text("Борьба. Толчок. Михаил падает и ударяется головой о край пандуса. Флешка скользит по мокрому бетону.")
                .say(YOU, "— Миш?")
                .text("Ответа нет. Вы садитесь рядом и достаёте телефон.")
                .then("phone")
            .node("phone").text("На экране набрано: 112.")
                .choice("[Вызов]", "call")
                .timeout(10f, 0)
            .node("call").text("Гудок… 1… 2… 3… 4…")
                .text("Палец сам нажимает «Сбросить».")
                .text("В памяти ты всегда нажимаешь. И всегда сбрасываешь.")
                .text("Вы поднимаете флешку. Уходите внутрь. Закрываете дверь. В 02:50 пробиваете кофе Рите.")
                .go(st -> onRamp ? "back" : Scene.END)
            .node("back").text("Пандус. Сейчас. Вы стоите с коробкой в руках. Машина Гены давно уехала.")
                .text("Кот сидит у двери и смотрит на вас.")
                .say(YOU, "(тихо) — Я мог позвонить. Я просто мог позвонить.");
    }

    private Scene n8Thoughts() {
        return Scene.screen("n8_thoughts")
            .text("Смена закончилась. Вы сидите на ящике у кассы. Магазин тихий.")
                .choice("«Я виноват».", "guilty", add(CONSCIENCE, 2))
                .choice("«Я не хотел, чтобы он умер».", "meant", add(CONSCIENCE, 1))
                .choice("«Он сам поставил меня в это положение».", "him", add(CONSCIENCE, -2))
            .node("guilty").text("«Я толкнул его. Я набрал и сбросил. Он прожил до утра. Сэм сказала — на час раньше, и…\n"
                    + "А теперь его брат каждую ночь покупает у меня кофе».").then("box")
            .node("meant").text("«Я не хотел. Но я ушёл. И это уже было моё решение».").then("box")
            .node("him").text("«Он мог не приходить. Мог дать мне время…\nТогда почему я не сплю?»").then("box")
            .node("box").does(st -> {
                    if (st.where(DRIVE) == Where.UNKNOWN) st.put(DRIVE, Where.FOUND);
                })
                .text("На складе, среди коробок из-под тыкв, стоит одна. Вы знаете, что в ней.\n"
                    + "(Решить, что с ней делать, можно у шкафчика справа от кассы: [E].)");
    }

    // ---------------------------------------------------------------- night 9: the man from Sever-12

    private Scene n9BelovaCall() {
        return Scene.screen("n9_belova")
            .text("Звонит телефон на кассе.")
            .say(BELOVA, "— Регистратор кто-то чистил. Ровно за четырнадцатое. Мы поговорим.")
            .text("Гудки.")
            .does(all(add(SUSPICION, 3), add(CONTRADICTIONS, 1)));
    }

    private Scene n9Gavrilov() {
        return Scene.talk("n9_gavrilov")
            .text("Дорогое пальто. На Заводской стоит его машина. Он ничего не покупает.")
            .say(GAVRILOV, "— А, кассир. Давно не виделись. Хорошо устроились. Тихо.")
            .say(GAVRILOV, "— Я знаю, что Соколов перед смертью кое-что нашёл. И знаю, что шёл он в ту ночь сюда. Не к брату. Сюда.")
            .say(GAVRILOV, "— Если эта вещь у вас — я хотел бы её получить. На тех же условиях, что в марте. Даже лучше.")
            .say(GAVRILOV, "— А если нет — подумайте, как будет выглядеть кассир, который взял деньги и отдал запись. Вы ведь тоже в этом деле. С марта.")
            .then("answer")
            .node("answer").text("Он ждёт.")
                .choiceIf(st -> st.get(CONSCIENCE) >= 1 && !st.has("RECORDING"), "[Незаметно включить запись на телефоне]", "answer",
                    all(flag("RECORDING"), st -> st.put(GAV_TAPE, Where.POCKET)))
                .choice("«У меня ничего нет».", "nothing", flag("GAV_OFFER"))
                .choice("«Сколько?»", "price", flag("GAV_OFFER"))
                .choiceIf(atLeast(CONSCIENCE, 3), "«Она у меня. Вы её не получите».", "refuse", add(CONSCIENCE, 1))
                .choiceIf(has("HOBBS_GAVRILOV"), "«Хоббс говорил, вы и в девяностые…»", "hobbs", flag("GAV_OFFER"))
                .choiceIf(st -> st.where(DRIVE) == Where.POCKET, "[Отдать флешку]", "sell", null)
            .node("nothing").say(GAVRILOV, "— Конечно.")
                .text("Он оставляет на прилавке карточку с номером.")
                .say(GAVRILOV, "— Предложение в силе. До конца недели.")
            .node("price").say(GAVRILOV, "— Пятьсот. Наличными. Сегодня, завтра — когда скажете.")
                .text("Номер он оставляет на прилавке. Вы кладёте её в шкафчик у кассы — оттуда и позвонить можно.")
            .node("refuse").say(GAVRILOV, "— Вы не понимаете, во что лезете.")
                .text("Он уходит. Машина на Заводской стоит ещё долго.")
            .node("hobbs").text("Гаврилов впервые теряет самообладание.")
                .say(GAVRILOV, "— Хоббс? Старый… Что он вам наплёл? Я в марте сделал то, что делал всегда: чтобы завод работал. Соколов выключил — Соколов и ответил.")
                .say(GAVRILOV, "— …Забудьте.")
                .does(st -> {
                    if (st.has("RECORDING")) st.set("GAV_TAPE_STRONG");      // на записи он проговорился про март
                })
            .node("sell").does(st -> sellDrive(500))
                .text("Гаврилов кладёт на прилавок конверт. Толстый.")
                .text("Дверь закрывается. Тишина.");
    }

    private void sellDrive(int price) {
        s.put(DRIVE, Where.SOLD);
        s.add(CONSCIENCE, -4);
        shop().addMoney(price);
    }

    private Scene n9Artem() {
        Scene scene = Scene.talk("n9_artem").text(Lang.story("{0} берёт кофе без сахара.", Lang.story(artem())));
        if (s.has("LETTER_READ_BY_ARTEM")) {
            scene.say("Артём", "— Брат пишет про человека, который испугался. Кто-то с «Севера». Я найду его.")
                .choiceIf(st -> st.where(DRIVE) == Where.POCKET, "«Артём… подожди».", "early", null)
                .choice("[Пробить кофе]", "pay")
            .node("early").does(st -> {
                st.set("FINAL_DONE");
                story.play(finalTalk(), null, 0);               // признание раньше финала: тот же разговор, что в ночь 12
            });
        }
        return withLetter(scene);
    }

    // ---------------------------------------------------------------- night 10: envelopes

    private Scene n10Alice() {
        return Scene.talk("n10_alice")
            .text("Алиса покупает конверты.")
            .say(ALICE, "— Раньше письмо можно было не отправить. Теперь сообщение уходит, даже если передумал.")
            .go(st -> st.get(ALICE_TRUST) >= 2 ? "tell" : "plain")
            .node("plain").text("Она ждёт сдачу.")
                .choice("[Пробить конверты]", Scene.END)
                .choiceIf(st -> st.where(DRIVE) == Where.POCKET, "[Положить флешку в конверт и отдать: «Кто-то оставил на складе. Похоже, Михаила»]", "anon", null)
            .node("tell").say(ALICE, "— Михаил говорил, что у него есть свидетель. Кто-то слышал, как Гаврилов той ночью отдавал приказ. Имени он не называл: человек и так напуган. Михаил его жалел. Говорил — он не злой, он просто боится.")
                .say(ALICE, "— В ту ночь Миша шёл к нему. Мне кажется, этот человек знает, что случилось. Я хочу его найти.")
                .text("Она говорит это, глядя на витрину, а не на вас.")
                .choice("«Я помогу вам его найти».", "help", all(add(ALICE_TRUST, 1), flag("ALICE_HELP")))
                .choice("«Не ищите. Это опасно».", "danger")
                .choiceIf(atLeast(CONSCIENCE, 4), "«Это был я».", "confess", null)
                .choiceIf(st -> st.where(DRIVE) == Where.POCKET, "[Положить флешку в конверт и отдать: «Кто-то оставил на складе. Похоже, Михаила»]", "anon", null)
                .choiceIf(atMost(CONSCIENCE, -3), "«Знаете, мне кажется, вы сами что-то скрываете».", "doubt", all(add(ALICE_TRUST, -2), flag("DOUBTED_ALICE")))
            .node("help").say(ALICE, "— Правда? Спасибо. Я зайду ещё.")
            .node("danger").say(ALICE, "— Для кого?")
            .node("confess").does(all(st -> st.confess("alice"), flag("ALICE_DEADLINE")))
                .text("Алиса садится на ящик у кассы. Долго молчит.")
                .say(ALICE, "— Он шёл к вам. С тем, что я ему дала.")
                .say(ALICE, "— Я не буду звонить в полицию.")
                .say(ALICE, "— Скажите Артёму. Сами. Я дам вам два дня.")
            .node("anon").does(all(flag("ANON_ALICE"), st -> st.put(DRIVE, Where.ANON)))
                .go(st -> st.get(ALICE_TRUST) >= 3 ? "knows" : "believes")
            .node("knows").text("Алиса смотрит на вас очень долго.")
                .text("Она понимает. И ничего не говорит.")
                .say(ALICE, "— Спасибо.")
            .node("believes").say(ALICE, "— Господи… Спасибо. Я знаю, что с этим делать.")
            .node("doubt").say(ALICE, "— Что?..")
                .text("Она уходит, не попрощавшись.");
    }

    private Scene n10Artem() {
        Scene scene = Scene.talk("n10_artem").text(Lang.story("{0} берёт кофе без сахара.", Lang.story(artem())));
        if (s.where(LETTER) == Where.DESTROYED && s.has("ALICE_GAVE_LETTER")) {
            scene.say("Артём", "— Алиса говорит, она отдавала тебе письмо. Для меня. Где оно?")
                    .choice("«Я его выбросил».", "threw", all(add(ARTEM_TRUST, -3), add(CONSCIENCE, 1)))
                    .choice("«Не было никакого письма».", "lie", all(add(ARTEM_TRUST, -2), add(CONTRADICTIONS, 1)))
                .node("threw").say("Артём", "— Выбросил.").text("Больше он ничего не говорит.").then("pay")
                .node("lie").say("Артём", "— У Алисы есть копия. Она мне показала. Не ври мне.").then("pay");
        } else {
            scene.text("Сегодня он молчит.");
        }
        return withLetter(scene);
    }

    // ---------------------------------------------------------------- night 11: a night of talks

    private Scene n11Hobbs() {
        return Scene.talk("n11_hobbs")
            .say(HOBBS, "— В восемьдесят шестом на «Насосной» погиб парень. Мой сменщик. Я знал, кто виноват, — я и мастер. Мастер сказал — промолчим. Я промолчал.")
            .say(HOBBS, "— Сорок лет, дорогуша. Марта знает. Пирог печёт. А я всё равно каждую ночь на ту смену возвращаюсь.")
            .say(HOBBS, "— Не будь мной, сынок.")
            .does(all(add(CONSCIENCE, 2), flag("HOBBS_STORY")))
                .choice("«Спасибо, мистер Хоббс».", "thanks")
                .choiceIf(atLeast(CONSCIENCE, 4), "[Рассказать ему правду]", "truth", st -> st.confess("hobbs"))
            .node("thanks").text("Он кивает и уходит со своей тыквой.")
            .node("truth").text("Хоббс слушает, не перебивая. Потом кладёт руку вам на плечо.")
                .say(HOBBS, "— Значит, ещё не поздно, сынок. Мне тогда этого никто не сказал.");
    }

    private Scene n11Sam() {
        return Scene.talk("n11_sam")
            .say(SAM, "— Две шоколадки. Как обычно.")
                .choice("«Тот парень, про которого вы рассказывали… Если бы вы знали, кто его оставил — что бы вы сделали?»", "ask", add(CONSCIENCE, 1))
                .choiceIf(atLeast(CONSCIENCE, 3), "[Рассказать Сэм правду]", "truth", all(st -> st.confess("sam"), add(CONSCIENCE, 2), st -> story.setPay(0)))
                .choice("«Хорошей ночи, Сэм».", "bye")
            .node("ask").say(SAM, "— Не знаю. Наверное, спросила бы — почему.")
                .say(SAM, "— А потом сказала бы ему пойти и рассказать. Пока он ещё может сам.")
            .node("truth").text("Вы говорите. Коротко. Пандус, флешка, звонок.")
                .text("Сэм отходит от кассы.")
                .say(SAM, "— Я держала его за руку в шесть утра.")
                .text("Она уходит, не взяв шоколадку.")
            .node("bye").say(SAM, "— И вам.");
    }

    private Scene n11Rita() {
        return Scene.talk("n11_rita")
            .text("Рита серьёзна. Сегодня её счётчик не тикает.")
            .say(RITA, "— Ко мне полиция приходила. Спрашивали про ту ночь. Я сказала, что приду завтра. Подумать хотела.")
            .say(RITA, "— Ты был мокрый. Ты стоял за кассой и трясся. Я тогда решила, что ты болеешь.")
                .choice("«Скажи им, как было».", "tell", all(add(CONSCIENCE, 2), add(RITA_TRUST, 1), flag("RITA_TELLS")))
                .choiceIf(atLeast(RITA_TRUST, 1), "«Не говори им ничего. Пожалуйста».", "hush", all(flag("LIE_RITA"), add(CONSCIENCE, -2)))
                .choice("«Мне нечего скрывать».", "nothing", flag("RITA_TELLS"))
                .choice("[Промолчать]", "silent", st -> {
                    if (st.get(RITA_TRUST) <= 0) st.set("RITA_TELLS");
                })
            .node("tell").say(RITA, "— Ты понимаешь, что ты сейчас сказал?").say(YOU, "— Да.")
            .node("hush").say(RITA, "— Ради тебя. Не ради них.")
            .node("nothing").text("Рита пожимает плечами.").say(RITA, "— Тогда расскажу как есть.")
            .node("silent").text("Рита долго смотрит на вас. Потом уходит.");
    }

    private Scene n11Cat() {
        return Scene.talk("n11_cat")
            .text("Кот запрыгивает на прилавок. В магазине пусто. Только гудят холодильники.")
                .choice("[Рассказать коту]", "tell", all(st -> st.confess("cat"), add(CONSCIENCE, 1)))
                .choice("[Погладить кота]", "pet", st -> shop().getPlayer().addEnergy(30))
            .node("tell").say(YOU, s.has("READ_LETTER")
                    ? "— Я толкнул его, Пломбир. А потом пошёл продавать кофе."
                    : "— Я толкнул его. А потом пошёл продавать кофе.")
                .text("Кот не уходит.")
            .node("pet").text("Мур-р-р. Тёплый, тяжёлый, живой.");
    }

    // ---------------------------------------------------------------- night 12: Artyom knows

    private Scene ritaTold() {
        return Scene.talk("rita_told")
            .say(RITA, "— Я сказала им как было. Не обижайся. Я двенадцать часов за рулём — мне нельзя ещё и это везти.");
    }

    /** The final talk with Artyom (night 12, or earlier if the cashier starts it himself). */
    Scene finalTalk() {
        int known = 0;
        Scene scene = Scene.talk("final")
            .does(all(flag("FINAL_DONE"), flag("ARTEM_NAMED")))
            .text("Артём заходит. Кофе он не берёт. Кладёт на прилавок то, что у него есть.")
            .text("Чек. Мятый, промокший и высохший.");
        if (s.has("LETTER_READ_BY_ARTEM")) {
            scene.text("Письмо Михаила.");
            known++;
        }
        if (s.where(DVR) == Where.GIVEN) {
            scene.text("Телефон. На экране — кадры с камеры над кассой. Полиция показала ему запись.");
            known++;
        }
        if (s.where(StoryState.Clue.RITA) == Where.GIVEN) {
            scene.say("Артём", "— Рита сказала, ты был мокрый.");
            known++;
        }
        if (s.where(PHONE) == Where.GIVEN) {
            scene.say("Артём", "— Знаешь, кто звонил в 112 в ту ночь? Не брат. Звонили с твоего номера. В 02:34. Четыре секунды.");
            known++;
        }
        if (known == 0) {
            scene.say("Артём", "— Я не могу ничего доказать. Я просто спрашиваю. Как человек человека.");
        } else {
            scene.say("Артём", "— Ты был здесь той ночью. Он вышел с тобой. И не вернулся.")
                .say("Артём", "— Я не пришёл драться. Я хочу знать, что было.");
        }
        scene.then("ask")
            .node("ask").text("Он ждёт.")
                .choiceIf(atLeast(CONSCIENCE, 2), "«Да. Я расскажу всё».", "full", null)
                .choice("«Мы спорили. Он упал. Я ушёл».", "partial", null)
                .choice("«Ты ошибаешься».", "deny", null)
                .choiceIf(atMost(CONSCIENCE, -3), "«Спроси Алису. Она что-то знает».", "accuse", null)
                .choiceIf(has("DVR_COPY"), "[Молча показать запись с камеры на телефоне]", "video", null)
                .choiceIf(st -> st.has("NOT_ALONE") && st.get(CONSCIENCE) >= 3,
                    "«Я говорил тебе: той ночью он был не один. Он был со мной».", "full", null)
                .choice("[Молча выйти через служебную дверь]", "flee", null)
            .node("video").does(all(add(CONSCIENCE, 1), flag("SHOWED_VIDEO")))
                .text("Вы молча разворачиваете телефон экраном к Артёму. На видео вы открываете дверь склада. Михаил идёт за вами.")
                .say("Артём", "— Почему ты мне это показываешь?")
                .say(YOU, "— Потому что вслух я не могу.")
                .then("full");
        fullConfession(scene);
        scene.node("partial").say(YOU, "— Мы поспорили. Он упал. Я испугался и ушёл.")
                .say("Артём", "— Люди не умирают от того, что падают.")
                .say(YOU, "— Я сказал всё, что могу.")
                .go(st -> st.get(ARTEM_TRUST) >= 3 ? "chance" : "police")
            .node("chance").say("Артём", "— Я хочу тебе верить. Но каждый раз, когда ты говоришь «всё», я вспоминаю, что Мише кто-то тоже сказал «всё» — и ушёл.")
                .choice("«Да. Я расскажу всё».", "full")
                .choice("«Ты ошибаешься».", "deny")
            .node("police").does(all(flag("PARTIAL"), flag("ARTEM_KNOWS")))
                .say("Артём", "— Тогда дальше — с полицией.")
                .text("Он уходит.")
            .node("deny").does(flag("DENIED"))
                .say(YOU, "— Ты ошибаешься.")
                .say("Артём", "— Я надеялся, что ошибаюсь.")
                .say("Артём", "— Знаешь, зачем я сюда ходил? Не убийцу искать. Хотел найти того, кто видел его последним. Узнать, каким он был в тот вечер.")
                .say("Артём", "— Теперь я знаю достаточно.")
            .node("accuse").does(all(flag("ACCUSED_ALICE"), flag("LIE_ALICE"), add(ARTEM_TRUST, -2), add(SUSPICION, 2)))
                .say(YOU, "— Спроси Алису. Она что-то знает. Это она дала ему журналы — и знала, куда он идёт.")
                .say("Артём", "— Ты только что сказал, что ничего не знаешь о той ночи. А теперь знаешь, чего хотела Алиса?")
                .text("Он уходит. Медленно.")
                .does(st -> story.endNow(Endings.accused(st)))
            .node("flee").go(st -> st.holds(DRIVE) ? "fleeDrive" : "fleeNow")
            .node("fleeDrive").text("Вы выходите из-за кассы. Артём смотрит вам в спину.")
                .choice("[Оставить флешку на кассе и уйти]", "fleeNow", flag("DRIVE_LEFT"))
                .choice("[Уйти]", "fleeNow")
            .node("fleeNow").does(all(flag("FLED"), st -> story.endNow(Endings.Ending.K)))
                .text("Служебная дверь. Пандус. Дождь.");
        return scene;
    }

    private void fullConfession(Scene scene) {
        scene.node("full").say(YOU, "— Он пришёл ко мне. С флешкой. Он хотел, чтобы мы вместе пошли в полицию — рассказать про март. Про «Север». Я испугался.")
                .say(YOU, "— Мы дрались за флешку. Я толкнул его. Он ударился. Я набрал скорую и сбросил.")
                .say(YOU, "— Потом я вернулся сюда. И продавал кофе до шести утра.")
                .does(st -> st.confess("artem"))
                .text("Артём отступает от кассы.")
                .say("Артём", "— Я каждую ночь приходил и рассказывал тебе о нём.")
                .say(YOU, "— Я знаю.")
                .say("Артём", "— Нет. Ты не знаешь.")
                .go(st -> st.holds(DRIVE) ? "drive" : st.where(DRIVE) == Where.ANON ? "late" : "half")
            .node("drive").text("Флешка. Она всё ещё у вас.")
                .choice("[Положить флешку на прилавок]", "put")
                .choice("[Промолчать о ней]", "half")
            .node("put").say(YOU, "— Здесь то, что он нёс. Это надо отдать. Его имя должно быть чистым.")
                .does(all(flag("DRIVE_FINAL"), st -> st.put(DRIVE, Where.GIVEN)))
                .go(st -> st.has("LETTER_READ_BY_ARTEM") && st.get(ARTEM_TRUST) >= 4 ? "together" : "call")
            .node("together").text("Артём долго смотрит на флешку. Потом на письмо.")
                .text("«Не делай из него чудовище, пока не узнаешь».")
                .say("Артём", "— Он хотел, чтобы вы пошли вместе.")
                .say("Артём", "— Закрывай кассу. Пойдём.")
                .does(st -> story.endNow(Endings.Ending.A))
            .node("call").text("Артём достаёт телефон и набирает номер.")
                .does(st -> story.endNow(Endings.Ending.B))
            .node("late").say(YOU, "— Журналы в полицию отправил я. Без имени.")
                .say("Артём", "— …Зачем? Чтобы мы тебя благодарили?")
                .does(all(flag("B_LATE"), st -> story.endNow(Endings.Ending.B)))
            .node("half").text("Журналов больше нет. Есть только то, что вы сказали.")
                .does(st -> story.endNow(Endings.Ending.D));
    }

    // ---------------------------------------------------------------- night 13: the last shift

    private Scene n13Search() {
        return Scene.screen("n13_search")
            .text("Белова с ордером. С ней двое в форме.")
            .say(BELOVA, "— Обыск склада. Отойдите от кассы, пожалуйста.")
            .does(st -> {
                // флешку в коробке из-под тыкв среди сотни таких же коробок не находят — ищут то, что спрятано в шкафчике
                int found = 0;
                if (st.where(DRIVE) == Where.HIDDEN) {
                    st.put(DRIVE, Where.GIVEN);
                    found++;
                }
                if (st.where(DVR) == Where.HIDDEN) {
                    st.put(DVR, Where.GIVEN);
                    st.add(CONTRADICTIONS, 1);            // спрятанный регистратор весит больше: +3 вместо +2
                    found++;
                }
                if (st.where(LETTER) == Where.HIDDEN) {
                    st.put(LETTER, Where.GIVEN);
                    found++;
                }
                if (found > 0) st.set("SEARCH_FOUND");
            })
            .go(st -> st.has("SEARCH_FOUND") ? "found" : "empty")
            .node("found").text("Через сорок минут Белова выходит со склада. В пакете для улик — то, что вы прятали.")
                .say(BELOVA, "— Не уезжайте из города.")
            .node("empty").text("Через сорок минут Белова выходит со склада. Пакет для улик пустой.")
                .say(BELOVA, "— Пока всё.");
    }

    private void n13Door() {
        if (s.evidence() >= 6) {
            story.play(Scene.screen("n13_orlov")
                .text("Колокольчик. Это Орлов. За ним — Белова.")
                .does(st -> story.endNow(Endings.Ending.F)));
        } else {
            shop().ringBell();
            story.play(Scene.screen("n13_nobody").text("Колокольчик. Никого. Ветер.\nАртём больше не придёт."));
        }
    }

    // ---------------------------------------------------------------- calls, the locker, the back door, the box

    private Scene gavrilovCall(boolean last) {
        int price = last ? 600 : 500;
        return Scene.screen("gav_call")
            .text(last ? "Звонит телефон на кассе. Номер вы знаете." : "Вы набираете номер с карточки Гаврилова.")
            .say(GAVRILOV, last ? "— Последнее предложение. Шестьсот. Завтра будет поздно." : "— Слушаю. Надумали?")
                .choiceIf(st -> st.holds(DRIVE), "«Да. Приезжайте».", "sell", null)
                .choice("[Положить трубку]", "hang")
            .node("sell").text("Через пятнадцать минут у входа останавливается его машина. Конверт. Флешка.")
                .does(st -> {
                    sellDrive(price);
                    st.clear("GAV_OFFER");
                })
                .text("Дверь закрывается. Тишина.")
            .node("hang").text("Гудки.");
    }

    private Scene orlovCall() {
        return Scene.screen("orlov_call")
            .text("Визитка: «Орлов. Следственный отдел». Номер от руки на обороте.")
                .choice("[Набрать номер]", "call")
                .choice("[Положить визитку обратно]", "hang")
            .node("call").say(ORLOV, "(сонный голос) — Орлов.")
                .say(YOU, "— Это кассир. С Заводской. Я… хочу рассказать про четырнадцатое.")
                .say(ORLOV, "(пауза) — Я буду через двадцать минут. Не закрывайтесь.")
                .does(st -> {
                    st.confess("orlov");
                    if (story.night() == 13) st.set("C_LATE");
                    story.endNow(Endings.Ending.C);
                })
            .node("hang").text("Визитка ложится обратно под прилавок.");
    }

    private Scene.Check mailOpen() {
        return st -> st.where(DRIVE) == Where.POCKET && story.night() >= 10 && story.night() <= 12;
    }

    private Scene.Check gavrilovOpen() {
        return st -> st.has("GAV_OFFER") && st.holds(DRIVE) && story.night() >= 10 && story.night() <= 12;
    }

    private Scene.Check orlovOpen() {
        return st -> st.has("CARD") && ((story.night() == 11 && st.get(CONSCIENCE) >= 4) || story.night() == 13);
    }

    boolean hubHasSomething() {
        Where letter = s.where(LETTER), dvr = s.where(DVR);
        Where drive = s.where(DRIVE);
        return letter == Where.POCKET || letter == Where.HIDDEN || dvr == Where.POCKET || drive == Where.POCKET || drive == Where.FOUND
            || mailOpen().test(s) || gavrilovOpen().test(s) || orlovOpen().test(s);
    }

    /**
     * A short "snapshot" of what is in the locker right now: where the letter, the recorder and the flash drive are,
     * whether the letter was read, and who can be called. If it differs from the last look, something is new there.
     */
    String hubKey() {
        return s.where(LETTER) + "," + s.has("READ_LETTER") + "," + s.where(DVR) + "," + s.where(DRIVE) + ","
            + mailOpen().test(s) + "," + gavrilovOpen().test(s) + "," + orlovOpen().test(s);
    }

    /** Under the counter: what the cashier keeps there, and the phone. */
    Scene hub() {
        return Scene.screen("hub")
            .text("Ваш шкафчик у кассы: сменная футболка, визитки, мобильный телефон.")
                .choiceIf(st -> st.where(LETTER) == Where.POCKET && !st.has("READ_LETTER"), "[Прочитать письмо]", "read", null)
                .choiceIf(st -> st.where(LETTER) == Where.POCKET && st.has("READ_LETTER"), "[Перечитать письмо]", "read", null)
                .choiceIf(st -> st.where(LETTER) == Where.POCKET, "[Спрятать письмо в шкафчик]", "hideLetter",
                    all(add(CONSCIENCE, -1), st -> st.put(LETTER, Where.HIDDEN)))
                .choiceIf(st -> st.where(LETTER) == Where.HIDDEN, "[Достать письмо из шкафчика и прочитать]", "read", st -> st.put(LETTER, Where.POCKET))
                .choiceIf(st -> st.where(LETTER) == Where.POCKET || st.where(LETTER) == Where.HIDDEN, "[Уничтожить письмо]", "burnLetter",
                    all(add(CONSCIENCE, -2), st -> st.put(LETTER, Where.DESTROYED)))
                // флешка лежит на складе в коробке из-под тыкв, среди сотни таких же коробок; отдельного предмета для неё нет
                .choiceIf(st -> st.where(DRIVE) == Where.FOUND, "[Сходить на склад за флешкой из коробки с тыквами]", "takeDrive",
                    st -> st.put(DRIVE, Where.POCKET))
                .choiceIf(st -> st.where(DRIVE) == Where.POCKET, "[Отнести флешку обратно на склад, в коробку]", "returnDrive",
                    st -> st.put(DRIVE, Where.FOUND))
                .choiceIf(st -> st.where(DRIVE) == Where.POCKET, "[Бросить флешку в мусорный пресс]", "burnDrive",
                    all(add(CONSCIENCE, -3), st -> st.put(DRIVE, Where.DESTROYED)))
                .choiceIf(mailOpen(), "[Отправить флешку Орлову по почте, без имени]", "mail", null)
                .choiceIf(gavrilovOpen(), "[Позвонить Гаврилову]", "gav", null)
                .choiceIf(orlovOpen(), "[Позвонить Орлову]", "orlov", null)
                .choice("[Закрыть]", Scene.END)
            .node("read").does(st -> story.play(letterPage()))     // письмо в руках — сразу читаем
            .node("hideLetter").text("Письмо лежит в шкафчике, под сменной футболкой.")
            .node("takeDrive").text("Коробка из-под тыкв. На дне, под картонной прокладкой, — флешка.\nОна лёгкая. Почти ничего не весит.")
            .node("returnDrive").text("Флешка снова на дне коробки, среди сотни таких же коробок.")
            .node("burnLetter").text("Бумага рвётся легко. Обрывки — в мусорный контейнер. Обратно уже не собрать.")
            .node("burnDrive").text("Пресс опускается со скрипом. Внутри что-то тихо хрустит.\nПравда о «Севере» больше не всплывёт.")
            .node("mail").does(st -> {
                    st.put(DRIVE, Where.ANON);
                    st.set("ANON_POST");
                    if (st.get(SUSPICION) >= 5) st.add(CONTRADICTIONS, 2);     // Белова снимет с флешки ваши отпечатки
                })
                .text("Конверт, адрес с визитки, марка. Утром почтальон заберёт его из ящика у входа.")
            .node("gav").does(st -> story.play(gavrilovCall(false)))
            .node("orlov").does(st -> story.play(orlovCall()));
    }

    /** The back door: locked until night 8, and the cat behind it every night. */
    Scene gate() {
        boolean locked = story.frontDelivery();
        String door = locked ? "Служебная дверь. На ней табличка, написанная от руки: «НЕ ОТКРЫВАТЬ. ГРУЗИМ С ПЕРЕДНЕГО ВХОДА»."
            : "Служебная дверь. За ней пандус.";
        if (story.catAtDoor()) door += "\nСнаружи у двери сидит рыжий кот. Смотрит на дверь.";
        return Scene.screen("gate").text(door)
                .choiceIf(st -> locked, "[Открыть]", "notToday")
                .choiceIf(st -> story.catAtDoor() && !st.has("FED_TONIGHT"), "[Покормить кота] ($3)", "feed")
                .choiceIf(st -> story.catAtDoor() && !st.has("FED_TONIGHT"), "[Прогнать кота]", "shoo", flag("SHOO_TONIGHT"))
                .choiceIf(st -> story.catAtDoor() && st.has("READ_LETTER") && st.get(CAT_FED) >= 3 && !st.has("CALLED_TONIGHT"),
                    "[Позвать: «Пломбир!»]", "call", flag("CALLED_TONIGHT"))
                .choiceIf(st -> story.night() >= 12, "[Выйти через служебную дверь и не вернуться]", "flee")
                .choice("[Отойти]", Scene.END)
            .node("notToday").text("Ключи потеряны.")
            .node("feed").go(st -> shop().spend(3) ? "fed" : "broke")
            .node("fed").does(all(add(CAT_FED, 1), flag("FED_TONIGHT")))
                .text("Кот ест. Но смотрит на дверь, а не на вас.")
            .node("broke").text("В кассе нет даже трёх долларов на корм.")
            .node("shoo").text("Кот уходит. Завтра он снова будет здесь.")
            .node("call").text("Кот поднимает голову. Впервые смотрит не на дверь, а на вас.")
                .does(st -> shop().getPlayer().addEnergy(30))
                .text("Потом трётся о ваши ноги. Становится немного теплее.")
            .node("flee").text("Пандус. Дождь. За спиной — касса и гул холодильников.")
                .choiceIf(st -> st.holds(DRIVE), "[Оставить флешку на кассе и уйти]", "gone", flag("DRIVE_LEFT"))
                .choice("[Уйти]", "gone")
                .choice("[Вернуться к кассе]", Scene.END)
            .node("gone").does(all(flag("FLED"), st -> story.endNow(Endings.Ending.K)));
    }
}
