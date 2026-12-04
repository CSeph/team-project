package architecture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Guards Clean Architecture dependency boundaries for timeline and unified warning packages. */
class TimelineArchitectureTest {
  private static final Pattern IMPORTS = Pattern.compile("(?m)^import\\s+([^;]+);");

  @Test
  void timelineEntitiesAndUseCasesDependOnlyOnInnerLayers() throws IOException {
    for (String file :
        List.of(
            "media/Media.java",
            "media/MediaTimelineState.java",
            "location/TriggerLocation.java",
            "location/TimeSpanLocation.java",
            "location/PageSpanLocation.java",
            "location/UnspecifiedLocation.java",
            "warning/TriggerWarning.java",
            "warning/TriggerWarningEntry.java",
            "warning/ConsolidatedTriggerWarning.java",
            "review/WarningReview.java",
            "review/TimingReview.java",
            "review/AccuracyReview.java")) {
      final Path path = Path.of("src/main/java/entity", file);
      final Matcher matcher = IMPORTS.matcher(Files.readString(path));
      while (matcher.find()) {
        final String dependency = matcher.group(1);
        assertTrue(
            dependency.startsWith("entity.")
                || dependency.startsWith("java.util.")
                || dependency.startsWith("java.lang."),
            () -> path + " imports outer detail " + dependency);
      }
    }

    try (Stream<Path> files = Files.walk(Path.of("src/main/java/use_case/timeline"))) {
      for (Path path :
          files.filter(file -> file.toString().endsWith(".java")).collect(Collectors.toList())) {
        final Matcher matcher = IMPORTS.matcher(Files.readString(path));
        while (matcher.find()) {
          final String dependency = matcher.group(1);
          assertTrue(
              dependency.startsWith("entity.")
                  || dependency.startsWith("use_case.")
                  || dependency.startsWith("java.util.")
                  || dependency.startsWith("java.lang."),
              () -> path + " imports outer detail " + dependency);
        }
      }
    }
  }

  @Test
  void timelineInterfaceAdaptersDoNotImportOuterFrameworksOrDaos() throws IOException {
    try (Stream<Path> files = Files.walk(Path.of("src/main/java/interface_adapter/timeline"))) {
      for (Path file :
          files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
        assertFalse(
            Files.readString(file)
                .matches(
                    "(?s).*\\bimport\\s+(?:javax\\.swing|java\\.awt"
                        + "|java\\.net|data_access|app|org\\.json|view)\\..*"),
            () -> "Adapter depends on outer detail: " + file);
      }
    }
  }
}
