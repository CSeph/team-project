package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

class LocalProfilePictureStoreTest {

    @Test
    void savedPictureCanBeFoundAgain() throws IOException {
        final Path folder = Files.createTempDirectory("pictures");
        final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));
        final Path picture = picture(folder, "me.png");

        final String stored = store.save("user-1", picture.toString());

        assertEquals(stored, store.find("user-1"));
        assertTrue(Files.isRegularFile(Path.of(stored)));
    }

    @Test
    void newPictureReplacesTheOldOneEvenWithAnotherExtension() throws IOException {
        final Path folder = Files.createTempDirectory("pictures");
        final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));
        final String first = store.save("user-1", picture(folder, "old.png").toString());

        final String second = store.save("user-1", picture(folder, "new.jpg").toString());

        assertEquals(second, store.find("user-1"));
        assertTrue(second.endsWith(".jpg"));
        assertFalse(Files.exists(Path.of(first)));
    }

    @Test
    void userWithoutPictureHasNone() throws IOException {
        final LocalProfilePictureStore store =
                new LocalProfilePictureStore(Files.createTempDirectory("pictures"));

        assertNull(store.find("someone"));
        assertNull(store.find(null));
    }

    @Test
    void fileThatIsNotAPictureIsRefused() throws IOException {
        final Path folder = Files.createTempDirectory("pictures");
        final Path text = Files.writeString(folder.resolve("notes.png"), "not a picture");
        final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));

        assertThrows(IOException.class, () -> store.save("user-1", text.toString()));
        assertNull(store.find("user-1"));
    }

    @Test
    void idCannotEscapeTheFolder() throws IOException {
        final Path folder = Files.createTempDirectory("pictures");
        final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));

        final String stored = store.save("../../evil", picture(folder, "me.png").toString());

        assertTrue(Path.of(stored).startsWith(folder.resolve("store").toAbsolutePath()));
    }

    private static Path picture(Path folder, String name) throws IOException {
        final Path file = folder.resolve(name);
        final String format = name.endsWith(".jpg") ? "jpg" : "png";
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), format, file.toFile());
        return file;
    }
}
