package com.nightshift.game.story;

import com.nightshift.game.story.Endings.Ending;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.nightshift.game.story.StoryState.Clue.*;
import static com.nightshift.game.story.StoryState.Stat.*;
import static com.nightshift.game.story.StoryState.Where;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Which ending comes after which night: the table from docs/STORY_MAP.html ("Концовки: как выбирается").
 * The choice depends only on the story's state, so no shop is needed here.
 */
class EndingsTest {
    private StoryState s;
    private Endings endings;

    @BeforeEach
    void setUp() {
        Story story = new Story(null);          // магазин не нужен: концовка зависит только от состояния сюжета
        s = story.state();
        endings = new Endings(story);
    }

    /**
     * Exactly enough clues with the police for ending F: the receipt (the police have it from the start, 1),
     * the recorder (2), Rita's words (2) and the drive (1) — 6 in all.
     */
    private void sixEvidence() {
        s.put(DVR, Where.GIVEN);
        s.put(StoryState.Clue.RITA, Where.GIVEN);
        s.put(DRIVE, Where.GIVEN);
    }

    @Test
    void theReceiptIsWithThePoliceFromTheStart() {
        assertEquals(1, s.evidence());
    }

    @Test
    void fiveEvidenceIsNotEnoughForF() {
        s.put(DVR, Where.GIVEN);
        s.put(StoryState.Clue.RITA, Where.GIVEN);
        assertEquals(5, s.evidence());
        assertNull(endings.afterNight(12));
    }

    @Test
    void nothingIsDecidedBeforeNight12() {
        s.set("FLED");
        sixEvidence();
        for (int night = 1; night <= 11; night++) assertNull(endings.afterNight(night), "night " + night);
    }

    @Test
    void fullConfessionWithTheDriveAndTheLetterIsA() {
        s.confess("artem");
        s.set("DRIVE_FINAL");
        s.set("LETTER_READ_BY_ARTEM");
        s.add(ARTEM_TRUST, 4);
        assertEquals(Ending.A, endings.afterNight(12));
    }

    @Test
    void confessionWithoutEnoughTrustButWithTheDriveIsB() {
        s.confess("artem");
        s.set("DRIVE_FINAL");
        s.put(DRIVE, Where.GIVEN);
        s.add(ARTEM_TRUST, 3);                  // доверия не хватает для A
        assertEquals(Ending.B, endings.afterNight(12));
    }

    @Test
    void confessionAfterSendingTheDriveAnonymouslyIsB() {
        s.confess("artem");
        s.put(DRIVE, Where.ANON);
        assertEquals(Ending.B, endings.afterNight(12));
    }

    @Test
    void confessionWithoutTheDriveIsD() {
        s.confess("artem");
        assertEquals(Ending.D, endings.afterNight(12));
    }

    @Test
    void fleeingIsKEvenWithAConfession() {
        s.set("FLED");
        s.confess("artem");
        assertEquals(Ending.K, endings.afterNight(12));
    }

    @Test
    void confessionToOrlovIsC() {
        s.confess("orlov");
        assertEquals(Ending.C, endings.afterNight(12));
    }

    @Test
    void aliceToldArtemHerselfIsC() {
        s.set("ALICE_DEADLINE");
        assertEquals(Ending.C, endings.afterNight(12));
        assertEquals(true, s.has("C_ALICE"));
    }

    @Test
    void aliceDeadlineDoesNotCountAfterConfessingToArtem() {
        s.set("ALICE_DEADLINE");
        s.confess("artem");
        assertEquals(Ending.D, endings.afterNight(12));
    }

    @Test
    void blamingAliceWhoCanDefendHerselfIsH() {
        s.set("ACCUSED_ALICE");
        s.add(ALICE_TRUST, 3);
        assertEquals(Ending.H, endings.afterNight(12));
    }

    @Test
    void blamingAliceWithTheLetterKeptIsH() {
        s.set("ACCUSED_ALICE");
        s.put(LETTER, Where.HIDDEN);            // письмо цело — Алиса может оправдаться
        assertEquals(Ending.H, endings.afterNight(12));
    }

    @Test
    void blamingAliceWhoCannotDefendHerselfIsI() {
        s.set("ACCUSED_ALICE");
        s.put(LETTER, Where.DESTROYED);
        assertEquals(Ending.I, endings.afterNight(12));
    }

    @Test
    void enoughEvidenceEndsTheStoryAfterNight12WithF() {
        sixEvidence();
        assertEquals(6, s.evidence());
        assertEquals(Ending.F, endings.afterNight(12));
    }

    @Test
    void withoutADecisionTheStoryGoesOnToNight13() {
        assertNull(endings.afterNight(12));
    }

    @Test
    void lastNightSoldDriveIsJ() {
        s.put(DRIVE, Where.SOLD);
        assertEquals(Ending.J, endings.afterNight(13));
    }

    @Test
    void lastNightAnonymousDriveIsE() {
        s.put(DRIVE, Where.ANON);
        assertEquals(Ending.E, endings.afterNight(13));
    }

    @Test
    void lastNightEvidenceBeatsTheSoldDrive() {
        s.put(DVR, Where.GIVEN);                        // чек 1 + регистратор 2 + Рита 2 + звонок 2 = 7
        s.put(StoryState.Clue.RITA, Where.GIVEN);
        s.put(PHONE, Where.GIVEN);
        s.put(DRIVE, Where.SOLD);
        assertEquals(Ending.F, endings.afterNight(13));
    }

    @Test
    void lastNightWithNothingIsG() {
        assertEquals(Ending.G, endings.afterNight(13));
    }

    @Test
    void everyEndingHasItsScenesAndAnEpilogue() {
        for (Ending e : Ending.values()) {
            assertEquals(2, endings.scenes(e).size, "ending " + e);
        }
    }
}
