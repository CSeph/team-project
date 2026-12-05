package view;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import use_case.submit_warning.SubmitWarningInteractor;

import javax.swing.JButton;
import javax.swing.KeyStroke;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommunityWarningsViewTest {
    private final InMemoryWarningDataAccessObject store = new InMemoryWarningDataAccessObject(List.of(TriggerCategory.OTHER));

    @Test
    void guestCommunityScreenDoesNotShowIndividualReportsOrReviewActions() throws Exception {
        TriggerCategory category = TriggerCategory.OTHER;
        store.saveWarning(new TriggerWarning("first", "film-a", "Alice", category,
                10, 15, "Flashes in the hallway", SeverityThreshold.HIGH));
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView guest = new CommunityWarningsView("film-a", null, store,
                    warningId -> java.util.OptionalInt.empty(), null);
            guest.openSubmitForm();
            find(guest, JLabel.class, label -> "Sign in to submit a trigger warning.".equals(label.getText()));
            assertFalse(visible(guest).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .anyMatch(control -> control.getText().contains("Review")));
            assertFalse(visible(guest).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> label.getText().contains("Flashes in the hallway")));
            assertEquals(1, store.findWarningsByMediaId("film-a").size());
        });
    }

    @Test
    void usersCanSubmitWarningsButCommunityScreenDoesNotRevealReports() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView author = open("film-a", "Alice");
            author.openSubmitForm();
            text(author, "Warning description").setText("A sequence of flashing lights.");
            combo(author, "Severity").setSelectedItem(SeverityThreshold.HIGH);
            combo(author, "Category").setSelectedItem(TriggerCategory.OTHER);
            assertFalse(visible(author).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .anyMatch(control -> "New category".equals(control.getText())));
            spinner(author, "End time seconds").setValue(10);
            button(author, "Submit warning").doClick(0);
            author.openSubmitForm();
            assertFalse(button(author, "Undo").isEnabled());

            CommunityWarningsView reviewer = open("film-a", "Bob");
            TriggerWarning saved = store.findWarningsByMediaId("film-a").get(0);
            assertEquals("film-a", saved.getMediaId());
            assertEquals(0, saved.getStartSeconds());
            assertEquals(10, saved.getEndSeconds());
            assertEquals("Alice", saved.getAuthorId());
            assertEquals("other", saved.getCategory().getName());
            assertEquals("Other", saved.getCategory().getDisplayName());
            assertEquals(SeverityThreshold.HIGH, saved.getSeverity());
            CommunityWarningsView otherMovie = open("film-b", "Bob");
            assertFalse(visible(reviewer).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> label.getText().contains("Alice")));
            assertFalse(visible(otherMovie).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .anyMatch(control -> control.getText().contains("Review")));
        });
    }

    @Test
    void cancellingDiscardsTheWarningDraft() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView view = open("film-a", "Alice");
            button(view, "Add warning").doClick(0);
            text(view, "Warning description").setText("A flashing scene.");
            button(view, "Cancel").doClick(0);
            assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

            button(view, "Add warning").doClick(0);
            assertEquals("", text(view, "Warning description").getText());
            assertFalse(button(view, "Undo").isEnabled());
        });
    }

    @Test
    void cancellingRestoredDraftCanKeepOrDeleteSavedVersion(@TempDir Path folder) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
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
            reopened.openSubmitForm(() -> { throw new AssertionError("Deleted draft reappeared"); });
            assertEquals("", text(reopened, "Warning description").getText());
        });
    }

    @Test
    void restoresDescriptionEditsThroughButtonAndShortcut() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView view = open("film-a", "Alice");
            view.openSubmitForm();
            JTextComponent description = text(view, "Warning description");
            JButton undo = button(view, "Undo");
            assertFalse(undo.isEnabled());

            combo(view, "Severity").setSelectedItem(SeverityThreshold.HIGH);
            description.setText("Flashing lights");
            description.setCaretPosition(description.getDocument().getLength());
            description.replaceSelection(" in the hallway");
            description.selectAll();
            description.replaceSelection("A dark room");

            undo.doClick(0);
            assertEquals("Flashing lights in the hallway", description.getText());

            KeyStroke ctrlZ = KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK);
            KeyStroke commandZ = KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK);
            Object binding = description.getInputMap().get(ctrlZ);
            assertEquals(binding, description.getInputMap().get(commandZ));
            description.getActionMap().get(binding)
                    .actionPerformed(new ActionEvent(description, ActionEvent.ACTION_PERFORMED, "undo"));
            assertEquals("Flashing lights", description.getText());
            assertEquals(SeverityThreshold.HIGH, combo(view, "Severity").getSelectedItem());

            undo.doClick(0);
            assertEquals("", description.getText());
            assertFalse(undo.isEnabled());
        });
    }

    @Test
    void rejectedSubmissionKeepsTheDescriptionAndUndoHistory() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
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
            button(view, "Undo").doClick(0);
            assertEquals("Original text", description.getText());

            spinner(view, "End time seconds").setValue(1);
            button(view, "Submit warning").doClick(0);
            assertEquals("Original text", store.findWarningsByMediaId("film-a").get(0).getDescription());
        });
    }

    @Test
    void savedDraftSurvivesRestartOnlyForTheSameUserAndMovie(@TempDir Path folder) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView.Drafts drafts = new CommunityWarningsView.Drafts(folder);
            CommunityWarningsView draftView = new CommunityWarningsView("film-a", "Alice", store, drafts);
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
            CommunityWarningsView otherUser = new CommunityWarningsView("film-a", "Bob", store, afterRestart);
            otherUser.openSubmitForm(() -> { throw new AssertionError("Draft leaked to another user"); });
            assertEquals("", text(otherUser, "Warning description").getText());

            CommunityWarningsView otherMovie = new CommunityWarningsView("film-b", "Alice", store, afterRestart);
            otherMovie.openSubmitForm(() -> { throw new AssertionError("Draft leaked to another movie"); });
            assertEquals("", text(otherMovie, "Warning description").getText());

            CommunityWarningsView restored = new CommunityWarningsView("film-a", "Alice", store, afterRestart);
            restored.setSubmitWarning(new SubmitWarningInteractor(store, restored));
            restored.openSubmitForm(() -> 0);
            assertEquals("A flashing scene", text(restored, "Warning description").getText());
            assertEquals(TriggerCategory.OTHER, combo(restored, "Category").getSelectedItem());
            assertEquals(SeverityThreshold.HIGH, combo(restored, "Severity").getSelectedItem());
            var restoredSeconds = (JSpinner.NumberEditor) spinner(restored, "End time seconds").getEditor();
            assertEquals("12", restoredSeconds.getTextField().getText());
            button(restored, "Submit warning").doClick(0);
            assertEquals(12, store.findWarningsByMediaId("film-a").get(0).getEndSeconds());
            CommunityWarningsView reopened = new CommunityWarningsView("film-a", "Alice", store,
                    new CommunityWarningsView.Drafts(folder));
            reopened.openSubmitForm(() -> { throw new AssertionError("Submitted draft reappeared"); });
            assertEquals("", text(reopened, "Warning description").getText());
        });
    }

    @Test
    void failedDraftSaveKeepsTheFormOpen(@TempDir Path folder) throws Exception {
        Path notADirectory = Files.createFile(folder.resolve("blocked"));
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView view = new CommunityWarningsView("film-a", "Alice", store,
                    new CommunityWarningsView.Drafts(notADirectory));
            view.openSubmitForm();
            text(view, "Warning description").setText("Keep these edits");
            assertFalse(view.confirmLeaving(() -> 1));
            assertEquals("Keep these edits", text(view, "Warning description").getText());
            find(view, JLabel.class, label -> label.getText().contains("Could not save the warning draft"));
        });
    }

    @Test
    void emptyAndDiscardedDraftsDoNotPromptForRestoration() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView.Drafts drafts = new CommunityWarningsView.Drafts();
            CommunityWarningsView view = new CommunityWarningsView("film-a", "Alice", store, drafts);
            view.openSubmitForm();
            assertTrue(view.confirmLeaving(() -> { throw new AssertionError("Empty draft prompted"); }));
            text(view, "Warning description").setText("Discard this draft");
            assertTrue(view.confirmLeaving(() -> 2));

            CommunityWarningsView reopened = new CommunityWarningsView("film-a", "Alice", store, drafts);
            reopened.openSubmitForm(() -> { throw new AssertionError("Discarded draft reappeared"); });
            assertEquals("", text(reopened, "Warning description").getText());
        });
    }

    @Test
    void communityScreenDoesNotOfferDirectReviewOfIndividualReports() throws Exception {
        TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
        store.saveWarning(new TriggerWarning("first", "film-a", "Alice", category,
                10, 15, "First scene", SeverityThreshold.LOW));
        store.saveWarning(new TriggerWarning("second", "film-a", "Alice", category,
                20, 25, "Second scene", SeverityThreshold.HIGH));
        store.saveWarning(new TriggerWarning("foreign", "film-b", "Alice", category,
                20, 25, "Different movie", SeverityThreshold.HIGH));
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView view = open("film-a", "Bob");
            assertFalse(visible(view).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .anyMatch(control -> control.getText().contains("Review")));
            assertFalse(visible(view).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> label.getText().contains("Second scene")));
        });
    }

    @Test
    void communityScreenKeepsReportsAndReviewsOutOfView() throws Exception {
        TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
        store.saveWarning(new TriggerWarning("first", "film-a", "Alice", category,
                10, 15, "First scene", SeverityThreshold.HIGH));
        SwingUtilities.invokeAndWait(() -> {
            store.addCommentIfWarningExists(new WarningComment("first", "Alice", "Existing comment"));

            CommunityWarningsView view = new CommunityWarningsView("film-a", "Bob", store,
                    id -> OptionalInt.of(87), null);
            assertFalse(visible(view).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> label.getText().contains("First scene")));
            assertFalse(visible(view).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .anyMatch(button -> "Review this report".equals(button.getText())));
            assertFalse(visible(view).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> "Community comments".equals(label.getText())));
            assertEquals(1, store.findCommentsByWarningId("first").size());

            CommunityWarningsView unconnected = open("film-a", "Alice");
            assertFalse(visible(unconnected).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .anyMatch(button -> button.getText().contains("Review")));
        });
    }

    @Test
    void warningFormAcceptsClockTimesAndDisplaysThemInDetails() throws Exception {
        store.addCategoryIfAbsent(TriggerCategory.community("Flashes", "Flashing lights"));
        SwingUtilities.invokeAndWait(() -> {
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
            assertFalse(visible(view).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> label.getText().contains("01:02:03 – 01:02:10")));
        });
    }

    @Test
    void previousWarningsFromDifferentAuthorsStayHiddenOnCommunityScreen() throws Exception {
        TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
        store.addCategoryIfAbsent(category);
        store.saveWarning(new TriggerWarning("first", "film-a", "Alice", category, null, null,
                "First warning", SeverityThreshold.HIGH));
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView bob = open("film-a", "Bob");
            button(bob, "Add warning").doClick(0);
            combo(bob, "Category").setSelectedIndex(0);
            combo(bob, "Severity").setSelectedItem(SeverityThreshold.LOW);
            text(bob, "Warning description").setText("Second warning");
            spinner(bob, "End time seconds").setValue(10);
            button(bob, "Submit warning").doClick(0);

            assertEquals(2, store.findWarningsByMediaId("film-a").size());
            assertFalse(visible(bob).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                    .anyMatch(label -> label.getText().contains("First warning")
                            || label.getText().contains("Second warning")));
        });
    }

    private static JList<?> warnings(Container root) {
        return (JList<?>) field(root, "Submitted warnings");
    }

    private static JRadioButton radio(Container root, String name) {
        return find(root, JRadioButton.class, option -> name.equals(option.getAccessibleContext().getAccessibleName()));
    }

    private CommunityWarningsView open(String movieId, String authorId) {
        CommunityWarningsView view = new CommunityWarningsView(movieId, authorId, store);
        view.setSubmitWarning(new SubmitWarningInteractor(store, view));
        return view;
    }

    private static JSpinner spinner(Container root, String label) {
        return find(root, JSpinner.class, control -> label.equals(control.getAccessibleContext().getAccessibleName()));
    }

    private static JButton button(Container root, String caption) {
        return find(root, JButton.class, component -> caption.equals(component.getText()));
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
        return visible(root).filter(type::isInstance).map(type::cast).filter(matches).findFirst()
                .orElseThrow(() -> new AssertionError("Missing visible " + type.getSimpleName()));
    }

    private static Stream<Component> visible(Component component) {
        if (component instanceof Container) {
            Stream<Component> children = Arrays.stream(((Container) component).getComponents())
                    .filter(Component::isVisible).flatMap(CommunityWarningsViewTest::visible);
            return Stream.concat(Stream.of(component), children);
        }
        return Stream.of(component);
    }
}
