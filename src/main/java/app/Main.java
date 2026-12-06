package app;

import javax.swing.*;

public class Main {
    /**
     * Entry point — builds the application.
     *
     * @param args command-line arguments.
     */
    public static void main(String[] args) {
        AppBuilder appBuilder = new AppBuilder();

        JFrame application = appBuilder
                // 1. Create all views
                .addLoginView()
                .addSignupView()
                .addLoggedInView()
                .addSearchMovieView()
                .addProfileOverviewView()
                .addEditTriggerProfileView()
                .addAnalyzeView()

                // 2. Connect account use cases
                .addSignupUseCase()
                .addLoginUseCase()
                .addChangePasswordUseCase()
                .addLogoutUseCase()

                // 3. Connect profile use cases
                .addProfileOverviewUseCase()
                .addEditTriggerProfileUseCase()

                // 4. Connect movie and Analyze features
                .addSearchMovieUseCase()
                .addAnalyzeUseCase()

                // 5. Build application
                .build();

        application.pack();
        application.setLocationRelativeTo(null);
        application.setVisible(true);
    }
}