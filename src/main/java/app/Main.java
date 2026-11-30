package app;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Starts the composed team application on the Swing event-dispatch thread. */
public class Main {
  /**
   * Starts the application or demo with the supplied command-line arguments.
   *
   * @param args command-line arguments, unused by the team application
   */
  public static void main(String[] args) {
    SwingUtilities.invokeLater(
        () -> {
          AppBuilder appBuilder = new AppBuilder();
          JFrame application =
              appBuilder
                  .addLoginView()
                  .addSignupView()
                  .addLoggedInView()
                  .addSearchMovieView()
                  .addProfileOverviewView()
                  .addSignupUseCase()
                  .addLoginUseCase()
                  .addChangePasswordUseCase()
                  .addSearchMovieUseCase()
                  .addProfileOverviewUseCase()
                  .addMovieMetadataUseCase()
                  .build();

          application.pack();
          application.setLocationRelativeTo(null);
          application.setVisible(true);
        });
  }
}
