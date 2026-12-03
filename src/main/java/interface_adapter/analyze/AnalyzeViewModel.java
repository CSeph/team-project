package interface_adapter.analyze;

import java.util.ArrayList;
import java.util.List;

public class AnalyzeViewModel {

    public static final String VIEW_NAME = "analyze subtitles";

    private final List<AnalyzeViewModelListener> listeners = new ArrayList<>();
    private AnalyzeState state = new AnalyzeState();

    public AnalyzeState getState() {
        return state;
    }

    public void setState(AnalyzeState state) {
        this.state = state;
    }

    public void addListener(AnalyzeViewModelListener listener) {
        listeners.add(listener);
    }

    public void notifyStateChanged() {
        for (AnalyzeViewModelListener listener : listeners) {
            listener.stateChanged();
        }
    }
}