package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.WarningResponse;
import entity.location.TimeSpanLocation;
import entity.location.UnspecifiedLocation;
import entity.media.MediaTimelineState;
import entity.movie.Movie;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.timeline.TimelineController;
import interface_adapter.timeline.TimelinePresenter;
import interface_adapter.timeline.TimelineState;
import interface_adapter.timeline.TimelineViewModel;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import use_case.account.TriggerPreferencesDataAccessInterface;
import use_case.timeline.SmartWarningConsolidator;
import use_case.timeline.TimelineDataAccess;
import use_case.timeline.ViewTimelineInteractor;

/** Exercises automatic movie timeline loading and filtering through the actual Swing panels. */
@Tag("integration")
class TriggerTimelineLoadingIntegrationTest {
  private static final TriggerCategory BLOOD = new TriggerCategory("blood", "Blood");
  private static final TriggerCategory NOISE = new TriggerCategory("noise", "Loud Noise");

  /** Checks that opening metadata displays existing reports from both authors and the provider. */
  @Test
  void openingMovieDisplaysExistingAuthorsAndProviderReportsBeforeAnySubmission() throws Exception {
    final Fixture fixture = fixture(List.of());

    awaitWarnings(fixture, "m1", 3, () -> fixture.metadata.showMovie(movie("m1")));

    SwingUtilities.invokeAndWait(
        () -> {
          final String displayed = text(fixture.timelinePanel);
          assertTrue(displayed.contains("Alice existing report"));
          assertTrue(displayed.contains("Bob existing report"));
          assertTrue(displayed.contains("Provider existing report"));
          assertTrue(fixture.timelinePanel.isVisible());
          assertEquals(1, fixture.data.reads.get());
        });
  }

  /** Checks that expanding a profile selection redraws hidden reports without another read. */
  @Test
  void expandingCategorySelectionDisplaysOtherAuthorsAndProviderReports() throws Exception {
    final TriggerPreference bloodPreference =
        new TriggerPreference(BLOOD, SeverityThreshold.LOW, WarningResponse.SHOW_WARNING);
    bloodPreference.selected();
    final Fixture fixture = fixture(List.of(bloodPreference));
    awaitWarnings(fixture, "m1", 1, () -> fixture.metadata.showMovie(movie("m1")));

    SwingUtilities.invokeAndWait(
        () -> {
          assertTrue(text(fixture.timelinePanel).contains("Alice existing report"));
          assertFalse(text(fixture.timelinePanel).contains("Bob existing report"));
          assertFalse(text(fixture.timelinePanel).contains("Provider existing report"));
        });

    awaitWarnings(
        fixture, "m1", 3, () -> fixture.timelinePanel.applyFilter(Set.of(BLOOD, NOISE), null));

    SwingUtilities.invokeAndWait(
        () -> {
          assertTrue(text(fixture.timelinePanel).contains("Bob existing report"));
          assertTrue(text(fixture.timelinePanel).contains("Provider existing report"));
          assertEquals(1, fixture.data.reads.get());
          fixture.timelinePanel.applyFilter(Set.of(), null);
          assertTrue(fixture.timeline.getState().getWarnings().isEmpty());
          assertFalse(text(fixture.timelinePanel).contains("Alice existing report"));
          assertFalse(text(fixture.timelinePanel).contains("Provider existing report"));
        });
  }

  /** Checks that metadata loading hides the old timeline until the next movie's reports arrive. */
  @Test
  void switchingMovieHidesPreviousTimelineWhileTheNextReportsLoad() throws Exception {
    final Fixture fixture = fixture(List.of());
    awaitWarnings(fixture, "m1", 3, () -> fixture.metadata.showMovie(movie("m1")));
    try {
      SwingUtilities.invokeAndWait(
          () -> {
            fixture.metadata.beginLoading();
            assertFalse(fixture.timelinePanel.isVisible());
            fixture.metadata.showMovie(movie("m2"));
          });
      assertTrue(fixture.data.nextReadStarted.await(5, TimeUnit.SECONDS));
      SwingUtilities.invokeAndWait(
          () -> {
            assertFalse(text(fixture.timelinePanel).contains("Alice existing report"));
            assertFalse(text(fixture.timelinePanel).contains("Provider existing report"));
          });

      awaitWarnings(fixture, "m2", 1, fixture.data.releaseNextRead::countDown);
      SwingUtilities.invokeAndWait(
          () -> {
            assertTrue(text(fixture.timelinePanel).contains("Second movie report"));
            assertFalse(text(fixture.timelinePanel).contains("Alice existing report"));
          });
    } finally {
      fixture.data.releaseNextRead.countDown();
    }
  }

  private static Fixture fixture(List<TriggerPreference> preferences) throws Exception {
    final AtomicReference<Fixture> result = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> result.set(new Fixture(preferences)));
    return result.get();
  }

  private static void awaitWarnings(Fixture fixture, String mediaId, int count, Runnable action)
      throws Exception {
    final CountDownLatch loaded = new CountDownLatch(1);
    SwingUtilities.invokeAndWait(
        () -> {
          fixture.timeline.addListener(
              () -> {
                final TimelineState state = fixture.timeline.getState();
                if (mediaId.equals(state.getMediaId())
                    && !state.isLoading()
                    && state.getErrorMessage() == null
                    && state.getWarnings().size() == count) {
                  loaded.countDown();
                }
              });
          action.run();
        });
    assertTrue(loaded.await(5, TimeUnit.SECONDS), "The expected timeline was not published.");
    SwingUtilities.invokeAndWait(
        () -> {
          assertEquals(mediaId, fixture.timeline.getState().getMediaId());
          assertEquals(count, fixture.timeline.getState().getWarnings().size());
        });
  }

  private static Movie movie(String id) {
    return new Movie(id, "Movie " + id, 2024, null, List.of(), 0, "Movie description");
  }

  private static String text(Component component) {
    final StringBuilder text = new StringBuilder();
    if (component instanceof JLabel) {
      text.append(((JLabel) component).getText()).append('\n');
    } else if (component instanceof JTextArea) {
      text.append(((JTextArea) component).getText()).append('\n');
    }
    if (component instanceof Container) {
      for (Component child : ((Container) component).getComponents()) {
        text.append(text(child));
      }
    }
    return text.toString();
  }

  private static final class Fixture {
    final MovieMetadataViewModel metadata = new MovieMetadataViewModel();
    final TimelineViewModel timeline = new TimelineViewModel();
    final MemoryTimelineData data = new MemoryTimelineData();
    final TriggerTimelinePanel timelinePanel;
    final MovieMetadataPanel moviePanel;

    Fixture(List<TriggerPreference> preferences) {
      final ViewTimelineInteractor interactor =
          new ViewTimelineInteractor(
              data,
              new MemoryPreferences(preferences),
              new SmartWarningConsolidator(),
              new TimelinePresenter(timeline));
      timelinePanel = new TriggerTimelinePanel(timeline, new TimelineController(interactor));
      moviePanel = new MovieMetadataPanel(metadata, id -> {});
      moviePanel.setTriggerTimelinePanel(timelinePanel, () -> "alice");
    }
  }

  private static final class MemoryTimelineData implements TimelineDataAccess {
    final AtomicInteger reads = new AtomicInteger();
    final CountDownLatch nextReadStarted = new CountDownLatch(1);
    final CountDownLatch releaseNextRead = new CountDownLatch(1);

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
      reads.incrementAndGet();
      if ("m2".equals(mediaId)) {
        nextReadStarted.countDown();
        try {
          if (!releaseNextRead.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("The test did not release the second movie read.");
          }
        } catch (InterruptedException error) {
          Thread.currentThread().interrupt();
          throw new IllegalStateException("The second movie read was interrupted.", error);
        }
        return List.of(
            new TriggerWarningEntry(
                "second",
                mediaId,
                BLOOD,
                SeverityThreshold.HIGH,
                new TimeSpanLocation(1_000, 2_000),
                "Second movie report",
                "bob",
                "community",
                List.of()));
      }
      return List.of(
          new TriggerWarningEntry(
              "alice-existing",
              mediaId,
              BLOOD,
              SeverityThreshold.HIGH,
              new TimeSpanLocation(10_000, 20_000),
              "Alice existing report",
              "alice",
              "community",
              List.of()),
          new TriggerWarningEntry(
              "bob-existing",
              mediaId,
              NOISE,
              SeverityThreshold.HIGH,
              new TimeSpanLocation(30_000, 40_000),
              "Bob existing report",
              "bob",
              "community",
              List.of()),
          new TriggerWarningEntry(
              "external-existing",
              mediaId,
              NOISE,
              SeverityThreshold.LOW,
              new UnspecifiedLocation(),
              "Provider existing report",
              "provider",
              "doesthedogdie",
              List.of()));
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

  private static final class MemoryPreferences implements TriggerPreferencesDataAccessInterface {
    private final List<TriggerPreference> preferences;

    MemoryPreferences(List<TriggerPreference> preferences) {
      this.preferences = List.copyOf(preferences);
    }

    @Override
    public List<TriggerPreference> getPreferences(String username) {
      return preferences;
    }

    @Override
    public void savePreferences(String username, List<TriggerPreference> selected) {}

    @Override
    public void addPreference(String username, TriggerPreference preference) {}

    @Override
    public void removePreference(String username, TriggerCategory category) {}
  }
}
