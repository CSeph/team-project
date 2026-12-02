package view;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingWorker;

/**
 * Shares bounded asynchronous poster loading between movie cards and the details panel.
 *
 * <ul>
 *   <li>Input: movie views supply a Swing label and the selected movie's poster address.
 *   <li>Action: fetches and decodes images with byte, pixel, and timeout limits.
 *   <li>Output: the current request's completion updates the requesting Swing label.
 * </ul>
 *
 * <p>SOLID — SRP: poster handling is isolated from metadata retrieval and application use cases.
 * Pattern — Template Method: SwingWorker defines the lifecycle and this utility supplies its hooks.
 */
final class PosterImages {
  private static final int MAX_BYTES = 4 * 1024 * 1024;
  private static final int MAX_PIXELS = 16_000_000;
  private static final int TIMEOUT_MILLIS = 4000;

  /**
   * Keeps poster-loading support as a shared view utility.
   *
   * <ul>
   *   <li>Input: no caller construction is required; parent views use the static loading operation.
   *   <li>Action: prevents unnecessary utility instances.
   *   <li>Output: poster requests are handled by per-request Swing workers.
   * </ul>
   *
   * <p>SOLID — SRP: the utility has only poster-loading responsibilities. Pattern — Template Method
   * support: each request supplies SwingWorker lifecycle hooks.
   */
  private PosterImages() {}

  /**
   * Loads one poster asynchronously for a movie view.
   *
   * <ul>
   *   <li>Input: a search card or metadata panel supplies its label, provider URL, and display
   *       bounds.
   *   <li>Action: shows a placeholder and starts a bounded image request outside Swing's event
   *       thread.
   *   <li>Output: the Swing completion hook updates the label only if its requested URL is still
   *       current.
   * </ul>
   *
   * <p>SOLID — SRP: poster retrieval and stale-result handling are shared without involving search
   * rules. Pattern — Template Method: SwingWorker invokes background-fetch and completion hooks.
   *
   * @param label label owned by the requesting movie view
   * @param address provider HTTPS poster URL, or null when absent
   * @param width maximum display width supplied by the parent layout
   * @param height maximum display height supplied by the parent layout
   */
  static void load(JLabel label, String address, int width, int height) {
    label.putClientProperty("posterAddress", address);
    label.setIcon(null);
    label.setText("No poster available");
    if (address == null || address.isBlank()) {
      return;
    }
    new SwingWorker<BufferedImage, Void>() {
      /**
       * Fetches the poster during the SwingWorker background phase.
       *
       * <ul>
       *   <li>Input: SwingWorker invokes this hook with the poster address captured by load.
       *   <li>Action: performs bounded image retrieval without touching Swing widgets.
       *   <li>Output: the decoded image is delivered to the worker's completion phase.
       * </ul>
       *
       * <p>SOLID — SRP: background retrieval is separate from UI presentation. Pattern — Template
       * Method: overrides SwingWorker's background operation.
       *
       * @return decoded poster for the completion hook
       * @throws IOException if the provider image cannot be loaded
       */
      @Override
      protected BufferedImage doInBackground() throws IOException {
        return read(address);
      }

      /**
       * Publishes the poster after SwingWorker completes retrieval.
       *
       * <ul>
       *   <li>Input: SwingWorker invokes this hook on Swing's event-dispatch thread.
       *   <li>Action: ignores superseded requests and scales a successful image to its display
       *       bounds.
       *   <li>Output: the requesting label receives an icon or an unavailable-poster message.
       * </ul>
       *
       * <p>SOLID — SRP: completion presents a result without initiating network work. Pattern —
       * Template Method: overrides SwingWorker's UI completion operation.
       */
      @Override
      protected void done() {
        if (!address.equals(label.getClientProperty("posterAddress"))) {
          return;
        }
        try {
          final BufferedImage image = get();
          final double factor =
              Math.min((double) width / image.getWidth(), (double) height / image.getHeight());
          label.setIcon(
              new ImageIcon(
                  image.getScaledInstance(
                      Math.max(1, (int) (image.getWidth() * factor)),
                      Math.max(1, (int) (image.getHeight() * factor)),
                      Image.SCALE_SMOOTH)));
          label.setText("");
        } catch (InterruptedException exception) {
          Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException exception) {
          label.setText("Poster unavailable");
        }
      }
    }.execute();
  }

  /**
   * Reads and decodes a size-limited provider poster.
   *
   * <ul>
   *   <li>Input: the worker's background hook supplies a provider image URL.
   *   <li>Action: validates HTTPS, limits network and image sizes, and decodes an image.
   *   <li>Output: the decoded image returns to the worker for later Swing presentation.
   * </ul>
   *
   * <p>SOLID — SRP: transport and decoding stay outside the UI completion hook. Pattern — Template
   * Method role: implements the image-fetch step used by the background hook.
   *
   * @param address HTTPS image URL supplied by the movie metadata
   * @return decoded poster within the supported size limits
   * @throws IOException if the address, response, or image cannot be safely loaded
   */
  private static BufferedImage read(String address) throws IOException {
    final URI uri;
    try {
      uri = URI.create(address);
    } catch (IllegalArgumentException exception) {
      throw new IOException("Invalid poster address", exception);
    }
    if (!"https".equalsIgnoreCase(uri.getScheme())
        || uri.getHost() == null
        || uri.getUserInfo() != null) {
      throw new IOException("Poster must use HTTPS");
    }
    final URLConnection connection = uri.toURL().openConnection();
    connection.setConnectTimeout(TIMEOUT_MILLIS);
    connection.setReadTimeout(TIMEOUT_MILLIS);
    if (connection.getContentLengthLong() > MAX_BYTES) {
      throw new IOException("Poster exceeds size limit");
    }
    final byte[] bytes;
    try (InputStream input = connection.getInputStream()) {
      bytes = input.readNBytes(MAX_BYTES + 1);
    }
    if (bytes.length > MAX_BYTES) {
      throw new IOException("Poster exceeds size limit");
    }
    try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
      final Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) {
        throw new IOException("Unsupported poster image");
      }
      final ImageReader reader = readers.next();
      try {
        reader.setInput(input);
        if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
          throw new IOException("Poster dimensions exceed limit");
        }
        return reader.read(0);
      } finally {
        reader.dispose();
      }
    }
  }
}
