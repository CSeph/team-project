package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import org.junit.jupiter.api.Test;
import use_case.community.CommunityWarningQueries;
import use_case.submit_warning.SubmitWarningDataAccessInterface;
import use_case.submit_warning.SubmitWarningInteractor;

/**
 * Checks that the existing warning screens present cloud failures without losing pending edits.
 *
 * <ul>
 *   <li>Input: existing Swing controls and synthetic community-storage failures.
 *   <li>Action: drives warning loading/submission through the unchanged input boundary.
 *   <li>Output: visible failure messages distinguish rejected writes from failed read-back.
 * </ul>
 *
 * <p>SOLID: DIP substitutes storage through existing interfaces. Pattern: failure-view fixture.
 */
class CommunityCloudFailureViewTest {
  /**
   * Covers the initial warning list being unavailable while the cloud category list loads.
   *
   * <ul>
   *   <li>Input: a query source that fails its first warning read with a wrapped IOException.
   *   <li>Action: constructs the existing community screen on Swing's event thread.
   *   <li>Output: the page shows a load failure without attempting any write or opening details.
   * </ul>
   */
  @Test
  void initialWarningLoadFailureAppearsOnTheCommunityPage() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final FailingStore store = new FailingStore();
          store.failReads = true;
          final CommunityWarningsView view = open(store);
          find(view, JLabel.class, label -> label.getText().contains("could not be loaded"));
          assertFalse(hasVisibleButton(view, "Back to warning"));
          assertTrue(store.saved.isEmpty());
        });
  }

  /**
   * Covers an HTTP/storage failure while submitting a valid warning through its interactor.
   *
   * <ul>
   *   <li>Input: selected category/severity, valid timing, typed text, and a rejecting store.
   *   <li>Action: presses the existing Submit warning button.
   *   <li>Output: the error and editable text remain visible, no entry is saved, and success
   *       navigation is not invoked.
   * </ul>
   */
  @Test
  void failedWarningWriteKeepsTheFormAndDescriptionForRetry() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final FailingStore store = new FailingStore();
          store.failWrites = true;
          final CommunityWarningsView view = open(store);
          final List<String> navigation = new ArrayList<>();
          view.setSuccessfulSubmissionAction(() -> navigation.add("submitted"));
          fillWarning(view);
          button(view, "Submit warning").doClick(0);
          find(
              view,
              JLabel.class,
              label -> "Unable to submit trigger warning.".equals(label.getText()));
          assertEquals("Keep these edits", text(view).getText());
          assertTrue(hasVisibleButton(view, "Submit warning"));
          assertTrue(store.saved.isEmpty());
          assertTrue(navigation.isEmpty());
        });
  }

  /**
   * Covers a confirmed write followed by an unavailable refreshed warning list.
   *
   * <ul>
   *   <li>Input: a valid form and storage that saves once before subsequent reads fail.
   *   <li>Action: submits through SubmitWarningInteractor and its existing success presenter.
   *   <li>Output: the page states the warning was submitted, keeps the saved entry, and clears
   *       text.
   * </ul>
   */
  @Test
  void confirmedWriteAndFailedRefreshHaveAnExplicitStatusAndAnEmptyNextForm() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final FailingStore store = new FailingStore();
          store.failReadsAfterWrite = true;
          final CommunityWarningsView view = open(store);
          fillWarning(view);
          button(view, "Submit warning").doClick(0);
          find(
              view,
              JLabel.class,
              label ->
                  ("Warning submitted, but the list could not be refreshed. "
                          + "Reopen this page to retry.")
                      .equals(label.getText()));
          assertEquals(1, store.saved.size());
          assertEquals("Keep these edits", store.saved.get(0).getDescription());
          view.openSubmitForm();
          assertEquals("", text(view).getText());
          assertFalse(((WarningDescriptionEditor) text(view)).undoAction().isEnabled());
        });
  }

  /**
   * Covers requesting another warning's details while the latest warning query is unavailable.
   *
   * <ul>
   *   <li>Input: one previously loaded warning and a failed reload for a different identity.
   *   <li>Action: opens details for the requested identity after the storage failure.
   *   <li>Output: the failure is visible and the page does not open the previously selected
   *       details.
   * </ul>
   */
  @Test
  void failedDetailsReloadDoesNotOpenThePreviouslySelectedWarning() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final FailingStore store = new FailingStore();
          store.saved.add(
              new TriggerWarning(
                  "first",
                  "film-a",
                  "Alice",
                  TriggerCategory.OTHER,
                  1,
                  2,
                  "Previously loaded warning",
                  SeverityThreshold.LOW));
          final CommunityWarningsView view = open(store);
          store.failReads = true;
          view.openReviewForm("second");
          find(view, JLabel.class, label -> label.getText().contains("could not be loaded"));
          assertFalse(hasVisibleButton(view, "Back to warning"));
          assertFalse(hasEnabledButton(view, "View warning details"));
        });
  }

  private static CommunityWarningsView open(FailingStore store) {
    final CommunityWarningsView view = new CommunityWarningsView("film-a", "Alice", store);
    view.setSubmitWarning(new SubmitWarningInteractor(store, view));
    return view;
  }

  private static void fillWarning(CommunityWarningsView view) {
    view.openSubmitForm();
    ((JComboBox<?>) field(view, "Category")).setSelectedItem(TriggerCategory.OTHER);
    ((JComboBox<?>) field(view, "Severity")).setSelectedItem(SeverityThreshold.HIGH);
    text(view).setText("Keep these edits");
    find(
            view,
            JSpinner.class,
            spinner ->
                "End time seconds".equals(spinner.getAccessibleContext().getAccessibleName()))
        .setValue(10);
  }

  private static JTextComponent text(Container root) {
    return (JTextComponent) field(root, "Warning description");
  }

  private static Component field(Container root, String caption) {
    return find(root, JLabel.class, label -> caption.equals(label.getText())).getLabelFor();
  }

  private static JButton button(Container root, String caption) {
    return find(root, JButton.class, value -> caption.equals(value.getText()));
  }

  private static boolean hasEnabledButton(Container root, String caption) {
    return visible(root)
        .filter(JButton.class::isInstance)
        .map(JButton.class::cast)
        .anyMatch(value -> caption.equals(value.getText()) && value.isEnabled());
  }

  private static boolean hasVisibleButton(Container root, String caption) {
    return visible(root)
        .filter(JButton.class::isInstance)
        .map(JButton.class::cast)
        .anyMatch(value -> caption.equals(value.getText()));
  }

  private static <T extends Component> T find(
      Container root, Class<T> type, Predicate<T> predicate) {
    return visible(root)
        .filter(type::isInstance)
        .map(type::cast)
        .filter(predicate)
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing visible " + type.getSimpleName()));
  }

  private static Stream<Component> visible(Component component) {
    if (component instanceof Container) {
      return Stream.concat(
          Stream.of(component),
          Arrays.stream(((Container) component).getComponents())
              .filter(Component::isVisible)
              .flatMap(CommunityCloudFailureViewTest::visible));
    }
    return Stream.of(component);
  }

  private static final class FailingStore
      implements CommunityWarningQueries, SubmitWarningDataAccessInterface {
    private final List<TriggerWarning> saved = new ArrayList<>();
    private boolean failReads;
    private boolean failWrites;
    private boolean failReadsAfterWrite;

    @Override
    public List<TriggerCategory> listCategories() {
      return List.of(TriggerCategory.OTHER);
    }

    @Override
    public Optional<TriggerCategory> findCategoryByName(String name) {
      return Optional.of(TriggerCategory.OTHER).filter(category -> category.getName().equals(name));
    }

    @Override
    public List<TriggerWarning> findWarningsByMediaId(String mediaId) {
      if (failReads) {
        throw new UncheckedIOException(new IOException("Synthetic unavailable cloud store"));
      }
      return List.copyOf(saved);
    }

    @Override
    public List<WarningComment> findCommentsByWarningId(String warningId) {
      return List.of();
    }

    @Override
    public void saveWarning(TriggerWarning warning) {
      if (failWrites) {
        throw new UncheckedIOException(new IOException("Synthetic rejected cloud write"));
      }
      saved.add(warning);
      failReads = failReadsAfterWrite;
    }
  }
}
