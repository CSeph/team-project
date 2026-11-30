package view;

import interface_adapter.account.login.LoginController;
import interface_adapter.account.login.LoginState;
import interface_adapter.account.login.LoginViewModel;
import interface_adapter.account.login.LoginViewModelListener;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** The View for when the user is logging into the program. */
public class LoginView extends JPanel implements ActionListener, LoginViewModelListener {

  private final LoginViewModel loginViewModel;

  private final JTextField usernameInputField = new JTextField(15);
  private final JLabel loginErrorField = new JLabel();

  private final JPasswordField passwordInputField = new JPasswordField(15);

  private final JButton logIn;
  private final JButton cancel;
  private LoginController loginController = null;

  /**
   * Creates the existing login form and observes its display state.
   *
   * @param loginViewModel model containing login fields and errors
   */
  public LoginView(LoginViewModel loginViewModel) {

    this.loginViewModel = loginViewModel;
    this.loginViewModel.addListener(this);

    final JLabel title = new JLabel("Login Screen");
    title.setAlignmentX(Component.CENTER_ALIGNMENT);

    final LabelTextPanel usernameInfo =
        new LabelTextPanel(new JLabel("Username"), usernameInputField);
    final LabelTextPanel passwordInfo =
        new LabelTextPanel(new JLabel("Password"), passwordInputField);

    final JPanel buttons = new JPanel();
    logIn = new JButton("log in");
    buttons.add(logIn);
    cancel = new JButton("cancel");
    buttons.add(cancel);

    logIn.addActionListener(
        new ActionListener() {
          public void actionPerformed(ActionEvent evt) {
            if (evt.getSource().equals(logIn)) {
              final LoginState currentState = loginViewModel.getState();

              loginController.execute(currentState.getUsername(), currentState.getPassword());
            }
          }
        });

    cancel.addActionListener(this);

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

    this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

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

    this.add(title);
    this.add(usernameInfo);
    this.add(loginErrorField);
    this.add(passwordInfo);
    this.add(buttons);
  }

  /**
   * React to a button click that results in evt.
   *
   * @param evt the ActionEvent to react to
   */
  public void actionPerformed(ActionEvent evt) {
    System.out.println("Click " + evt.getActionCommand());
  }

  @Override
  public void stateChanged() {
    setFields(loginViewModel.getState());
    loginErrorField.setText(loginViewModel.getState().getLoginError());
  }

  private void setFields(LoginState state) {
    usernameInputField.setText(state.getUsername());
  }

  public void setLoginController(LoginController loginController) {
    this.loginController = loginController;
  }
}
