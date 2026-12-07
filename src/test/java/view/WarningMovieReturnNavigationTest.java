package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Checks that configured warning actions return to their movie without opening the old list. */
class WarningMovieReturnNavigationTest {
  /** Checks that removing the list leaves author information and deletion in the details view. */
  @Test
  void movieWorkflowRemovesCommunityListAndRetainsIndividualWarningDetails() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          Fixture fixture = new Fixture(null);

          assertFalse(all(fixture.warnings).anyMatch(JList.class::isInstance));
          assertFalse(labels(fixture.warnings).anyMatch("Community warnings"::equals));
          assertTrue(labels(fixture.warnings).anyMatch(text -> text.contains("Reported by Alice")));
          assertTrue(button(fixture.warnings, "Delete warning").isVisible());
          fixture.assertAtDetails();
        });
  }

  /** Checks that a successful deletion opens the edited movie rather than another movie or list. */
  @Test
  void confirmedDeletionReturnsToTheWarningMovieExactlyOnce() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          Fixture fixture = new Fixture(null);
          fixture.warnings.setDeleteActions(
              id -> true,
              id -> {
                assertEquals("report-a", id);
                fixture.writes.incrementAndGet();
                return true;
              });

          fixture.details().confirmDelete(() -> true);

          fixture.assertAtMovie();
          assertEquals(1, fixture.writes.get());
        });
  }

  /** Checks that Cancel review and Back return to the edited movie without submitting changes. */
  @ParameterizedTest
  @ValueSource(strings = {"Cancel review", "Back to movie details"})
  void reviewCancellationAndBackReturnToTheSameMovieWithoutWrites(String action) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          Fixture fixture = new Fixture(null);
          radio(fixture.warnings).doClick(0);

          button(fixture.warnings, action).doClick(0);

          fixture.assertAtMovie();
          assertEquals(0, fixture.writes.get());
        });
  }

  /** Checks that saving a review returns to its movie once after persistence succeeds. */
  @Test
  void submittedReviewReturnsToTheSameMovieAfterTheWrite() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          Fixture fixture = new Fixture(null);
          radio(fixture.warnings).doClick(0);

          button(fixture.warnings, "Submit review").doClick(0);

          fixture.assertAtMovie();
          assertEquals(1, fixture.writes.get());
        });
  }

  /** Checks that a missing warning or failed delete leaves its error on the details screen. */
  @ParameterizedTest
  @CsvSource({
    "false, This warning is no longer available to delete.",
    "true, Could not delete the warning. Please try again."
  })
  void unsuccessfulDeletionDoesNotNavigateAway(boolean storageFails, String expected)
      throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          Fixture fixture = new Fixture(null);
          fixture.warnings.setDeleteActions(
              id -> true,
              id -> {
                if (storageFails) {
                  throw new IllegalStateException("Storage unavailable");
                }
                return false;
              });

          fixture.details().confirmDelete(() -> true);

          fixture.assertAtDetails();
          assertTrue(labels(fixture.warnings).anyMatch(expected::equals));
          assertTrue(button(fixture.warnings, "Delete warning").isVisible());
        });
  }

  /** Checks that invalid or unsaved reviews retain the selected answer and show an error. */
  @ParameterizedTest
  @CsvSource({"true, Review not allowed.", "false, Could not save your review. Please try again."})
  void failedReviewStaysOnDetailsWithoutReturningToMovie(boolean invalid, String expected)
      throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          RuntimeException failure =
              invalid
                  ? new IllegalArgumentException("Review not allowed.")
                  : new IllegalStateException("Storage unavailable");
          Fixture fixture = new Fixture(failure);
          radio(fixture.warnings).doClick(0);

          button(fixture.warnings, "Submit review").doClick(0);

          fixture.assertAtDetails();
          assertTrue(radio(fixture.warnings).isSelected());
          assertTrue(labels(fixture.warnings).anyMatch(expected::equals));
          assertEquals(0, fixture.writes.get());
        });
  }

  private static JButton button(Container root, String text) {
    return all(root)
        .filter(JButton.class::isInstance)
        .map(JButton.class::cast)
        .filter(item -> text.equals(item.getText()))
        .findFirst()
        .orElseThrow();
  }

  private static JRadioButton radio(Container root) {
    return all(root)
        .filter(JRadioButton.class::isInstance)
        .map(JRadioButton.class::cast)
        .filter(
            item -> "Severity: Accurate".equals(item.getAccessibleContext().getAccessibleName()))
        .findFirst()
        .orElseThrow();
  }

  private static Stream<String> labels(Container root) {
    return all(root)
        .filter(JLabel.class::isInstance)
        .map(JLabel.class::cast)
        .filter(Component::isVisible)
        .map(JLabel::getText);
  }

  private static Stream<Component> all(Component component) {
    return component instanceof Container
        ? Stream.concat(
            Stream.of(component),
            Arrays.stream(((Container) component).getComponents())
                .flatMap(WarningMovieReturnNavigationTest::all))
        : Stream.of(component);
  }

  private static final class Fixture {
    final CardLayout layout = new CardLayout();
    final JPanel pages = new JPanel(layout);
    final JLabel movie = new JLabel("Movie film-a");
    final JLabel otherMovie = new JLabel("Movie film-b");
    final AtomicInteger returns = new AtomicInteger();
    final AtomicInteger writes = new AtomicInteger();
    final CommunityWarningsView warnings;

    Fixture(RuntimeException reviewFailure) {
      var store = new InMemoryWarningDataAccessObject(List.of(TriggerCategory.OTHER));
      store.saveWarning(
          new TriggerWarning(
              "report-a",
              "film-a",
              "Alice",
              TriggerCategory.OTHER,
              0,
              10,
              "Scene description",
              SeverityThreshold.LOW));
      warnings =
          new CommunityWarningsView(
              "film-a",
              "Alice",
              store,
              null,
              (id, start, end, description, severity) -> {
                assertEquals("report-a", id);
                if (reviewFailure != null) {
                  throw reviewFailure;
                }
                writes.incrementAndGet();
              });
      pages.add(movie, "film-a");
      pages.add(otherMovie, "film-b");
      pages.add(warnings, "warning");
      warnings.setReturnToMovieAction(
          () -> {
            returns.incrementAndGet();
            layout.show(pages, "film-a");
          });
      warnings.setDeleteActions(id -> true, id -> true);
      warnings.openReviewForm("report-a");
      layout.show(pages, "warning");
    }

    WarningDetailsView details() {
      return all(warnings)
          .filter(WarningDetailsView.class::isInstance)
          .map(WarningDetailsView.class::cast)
          .findFirst()
          .orElseThrow();
    }

    void assertAtMovie() {
      assertEquals(1, returns.get());
      assertTrue(movie.isVisible());
      assertFalse(otherMovie.isVisible());
      assertFalse(warnings.isVisible());
    }

    void assertAtDetails() {
      assertEquals(0, returns.get());
      assertFalse(movie.isVisible());
      assertFalse(otherMovie.isVisible());
      assertTrue(warnings.isVisible());
      assertTrue(details().isVisible());
    }
  }
}
