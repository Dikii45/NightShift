package com.nightshift.game.people;

import com.nightshift.game.res.Lang;
import com.nightshift.game.world.Product;

import java.util.Locale;

/**
 * Special guests who come now and then. At the register they don't just pay: they talk, and the cashier
 * picks what to answer. Each answer has its own reply and outcome (a tip, a gift of energy, or nothing).
 * The words are in the language files (visitor.grandpa.greeting, visitor.grandpa.answer1, ...);
 * here is only what each answer brings.
 */
public enum Visitor {
    GRANDPA(Product.PUMPKIN, 45f, new Choice(5, 0), new Choice(2, 0), new Choice(0, 0)),
    TAXI_DRIVER(null, 18f, new Choice(4, 0), new Choice(0, 50), new Choice(0, 0)),
    NURSE(Product.APPLE, 35f, new Choice(6, 0), new Choice(1, 0), new Choice(0, 0)),
    CAT(null, 60f, new Choice(0, 30), new Choice(-3, 50), new Choice(0, 0));

    /** One answer the cashier can give: its words come from the language file, its outcome is here. */
    public static final class Choice {
        private Visitor visitor;
        private int number;                    // 1, 2 или 3 — номер ответа в файле с текстами
        /** Money the guest leaves on top of the bill; negative if the cashier pays (like the cat's milk). */
        private final int tip;
        /** Energy the cashier gets back. */
        private final float energy;

        Choice(int tip, float energy) {
            this.tip = tip;
            this.energy = energy;
        }

        public String getAnswer() {
            return Lang.t(visitor.key() + ".answer" + number);
        }

        public String getReply() {
            return Lang.t(visitor.key() + ".reply" + number);
        }

        public int getTip() {
            return tip;
        }

        public float getEnergy() {
            return energy;
        }
    }

    /** What they come for; null means any product on sale (or nothing at all, for the cat). */
    private final Product wants;
    /** How long they wait in the queue, in seconds. A taxi driver is in a hurry, a cat has all night. */
    private final float patience;
    private final Choice[] choices;

    Visitor(Product wants, float patience, Choice... choices) {
        this.wants = wants;
        this.patience = patience;
        this.choices = choices;
        // ответ знает, чей он и какой по счёту, — по этому он находит свои слова в файле с текстами
        for (int i = 0; i < choices.length; i++) {
            choices[i].visitor = this;
            choices[i].number = i + 1;
        }
    }

    /** The start of this guest's keys in the language files, e.g. "visitor.taxi_driver". */
    private String key() {
        return "visitor." + name().toLowerCase(Locale.ROOT);
    }

    public String getName() {
        return Lang.t(key() + ".name");
    }

    public String getGreeting() {
        return Lang.t(key() + ".greeting");
    }

    public Product getWants() {
        return wants;
    }

    public float getPatience() {
        return patience;
    }

    public Choice[] getChoices() {
        return choices;
    }

    /** Cats don't shop. */
    public boolean buysSomething() {
        return this != CAT;
    }
}
