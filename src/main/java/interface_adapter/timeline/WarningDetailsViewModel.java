package interface_adapter.timeline;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Observable presentation state for UC 8 (View Consolidated Trigger Warning Details).
 */
public class WarningDetailsViewModel {
  public static final String VIEW_NAME = "warning details";

  private final List<Runnable> listeners = new ArrayList<>();
  private WarningDetailsState state = new WarningDetailsState();

  /**
   * Registers a callback invoked when the details state changes.
   *
   * @param listener observer callback supplied by the Swing details view
   */
  public void addListener(Runnable listener) {
    listeners.add(Objects.requireNonNull(listener, "listener must not be null"));
  }

  /** Removes a disposed details page from future state notifications. */
  public void removeListener(Runnable listener) {
    listeners.remove(listener);
  }

  /**
   * Returns the latest warning details state.
   *
   * @return current details state
   */
  public WarningDetailsState getState() {
    return state;
  }

  /**
   * Updates the warning details state without automatically notifying listeners.
   *
   * @param state new details state
   */
  public void setState(WarningDetailsState state) {
    this.state = Objects.requireNonNull(state, "state must not be null");
  }

  /**
   * Notifies all registered listeners of the latest state.
   */
  public void notifyStateChanged() {
    for (Runnable listener : List.copyOf(listeners)) {
      listener.run();
    }
  }
}
