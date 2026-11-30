package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CsvFileUnitTest {
  @TempDir Path directory;

  @ParameterizedTest
  @ValueSource(
      strings = {"", "ordinary", "a,b", "a\"b", "\"", "a\rb", "a\nb", "a\r\nb", "犬🐕", ",\"\r\n"})
  void everyEscapingCaseRoundTrips(String value) throws Exception {
    final Path path = directory.resolve("sample.csv");
    final List<String> header = List.of("first", "second");
    CsvFile.write(path, header, List.of(List.of(value, "tail"), List.of("tail", value)));
    assertEquals(
        List.of(List.of(value, "tail"), List.of("tail", value)), CsvFile.read(path, header));
  }

  @Test
  void acceptsHeaderOnlyLfCrAndNoTerminatingNewline() throws Exception {
    final Path path = directory.resolve("sample.csv");
    final List<String> header = List.of("a", "b");
    for (String newline : List.of("\r", "\n", "\r\n")) {
      Files.writeString(path, "a,b" + newline + "x,y");
      assertEquals(List.of(List.of("x", "y")), CsvFile.read(path, header));
      Files.writeString(path, "a,b" + newline);
      assertTrue(CsvFile.read(path, header).isEmpty());
    }
    Files.writeString(path, "\uFEFFa,b");
    assertTrue(CsvFile.read(path, header).isEmpty());
  }

  @Test
  void missingFileIsEmptyAndNestedParentIsCreated() throws Exception {
    final Path path = directory.resolve("nested/directory/sample.csv");
    assertTrue(CsvFile.read(path, List.of("id")).isEmpty());
    CsvFile.write(path, List.of("id"), List.of(List.of("one")));
    assertEquals(List.of(List.of("one")), CsvFile.read(path, List.of("id")));
  }

  @Test
  void invalidRecordWidthAndNullDoNotReplacePreviousFile() throws Exception {
    final Path path = directory.resolve("sample.csv");
    CsvFile.write(path, List.of("id"), List.of(List.of("original")));
    final String before = Files.readString(path);
    assertThrows(
        IOException.class,
        () -> CsvFile.write(path, List.of("id"), List.of(List.of("one", "extra"))));
    assertThrows(
        IOException.class,
        () ->
            CsvFile.write(path, List.of("id"), List.of(java.util.Collections.singletonList(null))));
    assertEquals(before, Files.readString(path));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "other,b",
        "a,b\nx",
        "a,b\nx,y,z",
        "a,b\n\"x,y",
        "a,b\nx\"y,z",
        "a,b\n\"x\"z,y"
      })
  void malformedTextFailsExplicitly(String value) throws Exception {
    final Path path = directory.resolve("sample.csv");
    Files.writeString(path, value);
    assertThrows(IOException.class, () -> CsvFile.read(path, List.of("a", "b")));
    assertEquals(value, Files.readString(path));
  }
}
