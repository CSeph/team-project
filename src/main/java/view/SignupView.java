package view;

import interface_adapter.account.login.LoginController;
import interface_adapter.account.signup.SignupController;
import interface_adapter.account.signup.SignupState;
import interface_adapter.account.signup.SignupViewModel;
import interface_adapter.account.signup.SignupViewModelListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** The View for the Signup Use Case. */
public class SignupView extends JPanel implements SignupViewModelListener {
  private final SignupViewModel signupViewModel;

  private final JTextField usernameInputField = new JTextField(25);
  private final JPasswordField passwordInputField = new JPasswordField(25);
  private final JPasswordField repeatPasswordInputField = new JPasswordField(25);

  private SignupController signupController = null;
  private LoginController loginController = null;

  private final JButton signUp;
  private final JButton toLogin;

  // Error labels
  private final JLabel usernameErrorLabel = new JLabel(" ");
  private final JLabel passwordErrorLabel = new JLabel(" ");
  private final JLabel repeatPasswordErrorLabel = new JLabel(" ");

  private final Color blue = new Color(78, 123, 198);
  private final Color background = new Color(245, 245, 250);

  /**
   * Builds registration controls that update the supplied signup presentation state.
   *
   * @param signupViewModel source of entered credentials and field validation errors
   */
  public SignupView(SignupViewModel signupViewModel) {
    this.signupViewModel = signupViewModel;
    signupViewModel.addListener(this);

    setLayout(new BorderLayout());
    setBackground(background);

    // Shared navy top bar (same as the search page); Explore opens search without an account.
    final JButton exploreButton =
        UiTheme.flatButton(new JButton("Explore"), UiTheme.NAVY, Color.WHITE);
    exploreButton.addActionListener(evt -> loginController.switchToSearchMovieView());
    add(new TopBar("Trigger Warning", exploreButton), BorderLayout.NORTH);

    // Main signup form
    JPanel formPanel = new JPanel();
    formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
    formPanel.setBackground(Color.WHITE);

    formPanel.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225, 230, 238)),
            BorderFactory.createEmptyBorder(35, 45, 35, 45)));

    formPanel.setPreferredSize(new Dimension(600, 550));

    // Title
    final JLabel title = new JLabel(SignupViewModel.TITLE_LABEL);
    title.setFont(new Font("Arial", Font.BOLD, 24));
    title.setAlignmentX(Component.CENTER_ALIGNMENT);

    formPanel.add(title);
    formPanel.add(Box.createVerticalStrut(10));
    formPanel.add(Box.createVerticalStrut(30));

    // Username, password, and repeat password fields
    final LabelTextPanel usernameInfo =
        new LabelTextPanel(new JLabel(SignupViewModel.USERNAME_LABEL), usernameInputField);

    final LabelTextPanel passwordInfo =
        new LabelTextPanel(new JLabel(SignupViewModel.PASSWORD_LABEL), passwordInputField);

    final LabelTextPanel repeatPasswordInfo =
        new LabelTextPanel(
            new JLabel(SignupViewModel.REPEAT_PASSWORD_LABEL), repeatPasswordInputField);

    // Style error labels
    styleErrorLabel(usernameErrorLabel);
    styleErrorLabel(passwordErrorLabel);
    styleErrorLabel(repeatPasswordErrorLabel);

    // Add username and error label
    formPanel.add(usernameInfo);
    formPanel.add(usernameErrorLabel);
    formPanel.add(Box.createVerticalStrut(15));

    // Add password and error label
    formPanel.add(passwordInfo);
    formPanel.add(passwordErrorLabel);
    formPanel.add(Box.createVerticalStrut(15));

    // Add repeat password and error label
    formPanel.add(repeatPasswordInfo);
    formPanel.add(repeatPasswordErrorLabel);
    formPanel.add(Box.createVerticalStrut(20));

    // Buttons panel
    final JPanel buttons = new JPanel();
    buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));
    buttons.setBackground(Color.WHITE);

    signUp = new JButton(SignupViewModel.SIGNUP_BUTTON_LABEL);
    signUp.setBackground(blue);
    signUp.setForeground(Color.WHITE);
    signUp.setFont(new Font("Arial", Font.BOLD, 15));
    signUp.setFocusPainted(false);
    signUp.setAlignmentX(Component.CENTER_ALIGNMENT);
    signUp.setMaximumSize(new Dimension(420, 42));

    buttons.add(signUp);
    buttons.add(Box.createVerticalStrut(15));

    // Sign in row
    JPanel signInRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
    signInRow.setBackground(Color.WHITE);

    JLabel signInText = new JLabel("Have an account?");
    signInText.setFont(new Font("Arial", Font.PLAIN, 13));

    toLogin = new JButton(SignupViewModel.TO_LOGIN_BUTTON_LABEL);
    toLogin.setBorderPainted(false);
    toLogin.setContentAreaFilled(false);
    toLogin.setForeground(blue);
    toLogin.setFont(new Font("Arial", Font.BOLD, 13));

    signInRow.add(signInText);
    signInRow.add(toLogin);

    buttons.add(signInRow);
    formPanel.add(buttons);

    // Sign Up action
    signUp.addActionListener(
        new ActionListener() {
          @Override
          public void actionPerformed(ActionEvent evt) {
            final SignupState currentState = signupViewModel.getState();

            signupController.execute(
                currentState.getUsername(),
                currentState.getPassword(),
                currentState.getRepeatPassword());
          }
        });

    // Back to Login action
    toLogin.addActionListener(
        new ActionListener() {
          @Override
          public void actionPerformed(ActionEvent evt) {
            resetFields();
            signupController.switchToLoginView();
          }
        });

    addUsernameListener();
    addPasswordListener();
    addRepeatPasswordListener();

    // Center the form
    JPanel centerPanel = new JPanel(new GridBagLayout());
    centerPanel.setBackground(background);
    centerPanel.add(formPanel);

    add(centerPanel, BorderLayout.CENTER);
  }

  private void styleErrorLabel(JLabel label) {
    label.setForeground(Color.RED);
    label.setFont(new Font("Arial", Font.PLAIN, 12));
    label.setAlignmentX(Component.CENTER_ALIGNMENT);
  }

  private void addUsernameListener() {
    usernameInputField
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {

              private void documentListenerHelper() {
                final SignupState currentState = signupViewModel.getState();
                currentState.setUsername(usernameInputField.getText());
                signupViewModel.setState(currentState);
              }

              @Override
              public void insertUpdate(DocumentEvent e) {
                documentListenerHelper();
              }

              @Override
              public void removeUpdate(DocumentEvent e) {
                documentListenerHelper();
              }

              @Override
              public void changedUpdate(DocumentEvent e) {
                documentListenerHelper();
              }
            });
  }

  private void addPasswordListener() {
    passwordInputField
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {

              private void documentListenerHelper() {
                final SignupState currentState = signupViewModel.getState();
                currentState.setPassword(new String(passwordInputField.getPassword()));
                signupViewModel.setState(currentState);
              }

              @Override
              public void insertUpdate(DocumentEvent e) {
                documentListenerHelper();
              }

              @Override
              public void removeUpdate(DocumentEvent e) {
                documentListenerHelper();
              }

              @Override
              public void changedUpdate(DocumentEvent e) {
                documentListenerHelper();
              }
            });
  }

  private void addRepeatPasswordListener() {
    repeatPasswordInputField
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {

              private void documentListenerHelper() {
                final SignupState currentState = signupViewModel.getState();
                currentState.setRepeatPassword(new String(repeatPasswordInputField.getPassword()));
                signupViewModel.setState(currentState);
              }

              @Override
              public void insertUpdate(DocumentEvent e) {
                documentListenerHelper();
              }

              @Override
              public void removeUpdate(DocumentEvent e) {
                documentListenerHelper();
              }

              @Override
              public void changedUpdate(DocumentEvent e) {
                documentListenerHelper();
              }
            });
  }

  @Override
  public void stateChanged() {
    if (signupViewModel.isResetRequested()) {
      signupViewModel.clearResetRequest();
      SwingUtilities.invokeLater(this::resetFields);
      return;
    }

    final SignupState state = signupViewModel.getState();

    if (state.getUsernameError() != null) {
      usernameErrorLabel.setText(state.getUsernameError());
    } else {
      usernameErrorLabel.setText(" ");
    }

    if (state.getPasswordError() != null) {
      passwordErrorLabel.setText(state.getPasswordError());
    } else {
      passwordErrorLabel.setText(" ");
    }

    if (state.getRepeatPasswordError() != null) {
      repeatPasswordErrorLabel.setText(state.getRepeatPasswordError());
    } else {
      repeatPasswordErrorLabel.setText(" ");
    }
  }

  public void setSignupController(SignupController controller) {
    this.signupController = controller;
  }

  public void setLoginController(LoginController controller) {
    this.loginController = controller;
  }

  /** Clears entered registration credentials and their presentation-model validation errors. */
  public void resetFields() {
    usernameInputField.setText("");
    passwordInputField.setText("");
    repeatPasswordInputField.setText("");

    usernameErrorLabel.setText(" ");
    passwordErrorLabel.setText(" ");
    repeatPasswordErrorLabel.setText(" ");

    SignupState state = signupViewModel.getState();
    state.setUsername("");
    state.setPassword("");
    state.setRepeatPassword("");
    state.setUsernameError(null);
    state.setPasswordError(null);
    state.setRepeatPasswordError(null);

    signupViewModel.setState(state);
  }
}
