package detection;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeuristicConfidenceScorerTest {

    private final HeuristicConfidenceScorer scorer = new HeuristicConfidenceScorer();

    @Test
    void phraseScoresHigh() {
        assertEquals(0.85, scorer.score(List.of("shot dead"), "he was shot dead."), 1e-9);
    }

    @Test
    void clearWordScoresMedium() {
        assertEquals(0.65, scorer.score(List.of("blood"), "there was blood everywhere."), 1e-9);
    }

    @Test
    void ambiguousWordScoresLow() {
        assertEquals(0.35, scorer.score(List.of("killed"), "that joke absolutely killed at the party."), 1e-9);
    }

    @Test
    void extraMatchesRaiseTheScore() {
        assertEquals(0.75, scorer.score(List.of("blood", "bleeding"), "blood everywhere, he was bleeding"), 1e-9);
    }

    @Test
    void negationHalvesTheScore() {
        assertEquals(0.325, scorer.score(List.of("blood"), "there's no blood here."), 1e-9);
        assertEquals(0.325, scorer.score(List.of("dead"), "he isn't dead."), 1e-9);
    }
}
