package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import use_case.community.CommunityWarningQueries;
import use_case.submit_warning.SubmitWarningInteractor;

/** Exercises the Community forms on the Swing event-dispatch thread. */
class CommunityWarningsViewTest {
  private final InMemoryWarningDataAccessObject store =
      new InMemoryWarningDataAccessObject(List.of(TriggerCategory.OTHER));

  /** Checks that invalid descriptions and unordered times stay visible for correction. */
  @ParameterizedTest
  @CsvSource({
    "0, 1, '', Description cannot be empty.",
    "0, 1, '   ', Description cannot be empty.",
    "10, 10, Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59.",
    "11, 10, Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59."
  })
  void invalidWarningInputsKeepTheFormVisibleWithoutSuccessNavigation(
      int start, int end, String description, String expectedError) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Alice");
          List<String> navigation = new ArrayList<>();
          view.setSuccessfulSubmissionAction(() -> navigation.add("submitted"));
          view.setCancelSubmissionAction(() -> navigation.add("cancelled"));
          view.openSubmitForm();
          combo(view, "Category").setSelectedItem(TriggerCategory.OTHER);
          combo(view, "Severity").setSelectedItem(SeverityThreshold.LOW);
          text(view, "Warning description").setText(description);
          spinner(view, "Start time seconds").setValue(start);
          spinner(view, "End time seconds").setValue(end);

          button(view, "Submit warning").doClick(0);

          find(view, JLabel.class, label -> expectedError.equals(label.getText()));
          assertEquals(description, text(view, "Warning description").getText());
          assertTrue(button(view, "Submit warning").isVisible());
          assertTrue(navigation.isEmpty());
          assertTrue(store.findWarningsByMediaId("film-a").isEmpty());
        });
  }

  /** Checks that only successful submission and explicit cancellation invoke movie navigation. */
  @Test
  void successfulWarningSubmissionAndCancelUseTheirOwnNavigationCallbacks() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Alice");
          List<String> navigation = new ArrayList<>();
          view.setSuccessfulSubmissionAction(() -> navigation.add("submitted"));
          view.setCancelSubmissionAction(() -> navigation.add("cancelled"));
          view.openSubmitForm();
          combo(view, "Category").setSelectedItem(TriggerCategory.OTHER);
          combo(view, "Severity").setSelectedItem(SeverityThreshold.LOW);
          text(view, "Warning description").setText("A scene to avoid.");
          spinner(view, "End time seconds").setValue(1);

          button(view, "Submit warning").doClick(0);

          assertEquals(List.of("submitted"), navigation);
          assertEquals(1, store.findWarningsByMediaId("film-a").size());
          view.openSubmitForm();
          button(view, "Cancel").doClick(0);
          assertEquals(List.of("submitted", "cancelled"), navigation);
          assertEquals(1, store.findWarningsByMediaId("film-a").size());
        });
  }

  @Test
  void guestsCanViewWarningsButCannotSubmitOrReview() throws Exception {
    TriggerCategory category = TriggerCategory.OTHER;
    store.saveWarning(
        new TriggerWarning(
            "first",
            "film-a",
            "Alice",
            category,
            10,
            15,
            "Flashes in the hallway",
            SeverityThreshold.HIGH));
    SwingUtilities.invokeAndWait(
        () -> {
          List<String> reviewed = new java.util.ArrayList<>();
          CommunityWarningsView guest =
              new CommunityWarningsView(
                  "film-a",
                  null,
                  store,
                  warningId -> java.util.OptionalInt.empty(),
                  (id, start, end, description, severity) -> reviewed.add(id));
          guest.openSubmitForm();
          find(
              guest,
              JLabel.class,
              label -> "Sign in to submit a trigger warning.".equals(label.getText()));
          button(guest, "View warning details").doClick(0);
          find(guest, JLabel.class, label -> "Sign in to submit a review.".equals(label.getText()));
          radio(guest, "Start time: Good").doClick(0);
          assertFalse(button(guest, "Submit review").isEnabled());
          button(guest, "Submit review").doClick(0);
          assertTrue(reviewed.isEmpty());
          assertEquals(1, store.findWarningsByMediaId("film-a").size());
        });
  }

  @Test
  void usersCanSubmitOtherWarningAndOpenDetails() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView author = open("film-a", "Alice");
          author.openSubmitForm();
          text(author, "Warning description").setText("A sequence of flashing lights.");
          combo(author, "Severity").setSelectedItem(SeverityThreshold.HIGH);
          combo(author, "Category").setSelectedItem(TriggerCategory.OTHER);
          assertFalse(
              visible(author)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .anyMatch(control -> "New category".equals(control.getText())));
          spinner(author, "End time seconds").setValue(10);
          button(author, "Submit warning").doClick(0);
          author.openSubmitForm();
          assertFalse(
              undoShortcut(text(author, "Warning description"), InputEvent.CTRL_DOWN_MASK)
                  .isEnabled());

          CommunityWarningsView reviewer = open("film-a", "Bob");
          TriggerWarning saved = (TriggerWarning) warnings(reviewer).getSelectedValue();
          assertEquals("film-a", saved.getMediaId());
          assertEquals(0, saved.getStartSeconds());
          assertEquals(10, saved.getEndSeconds());
          assertEquals("Alice", saved.getAuthorId());
          assertEquals("other", saved.getCategory().getName());
          assertEquals("Other", saved.getCategory().getDisplayName());
          assertEquals(SeverityThreshold.HIGH, saved.getSeverity());
          button(reviewer, "View warning details").doClick(0);
          find(reviewer, JLabel.class, label -> label.getText().contains("00:00:00 – 00:00:10"));
          assertEquals(
              "A sequence of flashing lights.",
              find(reviewer, JTextArea.class, area -> !area.isEditable()).getText());
          button(reviewer, "Back to warning").doClick(0);
          assertTrue(button(reviewer, "View warning details").isEnabled());

          CommunityWarningsView otherMovie = open("film-b", "Bob");
          assertEquals(0, warnings(otherMovie).getModel().getSize());
          assertFalse(button(otherMovie, "View warning details").isEnabled());
        });
  }

  @Test
  void anonymousWarningDisplaysAnonymousInDetails() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Alice");
          view.openSubmitForm();
          combo(view, "Category").setSelectedItem(TriggerCategory.OTHER);
          combo(view, "Severity").setSelectedItem(SeverityThreshold.LOW);
          text(view, "Warning description").setText("Anonymous example");
          spinner(view, "End time seconds").setValue(10);
          find(view, JCheckBox.class, item -> "Post anonymously".equals(item.getText())).doClick(0);
          button(view, "Submit warning").doClick(0);
          TriggerWarning saved = store.findWarningsByMediaId("film-a").get(0);
          assertEquals("Alice", saved.getAuthorId());
          assertEquals("Anonymous", saved.getAuthorName());
          button(view, "View warning details").doClick(0);
          find(view, JLabel.class, label -> label.getText().contains("Reported by Anonymous"));
        });
  }

  @Test
  void onlyOwnerCanConfirmDeletionOfAnAnonymousWarning() throws Exception {
    var deleted = new java.util.concurrent.atomic.AtomicBoolean();
    store.saveWarning(
        new TriggerWarning(
            "own-report",
            "film-a",
            "Alice",
            TriggerCategory.OTHER,
            0,
            10,
            "Example",
            SeverityThreshold.LOW,
            false,
            "Alice",
            true,
            null,
            null,
            null));
    CommunityWarningQueries queries =
        new CommunityWarningQueries() {
          public List<TriggerCategory> listCategories() {
            return store.listCategories();
          }

          public List<TriggerWarning> findWarningsByMediaId(String movieId) {
            return deleted.get() ? List.of() : store.findWarningsByMediaId(movieId);
          }

          public List<WarningComment> findCommentsByWarningId(String warningId) {
            return List.of();
          }
        };
    SwingUtilities.invokeAndWait(
        () -> {
          var reader = new CommunityWarningsView("film-a", "Bob", queries);
          reader.setDeleteActions(
              id -> false,
              id -> {
                throw new AssertionError("Non-owner attempted delete");
              });
          reader.openReviewForm("own-report");
          assertFalse(
              visible(reader)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .anyMatch(button -> "Delete warning".equals(button.getText())));

          var owner = new CommunityWarningsView("film-a", "Alice", queries);
          owner.setDeleteActions("own-report"::equals, id -> deleted.compareAndSet(false, true));
          owner.openReviewForm("own-report");
          var details = find(owner, WarningDetailsView.class, component -> true);
          details.confirmDelete(() -> false);
          assertFalse(deleted.get());
          details.confirmDelete(() -> true);
          assertTrue(deleted.get());
          assertEquals(0, warnings(owner).getModel().getSize());
          find(owner, JLabel.class, label -> "Warning deleted.".equals(label.getText()));
        });
  }

  @Test
  void failedDeletionLeavesWarningVisibleAndAllowsRetry() throws Exception {
    store.saveWarning(
        new TriggerWarning(
            "own-report",
            "film-a",
            "Alice",
            TriggerCategory.OTHER,
            0,
            10,
            "Keep this until confirmed by storage",
            SeverityThreshold.LOW));
    SwingUtilities.invokeAndWait(
        () -> {
          var attempts = new java.util.concurrent.atomic.AtomicInteger();
          var view = new CommunityWarningsView("film-a", "Alice", store);
          view.setDeleteActions(
              id -> true,
              id -> {
                if (attempts.getAndIncrement() == 0) {
                  throw new IllegalStateException("Temporary failure");
                }
                return false;
              });
          view.openReviewForm("own-report");
          var details = find(view, WarningDetailsView.class, component -> true);
          details.confirmDelete(() -> true);
          find(view, JLabel.class, label -> label.getText().contains("Could not delete"));
          assertTrue(button(view, "Delete warning").isEnabled());
          assertEquals(
              "Keep this until confirmed by storage",
              find(view, JTextArea.class, area -> !area.isEditable()).getText());

          details.confirmDelete(() -> true);
          find(
              view,
              JLabel.class,
              label -> label.getText().contains("no longer available to delete"));
          assertEquals(2, attempts.get());
          assertEquals(1, store.findWarningsByMediaId("film-a").size());
        });
  }

  @Test
  void corruptDraftCanBeReplacedAndRestored(@TempDir Path folder) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var drafts = new CommunityWarningsView.Drafts(folder);
          var original = new CommunityWarningsView("film-a", "Alice", store, drafts);
          original.openSubmitForm();
          text(original, "Warning description").setText("Initial draft");
          assertTrue(original.confirmLeaving(() -> 1));
          try (var files = Files.list(folder)) {
            Files.writeString(files.findFirst().orElseThrow(), "{ invalid draft");
          } catch (java.io.IOException error) {
            throw new AssertionError(error);
          }

          var replacement = new CommunityWarningsView("film-a", "Alice", store, drafts);
          replacement.openSubmitForm(
              () -> {
                throw new AssertionError("Invalid draft offered");
              });
          find(replacement, JLabel.class, label -> label.getText().contains("Could not read"));
          text(replacement, "Warning description").setText("Replacement draft");
          assertTrue(replacement.confirmLeaving(() -> 1));

          var reopened = new CommunityWarningsView("film-a", "Alice", store, drafts);
          reopened.openSubmitForm(() -> 0);
          assertEquals("Replacement draft", text(reopened, "Warning description").getText());
        });
  }

  @Test
  void cancellingDiscardsTheWarningDraft() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Alice");
          button(view, "Add warning").doClick(0);
          text(view, "Warning description").setText("A flashing scene.");
          button(view, "Cancel").doClick(0);
          assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

          button(view, "Add warning").doClick(0);
          assertEquals("", text(view, "Warning description").getText());
          assertFalse(
              undoShortcut(text(view, "Warning description"), InputEvent.CTRL_DOWN_MASK)
                  .isEnabled());
        });
  }

  @Test
  void cancellingRestoredDraftCanKeepOrDeleteSavedVersion(@TempDir Path folder) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var drafts = new CommunityWarningsView.Drafts(folder);
          var initial = new CommunityWarningsView("film-a", "Alice", store, drafts);
          initial.openSubmitForm();
          text(initial, "Warning description").setText("Saved text");
          assertTrue(initial.confirmLeaving(() -> 1));

          var reopened = new CommunityWarningsView("film-a", "Alice", store, drafts);
          reopened.openSubmitForm(() -> 0);
          text(reopened, "Warning description").setText("Unsaved changes");
          reopened.cancelWarning(() -> 0);
          assertEquals("Unsaved changes", text(reopened, "Warning description").getText());

          reopened.cancelWarning(() -> 1);
          reopened.openSubmitForm(() -> 0);
          assertEquals("Saved text", text(reopened, "Warning description").getText());

          reopened.cancelWarning(() -> 2);
          reopened.openSubmitForm(
              () -> {
                throw new AssertionError("Deleted draft reappeared");
              });
          assertEquals("", text(reopened, "Warning description").getText());
        });
  }

  @Test
  void restoresDescriptionEditsThroughKeyboardShortcuts() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Alice");
          view.openSubmitForm();
          JTextComponent description = text(view, "Warning description");
          assertFalse(
              visible(view)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .anyMatch(button -> "Undo".equals(button.getText())));
          var ctrlUndo = undoShortcut(description, InputEvent.CTRL_DOWN_MASK);
          final var commandUndo = undoShortcut(description, InputEvent.META_DOWN_MASK);
          assertFalse(ctrlUndo.isEnabled());
          final ActionEvent undo =
              new ActionEvent(description, ActionEvent.ACTION_PERFORMED, "undo");

          combo(view, "Severity").setSelectedItem(SeverityThreshold.HIGH);
          description.setText("Flashing lights");
          description.setCaretPosition(description.getDocument().getLength());
          description.replaceSelection(" in the hallway");
          description.selectAll();
          description.replaceSelection("A dark room");

          ctrlUndo.actionPerformed(undo);
          assertEquals("Flashing lights in the hallway", description.getText());

          commandUndo.actionPerformed(undo);
          assertEquals("Flashing lights", description.getText());
          assertEquals(SeverityThreshold.HIGH, combo(view, "Severity").getSelectedItem());

          ctrlUndo.actionPerformed(undo);
          assertEquals("", description.getText());
          assertFalse(ctrlUndo.isEnabled());
        });
  }

  @Test
  void rejectedSubmissionKeepsTheDescriptionAndUndoHistory() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Alice");
          view.openSubmitForm();
          combo(view, "Category").setSelectedItem(TriggerCategory.OTHER);
          combo(view, "Severity").setSelectedItem(SeverityThreshold.HIGH);
          JTextComponent description = text(view, "Warning description");
          description.setText("Original text");
          description.setText("Edited text");

          button(view, "Submit warning").doClick(0);
          assertTrue(store.findWarningsByMediaId("film-a").isEmpty());
          assertEquals("Edited text", description.getText());
          undoShortcut(description, InputEvent.CTRL_DOWN_MASK)
              .actionPerformed(new ActionEvent(description, ActionEvent.ACTION_PERFORMED, "undo"));
          assertEquals("Original text", description.getText());

          spinner(view, "End time seconds").setValue(1);
          button(view, "Submit warning").doClick(0);
          assertEquals(
              "Original text", store.findWarningsByMediaId("film-a").get(0).getDescription());
        });
  }

  @Test
  void savedDraftSurvivesRestartOnlyForTheSameUserAndMovie(@TempDir Path folder) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView.Drafts drafts = new CommunityWarningsView.Drafts(folder);
          CommunityWarningsView draftView =
              new CommunityWarningsView("film-a", "Alice", store, drafts);
          draftView.openSubmitForm();
          combo(draftView, "Category").setSelectedItem(TriggerCategory.OTHER);
          combo(draftView, "Severity").setSelectedItem(SeverityThreshold.HIGH);
          text(draftView, "Warning description").setText("A flashing scene");
          var seconds = (JSpinner.NumberEditor) spinner(draftView, "End time seconds").getEditor();
          seconds.getTextField().setText("12");

          assertFalse(draftView.confirmLeaving(() -> 0));
          assertEquals("A flashing scene", text(draftView, "Warning description").getText());
          assertTrue(draftView.confirmLeaving(() -> 1));
          assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

          CommunityWarningsView.Drafts afterRestart = new CommunityWarningsView.Drafts(folder);
          CommunityWarningsView otherUser =
              new CommunityWarningsView("film-a", "Bob", store, afterRestart);
          otherUser.openSubmitForm(
              () -> {
                throw new AssertionError("Draft leaked to another user");
              });
          assertEquals("", text(otherUser, "Warning description").getText());

          CommunityWarningsView otherMovie =
              new CommunityWarningsView("film-b", "Alice", store, afterRestart);
          otherMovie.openSubmitForm(
              () -> {
                throw new AssertionError("Draft leaked to another movie");
              });
          assertEquals("", text(otherMovie, "Warning description").getText());

          CommunityWarningsView restored =
              new CommunityWarningsView("film-a", "Alice", store, afterRestart);
          restored.setSubmitWarning(new SubmitWarningInteractor(store, restored));
          restored.openSubmitForm(() -> 0);
          assertEquals("A flashing scene", text(restored, "Warning description").getText());
          assertEquals(TriggerCategory.OTHER, combo(restored, "Category").getSelectedItem());
          assertEquals(SeverityThreshold.HIGH, combo(restored, "Severity").getSelectedItem());
          var restoredSeconds =
              (JSpinner.NumberEditor) spinner(restored, "End time seconds").getEditor();
          assertEquals("12", restoredSeconds.getTextField().getText());
          button(restored, "Submit warning").doClick(0);
          assertEquals(12, store.findWarningsByMediaId("film-a").get(0).getEndSeconds());
          CommunityWarningsView reopened =
              new CommunityWarningsView(
                  "film-a", "Alice", store, new CommunityWarningsView.Drafts(folder));
          reopened.openSubmitForm(
              () -> {
                throw new AssertionError("Submitted draft reappeared");
              });
          assertEquals("", text(reopened, "Warning description").getText());
        });
  }

  @Test
  void failedDraftSaveKeepsTheFormOpen(@TempDir Path folder) throws Exception {
    Path nonDirectory = Files.createFile(folder.resolve("blocked"));
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view =
              new CommunityWarningsView(
                  "film-a", "Alice", store, new CommunityWarningsView.Drafts(nonDirectory));
          view.openSubmitForm();
          text(view, "Warning description").setText("Keep these edits");
          assertFalse(view.confirmLeaving(() -> 1));
          assertEquals("Keep these edits", text(view, "Warning description").getText());
          find(
              view,
              JLabel.class,
              label -> label.getText().contains("Could not save the warning draft"));
        });
  }

  @Test
  void discardingUnsavedChangesKeepsPreviousDraftAndSpoilerFlag() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView.Drafts drafts = new CommunityWarningsView.Drafts();
          CommunityWarningsView view = new CommunityWarningsView("film-a", "Alice", store, drafts);
          view.openSubmitForm();
          text(view, "Warning description").setText("Saved ending");
          find(
                  view,
                  javax.swing.JCheckBox.class,
                  checkbox -> checkbox.getText().equals("Contains spoilers"))
              .setSelected(true);
          assertTrue(view.confirmLeaving(() -> 1));

          text(view, "Warning description").setText("Unsaved edit");
          assertTrue(view.confirmLeaving(() -> 2));

          CommunityWarningsView reopened =
              new CommunityWarningsView("film-a", "Alice", store, drafts);
          reopened.openSubmitForm(() -> 0);
          assertEquals("Saved ending", text(reopened, "Warning description").getText());
          assertTrue(
              find(
                      reopened,
                      javax.swing.JCheckBox.class,
                      checkbox -> checkbox.getText().equals("Contains spoilers"))
                  .isSelected());
        });
  }

  @Test
  void savedWarningStillShowsSuccessIfRefreshingListFails() throws Exception {
    CommunityWarningQueries queries =
        new CommunityWarningQueries() {
          @Override
          public List<TriggerCategory> listCategories() {
            return store.listCategories();
          }

          @Override
          public List<TriggerWarning> findWarningsByMediaId(String movieId) {
            if (!store.findWarningsByMediaId(movieId).isEmpty()) {
              throw new IllegalStateException("Storage read unavailable");
            }
            return List.of();
          }

          @Override
          public List<WarningComment> findCommentsByWarningId(String warningId) {
            return store.findCommentsByWarningId(warningId);
          }
        };
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = new CommunityWarningsView("film-a", "Alice", queries);
          view.setSubmitWarning(new SubmitWarningInteractor(store, view));
          view.openSubmitForm();
          combo(view, "Category").setSelectedItem(TriggerCategory.OTHER);
          combo(view, "Severity").setSelectedItem(SeverityThreshold.HIGH);
          text(view, "Warning description").setText("Saved warning");
          spinner(view, "End time seconds").setValue(1);

          button(view, "Submit warning").doClick(0);

          assertEquals(1, store.findWarningsByMediaId("film-a").size());
          find(
              view,
              JLabel.class,
              label ->
                  label
                      .getText()
                      .contains("Warning submitted, but the list could not be refreshed."));
          assertTrue(
              visible(view)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .noneMatch(button -> button.getText().equals("Submit warning")));
        });
  }

  @Test
  void restoredDraftKeepsAnonymityWhenOriginalCategoryIsMissing(@TempDir Path folder)
      throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var removed = TriggerCategory.community("Removed", "Temporary category");
          var previous = new InMemoryWarningDataAccessObject(List.of(removed));
          var original =
              new CommunityWarningsView(
                  "film-a", "Alice", previous, new CommunityWarningsView.Drafts(folder));
          original.openSubmitForm();
          combo(original, "Category").setSelectedItem(removed);
          text(original, "Warning description").setText("Draft stays here");
          find(original, JCheckBox.class, item -> "Post anonymously".equals(item.getText()))
              .setSelected(true);
          assertTrue(original.confirmLeaving(() -> 1));

          var reopened =
              new CommunityWarningsView(
                  "film-a", "Alice", store, new CommunityWarningsView.Drafts(folder));
          reopened.openSubmitForm(() -> 0);
          assertEquals("Draft stays here", text(reopened, "Warning description").getText());
          assertEquals(null, combo(reopened, "Category").getSelectedItem());
          assertTrue(
              find(reopened, JCheckBox.class, item -> "Post anonymously".equals(item.getText()))
                  .isSelected());
          find(
              reopened,
              JLabel.class,
              label -> label.getText().contains("original category is unavailable"));
        });
  }

  @Test
  void successfulWriteWithDelayedReadDoesNotInviteDuplicateSubmission() throws Exception {
    var queries = new InMemoryWarningDataAccessObject(List.of(TriggerCategory.OTHER));
    SwingUtilities.invokeAndWait(
        () -> {
          var view = new CommunityWarningsView("film-a", "Alice", queries);
          view.setSubmitWarning(new SubmitWarningInteractor(store, view));
          view.openSubmitForm();
          combo(view, "Category").setSelectedItem(TriggerCategory.OTHER);
          combo(view, "Severity").setSelectedItem(SeverityThreshold.HIGH);
          text(view, "Warning description").setText("Saved even while the read is stale");
          spinner(view, "End time seconds").setValue(1);
          button(view, "Submit warning").doClick(0);
          assertEquals(1, store.findWarningsByMediaId("film-a").size());
          find(view, JLabel.class, label -> label.getText().contains("Warning submitted, but"));
          assertFalse(
              visible(view)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .anyMatch(button -> "Submit warning".equals(button.getText())));
        });
  }

  @Test
  void failedReviewAndLikeCanBeRetriedWithoutLosingSelection() throws Exception {
    store.saveWarning(
        new TriggerWarning(
            "first",
            "film-a",
            "Alice",
            TriggerCategory.OTHER,
            0,
            10,
            "Saved warning",
            SeverityThreshold.LOW));
    SwingUtilities.invokeAndWait(
        () -> {
          var reviewAttempts = new java.util.concurrent.atomic.AtomicInteger();
          var likeAttempts = new java.util.concurrent.atomic.AtomicInteger();
          var view =
              new CommunityWarningsView(
                  "film-a",
                  "Bob",
                  store,
                  null,
                  (id, start, end, description, severity) -> {
                    assertEquals(CommunityWarningsView.AccuracyReview.INACCURATE, severity);
                    if (reviewAttempts.getAndIncrement() == 0) {
                      throw new IllegalStateException("Temporary failure");
                    }
                  });
          view.setLikeAction(
              id -> {
                if (likeAttempts.getAndIncrement() == 0) {
                  throw new IllegalStateException("Temporary failure");
                }
                return true;
              });
          view.openReviewForm("first");
          radio(view, "Severity: Inaccurate").doClick(0);
          button(view, "Submit review").doClick(0);
          find(view, JLabel.class, label -> label.getText().contains("Could not save your review"));
          assertTrue(radio(view, "Severity: Inaccurate").isSelected());
          button(view, "Submit review").doClick(0);
          find(view, JLabel.class, label -> label.getText().contains("Review submitted"));
          JButton like = button(view, "Like warning");
          like.doClick(0);
          assertTrue(like.isEnabled());
          like.doClick(0);
          assertFalse(like.isEnabled());
          assertEquals(2, reviewAttempts.get());
          assertEquals(2, likeAttempts.get());
        });
  }

  @Test
  void emptyAndDiscardedDraftsDoNotPromptForRestoration() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView.Drafts drafts = new CommunityWarningsView.Drafts();
          CommunityWarningsView view = new CommunityWarningsView("film-a", "Alice", store, drafts);
          view.openSubmitForm();
          assertTrue(
              view.confirmLeaving(
                  () -> {
                    throw new AssertionError("Empty draft prompted");
                  }));
          text(view, "Warning description").setText("Discard this draft");
          assertTrue(view.confirmLeaving(() -> 2));

          CommunityWarningsView reopened =
              new CommunityWarningsView("film-a", "Alice", store, drafts);
          reopened.openSubmitForm(
              () -> {
                throw new AssertionError("Discarded draft reappeared");
              });
          assertEquals("", text(reopened, "Warning description").getText());
        });
  }

  @Test
  void directReviewTargetsTheRequestedWarningOnThisMovie() throws Exception {
    TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
    store.saveWarning(
        new TriggerWarning(
            "first", "film-a", "Alice", category, 10, 15, "First scene", SeverityThreshold.LOW));
    store.saveWarning(
        new TriggerWarning(
            "second", "film-a", "Alice", category, 20, 25, "Second scene", SeverityThreshold.HIGH));
    store.saveWarning(
        new TriggerWarning(
            "foreign",
            "film-b",
            "Alice",
            category,
            20,
            25,
            "Different movie",
            SeverityThreshold.HIGH));
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Bob");
          view.openReviewForm("foreign");
          assertFalse(button(view, "View warning details").isEnabled());
          view.openReviewForm("second");
          find(view, JLabel.class, label -> label.getText().contains("00:00:20 – 00:00:25"));
          assertEquals(
              "Second scene", find(view, JTextArea.class, area -> !area.isEditable()).getText());
        });
  }

  @Test
  void spoilerStaysHiddenInPreviewAndUntilRevealedOnEachVisit() throws Exception {
    store.saveWarning(
        new TriggerWarning(
            "spoiler",
            "film-a",
            "Alice",
            TriggerCategory.OTHER,
            10,
            15,
            "Plot twist",
            SeverityThreshold.HIGH,
            true));
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Bob");
          assertFalse(
              visible(view)
                  .filter(JTextArea.class::isInstance)
                  .map(JTextArea.class::cast)
                  .anyMatch(area -> area.getText().contains("Plot twist")));

          view.openReviewForm("spoiler");
          button(view, "Reveal spoiler").doClick();
          assertEquals(
              "Plot twist", find(view, JTextArea.class, area -> !area.isEditable()).getText());

          view.openReviewForm("spoiler");
          button(view, "Reveal spoiler");
          assertFalse(
              visible(view)
                  .filter(JTextArea.class::isInstance)
                  .map(JTextArea.class::cast)
                  .anyMatch(area -> area.getText().contains("Plot twist")));
        });
  }

  @Test
  void detailsOfferAccuracyReviewWithoutCommunityComments() throws Exception {
    TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
    store.saveWarning(
        new TriggerWarning(
            "first", "film-a", "Alice", category, 10, 15, "First scene", SeverityThreshold.HIGH));
    SwingUtilities.invokeAndWait(
        () -> {
          store.addCommentIfWarningExists(new WarningComment("first", "Alice", "Existing comment"));

          List<String> submitted = new ArrayList<>();
          CommunityWarningsView view =
              new CommunityWarningsView(
                  "film-a",
                  "Bob",
                  store,
                  id -> OptionalInt.of(87),
                  (id, start, end, description, severity) ->
                      submitted.add(
                          id + "/" + start + "/" + end + "/" + description + "/" + severity));
          assertFalse(
              find(view, JTextArea.class, area -> !area.isEditable())
                  .getText()
                  .contains("Existing comment"));
          button(view, "View warning details").doClick(0);
          find(
              view,
              JLabel.class,
              label -> "Community confidence score: 87%".equals(label.getText()));
          assertEquals(
              "First scene", find(view, JTextArea.class, area -> !area.isEditable()).getText());
          assertFalse(
              visible(view)
                  .filter(JButton.class::isInstance)
                  .map(JButton.class::cast)
                  .anyMatch(button -> "Post comment".equals(button.getText())));
          assertFalse(
              visible(view)
                  .filter(JLabel.class::isInstance)
                  .map(JLabel.class::cast)
                  .anyMatch(label -> "Community comments".equals(label.getText())));
          assertEquals(1, visible(view).filter(JTextArea.class::isInstance).count());
          assertFalse(button(view, "Submit review").isEnabled());
          radio(view, "Start time: Good").doClick(0);
          button(view, "Submit review").doClick(0);
          radio(view, "Start time: Too early").doClick(0);
          radio(view, "End time: Too late").doClick(0);
          radio(view, "Description: Inaccurate").doClick(0);
          radio(view, "Severity: Accurate").doClick(0);
          assertFalse(radio(view, "Start time: Good").isSelected());
          assertTrue(radio(view, "Start time: Too early").isSelected());
          assertTrue(radio(view, "End time: Too late").isSelected());
          assertTrue(radio(view, "Description: Inaccurate").isSelected());
          assertTrue(radio(view, "Severity: Accurate").isSelected());
          button(view, "Submit review").doClick(0);
          find(
              view,
              JLabel.class,
              label -> "Review submitted. Severity: Accurate".equals(label.getText()));
          button(view, "Cancel review").doClick(0);

          assertFalse(
              visible(view)
                  .filter(JRadioButton.class::isInstance)
                  .map(JRadioButton.class::cast)
                  .anyMatch(JRadioButton::isSelected));
          assertFalse(button(view, "Submit review").isEnabled());
          assertEquals(
              List.of("first/GOOD/null/null/null", "first/TOO_EARLY/TOO_LATE/INACCURATE/ACCURATE"),
              submitted);
          assertEquals(1, store.findCommentsByWarningId("first").size());

          CommunityWarningsView unconnected = open("film-a", "Alice");
          unconnected.openReviewForm("first");
          find(
              unconnected,
              JLabel.class,
              label -> "Community confidence score: Unavailable".equals(label.getText()));
          radio(unconnected, "Description: Accurate").doClick(0);
          assertFalse(button(unconnected, "Submit review").isEnabled());
        });
  }

  @Test
  void warningFormAcceptsClockTimesAndDisplaysThemInDetails() throws Exception {
    store.addCategoryIfAbsent(TriggerCategory.community("Flashes", "Flashing lights"));
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView view = open("film-a", "Alice");
          button(view, "Add warning").doClick(0);
          combo(view, "Category").setSelectedIndex(0);
          combo(view, "Severity").setSelectedItem(SeverityThreshold.HIGH);
          text(view, "Warning description").setText("Flashes near the end.");
          JSpinner startHours = spinner(view, "Start time hours");
          assertTrue(startHours.isEnabled());
          startHours.setValue(1);
          spinner(view, "Start time minutes").setValue(2);
          spinner(view, "Start time seconds").setValue(11);
          spinner(view, "End time hours").setValue(1);
          spinner(view, "End time minutes").setValue(2);
          spinner(view, "End time seconds").setValue(10);
          button(view, "Submit warning").doClick(0);
          assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

          var editor = (JSpinner.NumberEditor) spinner(view, "Start time seconds").getEditor();
          editor.getTextField().setText("10");
          button(view, "Submit warning").doClick(0);
          assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

          editor.getTextField().setText("60");
          button(view, "Submit warning").doClick(0);
          assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

          editor.getTextField().setText("3");
          button(view, "Submit warning").doClick(0);
          TriggerWarning saved = store.findWarningsByMediaId("film-a").get(0);
          assertEquals(3723, saved.getStartSeconds());
          assertEquals(3730, saved.getEndSeconds());
          button(view, "View warning details").doClick(0);
          find(view, JLabel.class, label -> label.getText().contains("01:02:03 – 01:02:10"));
        });
  }

  @Test
  void previousWarningsFromDifferentAuthorsRemainVisible() throws Exception {
    TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
    store.addCategoryIfAbsent(category);
    store.saveWarning(
        new TriggerWarning(
            "first",
            "film-a",
            "Alice",
            category,
            null,
            null,
            "First warning",
            SeverityThreshold.HIGH));
    SwingUtilities.invokeAndWait(
        () -> {
          CommunityWarningsView bob = open("film-a", "Bob");
          button(bob, "Add warning").doClick(0);
          combo(bob, "Category").setSelectedIndex(0);
          combo(bob, "Severity").setSelectedItem(SeverityThreshold.LOW);
          text(bob, "Warning description").setText("Second warning");
          spinner(bob, "End time seconds").setValue(10);
          button(bob, "Submit warning").doClick(0);

          JList<?> entries = warnings(bob);
          assertEquals(2, entries.getModel().getSize());
          assertEquals("Bob", ((TriggerWarning) entries.getSelectedValue()).getAuthorId());
          entries.setSelectedIndex(0);
          assertEquals("Alice", ((TriggerWarning) entries.getSelectedValue()).getAuthorId());
          button(bob, "View warning details").doClick(0);
          assertEquals(
              "First warning", find(bob, JTextArea.class, area -> !area.isEditable()).getText());
          button(bob, "Back to warning").doClick(0);
          assertEquals(2, warnings(bob).getModel().getSize());
          warnings(bob).setSelectedIndex(1);
          button(bob, "View warning details").doClick(0);
          assertEquals(
              "Second warning", find(bob, JTextArea.class, area -> !area.isEditable()).getText());
        });
  }

  private static JList<?> warnings(Container root) {
    return (JList<?>) field(root, "Submitted warnings");
  }

  private static JRadioButton radio(Container root, String name) {
    return find(
        root,
        JRadioButton.class,
        option -> name.equals(option.getAccessibleContext().getAccessibleName()));
  }

  private CommunityWarningsView open(String movieId, String authorId) {
    CommunityWarningsView view = new CommunityWarningsView(movieId, authorId, store);
    view.setSubmitWarning(new SubmitWarningInteractor(store, view));
    return view;
  }

  private static JSpinner spinner(Container root, String label) {
    return find(
        root,
        JSpinner.class,
        control -> label.equals(control.getAccessibleContext().getAccessibleName()));
  }

  private static JButton button(Container root, String caption) {
    return find(root, JButton.class, component -> caption.equals(component.getText()));
  }

  private static javax.swing.Action undoShortcut(JTextComponent editor, int modifier) {
    KeyStroke key = KeyStroke.getKeyStroke(KeyEvent.VK_Z, modifier);
    return editor.getActionMap().get(editor.getInputMap().get(key));
  }

  private static Component field(Container root, String caption) {
    return find(root, JLabel.class, label -> caption.equals(label.getText())).getLabelFor();
  }

  private static JTextComponent text(Container root, String caption) {
    return (JTextComponent) field(root, caption);
  }

  private static JComboBox<?> combo(Container root, String caption) {
    return (JComboBox<?>) field(root, caption);
  }

  private static <T extends Component> T find(Container root, Class<T> type, Predicate<T> matches) {
    return visible(root)
        .filter(type::isInstance)
        .map(type::cast)
        .filter(matches)
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing visible " + type.getSimpleName()));
  }

  private static Stream<Component> visible(Component component) {
    if (component instanceof Container) {
      Stream<Component> children =
          Arrays.stream(((Container) component).getComponents())
              .filter(Component::isVisible)
              .flatMap(CommunityWarningsViewTest::visible);
      return Stream.concat(Stream.of(component), children);
    }
    return Stream.of(component);
  }
}
