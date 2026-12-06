package app;

import data_access.SrtCaptionSource;
import detection.DefaultLexicon;
import detection.KeywordTriggerDetector;
import entity.TriggerCategory;
import interface_adapter.analyze.AnalyzeController;
import interface_adapter.analyze.ConsoleAnalyzePresenter;
import java.util.List;
import use_case.analyze.AnalyzeInteractor;

/** Runs subtitle detection on a supplied file or the bundled sample from the command line. */
public class AnalyzeSubtitlesDemo {

  /** Reads an optional subtitle path, runs the existing Analyze use case, and prints results. */
  public static void main(String[] args) {
    String path = args.length > 0 ? args[0] : "src/main/resources/sample.srt";

    List<TriggerCategory> categories =
        List.of(
            new TriggerCategory("violence", "Violence"),
            new TriggerCategory("guns", "Guns / Gunshots"),
            new TriggerCategory("death", "Death"),
            new TriggerCategory("blood", "Blood"),
            new TriggerCategory("substance_use", "Substance use"));

    AnalyzeInteractor interactor =
        new AnalyzeInteractor(
            new SrtCaptionSource(),
            new KeywordTriggerDetector(DefaultLexicon.forCategories(categories)),
            new ConsoleAnalyzePresenter(System.out));
    AnalyzeController controller = new AnalyzeController(interactor);

    System.out.println("Analyzing " + path + " (all categories)");
    controller.execute(path, List.of());
  }
}
