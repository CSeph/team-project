package view;

import data_access.InMemoryAnalysisResultsDataAccessObject;
import data_access.SrtCaptionSource;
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

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression test: results analyzed for one movie must never be saved under another. */
class AnalyzeViewTest {

    private static final String SRT = "1\n00:00:01,000 --> 00:00:03,000\nThere was blood everywhere.\n\n"
            + "2\n00:00:05,000 --> 00:00:07,000\nA spider crawled out.\n";

    @TempDir
    Path tempDir;

    private final List<TriggerWarning> saved = new ArrayList<>();

    @Test
    void savingStaysDisabledForMovieBUntilItIsAnalyzed() throws Exception {
        File subtitles = writeSubtitles();
        SwingUtilities.invokeAndWait(() -> {
            AnalyzeView view = buildView();
            JButton save = named(view, JButton.class, "saveDetectionsButton");
            JButton analyze = named(view, JButton.class, "analyzeButton");

            view.setMovie("movie-a", "Movie A");
            assertFalse(save.isEnabled());
            view.selectFile(subtitles);
            analyze.doClick(0);
            assertTrue(save.isEnabled());
            assertEquals(2, table(view).getRowCount());

            view.setMovie("movie-b", "Movie B");
            assertFalse(save.isEnabled());
            assertEquals(0, table(view).getRowCount());
            assertFalse(analyze.isEnabled());
            save.doClick(0);
            assertTrue(saved.isEmpty());

            view.selectFile(subtitles);
            analyze.doClick(0);
            assertTrue(save.isEnabled());
            save.doClick(0);
        });

        assertEquals(2, saved.size());
        for (TriggerWarning warning : saved) {
            assertEquals("movie-b", warning.getMediaId());
        }
    }

    private AnalyzeView buildView() {
        AnalyzeViewModel viewModel = new AnalyzeViewModel();
        InMemoryAnalysisResultsDataAccessObject results = new InMemoryAnalysisResultsDataAccessObject();
        AnalyzeView view = new AnalyzeView(viewModel);
        view.setAnalyzeController(new AnalyzeController(new AnalyzeInteractor(
                new SrtCaptionSource(),
                new KeywordTriggerDetector(DefaultLexicon.forCategories(List.of(
                        new TriggerCategory("blood", "Blood"), new TriggerCategory("spiders", "Spiders")))),
                new AnalyzePresenter(viewModel),
                List::of,
                results)));
        SaveDetectionsDataAccessInterface storage = new SaveDetectionsDataAccessInterface() {
            @Override
            public String getCurrentUserId() {
                return "user-1";
            }

            @Override
            public void saveWarning(TriggerWarning warning) {
                saved.add(warning);
            }
        };
        view.setSaveDetectionsController(new SaveDetectionsController(
                new SaveDetectionsInteractor(results, storage, new SaveDetectionsPresenter(viewModel))));
        return view;
    }

    private File writeSubtitles() throws IOException {
        Path file = tempDir.resolve("movie.srt");
        Files.writeString(file, SRT);
        return file.toFile();
    }

    private static JTable table(Container root) {
        return find(root, JTable.class, component -> true);
    }

    private static <T extends Component> T named(Container root, Class<T> type, String name) {
        return find(root, type, component -> name.equals(component.getName()));
    }

    private static <T extends Component> T find(Container root, Class<T> type,
                                                java.util.function.Predicate<T> match) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && match.test(type.cast(child))) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T found = findOrNull((Container) child, type, match);
                if (found != null) {
                    return found;
                }
            }
        }
        throw new AssertionError("No matching " + type.getSimpleName());
    }

    private static <T extends Component> T findOrNull(Container root, Class<T> type,
                                                      java.util.function.Predicate<T> match) {
        try {
            return find(root, type, match);
        } catch (AssertionError notFound) {
            return null;
        }
    }
}
