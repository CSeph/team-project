package view;

import interface_adapter.account.login.LoginController;
import interface_adapter.account.login.LoginState;
import interface_adapter.account.login.LoginViewModel;
import interface_adapter.account.login.LoginViewModelListener;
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

/** The View for when the user is logging into the program. */
public class LoginView extends JPanel implements LoginViewModelListener {
  private final LoginViewModel loginViewModel;
  private final JTextField usernameInputField = new JTextField(35);
  private final JPasswordField passwordInputField = new JPasswordField(35);

  // Error label
  private final JLabel loginErrorLabel = new JLabel(" ");
  private final JButton logIn;
  private final JButton signUp;

  private LoginController loginController = null;

  private final Color blue = new Color(78, 123, 198);
  private final Color background = new Color(245, 245, 250);

  /**
   * Builds authentication controls that update the supplied login presentation state.
   *
   * @param loginViewModel source of entered credentials and login errors
   */
  public LoginView(LoginViewModel loginViewModel) {
    this.loginViewModel = loginViewModel;
    this.loginViewModel.addListener(this);

    setLayout(new BorderLayout());
    setBackground(background);

    // Shared navy top bar (same as the search page); Explore opens search without an account.
    final JButton exploreButton =
        UiTheme.flatButton(new JButton("Explore"), UiTheme.NAVY, Color.WHITE);
    exploreButton.addActionListener(evt -> loginController.switchToSearchMovieView());
    add(new TopBar("Trigger Warning", exploreButton), BorderLayout.NORTH);

    // Main login form
    JPanel formPanel = new JPanel();
    formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
    formPanel.setBackground(Color.WHITE);

    formPanel.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225, 230, 238)),
            BorderFactory.createEmptyBorder(35, 45, 35, 45)));

    formPanel.setPreferredSize(new Dimension(600, 450));

    // Title
    JLabel title = new JLabel("My Account");
    title.setFont(new Font("Arial", Font.BOLD, 26));
    title.setAlignmentX(Component.CENTER_ALIGNMENT);

    formPanel.add(title);
    formPanel.add(Box.createVerticalStrut(10));
    formPanel.add(Box.createVerticalStrut(30));

    // Username and password fields
    LabelTextPanel usernameInfo = new LabelTextPanel(new JLabel("Username"), usernameInputField);

    LabelTextPanel passwordInfo = new LabelTextPanel(new JLabel("Password"), passwordInputField);

    formPanel.add(usernameInfo);
    formPanel.add(Box.createVerticalStrut(15));

    formPanel.add(passwordInfo);
    formPanel.add(Box.createVerticalStrut(10));

    // Error label styling
    styleErrorLabel(loginErrorLabel);
    formPanel.add(loginErrorLabel);

    formPanel.add(Box.createVerticalStrut(20));

    // Buttons panel
    JPanel buttons = new JPanel();
    buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));
    buttons.setBackground(Color.WHITE);

    // Log In button
    logIn = UiTheme.flatButton(new JButton("Log In"), Color.WHITE, blue);
    logIn.setFont(new Font("Arial", Font.BOLD, 15));
    logIn.setAlignmentX(Component.CENTER_ALIGNMENT);
    logIn.setMaximumSize(new Dimension(420, 42));

    buttons.add(logIn);
    buttons.add(Box.createVerticalStrut(15));

    // Sign Up prompt
    JPanel signupRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
    signupRow.setBackground(Color.WHITE);

    JLabel signupPrompt = new JLabel("Don't have an account created yet?");
    signupPrompt.setFont(new Font("Arial", Font.PLAIN, 13));

    signUp = new JButton("Sign Up");
    signUp.setBorderPainted(false);
    signUp.setContentAreaFilled(false);
    signUp.setForeground(blue);
    signUp.setFont(new Font("Arial", Font.BOLD, 13));

    signupRow.add(signupPrompt);
    signupRow.add(signUp);

    buttons.add(signupRow);

    formPanel.add(buttons);

    // Log In button action
    logIn.addActionListener(
        new ActionListener() {
          @Override
          public void actionPerformed(ActionEvent evt) {

            final LoginState currentState = loginViewModel.getState();

            loginController.execute(currentState.getUsername(), currentState.getPassword());
          }
        });

    // Sign Up button action
    signUp.addActionListener(
        new ActionListener() {
          @Override
          public void actionPerformed(ActionEvent evt) {
            resetFields();
            loginController.switchToSignupView();
          }
        });

    // Username listener
    usernameInputField
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {

              private void documentListenerHelper() {
                final LoginState currentState = loginViewModel.getState();
                currentState.setUsername(usernameInputField.getText());
                loginViewModel.setState(currentState);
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

    // Password listener
    passwordInputField
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {

              private void documentListenerHelper() {
                final LoginState currentState = loginViewModel.getState();
                currentState.setPassword(new String(passwordInputField.getPassword()));
                loginViewModel.setState(currentState);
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

    // Center the form
    JPanel centerPanel = new JPanel(new GridBagLayout());
    centerPanel.setBackground(background);
    centerPanel.add(formPanel);

    add(centerPanel, BorderLayout.CENTER);
  }

  private void styleErrorLabel(JLabel label) {
    label.setForeground(Color.RED);
    label.setFont(new Font("Arial", Font.BOLD, 16));
    label.setAlignmentX(Component.CENTER_ALIGNMENT);
  }

  @SuppressWarnings("checkstyle:Indentation")
  @Override
  public void stateChanged() {
      if (loginViewModel.isResetRequested()) {
          loginViewModel.clearResetRequest();
          SwingUtilities.invokeLater(this::resetFields);
          return;
      }

      LoginState state = loginViewModel.getState();

      if (state.getLoginError() != null) {
          loginErrorLabel.setText(state.getLoginError());
      } else {
          loginErrorLabel.setText(" ");
      }
  }

  public void setLoginController(LoginController loginController) {
    this.loginController = loginController;
  }

  /** Clears entered login credentials and errors from the controls and presentation model. */
  public void resetFields() {
    usernameInputField.setText("");
    passwordInputField.setText("");
    loginErrorLabel.setText(" ");
    LoginState state = loginViewModel.getState();
    state.setUsername("");
    state.setPassword("");
    state.setLoginError(null);
    loginViewModel.setState(state);
  }
}
