package architecture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Guards the dependency boundaries exposed to teammates' future UI implementations. */
class ApiCsvArchitectureTest {
  /**
   * Checks behavior with movie entities and application-boundary source files.
   *
   * <ul>
   *   <li>Input: movie entities and application-boundary source files.
   *   <li>Action: inspect every imported dependency.
   *   <li>Output: business rules depend only on inner-layer types and standard collection values.
   * </ul>
   */
  @Test
  void businessRulesDoNotImportHttpJsonCsvOrSwingDetails() throws IOException {
    final List<Path> sources = new ArrayList<>();
    for (String directory :
        List.of(
            "entity/movie",
            "use_case/search_movie",
            "use_case/movie_details",
            "use_case/saved_movies")) {
      try (Stream<Path> files = Files.walk(Path.of("src/main/java", directory))) {
        sources.addAll(
            files.filter(file -> file.toString().endsWith(".java")).collect(Collectors.toList()));
      }
    }
    sources.add(
        Path.of("src/main/java/use_case/account/TriggerPreferencesDataAccessInterface.java"));
    final Pattern imports = Pattern.compile("(?m)^import\\s+([^;]+);");
    for (Path source : sources) {
      final Matcher matcher = imports.matcher(Files.readString(source));
      while (matcher.find()) {
        final String dependency = matcher.group(1);
        assertTrue(
            dependency.startsWith("entity.")
                || dependency.startsWith("use_case.")
                || dependency.startsWith("java.util.")
                || dependency.startsWith("java.lang."),
            () -> source + " imports outer detail " + dependency);
        if (source.startsWith(Path.of("src/main/java/entity"))) {
          assertFalse(
              dependency.startsWith("use_case."),
              () -> "Entity imports application rule: " + source);
        }
      }
    }
  }

  /**
   * Checks behavior with search, details, and saved-movie control-adapter source files.
   *
   * <ul>
   *   <li>Input: search, details, and saved-movie control-adapter source files.
   *   <li>Action: scan imports for concrete UI, transport, JSON, or persistence dependencies.
   *   <li>Output: the control adapters retain their inward-facing dependency boundaries.
   * </ul>
   */
  @Test
  void movieControlAdaptersDoNotDependOnSwingHttpOrConcreteDaos() throws IOException {
    for (String directory : List.of("search_movie", "movie_details", "saved_movies")) {
      try (Stream<Path> files = Files.walk(Path.of("src/main/java/interface_adapter", directory))) {
        for (Path file :
            files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
          assertFalse(
              Files.readString(file)
                  .matches(
                      "(?s).*\\bimport\\s+(?:javax\\.swing|java\\.awt"
                          + "|java\\.net|data_access|app|org\\.json|view)\\..*"),
              () -> "Adapter depends on an outer detail: " + file);
        }
      }
    }
  }
}
