package view;

import interface_adapter.account.logout.LogoutController;
import interface_adapter.profile_overview.ProfileOverviewController;
import interface_adapter.profile_overview.ProfileOverviewState;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import interface_adapter.profile_overview.ProfileOverviewViewModelListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import use_case.search_movie.MovieResult;

/**
 * The "My Profile" screen (Use Case 5): who is logged in, their trigger preferences, their reviews
 * and their saved movies, laid out like the team's Figma design.
 *
 * <p>Every time the presenter updates the state, {@link #stateChanged()} redraws the screen
 */
public class ProfileOverviewView extends JPanel implements ProfileOverviewViewModelListener {

  static final String NO_PREFERENCES =
          "No trigger preferences yet. " + "Use \"Manage Preferences\" to add some.";
  static final String NO_REVIEWS = "You have not added or reviewed any warnings yet.";
  static final String NO_SAVED_MOVIES = "You have not saved any movies yet.";

  private static final int GAP = 14;
  private static final int AVATAR_SIZE = 96;
  private static final int BADGE_SIZE = 56;
  private static final int VISIBLE_HEIGHT = 650;

  /** Tallest a preference or review list may grow before it scrolls inside its card. */
  static final int LIST_MAX_HEIGHT = 280;

  private final ProfileOverviewViewModel viewModel;

  private final JLabel titleLabel = UiTheme.label("My Profile", Font.BOLD, 24, UiTheme.TEXT);
  private final JLabel messageLabel = UiTheme.label(" ", Font.PLAIN, 13, UiTheme.ERROR);
  private final UiTheme.Avatar avatar = new UiTheme.Avatar(AVATAR_SIZE);
  private final JLabel nameLabel = UiTheme.label(" ", Font.BOLD, 26, Color.WHITE);
  private final JLabel heroSubtitle = UiTheme.label(" ", Font.PLAIN, 14, UiTheme.MUTED_ON_NAVY);
  private final JLabel heroBadge = UiTheme.pill(" ", Color.WHITE, UiTheme.NAVY_LIGHT);
  private final JLabel savedCount = countBadge(UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT);
  private final JLabel reviewCount = countBadge(UiTheme.GREEN, UiTheme.GREEN_SOFT);
  private final JLabel filterCount = countBadge(UiTheme.TEXT, UiTheme.ROW);
  private final JPanel preferenceRows = verticalList();
  private final JPanel reviewRows = verticalList();
  private final JPanel savedMoviesRow = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, 0));
  private final JButton backButton = new JButton("← Back to search");
  private final JButton managePreferencesButton = new JButton("Manage Preferences");
  private final JButton signOutButton = new JButton("Sign Out");

  private ProfileOverviewController profileOverviewController;
  private Consumer<String> movieSelectedAction = movieId -> {};
  private Consumer<String> movieRemovedAction;
  private Runnable managePreferencesAction = () -> {};

  private LogoutController logoutController;

  /** The picture file (and its version) currently drawn in the avatar. */
  private String shownPicture;

  /**
   * Builds the screen and starts listening to the view model.
   *
   * @param viewModel the profile view model this screen draws
   */
  public ProfileOverviewView(ProfileOverviewViewModel viewModel) {
    this.viewModel = viewModel;
    this.viewModel.addListener(this);

    setLayout(new BorderLayout());
    setBackground(UiTheme.PAGE);

    final JPanel page = new WidthTrackingPanel();
    page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
    page.setBackground(UiTheme.PAGE);
    page.setBorder(BorderFactory.createEmptyBorder(20, 28, 28, 28));
    page.add(stretch(buildHeader()));
    page.add(Box.createVerticalStrut(GAP));
    page.add(stretch(buildHero()));
    page.add(Box.createVerticalStrut(GAP));
    page.add(stretch(buildSummaryCards()));
    page.add(Box.createVerticalStrut(GAP));
    page.add(stretch(buildPreferencesAndReviews()));
    page.add(Box.createVerticalStrut(GAP));
    page.add(stretch(buildSavedMovies()));
    page.add(Box.createVerticalStrut(GAP));
    page.add(stretch(buildFooter()));

    final JScrollPane scroll =
            new JScrollPane(
                    page,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    scroll.getViewport().setBackground(UiTheme.PAGE);
    scroll.getVerticalScrollBar().setUnitIncrement(16);
    add(scroll, BorderLayout.CENTER);

    UiTheme.flatButton(backButton, Color.WHITE, UiTheme.NAVY_LIGHT);
    UiTheme.flatButton(signOutButton, UiTheme.NAVY, Color.WHITE);
    add(new TopBar("Trigger Warning", backButton, signOutButton), BorderLayout.NORTH);
    UiTheme.flatButton(managePreferencesButton, UiTheme.NAVY, Color.WHITE);

    backButton.addActionListener(
            event -> {
              if (profileOverviewController != null) {
                profileOverviewController.switchToSearchView();
              }
            });
    managePreferencesButton.addActionListener(event -> managePreferencesAction.run());
    signOutButton.addActionListener(
            event -> {
              if (logoutController != null) {
                logoutController.execute();
              }
            });
    addComponentListener(
            new ComponentAdapter() {
              @Override
              public void componentShown(ComponentEvent event) {
                if (profileOverviewController != null) {
                  profileOverviewController.execute();
                }
              }
            });
  }

  private JPanel buildHeader() {
    final JPanel header = new JPanel(new BorderLayout(GAP, 4));
    header.setOpaque(false);
    header.add(titleLabel, BorderLayout.CENTER);
    header.add(messageLabel, BorderLayout.SOUTH);
    return header;
  }

  /** Navy card with the avatar, the username and the "Manage Preferences" box. */
  private JPanel buildHero() {
    final UiTheme.RoundedPanel hero =
            new UiTheme.RoundedPanel(new BorderLayout(24, 0), UiTheme.NAVY, UiTheme.RADIUS, 24);
    hero.add(avatar, BorderLayout.WEST);

    final JPanel identity = verticalList();
    identity.add(Box.createVerticalGlue());
    identity.add(nameLabel);
    identity.add(Box.createVerticalStrut(6));
    identity.add(heroSubtitle);
    identity.add(Box.createVerticalStrut(12));
    identity.add(heroBadge);
    identity.add(Box.createVerticalGlue());
    hero.add(identity, BorderLayout.CENTER);

    final UiTheme.RoundedPanel manage =
            new UiTheme.RoundedPanel(new BorderLayout(0, 8), UiTheme.NAVY_LIGHT, 14, 16);
    manage.add(
            UiTheme.label("✓ Your protection settings", Font.BOLD, 14, Color.WHITE),
            BorderLayout.NORTH);
    manage.add(
            UiTheme.label(
                    "<html>Choose what to be warned about<br>and how each warning " + "behaves.</html>",
                    Font.PLAIN,
                    13,
                    UiTheme.MUTED_ON_NAVY),
            BorderLayout.CENTER);
    final JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    buttonRow.setOpaque(false);
    buttonRow.add(managePreferencesButton);
    manage.add(buttonRow, BorderLayout.SOUTH);
    hero.add(manage, BorderLayout.EAST);
    return hero;
  }

  /** Three white cards with a number each: saved movies, reviews, active filters. */
  private JPanel buildSummaryCards() {
    final JPanel row = new JPanel(new GridLayout(1, 3, GAP, 0));
    row.setOpaque(false);
    row.add(summaryCard(savedCount, "SAVED MOVIES", "Movies you kept for later"));
    row.add(summaryCard(reviewCount, "MY ACTIVITY", "Warnings added and reviewed"));
    row.add(summaryCard(filterCount, "ACTIVE FILTERS", "Your trigger preferences"));
    return row;
  }

  private static JPanel summaryCard(JLabel number, String title, String subtitle) {
    final UiTheme.RoundedPanel card = UiTheme.card(new BorderLayout(14, 0));
    card.add(number, BorderLayout.WEST);
    final JPanel text = verticalList();
    text.add(Box.createVerticalGlue());
    text.add(UiTheme.label(title, Font.BOLD, 11, UiTheme.MUTED));
    text.add(Box.createVerticalStrut(4));
    text.add(UiTheme.label(subtitle, Font.PLAIN, 14, UiTheme.TEXT));
    text.add(Box.createVerticalGlue());
    card.add(text, BorderLayout.CENTER);
    return card;
  }

  private JPanel buildPreferencesAndReviews() {
    final JPanel row = new JPanel(new GridLayout(1, 2, GAP, 0));
    row.setOpaque(false);
    preferenceRows.setName("preferenceRows");
    reviewRows.setName("reviewRows");
    row.add(
            listCard("My trigger preferences", "What you asked to be protected from", preferenceRows));
    row.add(listCard("My warnings & reviews", "What you added and checked", reviewRows));
    return row;
  }

  private static JPanel listCard(String title, String subtitle, JPanel rows) {
    final UiTheme.RoundedPanel card = UiTheme.card(new BorderLayout(0, 12));
    final JPanel heading = verticalList();
    heading.add(UiTheme.label(title, Font.BOLD, 18, UiTheme.TEXT));
    heading.add(Box.createVerticalStrut(2));
    heading.add(UiTheme.label(subtitle, Font.PLAIN, 12, UiTheme.MUTED));
    card.add(heading, BorderLayout.NORTH);
    card.add(boundedList(rows), BorderLayout.CENTER);
    return card;
  }

  /**
   * Caps a list at {@link #LIST_MAX_HEIGHT}, so a user with many reviews or preferences gets a
   * scroll bar inside the card instead of an endlessly long profile page.
   */
  private static JScrollPane boundedList(JPanel rows) {
    final BoundedListView view = new BoundedListView(rows);
    final JScrollPane scroll =
            new JScrollPane(
                    view,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    // A long list keeps the wheel to itself; a short list without a scroll bar passes it on.
    scroll.addMouseWheelListener(
            event -> {
              final JScrollBar bar = scroll.getVerticalScrollBar();
              final Component page = SwingUtilities.getAncestorOfClass(JScrollPane.class, scroll);
              if (page != null && !bar.isVisible()) {
                page.dispatchEvent(SwingUtilities.convertMouseEvent(scroll, event, page));
              }
            });
    return scroll;
  }

  private JPanel buildSavedMovies() {
    final UiTheme.RoundedPanel card = UiTheme.card(new BorderLayout(0, 12));
    card.add(UiTheme.label("★ Saved movies", Font.BOLD, 18, UiTheme.TEXT), BorderLayout.NORTH);
    savedMoviesRow.setOpaque(false);
    final JScrollPane strip =
            new JScrollPane(
                    savedMoviesRow,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
    strip.setBorder(BorderFactory.createEmptyBorder());
    strip.setOpaque(false);
    strip.getViewport().setOpaque(false);
    // The wheel scrolls the page; shift-wheel or a sideways swipe scrolls the saved movies.
    strip.setWheelScrollingEnabled(false);
    strip.addMouseWheelListener(
            event -> {
              final JScrollBar sideways = strip.getHorizontalScrollBar();
              if (event.isShiftDown() && sideways.isVisible()) {
                final double step = event.getPreciseWheelRotation() * event.getScrollAmount() * 16;
                sideways.setValue(sideways.getValue() + (int) Math.round(step));
                return;
              }
              final Component page = SwingUtilities.getAncestorOfClass(JScrollPane.class, strip);
              if (page != null) {
                page.dispatchEvent(SwingUtilities.convertMouseEvent(strip, event, page));
              }
            });
    card.add(strip, BorderLayout.CENTER);
    return card;
  }

  private static JPanel buildFooter() {
    final UiTheme.RoundedPanel footer =
            new UiTheme.RoundedPanel(new BorderLayout(), UiTheme.GREEN_SOFT, 12, 12);
    footer.add(
            UiTheme.label(
                    "✓  Your account. Your comfort. You can change your trigger "
                            + "preferences and saved movies at any time.",
                    Font.PLAIN,
                    13,
                    UiTheme.TEXT),
            BorderLayout.CENTER);
    return footer;
  }

  @Override
  public void stateChanged() {
    final ProfileOverviewState state = viewModel.getState();
    titleLabel.setText("My Profile — " + state.getUsername());

    if (state.getErrorMessage() != null) {
      messageLabel.setText(state.getErrorMessage());
      messageLabel.setForeground(UiTheme.ERROR);
    } else {
      messageLabel.setText(" ");
    }

    final List<String> preferences = state.getTriggerPreferences();
    nameLabel.setText(textOrSpace(state.getUsername()));
    avatar.setText(initials(state.getUsername()));
    showPicture(state.getProfilePicturePath());
    heroSubtitle.setText(
            preferences.size() + " active trigger " + (preferences.size() == 1 ? "filter" : "filters"));
    heroBadge.setText(preferences.isEmpty() ? "Set up your filters" : "✓ Personalized profile");
    savedCount.setText(String.valueOf(state.getSavedMovies().size()));
    reviewCount.setText(String.valueOf(state.getReviews().size()));
    filterCount.setText(String.valueOf(preferences.size()));

    fillPreferences(preferences);
    fillReviews(state.getReviews());

    savedMoviesRow.removeAll();
    if (state.getSavedMovies().isEmpty()) {
      savedMoviesRow.add(new JLabel(NO_SAVED_MOVIES));
    }
    for (MovieResult movie : state.getSavedMovies()) {
      savedMoviesRow.add(new MovieCardPanel(movie, movieSelectedAction, movieRemovedAction));
    }
    savedMoviesRow.revalidate();
    savedMoviesRow.repaint();
  }

  /**
   * Shows the user's photo in the avatar, or the initials when there is none. The file is read
   * again only when it changed, so redrawing the page stays cheap.
   *
   * @param path where the picture is stored, or null
   */
  private void showPicture(String path) {
    if (path == null) {
      shownPicture = null;
      avatar.setImage(null);
      return;
    }
    final File file = new File(path);
    final String version = path + "@" + file.lastModified();
    if (version.equals(shownPicture)) {
      return;
    }
    try {
      avatar.setImage(ImageIO.read(file));
      shownPicture = version;
    } catch (IOException exception) {
      avatar.setImage(null);
      shownPicture = null;
    }
  }

  /** One pale row per preference. */
  private void fillPreferences(List<String> preferences) {
    preferenceRows.removeAll();
    if (preferences.isEmpty()) {
      preferenceRows.add(UiTheme.label(NO_PREFERENCES, Font.PLAIN, 13, UiTheme.MUTED));
    }
    for (String summary : preferences) {
      final String[] parts = splitPreference(summary);
      JLabel action = null;
      if (!parts[2].isEmpty()) {
        final boolean warnOnly = parts[2].toLowerCase(Locale.ROOT).contains("warn");
        action = UiTheme.pill(parts[2], warnOnly ? UiTheme.GREEN : UiTheme.BLUE_TEXT, Color.WHITE);
      }
      preferenceRows.add(listRow(parts[0], parts[1], action));
      preferenceRows.add(Box.createVerticalStrut(8));
    }
    preferenceRows.revalidate();
    preferenceRows.repaint();
  }

  /** One pale row per review. */
  private void fillReviews(List<String> reviews) {
    reviewRows.removeAll();
    if (reviews.isEmpty()) {
      reviewRows.add(UiTheme.label(NO_REVIEWS, Font.PLAIN, 13, UiTheme.MUTED));
    }
    for (String review : reviews) {
      final String[] parts = splitReview(review);
      reviewRows.add(listRow(parts[1], parts[0], null));
      reviewRows.add(Box.createVerticalStrut(8));
    }
    reviewRows.revalidate();
    reviewRows.repaint();
  }

  private static JPanel listRow(String title, String subtitle, JComponent trailing) {
    final UiTheme.RoundedPanel row =
            new UiTheme.RoundedPanel(new BorderLayout(10, 0), UiTheme.ROW, 12, 10);
    final JPanel text = verticalList();
    text.add(UiTheme.label(title, Font.BOLD, 14, UiTheme.TEXT));
    if (!subtitle.isEmpty()) {
      text.add(Box.createVerticalStrut(2));
      text.add(UiTheme.label(subtitle, Font.PLAIN, 12, UiTheme.MUTED));
    }
    row.add(text, BorderLayout.CENTER);
    if (trailing != null) {
      final JPanel holder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
      holder.setOpaque(false);
      holder.add(trailing);
      row.add(holder, BorderLayout.EAST);
    }
    row.setAlignmentX(Component.LEFT_ALIGNMENT);
    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
    return row;
  }

  /**
   * Splits a preference summary such as {@code "Violence: Medium threshold, show warning"} into its
   * name, threshold and action. Text that does not follow that shape is kept whole as the name, so
   * nothing the data layer sends is ever lost.
   *
   * @param summary one preference summary from the state
   * @return three parts: name, threshold text, action text (missing parts are empty)
   */
  static String[] splitPreference(String summary) {
    final int colon = summary.indexOf(':');
    if (colon < 0) {
      return new String[] {summary.trim(), "", ""};
    }
    final String name = summary.substring(0, colon).trim();
    final String rest = summary.substring(colon + 1).trim();
    final int comma = rest.indexOf(',');
    if (comma < 0) {
      return new String[] {name, rest, ""};
    }
    final String action = rest.substring(comma + 1).trim();
    return new String[] {name, rest.substring(0, comma).trim(), capitalize(action)};
  }

  /**
   * Splits a review such as {@code "Scream (1996): the warning was accurate"} into the movie and
   * what was said. A review without a colon is kept whole.
   *
   * @param review one review from the state
   * @return two parts: movie (may be empty) and review text
   */
  static String[] splitReview(String review) {
    final int colon = review.indexOf(':');
    if (colon <= 0) {
      return new String[] {"", review.trim()};
    }
    return new String[] {
            review.substring(0, colon).trim(), capitalize(review.substring(colon + 1).trim())
    };
  }

  /**
   * Returns up to two capital letters for the avatar, e.g. "seph" gives "S" and "alex morgan" gives
   * "AM".
   *
   * @param username the username
   * @return the initials, or "?" when there is no name
   */
  static String initials(String username) {
    if (username == null || username.isBlank()) {
      return "?";
    }
    final StringBuilder letters = new StringBuilder();
    for (String word : username.trim().split("[\\s._-]+")) {
      if (!word.isEmpty() && letters.length() < 2) {
        letters.append(Character.toUpperCase(word.charAt(0)));
      }
    }
    return letters.toString();
  }

  private static String capitalize(String text) {
    if (text.isEmpty()) {
      return text;
    }
    return Character.toUpperCase(text.charAt(0)) + text.substring(1);
  }

  private static String textOrSpace(String text) {
    if (text == null || text.isEmpty()) {
      return " ";
    }
    return text;
  }

  private static JLabel countBadge(Color foreground, Color background) {
    final JLabel badge = UiTheme.roundedLabel("0", foreground, background, 16);
    badge.setFont(UiTheme.font(Font.BOLD, 22));
    badge.setPreferredSize(new Dimension(BADGE_SIZE, BADGE_SIZE));
    return badge;
  }

  private static JPanel verticalList() {
    final JPanel panel = new JPanel();
    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
    panel.setOpaque(false);
    return panel;
  }

  private static <T extends JComponent> T stretch(T component) {
    component.setAlignmentX(Component.LEFT_ALIGNMENT);
    component.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
    return component;
  }

  public String getViewName() {
    return ProfileOverviewViewModel.VIEW_NAME;
  }

  public void setProfileOverviewController(ProfileOverviewController controller) {
    this.profileOverviewController = controller;
  }

  public void setMovieSelectedAction(Consumer<String> action) {
    this.movieSelectedAction = action;
  }

  /**
   * Supplies the saved-movie removal action without changing other profile actions.
   *
   * <ul>
   *   <li>Input: the movie composition root supplies a callback for a saved provider ID.
   *   <li>Action: retains the callback used by saved cards' Remove buttons.
   *   <li>Output: removal requests reach the saved-movie controller.
   * </ul>
   *
   * <p>SOLID: OCP extends the profile through a callback. Pattern: Observer action listener.
   *
   * @param action removal callback supplied by the movie feature
   */
  public void setMovieRemovedAction(Consumer<String> action) {
    this.movieRemovedAction = action;
  }

  public void setManagePreferencesAction(Runnable action) {
    this.managePreferencesAction = action;
  }

  public void setLogoutController(LogoutController logoutController) {
    this.logoutController = logoutController;
  }

  /** A list that fits its card's width and asks for at most {@link #LIST_MAX_HEIGHT} pixels. */
  private static final class BoundedListView extends JPanel implements Scrollable {

    private static final long serialVersionUID = 1L;

    BoundedListView(JPanel rows) {
      super(new BorderLayout());
      setOpaque(false);
      add(rows, BorderLayout.NORTH);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      final Dimension size = getPreferredSize();
      return new Dimension(size.width, Math.min(size.height, LIST_MAX_HEIGHT));
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
      return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
      return visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }

  /** A page that always fits the window's width, so the cards resize with the window. */
  private static final class WidthTrackingPanel extends JPanel implements Scrollable {

    private static final long serialVersionUID = 1L;

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return new Dimension(getPreferredSize().width, VISIBLE_HEIGHT);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
      return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
      return visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }
}