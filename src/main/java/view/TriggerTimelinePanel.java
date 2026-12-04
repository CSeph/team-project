package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.warning.ConsolidatedTriggerWarning;
import interface_adapter.timeline.TimelineController;
import interface_adapter.timeline.TimelineState;
import interface_adapter.timeline.TimelineViewModel;
import interface_adapter.timeline.WarningDetailsController;
import java.awt.BorderLayout;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Swing panel displaying the consolidated trigger warning timeline and filter controls for a
 * selected media item (UC 7).
 */
public final class TriggerTimelinePanel extends JPanel {
  private static final int GAP = 12;

  private final TimelineViewModel viewModel;
  private final TimelineController timelineController;
  private WarningDetailsController warningDetailsController;
  private final JLabel statusLabel = new JLabel(" ");

  /**
   * Builds the consolidated timeline panel observing {@link TimelineViewModel}.
   *
   * @param viewModel observable timeline state
   * @param timelineController controller handling timeline load and filter requests
   */
  public TriggerTimelinePanel(
      TimelineViewModel viewModel, TimelineController timelineController) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    this.timelineController =
        Objects.requireNonNull(timelineController, "timelineController must not be null");
    setName("triggerTimelinePanel");
    setLayout(new BorderLayout(GAP, GAP));
    setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    // TODO(view-timeline-layout): Add category filter checkboxes, severity filter combo box,
    //   "Apply Filter" / "Clear Filters" buttons, and a timeline list/table showing each
    //   ConsolidatedTriggerWarning's category, formatted location, severity, and confidence score.
    //   Double-clicking or selecting "View Details" should call
    //   warningDetailsController.openDetails(warning.getId()).
    add(statusLabel, BorderLayout.SOUTH);
    this.viewModel.addListener(this::refresh);
    refresh();
  }

  /**
   * Connects the details controller used when a user selects a consolidated warning row.
   *
   * @param warningDetailsController controller for UC 8 details view
   */
  public void setWarningDetailsController(WarningDetailsController warningDetailsController) {
    this.warningDetailsController = warningDetailsController;
  }

  /**
   * Loads the consolidated timeline for the specified media item and user session.
   *
   * @param mediaId target media identifier
   * @param username current logged-in username, or {@code null}
   */
  public void showTimeline(String mediaId, String username) {
    timelineController.loadTimeline(mediaId, username);
  }

  /**
   * Forwards user filter changes to {@link TimelineController}.
   *
   * @param categories selected categories (empty for all)
   * @param minSeverity minimum severity threshold, or {@code null} for any
   */
  void applyFilter(Set<TriggerCategory> categories, SeverityThreshold minSeverity) {
    final TimelineState state = viewModel.getState();
    timelineController.applyFilter(state.getMediaId(), categories, minSeverity);
  }

  private void refresh() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refresh);
      return;
    }
    final TimelineState state = viewModel.getState();
    if (state.isLoading()) {
      statusLabel.setText("Loading consolidated timeline...");
    } else if (state.getErrorMessage() != null) {
      statusLabel.setText(state.getErrorMessage());
    } else {
      final List<ConsolidatedTriggerWarning> warnings = state.getWarnings();
      statusLabel.setText(warnings.size() + " consolidated trigger warnings.");
    }
    // TODO(view-timeline-render): Render state.getWarnings(), active category filters, and
    //   active minimum severity in the Swing timeline components.
    if (warningDetailsController != null) {
      // Ready to open UC 8 details when a row is selected.
    }
  }
}
