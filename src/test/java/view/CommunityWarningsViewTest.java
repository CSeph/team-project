package view;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerWarning;
import entity.WarningComment;
import org.junit.jupiter.api.Test;
import use_case.comment_on_warning.CommentOnWarningInteractor;
import use_case.create_category.CreateCategoryInteractor;
import use_case.submit_warning.SubmitWarningInteractor;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;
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
            TriggerWarning saved = (TriggerWarning) combo(reviewer, "Trigger warning").getSelectedItem();
            assertNull(saved.getStartSeconds());
            assertNull(saved.getEndSeconds());
            assertEquals("Alice", saved.getAuthorId());
            assertEquals("Flashing lights", saved.getCategory().getName());
            assertEquals(SeverityThreshold.HIGH, saved.getSeverity());
            button(reviewer, "Add comment").doClick(0);
            JTextComponent draft = text(reviewer,
                    "Comment (" + WarningComment.MAX_TEXT_LENGTH + " characters maximum)");
            String tooLong = "x".repeat(WarningComment.MAX_TEXT_LENGTH + 1);
            draft.setText(tooLong);
            button(reviewer, "Post comment").doClick(0);
            assertEquals(tooLong, draft.getText());
            assertTrue(store.findCommentsByWarningId(saved.getId()).isEmpty());
            draft.setText("The flashes begin before the credits.");
            button(reviewer, "Post comment").doClick(0);

            CommunityWarningsView reopened = open("film-a", "Alice");
            String review = find(reopened, JTextArea.class, area -> !area.isEditable()).getText();
            assertTrue(review.contains("A sequence of flashing lights."));
            assertTrue(review.contains("Bob"));
            assertTrue(review.contains("The flashes begin before the credits."));

            CommunityWarningsView otherMovie = open("film-b", "Bob");
            assertEquals(0, combo(otherMovie, "Trigger warning").getItemCount());
            assertFalse(button(otherMovie, "Add comment").isEnabled());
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
