package view;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import org.junit.jupiter.api.Test;
import use_case.comment_on_warning.CommentOnWarningInteractor;
import use_case.create_category.CreateCategoryInteractor;
import use_case.submit_warning.SubmitWarningInteractor;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JRadioButton;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommunityWarningsViewTest {
    private final InMemoryWarningDataAccessObject store = new InMemoryWarningDataAccessObject(List.of());

    @Test
    void usersCanCreateWarnAndCommentOnTheSameMovie() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView author = open("film-a", "Alice");
            button(author, "Add warning").doClick(0);
            text(author, "Warning description").setText("A sequence of flashing lights.");
            combo(author, "Severity").setSelectedItem(SeverityThreshold.HIGH);
            button(author, "New category").doClick(0);
            text(author, "Category name").setText("Flashing lights");
            text(author, "Category description").setText("Rapid flashes of light.");
            button(author, "Create category").doClick(0);
            assertEquals("A sequence of flashing lights.", text(author, "Warning description").getText());
            button(author, "Submit warning").doClick(0);

            CommunityWarningsView reviewer = open("film-a", "Bob");
            TriggerWarning saved = (TriggerWarning) warnings(reviewer).getSelectedValue();
            assertNull(saved.getStartSeconds());
            assertNull(saved.getEndSeconds());
            assertEquals("Alice", saved.getAuthorId());
            assertEquals("Flashing lights", saved.getCategory().getName());
            assertEquals(SeverityThreshold.HIGH, saved.getSeverity());
            button(reviewer, "View warning details").doClick(0);
            find(reviewer, JLabel.class, label -> label.getText().contains("Entire movie"));
            assertFalse(visible(reviewer).filter(JRadioButton.class::isInstance).map(JRadioButton.class::cast)
                    .anyMatch(option -> option.getAccessibleContext().getAccessibleName().startsWith("Start time:")));
            JTextComponent draft = text(reviewer,
                    "Comment (" + WarningComment.MAX_TEXT_LENGTH + " characters maximum)");
            String tooLong = "x".repeat(WarningComment.MAX_TEXT_LENGTH + 1);
            draft.setText(tooLong);
            button(reviewer, "Post comment").doClick(0);
            assertEquals(tooLong, draft.getText());
            assertTrue(store.findCommentsByWarningId(saved.getId()).isEmpty());
            draft.setText("The flashes begin before the credits.");
            button(reviewer, "Post comment").doClick(0);

            assertTrue(((JTextArea) field(reviewer, "1 comment")).getText().contains("The flashes begin before the credits."));
            assertEquals("", draft.getText());
            button(reviewer, "Back to warning").doClick(0);
            assertTrue(button(reviewer, "View warning details").isEnabled());

            CommunityWarningsView reopened = open("film-a", "Alice");
            String review = find(reopened, JTextArea.class, area -> !area.isEditable()).getText();
            assertTrue(review.contains("A sequence of flashing lights."));
            assertTrue(review.contains("Bob"));
            assertTrue(review.contains("The flashes begin before the credits."));

            CommunityWarningsView otherMovie = open("film-b", "Bob");
            assertEquals(0, warnings(otherMovie).getModel().getSize());
            assertFalse(button(otherMovie, "View warning details").isEnabled());
        });
    }

    @Test
    void cancellingDiscardsOnlyTheCurrentForm() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView view = open("film-a", "Alice");
            button(view, "Add warning").doClick(0);
            text(view, "Warning description").setText("A flashing scene.");
            button(view, "New category").doClick(0);
            text(view, "Category name").setText("Unsubmitted");
            button(view, "Cancel").doClick(0);

            assertTrue(store.listCategories().isEmpty());
            assertEquals("A flashing scene.", text(view, "Warning description").getText());
            button(view, "Cancel").doClick(0);
            assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

            button(view, "Add warning").doClick(0);
            assertEquals("", text(view, "Warning description").getText());
        });
    }

    @Test
    void directReviewTargetsTheRequestedWarningOnThisMovie() throws Exception {
        TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
        store.saveWarning(new TriggerWarning("first", "film-a", "Alice", category,
                10, 15, "First scene", SeverityThreshold.LOW));
        store.saveWarning(new TriggerWarning("second", "film-a", "Alice", category,
                20, 25, "Second scene", SeverityThreshold.HIGH));
        store.saveWarning(new TriggerWarning("foreign", "film-b", "Alice", category,
                20, 25, "Different movie", SeverityThreshold.HIGH));
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView view = open("film-a", "Bob");
            view.openReviewForm("foreign");
            assertFalse(button(view, "View warning details").isEnabled());
            view.openReviewForm("second");
            find(view, JLabel.class, label -> label.getText().contains("00:00:20 – 00:00:25"));
            text(view, "Comment (" + WarningComment.MAX_TEXT_LENGTH + " characters maximum)")
                    .setText("Review of the second scene");
            button(view, "Post comment").doClick(0);
            assertEquals("Review of the second scene", store.findCommentsByWarningId("second").get(0).getText());
            assertTrue(store.findCommentsByWarningId("first").isEmpty());
            assertTrue(store.findCommentsByWarningId("foreign").isEmpty());
        });
    }

    @Test
    void detailsAndAccuracyReviewAreIndependentOfPostingAComment() throws Exception {
        TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
        store.saveWarning(new TriggerWarning("first", "film-a", "Alice", category,
                10, 15, "First scene", SeverityThreshold.HIGH));
        SwingUtilities.invokeAndWait(() -> {
            CommunityWarningsView commenter = open("film-a", "Alice");
            commenter.openReviewForm("first");
            String draftLabel = "Comment (" + WarningComment.MAX_TEXT_LENGTH + " characters maximum)";
            text(commenter, draftLabel).setText("Existing comment");
            button(commenter, "Post comment").doClick(0);

            List<String> submitted = new ArrayList<>();
            CommunityWarningsView view = new CommunityWarningsView("film-a", "Bob", store,
                    id -> OptionalInt.of(87), (id, start, end, description, severity) ->
                            submitted.add(id + "/" + start + "/" + end + "/" + description + "/" + severity));
            button(view, "View warning details").doClick(0);
            find(view, JLabel.class, label -> "Community confidence score: 87%".equals(label.getText()));
            assertEquals("First scene", find(view, JTextArea.class, area -> !area.isEditable()).getText());
            assertTrue(text(view, "1 comment").getText().contains("Existing comment"));
            assertTrue(text(view, draftLabel).getText().isEmpty());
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
            text(view, draftLabel).setText("Draft comment");
            button(view, "Cancel review").doClick(0);

            assertFalse(visible(view).filter(JRadioButton.class::isInstance).map(JRadioButton.class::cast)
                    .anyMatch(JRadioButton::isSelected));
            assertFalse(button(view, "Submit review").isEnabled());
            assertEquals("Draft comment", text(view, draftLabel).getText());
            assertEquals(List.of("first/GOOD/null/null/null", "first/TOO_EARLY/TOO_LATE/INACCURATE/ACCURATE"),
                    submitted);
            assertEquals(1, store.findCommentsByWarningId("first").size());

            commenter.openReviewForm("first");
            find(commenter, JLabel.class, label -> "Community confidence score: Unavailable".equals(label.getText()));
            radio(commenter, "Description: Accurate").doClick(0);
            assertFalse(button(commenter, "Submit review").isEnabled());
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
            JTextComponent start = text(view, "Start time (HH:mm:ss, optional)");
            JTextComponent end = text(view, "End time (HH:mm:ss, optional)");
            start.setText("01:60:00");
            end.setText("01:02:10");
            button(view, "Submit warning").doClick(0);
            assertTrue(store.findWarningsByMediaId("film-a").isEmpty());

            start.setText("01:02:03");
            button(view, "Submit warning").doClick(0);
            TriggerWarning saved = store.findWarningsByMediaId("film-a").get(0);
            assertEquals(3723, saved.getStartSeconds());
            assertEquals(3730, saved.getEndSeconds());
            button(view, "View warning details").doClick(0);
            find(view, JLabel.class, label -> label.getText().contains("01:02:03 – 01:02:10"));
        });
    }

    @Test
    void previousWarningsAndCommentsFromDifferentAuthorsRemainVisible() throws Exception {
        TriggerCategory category = TriggerCategory.community("Flashes", "Flashing lights");
        store.addCategoryIfAbsent(category);
        store.saveWarning(new TriggerWarning("first", "film-a", "Alice", category, null, null,
                "First warning", SeverityThreshold.HIGH));
        SwingUtilities.invokeAndWait(() -> {
            String draftLabel = "Comment (" + WarningComment.MAX_TEXT_LENGTH + " characters maximum)";
            CommunityWarningsView bob = open("film-a", "Bob");
            button(bob, "Add warning").doClick(0);
            combo(bob, "Category").setSelectedIndex(0);
            combo(bob, "Severity").setSelectedItem(SeverityThreshold.LOW);
            text(bob, "Warning description").setText("Second warning");
            button(bob, "Submit warning").doClick(0);

            JList<?> entries = warnings(bob);
            assertEquals(2, entries.getModel().getSize());
            assertEquals("Bob", ((TriggerWarning) entries.getSelectedValue()).getAuthorId());
            entries.setSelectedIndex(0);
            assertEquals("Alice", ((TriggerWarning) entries.getSelectedValue()).getAuthorId());
            button(bob, "View warning details").doClick(0);
            text(bob, draftLabel).setText("Bob's comment");
            button(bob, "Post comment").doClick(0);

            CommunityWarningsView carol = open("film-a", "Carol");
            warnings(carol).setSelectedIndex(0);
            button(carol, "View warning details").doClick(0);
            assertTrue(text(carol, "1 comment").getText().contains("Bob's comment"));
            text(carol, draftLabel).setText("Carol's comment");
            button(carol, "Post comment").doClick(0);

            String thread = text(carol, "2 comments").getText();
            assertTrue(thread.contains("Bob\nBob's comment"));
            assertTrue(thread.contains("Carol\nCarol's comment"));
            button(carol, "Back to warning").doClick(0);
            assertEquals(2, warnings(carol).getModel().getSize());
            warnings(carol).setSelectedIndex(1);
            button(carol, "View warning details").doClick(0);
            assertEquals("No comments yet.", text(carol, "0 comments").getText());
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
        view.setActions(new SubmitWarningInteractor(store, view), new CreateCategoryInteractor(store, view),
                new CommentOnWarningInteractor(store, view));
        return view;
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
