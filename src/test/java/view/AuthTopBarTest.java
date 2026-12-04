package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;

import org.junit.jupiter.api.Test;

import interface_adapter.account.login.LoginViewModel;
import interface_adapter.account.signup.SignupViewModel;

class AuthTopBarTest {

    @Test
    void loginUsesTheSharedTopBarWithExplore() {
        assertHasTopBarWithExplore(new LoginView(new LoginViewModel()));
    }

    @Test
    void signupUsesTheSharedTopBarWithExplore() {
        assertHasTopBarWithExplore(new SignupView(new SignupViewModel()));
    }

    private static void assertHasTopBarWithExplore(Container view) {
        final List<TopBar> bars = all(view, TopBar.class);
        assertEquals(1, bars.size());
        assertTrue(all(bars.get(0), JButton.class).stream()
                .anyMatch(button -> "Explore".equals(button.getText())));
    }

    private static <T> List<T> all(Container root, Class<T> type) {
        final List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container) {
                found.addAll(all((Container) child, type));
            }
        }
        return found;
    }
}
