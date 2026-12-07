package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.review.WarningReview;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import interface_adapter.timeline.WarningDetailsState;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Exercises navigation from consolidated reports to existing individual warning details. */
class WarningDetailsPageTest {
  /** Checks that every user report stays accessible even after the current user reviewed it. */
  @Test
  void contributingReportsOpenTheirOwnDetailsIncludingPreviouslyReviewedReports() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          TriggerWarningEntry alice = entry("alice-report", "Alice", "community");
          alice.addReview(
              new WarningReview("review", alice.getId(), "viewer", null, null, null, null));
          TriggerWarningEntry bob = entry("bob-report", "Bob", "community");
          TriggerWarningEntry provider = entry("external-1", "Provider", "doesthedogdie");
          WarningDetailsPage page = page(List.of(alice, bob, provider));
          List<String> opened = new ArrayList<>();
          page.setReportDetailsAction(opened::add);

          button(page, "viewReportDetails-bob-report").doClick(0);
          button(page, "viewReportDetails-alice-report").doClick(0);

          assertEquals(List.of("bob-report", "alice-report"), opened);
          assertTrue(
              visible(page)
                  .filter(JLabel.class::isInstance)
                  .map(JLabel.class::cast)
                  .anyMatch(label -> "✓ You reviewed this report".equals(label.getText())));
          assertFalse(
              visible(page)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .anyMatch(button -> "viewReportDetails-external-1".equals(button.getName())));
          assertEquals(
              3,
              visible(page)
                  .filter(item -> item.getName() != null)
                  .filter(item -> item.getName().startsWith("contributingReport_"))
                  .count());
        });
  }

  /** Checks that an unconfigured page retains the original inline review and return controls. */
  @Test
  void withoutNavigationCallbackTheExistingInlineReviewFormStillOpens() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          WarningDetailsPage page = page(List.of(entry("alice-report", "Alice", "community")));

          button(page, "reviewReport-alice-report").doClick(0);

          assertTrue(
              visible(page)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .anyMatch(button -> "Submit review".equals(button.getText())));
          JButton back =
              visible(page)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .filter(button -> "Back to warning".equals(button.getText()))
                  .findFirst()
                  .orElseThrow();
          back.doClick(0);
          assertTrue(button(page, "reviewReport-alice-report").isVisible());
        });
  }

  private static TriggerWarningEntry entry(String id, String author, String source) {
    return new TriggerWarningEntry(
        id,
        "film-a",
        TriggerCategory.OTHER,
        SeverityThreshold.LOW,
        new TimeSpanLocation(0, 1000),
        "Warning from " + author,
        author,
        source,
        List.of());
  }

  private static WarningDetailsPage page(List<TriggerWarningEntry> entries) {
    WarningDetailsState state = new WarningDetailsState();
    state.setWarning(
        new ConsolidatedTriggerWarning(
            "event",
            "film-a",
            TriggerCategory.OTHER,
            SeverityThreshold.LOW,
            new TimeSpanLocation(0, 1000),
            "Consolidated reports",
            100,
            entries.stream().map(TriggerWarningEntry::getId).collect(Collectors.toList())));
    state.setContributingEntries(entries);
    WarningDetailsViewModel model = new WarningDetailsViewModel();
    model.setState(state);
    return new WarningDetailsPage(model, () -> true, () -> "viewer", null, () -> {});
  }

  private static JButton button(Container root, String name) {
    return visible(root)
        .filter(JButton.class::isInstance)
        .map(JButton.class::cast)
        .filter(button -> name.equals(button.getName()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing visible button " + name));
  }

  private static Stream<Component> visible(Component component) {
    if (component instanceof Container) {
      return Stream.concat(
          Stream.of(component),
          Arrays.stream(((Container) component).getComponents())
              .filter(Component::isVisible)
              .flatMap(WarningDetailsPageTest::visible));
    }
    return Stream.of(component);
  }
}
