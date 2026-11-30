package data_access.account;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Encodes and atomically replaces the separate saved-movie CSV table.
 *
 * <ul>
 *   <li>Input: the saved-movie adapter supplies a path, fixed header and text records.
 *   <li>Action: encodes and atomically replaces the separate saved-movie CSV table.
 *   <li>Output: validated UTF-8 records return to the adapter or replace its table.
 * </ul>
 *
 * <p>SOLID: SRP confines quoting, parsing and atomic replacement to one file format. Pattern:
 * Adapter serialization helper.
 */
final class CsvFile {
  private static final long MAX_BYTES = 8_000_000;

  /**
   * Prevents construction of the internal CSV utility.
   *
   * <ul>
   *   <li>Input: no caller supplies instance state.
   *   <li>Action: prevents construction of the internal CSV utility.
   *   <li>Output: the adapter uses only its static serialization methods.
   * </ul>
   *
   * <p>SOLID: SRP confines quoting, parsing and atomic replacement to one file format. Pattern:
   * Adapter serialization helper.
   */
  private CsvFile() {}

  /**
   * Reads a bounded UTF-8 table with its required schema.
   *
   * <ul>
   *   <li>Input: the saved adapter supplies a file path and exact header.
   *   <li>Action: reads a bounded UTF-8 table with its required schema.
   *   <li>Output: validated record fields return without modifying the file.
   * </ul>
   *
   * <p>SOLID: SRP confines quoting, parsing and atomic replacement to one file format. Pattern:
   * Adapter serialization helper.
   *
   * @param file saved-movie file supplied by the adapter
   * @param expectedHeader fixed saved-movie schema supplied by the adapter
   * @return validated record fields return without modifying the file
   * @throws IOException if storage is unavailable or the CSV data is invalid
   */
  static List<List<String>> read(Path file, List<String> expectedHeader) throws IOException {
    if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
      return List.of();
    }
    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > MAX_BYTES) {
      throw new IOException("CSV storage is not a supported regular file.");
    }
    String text = Files.readString(file, StandardCharsets.UTF_8);
    if (text.startsWith("\uFEFF")) {
      text = text.substring(1);
    }
    final List<List<String>> records = parse(text);
    if (records.isEmpty() || !records.get(0).equals(expectedHeader)) {
      throw new IOException("CSV storage has an unexpected or missing header.");
    }
    for (List<String> record : records) {
      if (record.size() != records.get(0).size()) {
        throw new IOException("CSV storage has an invalid field count.");
      }
    }
    return new ArrayList<>(records.subList(1, records.size()));
  }

  /**
   * Atomically replaces the saved-movie table after encoding all rows.
   *
   * <ul>
   *   <li>Input: the adapter supplies the destination, header and complete replacement records.
   *   <li>Action: atomically replaces the saved-movie table after encoding all rows.
   *   <li>Output: a forced temporary file replaces the table or the previous file remains intact.
   * </ul>
   *
   * <p>SOLID: SRP confines quoting, parsing and atomic replacement to one file format. Pattern:
   * Adapter serialization helper.
   *
   * @param file saved-movie file supplied by the adapter
   * @param header fixed saved-movie schema supplied by the adapter
   * @param records complete replacement records supplied by the adapter
   * @throws IOException if storage is unavailable or the CSV data is invalid
   */
  static void write(Path file, List<String> header, List<List<String>> records) throws IOException {
    final Path destination = file.toAbsolutePath().normalize();
    final Path directory = destination.getParent();
    Files.createDirectories(directory);
    if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)
        || (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)
            && !Files.isRegularFile(destination, LinkOption.NOFOLLOW_LINKS))) {
      throw new IOException("CSV storage location is unavailable.");
    }
    Path temporary = null;
    try {
      temporary = Files.createTempFile(directory, ".saved-movie-csv-", ".tmp");
      try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
        writeRecord(writer, header);
        for (List<String> record : records) {
          if (record.size() != header.size()) {
            throw new IOException("CSV record has an invalid field count.");
          }
          writeRecord(writer, record);
        }
      }
      if (Files.size(temporary) > MAX_BYTES) {
        throw new IOException("CSV data exceeds the supported size.");
      }
      try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
        channel.force(true);
      }
      Files.move(
          temporary,
          destination,
          StandardCopyOption.ATOMIC_MOVE,
          StandardCopyOption.REPLACE_EXISTING);
    } finally {
      if (temporary != null) {
        try {
          Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
          // A temporary file cannot replace the previous committed table by itself.
        }
      }
    }
  }

  /**
   * Quotes one CSV row while preserving punctuation and newlines.
   *
   * <ul>
   *   <li>Input: the table writer supplies a buffered stream and text fields.
   *   <li>Action: quotes one CSV row while preserving punctuation and newlines.
   *   <li>Output: one correctly escaped CRLF record goes to the temporary file.
   * </ul>
   *
   * <p>SOLID: SRP confines quoting, parsing and atomic replacement to one file format. Pattern:
   * Adapter serialization helper.
   *
   * @param writer temporary-file writer supplied by the table replacement operation
   * @param record text fields supplied by the loader or writer
   * @throws IOException if storage is unavailable or the CSV data is invalid
   */
  private static void writeRecord(BufferedWriter writer, List<String> record) throws IOException {
    for (int index = 0; index < record.size(); index++) {
      if (index > 0) {
        writer.write(',');
      }
      final String value = record.get(index);
      if (value == null) {
        throw new IOException("CSV records cannot contain null values.");
      }
      if (value.indexOf(',') >= 0
          || value.indexOf('"') >= 0
          || value.indexOf('\r') >= 0
          || value.indexOf('\n') >= 0) {
        writer.write('"');
        writer.write(value.replace("\"", "\"\""));
        writer.write('"');
      } else {
        writer.write(value);
      }
    }
    writer.write("\r\n");
  }

  /**
   * Parses quoted text without losing embedded commas or newlines.
   *
   * <ul>
   *   <li>Input: the CSV reader supplies bounded UTF-8 text.
   *   <li>Action: parses quoted text without losing embedded commas or newlines.
   *   <li>Output: a list of text-field records returns for schema validation.
   * </ul>
   *
   * <p>SOLID: SRP confines quoting, parsing and atomic replacement to one file format. Pattern:
   * Adapter serialization helper.
   *
   * @param text bounded UTF-8 contents supplied by the CSV reader
   * @return a list of text-field records returns for schema validation
   * @throws IOException if storage is unavailable or the CSV data is invalid
   */
  private static List<List<String>> parse(String text) throws IOException {
    final List<List<String>> records = new ArrayList<>();
    List<String> record = new ArrayList<>();
    final StringBuilder field = new StringBuilder();
    boolean inQuotes = false;
    boolean afterQuote = false;
    boolean started = false;
    for (int cursor = 0; cursor < text.length(); cursor++) {
      final char value = text.charAt(cursor);
      if (inQuotes) {
        if (value == '"') {
          if (cursor + 1 < text.length() && text.charAt(cursor + 1) == '"') {
            field.append('"');
            cursor++;
          } else {
            inQuotes = false;
            afterQuote = true;
          }
        } else {
          field.append(value);
        }
      } else if (value == ',') {
        record.add(field.toString());
        field.setLength(0);
        started = false;
        afterQuote = false;
      } else if (value == '\r' || value == '\n') {
        if (value == '\r' && cursor + 1 < text.length() && text.charAt(cursor + 1) == '\n') {
          cursor++;
        }
        record.add(field.toString());
        records.add(record);
        record = new ArrayList<>();
        field.setLength(0);
        started = false;
        afterQuote = false;
      } else if (afterQuote) {
        throw new IOException("Characters follow a closing CSV quote.");
      } else if (value == '"') {
        if (started || field.length() > 0) {
          throw new IOException("A CSV quote appears inside an unquoted field.");
        }
        inQuotes = true;
        started = true;
      } else {
        field.append(value);
        started = true;
      }
    }
    if (inQuotes) {
      throw new IOException("CSV storage contains an unterminated quoted field.");
    }
    if (started || afterQuote || field.length() > 0 || !record.isEmpty()) {
      record.add(field.toString());
      records.add(record);
    }
    return records;
  }
}
