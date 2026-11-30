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

/** UTF-8 CSV encoding and atomic file replacement shared by the two account storage tables. */
final class CsvFile {
  private static final long MAX_BYTES = 8_000_000;

  private CsvFile() {}

  static List<List<String>> read(Path file, List<String> expectedHeader) throws IOException {
    return readEither(file, expectedHeader, expectedHeader);
  }

  static List<List<String>> readEither(
      Path file, List<String> expectedHeader, List<String> legacyHeader) throws IOException {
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
    if (records.isEmpty()
        || !(records.get(0).equals(expectedHeader) || records.get(0).equals(legacyHeader))) {
      throw new IOException("CSV storage has an unexpected or missing header.");
    }
    for (List<String> record : records) {
      if (record.size() != records.get(0).size()) {
        throw new IOException("CSV storage has an invalid field count.");
      }
    }
    return new ArrayList<>(records.subList(1, records.size()));
  }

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
      temporary = Files.createTempFile(directory, ".account-csv-", ".tmp");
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
