package use_case.timeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.media.MediaTimelineState;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit test specifications for {@link ViewWarningDetailsInteractor} (UC 8). */
class ViewWarningDetailsInteractorTest {
  private static final TriggerCategory VIOLENCE = new TriggerCategory("violence", "Violence");

  @Test
  void loadsConsolidatedWarningAndContributingEntries() {
    final ConsolidatedTriggerWarning consolidated =
        new ConsolidatedTriggerWarning(
            "c1",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(60_000L, 90_000L),
            "Chase scene",
            88,
            List.of("e1"));
    final TriggerWarningEntry entry =
        new TriggerWarningEntry(
            "e1",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(60_000L, 90_000L),
            "Chase scene",
            "alice",
            "community",
            List.of());

    final TimelineDataAccess dao =
        new TimelineDataAccess() {
          @Override
          public MediaTimelineState getTimeline(String mediaId) {
            return null;
          }

          @Override
          public void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings) {}

          @Override
          public void markTimelineOutOfDate(String mediaId) {}

          @Override
          public List<TriggerWarningEntry> getRawWarnings(String mediaId) {
            return List.of();
          }

          @Override
          public ConsolidatedTriggerWarning getConsolidatedWarning(String warningId) {
            return "c1".equals(warningId) ? consolidated : null;
          }

          @Override
          public List<TriggerWarningEntry> getEntriesByIds(
              String mediaId, List<String> warningIds) {
            return List.of(entry);
          }
        };

    final CapturingDetailsPresenter presenter = new CapturingDetailsPresenter();
    final ViewWarningDetailsInteractor interactor =
        new ViewWarningDetailsInteractor(dao, presenter);

    interactor.openDetails("c1");

    assertEquals(consolidated, presenter.lastWarning);
    assertEquals(List.of(entry), presenter.lastEntries);

    interactor.openDetails(consolidated);

    assertEquals(consolidated, presenter.lastWarning);
    assertEquals(List.of(entry), presenter.lastEntries);
  }

  @Test
  void presentsErrorWhenConsolidatedWarningMissing() {
    final TimelineDataAccess dao =
        new TimelineDataAccess() {
          @Override
          public MediaTimelineState getTimeline(String mediaId) {
            return null;
          }

          @Override
          public void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings) {}

          @Override
          public void markTimelineOutOfDate(String mediaId) {}

          @Override
          public List<TriggerWarningEntry> getRawWarnings(String mediaId) {
            return List.of();
          }

          @Override
          public ConsolidatedTriggerWarning getConsolidatedWarning(String warningId) {
            return null;
          }

          @Override
          public List<TriggerWarningEntry> getEntriesByIds(
              String mediaId, List<String> warningIds) {
            return List.of();
          }
        };

    final CapturingDetailsPresenter presenter = new CapturingDetailsPresenter();
    final ViewWarningDetailsInteractor interactor =
        new ViewWarningDetailsInteractor(dao, presenter);

    interactor.openDetails("missing-id");

    assertNotNull(presenter.lastError);
  }

  @Test
  void presentsErrorWhenWarningIdIsBlank() {
    final CapturingDetailsPresenter presenter = new CapturingDetailsPresenter();
    final ViewWarningDetailsInteractor interactor =
        new ViewWarningDetailsInteractor(new InMemoryDetailsDataAccess(), presenter);

    interactor.openDetails("  ");

    assertNotNull(presenter.lastError);
  }

  private static final class InMemoryDetailsDataAccess implements TimelineDataAccess {
    @Override
    public MediaTimelineState getTimeline(String mediaId) {
      return null;
    }

    @Override
    public void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings) {}

    @Override
    public void markTimelineOutOfDate(String mediaId) {}

    @Override
    public List<TriggerWarningEntry> getRawWarnings(String mediaId) {
      return List.of();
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

  private static final class CapturingDetailsPresenter implements WarningDetailsOutputBoundary {
    ConsolidatedTriggerWarning lastWarning;
    List<TriggerWarningEntry> lastEntries = List.of();
    String lastError;

    @Override
    public void presentDetails(
        ConsolidatedTriggerWarning warning, List<TriggerWarningEntry> entries) {
      lastWarning = warning;
      lastEntries = entries;
    }

    @Override
    public void presentError(String message) {
      lastError = message;
    }
  }
}
