package view;

import interface_adapter.account.login.LoginController;
import interface_adapter.account.login.LoginState;
import interface_adapter.account.login.LoginViewModel;
import interface_adapter.account.login.LoginViewModelListener;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * The View for when the user is logging into the program.
 */
public class LoginView extends JPanel implements LoginViewModelListener {
    private final LoginViewModel loginViewModel;
    private final JTextField usernameInputField = new JTextField(35);
    private final JPasswordField passwordInputField = new JPasswordField(35);

    // Error label
    private final JLabel loginErrorLabel = new JLabel(" ");
    private final JButton logIn;
    private final JButton signUp;

    private LoginController loginController = null;

    private final Color NAVY = new Color(11, 23, 84);
    private final Color BLUE = new Color(78, 123, 198);
    private final Color BACKGROUND = new Color(245, 245, 250);

    public LoginView(LoginViewModel loginViewModel) {
        this.loginViewModel = loginViewModel;
        this.loginViewModel.addListener(this);

        setLayout(new BorderLayout());
        setBackground(BACKGROUND);

        // Navigation bar
        JPanel navbar = new JPanel(new BorderLayout());
        navbar.setBackground(NAVY);
        navbar.setPreferredSize(new Dimension(400, 85));
        navbar.setBorder(BorderFactory.createEmptyBorder(15, 30, 15, 30));

        JLabel appLogo = new JLabel("Trigger");
        appLogo.setForeground(Color.WHITE);
        appLogo.setFont(new Font("Arial", Font.BOLD, 24));

        // Explore button Leading to Search Movie Page (Can do so without an account)
        JButton navbarTabs = new JButton("Explore");
        navbarTabs.setForeground(Color.WHITE);
        navbarTabs.setFont(new Font("Arial", Font.BOLD, 18));
        navbarTabs.setFocusPainted(false);
        navbarTabs.setBorderPainted(false);
        navbarTabs.setContentAreaFilled(false);
        navbarTabs.setCursor(new Cursor(Cursor.HAND_CURSOR));

        navbar.add(appLogo, BorderLayout.WEST);
        navbar.add(navbarTabs, BorderLayout.EAST);

        // Explore button action
        navbarTabs.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                loginController.switchToSearchMovieView();
            }
        });

        add(navbar, BorderLayout.NORTH);

        // Main login form
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);

        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(35, 45, 35, 45)
        ));

        formPanel.setPreferredSize(new Dimension(600, 450));

        // Title
        JLabel title = new JLabel("My Account");
        title.setFont(new Font("Arial", Font.BOLD, 26));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        formPanel.add(title);
        formPanel.add(Box.createVerticalStrut(10));
        formPanel.add(Box.createVerticalStrut(30));

        // Username and password fields
        LabelTextPanel usernameInfo = new LabelTextPanel(
                new JLabel("Username"), usernameInputField);

        LabelTextPanel passwordInfo = new LabelTextPanel(
                new JLabel("Password"), passwordInputField);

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
        logIn = new JButton("Log In");
        logIn.setBackground(BLUE);
        logIn.setForeground(BLUE);
        logIn.setFont(new Font("Arial", Font.BOLD, 15));
        logIn.setFocusPainted(false);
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
        signUp.setForeground(BLUE);
        signUp.setFont(new Font("Arial", Font.BOLD, 13));

        signupRow.add(signupPrompt);
        signupRow.add(signUp);

        buttons.add(signupRow);

        formPanel.add(buttons);

        // Log In button action
        logIn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {

                final LoginState currentState = loginViewModel.getState();

                loginController.execute(
                        currentState.getUsername(),
                        currentState.getPassword()
                );
            }
        });

        // Sign Up button action
        signUp.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                resetFields();
                loginController.switchToSignupView();
            }
        });

        // Username listener
        usernameInputField.getDocument().addDocumentListener(new DocumentListener() {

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
        passwordInputField.getDocument().addDocumentListener(new DocumentListener() {

            private void documentListenerHelper() {
                final LoginState currentState = loginViewModel.getState();
                currentState.setPassword(
                        new String(passwordInputField.getPassword()));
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
        centerPanel.setBackground(BACKGROUND);
        centerPanel.add(formPanel);

        add(centerPanel, BorderLayout.CENTER);
    }

    private void styleErrorLabel(JLabel label) {
        label.setForeground(Color.RED);
        label.setFont(new Font("Arial", Font.BOLD, 16));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
    }

    @Override
    public void stateChanged() {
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