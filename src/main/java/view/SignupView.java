package view;

import interface_adapter.account.signup.SignupController;
import interface_adapter.account.signup.SignupState;
import interface_adapter.account.signup.SignupViewModel;
import interface_adapter.account.signup.SignupViewModelListener;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** The View for the Signup Use Case. */
public class SignupView extends JPanel implements ActionListener, SignupViewModelListener {

  private final SignupViewModel signupViewModel;
  private final JTextField usernameInputField = new JTextField(15);
  private final JPasswordField passwordInputField = new JPasswordField(15);
  private final JPasswordField repeatPasswordInputField = new JPasswordField(15);
  private SignupController signupController = null;

  private final JButton signUp;
  private final JButton cancel;
  private final JButton toLogin;

  /**
   * Creates the existing signup form and observes its display state.
   *
   * @param signupViewModel model containing signup fields and errors
   */
  public SignupView(SignupViewModel signupViewModel) {
    this.signupViewModel = signupViewModel;
    signupViewModel.addListener(this);

    final JLabel title = new JLabel(SignupViewModel.TITLE_LABEL);
    title.setAlignmentX(Component.CENTER_ALIGNMENT);

    final LabelTextPanel usernameInfo =
        new LabelTextPanel(new JLabel(SignupViewModel.USERNAME_LABEL), usernameInputField);
    final LabelTextPanel passwordInfo =
        new LabelTextPanel(new JLabel(SignupViewModel.PASSWORD_LABEL), passwordInputField);
    final LabelTextPanel repeatPasswordInfo =
        new LabelTextPanel(
            new JLabel(SignupViewModel.REPEAT_PASSWORD_LABEL), repeatPasswordInputField);

    final JPanel buttons = new JPanel();
    toLogin = new JButton(SignupViewModel.TO_LOGIN_BUTTON_LABEL);
    buttons.add(toLogin);
    signUp = new JButton(SignupViewModel.SIGNUP_BUTTON_LABEL);
    buttons.add(signUp);
    cancel = new JButton(SignupViewModel.CANCEL_BUTTON_LABEL);
    buttons.add(cancel);

    signUp.addActionListener(
        // This creates an anonymous subclass of ActionListener and instantiates it.
        new ActionListener() {
          public void actionPerformed(ActionEvent evt) {
            if (evt.getSource().equals(signUp)) {
              final SignupState currentState = signupViewModel.getState();

              signupController.execute(
                  currentState.getUsername(),
                  currentState.getPassword(),
                  currentState.getRepeatPassword());
            }
          }
        });

    toLogin.addActionListener(
        new ActionListener() {
          public void actionPerformed(ActionEvent evt) {
            signupController.switchToLoginView();
          }
        });

    cancel.addActionListener(this);

    addUsernameListener();
    addPasswordListener();
    addRepeatPasswordListener();

    this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

    this.add(title);
    this.add(usernameInfo);
    this.add(passwordInfo);
    this.add(repeatPasswordInfo);
    this.add(buttons);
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
  public void actionPerformed(ActionEvent evt) {
    JOptionPane.showMessageDialog(this, "Cancel not implemented yet.");
  }

  @Override
  public void stateChanged() {
    if (signupViewModel.getState().getUsernameError() != null) {
      JOptionPane.showMessageDialog(this, signupViewModel.getState().getUsernameError());
    }
  }

  public void setSignupController(SignupController controller) {
    this.signupController = controller;
  }
}
