package view;

import entity.TriggerWarning;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Shows the ranges reported by the Community for the selected movie. */
final class CommunityWarningTimeline extends JPanel {
  private static final int INSET = 8;
  private static final int TRACK_Y = 10;
  private static final int TRACK_HEIGHT = 10;
  private static final Color MARKER = SwingTheme.ACCENT;
  private final JLabel status = new JLabel();
  private final JComponent track = new Track();
  private List<TriggerWarning> warnings = List.of();
  private double duration;

  CommunityWarningTimeline() {
    super(new BorderLayout(0, 4));
    setName("communityWarningTimeline");
    setVisible(false);
    setBackground(CommunityFormStyle.SURFACE);
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(SwingTheme.EDGE, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 5, 12)));
    status.setForeground(SwingTheme.MUTED);
    add(status, BorderLayout.NORTH);
    add(track, BorderLayout.CENTER);
    track.setPreferredSize(new Dimension(160, 30));
    track.setToolTipText("");
  }

  /**
   * Replaces the displayed reports and sets the time scale for the selected movie.
   *
   * @param reports movie-scoped reports, or null when Community access is unavailable
   * @param runtime movie duration in seconds, or zero when the duration is unknown
   */
  void setWarnings(List<TriggerWarning> reports, double runtime) {
    warnings = reports == null ? List.of() : List.copyOf(reports);
    int lastEnd =
        warnings.stream()
            .map(TriggerWarning::getEndSeconds)
            .filter(java.util.Objects::nonNull)
            .mapToInt(Integer::intValue)
            .max()
            .orElse(0);
    duration = runtime > 0 ? runtime : Math.max(1, lastEnd);
    String message =
        reports == null
            ? "Sign in to see community warnings."
            : warnings.isEmpty()
                ? "No community warnings for this movie."
                : warnings.size()
                    + (warnings.size() == 1 ? " community warning" : " community warnings")
                    + (runtime <= 0 && lastEnd > 0 ? " · scale ends at last report" : "");
    setStatus(message);
    track.setVisible(!warnings.isEmpty());
    track.repaint();
  }

  void setStatus(String message) {
    status.setText(message);
  }

  private int position(Integer seconds, int width, boolean end) {
    double fraction = seconds == null ? (end ? 1 : 0) : Math.min(1, seconds / duration);
    return INSET + (int) Math.round(fraction * Math.max(0, width - 2 * INSET));
  }

  private static String describe(TriggerWarning warning) {
    String range =
        warning.getStartSeconds() == null
            ? "Entire movie"
            : timestamp(warning.getStartSeconds()) + "–" + timestamp(warning.getEndSeconds());
    String description =
        warning.containsSpoilers()
            ? "Spoiler hidden. Open Community details to reveal it."
            : warning.getDescription();
    return escape(
            warning.getCategory().getDisplayName() + " · " + warning.getSeverity() + " · " + range)
        + "<br>"
        + escape(description);
  }

  private static String timestamp(int seconds) {
    return String.format(
        Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
  }

  private static String escape(String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  private final class Track extends JComponent {
    @Override
    protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      graphics.setColor(SwingTheme.TINT);
      graphics.fillRoundRect(
          INSET, TRACK_Y, Math.max(0, getWidth() - 2 * INSET), TRACK_HEIGHT, 6, 6);
      graphics.setColor(MARKER);
      for (TriggerWarning warning : warnings) {
        int start = position(warning.getStartSeconds(), getWidth(), false);
        int end = position(warning.getEndSeconds(), getWidth(), true);
        graphics.fillRect(start, TRACK_Y, Math.max(4, end - start), TRACK_HEIGHT);
      }
    }

    @Override
    public String getToolTipText(MouseEvent event) {
      if (event.getY() < TRACK_Y || event.getY() >= TRACK_Y + TRACK_HEIGHT) {
        return null;
      }
      int x = event.getX();
      String text =
          warnings.stream()
              .filter(
                  warning -> {
                    int start = position(warning.getStartSeconds(), getWidth(), false);
                    int end = position(warning.getEndSeconds(), getWidth(), true);
                    return x >= start && x < Math.max(start + 4, end);
                  })
              .map(CommunityWarningTimeline::describe)
              .collect(Collectors.joining("<br><br>"));
      return text.isEmpty() ? null : "<html>" + text + "</html>";
    }
  }
}
