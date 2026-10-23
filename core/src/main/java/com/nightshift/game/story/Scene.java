package com.nightshift.game.story;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.nightshift.game.res.Lang;

/**
 * One scene of the story: lines that follow each other, and choices that lead to different lines.
 * A scene is a small map of nodes. Each node is a line (who speaks and what), and then either the next node,
 * or a few choices, each leading to its own node. "end" finishes the scene.
 *
 * Scenes are written in code with a chain of calls, which reads almost like a script:
 * <pre>
 * Scene.talk("n3_artem")
 *     .say(ARTEM, "— Камеры у вас работают?")
 *         .choice("«Работают. А что?»", "works")
 *         .choice("«Давно не работают».", "broken", s -> s.set("LIE_CAMERA"))
 *     .node("works").say(ARTEM, "— А записи долго хранятся?")
 *     .node("broken").say(ARTEM, "— Совсем?") ...
 * </pre>
 */
public final class Scene {
    public static final String END = "end";

    /** TALK: a box at the bottom of the screen during a talk at the register. SCREEN: a dark screen of its own. */
    public enum Mode { TALK, SCREEN }

    /** Something that changes the story: trust goes up, a lie is remembered... */
    public interface Effect {
        void apply(StoryState s);
    }

    /** Whether a choice is open: some lines need enough conscience, or a clue in the pocket. */
    public interface Check {
        boolean test(StoryState s);
    }

    /** A node without words that only decides where to go next. */
    public interface Route {
        String next(StoryState s);
    }

    public static final class Choice {
        private final String text;
        private final Check check;
        private final Effect effect;
        private final String next;

        Choice(String text, Check check, Effect effect, String next) {
            this.text = text;
            this.check = check;
            this.effect = effect;
            this.next = next;
        }

        public String getText() {
            return Lang.story(text);          // написано по-русски — показываем на языке игрока
        }

        boolean isOpen(StoryState s) {
            return check == null || check.test(s);
        }

        void apply(StoryState s) {
            if (effect != null) effect.apply(s);
        }

        String getNext() {
            return next;
        }
    }

    public static final class Node {
        private final String id;
        private String speaker;           // null — слова автора: что происходит, мысли героя
        private String text;
        private final Array<Choice> choices = new Array<>();
        private String next;
        private Effect action;            // срабатывает, когда сцена доходит до этой реплики
        private Route route;
        private float timeout;            // через сколько секунд выбор сделается сам (0 — никогда)
        private int timeoutChoice;

        Node(String id) {
            this.id = id;
        }

        public String getSpeaker() {
            return Lang.story(speaker);
        }

        public String getText() {
            return Lang.story(text);          // написано по-русски — показываем на языке игрока
        }

        Array<Choice> getChoices() {
            return choices;
        }

        String getNext() {
            return next;
        }

        Effect getAction() {
            return action;
        }

        Route getRoute() {
            return route;
        }

        float getTimeout() {
            return timeout;
        }

        int getTimeoutChoice() {
            return timeoutChoice;
        }

        String getId() {
            return id;
        }
    }

    private final String id;
    private final Mode mode;
    private final ObjectMap<String, Node> nodes = new ObjectMap<>();
    private String first;
    private Node last;                   // реплика, которую сейчас дописываем
    private int autoId;

    private Scene(String id, Mode mode) {
        this.id = id;
        this.mode = mode;
    }

    /** A talk at the register with the guest at the front of the queue. */
    public static Scene talk(String id) {
        return new Scene(id, Mode.TALK);
    }

    /** A scene on a dark screen of its own: thoughts, a letter, a phone call, the flashback, the endings. */
    public static Scene screen(String id) {
        return new Scene(id, Mode.SCREEN);
    }

    public String getId() {
        return id;
    }

    public Mode getMode() {
        return mode;
    }

    String getFirst() {
        return first;
    }

    /** All the nodes, for the tests that check every "go to" leads somewhere. */
    Array<Node> nodes() {
        Array<Node> all = new Array<>();
        for (Node node : nodes.values()) all.add(node);
        return all;
    }

    /** Whether the scene has a node with this name. */
    boolean has(String nodeId) {
        return nodes.containsKey(nodeId);
    }

    Node get(String nodeId) {
        Node node = nodes.get(nodeId);
        if (node == null) throw new IllegalStateException("Scene " + id + " has no node " + nodeId);
        return node;
    }

    // ---------------------------------------------------------------- writing a scene

    /** Starts a node with a name, so that choices can lead to it. */
    public Scene node(String nodeId) {
        Node node = new Node(nodeId);
        nodes.put(nodeId, node);
        if (first == null) first = nodeId;
        last = node;
        return this;
    }

    /**
     * A line. If the current node already has its line, a new node is made right after it:
     * so several say() in a row are lines that follow each other.
     */
    public Scene say(String speaker, String text) {
        if (last == null || last.text != null || last.route != null || last.choices.size > 0) {
            Node before = last;
            node("_" + autoId++);
            if (before != null && before.next == null && before.route == null && before.choices.size == 0) before.next = last.id;
        }
        last.speaker = speaker;
        last.text = text;
        return this;
    }

    /** The author's words: what happens, or what the cashier thinks. */
    public Scene text(String text) {
        return say(null, text);
    }

    public Scene then(String nextId) {
        last.next = nextId;
        return this;
    }

    public Scene choice(String text, String nextId) {
        return choiceIf(null, text, nextId, null);
    }

    public Scene choice(String text, String nextId, Effect effect) {
        return choiceIf(null, text, nextId, effect);
    }

    public Scene choiceIf(Check check, String text, String nextId) {
        return choiceIf(check, text, nextId, null);
    }

    /** A choice that is only shown when the check passes. */
    public Scene choiceIf(Check check, String text, String nextId, Effect effect) {
        last.choices.add(new Choice(text, check, effect, nextId));
        return this;
    }

    /** What happens as soon as the scene reaches the current node. */
    public Scene does(Effect effect) {
        if (last == null) node("_" + autoId++);
        Effect before = last.action;
        last.action = before == null ? effect : s -> {
            before.apply(s);
            effect.apply(s);
        };
        return this;
    }

    /** A node with no words: decides by the state where the scene goes. */
    public Scene go(Route route) {
        if (last == null || last.text != null || last.route != null || last.choices.size > 0) {
            Node before = last;
            node("_" + autoId++);
            if (before != null && before.next == null && before.route == null && before.choices.size == 0) before.next = last.id;
        }
        last.route = route;
        return this;
    }

    /** If the player doesn't choose in time, choice number {@code index} is made for them. */
    public Scene timeout(float seconds, int index) {
        last.timeout = seconds;
        last.timeoutChoice = index;
        return this;
    }
}
