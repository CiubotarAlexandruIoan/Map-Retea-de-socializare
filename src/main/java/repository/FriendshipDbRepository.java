package repository;

import domain.Friendship;
import domain.Tuple;
import domain.User;
import domain.validators.Validator;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import util.paging.Page;
import util.paging.Pageable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * PostgreSQL repository for {@link Friendship}s (table {@code friendships}). The id of a friendship is
 * the pair of user ids {@code (id1, id2)} with {@code id1 < id2}, which {@link Friendship} already
 * guarantees. A connection is opened for each operation and closed with it. It also lists the friends of a
 * user page by page ({@link #findFriendsOnPage(Long, Pageable)}).
 */
public class FriendshipDbRepository implements FriendshipPagingRepository {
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

    /**
     * Returns one page of the friends of a user, ordered by the friend's id. The friends come from a single
     * {@code SELECT} that joins {@code friendships} with {@code users} ({@code WHERE id1 = ? OR id2 = ?}) and is
     * paged by the database ({@code LIMIT ? OFFSET ?}); the total number of friends comes from a
     * {@code count(*)} on the same connection. A user without friends gives an empty page with total 0.
     *
     * @param userId   the id of the user whose friends are listed (must not be null)
     * @param pageable which page to return and how large it is (must not be null)
     * @return the page of friends; its list is empty if the page is after the last one
     * @throws IllegalArgumentException if {@code userId} or {@code pageable} is null
     * @throws RepositoryException      if the database cannot be reached or a query fails
     */
    @Override
    public Page<User> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null || pageable == null) {
            throw new IllegalArgumentException("The user id and the pageable must not be null");
        }
        try (Connection connection = connect()) {
            int total = countFriends(connection, userId);
            List<User> friends = total > 0 ? friendsOnPage(connection, userId, pageable) : List.of();
            return new Page<>(friends, total);
        } catch (SQLException e) {
            throw JdbcSupport.translate("read page " + pageable.getPageNumber()
                    + " of the friends of the user " + userId, e);
        }
    }

    private static int countFriends(Connection connection, Long userId) throws SQLException {
        String sql = "SELECT count(*) FROM friendships WHERE id1 = ? OR id2 = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return JdbcSupport.mapFirst(rs, row -> row.getInt(1)).orElse(0);
            }
        }
    }

    private static List<User> friendsOnPage(Connection connection, Long userId, Pageable pageable) throws SQLException {
        // the friend is the other end of the friendship: id2 if the user is id1, otherwise id1
        String sql = "SELECT u.id, u.first_name, u.last_name "
                + "FROM friendships f JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END "
                + "WHERE f.id1 = ? OR f.id2 = ? "
                + "ORDER BY u.id LIMIT ? OFFSET ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            statement.setLong(3, userId);
            statement.setInt(4, pageable.getPageSize());
            statement.setLong(5, pageable.getOffset());
            try (ResultSet rs = statement.executeQuery()) {
                return JdbcSupport.mapAll(rs, row -> {
                    User friend = new User(row.getString("first_name"), row.getString("last_name"));
                    friend.setId(row.getLong("id"));
                    return friend;
                });
            }
        }
    }
}