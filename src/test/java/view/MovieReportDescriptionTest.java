package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.movie.Movie;
import entity.movie.MovieWarning;
import interface_adapter.movie_details.MovieMetadataViewModel;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.table.TableColumn;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("integration")
class MovieReportDescriptionTest {
  /** The details page now shows the trigger timeline instead of the Does the Dog Die table. */
  private static final String TABLE_REPLACED_BY_TIMELINE =
      "The details page shows TriggerTimelinePanel instead of the reports table";

  /**
   * Checks behavior with a long Unicode report description containing newlines, quotes, and
   * HTML-like text.
   *
   * <ul>
   *   <li>Input: a long Unicode report description containing newlines, quotes, and HTML-like text.
   *   <li>Action: left-double-click its description cell.
   *   <li>Output: the injected viewer receives the full original text and matching trigger label.
   * </ul>
   */
  @Test
  @Disabled(TABLE_REPLACED_BY_TIMELINE)
  void leftDoubleClickPassesTheCompleteDescriptionAndTriggerToTheInjectedViewer() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final String description =
              "<html>Keep this plain text</html>\n犬 and a quote \" here. "
                  + "A long description wraps without truncation. ".repeat(100)
                  + "THE FINAL WORDS";
          final AtomicReference<String> title = new AtomicReference<>();
          final AtomicReference<String> text = new AtomicReference<>();
          final MovieMetadataPanel panel =
              panel(
                  List.of(report("1", "Animal harm", description)),
                  (trigger, fullText) -> {
                    title.set(trigger);
                    text.set(fullText);
                  });
          final JTable table = table(panel);
          click(table, 0, table.convertColumnIndexToView(4), 2, MouseEvent.BUTTON1);
          assertNotNull(title.get());
          assertTrue(title.get().contains("Animal harm"));
          assertEquals(description, text.get());
        });
  }

  /**
   * Checks behavior with one report row and an observed description-viewer callback.
   *
   * <ul>
   *   <li>Input: one report row and an observed description-viewer callback.
   *   <li>Action: single-click, use other mouse buttons, or double-click other columns before a
   *       valid click.
   *   <li>Output: only a left double-click in the description column opens the viewer.
   * </ul>
   */
  @Test
  @Disabled(TABLE_REPLACED_BY_TIMELINE)
  void singleRightAndOtherColumnClicksDoNotOpenDescriptions() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final AtomicInteger opened = new AtomicInteger();
          final MovieMetadataPanel panel =
              panel(
                  List.of(report("1", "Trigger", "description")),
                  (trigger, text) -> opened.incrementAndGet());
          final JTable table = table(panel);
          click(table, 0, 4, 1, MouseEvent.BUTTON1);
          click(table, 0, 4, 2, MouseEvent.BUTTON3);
          click(table, 0, 4, 2, MouseEvent.BUTTON2);
          for (int column = 0; column < 4; column++) {
            click(table, 0, column, 2, MouseEvent.BUTTON1);
          }
          assertEquals(0, opened.get());
          click(table, 0, 4, 2, MouseEvent.BUTTON1);
          assertEquals(1, opened.get());
        });
  }

  /**
   * Checks behavior with an empty report table and clicks outside populated cells.
   *
   * <ul>
   *   <li>Input: an empty report table and clicks outside populated cells.
   *   <li>Action: dispatch left double-clicks in blank rows and beyond table bounds.
   *   <li>Output: no viewer opens and no exception is thrown.
   * </ul>
   */
  @Test
  @Disabled(TABLE_REPLACED_BY_TIMELINE)
  void emptyTableAndBlankAreasDoNotOpenOrThrow() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final AtomicInteger opened = new AtomicInteger();
          final MovieMetadataPanel panel =
              panel(List.of(), (trigger, text) -> opened.incrementAndGet());
          final JTable table = table(panel);
          event(table, 20, 10, 2, MouseEvent.BUTTON1);
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel populated =
              new MovieMetadataPanel(model, id -> {}, (trigger, text) -> opened.incrementAndGet());
          model.showMovie(movie(List.of(report("1", "Trigger", "description"))));
          final JTable populatedTable = table(populated);
          final Rectangle description = populatedTable.getCellRect(0, 4, true);
          event(
              populatedTable,
              description.x + 2,
              populatedTable.getRowHeight() + 20,
              2,
              MouseEvent.BUTTON1);
          event(populatedTable, populatedTable.getWidth() + 20, 4, 2, MouseEvent.BUTTON1);
          assertEquals(0, opened.get());
        });
  }

  /**
   * Checks behavior with two reports with sorted rows and the description column moved.
   *
   * <ul>
   *   <li>Input: two reports with sorted rows and the description column moved.
   *   <li>Action: double-click visible descriptions and then a non-description cell.
   *   <li>Output: view coordinates resolve to the correct model text and other columns remain
   *       ignored.
   * </ul>
   */
  @Test
  @Disabled(TABLE_REPLACED_BY_TIMELINE)
  void sortedRowsAndReorderedColumnsResolveTheCorrectModelDescription() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final AtomicReference<String> selected = new AtomicReference<>();
          final MovieMetadataPanel panel =
              panel(
                  List.of(
                      report("1", "Zebra", "zebra description"),
                      report("2", "Alpha", "alpha description")),
                  (trigger, text) -> selected.set(trigger + ":" + text));
          final JTable table = table(panel);
          table.setAutoCreateRowSorter(true);
          table.getRowSorter().toggleSortOrder(0);
          table.moveColumn(table.convertColumnIndexToView(4), 0);
          table.doLayout();
          assertEquals("Alpha", table.getValueAt(0, table.convertColumnIndexToView(0)));
          click(table, 0, 0, 2, MouseEvent.BUTTON1);
          assertNotNull(selected.get());
          assertTrue(selected.get().contains("Alpha"));
          assertTrue(selected.get().endsWith("alpha description"));
          selected.set(null);
          click(table, 1, 0, 2, MouseEvent.BUTTON1);
          assertNotNull(selected.get());
          assertTrue(selected.get().contains("Zebra"));
          assertTrue(selected.get().endsWith("zebra description"));
          selected.set(null);
          click(table, 0, table.convertColumnIndexToView(0), 2, MouseEvent.BUTTON1);
          assertNull(selected.get());
        });
  }

  /**
   * Checks behavior with null, blank, multiline Unicode, short, and HTML-like descriptions.
   *
   * <ul>
   *   <li>Input: null, blank, multiline Unicode, short, and HTML-like descriptions.
   *   <li>Action: construct the reusable full-description content.
   *   <li>Output: text or the empty placeholder appears in a read-only wrapped area without
   *       horizontal scrolling.
   * </ul>
   *
   * @param text description value supplied by the fixture
   */
  @ParameterizedTest
  @NullSource
  @ValueSource(
      strings = {
        "",
        " \t ",
        "Short description",
        "First line\nSecond line 犬",
        "<html>plain</html>"
      })
  void descriptionContentPreservesTextAndUsesReadOnlyWordWrappingWithoutHorizontalScroll(
      String text) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final JPanel content = MovieMetadataPanel.descriptionContent(text);
          final JTextArea area =
              (JTextArea)
                  MovieMetadataPanelIntegrationTest.named(content, "fullTriggerDescription");
          assertNotNull(area);
          assertEquals(
              text == null || text.isBlank() ? "No Description Available." : text, area.getText());
          assertFalse(area.isEditable());
          assertTrue(area.getLineWrap());
          assertTrue(area.getWrapStyleWord());
          final JScrollPane scroll = first(content, JScrollPane.class);
          assertNotNull(scroll);
          assertEquals(
              JScrollPane.HORIZONTAL_SCROLLBAR_NEVER, scroll.getHorizontalScrollBarPolicy());
          assertTrue(scroll.getVerticalScrollBarPolicy() != JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        });
  }

  /**
   * Checks behavior with a description consisting of hundreds of repeated sentences and a final
   * marker.
   *
   * <ul>
   *   <li>Input: a description consisting of hundreds of repeated sentences and a final marker.
   *   <li>Action: lay out the full-description panel in a narrow viewport.
   *   <li>Output: the complete document and ending remain available without horizontal scrolling.
   * </ul>
   */
  @Test
  void longDescriptionRemainsFullyAvailableInTheWrappedViewerContent() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final String text = "Word wrapping keeps each detail readable. ".repeat(500) + "END";
          final JPanel content = MovieMetadataPanel.descriptionContent(text);
          final JTextArea area =
              (JTextArea)
                  MovieMetadataPanelIntegrationTest.named(content, "fullTriggerDescription");
          content.setSize(420, 240);
          layout(content);
          assertEquals(text.length(), area.getDocument().getLength());
          assertTrue(area.getText().endsWith("END"));
          assertEquals(
              JScrollPane.HORIZONTAL_SCROLLBAR_NEVER,
              first(content, JScrollPane.class).getHorizontalScrollBarPolicy());
        });
  }

  /**
   * Checks behavior with small and large table fonts with long time/severity values.
   *
   * <ul>
   *   <li>Input: small and large table fonts with long time/severity values.
   *   <li>Action: render reports and measure header/cell widths.
   *   <li>Output: short columns retain padded fitting widths while the description column receives
   *       more room.
   * </ul>
   *
   * @param fontSize table font size supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(ints = {12, 24})
  @Disabled(TABLE_REPLACED_BY_TIMELINE)
  void shortColumnsFitHeadersAndContentWithPaddingAndLeaveRoomForDescriptions(int fontSize)
      throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel =
              new MovieMetadataPanel(model, id -> {}, (trigger, text) -> {});
          final JTable table = table(panel);
          table.setFont(table.getFont().deriveFont((float) fontSize));
          table
              .getTableHeader()
              .setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, (float) fontSize));
          model.showMovie(
              movie(
                  List.of(
                      new MovieWarning(
                          "1",
                          "ddd:1",
                          "An unusually long trigger label",
                          "Description",
                          360_000_000L,
                          360_005_000L,
                          123),
                      report("2", "Untimed", "Another description"))));
          panel.setSize(1400, 850);
          layout(panel);
          table.setSize(1300, 200);
          table.doLayout();
          for (int modelColumn = 1; modelColumn <= 3; modelColumn++) {
            final TableColumn column =
                table.getColumnModel().getColumn(table.convertColumnIndexToView(modelColumn));
            final FontMetrics header =
                table.getTableHeader().getFontMetrics(table.getTableHeader().getFont());
            int widest = header.stringWidth(table.getModel().getColumnName(modelColumn));
            final FontMetrics cells = table.getFontMetrics(table.getFont());
            for (int row = 0; row < table.getRowCount(); row++) {
              widest =
                  Math.max(
                      widest,
                      cells.stringWidth(
                          String.valueOf(table.getModel().getValueAt(row, modelColumn))));
            }
            assertTrue(column.getPreferredWidth() >= widest + 6);
            assertEquals(column.getPreferredWidth(), column.getMaxWidth());
            assertTrue(
                column.getMinWidth()
                    >= header.stringWidth(table.getModel().getColumnName(modelColumn)) + 6);
          }
          assertTrue(
              table.getColumnModel().getColumn(4).getWidth()
                  > table.getColumnModel().getColumn(1).getWidth());
        });
  }

  private static MovieMetadataPanel panel(
      List<MovieWarning> reports, BiConsumer<String, String> viewer) {
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final MovieMetadataPanel result = new MovieMetadataPanel(model, id -> {}, viewer);
    model.showMovie(movie(reports));
    return result;
  }

  private static Movie movie(List<MovieWarning> reports) {
    return new Movie(
        "123",
        "Title",
        2020,
        null,
        List.of(),
        Double.NaN,
        "Overview",
        Map.of("id", 123, "name", "Title", "ratings", List.of()),
        reports,
        null);
  }

  private static MovieWarning report(String id, String topic, String description) {
    return new MovieWarning(id, "ddd:" + id, topic, description, null, null, null);
  }

  private static JTable table(MovieMetadataPanel panel) {
    final JTable table = (JTable) MovieMetadataPanelIntegrationTest.named(panel, "triggerReports");
    panel.setSize(1100, 750);
    layout(panel);
    table.setSize(1000, 200);
    table.doLayout();
    return table;
  }

  private static void click(JTable table, int row, int column, int count, int button) {
    final Rectangle cell = table.getCellRect(row, column, true);
    event(table, cell.x + cell.width / 2, cell.y + cell.height / 2, count, button);
  }

  private static void event(JTable table, int x, int y, int count, int button) {
    table.dispatchEvent(
        new MouseEvent(
            table,
            MouseEvent.MOUSE_CLICKED,
            System.currentTimeMillis(),
            0,
            x,
            y,
            count,
            false,
            button));
  }

  private static <T extends Component> T first(Container root, Class<T> type) {
    for (Component child : root.getComponents()) {
      if (type.isInstance(child)) {
        return type.cast(child);
      }
      if (child instanceof Container) {
        final T match = first((Container) child, type);
        if (match != null) {
          return match;
        }
      }
    }
    return null;
  }

  private static void layout(Container root) {
    root.doLayout();
    for (Component child : root.getComponents()) {
      if (child instanceof Container) {
        layout((Container) child);
      }
    }
  }
}
