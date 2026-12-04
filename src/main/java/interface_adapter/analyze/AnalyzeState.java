package interface_adapter.analyze;

import java.util.ArrayList;
import java.util.List;

public class AnalyzeState {

    private List<DetectionRow> rows = new ArrayList<>();
    private String message = "Choose a subtitle (.srt) file to analyze.";
    private String error = "";

    public List<DetectionRow> getRows() {
        return rows;
    }

    public void setRows(List<DetectionRow> rows) {
        this.rows = rows;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}