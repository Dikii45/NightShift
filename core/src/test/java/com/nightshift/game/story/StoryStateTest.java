package com.nightshift.game.story;

import com.nightshift.game.MapPreferences;

import org.junit.jupiter.api.Test;

import static com.nightshift.game.story.StoryState.Clue.*;
import static com.nightshift.game.story.StoryState.Stat.*;
import static com.nightshift.game.story.StoryState.Where;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The story's state survives a save and a load: stats, where every clue is, and the flags. */
class StoryStateTest {

    @Test
    void saveAndLoadKeepEverything() {
        StoryState before = new StoryState();
        before.add(CONSCIENCE, -3);
        before.add(ARTEM_TRUST, 4);
        before.add(CAT_FED, 5);
        before.put(LETTER, Where.HIDDEN);
        before.put(DRIVE, Where.POCKET);
        before.put(DVR, Where.GIVEN);
        before.set("READ_LETTER");
        before.set("KEYS_KEPT");
        before.confess("sam");

        MapPreferences save = new MapPreferences();
        before.save(save);
        StoryState after = new StoryState();
        after.load(save);

        for (StoryState.Stat stat : StoryState.Stat.values()) assertEquals(before.get(stat), after.get(stat), stat.name());
        for (StoryState.Clue clue : StoryState.Clue.values()) assertEquals(before.where(clue), after.where(clue), clue.name());
        assertTrue(after.has("READ_LETTER"));
        assertTrue(after.has("KEYS_KEPT"));
        assertTrue(after.confessedTo("sam"));
        assertFalse(after.has("FLED"));
        assertEquals(before.evidence(), after.evidence());
    }

    @Test
    void loadingReplacesOldFlags() {
        StoryState state = new StoryState();
        state.set("SOMETHING_OLD");
        state.load(new MapPreferences());               // пустое сохранение — новая игра
        assertFalse(state.has("SOMETHING_OLD"));
    }

    @Test
    void evidenceCountsOnlyWhatThePoliceHave() {
        StoryState state = new StoryState();
        state.put(DVR, Where.HIDDEN);                   // спрятан — не улика
        state.put(StoryState.Clue.RITA, Where.GIVEN);   // 2
        state.put(RECEIPT, Where.GIVEN);                // 1
        state.add(CONTRADICTIONS, 2);                   // 2
        assertEquals(5, state.evidence());
    }
}
