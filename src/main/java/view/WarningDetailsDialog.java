package view;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import interface_adapter.timeline.WarningDetailsState;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.Window;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

/**
 * Swing dialog presenting expanded consolidated trigger warning details and contributing individual
 * reports with attached reviews (UC 8).
 */
public final class WarningDetailsDialog extends JDialog {
  private static final int GAP = 12;

  private final WarningDetailsViewModel viewModel;
  private final JLabel headerLabel = new JLabel("Trigger Warning Details");

  /**
   * Constructs the modal details dialog observing {@link WarningDetailsViewModel}.
   *
   * @param owner parent window, or {@code null}
   * @param viewModel observable warning details state
   */
  public WarningDetailsDialog(Window owner, WarningDetailsViewModel viewModel) {
    super(owner, "Trigger Warning Details", ModalityType.APPLICATION_MODAL);
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    setLayout(new BorderLayout(GAP, GAP));
    getRootPane().setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    add(headerLabel, BorderLayout.NORTH);
    // TODO(view-details-layout): Add summary area (category, severity, formatted TriggerLocation,
    //   confidenceScore, consolidated description) and a scrollable list/cards of each
    //   contributing TriggerWarningEntry (source/author, location, severity, description, and
    //   WarningReview summaries).
    this.viewModel.addListener(this::refresh);
    refresh();
  }

  private void refresh() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refresh);
      return;
    }
    final WarningDetailsState state = viewModel.getState();
    final ConsolidatedTriggerWarning warning = state.getWarning();
    final List<TriggerWarningEntry> entries = state.getContributingEntries();
    if (state.getErrorMessage() != null) {
      headerLabel.setText(state.getErrorMessage());
    } else if (warning != null) {
      headerLabel.setText(
          warning.getCategory().getDisplayName()
              + " ("
              + warning.getConfidenceScore()
              + "% confidence, "
              + entries.size()
              + " reports)");
    }
    // TODO(view-details-render): Populate the summary text and contributing entry components.
  }
}
