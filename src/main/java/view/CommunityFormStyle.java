package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/** Colors for the Community controls in the Figma Media Detail and Community frames. */
final class CommunityFormStyle {
  static final Color PAGE = new Color(0xF4F6FA);
  static final Color SURFACE = Color.WHITE;
  static final Color FIELD = new Color(0xF1F4F9);
  private static final Color PRIMARY = new Color(0x425BC7);
  private static final Color SECONDARY = new Color(0xEAF0FA);
  private static final Color SECONDARY_TEXT = new Color(0x294A8A);

  private CommunityFormStyle() {}

  static JButton action(JButton button, boolean primary) {
    button.setContentAreaFilled(false);
    button.setOpaque(true);
    button.setBackground(primary ? PRIMARY : SECONDARY);
    button.setForeground(primary ? Color.WHITE : SECONDARY_TEXT);
    button.setFont(UiTheme.font(Font.BOLD, 14));
    button.setFocusPainted(false);
    button.setBorderPainted(true);
    button.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(primary ? PRIMARY : SECONDARY, 1, true),
            BorderFactory.createEmptyBorder(8, 14, 8, 14)));
    button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    return button;
  }
}
