package repository;

import exceptions.RepositoryException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Helpers shared by the JDBC repositories: reading result sets and translating
 * {@link SQLException}s into {@link RepositoryException}s with a message the UI can show as it is.
 */
final class JdbcSupport {
    /** Message for the SQLState class 08 (connection exception): server stopped, wrong host or port. */
    private static final String CONNECTION_FAILED =
            "the database server cannot be reached; check that PostgreSQL is running and that db.url "
                    + "in config.properties is correct";
    /** Messages for the SQLStates that the application can cause or that the user can fix. */
    private static final Map<String, String> REASONS = Map.of(
            "23505", "a record with the same key already exists",
            "23503", "a foreign key constraint is violated (a referenced user does not exist, "
                    + "or the user is still referenced by friendships)",
            "23514", "a CHECK constraint is violated (for friendships the first id must be smaller than the second)",
            "23502", "a required (NOT NULL) value is missing",
            "28P01", "authentication failed; check db.user and db.password in config.properties",
            "28000", "authentication failed; check db.user and db.password in config.properties",
            "3D000", "the database does not exist; create it and run schema.sql and friend_requests.sql",
            "42P01", "a table is missing; run schema.sql and friend_requests.sql on the database");

    private JdbcSupport() {
    }

    /**
     * Converts the current row of a result set into an object.
     *
     * @param <T> the type of the object built from the row
     */
    @FunctionalInterface
    interface RowMapper<T> {
        /**
         * Builds an object from the current row.
         *
         * @param rs the result set, positioned on a row
         * @return the object for the row
         * @throws SQLException if a column cannot be read
         */
        T map(ResultSet rs) throws SQLException;
    }

    /**
     * Maps all the remaining rows of a result set. This is the only loop of the repository package:
     * a {@link ResultSet} is a cursor ({@code next()}), not a collection, so it cannot become a stream
     * without this loop.
     *
     * @param rs     the result set
     * @param mapper converts a row into an object
     * @param <T>    the type of the objects
     * @return the objects, in the order of the rows
     * @throws SQLException if the result set cannot be read
     */
    static <T> List<T> mapAll(ResultSet rs, RowMapper<T> mapper) throws SQLException {
        List<T> rows = new ArrayList<>();
        while (rs.next()) {
            rows.add(mapper.map(rs));
        }
        return rows;
    }
    /**
     * Maps the first row of a result set, if there is one.
     *
     * @param rs     the result set
     * @param mapper converts a row into an object
     * @param <T>    the type of the object
     * @return the object for the first row, or empty if the result set has no rows
     * @throws SQLException if the result set cannot be read
     */
    static <T> Optional<T> mapFirst(ResultSet rs, RowMapper<T> mapper) throws SQLException {
        return rs.next() ? Optional.of(mapper.map(rs)) : Optional.empty();
    }
    /**
     * Wraps an {@link SQLException} in a {@link RepositoryException} whose message names the failed
     * action and the reason (server unreachable, constraint violated, ...). The SQLException is the cause.
     *
     * @param action what the repository was doing, e.g. {@code "save the user"}
     * @param e      the exception thrown by JDBC
     * @return the exception to throw
     */
    static RepositoryException translate(String action, SQLException e) {
        String state = Optional.ofNullable(e.getSQLState()).orElse("");
        String reason = state.startsWith("08")
                ? CONNECTION_FAILED
                : REASONS.getOrDefault(state, "database error (SQLState " + state + "): " + e.getMessage());
        return new RepositoryException("Cannot " + action + ": " + reason, e);
    }
}