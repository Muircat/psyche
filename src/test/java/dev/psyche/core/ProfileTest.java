package dev.psyche.core;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The numbers the progress screen shows. */
class ProfileTest {
    private static final Content CONTENT = ContentTest.load();

    @Test
    void countsAnswersAndAccuracyPerTopic() {
        Profile p = new Profile();
        Content.Challenge c = CONTENT.byId("pia_assim");
        assertEquals(-1, Profile.accuracy(p.right(c.topic), p.answered(c.topic)));
        p.record(c, true, 0, "assimilation", Profile.Mode.RECALL, null);
        p.record(c, false, 0, "accommodation", Profile.Mode.RECALL, null);
        p.record(c, true, 1, "assimilation", Profile.Mode.RECALL, null);
        p.record(c, true, 0, "assimilation", Profile.Mode.RECALL, null);
        assertEquals(4, p.answered(c.topic));
        assertEquals(3, p.right(c.topic));
        assertEquals(75, Profile.accuracy(p.right(c.topic), p.answered(c.topic)));
        assertEquals(0, p.answered("vygotsky"));
    }

    @Test
    void learnedAfterThreeSpacedRepeats() {
        Profile p = new Profile();
        Content.Challenge c = CONTENT.byId("pia_assim");
        for (int i = 0; i < 2; i++) p.record(c, true, 0, "assimilation", Profile.Mode.RECALL, null);
        assertFalse(p.learned(c));
        p.record(c, true, 0, "assimilation", Profile.Mode.RECALL, null);
        assertTrue(p.learned(c));
        p.record(c, false, 0, "", Profile.Mode.RECALL, null);
        assertFalse(p.learned(c));
    }

    @Test
    void oldProfilesWithoutCountsStillLoad() {
        Profile p = new Gson().fromJson("{\"solved\": 12, \"score\": {\"piaget\": 4}}", Profile.class);
        assertEquals(0, p.answered("piaget"));
        assertEquals(12, p.solved);
        p.record(CONTENT.byId("pia_assim"), true, 0, "assimilation", Profile.Mode.RECALL, null);
        assertEquals(1, p.answered("piaget"));
    }
}
