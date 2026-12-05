package interface_adapter.account.signup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.login.LoginViewModel;
import use_case.account.signup.SignupField;

class SignupPresenterFieldTest {

    private final SignupViewModel viewModel = new SignupViewModel();
    private final SignupPresenter presenter =
            new SignupPresenter(new ViewManagerModel(), viewModel, new LoginViewModel());

    @Test
    void passwordErrorGoesUnderThePasswordBox() {
        presenter.prepareFailView("Password should be at least 6 characters.", SignupField.PASSWORD);

        assertEquals("Password should be at least 6 characters.", viewModel.getState().getPasswordError());
        assertNull(viewModel.getState().getUsernameError());
        assertNull(viewModel.getState().getRepeatPasswordError());
    }

    @Test
    void mismatchGoesUnderTheRepeatBox() {
        presenter.prepareFailView("Passwords don't match.", SignupField.REPEAT_PASSWORD);

        assertEquals("Passwords don't match.", viewModel.getState().getRepeatPasswordError());
        assertNull(viewModel.getState().getPasswordError());
    }

    @Test
    void newErrorClearsTheOldOne() {
        presenter.prepareFailView("Username cannot be empty.", SignupField.USERNAME);
        presenter.prepareFailView("Passwords don't match.", SignupField.REPEAT_PASSWORD);

        assertNull(viewModel.getState().getUsernameError());
        assertEquals("Passwords don't match.", viewModel.getState().getRepeatPasswordError());
    }

    @Test
    void messageWithoutAFieldStillShowsUnderTheUsername() {
        presenter.prepareFailView("Could not reach Supabase.");

        assertEquals("Could not reach Supabase.", viewModel.getState().getUsernameError());
    }
}
