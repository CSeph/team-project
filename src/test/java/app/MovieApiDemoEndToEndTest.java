package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import data_access.account.FileUserDataAccessObject;
import entity.account.UserFactory;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@Tag("end-to-end")
class MovieApiDemoEndToEndTest {
  @TempDir Path directory;

  @Test
  void demoUsesRealCsvFilesAndCanRunTwiceWithoutOverwritingExistingDemoAccounts() throws Exception {
    assertTrue(MovieApiDemo.runCsvDemo(directory).startsWith("PASS"));
    final String first = Files.readString(directory.resolve("users.csv"));
    assertTrue(MovieApiDemo.runCsvDemo(directory).contains(directory.toAbsolutePath().toString()));
    final String second = Files.readString(directory.resolve("users.csv"));
    assertEquals(5, second.lines().count());
    final String username = first.lines().skip(1).findFirst().orElseThrow().split(",")[0];
    assertNotNull(
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory())
            .get(username));
    assertTrue(Files.exists(directory.resolve("trigger_preferences.csv")));
  }

  @Test
  void existingSearchPanelOpensReusableDetailsPanelAndNavigatesBack() throws Exception {
    final AtomicReference<JPanel> root = new AtomicReference<>();
    SwingUtilities.invokeAndWait(
        () -> {
          final JPanel panel = MovieApiDemo.createDemoPanel(MovieApiFactory.sampleData());
          root.set(panel);
          ((JTextField) named(panel, "movieSearchQuery")).setText("Inception");
          ((JButton) named(panel, "movieSearchButton")).doClick();
        });
    await(() -> button(root.get(), "View details") != null);
    SwingUtilities.invokeAndWait(() -> button(root.get(), "View details").doClick());
    await(() -> ((JLabel) named(root.get(), "movieTitle")).getText().contains("Inception"));
    SwingUtilities.invokeAndWait(
        () -> {
          assertTrue(named(root.get(), "movieMetadataPanel").isVisible());
          button(root.get(), "Back to search").doClick();
          assertFalse(named(root.get(), "movieMetadataPanel").isVisible());
          ((JTextField) named(root.get(), "movieSearchQuery")).setText("no-such-title-xyz");
          ((JButton) named(root.get(), "movieSearchButton")).doClick();
        });
    await(() -> button(root.get(), "View details") == null);
  }

  @Test
  void simultaneousDemoRunsCannotOverwriteAnotherDemoAccountsOrPreferences() throws Exception {
    final java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
    final java.util.concurrent.ExecutorService executor =
        java.util.concurrent.Executors.newFixedThreadPool(2);
    try {
      final java.util.concurrent.Callable<String> run =
          () -> {
            start.await();
            return MovieApiDemo.runCsvDemo(directory);
          };
      final java.util.concurrent.Future<String> first = executor.submit(run);
      final java.util.concurrent.Future<String> second = executor.submit(run);
      start.countDown();
      assertTrue(first.get(10, java.util.concurrent.TimeUnit.SECONDS).startsWith("PASS"));
      assertTrue(second.get(10, java.util.concurrent.TimeUnit.SECONDS).startsWith("PASS"));
      assertEquals(5, Files.readString(directory.resolve("users.csv")).lines().count());
      assertEquals(
          3, Files.readString(directory.resolve("trigger_preferences.csv")).lines().count());
      assertNotNull(
          new FileUserDataAccessObject(
              directory.resolve("users.csv").toString(), new UserFactory()));
    } finally {
      executor.shutdownNow();
    }
  }

  private static void await(BooleanSupplier condition) throws Exception {
    final long end = System.nanoTime() + java.time.Duration.ofSeconds(8).toNanos();
    final java.util.concurrent.atomic.AtomicBoolean ready =
        new java.util.concurrent.atomic.AtomicBoolean();
    while (System.nanoTime() < end) {
      SwingUtilities.invokeAndWait(() -> ready.set(condition.getAsBoolean()));
      if (ready.get()) {
        return;
      }
      Thread.sleep(10);
    }
    fail("The demo did not publish the expected UI state within 8 seconds");
  }

  private static Component named(Container root, String name) {
    for (Component child : root.getComponents()) {
      if (name.equals(child.getName())) {
        return child;
      }
      if (child instanceof Container) {
        final Component nested = named((Container) child, name);
        if (nested != null) {
          return nested;
        }
      }
    }
    return null;
  }

  private static JButton button(Container root, String text) {
    for (Component child : root.getComponents()) {
      if (child instanceof JButton && text.equals(((JButton) child).getText())) {
        return (JButton) child;
      }
      if (child instanceof Container) {
        final JButton nested = button((Container) child, text);
        if (nested != null) {
          return nested;
        }
      }
    }
    return null;
  }
}
