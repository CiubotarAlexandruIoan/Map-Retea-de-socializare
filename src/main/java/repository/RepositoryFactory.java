package repository;

import domain.Friendship;
import domain.Tuple;
import domain.User;
import domain.validators.Validator;
import exceptions.RepositoryException;
import domain.FriendRequest;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Factory for creating User and Friendship repositories using functional creators mapped by {@link RepositoryType}.
 */
public class RepositoryFactory {
    /**
     * Id generator for the users kept in memory or in a file: the largest existing id plus one (1 if there is none).
     * Not used for DATABASE, where the identity column of the table generates the id.
     */
    private static final Function<Set<Long>, Long> NEXT_USER_ID =
            ids -> ids.stream().reduce(0L, Long::max) + 1;

    private final RepositoryConfig config;
    private final Map<RepositoryType, Function<Validator<User>, Repository<Long, User>>> userCreators =
            new EnumMap<>(RepositoryType.class);
    private final Map<RepositoryType, Function<Validator<Friendship>, Repository<Tuple<Long, Long>, Friendship>>> friendshipCreators =
            new EnumMap<>(RepositoryType.class);
    /**
     * Constructs a new factory for the given configuration and registers repository creators.
     *
     * @param config the repository configuration
     */
    public RepositoryFactory(RepositoryConfig config) {
        this.config = config;

        userCreators.put(RepositoryType.MEMORY,
                validator -> new InMemoryRepository<>(validator, NEXT_USER_ID));
        userCreators.put(RepositoryType.FILE,
                validator -> new FileRepository<>(
                        validator,
                        config.getUsersFile(),
                        FileFormats::parseUser,
                        FileFormats::formatUser,
                        NEXT_USER_ID
                ));
        userCreators.put(RepositoryType.DATABASE,
                validator -> new UserDbRepository(validator, config.getDbUrl(), config.getDbUser(), config.getDbPassword()));
        requestCreators.put(RepositoryType.DATABASE,
                validator -> new FriendRequestDbRepository(validator, config.getDbUrl(), config.getDbUser(), config.getDbPassword()));
        friendshipCreators.put(RepositoryType.MEMORY, InMemoryRepository::new);
        friendshipCreators.put(RepositoryType.FILE,
                validator -> new FileRepository<>(
                        validator,
                        config.getFriendshipsFile(),
                        FileFormats::parseFriendship,
                        FileFormats::formatFriendship
                ));
        friendshipCreators.put(RepositoryType.DATABASE,
                validator -> new FriendshipDbRepository(validator, config.getDbUrl(), config.getDbUser(), config.getDbPassword()));
    }
    /**
     * Creates the user repository for the configured persistence type.
     *
     * @param validator the validator for {@link User} entities
     * @return the created {@link Repository}
     * @throws RepositoryException if the repository type is not supported
     */
    public Repository<Long, User> createUserRepository(Validator<User> validator) {
        return Optional.ofNullable(userCreators.get(config.getType()))
                .map(creator -> creator.apply(validator))
                .orElseThrow(() -> new RepositoryException("Invalid repository type " + config.getType()));
    }
    /**
     * Creates the friendship repository for the configured persistence type.
     *
     * @param validator the validator for {@link Friendship} entities
     * @return the created {@link Repository}
     * @throws RepositoryException if the repository type is not supported
     */
    public Repository<Tuple<Long, Long>, Friendship> createFriendshipRepository(Validator<Friendship> validator) {
        return Optional.ofNullable(friendshipCreators.get(config.getType()))
                .map(creator -> creator.apply(validator))
                .orElseThrow(() -> new RepositoryException("Unhandled repository type " + config.getType()));
    }
    private final Map<RepositoryType, Function<Validator<FriendRequest>, Repository<Long, FriendRequest>>> requestCreators =
            new EnumMap<>(RepositoryType.class);
    /**
     * Creates the friend request repository; friend requests are stored only for {@code DATABASE}.
     *
     * @param validator the validator for {@link FriendRequest} entities
     * @return the created {@link Repository}
     * @throws RepositoryException if the configured repository type is not {@code DATABASE}
     */
    public Repository<Long, FriendRequest> createFriendRequestRepository(Validator<FriendRequest> validator) {
        return Optional.ofNullable(requestCreators.get(config.getType()))
                .map(creator -> creator.apply(validator))
                .orElseThrow(() -> new RepositoryException("Friend requests need repository.type=DATABASE in config.properties"));
    }
}