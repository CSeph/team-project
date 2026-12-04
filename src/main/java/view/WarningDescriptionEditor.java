package view;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/** Edits the current description draft and restores its previous snapshots. */
final class WarningDescriptionEditor extends JTextArea {
  private static final int HISTORY_LIMIT = 100;
  private final Deque<Snapshot> history = new ArrayDeque<>();
  private boolean restoring;
  private final Action undo = new AbstractAction("Undo") {
    @Override
    public void actionPerformed(ActionEvent event) {
      Snapshot previous = history.pollFirst();
      if (previous != null) {
        restore(previous);
      }
      setEnabled(!history.isEmpty());
    }
  };

  WarningDescriptionEditor() {
    super(3, 36);
    setLineWrap(true);
    setWrapStyleWord(true);
    setBackground(CommunityFormStyle.FIELD);

    undo.setEnabled(false);
    getActionMap().put("undoDescription", undo);
    getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK),
        "undoDescription");
    getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK),
        "undoDescription");
    ((AbstractDocument) getDocument()).setDocumentFilter(new DocumentFilter() {
      @Override
      public void insertString(FilterBypass editor, int offset, String text, AttributeSet attrs)
          throws BadLocationException {
        replace(editor, offset, 0, text, attrs);
      }

      @Override
      public void remove(FilterBypass editor, int offset, int length) throws BadLocationException {
        replace(editor, offset, length, "", null);
      }

      @Override
      public void replace(FilterBypass editor, int offset, int length, String text,
                          AttributeSet attrs) throws BadLocationException {
        String replacement = text == null ? "" : text;
        if (!restoring && !getDocument().getText(offset, length).equals(replacement)) {
          Snapshot previous = new Snapshot(getText(), getCaretPosition());
          editor.replace(offset, length, replacement, attrs);
          history.addFirst(previous);
          if (history.size() > HISTORY_LIMIT) {
            history.removeLast();
          }
          undo.setEnabled(true);
        } else {
          editor.replace(offset, length, replacement, attrs);
        }
      }
    });
  }

  Action undoAction() {
    return undo;
  }

  void clearDraft() {
    restore(new Snapshot("", 0));
    history.clear();
    undo.setEnabled(false);
  }

  private void restore(Snapshot snapshot) {
    restoring = true;
    try {
      setText(snapshot.text);
      setCaretPosition(snapshot.caret);
    } finally {
      restoring = false;
    }
  }

  /** Immutable memento owned by the description editor. */
  private static final class Snapshot {
    private final String text;
    private final int caret;

    private Snapshot(String text, int caret) {
      this.text = text;
      this.caret = caret;
    }
  }
}
