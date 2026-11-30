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

/** Displays one movie-search result and invokes a selection callback. */
public class MovieCardPanel extends JPanel {

  private static final int CARD_WIDTH = 180;
  private static final int CARD_HEIGHT = 230;
  private static final int POSTER_HEIGHT = 110;
  private static final int PADDING = 8;
  private static final int TITLE_FONT_SIZE = 14;
  private static final Color POSTER_COLOR = new Color(74, 85, 162);
  private static final Color BORDER_COLOR = new Color(200, 200, 210);

  /**
   * Creates this component with the supplied dependencies and initial values.
   *
   * @param movie movie result to display
   * @param onSelect callback receiving the selected movie identifier
   */
  public MovieCardPanel(MovieResult movie, Consumer<String> onSelect) {
    this(movie, onSelect, null);
  }

  /**
   * Creates a saved-movie card with an optional removal action below its details button.
   *
   * @param movie movie result to display
   * @param onSelect callback receiving the selected movie identifier
   * @param onRemove removal callback, or null for an ordinary search-result card
   */
  public MovieCardPanel(MovieResult movie, Consumer<String> onSelect, Consumer<String> onRemove) {
    setLayout(new BorderLayout(0, PADDING));
    setPreferredSize(new Dimension(CARD_WIDTH, CARD_HEIGHT + (onRemove == null ? 0 : 40)));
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

  private static String yearText(int year) {
    if (year <= 0) {
      return "Year unknown";
    }
    return String.valueOf(year);
  }

  private static String initials(String title) {
    final StringBuilder letters = new StringBuilder();
    for (String word : title.split("\\s+")) {
      if (!word.isEmpty() && Character.isLetterOrDigit(word.charAt(0)) && letters.length() < 2) {
        letters.append(Character.toUpperCase(word.charAt(0)));
      }
    }
    return letters.toString();
  }

  private static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
