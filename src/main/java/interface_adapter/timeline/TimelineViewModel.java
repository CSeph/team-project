package interface_adapter.timeline;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Observable presentation state for UC 7 (View Consolidated Trigger Timeline).
 */
public class TimelineViewModel {
  public static final String VIEW_NAME = "trigger timeline";

  private final List<Runnable> listeners = new ArrayList<>();
  private TimelineState state = new TimelineState();

  /**
   * Registers a callback invoked whenever {@link #notifyStateChanged()} runs.
   *
   * @param listener observer callback supplied by the Swing view
   */
  public void addListener(Runnable listener) {
    listeners.add(Objects.requireNonNull(listener, "listener must not be null"));
  }

  /**
   * Returns the latest timeline state snapshot.
   *
   * @return current timeline state
   */
  public TimelineState getState() {
    return state;
  }

  /**
   * Updates the timeline state snapshot without automatically notifying listeners.
   *
   * @param state new timeline state
   */
  public void setState(TimelineState state) {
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
