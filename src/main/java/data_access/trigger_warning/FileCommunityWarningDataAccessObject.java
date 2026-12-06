package data_access.trigger_warning;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import use_case.comment_on_warning.CommentOnWarningDataAccessInterface;
import use_case.community.CommunityWarningQueries;
import use_case.create_category.CreateCategoryDataAccessInterface;
import use_case.submit_warning.SubmitWarningDataAccessInterface;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Stores community submissions on this computer. */
public final class FileCommunityWarningDataAccessObject implements SubmitWarningDataAccessInterface,
        CreateCategoryDataAccessInterface, CommentOnWarningDataAccessInterface, CommunityWarningQueries {
    private static final Object WRITE_LOCK = new Object();

    private final Path file;
    private final List<TriggerCategory> initialCategories;

    public FileCommunityWarningDataAccessObject(Path file, Collection<TriggerCategory> initialCategories) {
        this.file = file.toAbsolutePath().normalize();
        this.initialCategories = List.copyOf(initialCategories);
    }

    @Override
    public Optional<TriggerCategory> findCategoryByName(String name) {
        return read().findCategoryByName(name);
    }

    @Override
    public boolean addCategoryIfAbsent(TriggerCategory category) {
        return append(store -> store.addCategoryIfAbsent(category), "category", category.getName(),
                category.getDisplayName(), category.getDescription());
    }

    @Override
    public List<TriggerCategory> listCategories() {
        return read().listCategories();
    }

    @Override
    public void saveWarning(TriggerWarning warning) {
        append(store -> {
            store.saveWarning(warning);
            return true;
        }, "warning", warning.getId(), warning.getMediaId(), warning.getAuthorId(),
                warning.getCategory().getName(), warning.getCategory().getDisplayName(),
                warning.getCategory().getDescription(), warning.getDescription(), warning.getSeverity().name(),
                text(warning.getStartSeconds()), text(warning.getEndSeconds()), Boolean.toString(warning.containsSpoilers()), Boolean.toString(warning.isAnonymous()),
                warning.getCreatedAt() == null ? null : warning.getCreatedAt().toString());
    }

    @Override
    public List<TriggerWarning> findWarningsByMediaId(String mediaId) {
        return read().findWarningsByMediaId(mediaId);
    }

    @Override
    public boolean addCommentIfWarningExists(WarningComment comment) {
        return append(store -> store.addCommentIfWarningExists(comment), "comment", comment.getWarningId(),
                comment.getAuthorId(), comment.getText());
    }

    @Override
    public List<WarningComment> findCommentsByWarningId(String warningId) {
        return read().findCommentsByWarningId(warningId);
    }

    private InMemoryWarningDataAccessObject read() {
        try {
            return replay(readRecords());
        } catch (IOException error) {
            throw new UncheckedIOException("Unable to read community submissions.", error);
        }
    }

    private List<String> readRecords() throws IOException {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException missing) {
            return List.of();
        }
    }

    /** Replays and validates the change while holding the store write lock. */
    private boolean append(Predicate<InMemoryWarningDataAccessObject> change, String type, String... fields) {
        // A separate lock file stays in place while the data file is replaced.
        synchronized (WRITE_LOCK) {
            try {
                Files.createDirectories(file.getParent());
                Path lockFile = file.resolveSibling(file.getFileName() + ".lock");
                try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE); FileLock lock = channel.lock()) {
                    List<String> records = new ArrayList<>(readRecords());
                    if (!change.test(replay(records))) {
                        return false;
                    }
                    records.add(type + "\t" + Stream.of(fields).map(FileCommunityWarningDataAccessObject::encode)
                            .collect(Collectors.joining("\t")));
                    replace(records);
                    return true;
                }
            } catch (IOException error) {
                throw new UncheckedIOException("Unable to save community submissions.", error);
            }
        }
    }

    /** Replaces the complete file so readers never see a partially written record. */
    private void replace(List<String> records) throws IOException {
        Path pending = Files.createTempFile(file.getParent(), "community-", ".tmp");
        try {
            Files.write(pending, records, StandardCharsets.UTF_8);
            Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    /** Rebuilds the store from saved records, including warnings written before the spoiler flag. */
    private InMemoryWarningDataAccessObject replay(List<String> records) {
        InMemoryWarningDataAccessObject store = new InMemoryWarningDataAccessObject(initialCategories);
        for (String record : records) {
            String[] parts = record.split("\t", -1);
            for (int i = 1; i < parts.length; i++) {
                parts[i] = decode(parts[i]);
            }
            switch (parts[0]) {
                case "category":
                    store.addCategoryIfAbsent(category(parts[1], parts[2], parts[3]));
                    break;
                case "warning":
                    store.saveWarning(new TriggerWarning(parts[1], parts[2], parts[3],
                            category(parts[4], parts[5], parts[6]), seconds(parts[9]), seconds(parts[10]),
                            parts[7], SeverityThreshold.valueOf(parts[8]),
                            parts.length > 11 && Boolean.parseBoolean(parts[11]), parts[3],
                            parts.length > 12 && Boolean.parseBoolean(parts[12]),
                            parts.length > 13 && parts[13] != null ? java.time.Instant.parse(parts[13]) : null,
                            null, null));
                    break;
                case "comment":
                    if (!store.addCommentIfWarningExists(new WarningComment(parts[1], parts[2], parts[3]))) {
                        throw new IllegalStateException("Saved comment refers to a missing warning.");
                    }
                    break;
                default:
                    throw new IllegalStateException("Unrecognized community submission type: " + parts[0]);
            }
        }
        return store;
    }

    private static TriggerCategory category(String name, String displayName, String description) {
        return description == null ? new TriggerCategory(name, displayName)
                : TriggerCategory.community(name, description);
    }

    private static String encode(String value) {
        return value == null ? "-" : Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return value.equals("-") ? null : new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String text(Integer value) {
        return value == null ? null : value.toString();
    }

    private static Integer seconds(String value) {
        return value == null ? null : Integer.valueOf(value);
    }
}
