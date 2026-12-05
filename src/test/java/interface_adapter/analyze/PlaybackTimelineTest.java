package interface_adapter.analyze;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.WarningResponse;
import org.junit.jupiter.api.Test;
import use_case.analyze.AnalyzeOutputData;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlaybackTimelineTest {

    private final TriggerCategory blood = new TriggerCategory("blood", "Blood");
    private final TriggerCategory spiders = new TriggerCategory("spiders", "Spiders");
    private final TriggerCategory clowns = new TriggerCategory("clowns", "Clowns");

    private final CaptionSegment calm = new CaptionSegment(0, 4000, "Good morning.");
    private final CaptionSegment bloody = new CaptionSegment(10000, 13000, "There was blood everywhere.");
    private final CaptionSegment spider = new CaptionSegment(20000, 23000, "A huge spider!");
    private final CaptionSegment clown = new CaptionSegment(30000, 33000, "A clown appeared.");

    private PlaybackTimeline timeline() {
        List<TriggerDetection> detections = List.of(
                new TriggerDetection(blood, bloody, "blood", 0.65),
                new TriggerDetection(spiders, spider, "spider", 0.65),
                new TriggerDetection(clowns, clown, "clown", 0.65));
        AnalyzeOutputData output = new AnalyzeOutputData(detections,
                Map.of(blood, WarningResponse.SKIP_CONTENT, spiders, WarningResponse.MUTE_CONTENT,
                        clowns, WarningResponse.SHOW_WARNING),
                List.of(calm, bloody, spider, clown));
        return AnalyzePresenter.buildTimeline(output);
    }

    @Test
    void normalCaptionIsShown() {
        PlaybackFrame frame = timeline().frameAt(1000);
        assertEquals("Good morning.", frame.getCaptionText());
        assertEquals("", frame.getBanner());
    }

    @Test
    void skipJumpsPastTheTrigger() {
        PlaybackFrame frame = timeline().frameAt(11000);
        assertEquals(13000, frame.getSkipToMillis());
        assertEquals("Skipped: Blood", frame.getBanner());
    }

    @Test
    void muteHidesTheCaption() {
        PlaybackFrame frame = timeline().frameAt(21000);
        assertEquals("[muted]", frame.getCaptionText());
        assertEquals(PlaybackFrame.NO_SKIP, frame.getSkipToMillis());
    }

    @Test
    void warningAppearsBeforeTheTrigger() {
        assertEquals("Warning: Clowns in 2s", timeline().frameAt(28000).getBanner());
        assertEquals("Warning: Clowns", timeline().frameAt(31000).getBanner());
    }

    @Test
    void durationIsTheLastCaptionsEnd() {
        assertEquals(33000, timeline().getDurationMillis());
        assertEquals(3, timeline().getTriggerItems().size());
    }

    @Test
    void rejectedDetectionsAreIgnored() {
        PlaybackTimeline withoutBlood = timeline().withRejected(Set.of(0));

        PlaybackFrame frame = withoutBlood.frameAt(11000);
        assertEquals("There was blood everywhere.", frame.getCaptionText());
        assertEquals(PlaybackFrame.NO_SKIP, frame.getSkipToMillis());
        assertEquals(2, withoutBlood.getTriggerItems().size());
    }

    @Test
    void acceptingAgainRestoresTheAction() {
        PlaybackTimeline restored = timeline().withRejected(Set.of(0)).withRejected(Set.of());
        assertEquals(13000, restored.frameAt(11000).getSkipToMillis());
    }
}
