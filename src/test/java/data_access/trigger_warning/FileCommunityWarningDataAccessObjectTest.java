package data_access.trigger_warning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileCommunityWarningDataAccessObjectTest {
  @TempDir Path folder;

  @Test
  void otherWarningRemainsReadableWhenDefaultCategoriesChange() {
    Path file = folder.resolve("community.tsv");
    FileCommunityWarningDataAccessObject first =
        new FileCommunityWarningDataAccessObject(file, List.of(TriggerCategory.OTHER));
    first.saveWarning(
        new TriggerWarning(
            "warning",
            "film-a",
            "Alex",
            TriggerCategory.OTHER,
            62,
            75,
            "Sudden loud alarms.",
            SeverityThreshold.MEDIUM,
            true));

    FileCommunityWarningDataAccessObject reopened =
        new FileCommunityWarningDataAccessObject(
            file, List.of(new TriggerCategory("violence", "Violence")));
    TriggerWarning saved = reopened.findWarningsByMediaId("film-a").get(0);
    assertEquals("Other", saved.getCategory().getDisplayName());
    assertEquals("Sudden loud alarms.", saved.getDescription());
    assertTrue(saved.containsSpoilers());
    assertTrue(reopened.findWarningsByMediaId("film-b").isEmpty());
  }

  @Test
  void reopeningPreservesCategoriesWarningsAndCommentsFromDifferentAuthors() {
    Path file = folder.resolve("community.tsv");
    FileCommunityWarningDataAccessObject first =
        new FileCommunityWarningDataAccessObject(file, List.of());
    FileCommunityWarningDataAccessObject second =
        new FileCommunityWarningDataAccessObject(file, List.of());
    TriggerCategory category = TriggerCategory.community("Flashes", "Bright, flashing lights.");
    assertTrue(first.addCategoryIfAbsent(category));
    first.saveWarning(
        new TriggerWarning(
            "one", "film-a", "Alex", category, 62, 75, "First scene.\n闪光", SeverityThreshold.HIGH));
    second.saveWarning(
        new TriggerWarning(
            "two", "film-a", "Sam", category, null, null, "Entire movie", SeverityThreshold.LOW));
    assertTrue(
        first.addCommentIfWarningExists(new WarningComment("one", "Alex", "First comment.")));
    assertTrue(
        second.addCommentIfWarningExists(new WarningComment("one", "Sam", "Second\ncomment.")));
    assertFalse(
        second.addCommentIfWarningExists(new WarningComment("missing", "Sam", "No warning.")));

    FileCommunityWarningDataAccessObject reopened =
        new FileCommunityWarningDataAccessObject(file, List.of());
    assertEquals(
        category.getDescription(),
        reopened.findCategoryByName("flashes").orElseThrow().getDescription());
    List<TriggerWarning> warnings = reopened.findWarningsByMediaId("film-a");
    assertEquals(2, warnings.size());
    assertEquals("First scene.\n闪光", warnings.get(0).getDescription());
    assertEquals(62, warnings.get(0).getStartSeconds());
    assertEquals(SeverityThreshold.HIGH, warnings.get(0).getSeverity());
    assertEquals("Sam", warnings.get(1).getAuthorId());
    List<WarningComment> comments = reopened.findCommentsByWarningId("one");
    assertEquals(
        List.of("Alex", "Sam"),
        comments.stream().map(WarningComment::getAuthorId).collect(Collectors.toList()));
    assertEquals("Second\ncomment.", comments.get(1).getText());
    assertTrue(reopened.findWarningsByMediaId("film-b").isEmpty());
    assertTrue(reopened.findCommentsByWarningId("two").isEmpty());
  }
}
