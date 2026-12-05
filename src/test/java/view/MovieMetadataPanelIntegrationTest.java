package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.ArrayList;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import use_case.timeline.ViewTimelineInputBoundary;

@Tag("integration")
class MovieMetadataPanelIntegrationTest {
  @Test
  void communityActionsUseTheLoadedMovieId() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      final MovieMetadataViewModel model = new MovieMetadataViewModel();
      final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
      final List<String> opened = new ArrayList<>();
      panel.setCommunityActions(id -> opened.add("submit:" + id), id -> opened.add("view:" + id));

      final JButton add = (JButton) named(panel, "addTriggerWarningButton");
      final JButton view = (JButton) named(panel, "communityWarningsButton");
      assertFalse(add.isEnabled());

      model.showMovie(new Movie("film-42", "Example", 2020, null, List.of(), 0, ""));
      add.doClick(0);
      view.doClick(0);
      model.beginLoading();
      assertFalse(add.isEnabled());
      assertEquals(List.of("submit:film-42", "view:film-42"), opened);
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
          assertTrue(details.contains("Community Ratings: 12"));
          assertTrue(details.contains("Community Comments: 3"));
          assertFalse(details.contains("runtimeMinutes"));
          assertFalse(details.contains("itemTypeName"));
          assertFalse(details.contains("releaseYear"));
          assertFalse(details.contains("imdbId"));
          assertFalse(details.contains("tmdbId"));
          assertFalse(details.contains("tt123456"));
          assertFalse(details.contains("789"));
          assertFalse(details.contains("id:"));
          assertTrue(labels(panel).contains("Details"));
          assertTrue(labels(panel).contains("Community Trigger Reports"));
          assertFalse(labels(panel).contains("API metadata"));
          assertEquals(123, model.getMovie().getApiData().get("id"));
          assertEquals("tt123456", model.getMovie().getApiData().get("imdbId"));
          final JTable table = (JTable) named(panel, "triggerReports");
          assertEquals(2, table.getRowCount());
          assertEquals("Trigger", table.getColumnName(0));
          assertEquals("Start", table.getColumnName(1));
          assertEquals("Safe Resume", table.getColumnName(2));
          assertEquals("Severity", table.getColumnName(3));
          assertEquals("Description", table.getColumnName(4));
          assertEquals("00:01:05", table.getValueAt(0, 1));
          assertEquals("00:01:10", table.getValueAt(0, 2));
          assertEquals("-", table.getValueAt(1, 1));
          assertEquals("-", table.getValueAt(1, 2));
          assertEquals("-", table.getValueAt(1, 3));
          assertFalse(table.isCellEditable(0, 0));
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
  void loadingAndFailureRemovePriorMovieAndReports() throws Exception {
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
          assertEquals(0, ((JTable) named(panel, "triggerReports")).getRowCount());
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
          state.setWarnings(
              List.of(
                  consolidated("late", new TimeSpanLocation(40_000, 45_000), "Later event"),
                  consolidated("untimed", new UnspecifiedLocation(), "Untimed event"),
                  consolidated("early", new TimeSpanLocation(10_000, 15_000), "Earlier event")));
          final TimelineViewModel timelineModel = new TimelineViewModel();
          timelineModel.setState(state);
          final ViewTimelineInputBoundary noOpTimeline =
              new ViewTimelineInputBoundary() {
                @Override
                public void loadTimeline(String mediaId, String username) {}

                @Override
                public void applyFilter(
                    String mediaId, Set<TriggerCategory> categories, SeverityThreshold severity) {}
              };
          final TriggerTimelinePanel timeline =
              new TriggerTimelinePanel(timelineModel, new TimelineController(noOpTimeline));
          final MovieMetadataPanel moviePage =
              new MovieMetadataPanel(new MovieMetadataViewModel(), id -> {});
          moviePage.setTriggerTimelinePanel(timeline, () -> null);

          final JSplitPane pageBody = (JSplitPane) named(moviePage, "moviePageBody");
          assertTrue(pageBody.getTopComponent() instanceof JSplitPane);
          assertSame(timeline, pageBody.getBottomComponent());
          assertFalse(labels((Container) pageBody.getTopComponent()).contains("Trigger warning timeline"));

          final String visibleText = labels(timeline);
          assertTrue(visibleText.indexOf("00:10 - 00:15") < visibleText.indexOf("00:40 - 00:45"));
          assertTrue(visibleText.indexOf("00:40 - 00:45") < visibleText.indexOf("Untimed trigger warnings"));
          assertTrue(visibleText.contains("Earlier event"));
          assertTrue(visibleText.contains("Untimed event"));
          assertFalse(visibleText.contains("raw-user-report"));

          final JPanel filters = (JPanel) named(timeline, "timelineFilters");
          assertFalse(filters.isVisible());
          button(timeline, "Filter warnings").doClick();
          assertTrue(filters.isVisible());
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

    assertTrue(WarningDetailsDialog.canReviewReport(userReport));
    assertFalse(WarningDetailsDialog.canReviewReport(externalReport));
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
          final JComboBox<?> bound =
              (JComboBox<?>) named(timeline, "timelineTimeBoundFilter");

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
