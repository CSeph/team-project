package use_case.timeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.WarningResponse;
import entity.location.TimeSpanLocation;
import entity.location.UnspecifiedLocation;
import entity.media.MediaTimelineState;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.LocationBound;
import entity.warning.TriggerWarningEntry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import use_case.account.TriggerPreferencesDataAccessInterface;

/** Unit test specifications for {@link ViewTimelineInteractor} (UC 7). */
class ViewTimelineInteractorTest {
  private static final TriggerCategory BLOOD = new TriggerCategory("blood", "Blood");
  private static final TriggerCategory LOUD_NOISE = new TriggerCategory("noise", "Loud Noise");

  @Test
  void readsSharedReportsEvenWhenTheSavedCacheIsFreshAndItsWriteFails() {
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
    dao.timelines.put("m1", new MediaTimelineState("m1", List.of(bloodLow), false));
    dao.rawWarnings =
        List.of(
            new TriggerWarningEntry(
                "e1",
                "m1",
                BLOOD,
                SeverityThreshold.LOW,
                new TimeSpanLocation(10_000L, 20_000L),
                "Minor cut",
                "alice",
                "report",
                List.of()),
            new TriggerWarningEntry(
                "e2",
                "m1",
                BLOOD,
                SeverityThreshold.HIGH,
                new TimeSpanLocation(50_000L, 70_000L),
                "Major injury",
                "bob",
                "report",
                List.of()));
    dao.failSaveTimeline = true;

    final FakePreferencesDao prefs = new FakePreferencesDao();
    final TriggerPreference bloodPref =
        new TriggerPreference(BLOOD, SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING);
    bloodPref.selected();
    prefs.prefs.put("cath", List.of(bloodPref));

    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(dao, prefs, entries -> List.of(bloodLow, bloodHigh), presenter);

    interactor.loadTimeline("m1", "cath");

    assertEquals(1, dao.rawWarningReads);
    assertEquals(1, dao.saveTimelineCalls);
    assertEquals(List.of(bloodHigh), presenter.lastWarnings);
    assertEquals(2, presenter.totalWarnings);
    assertEquals(1, presenter.totalWarningTypes);
    assertNull(presenter.lastError);
  }

  @Test
  void recomputesAndSavesWhenStoredTimelineIsOutOfDate() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    dao.timelines.put("m1", new MediaTimelineState("m1", List.of(), true));
    dao.rawWarnings =
        List.of(
            new TriggerWarningEntry(
                "e1",
                "m1",
                LOUD_NOISE,
                SeverityThreshold.HIGH,
                new TimeSpanLocation(30_000L, 45_000L),
                "Explosion",
                "alice",
                "report",
                List.of()));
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

  @Test
  void applyFilterUsesCategoryAndSeverityAndCanClearFilters() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    final ConsolidatedTriggerWarning bloodLow = warning("blood-low", BLOOD, SeverityThreshold.LOW);
    final ConsolidatedTriggerWarning bloodHigh =
        warning("blood-high", BLOOD, SeverityThreshold.HIGH);
    final ConsolidatedTriggerWarning noiseHigh =
        warning("noise-high", LOUD_NOISE, SeverityThreshold.HIGH);
    dao.timelines.put(
        "m1", new MediaTimelineState("m1", List.of(bloodLow, bloodHigh, noiseHigh), false));
    dao.rawWarnings =
        List.of(
            new TriggerWarningEntry(
                "e1",
                "m1",
                BLOOD,
                SeverityThreshold.LOW,
                new TimeSpanLocation(1_000L, 2_000L),
                "blood low",
                "alice",
                "report",
                List.of()));
    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(
            dao,
            new FakePreferencesDao(),
            entries -> List.of(bloodLow, bloodHigh, noiseHigh),
            presenter);

    interactor.applyFilter("m1", Set.of(BLOOD), SeverityThreshold.MEDIUM);

    assertEquals(List.of(bloodHigh), presenter.lastWarnings);
    assertEquals(Set.of(BLOOD), presenter.lastCategories);
    assertEquals(SeverityThreshold.MEDIUM, presenter.lastMinSeverity);

    interactor.applyFilter("m1", Set.of(), null);
    assertTrue(presenter.lastWarnings.isEmpty());
    assertTrue(presenter.lastCategories.isEmpty());
    assertNull(presenter.lastMinSeverity);

    interactor.applyFilter("m1", null, null);
    assertEquals(List.of(bloodLow, bloodHigh, noiseHigh), presenter.lastWarnings);
    assertTrue(presenter.lastCategories.isEmpty());
    assertNull(presenter.lastMinSeverity);
  }

  /** Checks that provider reports follow the same category and severity filters as user reports. */
  @Test
  void providerReportsFollowCategoryAndSeverityFilters() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    dao.rawWarnings =
        List.of(
            new TriggerWarningEntry(
                "user-report",
                "m1",
                BLOOD,
                SeverityThreshold.LOW,
                new UnspecifiedLocation(),
                "User report",
                "alice",
                "community",
                List.of()),
            new TriggerWarningEntry(
                "external-movie-topic",
                "m1",
                LOUD_NOISE,
                SeverityThreshold.LOW,
                new UnspecifiedLocation(),
                "Provider report",
                "provider",
                "doesthedogdie",
                List.of()));
    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(
            dao,
            new FakePreferencesDao(),
            entries ->
                entries.stream()
                    .map(
                        entry ->
                            new ConsolidatedTriggerWarning(
                                "consolidated-" + entry.getId(),
                                entry.getMediaId(),
                                entry.getCategory(),
                                entry.getSeverity(),
                                entry.getLocation(),
                                entry.getDescription(),
                                75,
                                List.of(entry.getId())))
                    .collect(java.util.stream.Collectors.toList()),
            presenter);

    interactor.loadTimeline("m1", null);
    interactor.applyFilter("m1", Set.of(BLOOD), SeverityThreshold.HIGH);

    assertTrue(presenter.lastWarnings.isEmpty());
    assertEquals(2, presenter.totalWarnings);

    interactor.applyFilter("m1", Set.of(LOUD_NOISE), null);
    assertEquals(1, presenter.lastWarnings.size());
    assertEquals(LOUD_NOISE, presenter.lastWarnings.get(0).getCategory());

    interactor.applyFilter("m1", Set.of(), null);
    assertTrue(presenter.lastWarnings.isEmpty());

    interactor.applyFilter("m1", null, null);
    assertEquals(2, presenter.lastWarnings.size());
    assertEquals(1, dao.rawWarningReads);
  }

  /** Checks that adding a category restores its reports from the unfiltered in-memory snapshot. */
  @Test
  void expandingProfileCategoriesShowsOtherAuthorsAndProviderReportsWithoutReloading() {
    final TriggerCategory customCategory =
        new TriggerCategory("custom_alarm", "Custom Alarm", "A community-created category");
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    dao.rawWarnings =
        List.of(
            entry("alice-blood", BLOOD, SeverityThreshold.HIGH, "alice", "community"),
            entry("bob-noise", LOUD_NOISE, SeverityThreshold.HIGH, "bob", "community"),
            entry("external-noise", LOUD_NOISE, SeverityThreshold.LOW, "provider", "doesthedogdie"),
            entry("bob-custom", customCategory, SeverityThreshold.MEDIUM, "bob", "community"));
    final FakePreferencesDao prefs = new FakePreferencesDao();
    final TriggerPreference bloodPreference =
        new TriggerPreference(BLOOD, SeverityThreshold.LOW, WarningResponse.SHOW_WARNING);
    bloodPreference.selected();
    prefs.prefs.put("alice", List.of(bloodPreference));
    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(dao, prefs, new SmartWarningConsolidator(), presenter);

    interactor.loadTimeline("m1", "alice");
    assertEquals(1, presenter.lastWarnings.size());
    assertEquals(BLOOD, presenter.lastWarnings.get(0).getCategory());
    assertEquals(4, presenter.totalWarnings);
    assertEquals(3, presenter.totalWarningTypes);

    interactor.applyFilter("m1", Set.of(BLOOD, LOUD_NOISE, customCategory), null);
    assertEquals(4, presenter.lastWarnings.size());
    assertTrue(
        presenter.lastWarnings.stream()
            .anyMatch(warning -> warning.getContributingWarningIds().contains("bob-noise")));
    assertTrue(
        presenter.lastWarnings.stream()
            .anyMatch(warning -> warning.getContributingWarningIds().contains("external-noise")));
    assertTrue(
        presenter.lastWarnings.stream()
            .map(ConsolidatedTriggerWarning::getCategory)
            .anyMatch(customCategory::equals));

    interactor.applyFilter("m1", Set.of(LOUD_NOISE), SeverityThreshold.HIGH);
    assertEquals(1, presenter.lastWarnings.size());
    assertEquals(List.of("bob-noise"), presenter.lastWarnings.get(0).getContributingWarningIds());
    assertEquals(1, dao.rawWarningReads);
    assertEquals(1, dao.saveTimelineCalls);
  }

  /** Checks that reopening a movie includes another author's newly added reports. */
  @Test
  void reopeningMovieRefreshesReportsFromOtherAuthors() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    final TriggerWarningEntry aliceReport =
        entry("alice-blood", BLOOD, SeverityThreshold.HIGH, "alice", "community");
    final TriggerWarningEntry bobReport =
        entry("bob-noise", LOUD_NOISE, SeverityThreshold.MEDIUM, "bob", "community");
    dao.rawWarnings = List.of(aliceReport);
    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(
            dao, new FakePreferencesDao(), new SmartWarningConsolidator(), presenter);

    interactor.loadTimeline("m1", "alice");
    assertEquals(1, presenter.lastWarnings.size());

    dao.rawWarnings = List.of(aliceReport, bobReport);
    interactor.loadTimeline("m1", "alice");

    assertEquals(2, presenter.lastWarnings.size());
    assertTrue(
        presenter.lastWarnings.stream()
            .anyMatch(warning -> warning.getContributingWarningIds().contains("bob-noise")));
    assertEquals(2, dao.rawWarningReads);
  }

  /** Checks that changing filters after a failed reload cannot restore an outdated report list. */
  @Test
  void failedReloadClearsTheSnapshotUsedByLaterFilters() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    dao.rawWarnings =
        List.of(entry("alice-blood", BLOOD, SeverityThreshold.HIGH, "alice", "community"));
    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(
            dao, new FakePreferencesDao(), new SmartWarningConsolidator(), presenter);

    interactor.loadTimeline("m1", "alice");
    assertEquals(1, presenter.lastWarnings.size());

    dao.failReadWarnings = true;
    interactor.loadTimeline("m1", "alice");
    assertTrue(presenter.lastWarnings.isEmpty());

    interactor.applyFilter("m1", null, null);

    assertTrue(presenter.lastWarnings.isEmpty());
    assertTrue(presenter.lastError.contains("reports unavailable"));
    assertEquals(3, dao.rawWarningReads);
  }

  @Test
  void loadsTheLocationBoundSelectedByEachCategoryPreference() {
    final InMemoryTimelineDataAccess dao = new InMemoryTimelineDataAccess();
    final ConsolidatedTriggerWarning warning =
        new ConsolidatedTriggerWarning(
            "c-bounds",
            "m1",
            BLOOD,
            SeverityThreshold.HIGH,
            new TimeSpanLocation(20_000L, 80_000L),
            new TimeSpanLocation(10_000L, 90_000L),
            new TimeSpanLocation(15_000L, 85_000L),
            "Major injury",
            90,
            List.of("e1", "e2"));
    dao.timelines.put("m1", new MediaTimelineState("m1", List.of(warning), false));
    dao.rawWarnings =
        List.of(
            new TriggerWarningEntry(
                "e1",
                "m1",
                BLOOD,
                SeverityThreshold.HIGH,
                new TimeSpanLocation(10_000L, 90_000L),
                "Major injury",
                "alice",
                "report",
                List.of()));
    final FakePreferencesDao prefs = new FakePreferencesDao();
    final TriggerPreference preference =
        new TriggerPreference(BLOOD, SeverityThreshold.HIGH, WarningResponse.SHOW_WARNING);
    preference.selected();
    prefs.prefs.put("cath", List.of(preference));
    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(dao, prefs, entries -> List.of(warning), presenter);

    interactor.loadTimeline("m1", "cath");
    assertEquals(
        warning.getLocation(LocationBound.WIDEST), presenter.lastWarnings.get(0).getLocation());

    final TriggerPreference lowSensitivity =
        new TriggerPreference(BLOOD, SeverityThreshold.LOW, WarningResponse.SHOW_WARNING);
    lowSensitivity.selected();
    prefs.prefs.put("cath", List.of(lowSensitivity));
    interactor.loadTimeline("m1", "cath");
    assertEquals(
        warning.getLocation(LocationBound.TIGHTEST), presenter.lastWarnings.get(0).getLocation());

    final TriggerPreference mediumSensitivity =
        new TriggerPreference(BLOOD, SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING);
    mediumSensitivity.selected();
    prefs.prefs.put("cath", List.of(mediumSensitivity));
    interactor.loadTimeline("m1", "cath");
    assertEquals(
        warning.getLocation(LocationBound.AVERAGE), presenter.lastWarnings.get(0).getLocation());
  }

  @Test
  void invalidMediaIdIsPresentedAsAnError() {
    final CapturingTimelinePresenter presenter = new CapturingTimelinePresenter();
    final ViewTimelineInteractor interactor =
        new ViewTimelineInteractor(
            new InMemoryTimelineDataAccess(),
            new FakePreferencesDao(),
            entries -> List.of(),
            presenter);

    interactor.loadTimeline("  ", null);

    assertTrue(presenter.lastError != null && !presenter.lastError.isBlank());
  }

  private static ConsolidatedTriggerWarning warning(
      String id, TriggerCategory category, SeverityThreshold severity) {
    return new ConsolidatedTriggerWarning(
        id, "m1", category, severity, new TimeSpanLocation(1_000L, 2_000L), id, 80, List.of(id));
  }

  private static TriggerWarningEntry entry(
      String id,
      TriggerCategory category,
      SeverityThreshold severity,
      String author,
      String source) {
    return new TriggerWarningEntry(
        id, "m1", category, severity, new UnspecifiedLocation(), id, author, source, List.of());
  }

  private static final class InMemoryTimelineDataAccess implements TimelineDataAccess {
    final Map<String, MediaTimelineState> timelines = new HashMap<>();
    List<TriggerWarningEntry> rawWarnings = List.of();
    int saveTimelineCalls;
    int rawWarningReads;
    boolean failSaveTimeline;
    boolean failReadWarnings;

    @Override
    public MediaTimelineState getTimeline(String mediaId) {
      return timelines.get(mediaId);
    }

    @Override
    public void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings) {
      saveTimelineCalls++;
      if (failSaveTimeline) {
        throw new IllegalStateException("cache unavailable");
      }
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
      rawWarningReads++;
      if (failReadWarnings) {
        throw new IllegalStateException("reports unavailable");
      }
      return rawWarnings;
    }

    @Override
    public ConsolidatedTriggerWarning getConsolidatedWarning(String warningId) {
      return null;
    }

    @Override
    public List<TriggerWarningEntry> getEntriesByIds(String mediaId, List<String> warningIds) {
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
    Set<TriggerCategory> lastCategories = Set.of();
    SeverityThreshold lastMinSeverity;
    String lastError;
    int totalWarnings;
    int totalWarningTypes;

    @Override
    public void presentTimeline(
        String mediaId,
        List<ConsolidatedTriggerWarning> warnings,
        Set<TriggerCategory> activeCategories,
        SeverityThreshold minSeverity) {
      lastWarnings = warnings;
      lastCategories = activeCategories;
      lastMinSeverity = minSeverity;
    }

    @Override
    public void presentTimeline(
        String mediaId,
        List<ConsolidatedTriggerWarning> warnings,
        Set<TriggerCategory> activeCategories,
        SeverityThreshold minSeverity,
        int totalWarningCount,
        int totalWarningTypeCount) {
      totalWarnings = totalWarningCount;
      totalWarningTypes = totalWarningTypeCount;
      presentTimeline(mediaId, warnings, activeCategories, minSeverity);
    }

    @Override
    public void presentError(String message) {
      lastWarnings = List.of();
      lastError = message;
    }
  }
}
