package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.event.ActionEvent;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Covers restoration of text and selection from the editor’s Memento history. */
class WarningDescriptionEditorTest {
  @Test
  void undoRestoresBackwardSelectionAfterReplacingText() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          WarningDescriptionEditor editor = new WarningDescriptionEditor();
          editor.setText("Lights in the hallway");
          editor.setCaretPosition(21);
          editor.moveCaretPosition(14);
          editor.replaceSelection("kitchen");

          undo(editor);
          assertEquals("Lights in the hallway", editor.getText());
          assertEquals("hallway", editor.getSelectedText());
          assertEquals(14, editor.getCaret().getDot());
          assertEquals(21, editor.getCaret().getMark());
        });
  }

  @Test
  void replacingTextWithItselfDoesNotAddAnUndoStep() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          WarningDescriptionEditor editor = new WarningDescriptionEditor();
          editor.setText("Original draft");
          editor.selectAll();
          editor.replaceSelection("Original draft");

          undo(editor);
          assertEquals("", editor.getText());
          assertFalse(editor.undoAction().isEnabled());
        });
  }

  @Test
  void historyOnlyKeepsTheMostRecentOneHundredEdits() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          WarningDescriptionEditor editor = new WarningDescriptionEditor();
          for (int edit = 0; edit < 105; edit++) {
            editor.append("x");
          }
          for (int edit = 0; edit < 100; edit++) {
            undo(editor);
          }
          assertEquals("xxxxx", editor.getText());
          assertFalse(editor.undoAction().isEnabled());
        });
  }

  private static void undo(WarningDescriptionEditor editor) {
    editor
        .undoAction()
        .actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, "undo"));
  }
}
