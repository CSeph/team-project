package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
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
  private static final int CORNER = 14;
  private static final Color SHADOW = new Color(17, 24, 39, 22);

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
    // The white rounded card and its shadow are painted in paintComponent.
    setOpaque(false);
    setBorder(BorderFactory.createEmptyBorder(PADDING + 2, PADDING + 2, PADDING + 4, PADDING + 2));

    final JLabel poster = new JLabel(initials(movie.getTitle()), SwingConstants.CENTER);
    poster.setOpaque(true);
    poster.setBackground(UiTheme.ROW);
    poster.setForeground(UiTheme.MUTED);
    poster.setFont(UiTheme.font(Font.BOLD, 28f));
    poster.setPreferredSize(new Dimension(CARD_WIDTH, POSTER_HEIGHT));
    if (movie.getPosterUrl() != null && !movie.getPosterUrl().isBlank()) {
      PosterImages.load(poster, movie.getPosterUrl(), CARD_WIDTH - 2 * PADDING, POSTER_HEIGHT);
    }
    add(poster, BorderLayout.NORTH);

    final JPanel info = new JPanel();
    info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
    info.setOpaque(false);
    final JLabel title = new JLabel("<html>" + escape(movie.getTitle()) + "</html>");
    title.setFont(UiTheme.font(Font.BOLD, TITLE_FONT_SIZE + 1));
    title.setForeground(UiTheme.TEXT);
    info.add(title);
    info.add(Box.createVerticalStrut(4));
    info.add(
        UiTheme.label(
            yearText(movie.getReleaseYear())
                + (Double.isFinite(movie.getVoteAverage())
                    ? "  ·  ★ " + String.format("%.1f", movie.getVoteAverage())
                    : "  ·  Rating unavailable"),
            Font.PLAIN,
            13,
            UiTheme.MUTED));
    add(info, BorderLayout.CENTER);

    final JButton open = UiTheme.flatButton(new JButton("View details"), Color.WHITE, UiTheme.BLUE);
    open.getAccessibleContext().setAccessibleName("View details for " + movie.getTitle());
    open.addActionListener(event -> onSelect.accept(movie.getId()));
    if (onRemove == null) {
      add(open, BorderLayout.SOUTH);
    } else {
      final JPanel actions = new JPanel();
      actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
      actions.setOpaque(false);
      open.setAlignmentX(CENTER_ALIGNMENT);
      open.setMaximumSize(new Dimension(Integer.MAX_VALUE, open.getPreferredSize().height));
      actions.add(open);
      actions.add(Box.createVerticalStrut(6));
      final JButton remove = UiTheme.flatButton(new JButton("Remove"), UiTheme.ERROR, UiTheme.ROW);
      remove.getAccessibleContext().setAccessibleName("Remove " + movie.getTitle() + " from saved");
      remove.setAlignmentX(CENTER_ALIGNMENT);
      remove.addActionListener(event -> onRemove.accept(movie.getId()));
      remove.setMaximumSize(new Dimension(Integer.MAX_VALUE, remove.getPreferredSize().height));
      actions.add(remove);
      add(actions, BorderLayout.SOUTH);
    }
  }

  /** Paints a soft shadow and a white rounded card behind the poster, text and buttons. */
  @Override
  protected void paintComponent(Graphics graphics) {
    final Graphics2D g = (Graphics2D) graphics.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setColor(SHADOW);
    g.fillRoundRect(1, 3, getWidth() - 2, getHeight() - 3, CORNER, CORNER);
    g.setColor(UiTheme.CARD);
    g.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 4, CORNER, CORNER);
    g.dispose();
    super.paintComponent(graphics);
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
