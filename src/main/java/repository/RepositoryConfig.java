package repository;

import exceptions.RepositoryException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Function;

/**
 * Configuration loader for repository persistence settings from {@code config.properties}.
 */
public class RepositoryConfig {
    private static final Path CONFIG_FILE = Paths.get("config.properties");
    private static final Map<RepositoryType, Function<Properties, RepositoryConfig>> LOADERS = new EnumMap<>(RepositoryType.class);
    static {
        LOADERS.put(RepositoryType.MEMORY,
                props -> new RepositoryConfig(RepositoryType.MEMORY, null, null, null, null, null));
        LOADERS.put(RepositoryType.FILE,
                props -> new RepositoryConfig(RepositoryType.FILE,
                        require(props, "file.users"),
                        require(props, "file.friendships"),
                        null, null, null));
        LOADERS.put(RepositoryType.DATABASE,
                props -> new RepositoryConfig(RepositoryType.DATABASE, null, null,
                        require(props, "db.url"),
                        require(props, "db.user"),
                        props.getProperty("db.password", "")));
    }
    private final RepositoryType type;
    private final String usersFile;
    private final String friendshipsFile;
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private RepositoryConfig(RepositoryType type, String usersFile, String friendshipsFile,
                             String dbUrl, String dbUser, String dbPassword) {
        this.type = type;
        this.usersFile = usersFile;
        this.friendshipsFile = friendshipsFile;
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }

    /**
     * Loads the repository configuration from {@code config.properties} in the working directory
     * (the file is not versioned because it holds the database password; copy
     * {@code config.example.properties}). The only place that selects MEMORY, FILE or DATABASE.
     *
     * @return the loaded {@link RepositoryConfig}
     * @throws RepositoryException if the file is missing, unreadable, or contains invalid properties
     */
    public static RepositoryConfig load() {
        Properties properties = new Properties();
        if (!Files.exists(CONFIG_FILE)) {
            throw new RepositoryException("Configuration file " + CONFIG_FILE.toAbsolutePath()
                    + " was not found; copy config.example.properties to config.properties");
        }
        try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
            properties.load(in);
        } catch (IOException e) {
            throw new RepositoryException("Cannot read the configuration file " + CONFIG_FILE.toAbsolutePath(), e);
        }
        RepositoryType type = parseType(require(properties, "repository.type"));
        return Optional.ofNullable(LOADERS.get(type))
                .map(loader -> loader.apply(properties))
                .orElseThrow(() -> new RepositoryException("Unhandled repository type " + type));
    }
    private static RepositoryType parseType(String text) {
        try {
            return RepositoryType.valueOf(text.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("Unknown repository.type \"" + text
                    + "\" in config.properties (expected MEMORY, FILE or DATABASE)", e);
        }
    }
    private static String require(Properties properties, String key) {
        return Optional.ofNullable(properties.getProperty(key))
                .map(String::trim)
                .filter(val -> !val.isEmpty())
                .orElseThrow(() -> new RepositoryException("Missing property \"" + key + "\" in config.properties"));
    }
    public RepositoryType getType() {
        return type;
    }
    public String getUsersFile() {
        return usersFile;
    }
    public String getFriendshipsFile() {
        return friendshipsFile;
    }
    public String getDbUrl() {
        return dbUrl;
    }
    public String getDbUser() {
        return dbUser;
    }
    public String getDbPassword() {
        return dbPassword;
    }
}