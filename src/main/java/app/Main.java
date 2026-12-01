package app;

import view.SwingTheme;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingTheme.install();
        AppBuilder appBuilder = new AppBuilder();
        JFrame application = appBuilder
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
                .build();

        application.pack();
        application.setLocationRelativeTo(null);
        application.setVisible(true);
    }
}