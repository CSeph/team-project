package use_case.account.signup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class SignupInteractorFieldTest {

    private final RecordingPresenter presenter = new RecordingPresenter();

    @Test
    void emptyUsernameBelongsToTheUsernameBox() {
        run("  ", "secret1", "secret1", null);

        assertEquals(SignupField.USERNAME, presenter.field);
    }

    @Test
    void shortPasswordBelongsToThePasswordBoxAndNeverReachesSupabase() {
        final RecordingAccounts accounts = run("seph", "abc", "abc", null);

        assertEquals(SignupField.PASSWORD, presenter.field);
        assertEquals("Password should be at least 6 characters.", presenter.message);
        assertNull(accounts.signedUp);
    }

    @Test
    void mismatchBelongsToTheRepeatBox() {
        run("seph", "secret1", "secret2", null);

        assertEquals(SignupField.REPEAT_PASSWORD, presenter.field);
    }

    @Test
    void serverFailureIsShownUnderTheUsername() {
        run("seph", "secret1", "secret1", "That username is already taken.");

        assertEquals(SignupField.USERNAME, presenter.field);
        assertEquals("That username is already taken.", presenter.message);
    }

    @Test
    void validInputSignsUp() {
        final RecordingAccounts accounts = run("seph", "secret1", "secret1", null);

        assertEquals("seph", accounts.signedUp);
        assertEquals("seph", presenter.successUsername);
    }

    @Test
    void oldPresentersStillGetTheMessage() {
        final String[] received = new String[1];
        final SignupOutputBoundary old = new SignupOutputBoundary() {
            @Override
            public void prepareSuccessView(SignupOutputData outputData) {
            }

            @Override
            public void prepareFailView(String errorMessage) {
                received[0] = errorMessage;
            }

            @Override
            public void switchToLoginView() {
            }
        };

        new SignupInteractor(new RecordingAccounts(null), old)
                .execute(new SignupInputData("seph", "abc", "abc"));

        assertEquals("Password should be at least 6 characters.", received[0]);
    }

    private RecordingAccounts run(String username, String password, String repeat, String failure) {
        final RecordingAccounts accounts = new RecordingAccounts(failure);
        new SignupInteractor(accounts, presenter).execute(new SignupInputData(username, password, repeat));
        return accounts;
    }

    private static final class RecordingAccounts implements SignupUserDataAccessInterface {
        private final String failure;
        private String signedUp;

        private RecordingAccounts(String failure) {
            this.failure = failure;
        }

        @Override
        public void signUp(String username, String password) {
            if (failure != null) {
                throw new IllegalStateException(failure);
            }
            signedUp = username;
        }
    }

    private static final class RecordingPresenter implements SignupOutputBoundary {
        private String message;
        private SignupField field;
        private String successUsername;

        @Override
        public void prepareSuccessView(SignupOutputData outputData) {
            successUsername = outputData.getUsername();
        }

        @Override
        public void prepareFailView(String errorMessage) {
            prepareFailView(errorMessage, SignupField.USERNAME);
        }

        @Override
        public void prepareFailView(String errorMessage, SignupField failedField) {
            message = errorMessage;
            field = failedField;
        }

        @Override
        public void switchToLoginView() {
        }
    }
}
