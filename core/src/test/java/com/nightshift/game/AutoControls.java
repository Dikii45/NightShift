package com.nightshift.game;

/**
 * A "player" for the tests: never walks and presses E (and Enter) every frame. Standing behind the register,
 * that is enough for a whole night: serve whoever comes, start the talks, go on to the next night.
 */
public final class AutoControls extends Controls {
    public AutoControls() {
        super(false);
    }

    @Override
    public boolean use() {
        return true;
    }

    @Override
    public boolean confirm() {
        return true;
    }

    @Override
    public boolean finish() {
        return true;
    }
}
