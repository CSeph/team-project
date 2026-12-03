package app;

import data_access.SrtCaptionSource;
import detection.DefaultLexicon;
import detection.KeywordTriggerDetector;
import interface_adapter.analyze.AnalyzeController;
import interface_adapter.analyze.ConsoleAnalyzePresenter;
import use_case.analyze.AnalyzeInteractor;
import entity.TriggerCategory;

import java.util.List;

public class AnalyzeSubtitlesDemo {

    public static void main(String[] args) {
        String path = args.length > 0 ? args[0] : "src/main/resources/sample.srt";

        List<TriggerCategory> categories = List.of(
                new TriggerCategory("violence", "Violence"),
                new TriggerCategory("guns", "Guns / Gunshots"),
                new TriggerCategory("death", "Death"),
                new TriggerCategory("blood", "Blood"),
                new TriggerCategory("substance_use", "Substance use"));

        AnalyzeInteractor interactor = new AnalyzeInteractor(
                new SrtCaptionSource(),
                new KeywordTriggerDetector(DefaultLexicon.forCategories(categories)),
                new ConsoleAnalyzePresenter(System.out));
        AnalyzeController controller = new AnalyzeController(interactor);

        System.out.println("Analyzing " + path + " (all categories)");
        controller.execute(path, List.of());
    }
}