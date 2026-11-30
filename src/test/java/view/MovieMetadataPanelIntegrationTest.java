package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import entity.movie.Movie;
import entity.movie.MovieWarning;
import interface_adapter.movie_details.MovieMetadataController;
import interface_adapter.movie_details.MovieMetadataViewModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("integration")
class MovieMetadataPanelIntegrationTest {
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
