package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.location.UnspecifiedLocation;
import entity.movie.Movie;
import entity.movie.MovieWarning;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import interface_adapter.movie_details.MovieMetadataController;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.timeline.TimelineController;
import interface_adapter.timeline.TimelineState;
import interface_adapter.timeline.TimelineViewModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import use_case.timeline.ViewTimelineInputBoundary;

@Tag("integration")
class MovieMetadataPanelIntegrationTest {
  /** Verifies community actions receive the selected movie's identity. */
  @Test
  void communityActionsUseTheLoadedMovieId() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
          final List<String> opened = new ArrayList<>();
          panel.setReportActions(id -> opened.add("submit:" + id), id -> opened.add("view:" + id));

          final JButton add = (JButton) named(panel, "addTriggerWarningButton");
          assertFalse(add.isEnabled());

          model.showMovie(new Movie("film-42", "Example", 2020, null, List.of(), 0, ""));
          add.doClick(0);
          model.beginLoading();
          assertFalse(add.isEnabled());
          assertEquals(List.of("submit:film-42"), opened);
          assertNull(named(panel, "reportsButton"));
          final JPanel actions = (JPanel) named(panel, "movieReportActions");
          assertEquals(
              java.awt.FlowLayout.CENTER,
              ((java.awt.FlowLayout) actions.getLayout()).getAlignment());
        });
  }

  /** Scenario: an otherwise valid movie supplies a poster URL that cannot be loaded safely. */
  @Test
  void rejectedPosterAddressKeepsSelectedMetadataAndShowsUnavailablePlaceholder() throws Exception {
    final java.util.concurrent.CountDownLatch failedPoster =
        new java.util.concurrent.CountDownLatch(1);
    final AtomicReference<MovieMetadataPanel> selected = new AtomicReference<>();
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
          selected.set(panel);
          final JLabel poster = (JLabel) named(panel, "moviePoster");
          poster.addPropertyChangeListener(
              "text",
              event -> {
                if ("Poster unavailable".equals(event.getNewValue())) {
                  failedPoster.countDown();
                }
              });
          model.showMovie(
              new Movie(
                  "42",
                  "Readable metadata",
                  2024,
                  "file:///poster-must-not-be-read.png",
                  List.of("Drama"),
                  Double.NaN,
                  "The description remains available."));
        });

    assertTrue(
        failedPoster.await(5, java.util.concurrent.TimeUnit.SECONDS),
        "The poster failure was not presented.");
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataPanel panel = selected.get();
          final JLabel poster = (JLabel) named(panel, "moviePoster");
          assertEquals("Poster unavailable", poster.getText());
          assertNull(poster.getIcon());
          assertTrue(((JLabel) named(panel, "movieTitle")).getText().contains("Readable metadata"));
          assertEquals(
              "The description remains available.",
              ((JTextArea) named(panel, "description")).getText());
          assertTrue(
              ((JTextArea) named(panel, "metadata")).getText().contains("Release Year: 2024"));
        });
  }

  /**
   * Checks behavior with movie metadata with raw provider IDs, HTML-like text, and timed/untimed
   * warnings.
   *
   * <ul>
   *   <li>Input: movie metadata with raw provider IDs, HTML-like text, and timed/untimed warnings.
   *   <li>Action: publish the movie to a Swing panel and render it offscreen.
   *   <li>Output: friendly labels and escaped text appear, technical IDs remain hidden, and unknown
   *       report values use dashes.
   * </ul>
   */
  @Test
  void panelRendersFriendlyDetailsAndKnownAndMissingReportTimes() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
          final Map<String, Object> fields = new LinkedHashMap<>();
          fields.put("id", 123);
          fields.put("name", "A <movie>");
          fields.put("releaseYear", 2020);
          fields.put("itemTypeName", "Movie");
          fields.put("genres", List.of("science fiction", "drama"));
          fields.put("runtimeMinutes", 120);
          fields.put("imdbId", "tt123456");
          fields.put("tmdbId", 789);
          fields.put("numRatings", 12);
          fields.put("numComments", 3);
          fields.put("ratings", List.of());
          model.showMovie(
              new Movie(
                  "123",
                  "A <movie>",
                  2020,
                  null,
                  List.of("science fiction", "drama"),
                  Double.NaN,
                  "A description with <html> as plain text.",
                  fields,
                  List.of(
                      new MovieWarning("1", "ddd:1", "Known", "note", 65_000L, 70_000L, 2),
                      new MovieWarning("2", "ddd:2", "Untimed", "unknown", null, null, null)),
                  null));
          assertTrue(((JLabel) named(panel, "movieTitle")).getText().contains("&lt;movie&gt;"));
          assertTrue(((JTextArea) named(panel, "description")).getText().contains("plain text"));
          final String details = ((JTextArea) named(panel, "metadata")).getText();
          assertTrue(details.contains("Name: A <movie>"));
          assertTrue(details.contains("Release Year: 2020"));
          assertTrue(details.contains("Category: Movie"));
          assertTrue(details.contains("Genre:"));
          assertTrue(details.toLowerCase(java.util.Locale.ROOT).contains("science fiction"));
          assertTrue(details.contains("Runtime: 120 Minutes"));
          assertTrue(details.contains("Ratings: 12"));
          assertTrue(details.contains("Comments: 3"));
          assertFalse(details.contains("runtimeMinutes"));
          assertFalse(details.contains("itemTypeName"));
          assertFalse(details.contains("releaseYear"));
          assertFalse(details.contains("imdbId"));
          assertFalse(details.contains("tmdbId"));
          assertFalse(details.contains("tt123456"));
          assertFalse(details.contains("789"));
          assertFalse(details.contains("id:"));
          assertTrue(labels(panel).contains("Movie details"));
          assertFalse(labels(panel).toLowerCase(java.util.Locale.ROOT).contains("community"));
          assertFalse(labels(panel).contains("API metadata"));
          assertEquals(123, model.getMovie().getApiData().get("id"));
          assertEquals("tt123456", model.getMovie().getApiData().get("imdbId"));
          assertEquals("No poster available", ((JLabel) named(panel, "moviePoster")).getText());
          panel.setSize(1000, 700);
          layout(panel);
          final BufferedImage rendered = new BufferedImage(1000, 700, BufferedImage.TYPE_INT_RGB);
          final java.awt.Graphics2D graphics = rendered.createGraphics();
          panel.printAll(graphics);
          graphics.dispose();
          assertNotEquals(0, rendered.getRGB(30, 30));
        });
  }

  /**
   * Checks behavior with unknown year/genres/category plus valid seconds and invalid count values.
   *
   * <ul>
   *   <li>Input: unknown year/genres/category plus valid seconds and invalid count values.
   *   <li>Action: publish the partial metadata to the panel.
   *   <li>Output: missing fields use dashes, seconds display correctly, and invalid counts or raw
   *       IDs are omitted.
   * </ul>
   */
  @Test
  void missingDetailsUseDashesAndRuntimeSecondsWithoutShowingInvalidCounts() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
          final Map<String, Object> fields = new LinkedHashMap<>();
          fields.put("id", 987654);
          fields.put("name", "Missing fields");
          fields.put("runtimeMinutes", -1);
          fields.put("runtimeSeconds", 95);
          fields.put("numRatings", Double.NaN);
          fields.put("numComments", "not a count");
          model.showMovie(
              new Movie(
                  "987654",
                  "Missing fields",
                  0,
                  null,
                  List.of("", " "),
                  Double.NaN,
                  null,
                  fields,
                  List.of(),
                  null));
          final String details = ((JTextArea) named(panel, "metadata")).getText();
          assertTrue(details.contains("Name: Missing fields"));
          assertTrue(details.contains("Release Year: -"));
          assertTrue(details.contains("Category: -"));
          assertTrue(details.contains("Genre: -"));
          assertTrue(details.contains("Runtime: 95 Seconds"));
          assertFalse(details.contains("Community Ratings"));
          assertFalse(details.contains("Community Comments"));
          assertFalse(details.contains("NaN"));
          assertFalse(details.contains("987654"));
        });
  }

  /**
   * Checks behavior with a panel already showing an old movie.
   *
   * <ul>
   *   <li>Input: a panel already showing an old movie.
   *   <li>Action: publish a new loading state followed by not-found failure.
   *   <li>Output: old description and report rows clear while the current status is displayed.
   * </ul>
   */
  @Test
  void loadingAndFailureRemovePriorMovieDetails() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
          model.showMovie(new Movie("1", "Old", 0, null, List.of(), Double.NaN, "old description"));
          model.beginLoading();
          assertEquals("", ((JTextArea) named(panel, "description")).getText());
          assertTrue(((JLabel) named(panel, "movieStatus")).getText().contains("Loading"));
          model.showError("movienotfound");
          assertTrue(((JLabel) named(panel, "movieStatus")).getText().contains("movienotfound"));
          assertEquals("", ((JTextArea) named(panel, "metadata")).getText());
        });
  }

  /**
   * Checks behavior with a successfully loaded movie whose community reports were unavailable.
   *
   * <ul>
   *   <li>Input: a successfully loaded movie whose community reports were unavailable.
   *   <li>Action: publish the partial result to the panel.
   *   <li>Output: the status identifies unavailable reports rather than claiming zero triggers.
   * </ul>
   */
  @Test
  void partialReportFailureDoesNotLookLikeZeroTriggers() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
          model.showMovie(
              new Movie(
                  "1",
                  "Title",
                  0,
                  null,
                  List.of(),
                  Double.NaN,
                  null,
                  Map.of("id", 1, "name", "Title"),
                  List.of(),
                  "Rate limited; try again."));
          final String status = ((JLabel) named(panel, "movieStatus")).getText();
          assertTrue(status.contains("unavailable"));
          assertFalse(status.contains("0 positive"));
        });
  }

  /**
   * Checks behavior with an injected details input boundary and a caller-provided Back action.
   *
   * <ul>
   *   <li>Input: an injected details input boundary and a caller-provided Back action.
   *   <li>Action: select a sample movie and click Back.
   *   <li>Output: metadata arrives through the boundary and navigation reaches the caller's
   *       callback.
   * </ul>
   */
  @Test
  void reusablePanelUsesInputPortAndCallerOwnedBackNavigation() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataController controller =
              new MovieMetadataController(
                  MovieApiFactory.sampleData()::details, model, Runnable::run, Runnable::run);
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, controller);
          final AtomicBoolean navigated = new AtomicBoolean();
          panel.setBackAction(() -> navigated.set(true));
          panel.showMovie("tt-6");
          assertEquals("Inception", model.getMovie().getTitle());
          button(panel, "Back to search").doClick();
          assertTrue(navigated.get());
        });
  }

  @Test
  void timelineIsOutsideMetadataAndSeparatesTimedFromUntimedWarnings() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final TimelineState state = new TimelineState();
          state.setMediaId("film-42");
          state.setActiveCategories(Set.of(TriggerCategory.OTHER));
          state.setWarnings(
              List.of(
                  consolidated("late", new TimeSpanLocation(40_000, 45_000), "Later event"),
                  consolidated("untimed", new UnspecifiedLocation(), "Untimed event"),
                  consolidated("early", new TimeSpanLocation(10_000, 15_000), "Earlier event"),
                  consolidated(
                      "hour", new TimeSpanLocation(3_600_000, 3_660_000), "Event after one hour")));
          final TimelineViewModel timelineModel = new TimelineViewModel();
          timelineModel.setState(state);
          final AtomicReference<Set<TriggerCategory>> lastCategories = new AtomicReference<>();
          final AtomicReference<SeverityThreshold> lastSeverity = new AtomicReference<>();
          final ViewTimelineInputBoundary noOpTimeline =
              new ViewTimelineInputBoundary() {
                @Override
                public void loadTimeline(String mediaId, String username) {}

                @Override
                public void applyFilter(
                    String mediaId, Set<TriggerCategory> categories, SeverityThreshold severity) {
                  lastCategories.set(categories);
                  lastSeverity.set(severity);
                }
              };
          final TriggerTimelinePanel timeline =
              new TriggerTimelinePanel(timelineModel, new TimelineController(noOpTimeline));
          final MovieMetadataPanel moviePage =
              new MovieMetadataPanel(new MovieMetadataViewModel(), id -> {});
          moviePage.setTriggerTimelinePanel(timeline, () -> null);

          final JScrollPane pageBody = (JScrollPane) named(moviePage, "moviePageBody");
          assertSame(timeline, named(moviePage, "triggerTimelinePanel"));
          assertTrue(
              labels((Container) pageBody.getViewport().getView()).contains("Trigger timeline"));
          assertTrue(
              pageBody.getVerticalScrollBarPolicy() == JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);

          final String visibleText = labels(timeline);
          assertTrue(
              visibleText.contains("Showing 4 of 4 user reports across 1 of 1 warning types."));
          assertTrue(visibleText.indexOf("00:10 - 00:15") < visibleText.indexOf("00:40 - 00:45"));
          assertTrue(
              visibleText.indexOf("00:40 - 00:45")
                  < visibleText.indexOf("Untimed trigger warnings"));
          assertTrue(visibleText.contains("Earlier event"));
          assertTrue(visibleText.contains("Untimed event"));
          assertFalse(visibleText.contains("raw-user-report"));
          assertTrue(button(timeline, "Expand reports") != null);
          final JLabel shortTime = (JLabel) named(timeline, "timelineTime_early");
          final JLabel hourTime = (JLabel) named(timeline, "timelineTime_hour");
          assertEquals(shortTime.getPreferredSize().width, hourTime.getPreferredSize().width);
          assertTrue(
              java.util.Arrays.stream(moviePage.getComponents())
                  .anyMatch(component -> component instanceof TopBar));

          final JPanel filters = (JPanel) named(timeline, "timelineFilters");
          assertFalse(filters.isVisible());
          assertTrue(named(timeline, "timelineWarningTypeFilter") instanceof JButton);
          assertTrue(named(timeline, "allTimelineTriggers") == null);
          ((JButton) named(timeline, "toggleTimelineFilters")).doClick();
          assertTrue(filters.isVisible());
          ((JButton) named(timeline, "clearTimelineFilters")).doClick();
          assertEquals(Set.of(TriggerCategory.OTHER), lastCategories.get());
          assertEquals(null, lastSeverity.get());
        });
  }

  @Test
  void providerOnlyWarningsDoNotOfferAnUnusableDetailsAction() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final ConsolidatedTriggerWarning providerWarning =
              new ConsolidatedTriggerWarning(
                  "external-warning",
                  "film-42",
                  TriggerCategory.OTHER,
                  SeverityThreshold.MEDIUM,
                  new UnspecifiedLocation(),
                  "Provider report",
                  90,
                  List.of("external-film-42-dtdd-1"));
          final TimelineState state = new TimelineState();
          state.setMediaId("film-42");
          state.setWarnings(List.of(providerWarning));
          final TimelineViewModel model = new TimelineViewModel();
          model.setState(state);
          final ViewTimelineInputBoundary noOpTimeline =
              new ViewTimelineInputBoundary() {
                @Override
                public void loadTimeline(String mediaId, String username) {}

                @Override
                public void applyFilter(
                    String mediaId, Set<TriggerCategory> categories, SeverityThreshold severity) {}
              };
          final TriggerTimelinePanel timeline =
              new TriggerTimelinePanel(model, new TimelineController(noOpTimeline));

          assertTrue(button(timeline, "Expand reports") == null);
        });
  }

  @Test
  void providerReportsHaveAnUnfilteredPaginatedBoxUnderUntimedWarnings() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final List<ConsolidatedTriggerWarning> warnings = new ArrayList<>();
          for (int index = 0; index < 12; index++) {
            warnings.add(
                new ConsolidatedTriggerWarning(
                    "provider-" + index,
                    "film-42",
                    TriggerCategory.OTHER,
                    SeverityThreshold.MEDIUM,
                    new UnspecifiedLocation(),
                    "Provider report " + index,
                    90,
                    List.of("external-film-42-" + index)));
          }
          final TimelineState state = new TimelineState();
          state.setMediaId("film-42");
          state.setWarnings(warnings);
          state.setTotalWarningCount(warnings.size());
          state.setTotalWarningTypeCount(1);
          final TimelineViewModel model = new TimelineViewModel();
          model.setState(state);
          final ViewTimelineInputBoundary noOpTimeline =
              new ViewTimelineInputBoundary() {
                @Override
                public void loadTimeline(String mediaId, String username) {}

                @Override
                public void applyFilter(
                    String mediaId, Set<TriggerCategory> categories, SeverityThreshold severity) {}
              };
          final TriggerTimelinePanel timeline =
              new TriggerTimelinePanel(model, new TimelineController(noOpTimeline));

          assertTrue(((JPanel) named(timeline, "providerWarningsBox")).isVisible());
          assertTrue(named(timeline, "doesTheDogDieAttribution") instanceof JLabel);
          assertEquals("1–10 of 12", ((JLabel) named(timeline, "providerPageLabel")).getText());
          assertTrue(named(timeline, "providerWarning_provider-0") instanceof JPanel);
          assertFalse(named(timeline, "providerWarning_provider-10") != null);
          ((JButton) named(timeline, "providerReportsNext")).doClick();
          assertEquals("11–12 of 12", ((JLabel) named(timeline, "providerPageLabel")).getText());
          assertTrue(named(timeline, "providerWarning_provider-10") instanceof JPanel);
          assertTrue(named(timeline, "providerWarning_provider-11") instanceof JPanel);
          assertFalse(named(timeline, "providerWarning_provider-0") != null);
        });
  }

  @Test
  void reviewControlAppliesOnlyToUserSubmittedReports() {
    final TriggerWarningEntry userReport =
        new TriggerWarningEntry(
            "user-report",
            "film-42",
            TriggerCategory.OTHER,
            SeverityThreshold.MEDIUM,
            new UnspecifiedLocation(),
            "User report",
            "author",
            "community",
            List.of());
    final TriggerWarningEntry externalReport =
        new TriggerWarningEntry(
            "external-report",
            "film-42",
            TriggerCategory.OTHER,
            SeverityThreshold.MEDIUM,
            new UnspecifiedLocation(),
            "External report",
            "provider",
            "doesthedogdie",
            List.of());

    assertTrue(WarningDetailsPage.canReviewReport(userReport));
    assertFalse(WarningDetailsPage.canReviewReport(externalReport));
  }

  @Test
  void timeBoundFilterAppliesOneEstimateToAllTimedWarnings() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final ConsolidatedTriggerWarning warning =
              new ConsolidatedTriggerWarning(
                  "bounds",
                  "film-42",
                  TriggerCategory.OTHER,
                  SeverityThreshold.MEDIUM,
                  new TimeSpanLocation(5_000, 10_000),
                  new TimeSpanLocation(30_000, 35_000),
                  new TimeSpanLocation(15_000, 20_000),
                  "One warning with three estimates",
                  90,
                  List.of("raw-user-report"));
          final TimelineState state = new TimelineState();
          state.setMediaId("film-42");
          state.setWarnings(List.of(warning));
          final TimelineViewModel model = new TimelineViewModel();
          model.setState(state);
          final ViewTimelineInputBoundary noOpTimeline =
              new ViewTimelineInputBoundary() {
                @Override
                public void loadTimeline(String mediaId, String username) {}

                @Override
                public void applyFilter(
                    String mediaId, Set<TriggerCategory> categories, SeverityThreshold severity) {}
              };
          final TriggerTimelinePanel timeline =
              new TriggerTimelinePanel(model, new TimelineController(noOpTimeline));
          final JComboBox<?> bound = (JComboBox<?>) named(timeline, "timelineTimeBoundFilter");

          assertTrue(labels(timeline).contains("00:15 - 00:20"));
          bound.setSelectedItem("Tightest");
          assertTrue(labels(timeline).contains("00:05 - 00:10"));
          bound.setSelectedItem("Widest");
          assertTrue(labels(timeline).contains("00:30 - 00:35"));
          bound.setSelectedItem("My profile");
          assertTrue(labels(timeline).contains("00:15 - 00:20"));
        });
  }

  /**
   * Checks behavior with a result card with unknown rating and an HTML-like title.
   *
   * <ul>
   *   <li>Input: a result card with unknown rating and an HTML-like title.
   *   <li>Action: render the card and click View details.
   *   <li>Output: the correct ID is selected while unavailable ratings and escaped labels remain
   *       safe to display.
   * </ul>
   */
  @Test
  void searchCardPreservesSelectionAndDoesNotDisplayNanOrHtmlFromApi() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final java.util.concurrent.atomic.AtomicReference<String> selected =
              new java.util.concurrent.atomic.AtomicReference<>();
          final MovieCardPanel card =
              new MovieCardPanel(
                  new use_case.search_movie.MovieResult("1", "<html>danger", 0, null, Double.NaN),
                  selected::set);
          button(card, "View details").doClick();
          assertEquals("1", selected.get());
          assertTrue(labels(card).contains("Rating unavailable"));
          assertFalse(labels(card).contains("NaN"));
          assertTrue(labels(card).contains("&lt;html&gt;"));
        });
  }

  static Component named(Container root, String name) {
    for (Component component : root.getComponents()) {
      if (name.equals(component.getName())) {
        return component;
      }
      if (component instanceof Container) {
        final Component child = named((Container) component, name);
        if (child != null) {
          return child;
        }
      }
    }
    return null;
  }

  private static ConsolidatedTriggerWarning consolidated(
      String id, entity.location.TriggerLocation location, String description) {
    return new ConsolidatedTriggerWarning(
        id,
        "film-42",
        TriggerCategory.OTHER,
        SeverityThreshold.MEDIUM,
        location,
        description,
        90,
        List.of("raw-user-report"));
  }

  private static JButton button(Container root, String text) {
    for (Component component : root.getComponents()) {
      if (component instanceof JButton && text.equals(((JButton) component).getText())) {
        return (JButton) component;
      }
      if (component instanceof Container) {
        final JButton child = button((Container) component, text);
        if (child != null) {
          return child;
        }
      }
    }
    return null;
  }

  private static String labels(Container root) {
    final StringBuilder result = new StringBuilder();
    for (Component child : root.getComponents()) {
      if (child instanceof JLabel) {
        result.append(((JLabel) child).getText());
      }
      if (child instanceof JTextArea) {
        result.append(((JTextArea) child).getText());
      }
      if (child instanceof Container) {
        result.append(labels((Container) child));
      }
    }
    return result.toString();
  }

  private static void layout(Container root) {
    root.doLayout();
    for (Component child : root.getComponents()) {
      if (child instanceof Container) {
        layout((Container) child);
      }
    }
  }
}
