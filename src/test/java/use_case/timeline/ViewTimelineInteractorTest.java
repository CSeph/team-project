package use_case.timeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.WarningResponse;
import entity.location.TimeSpanLocation;
import entity.media.MediaTimelineState;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import use_case.account.TriggerPreferencesDataAccessInterface;

/** Unit test specifications for {@link ViewTimelineInteractor} (UC 7). */
class ViewTimelineInteractorTest {
  private static final TriggerCategory BLOOD = new TriggerCategory("blood", "Blood");
  private static final TriggerCategory LOUD_NOISE = new TriggerCategory("noise", "Loud Noise");

  @Test
  @Disabled("TODO: enable after implementing ViewTimelineInteractor.loadTimeline")
  void returnsCachedTimelineWhenInDateWithoutRecalculating() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    final ConsolidatedTriggerWarning bloodLow =
        new ConsolidatedTriggerWarning(
            "c1",
            "m1",
            BLOOD,
            SeverityThreshold.LOW,
            new TimeSpanLocation(10_000L, 20_000L),
            "Minor cut",
            80,
            List.of("e1"));
    final ConsolidatedTriggerWarning bloodHigh =
        new ConsolidatedTriggerWarning(
            "c2",
            "m1",
            BLOOD,
            SeverityThreshold.HIGH,
            new TimeSpanLocation(50_000L, 70_000L),
            "Major injury",
            90,
            List.of("e2"));
    dao.timelines.put("m1", new MediaTimelineState("m1", List.of(bloodLow, bloodHigh), false));

    final FakePreferencesDao prefs = new FakePreferencesDao();
    final TriggerPreference bloodPref =
        new TriggerPreference(BLOOD, SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING);
    bloodPref.selected();
    prefs.prefs.put("cath", List.of(bloodPref));

    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(dao, prefs, entries -> List.of(), presenter);

    interactor.loadTimeline("m1", "cath");

    assertEquals(0, dao.saveTimelineCalls);
    assertEquals(List.of(bloodHigh), presenter.lastWarnings);
  }

  @Test
  @Disabled("TODO: enable after implementing ViewTimelineInteractor.loadTimeline")
  void recomputesAndSavesWhenStoredTimelineIsOutOfDate() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    dao.timelines.put("m1", new MediaTimelineState("m1", List.of(), true));
    final ConsolidatedTriggerWarning recomputed =
        new ConsolidatedTriggerWarning(
            "c-new",
            "m1",
            LOUD_NOISE,
            SeverityThreshold.HIGH,
            new TimeSpanLocation(30_000L, 45_000L),
            "Explosion",
            85,
            List.of("e1"));

    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(
            dao, new FakePreferencesDao(), entries -> List.of(recomputed), presenter);

    interactor.loadTimeline("m1", null);

    assertEquals(1, dao.saveTimelineCalls);
    assertFalse(dao.timelines.get("m1").isOutOfDate());
    assertTrue(presenter.lastWarnings.contains(recomputed));
  }

  private static final class InMemoryTimelineDataAccess implements TimelineDataAccess {
    final Map<String, MediaTimelineState> timelines = new HashMap<>();
    int saveTimelineCalls;

    @Override
    public MediaTimelineState getTimeline(String mediaId) {
      return timelines.get(mediaId);
    }

    @Override
    public void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings) {
      saveTimelineCalls++;
      timelines.put(mediaId, new MediaTimelineState(mediaId, warnings, false));
    }

    @Override
    public void markTimelineOutOfDate(String mediaId) {
      final MediaTimelineState existing = timelines.get(mediaId);
      if (existing != null) {
        existing.setOutOfDate(true);
      }
    }

    @Override
    public List<TriggerWarningEntry> getRawWarnings(String mediaId) {
      return List.of();
    }

    @Override
    public ConsolidatedTriggerWarning getConsolidatedWarning(String warningId) {
      return null;
    }

    @Override
    public List<TriggerWarningEntry> getEntriesByIds(List<String> warningIds) {
      return List.of();
    }
  }

  private static final class FakePreferencesDao implements TriggerPreferencesDataAccessInterface {
    final Map<String, List<TriggerPreference>> prefs = new HashMap<>();

    @Override
    public List<TriggerPreference> getPreferences(String username) {
      return prefs.getOrDefault(username, List.of());
    }

    @Override
    public void savePreferences(String username, List<TriggerPreference> preferences) {}

    @Override
    public void addPreference(String username, TriggerPreference preference) {}

    @Override
    public void removePreference(String username, TriggerCategory category) {}
  }

  private static final class CapturingTimelinePresenter implements TimelineOutputBoundary {
    List<ConsolidatedTriggerWarning> lastWarnings = List.of();

    @Override
    public void presentTimeline(
        String mediaId,
        List<ConsolidatedTriggerWarning> warnings,
        Set<TriggerCategory> activeCategories,
        SeverityThreshold minSeverity) {
      lastWarnings = warnings;
    }

    @Override
    public void presentError(String message) {}
  }
}
