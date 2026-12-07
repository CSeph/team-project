package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import interface_adapter.account.login.LoginController;
import interface_adapter.account.settings.EditTriggerProfileController;
import interface_adapter.account.settings.EditTriggerProfileState;
import interface_adapter.account.settings.EditTriggerProfileViewModel;
import interface_adapter.account.settings.EditTriggerProfileViewModelListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import use_case.account.edit_trigger_profile.EditTriggerProfileInputData;

/** The View for when the user is editing his/her/their Trigger Profile. */
public class EditTriggerProfileView extends JPanel implements EditTriggerProfileViewModelListener {
  private final EditTriggerProfileViewModel viewModel;

  private LoginController loginController;
  private EditTriggerProfileController controller;

  private final Color navy = new Color(11, 23, 84);
  private final Color blue = new Color(78, 123, 198);
  private final Color background = new Color(245, 245, 250);
  private final Color borderColor = new Color(225, 230, 238);

  // Account settings
  private final JTextField usernameField = new JTextField(20);
  private final JPasswordField newPasswordField = new JPasswordField(20);
  private final JPasswordField confirmPasswordField = new JPasswordField(20);

  // Profile picture
  private final CircularProfilePicture profilePicturePreview = new CircularProfilePicture();

  private File selectedProfilePicture;

  private String displayedUsername;
  private String displayedProfilePicturePath;
  private TriggerProfile displayedTriggerProfile;

  // Trigger preferences
  private final JPanel triggerPanel = new JPanel();
  // Paging: show a few categories at a time so 129 of them stay easy to browse.
  private static final int TRIGGERS_PER_PAGE = 6;
  private final JPanel pagerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
  private int currentPage;
  private String lastQuery = "";
  // Names of categories subtitle analysis has keyword rules for; given by the app at startup.
  private Set<String> autoDetectedNames = Set.of();
  private final JLabel autoDetectedLegend =
      UiTheme.label(
          AUTO_DETECTED
              + " = also found by subtitle analysis. Every category filters community"
              + " warnings.",
          Font.PLAIN,
          12,
          UiTheme.MUTED);
  static final String AUTO_DETECTED = "Auto-detected in subtitles";
  private final JTextField searchField = new PlaceholderTextField(20, "Search for a Trigger");
  private final JLabel errorLabel = new JLabel();
  private final Map<TriggerCategory, TriggerEditor> editors = new HashMap<>();

  private Runnable cancelAction;

  // Keep a reference to the page scroll pane so can reset
  private JScrollPane pageScrollPane;

  /**
   * Builds account and trigger-setting controls around the supplied presentation state.
   *
   * @param editTriggerProfileViewModel source of saved settings and validation messages
   */
  public EditTriggerProfileView(EditTriggerProfileViewModel editTriggerProfileViewModel) {
    this.viewModel = editTriggerProfileViewModel;
    this.viewModel.addListener(this);

    setLayout(new BorderLayout());
    setBackground(background);

    // Navigation bar
    JPanel navbar = new JPanel(new BorderLayout());

    navbar.setBackground(navy);
    navbar.setPreferredSize(new Dimension(400, 85));

    navbar.setBorder(BorderFactory.createEmptyBorder(15, 30, 15, 30));

    JLabel appLogo = new JLabel("Trigger");
    appLogo.setForeground(Color.WHITE);
    appLogo.setFont(new Font("Arial", Font.BOLD, 24));

    // Navbar remains fixed.
    navbar.add(appLogo, BorderLayout.WEST);
    add(navbar, BorderLayout.NORTH);

    // Back button below the navigation bar
    JButton backButton = new JButton("← Back");
    backButton.setForeground(navy);
    backButton.setFont(new Font("Arial", Font.BOLD, 16));
    backButton.setFocusPainted(false);
    backButton.setBorderPainted(false);
    backButton.setContentAreaFilled(false);
    backButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

    backButton.addActionListener(
        event -> {
          if (cancelAction != null) {
            cancelAction.run();
          }
        });

    JPanel backPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 30, 10));
    backPanel.setBackground(background);
    backPanel.add(backButton);

    // Main page content
    JPanel contentPanel = new JPanel();
    contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
    contentPanel.setBackground(background);
    contentPanel.setBorder(BorderFactory.createEmptyBorder(25, 30, 30, 30));

    // Personal information section
    JPanel personalInfoPanel = createPersonalInfoSection();

    personalInfoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

    contentPanel.add(personalInfoPanel);
    contentPanel.add(Box.createVerticalStrut(30));

    // Trigger preferences heading
    JLabel triggerHeading = new JLabel("Edit Trigger Preferences");
    triggerHeading.setFont(new Font("Arial", Font.BOLD, 24));
    triggerHeading.setForeground(navy);
    triggerHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
    contentPanel.add(triggerHeading);

    // Search field
    searchField.setToolTipText("Search for a Trigger");
    searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
    searchField.setPreferredSize(new Dimension(400, 50));
    searchField.setFont(new Font("Arial", Font.PLAIN, 18));
    searchField.setForeground(navy);
    searchField.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor, 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)));

    JPanel searchPanel = new JPanel();
    searchPanel.setLayout(new BoxLayout(searchPanel, BoxLayout.Y_AXIS));
    searchPanel.setBackground(background);
    searchPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
    searchPanel.add(searchField);
    autoDetectedLegend.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 0));
    autoDetectedLegend.setAlignmentX(Component.LEFT_ALIGNMENT);
    autoDetectedLegend.setVisible(false);
    searchPanel.add(autoDetectedLegend);

    contentPanel.add(searchPanel);
    contentPanel.add(Box.createVerticalStrut(15));

    // Trigger list
    triggerPanel.setLayout(new BoxLayout(triggerPanel, BoxLayout.Y_AXIS));
    triggerPanel.setBackground(Color.WHITE);
    triggerPanel.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor),
            BorderFactory.createEmptyBorder(12, 12, 12, 12)));
    triggerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

    contentPanel.add(triggerPanel);
    contentPanel.add(Box.createVerticalStrut(10));

    pagerPanel.setBackground(background);
    pagerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
    pagerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
    contentPanel.add(pagerPanel);
    contentPanel.add(Box.createVerticalStrut(20));

    // Error message
    errorLabel.setForeground(Color.RED);
    errorLabel.setFont(new Font("Arial", Font.BOLD, 14));

    // Save and Cancel buttons
    JButton saveButton = new JButton("Save Changes");
    final JButton cancelButton = new JButton("Cancel");

    saveButton.setBackground(blue);
    saveButton.setForeground(navy);
    saveButton.setFocusPainted(false);

    cancelButton.setBackground(Color.WHITE);
    cancelButton.setForeground(navy);
    cancelButton.setFocusPainted(false);

    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    buttons.setBackground(background);
    buttons.add(cancelButton);
    buttons.add(saveButton);

    JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
    bottomPanel.setBackground(background);
    bottomPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
    bottomPanel.add(errorLabel, BorderLayout.CENTER);
    bottomPanel.add(buttons, BorderLayout.EAST);

    contentPanel.add(bottomPanel);

    // One scroll pane for everything below the navbar
    pageScrollPane = new JScrollPane(contentPanel);
    pageScrollPane.setBorder(null);
    pageScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    pageScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
    pageScrollPane.getVerticalScrollBar().setUnitIncrement(18);
    pageScrollPane.getViewport().setBackground(background);
    JPanel centerPanel = new JPanel(new BorderLayout());
    centerPanel.setBackground(background);
    centerPanel.add(backPanel, BorderLayout.NORTH);
    centerPanel.add(pageScrollPane, BorderLayout.CENTER);

    add(centerPanel, BorderLayout.CENTER);

    // Search listener
    searchField
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {

              @Override
              public void insertUpdate(DocumentEvent e) {
                renderTriggers();
              }

              @Override
              public void removeUpdate(DocumentEvent e) {
                renderTriggers();
              }

              @Override
              public void changedUpdate(DocumentEvent e) {
                renderTriggers();
              }
            });

    // Save button
    saveButton.addActionListener(event -> savePreferences());

    // Cancel button
    cancelButton.addActionListener(
        event -> {
          viewModel.getState().reset();
          editors.clear();

          usernameField.setText("");
          clearPasswordFields();

          displayedUsername = null;
          displayedProfilePicturePath = null;
          displayedTriggerProfile = null;

          selectedProfilePicture = null;

          profilePicturePreview.setImage(null);

          searchField.setText("");
          errorLabel.setText("");

          if (cancelAction != null) {
            cancelAction.run();
          }
        });
  }

  // Personal information section
  private JPanel createPersonalInfoSection() {
    JPanel section = new JPanel(new BorderLayout(0, 18));
    section.setBackground(Color.WHITE);
    section.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor),
            BorderFactory.createEmptyBorder(20, 25, 20, 25)));

    JLabel heading = new JLabel("My Personal Info");
    heading.setFont(new Font("Arial", Font.BOLD, 22));
    heading.setForeground(navy);
    section.add(heading, BorderLayout.NORTH);

    // Profile picture and pencil button
    JLayeredPane pictureLayer = new JLayeredPane();
    pictureLayer.setPreferredSize(new Dimension(130, 130));
    profilePicturePreview.setBounds(5, 5, 115, 115);

    JButton editPictureButton = new JButton("✎");
    editPictureButton.setBounds(88, 88, 34, 34);
    editPictureButton.setFont(new Font("Arial", Font.BOLD, 18));

    editPictureButton.setForeground(navy);
    editPictureButton.setBackground(blue);
    editPictureButton.setFocusPainted(false);
    editPictureButton.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
    editPictureButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
    editPictureButton.addActionListener(event -> chooseProfilePicture());

    pictureLayer.add(profilePicturePreview, JLayeredPane.DEFAULT_LAYER);
    pictureLayer.add(editPictureButton, JLayeredPane.PALETTE_LAYER);

    JPanel picturePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
    picturePanel.setBackground(Color.WHITE);
    picturePanel.add(pictureLayer);

    // Username and password fields
    JPanel accountFields = new JPanel(new GridLayout(0, 2, 15, 15));
    accountFields.setBackground(Color.WHITE);
    accountFields.add(new JLabel("Username:"));
    accountFields.add(usernameField);
    accountFields.add(new JLabel("New password:"));
    accountFields.add(newPasswordField);
    accountFields.add(new JLabel("Confirm new password:"));
    accountFields.add(confirmPasswordField);

    JPanel content = new JPanel(new BorderLayout(25, 0));
    content.setBackground(Color.WHITE);
    content.add(picturePanel, BorderLayout.WEST);
    content.add(accountFields, BorderLayout.CENTER);

    section.add(content, BorderLayout.CENTER);
    return section;
  }

  // Control Setups
  public void setController(EditTriggerProfileController controller) {
    this.controller = controller;
  }

  public void setLoginController(LoginController controller) {
    this.loginController = controller;
  }

  public void setCancelAction(Runnable cancelAction) {
    this.cancelAction = cancelAction;
  }

  // Password
  private void clearPasswordFields() {
    newPasswordField.setText("");
    confirmPasswordField.setText("");
  }

  // Profile Pic
  private void chooseProfilePicture() {
    JFileChooser fileChooser = new JFileChooser();

    FileNameExtensionFilter imageFilter =
        new FileNameExtensionFilter("Image files", "jpg", "jpeg", "png", "gif");

    fileChooser.setFileFilter(imageFilter);

    int result = fileChooser.showOpenDialog(this);
    if (result == JFileChooser.APPROVE_OPTION) {
      File imageFile = fileChooser.getSelectedFile();

      try {
        BufferedImage image = ImageIO.read(imageFile);

        if (image == null) {
          errorLabel.setText("Please select a valid image.");
          return;
        }
        profilePicturePreview.setImage(image);
        selectedProfilePicture = imageFile;
        errorLabel.setText("");
      } catch (IOException exception) {
        errorLabel.setText("Could not load the selected image.");
      }
    }
  }

  // View model state changes
  @Override
  public void stateChanged() {
    EditTriggerProfileState state = viewModel.getState();

    // A new profile object means the page has been loaded again.
    if (state.getTriggerProfile() != null && state.getTriggerProfile() != displayedTriggerProfile) {

      initializeEditors(state);

      // Reset trigger category search when reopening the page.
      searchField.setText("");

      displayedTriggerProfile = state.getTriggerProfile();

      // Passwords should never be displayed after reopening.
      clearPasswordFields();

      // Clear any previously selected unsaved picture.
      selectedProfilePicture = null;

      // Return the page to the top.
      SwingUtilities.invokeLater(
          () -> {
            if (pageScrollPane != null) {

              pageScrollPane.getVerticalScrollBar().setValue(0);
            }
          });
    }

    // Display the currently saved username.
    String username = state.getUsername();

    if (username != null && !username.equals(displayedUsername)) {

      usernameField.setText(username);

      displayedUsername = username;
    }

    // Load saved profile picture.
    String picturePath = state.getProfilePicturePath();

    if (picturePath != null && !picturePath.equals(displayedProfilePicturePath)) {

      try {

        BufferedImage image = ImageIO.read(new File(picturePath));

        if (image != null) {

          profilePicturePreview.setImage(image);

          displayedProfilePicturePath = picturePath;
        }
      } catch (IOException exception) {

        errorLabel.setText("Could not load your saved profile picture.");
      }
    } else if (picturePath == null && displayedProfilePicturePath != null) {

      profilePicturePreview.setImage(null);

      displayedProfilePicturePath = null;
    }

    if (state.getErrorMessage() == null) {
      errorLabel.setText("");
    } else {
      errorLabel.setText(state.getErrorMessage());
    }

    renderTriggers();
  }

  // Initialize trigger editors
  private void initializeEditors(EditTriggerProfileState state) {
    editors.clear();
    currentPage = 0;
    TriggerProfile profile = state.getTriggerProfile();
    for (TriggerCategory category : state.getAvailableCategories()) {
      TriggerPreference preference = profile.getPreference(category);
      TriggerEditor editor =
          new TriggerEditor(category, autoDetectedNames.contains(category.getName()));

      if (preference != null && preference.isSelected()) {
        editor.setSelected();
        editor.setSeverity(preference.getSeverityThreshold());
        editor.setWarningResponse(preference.getWarningResponse());
      }
      editors.put(category, editor);
    }
    renderTriggers();
  }

  // Render trigger search results
  private void renderTriggers() {
    triggerPanel.removeAll();
    String query = searchField.getText().trim().toLowerCase(Locale.ROOT);

    List<TriggerCategory> exactMatches = new ArrayList<>();
    List<TriggerCategory> similarMatches = new ArrayList<>();

    for (TriggerCategory category : editors.keySet()) {
      String name = category.getDisplayName().toLowerCase(Locale.ROOT);
      if (name.contains(query)) {
        exactMatches.add(category);
      } else if (isSimilar(query, name)) {
        similarMatches.add(category);
      }
    }

    exactMatches.sort(
        (first, second) -> first.getDisplayName().compareToIgnoreCase(second.getDisplayName()));
    similarMatches.sort(
        (first, second) -> first.getDisplayName().compareToIgnoreCase(second.getDisplayName()));

    // A new search starts again from the first page.
    if (!query.equals(lastQuery)) {
      lastQuery = query;
      currentPage = 0;
    }

    final List<TriggerCategory> shown;
    if (!exactMatches.isEmpty()) {
      shown = exactMatches;
    } else if (!similarMatches.isEmpty()) {
      triggerPanel.add(new JLabel("No exact matches. Did you mean:"));
      shown = similarMatches;
    } else {
      triggerPanel.add(new JLabel("No triggers found."));
      shown = List.of();
    }

    final int pageCount = Math.max(1, (shown.size() + TRIGGERS_PER_PAGE - 1) / TRIGGERS_PER_PAGE);
    currentPage = Math.min(currentPage, pageCount - 1);
    final int from = currentPage * TRIGGERS_PER_PAGE;
    final int to = Math.min(from + TRIGGERS_PER_PAGE, shown.size());
    for (TriggerCategory category : shown.subList(from, to)) {
      triggerPanel.add(editors.get(category));
    }
    renderPager(pageCount);

    triggerPanel.revalidate();
    triggerPanel.repaint();
  }

  /** Draws Previous, the page numbers (with "..." for long runs) and Next under the list. */
  private void renderPager(int pageCount) {
    pagerPanel.removeAll();
    if (pageCount > 1) {
      pagerPanel.add(pageButton("Previous", currentPage - 1, currentPage > 0, false));
      for (int page : visiblePages(currentPage, pageCount)) {
        if (page < 0) {
          pagerPanel.add(new JLabel("..."));
        } else {
          pagerPanel.add(
              pageButton(String.valueOf(page + 1), page, page != currentPage, page == currentPage));
        }
      }
      pagerPanel.add(pageButton("Next", currentPage + 1, currentPage < pageCount - 1, false));
    }
    pagerPanel.revalidate();
    pagerPanel.repaint();
  }

  private JButton pageButton(String text, int targetPage, boolean enabled, boolean current) {
    final JButton button =
        current
            ? UiTheme.flatButton(new JButton(text), Color.WHITE, UiTheme.BLUE)
            : UiTheme.flatButton(new JButton(text), navy, Color.WHITE);
    button.setEnabled(enabled || current);
    if (enabled) {
      button.addActionListener(
          event -> {
            currentPage = targetPage;
            renderTriggers();
            SwingUtilities.invokeLater(
                () -> triggerPanel.scrollRectToVisible(new Rectangle(0, 0, 1, 1)));
          });
    }
    return button;
  }

  /**
   * Marks the categories subtitle analysis can detect, so users can tell them apart from categories
   * that only filter community warnings.
   *
   * @param names category names with keyword rules
   */
  public void setAutoDetectedCategoryNames(Set<String> names) {
    autoDetectedNames = Set.copyOf(names);
    autoDetectedLegend.setVisible(!autoDetectedNames.isEmpty());
  }

  /**
   * Chooses which page numbers to show: always the first and last page, plus the pages next to the
   * current one; -1 marks a gap shown as "...".
   *
   * @param current the current page, counted from 0
   * @param pageCount how many pages there are
   * @return page indexes in order, with -1 for each gap
   */
  static List<Integer> visiblePages(int current, int pageCount) {
    final List<Integer> pages = new ArrayList<>();
    for (int page = 0; page < pageCount; page++) {
      final boolean edge = page == 0 || page == pageCount - 1;
      final boolean near = Math.abs(page - current) <= 1;
      if (edge || near) {
        final int gap = pages.isEmpty() ? 0 : page - pages.get(pages.size() - 1) - 1;
        if (gap == 1) {
          // Showing the one missing page is clearer than "..." standing for it.
          pages.add(page - 1);
        } else if (gap > 1) {
          pages.add(-1);
        }
        pages.add(page);
      }
    }
    return pages;
  }

  // Search similarity
  private boolean isSimilar(String query, String name) {
    if (query.isEmpty()) {
      return false;
    }

    int distance = levenshteinDistance(query, name);
    int allowedDistance = Math.max(1, query.length() / 3);
    return distance <= allowedDistance;
  }

  private int levenshteinDistance(String first, String second) {
    int[][] distances = new int[first.length() + 1][second.length() + 1];
    for (int i = 0; i <= first.length(); i++) {
      distances[i][0] = i;
    }

    for (int j = 0; j <= second.length(); j++) {
      distances[0][j] = j;
    }

    for (int i = 1; i <= first.length(); i++) {
      for (int j = 1; j <= second.length(); j++) {
        int cost = 1;
        if (first.charAt(i - 1) == second.charAt(j - 1)) {
          cost = 0;
        }
        distances[i][j] =
            Math.min(
                Math.min(distances[i - 1][j] + 1, distances[i][j - 1] + 1),
                distances[i - 1][j - 1] + cost);
      }
    }
    return distances[first.length()][second.length()];
  }

  // Save account settings and trigger preferences
  private void savePreferences() {
    if (controller == null) {
      errorLabel.setText("Controller has not been initialized.");
      return;
    }

    TriggerProfile originalProfile = viewModel.getState().getTriggerProfile();

    if (originalProfile == null) {
      errorLabel.setText("Trigger profile has not loaded.");
      return;
    }

    // Validate optional password fields.
    String newPassword = new String(newPasswordField.getPassword());
    String confirmPassword = new String(confirmPasswordField.getPassword());

    if (!newPassword.isEmpty() || !confirmPassword.isEmpty()) {
      if (newPassword.isEmpty() || confirmPassword.isEmpty()) {
        errorLabel.setText("Please fill in both password fields.");
        return;
      }

      if (!newPassword.equals(confirmPassword)) {
        errorLabel.setText("The passwords do not match.");
        return;
      }
    }

    // Validate username.
    String newUsername = usernameField.getText().trim();

    if (newUsername.isEmpty()) {
      errorLabel.setText("Username cannot be empty.");
      return;
    }

    // Build updated trigger profile.
    TriggerProfile updatedProfile = new TriggerProfile(originalProfile);

    for (TriggerEditor editor : editors.values()) {
      updatedProfile.removePreference(editor.category);
      if (!editor.isTriggerSelected()) {
        continue;
      }
      if (editor.getSeverity() == null) {
        errorLabel.setText(
            "Please select a severity threshold for " + editor.category.getDisplayName() + ".");
        return;
      }

      if (editor.getWarningResponse() == null) {
        errorLabel.setText(
            "Please select a warning response for " + editor.category.getDisplayName() + ".");
        return;
      }

      TriggerPreference preference =
          new TriggerPreference(editor.category, editor.getSeverity(), editor.getWarningResponse());
      preference.selected();
      updatedProfile.addPreference(editor.category, preference);
    }

    String currentUsername = viewModel.getState().getUsername();

    if (currentUsername == null) {
      errorLabel.setText("Your account session is invalid. Please try again.");
      return;
    }

    String selectedProfilePicturePath = null;
    if (selectedProfilePicture != null) {
      selectedProfilePicturePath = selectedProfilePicture.getAbsolutePath();
    }

    errorLabel.setText("");

    // Save account settings and trigger preferences together.
    controller.savePreferences(
        new EditTriggerProfileInputData(
            currentUsername, newUsername, newPassword, selectedProfilePicturePath, updatedProfile));
  }

  private static class PlaceholderTextField extends JTextField {

    private final String placeholder;

    public PlaceholderTextField(int columns, String placeholder) {
      super(columns);
      this.placeholder = placeholder;
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);

      if (getText().isEmpty()) {
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setColor(Color.GRAY);
        g2.setFont(getFont());

        Insets insets = getInsets();

        FontMetrics metrics = g2.getFontMetrics();

        int x = insets.left + 8;
        int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();

        g2.drawString(placeholder, x, y);
        g2.dispose();
      }
    }
  }

  // Circle Profile Component
  private class CircularProfilePicture extends JComponent {
    private BufferedImage image;

    private CircularProfilePicture() {
      setPreferredSize(new Dimension(115, 115));
      setOpaque(false);
    }

    private void setImage(BufferedImage image) {
      this.image = image;
      repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      Graphics2D g2 = (Graphics2D) graphics.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(
          RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

      int diameter = Math.min(getWidth(), getHeight());

      g2.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, diameter, diameter));

      if (image != null) {
        double scale =
            Math.max((double) diameter / image.getWidth(), (double) diameter / image.getHeight());

        int width = (int) (image.getWidth() * scale);
        int height = (int) (image.getHeight() * scale);
        int x = (diameter - width) / 2;
        int y = (diameter - height) / 2;

        g2.drawImage(image, x, y, width, height, null);
      } else {
        g2.setColor(new Color(225, 232, 243));
        g2.fillOval(0, 0, diameter, diameter);
        g2.setColor(navy);
        g2.setFont(new Font("Arial", Font.BOLD, 35));

        FontMetrics metrics = g2.getFontMetrics();
        String initials = "?";

        int textX = (diameter - metrics.stringWidth(initials)) / 2;
        int textY = (diameter - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.drawString(initials, textX, textY);
      }
      g2.dispose();
    }
  }

  // Individual trigger editor
  private static class TriggerEditor extends JPanel {
    private final TriggerCategory category;
    private final JCheckBox selectedCheckBox;
    private final JSlider severitySlider;

    private final JRadioButton showWarningButton = new JRadioButton("Show warning");
    private final JRadioButton skipContentButton = new JRadioButton("Skip content");
    private final JRadioButton muteContentButton = new JRadioButton("Mute content");

    private final JPanel settingsPanel = new JPanel();

    private TriggerEditor(TriggerCategory category, boolean autoDetected) {
      this.category = category;
      setLayout(new BorderLayout(10, 10));
      setBackground(Color.WHITE);
      setBorder(
          BorderFactory.createCompoundBorder(
              BorderFactory.createLineBorder(Color.LIGHT_GRAY),
              BorderFactory.createEmptyBorder(12, 12, 12, 12)));

      selectedCheckBox = new JCheckBox(category.getDisplayName());
      selectedCheckBox.setFont(new Font("Arial", Font.BOLD, 16));

      JPanel heading = new JPanel(new BorderLayout());
      heading.setBackground(Color.WHITE);
      heading.add(selectedCheckBox, BorderLayout.WEST);
      if (autoDetected) {
        final JLabel badge = UiTheme.label(AUTO_DETECTED, Font.BOLD, 12, UiTheme.GREEN);
        badge.setOpaque(true);
        badge.setBackground(UiTheme.GREEN_SOFT);
        badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        heading.add(badge, BorderLayout.EAST);
      }
      add(heading, BorderLayout.NORTH);

      settingsPanel.setLayout(new BoxLayout(settingsPanel, BoxLayout.Y_AXIS));
      settingsPanel.setBackground(Color.WHITE);

      // Severity section
      JPanel severityPanel = new JPanel(new BorderLayout());
      severityPanel.setBackground(Color.WHITE);

      JLabel severityLabel = new JLabel("Severity threshold");
      JLabel helpLabel = new JLabel(" (?)");
      helpLabel.setForeground(Color.BLUE);
      helpLabel.setToolTipText(
          "<html><b>Low:</b> Warn only about major or obvious "
              + "appearances.<br>"
              + "<b>Medium:</b> Warn about noticeable appearances.<br>"
              + "<b>High:</b> Warn about even small or background "
              + "appearances.</html>");

      severityLabel.setToolTipText(helpLabel.getToolTipText());

      JPanel severityHeading = new JPanel(new FlowLayout(FlowLayout.LEFT));
      severityHeading.setBackground(Color.WHITE);
      severityHeading.add(severityLabel);
      severityHeading.add(helpLabel);

      severitySlider = new JSlider(0, 2, 0);
      severitySlider.setMajorTickSpacing(1);
      severitySlider.setPaintTicks(true);
      severitySlider.setPaintLabels(true);
      severitySlider.setSnapToTicks(true);

      java.util.Hashtable<Integer, JLabel> labels = new java.util.Hashtable<>();

      labels.put(0, new JLabel("Low"));
      labels.put(1, new JLabel("Medium"));
      labels.put(2, new JLabel("High"));

      severitySlider.setLabelTable(labels);

      severityPanel.add(severityHeading, BorderLayout.NORTH);

      severityPanel.add(severitySlider, BorderLayout.CENTER);

      // Warning response section
      JPanel warningPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

      warningPanel.setBackground(Color.WHITE);
      warningPanel.add(new JLabel("Warning response:"));

      ButtonGroup warningGroup = new ButtonGroup();
      warningGroup.add(showWarningButton);
      warningGroup.add(skipContentButton);
      warningGroup.add(muteContentButton);
      warningPanel.add(showWarningButton);
      warningPanel.add(skipContentButton);
      warningPanel.add(muteContentButton);

      settingsPanel.add(severityPanel);
      settingsPanel.add(warningPanel);
      add(settingsPanel, BorderLayout.CENTER);

      selectedCheckBox.addActionListener(event -> updateEnabledState());
      updateEnabledState();
    }

    private void updateEnabledState() {
      boolean enabled = selectedCheckBox.isSelected();
      settingsPanel.setEnabled(enabled);

      for (Component component : settingsPanel.getComponents()) {
        setEnabledRecursively(component, enabled);
      }
    }

    private void setEnabledRecursively(Component component, boolean enabled) {
      component.setEnabled(enabled);
      if (component instanceof Container) {
        for (Component child : ((Container) component).getComponents()) {
          setEnabledRecursively(child, enabled);
        }
      }
    }

    private void setSelected() {
      selectedCheckBox.setSelected(true);
      updateEnabledState();
    }

    private boolean isTriggerSelected() {
      return selectedCheckBox.isSelected();
    }

    private void setSeverity(SeverityThreshold severity) {
      if (severity == SeverityThreshold.LOW) {
        severitySlider.setValue(0);
      } else if (severity == SeverityThreshold.MEDIUM) {
        severitySlider.setValue(1);
      } else if (severity == SeverityThreshold.HIGH) {
        severitySlider.setValue(2);
      }
    }

    private SeverityThreshold getSeverity() {
      if (severitySlider.getValue() == 0) {
        return SeverityThreshold.LOW;
      } else if (severitySlider.getValue() == 1) {
        return SeverityThreshold.MEDIUM;
      }
      return SeverityThreshold.HIGH;
    }

    private void setWarningResponse(WarningResponse response) {
      if (response == WarningResponse.SHOW_WARNING) {
        showWarningButton.setSelected(true);
      } else if (response == WarningResponse.SKIP_CONTENT) {
        skipContentButton.setSelected(true);
      } else if (response == WarningResponse.MUTE_CONTENT) {
        muteContentButton.setSelected(true);
      }
    }

    private WarningResponse getWarningResponse() {
      if (showWarningButton.isSelected()) {
        return WarningResponse.SHOW_WARNING;
      } else if (skipContentButton.isSelected()) {
        return WarningResponse.SKIP_CONTENT;
      } else if (muteContentButton.isSelected()) {
        return WarningResponse.MUTE_CONTENT;
      }
      return null;
    }
  }
}
