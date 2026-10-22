package com.nightshift.game.story;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.ObjectSet;

/**
 * Everything the story remembers between nights: trust, conscience, lies, evidence and what has happened.
 * The player never sees these numbers; they decide which lines are open and which ending comes.
 * See docs/STORY.md, section 3.
 */
public class StoryState {

    /** Numbers that go up and down; each one is kept inside its range. */
    public enum Stat {
        ARTEM_TRUST(-5, 6, 0),
        ALICE_TRUST(-5, 5, 0),
        RITA_TRUST(-3, 3, 1),
        SUSPICION(0, 10, 1),
        CONSCIENCE(-6, 8, 0),
        CAT_FED(0, 13, 0),
        /** Contradictions the police caught; each is +1 to the evidence. */
        CONTRADICTIONS(0, 20, 0);

        final int min, max, start;

        Stat(int min, int max, int start) {
            this.min = min;
            this.max = max;
            this.start = start;
        }
    }

    /** The evidence and how much it weighs once the police have it. */
    public enum Clue {
        RECEIPT(1), DVR(2), RITA(2), PHONE(2), LETTER(1), DRIVE(1), GAV_TAPE(0);

        final int weight;

        Clue(int weight) {
            this.weight = weight;
        }
    }

    /** Where a piece of evidence is now. */
    public enum Where {
        /** Nobody has found it yet. */
        UNKNOWN,
        /** Found and lying where it was (the drive in the pumpkin box, the DVR behind the rack). */
        FOUND,
        /** In the cashier's pocket: can be handed over in a talk. */
        POCKET,
        /** With the police. Only this counts as evidence. */
        GIVEN,
        /** Hidden in the locker: a search will find it. */
        HIDDEN,
        DESTROYED,
        /** Sold to Gavrilov. */
        SOLD,
        /** Sent without a name: to Alice or to Orlov by post. */
        ANON,
        /** Given to Artyom (the letter). */
        ARTEM
    }

    private final int[] stats = new int[Stat.values().length];
    private final Where[] clues = new Where[Clue.values().length];
    /** Things that happened, by name: "LIE_CAMERA", "CONFESSED_SAM", "READ_LETTER" ... */
    private final ObjectSet<String> flags = new ObjectSet<>();

    public StoryState() {
        for (Stat s : Stat.values()) stats[s.ordinal()] = s.start;
        for (Clue c : Clue.values()) clues[c.ordinal()] = Where.UNKNOWN;
        clues[Clue.RECEIPT.ordinal()] = Where.GIVEN;         // чек из кармана Михаила полиция забрала сразу
        set("LIE_HEARD_NOTHING");                            // герой сказал владельцу, что ничего не слышал
    }

    // ---------------------------------------------------------------- numbers

    public int get(Stat stat) {
        return stats[stat.ordinal()];
    }

    public void add(Stat stat, int amount) {
        int value = stats[stat.ordinal()] + amount;
        stats[stat.ordinal()] = Math.max(stat.min, Math.min(stat.max, value));
    }

    // ---------------------------------------------------------------- flags

    public boolean has(String flag) {
        return flags.contains(flag);
    }

    public void set(String flag) {
        flags.add(flag);
    }

    public void clear(String flag) {
        flags.remove(flag);
    }

    // ---------------------------------------------------------------- evidence

    public Where where(Clue clue) {
        return clues[clue.ordinal()];
    }

    public void put(Clue clue, Where where) {
        clues[clue.ordinal()] = where;
    }

    /** The drive or the letter is with the cashier: in the pocket, or found and lying in the shop. */
    public boolean holds(Clue clue) {
        Where w = where(clue);
        return w == Where.FOUND || w == Where.POCKET || w == Where.HIDDEN;
    }

    /** What the police have: the weight of every clue they hold, plus every contradiction they caught. */
    public int evidence() {
        int sum = get(Stat.CONTRADICTIONS);
        for (Clue c : Clue.values()) if (where(c) == Where.GIVEN) sum += c.weight;
        return sum;
    }

    // ---------------------------------------------------------------- lies, confessions and sleep

    private static final String[] LIES = {"LIE_HEARD_NOTHING", "LIE_CAMERA", "LIE_NOT_KNOW", "LIE_NOT_ON_SHIFT", "LIE_RITA", "LIE_ALICE"};

    public int lies() {
        int count = 0;
        for (String lie : LIES) if (has(lie)) count++;
        return count;
    }

    /** Whom the cashier told the truth: cat, sam, hobbs, alice, orlov, artem. */
    public boolean confessedTo(String who) {
        return has("CONFESSED_" + who.toUpperCase(java.util.Locale.ROOT));
    }

    public void confess(String who) {
        set("CONFESSED_" + who.toUpperCase(java.util.Locale.ROOT));
    }

    /**
     * How much energy the cashier can have, from 0.5 to 1: every lie he keeps up costs him sleep.
     * Once he has told the truth to a person (not just to the cat), he sleeps again.
     */
    public float energyCap() {
        if (confessedTo("sam") || confessedTo("alice") || confessedTo("orlov") || confessedTo("artem")) return 1f;
        return Math.max(50, 100 - 8 * lies()) / 100f;
    }

    // ---------------------------------------------------------------- saving

    /** Writes everything into the story save (the same file as the shop of the story mode). */
    public void save(Preferences save) {
        StringBuilder text = new StringBuilder();
        for (Stat s : Stat.values()) text.append(s.name()).append('=').append(get(s)).append(';');
        save.putString("story.stats", text.toString());
        text.setLength(0);
        for (Clue c : Clue.values()) text.append(c.name()).append('=').append(where(c).name()).append(';');
        save.putString("story.clues", text.toString());
        text.setLength(0);
        for (String flag : flags) text.append(flag).append(';');
        save.putString("story.flags", text.toString());
    }

    public void load(Preferences save) {
        for (String pair : save.getString("story.stats", "").split(";")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) stats[Stat.valueOf(kv[0]).ordinal()] = Integer.parseInt(kv[1]);
        }
        for (String pair : save.getString("story.clues", "").split(";")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) clues[Clue.valueOf(kv[0]).ordinal()] = Where.valueOf(kv[1]);
        }
        flags.clear();
        for (String flag : save.getString("story.flags", "").split(";")) if (!flag.isEmpty()) flags.add(flag);
    }
}
