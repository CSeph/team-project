package view;

import java.awt.Color;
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
    button.setBorder(BorderFactory.createEmptyBorder(7, 13, 7, 13));
    return button;
  }
}
