package data_access.profile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.imageio.ImageIO;

/**
 * Keeps each user's chosen profile picture as a file on this computer.
 *
 * <p>Accounts now live in Supabase, which has no column for pictures, so the picture is copied
 * into one local folder and named after the user's Supabase id. The id never changes, so the
 * picture survives a username change.</p>
 */
public class LocalProfilePictureStore {

    private static final List<String> EXTENSIONS = List.of("png", "jpg", "jpeg", "gif", "bmp");

    private final Path directory;

    /**
     * Creates a store that keeps pictures in the given folder.
     *
     * @param directory folder for the copied pictures; created on the first save
     */
    public LocalProfilePictureStore(Path directory) {
        this.directory = Objects.requireNonNull(directory);
    }

    /**
     * Copies the chosen picture into the store, replacing the user's previous picture.
     *
     * @param userId     the user's Supabase id
     * @param sourcePath the picture the user picked
     * @return the absolute path of the stored copy
     * @throws IOException if the file is missing, is not a picture, or cannot be copied
     */
    public String save(String userId, String sourcePath) throws IOException {
        if (userId == null || userId.isBlank()) {
            throw new IOException("No user is logged in.");
        }
        final Path source = Path.of(sourcePath);
        if (!Files.isRegularFile(source)) {
            throw new IOException("The chosen picture does not exist.");
        }
        final String extension = extensionOf(source);
        if (extension == null) {
            throw new IOException("Choose a PNG, JPG, GIF or BMP picture.");
        }
        if (ImageIO.read(source.toFile()) == null) {
            throw new IOException("The chosen file is not a readable picture.");
        }

        Files.createDirectories(directory);
        final Path target = directory.resolve(fileStem(userId) + "." + extension);
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        for (String other : EXTENSIONS) {
            if (!other.equals(extension)) {
                Files.deleteIfExists(directory.resolve(fileStem(userId) + "." + other));
            }
        }
        return target.toAbsolutePath().toString();
    }

    /**
     * Finds the user's stored picture.
     *
     * @param userId the user's Supabase id
     * @return the absolute path of the picture, or null if the user has none
     */
    public String find(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }
        for (String extension : EXTENSIONS) {
            final Path candidate = directory.resolve(fileStem(userId) + "." + extension);
            if (Files.isRegularFile(candidate)) {
                return candidate.toAbsolutePath().toString();
            }
        }
        return null;
    }

    private static String extensionOf(Path file) {
        final String name = file.getFileName().toString();
        final int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return null;
        }
        final String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (EXTENSIONS.contains(extension)) {
            return extension;
        }
        return null;
    }

    /** Keeps only safe characters, so an id can never point outside the folder. */
    private static String fileStem(String userId) {
        return userId.replaceAll("[^A-Za-z0-9_-]", "_");
    }
}
