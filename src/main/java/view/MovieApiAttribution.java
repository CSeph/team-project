package view;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import javax.swing.JButton;
import javax.swing.JOptionPane;

/** Visible, keyboard-accessible provider attribution shared by every screen showing API data. */
public final class MovieApiAttribution extends JButton {
  /** Creates the exact provider phrase linked to the official site. */
  public MovieApiAttribution() {
    super("<html><a href='https://www.doesthedogdie.com'>Powered by DoesTheDogDie.com</a></html>");
    setBorderPainted(false);
    setContentAreaFilled(false);
    getAccessibleContext().setAccessibleName("Powered by DoesTheDogDie.com; open provider website");
    addActionListener(
        event -> {
          try {
            if (Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
              Desktop.getDesktop().browse(URI.create("https://www.doesthedogdie.com"));
            } else {
              showAddress();
            }
          } catch (IOException | SecurityException exception) {
            showAddress();
          }
        });
  }

  private void showAddress() {
    JOptionPane.showMessageDialog(
        this, "https://www.doesthedogdie.com", "Provider website", JOptionPane.INFORMATION_MESSAGE);
  }
}
