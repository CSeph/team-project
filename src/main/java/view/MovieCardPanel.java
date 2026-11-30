package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import use_case.search_movie.MovieResult;

/**
 * Displays one movie result and delegates its selection to the embedding view.
 *
 * <ul>
 *   <li>Input: the parent search or profile view supplies a result and a selection callback.
 *   <li>Action: composes poster, title, year, rating, and a details button.
 *   <li>Output: the card displays the result and forwards the selected provider ID.
 * </ul>
 *
 * <p>SOLID — SRP: result rendering is separate from retrieval and navigation implementation.
 * Pattern — Composite: Swing leaves are grouped into a reusable movie card.
 */
public class MovieCardPanel extends JPanel {

  private static final int CARD_WIDTH = 180;
  private static final int CARD_HEIGHT = 230;
  private static final int REMOVE_ACTION_HEIGHT = 40;
  private static final int POSTER_HEIGHT = 110;
  private static final int PADDING = 8;
  private static final int TITLE_FONT_SIZE = 14;
  private static final Color POSTER_COLOR = new Color(74, 85, 162);
  private static final Color BORDER_COLOR = new Color(200, 200, 210);

  /**
   * Builds one selectable result card for an existing search or profile grid.
   *
   * <ul>
   *   <li>Input: the parent supplies a movie result and a movie-selection callback.
   *   <li>Action: renders title, year, available rating, and an asynchronously loaded poster.
   *   <li>Output: the card is embedded in the parent grid and sends selected IDs to its callback.
   * </ul>
   *
   * <p>SOLID — OCP: parent navigation can change without modifying card rendering. Pattern —
   * Composite: poster, descriptive labels, and a button form one reusable component.
   *
   * @param movie result supplied by the search or profile presenter
   * @param onSelect callback receiving a provider ID when View details is clicked
   */
  public MovieCardPanel(MovieResult movie, Consumer<String> onSelect) {
    this(movie, onSelect, null);
  }

  /**
   * Builds a movie card with an optional saved-list removal action beneath its details button.
   *
   * <ul>
   *   <li>Input: a parent view supplies the movie, selection callback, and optional removal
   *       callback.
   *   <li>Action: composes the normal result card and adds removal only when requested by the
   *       parent.
   *   <li>Output: callbacks receive the provider ID selected by the user.
   * </ul>
   *
   * <p>SOLID — OCP: profile cards add an action while existing search cards retain their API.
   * Pattern — Composite: the card groups metadata and its action buttons as reusable children.
   *
   * @param movie result supplied by the search or profile presenter
   * @param onSelect callback receiving the selected provider ID
   * @param onRemove removal callback for a saved card, or null for an ordinary search result
   */
  public MovieCardPanel(MovieResult movie, Consumer<String> onSelect, Consumer<String> onRemove) {
    setLayout(new BorderLayout(0, PADDING));
    setPreferredSize(
        new Dimension(CARD_WIDTH, CARD_HEIGHT + (onRemove == null ? 0 : REMOVE_ACTION_HEIGHT)));
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR),
            BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING)));

    final JLabel poster = new JLabel(initials(movie.getTitle()), SwingConstants.CENTER);
    poster.setOpaque(true);
    poster.setBackground(POSTER_COLOR);
    poster.setForeground(Color.WHITE);
    poster.setFont(poster.getFont().deriveFont(Font.BOLD, 28f));
    poster.setPreferredSize(new Dimension(CARD_WIDTH, POSTER_HEIGHT));
    if (movie.getPosterUrl() != null && !movie.getPosterUrl().isBlank()) {
      PosterImages.load(poster, movie.getPosterUrl(), CARD_WIDTH - 2 * PADDING, POSTER_HEIGHT);
    }
    add(poster, BorderLayout.NORTH);

    final JPanel info = new JPanel();
    info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
    info.setOpaque(false);
    final JLabel title = new JLabel("<html>" + escape(movie.getTitle()) + "</html>");
    title.setFont(title.getFont().deriveFont(Font.BOLD, TITLE_FONT_SIZE));
    info.add(title);
    info.add(
        new JLabel(
            yearText(movie.getReleaseYear())
                + (Double.isFinite(movie.getVoteAverage())
                    ? "   ★ " + String.format("%.1f", movie.getVoteAverage())
                    : "   Rating unavailable")));
    add(info, BorderLayout.CENTER);

    final JButton open = new JButton("View details");
    open.getAccessibleContext().setAccessibleName("View details for " + movie.getTitle());
    open.addActionListener(event -> onSelect.accept(movie.getId()));
    if (onRemove == null) {
      add(open, BorderLayout.SOUTH);
    } else {
      final JPanel actions = new JPanel();
      actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
      actions.setOpaque(false);
      open.setAlignmentX(CENTER_ALIGNMENT);
      actions.add(open);
      final JButton remove = new JButton("Remove");
      remove.getAccessibleContext().setAccessibleName("Remove " + movie.getTitle() + " from saved");
      remove.setAlignmentX(CENTER_ALIGNMENT);
      remove.addActionListener(event -> onRemove.accept(movie.getId()));
      actions.add(remove);
      add(actions, BorderLayout.SOUTH);
    }
  }

  /**
   * Formats a release year for the card.
   *
   * <ul>
   *   <li>Input: the card constructor supplies the movie result's release year.
   *   <li>Action: uses a placeholder for an unavailable year.
   *   <li>Output: the returned text goes to the card's metadata label.
   * </ul>
   *
   * <p>SOLID — SRP: year formatting is independent of selection handling. Pattern — Composite role:
   * supplies text for a label child.
   *
   * @param year release year supplied by the movie result
   * @return release-year text or an unavailable-year placeholder
   */
  private static String yearText(int year) {
    if (year <= 0) {
      return "Year unknown";
    }
    return String.valueOf(year);
  }

  /**
   * Builds a short placeholder for a poster that has not loaded.
   *
   * <ul>
   *   <li>Input: the card constructor supplies the movie result's title.
   *   <li>Action: extracts at most two letter or digit initials.
   *   <li>Output: the returned text is placed in the poster label before any image is loaded.
   * </ul>
   *
   * <p>SOLID — SRP: placeholder formatting is independent of image retrieval. Pattern — Composite
   * role: supplies fallback content for the poster child.
   *
   * @param title movie title supplied by the presenter
   * @return at most two title initials
   */
  private static String initials(String title) {
    final StringBuilder letters = new StringBuilder();
    for (String word : title.split("\\s+")) {
      if (!word.isEmpty() && Character.isLetterOrDigit(word.charAt(0)) && letters.length() < 2) {
        letters.append(Character.toUpperCase(word.charAt(0)));
      }
    }
    return letters.toString();
  }

  /**
   * Escapes movie titles used inside Swing HTML labels.
   *
   * <ul>
   *   <li>Input: the card constructor supplies the provider's movie title.
   *   <li>Action: replaces markup characters with their escaped equivalents.
   *   <li>Output: the escaped text is included in the card's title label.
   * </ul>
   *
   * <p>SOLID — SRP: escaping remains separate from card navigation. Pattern — Composite role:
   * prepares text for a label child.
   *
   * @param text provider title to display as literal text
   * @return markup-safe text for a Swing label
   */
  private static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
