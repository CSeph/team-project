package interface_adapter.analyze;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.WarningResponse;
import org.junit.jupiter.api.Test;
import use_case.analyze.AnalyzeOutputData;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnalyzePresenterTest {

    private final TriggerCategory blood = new TriggerCategory("blood", "Blood");
    private final TriggerCategory spiders = new TriggerCategory("spiders", "Spiders");

    @Test
    void showsTheUsersResponseForEachDetection() {
        AnalyzeViewModel viewModel = new AnalyzeViewModel();
        AnalyzePresenter presenter = new AnalyzePresenter(viewModel);
        List<TriggerDetection> detections = List.of(
                new TriggerDetection(blood, new CaptionSegment(66000, 69000, "There was blood."), "blood", 0.6),
                new TriggerDetection(spiders, new CaptionSegment(70000, 72000, "A spider!"), "spider", 0.6));

        presenter.prepareSuccessView(new AnalyzeOutputData(detections,
                Map.of(blood, WarningResponse.SKIP_CONTENT)));

        List<DetectionRow> rows = viewModel.getState().getRows();
        assertEquals("00:01:06", rows.get(0).getStart());
        assertEquals("Skip content", rows.get(0).getResponse());
        assertEquals("Not set", rows.get(1).getResponse());
    }
}