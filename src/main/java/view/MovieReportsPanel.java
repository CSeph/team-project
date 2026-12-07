package view;

import entity.movie.MovieWarning;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

/**
 * Displays external Does the Dog Die reports for a selected movie using Swing components.
 *
 * <ul>
 *   <li>Input: immutable report values supplied by the metadata panel or another parent view.
 *   <li>Action: renders report rows and opens complete descriptions on a double-click.
 *   <li>Output: readable table cells and a wrapped description dialog for the viewer.
 * </ul>
 *
 * <p>SOLID — SRP: this component owns report presentation independently of movie retrieval. Pattern
 * — Composite: labels, a table, and a scroll pane form one reusable Swing child panel.
 */
public final class MovieReportsPanel extends JPanel {
  private static final int GAP = 12;
  private final DefaultTableModel warnings =
      new DefaultTableModel(
          new String[] {"Trigger", "Start", "Safe Resume", "Severity", "Description"}, 0) {
        /**
         * Keeps provider reports read-only within the Composite table child.
         *
         * <ul>
         *   <li>Input: row and column coordinates supplied by Swing's table editor.
         *   <li>Action: rejects cell editing to retain the report display's SRP.
         *   <li>Output: {@code false} is returned to Swing.
         * </ul>
         */
        @Override
        public boolean isCellEditable(int row, int column) {
          return false;
        }
      };
  private final JTable reports = new JTable(warnings);
  private final BiConsumer<String, String> descriptionViewer;

  /**
   * Builds a reports component that owns its description dialog.
   *
   * <ul>
   *   <li>Input: construction is requested by a parent Swing view.
   *   <li>Action: assembles the table and report-reading controls.
   *   <li>Output: the Composite panel can be embedded in the parent's layout.
   * </ul>
   *
   * <p>SOLID — SRP: constructing this view does not fetch or modify reports. Pattern — Composite:
   * child widgets are presented as one panel.
   */
  public MovieReportsPanel() {
    this(null);
  }

  /**
   * Builds the same report view with a caller-provided description destination.
   *
   * <ul>
   *   <li>Input: a parent or test supplies a description callback, or null for a dialog.
   *   <li>Action: configures read-only report columns and double-click handling.
   *   <li>Output: report selections go to the callback or the default dialog.
   * </ul>
   *
   * <p>SOLID — OCP: a caller can replace description presentation without changing the table.
   * Pattern — Composite: the table is a child of the reusable report panel.
   *
   * @param descriptionViewer receives the selected trigger name and full description
   */
  MovieReportsPanel(BiConsumer<String, String> descriptionViewer) {
    this.descriptionViewer =
        descriptionViewer == null ? this::showDescriptionDialog : descriptionViewer;
    setLayout(new BorderLayout());
    setName("movieReportsPanel");
    reports.setName("triggerReports");
    reports.setFillsViewportHeight(true);
    reports.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
    reports.setToolTipText("Double-Click A Description To Read The Full Report.");
    reports.getColumnModel().getColumn(0).setPreferredWidth(240);
    reports.getColumnModel().getColumn(4).setPreferredWidth(500);
    reports.getColumnModel().getColumn(4).setMinWidth(200);
    reports.getAccessibleContext().setAccessibleName("Reported trigger times and descriptions");
    reports.addMouseListener(
        new MouseAdapter() {
          /**
           * Routes a Swing event to the Composite component's description-selection handler.
           *
           * <ul>
           *   <li>Input: Swing supplies the mouse event.
           *   <li>Action: delegates selection handling while retaining the listener's SRP.
           *   <li>Output: a valid description double-click reaches the configured viewer.
           * </ul>
           */
          @Override
          public void mouseClicked(MouseEvent event) {
            openReportDescription(event);
          }
        });
    final JPanel heading = new JPanel();
    heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
    heading.setOpaque(false);
    final JLabel title = UiTheme.label("Does the Dog Die? Reports", Font.BOLD, 19f, UiTheme.NAVY);
    final JLabel subtitle =
        UiTheme.label(
            "External trigger reports from Does the Dog Die", Font.PLAIN, 13f, UiTheme.MUTED);
    title.setAlignmentX(LEFT_ALIGNMENT);
    subtitle.setAlignmentX(LEFT_ALIGNMENT);
    heading.add(title);
    heading.add(Box.createVerticalStrut(4));
    heading.add(subtitle);
    heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
    add(heading, BorderLayout.NORTH);
    reports.setRowHeight(28);
    reports.setBackground(UiTheme.CARD);
    reports.setForeground(UiTheme.TEXT);
    reports.setSelectionBackground(UiTheme.BLUE_SOFT);
    reports.setSelectionForeground(UiTheme.TEXT);
    reports.setFont(UiTheme.font(Font.PLAIN, 13f));
    reports.getTableHeader().setFont(UiTheme.font(Font.BOLD, 12f));
    reports.setGridColor(new java.awt.Color(232, 236, 243));
    setBackground(UiTheme.CARD);
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new java.awt.Color(220, 226, 236)),
            BorderFactory.createEmptyBorder(UiTheme.PAD, UiTheme.PAD, UiTheme.PAD, UiTheme.PAD)));
    add(new JScrollPane(reports), BorderLayout.CENTER);
  }

  /**
   * Replaces the report rows without changing the parent movie's state.
   *
   * <ul>
   *   <li>Input: the parent supplies the selected movie's reports; null clears the table.
   *   <li>Action: renders an immutable snapshot on Swing's event-dispatch thread.
   *   <li>Output: rows and fitted short columns appear in the report table.
   * </ul>
   *
   * <p>SOLID — SRP: this operation renders reports without retrieving movie metadata. Pattern —
   * Composite: the parent updates the report panel as a single child.
   *
   * @param values report values received from the movie presentation state
   */
  public void setReports(List<MovieWarning> values) {
    final List<MovieWarning> snapshot = values == null ? List.of() : List.copyOf(values);
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(() -> setReports(snapshot));
      return;
    }
    warnings.setRowCount(0);
    for (MovieWarning warning : snapshot) {
      warnings.addRow(
          new Object[] {
            warning.getTopicName(),
            time(warning.getStartMillis()),
            time(warning.getEndMillis()),
            warning.getSeverity() == null ? "-" : warning.getSeverity(),
            warning.getDescription()
          });
    }
    fitReportColumns();
  }

  /**
   * Sizes compact columns according to their actual fonts and displayed values.
   *
   * <ul>
   *   <li>Input: headers, report rows, and fonts already held by the Swing table.
   *   <li>Action: measures the start, resume, and severity columns with padding.
   *   <li>Output: short columns fit their contents and leave room for descriptions.
   * </ul>
   *
   * <p>SOLID — SRP: width calculation is isolated from row selection and dialog creation. Pattern —
   * Composite role: adjusts the table child without affecting its parent.
   */
  private void fitReportColumns() {
    final FontMetrics headers =
        reports.getTableHeader().getFontMetrics(reports.getTableHeader().getFont());
    final FontMetrics cells = reports.getFontMetrics(reports.getFont());
    for (int index = 1; index <= 3; index++) {
      final TableColumn column =
          reports.getColumnModel().getColumn(reports.convertColumnIndexToView(index));
      final int minimum = headers.stringWidth(warnings.getColumnName(index)) + 24;
      int width = minimum;
      for (int row = 0; row < warnings.getRowCount(); row++) {
        width = Math.max(width, cells.stringWidth(warnings.getValueAt(row, index).toString()) + 24);
      }
      column.setMaxWidth(Integer.MAX_VALUE);
      column.setMinWidth(minimum);
      column.setMaxWidth(width);
      column.setPreferredWidth(width);
      column.setWidth(width);
    }
  }

  /**
   * Resolves a double-click against the table's model rather than its visible sort order.
   *
   * <ul>
   *   <li>Input: a mouse event received from the table's Swing listener.
   *   <li>Action: accepts only left double-clicks in the description column.
   *   <li>Output: the selected trigger and full description go to the configured viewer.
   * </ul>
   *
   * <p>SOLID — SRP: click interpretation is separate from displaying the resulting text. Pattern —
   * Composite role: translates events from the table child.
   *
   * @param event click event raised by Swing
   */
  private void openReportDescription(MouseEvent event) {
    if (event.getClickCount() != 2 || !SwingUtilities.isLeftMouseButton(event)) {
      return;
    }
    final int row = reports.rowAtPoint(event.getPoint());
    final int column = reports.columnAtPoint(event.getPoint());
    if (row >= 0 && column >= 0 && reports.convertColumnIndexToModel(column) == 4) {
      final int modelRow = reports.convertRowIndexToModel(row);
      descriptionViewer.accept(
          warnings.getValueAt(modelRow, 0).toString(), warnings.getValueAt(modelRow, 4).toString());
    }
  }

  /**
   * Opens a complete, wrapped description in a Swing dialog owned by this report view.
   *
   * <ul>
   *   <li>Input: trigger and description text from the selected report row.
   *   <li>Action: creates a modal viewer with Close and Escape actions.
   *   <li>Output: the user reads the complete text without horizontal scrolling.
   * </ul>
   *
   * <p>SOLID — SRP: the dialog only presents report text and never edits provider data. Pattern —
   * Composite: the dialog groups a text viewer and its close controls.
   *
   * @param trigger selected trigger name used in the dialog title
   * @param text complete selected report description
   */
  private void showDescriptionDialog(String trigger, String text) {
    final JDialog dialog =
        new JDialog(
            SwingUtilities.getWindowAncestor(this),
            "Report Description: " + trigger,
            Dialog.ModalityType.DOCUMENT_MODAL);
    dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    final JPanel content = descriptionContent(text);
    final JButton close = new JButton("Close");
    close.addActionListener(event -> dialog.dispose());
    final JPanel actions = new JPanel();
    actions.add(close);
    content.add(actions, BorderLayout.SOUTH);
    dialog.setContentPane(content);
    dialog.getRootPane().setDefaultButton(close);
    dialog
        .getRootPane()
        .registerKeyboardAction(
            event -> dialog.dispose(),
            KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    dialog.setPreferredSize(new Dimension(680, 480));
    dialog.setMinimumSize(new Dimension(400, 250));
    dialog.pack();
    dialog.setLocationRelativeTo(this);
    dialog.setVisible(true);
  }

  /**
   * Builds the reusable description content separately from its native dialog window.
   *
   * <ul>
   *   <li>Input: report text supplied by the selection handler or a headless test.
   *   <li>Action: creates a read-only, word-wrapped text area with vertical scrolling.
   *   <li>Output: a Swing panel goes to the dialog or embedding caller.
   * </ul>
   *
   * <p>SOLID — SRP: text content can be verified without constructing a window. Pattern —
   * Composite: a text area and scroll pane are exposed as one panel.
   *
   * @param text complete report text, or null for a missing-description placeholder
   * @return a panel containing the complete description
   */
  static JPanel descriptionContent(String text) {
    final JPanel panel = new JPanel(new BorderLayout(GAP, GAP));
    panel.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    final JTextArea area = new JTextArea(5, 40);
    area.setName("fullTriggerDescription");
    area.setEditable(false);
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    area.setText(text == null || text.isBlank() ? "No Description Available." : text);
    area.setCaretPosition(0);
    final JScrollPane scroll =
        new JScrollPane(
            area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    panel.add(scroll, BorderLayout.CENTER);
    return panel;
  }

  /**
   * Formats an available report time for display.
   *
   * <ul>
   *   <li>Input: milliseconds from a report value.
   *   <li>Action: formats elapsed hours, minutes, and seconds or a missing-value dash.
   *   <li>Output: the formatted text goes to the table row.
   * </ul>
   *
   * <p>SOLID — SRP: time formatting remains independent of report selection. Pattern — Composite
   * role: supplies presentation text for a table child.
   *
   * @param millis elapsed movie time in milliseconds, or null if unavailable
   * @return elapsed time text or a dash
   */
  private static String time(Long millis) {
    if (millis == null) {
      return "-";
    }
    final long seconds = millis / 1000;
    return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
  }
}
