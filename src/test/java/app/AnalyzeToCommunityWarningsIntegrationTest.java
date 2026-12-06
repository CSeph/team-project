package app;

import data_access.InMemoryAnalysisResultsDataAccessObject;
import data_access.SrtCaptionSource;
import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import detection.DefaultLexicon;
import detection.KeywordTriggerDetector;
import entity.TriggerCategory;
import entity.TriggerWarning;
import interface_adapter.analyze.AnalyzeController;
import interface_adapter.analyze.AnalyzePresenter;
import interface_adapter.analyze.AnalyzeViewModel;
import interface_adapter.analyze.SaveDetectionsController;
import interface_adapter.analyze.SaveDetectionsPresenter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.analyze.AnalyzeInteractor;
import use_case.save_detections.SaveDetectionsDataAccessInterface;
import use_case.save_detections.SaveDetectionsInteractor;
import view.CommunityWarningsView;

import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Analyzes a subtitle file, saves an accepted detection and checks that it shows up in
 * Community warnings for the right movie only.
 */
class AnalyzeToCommunityWarningsIntegrationTest {

    private static final TriggerCategory BLOOD = new TriggerCategory("blood", "Blood");
    private static final TriggerCategory SPIDERS = new TriggerCategory("spiders", "Spiders");

    @TempDir
    Path tempDir;

    private final InMemoryWarningDataAccessObject community =
            new InMemoryWarningDataAccessObject(List.of(BLOOD, SPIDERS));
    private final AnalyzeViewModel viewModel = new AnalyzeViewModel();
    private final InMemoryAnalysisResultsDataAccessObject results = new InMemoryAnalysisResultsDataAccessObject();

    @Test
    void acceptedDetectionAppearsInCommunityWarningsForThatMovieOnly() throws Exception {
        Path subtitles = tempDir.resolve("movie.srt");
        Files.writeString(subtitles, "1\n00:01:06,000 --> 00:01:09,500\nThere was blood everywhere.\n\n"
                + "2\n00:01:10,000 --> 00:01:12,000\nA spider crawled out.\n");

        analyzeController().execute(subtitles.toString(), List.of(), "film-b");
        assertEquals(2, viewModel.getState().getRows().size());

        saveController().execute("film-b", List.of(0));
        assertTrue(viewModel.getState().getSaveMessage().startsWith("Saved 1 warning"));

        List<TriggerWarning> stored = community.findWarningsByMediaId("film-b");
        assertEquals(1, stored.size());
        TriggerWarning warning = stored.get(0);
        assertEquals(BLOOD, warning.getCategory());
        assertEquals("user-1", warning.getAuthorId());
        assertEquals(66, warning.getStartSeconds().intValue());
        assertEquals(70, warning.getEndSeconds().intValue());
        assertTrue(community.findWarningsByMediaId("film-a").isEmpty());

        AtomicReference<Integer> shownForB = new AtomicReference<>();
        AtomicReference<Integer> shownForA = new AtomicReference<>();
        AtomicReference<Object> firstForB = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JList<?> listB = warningsList(new CommunityWarningsView("film-b", "user-2", community));
            shownForB.set(listB.getModel().getSize());
            firstForB.set(listB.getModel().getElementAt(0));
            shownForA.set(warningsList(new CommunityWarningsView("film-a", "user-2", community))
                    .getModel().getSize());
        });
        assertEquals(1, shownForB.get().intValue());
        assertEquals(warning.getId(), ((TriggerWarning) firstForB.get()).getId());
        assertEquals(0, shownForA.get().intValue());
    }

    @Test
    void resultsAnalyzedForMovieAAreNeverSavedUnderMovieB() throws Exception {
        Path subtitles = tempDir.resolve("movie-a.srt");
        Files.writeString(subtitles, "1\n00:00:01,000 --> 00:00:02,000\nThere was blood.\n");

        analyzeController().execute(subtitles.toString(), List.of(), "film-a");
        saveController().execute("film-b", List.of(0));

        assertTrue(viewModel.getState().isSaveError());
        assertTrue(community.findWarningsByMediaId("film-b").isEmpty());
        assertTrue(community.findWarningsByMediaId("film-a").isEmpty());
    }

    private AnalyzeController analyzeController() {
        return new AnalyzeController(new AnalyzeInteractor(
                new SrtCaptionSource(),
                new KeywordTriggerDetector(DefaultLexicon.forCategories(List.of(BLOOD, SPIDERS))),
                new AnalyzePresenter(viewModel),
                List::of,
                results));
    }

    /** Saves into the same store the Community warnings screen reads from. */
    private SaveDetectionsController saveController() {
        SaveDetectionsDataAccessInterface storage = new SaveDetectionsDataAccessInterface() {
            @Override
            public String getCurrentUserId() {
                return "user-1";
            }

            @Override
            public void saveWarning(TriggerWarning warning) {
                community.saveWarning(warning);
            }
        };
        return new SaveDetectionsController(new SaveDetectionsInteractor(
                results, storage, new SaveDetectionsPresenter(viewModel)));
    }

    private static JList<?> warningsList(Container root) {
        for (Component child : root.getComponents()) {
            if (child instanceof JLabel && "Submitted warnings".equals(((JLabel) child).getText())) {
                return (JList<?>) ((JLabel) child).getLabelFor();
            }
            if (child instanceof Container) {
                try {
                    return warningsList((Container) child);
                } catch (AssertionError notHere) {
                    // keep looking
                }
            }
        }
        throw new AssertionError("Submitted warnings list not found");
    }
}
