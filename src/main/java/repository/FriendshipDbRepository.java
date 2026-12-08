package repository;

import domain.Friendship;
import domain.Tuple;
import domain.validators.Validator;
import exceptions.RepositoryException;
import exceptions.ValidationException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Collection;
import java.util.Optional;

/**
 * PostgreSQL repository for {@link Friendship}s (table {@code friendships}). The id of a friendship is
 * the pair of user ids {@code (id1, id2)} with {@code id1 < id2}, which {@link Friendship} already
 * guarantees. A connection is opened for each operation and closed with it.
 */
public class FriendshipDbRepository implements Repository<Tuple<Long, Long>, Friendship> {
    private final Validator<Friendship> validator;
    private final String url;
    private final String user;
    private final String password;
    /**
     * Creates the repository; no connection is opened until the first operation.
     *
     * @param validator the validator applied before save and update
     * @param url       the JDBC url, e.g. {@code jdbc:postgresql://localhost:5432/socialnetwork}
     * @param user      the database user
     * @param password  the database password
     */
    public FriendshipDbRepository(Validator<Friendship> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }
    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
    private static Friendship toFriendship(ResultSet rs) throws SQLException {
        return new Friendship(rs.getLong("id1"), rs.getLong("id2"),
                rs.getTimestamp("friends_from").toLocalDateTime());
    }
    private static String describe(Tuple<Long, Long> id) {
        return "the friendship " + id.getLeft() + "-" + id.getRight();
    }
    /**
     * {@inheritDoc}
     *
     * @param id the pair of user ids (must not be null)
     * @return the friendship, or empty if there is none with that id
     * @throws IllegalArgumentException if the id is null
     * @throws RepositoryException      if the database cannot be reached or the query fails
     */
    @Override
    public Optional<Friendship> findOne(Tuple<Long, Long> id) {
        if (id == null) {
            throw new IllegalArgumentException("The id must not be null");
        }
        String sql = "SELECT id1, id2, friends_from FROM friendships WHERE id1 = ? AND id2 = ?";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id.getLeft());
            statement.setLong(2, id.getRight());
            try (ResultSet rs = statement.executeQuery()) {
                return JdbcSupport.mapFirst(rs, FriendshipDbRepository::toFriendship);
            }
        } catch (SQLException e) {
            throw JdbcSupport.translate("find " + describe(id), e);
        }
    }
    /**
     * {@inheritDoc}
     *
     * @return all the friendships, ordered by the two user ids
     * @throws RepositoryException if the database cannot be reached or the query fails
     */
    @Override
    public Collection<Friendship> findAll() {
        String sql = "SELECT id1, id2, friends_from FROM friendships ORDER BY id1, id2";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            return JdbcSupport.mapAll(rs, FriendshipDbRepository::toFriendship);
        } catch (SQLException e) {
            throw JdbcSupport.translate("read the friendships", e);
        }
    }
    /**
     * {@inheritDoc}
     *
     * @param entity the friendship to save (must not be null)
     * @throws IllegalArgumentException if the friendship is null
     * @throws ValidationException      if the friendship is not valid (nothing is sent to the database)
     * @throws RepositoryException      if the friendship already exists, one of the users does not exist,
     *                                  or the database cannot be reached
     */
    @Override
    public void save(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("The friendship must not be null");
        }
        validator.validate(entity);
        String sql = "INSERT INTO friendships (id1, id2, friends_from) VALUES (?, ?, ?)";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, entity.getFirstUserId());
            statement.setLong(2, entity.getSecondUserId());
            statement.setTimestamp(3, Timestamp.valueOf(entity.getDate()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw JdbcSupport.translate("save " + describe(entity.getId()), e);
        }
    }
    /**
     * {@inheritDoc}
     *
     * @param id the pair of user ids (must not be null)
     * @return the deleted friendship, as it was in the database
     * @throws IllegalArgumentException if the id is null
     * @throws RepositoryException      if there is no friendship with that id or the database cannot be reached
     */
    @Override
    public Friendship delete(Tuple<Long, Long> id) {
        if (id == null) {
            throw new IllegalArgumentException("The id must not be null");
        }
        String sql = "DELETE FROM friendships WHERE id1 = ? AND id2 = ? RETURNING id1, id2, friends_from";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id.getLeft());
            statement.setLong(2, id.getRight());
            try (ResultSet rs = statement.executeQuery()) {
                return JdbcSupport.mapFirst(rs, FriendshipDbRepository::toFriendship)
                        .orElseThrow(() -> new RepositoryException("There is no friendship " + id.getLeft() + "-" + id.getRight()));
            }
        } catch (SQLException e) {
            throw JdbcSupport.translate("delete " + describe(id), e);
        }
    }
    /**
     * {@inheritDoc}
     *
     * @param entity the new state of the friendship (must not be null)
     * @return empty if the friendship was updated, the given friendship if no row has its id
     * @throws IllegalArgumentException if the friendship is null
     * @throws ValidationException      if the friendship is not valid (nothing is sent to the database)
     * @throws RepositoryException      if the database cannot be reached or a constraint is violated
     */
    @Override
    public Optional<Friendship> update(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("The friendship must not be null");
        }
        validator.validate(entity);
        String sql = "UPDATE friendships SET friends_from = ? WHERE id1 = ? AND id2 = ?";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(entity.getDate()));
            statement.setLong(2, entity.getFirstUserId());
            statement.setLong(3, entity.getSecondUserId());
            return statement.executeUpdate() == 0 ? Optional.of(entity) : Optional.empty();
        } catch (SQLException e) {
            throw JdbcSupport.translate("update " + describe(entity.getId()), e);
        }
    }
}