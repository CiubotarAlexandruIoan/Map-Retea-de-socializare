package repository;

import domain.Entity;
import domain.validators.Validator;
import exceptions.RepositoryException;
import exceptions.ValidationException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Generic file-backed repository using functional composition ({@link Function})
 * for converting between text lines and entities, instead of inheritance.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of entities stored in the file
 */
public class FileRepository<ID, E extends Entity<ID>> extends InMemoryRepository<ID, E> {
    private final Path path;
    private final Function<String, E> parser;
    private final Function<E, String> formatter;
    /**
     * Creates a new file repository that requires every saved entity to have an id, and loads the
     * existing entities from the given file.
     *
     * @param validator the entity validator
     * @param fileName  the path to the backing text file
     * @param parser    function that converts a text line into an entity
     * @param formatter function that converts an entity into a text line
     * @throws RepositoryException if the file cannot be read or contains an invalid line
     */
    public FileRepository(Validator<E> validator, String fileName,
                          Function<String, E> parser, Function<E, String> formatter) {
        this(validator, fileName, parser, formatter, null);
    }
    /**
     * Creates a new file repository that generates the id of the entities saved without one, and
     * loads the existing entities from the given file.
     *
     * @param validator   the entity validator
     * @param fileName    the path to the backing text file
     * @param parser      function that converts a text line into an entity
     * @param formatter   function that converts an entity into a text line
     * @param idGenerator computes a new id from the set of the existing ids; null if ids are required
     * @throws RepositoryException if the file cannot be read or contains an invalid line
     */
    public FileRepository(Validator<E> validator, String fileName,
                          Function<String, E> parser, Function<E, String> formatter,
                          Function<Set<ID>, ID> idGenerator) {
        super(validator, idGenerator);
        this.path = Paths.get(Objects.requireNonNull(fileName, "File name must not be null"));
        this.parser = Objects.requireNonNull(parser, "Parser function must not be null");
        this.formatter = Objects.requireNonNull(formatter, "Formatter function must not be null");
        loadFromFile();
    }
    @Override
    public void save(E entity) {
        super.save(entity);
        try {
            writeToFile();
        } catch (RepositoryException e) {
            entities.remove(entity.getId());
            throw e;
        }
    }
    @Override
    public E delete(ID id) {
        E removed = super.delete(id);
        try {
            writeToFile();
        } catch (RepositoryException e) {
            entities.put(id, removed);
            throw e;
        }
        return removed;
    }
    /**
     * {@inheritDoc}
     *
     * @param entity the new state of the entity (must not be null and must have an id)
     * @return empty if the entity was updated, the given entity if its id does not exist
     * @throws RepositoryException if the file cannot be written (the in-memory change is undone)
     */
    @Override
    public Optional<E> update(E entity) {
        E previous = (entity == null || entity.getId() == null) ? null : entities.get(entity.getId());
        Optional<E> result = super.update(entity);
        if (result.isEmpty()) {
            try {
                writeToFile();
            } catch (RepositoryException e) {
                entities.put(entity.getId(), previous);
                throw e;
            }
        }
        return result;
    }
    private void loadFromFile() {
        if (!Files.exists(path)) {
            return;
        }
        List<String> lines = readLines();
        IntStream.range(0, lines.size())
                .forEach(index -> loadLine(index + 1, index == 0 ? stripBom(lines.get(0)) : lines.get(index)));
    }
    /** Reads the file; the stream keeps the file open, so it is closed by try-with-resources. */
    private List<String> readLines() {
        try (Stream<String> stream = Files.lines(path, StandardCharsets.UTF_8)) {
            return stream.collect(Collectors.toList());
        } catch (IOException | UncheckedIOException e) {
            throw new RepositoryException("Cannot read the file " + path + ": " + e.getMessage(), e);
        }
    }
    /** Uses super.save: the overridden save would rewrite the file while it is being read. */
    private void loadLine(int lineNumber, String line) {
        if (line.isBlank()) {
            return;
        }
        try {
            super.save(parser.apply(line));
        } catch (RepositoryException | ValidationException e) {
            throw new RepositoryException("Invalid data in " + path + ", line " + lineNumber
                    + " (\"" + line + "\"): " + e.getMessage(), e);
        }
    }
    private static String stripBom(String line) {
        return line.startsWith("\uFEFF") ? line.substring(1) : line;
    }
    private void writeToFile() {
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<String> lines = entities.values().stream()
                    .map(formatter)
                    .collect(Collectors.toList());
            Files.write(path, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RepositoryException("Cannot write the file " + path + ": " + e.getMessage(), e);
        }
    }
}