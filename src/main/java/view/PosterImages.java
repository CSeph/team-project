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

/** Shared bounded, asynchronous poster loading for search cards and the selected-movie panel. */
final class PosterImages {
  private static final int MAX_BYTES = 4 * 1024 * 1024;
  private static final int MAX_PIXELS = 16_000_000;
  private static final int TIMEOUT_MILLIS = 4000;

  private PosterImages() {}

  static void load(JLabel label, String address, int width, int height) {
    label.putClientProperty("posterAddress", address);
    label.setIcon(null);
    label.setText("No poster available");
    if (address == null || address.isBlank()) {
      return;
    }
    new SwingWorker<BufferedImage, Void>() {
      @Override
      protected BufferedImage doInBackground() throws IOException {
        return read(address);
      }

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
