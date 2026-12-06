package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/** Colors for the Community controls in the Figma Media Detail and Community frames. */
final class CommunityFormStyle {
  // Same palette as UiTheme, so community screens match the rest of the app.
  static final Color PAGE = UiTheme.PAGE;
  static final Color SURFACE = UiTheme.CARD;
  static final Color FIELD = UiTheme.ROW;
  private static final Color PRIMARY = UiTheme.BLUE;
  private static final Color SECONDARY = UiTheme.BLUE_SOFT;
  private static final Color SECONDARY_TEXT = UiTheme.BLUE_TEXT;

  private CommunityFormStyle() {}

  static JButton action(JButton button, boolean primary) {
    button.setContentAreaFilled(false);
    button.setOpaque(true);
    button.setBackground(primary ? PRIMARY : SECONDARY);
    button.setForeground(primary ? Color.WHITE : SECONDARY_TEXT);
    button.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
    button.setFont(UiTheme.font(Font.BOLD, 14));
    button.setFocusPainted(false);
    button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    return button;
  }
}
