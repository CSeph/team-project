package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import org.junit.jupiter.api.Test;

import interface_adapter.search_movie.SearchMoviePresenter;
import interface_adapter.search_movie.SearchMovieViewModel;

class SearchMovieViewLayoutTest {

    @Test
    void topBarHoldsTheExistingNavigationButtons() {
        final SearchMovieView view = new SearchMovieView(new SearchMovieViewModel());
        final TopBar bar = all(view, TopBar.class).get(0);

        assertTrue(all(bar, JButton.class).stream().anyMatch(b -> "My Profile".equals(b.getText())));
        assertTrue(all(bar, JButton.class).stream().anyMatch(b -> "+ Upload Media".equals(b.getText())));
    }

    @Test
    void searchFieldIsThePillFieldWithAHint() {
        final SearchMovieView view = new SearchMovieView(new SearchMovieViewModel());
        final RoundedSearchField field = all(view, RoundedSearchField.class).get(0);

        assertEquals("movieSearchQuery", field.getName());
        assertFalse(field.getHint().isBlank());
    }

    @Test
    void genreButtonExplainsItselfBeforeTheFirstSearch() {
        final SearchMovieViewModel model = new SearchMovieViewModel();
        final SearchMovieView view = new SearchMovieView(model);

        final JPopupMenu before = view.genreMenuToShow();
        assertEquals(SearchMovieView.NO_GENRES_YET,
                ((JMenuItem) before.getComponent(0)).getText());

        new SearchMoviePresenter(model).prepareFilterOptionsView(List.of("Horror", "Thriller"));
        assertEquals(2, view.genreMenuToShow().getComponentCount());
    }

    @Test
    void ratingNoteShowsOnlyWhenRatingsAreUnavailable() {
        final SearchMovieView view = new SearchMovieView(new SearchMovieViewModel());
        final JLabel note = all(view, JLabel.class).stream()
                .filter(label -> SearchMovieView.RATINGS_UNAVAILABLE.equals(label.getText()))
                .findFirst()
                .orElseThrow();

        assertFalse(note.isVisible());
        view.setMovieRatingsAvailable(false);
        assertTrue(note.isVisible());
        view.setMovieRatingsAvailable(true);
        assertFalse(note.isVisible());
    }

    private static <T> List<T> all(Container root, Class<T> type) {
        final List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container) {
                found.addAll(all((Container) child, type));
            }
        }
        return found;
    }
}
